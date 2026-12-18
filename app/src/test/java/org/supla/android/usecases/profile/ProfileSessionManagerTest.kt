package org.supla.android.usecases.profile
/*
 Copyright (C) AC SOFTWARE SP. Z O.O.

 This program is free software; you can redistribute it and/or
 modify it under the terms of the GNU General Public License
 as published by the Free Software Foundation; either version 2
 of the License, or (at your option) any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program; if not, write to the Free Software
 Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA  02111-1307, USA.
 */

import android.content.Context
import dagger.Lazy
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.schedulers.Schedulers
import io.reactivex.rxjava3.schedulers.TestScheduler
import io.reactivex.rxjava3.subjects.SingleSubject
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import org.supla.android.core.networking.suplaclient.SuplaClientApi
import org.supla.android.core.networking.suplaclient.SuplaClientBuilder
import org.supla.android.core.networking.suplaclient.SuplaClientStateHolder
import org.supla.android.core.networking.suplacloud.CloudApiTokenProvider
import org.supla.android.core.networking.suplacloud.SuplaCloudConfigHolder
import org.supla.android.data.source.ProfileRepository
import org.supla.android.data.source.local.entity.ProfileEntity
import org.supla.android.testhelpers.extensions.mockWithEmail
import org.supla.android.tools.SuplaThreading
import org.supla.core.shared.data.model.suplaclient.SuplaClientEvent
import org.supla.core.shared.data.model.suplaclient.SuplaClientState

class ProfileSessionManagerTest {
  private val context: Context = mockk()
  private val client: SuplaClientApi = mockk()
  private val clientBuilder: SuplaClientBuilder = mockk {
    every { buildAndStart(context, null) } returns client
  }
  private val io = TestScheduler()
  private val threading: SuplaThreading = mockk {
    every { schedulers.suplaClient } returns io
    every { schedulers.ui } returns Schedulers.trampoline()
  }
  private val saveProfileUseCase: SaveProfileUseCase = mockk()
  private val profileRepository: ProfileRepository = mockk()
  private val stateHolder = SuplaClientStateHolder(context, Lazy { clientBuilder }, mockk(), threading)
  private val activateProfileUseCase = ActivateProfileUseCase(
    profileRepository = profileRepository,
    suplaCloudConfigHolder = mockk<SuplaCloudConfigHolder>(relaxUnitFun = true),
    cloudApiTokenProvider = mockk<CloudApiTokenProvider>(relaxUnitFun = true),
    sessionStateHolder = stateHolder,
    threading = threading
  )
  private val manager = ProfileSessionManager(
    activateProfileUseCase = activateProfileUseCase,
    deleteProfileUseCase = mockk(),
    saveProfileUseCase = saveProfileUseCase,
    stateHolder = stateHolder,
    profileRepository = profileRepository,
    threading = threading
  )

  private val activeProfile: ProfileEntity = mockk { every { id } returns 1L }

  init {
    every { client.canceled() } returns false
    every { client.cancel(null) } just Runs
  }

  @Test
  fun `should start the client through the state holder once the first profile is saved`() {
    val profile = ProfileDto.mockWithEmail()
    val saveResult = SingleSubject.create<SaveProfileUseCase.Result>()
    every { saveProfileUseCase(profile) } returns saveResult
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.NoAccount)

    val observer = manager.saveProfile(profile).test()
    io.triggerActions()

    observer.assertNotComplete()
    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.FirstProfileCreation)
    verify(exactly = 0) { clientBuilder.buildAndStart(context, null) }

    saveResult.onSuccess(SaveProfileUseCase.Result(1L, firstProfileCreated = true))
    io.triggerActions()

    observer.assertComplete()
    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Starting())
    verify(exactly = 1) { clientBuilder.buildAndStart(context, null) }
  }

  @Test
  fun `should show the switching state before disconnect and activate only after disconnect returns`() {
    connect()
    var completed = false
    every { profileRepository.findActiveProfile() } returns Single.just(activeProfile)
    val saveProfile = mockk<() -> Unit>()
    every { saveProfile() } returns Unit
    every { profileRepository.activateProfile(2) } returns Completable.fromAction { saveProfile() }

    manager.activateProfile(2, onComplete = { completed = true })
    io.triggerActions()
    assertThat(stateHolder.stateOrNull()).isInstanceOf(SuplaClientState.SwitchingProfile::class.java)
    assertThat(completed).isFalse()
    verify(exactly = 0) { saveProfile() }

    stateHolder.handleEvent(SuplaClientEvent.Error(SuplaClientState.Reason.NoNetwork))
    stateHolder.handleEvent(SuplaClientEvent.Finished(client))
    io.triggerActions()

    assertThat(completed).isTrue()
    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Starting())
    verify(exactly = 2) { clientBuilder.buildAndStart(context, null) }
    verifyOrder {
      profileRepository.findActiveProfile()
      client.cancel(null)
      saveProfile()
      clientBuilder.buildAndStart(context, null)
    }
  }

  @Test
  fun `should keep the current connection when the active profile is selected without force`() {
    connect()
    var completed = false
    every { profileRepository.findActiveProfile() } returns Single.just(activeProfile)

    manager.activateProfile(1, onComplete = { completed = true })
    io.triggerActions()

    assertThat(completed).isTrue()
    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Connected)
    verify(exactly = 0) { client.cancel(any()) }
    verify(exactly = 1) { clientBuilder.buildAndStart(context, null) }
  }

  @Test
  fun `should keep the current connection when checking the active profile fails`() {
    connect()
    val failure = IllegalStateException()
    var error: Throwable? = null
    every { profileRepository.findActiveProfile() } returns Single.error(failure)

    manager.activateProfile(2, onError = { error = it })
    io.triggerActions()

    assertThat(error).isSameAs(failure)
    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Connected)
    verify(exactly = 0) { client.cancel(any()) }
  }

  @Test
  fun `should fail the profile switch when requesting cancellation fails`() {
    connect()
    val failure = IllegalStateException()
    var error: Throwable? = null
    every { profileRepository.findActiveProfile() } returns Single.just(activeProfile)
    every { client.cancel(null) } throws failure
    val saveProfile = mockk<() -> Unit>()
    every { saveProfile() } returns Unit
    every { profileRepository.activateProfile(2) } returns Completable.fromAction { saveProfile() }

    manager.activateProfile(2, onError = { error = it })
    io.triggerActions()

    assertThat(error).isSameAs(failure)
    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Finished())
    verify(exactly = 0) { saveProfile() }
    verify(exactly = 1) { clientBuilder.buildAndStart(context, null) }
  }

  @Test
  fun `should wait for foreground when the app stops before profile switching starts`() {
    connect()
    every { profileRepository.findActiveProfile() } answers {
      stateHolder.handleEvent(SuplaClientEvent.OnStop)
      Single.just(activeProfile)
    }
    every { profileRepository.activateProfile(2) } returns Completable.complete()

    manager.activateProfile(2)
    io.triggerActions()
    stateHolder.handleEvent(SuplaClientEvent.Finished(client))
    io.triggerActions()

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Finished(SuplaClientState.Reason.AppInBackground))
    verify(exactly = 1) { clientBuilder.buildAndStart(context, null) }

    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    io.triggerActions()

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Starting())
    verify(exactly = 2) { clientBuilder.buildAndStart(context, null) }
  }

  private fun connect() {
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    io.triggerActions()
    stateHolder.handleEvent(SuplaClientEvent.Connected)
  }
}
