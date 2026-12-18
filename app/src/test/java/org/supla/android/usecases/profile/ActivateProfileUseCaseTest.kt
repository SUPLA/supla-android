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

import androidx.room.rxjava3.EmptyResultSetException
import io.mockk.Called
import io.mockk.MockKAnnotations
import io.mockk.Runs
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.observers.TestObserver
import io.reactivex.rxjava3.schedulers.Schedulers
import org.junit.Before
import org.junit.Test
import org.supla.android.core.networking.suplaclient.SuplaClientStateHolder
import org.supla.android.core.networking.suplacloud.CloudApiTokenProvider
import org.supla.android.core.networking.suplacloud.SuplaCloudConfigHolder
import org.supla.android.data.source.ProfileRepository
import org.supla.android.data.source.local.entity.ProfileEntity
import org.supla.android.tools.SuplaThreading
import org.supla.core.shared.data.model.suplaclient.SuplaClientEvent
import org.supla.core.shared.data.model.suplaclient.SuplaClientState

class ActivateProfileUseCaseTest {

  @MockK
  private lateinit var profileRepository: ProfileRepository

  @MockK
  private lateinit var suplaCloudConfigHolder: SuplaCloudConfigHolder

  @MockK
  private lateinit var cloudApiTokenProvider: CloudApiTokenProvider

  @MockK
  private lateinit var sessionStateHolder: SuplaClientStateHolder

  @MockK
  private lateinit var threading: SuplaThreading

  @InjectMockKs
  private lateinit var useCase: ActivateProfileUseCase

  @Before
  fun setUp() {
    MockKAnnotations.init(this)
    every { threading.schedulers.suplaClient } returns Schedulers.trampoline()
    every { suplaCloudConfigHolder.clean() } just Runs
    every { cloudApiTokenProvider.clean() } just Runs
    every { sessionStateHolder.handleEvent(any<SuplaClientEvent.ProfileSwitchStarted>()) } answers {
      firstArg<SuplaClientEvent.ProfileSwitchStarted>().onReady(null)
    }
    every { sessionStateHolder.handleEvent(SuplaClientEvent.ProfileActivated) } just Runs
  }

  @Test
  fun `should skip activation when profile active and force is false`() {
    // given
    val activeProfileId = 123L
    val activeProfile = mockk<ProfileEntity> {
      every { id } returns activeProfileId
      every { active } returns true
    }
    every { profileRepository.findActiveProfile() } returns Single.just(activeProfile)

    // when
    val testObserver = useCase.invoke(activeProfileId, false).test()

    // then
    testObserver.assertComplete()

    verify { profileRepository.findActiveProfile() }
    confirmVerified(profileRepository)
    verify {
      suplaCloudConfigHolder wasNot Called
      cloudApiTokenProvider wasNot Called
      sessionStateHolder wasNot Called
    }
  }

  @Test
  fun `should activate other profile`() {
    // given
    val activeProfileId = 123L
    val newActiveProfileId = 234L

    val activeProfile = mockk<ProfileEntity> {
      every { id } returns activeProfileId
      every { active } returns true
    }
    every { profileRepository.findActiveProfile() } returns Single.just(activeProfile)
    val saveProfile = mockk<() -> Unit>()
    every { saveProfile() } returns Unit
    every { profileRepository.activateProfile(newActiveProfileId) } returns Completable.fromAction { saveProfile() }

    // when
    val testObserver = useCase.invoke(newActiveProfileId, false).test()

    // then
    testObserver.assertComplete()

    verify { profileRepository.findActiveProfile() }
    verify { profileRepository.activateProfile(newActiveProfileId) }
    verifyOrder {
      sessionStateHolder.handleEvent(any<SuplaClientEvent.ProfileSwitchStarted>())
      saveProfile()
      suplaCloudConfigHolder.clean()
      cloudApiTokenProvider.clean()
      sessionStateHolder.handleEvent(SuplaClientEvent.ProfileActivated)
    }
    confirmVerified(profileRepository)
  }

  @Test
  fun `should reactivate same profile with force`() {
    // given
    val activeProfileId = 123L
    val activeProfile = mockk<ProfileEntity> {
      every { id } returns activeProfileId
      every { active } returns true
    }
    every { profileRepository.findActiveProfile() } returns Single.just(activeProfile)
    every { profileRepository.activateProfile(activeProfileId) } returns Completable.complete()

    // when
    val testObserver = useCase.invoke(activeProfileId, true).test()

    // then
    testObserver.assertComplete()

    verify { profileRepository.findActiveProfile() }
    verify { profileRepository.activateProfile(activeProfileId) }
    verify {
      sessionStateHolder.handleEvent(any<SuplaClientEvent.ProfileSwitchStarted>())
      sessionStateHolder.handleEvent(SuplaClientEvent.ProfileActivated)
    }
    confirmVerified(profileRepository)
  }

  @Test
  fun `should activate profile even if no active profile found`() {
    // given
    val activeProfileId = 123L
    every { profileRepository.findActiveProfile() } returns Single.error(EmptyResultSetException(""))
    every { profileRepository.activateProfile(activeProfileId) } returns Completable.complete()

    // when
    val testObserver = useCase.invoke(activeProfileId, true).test()

    // then
    testObserver.assertComplete()

    verify { profileRepository.findActiveProfile() }
    verify { profileRepository.activateProfile(activeProfileId) }
    verify {
      sessionStateHolder.handleEvent(any<SuplaClientEvent.ProfileSwitchStarted>())
      sessionStateHolder.handleEvent(SuplaClientEvent.ProfileActivated)
    }
    confirmVerified(profileRepository)
  }

  @Test
  fun `should not activate profile when other error occurs`() {
    // given
    val activeProfileId = 123L
    val error = IllegalStateException()
    every { profileRepository.findActiveProfile() } returns Single.error(error)

    // when
    val testObserver = useCase.invoke(activeProfileId, true).test()

    // then
    testObserver.assertError(error)

    verify { profileRepository.findActiveProfile() }
    confirmVerified(profileRepository)
  }

  @Test
  fun `should finish the activation when the observer disposes during disconnect`() {
    val observer = TestObserver<Void>()
    every { profileRepository.findActiveProfile() } returns Single.error(EmptyResultSetException(""))
    every { sessionStateHolder.handleEvent(any<SuplaClientEvent.ProfileSwitchStarted>()) } answers {
      observer.dispose()
      firstArg<SuplaClientEvent.ProfileSwitchStarted>().onReady(null)
    }
    every { profileRepository.activateProfile(123L) } returns Completable.complete()

    useCase(123L).subscribe(observer)

    observer.assertNotComplete()
    verify { sessionStateHolder.handleEvent(SuplaClientEvent.ProfileActivated) }
  }

  @Test
  fun `should keep cloud data when saving the active profile fails`() {
    val error = IllegalStateException()
    every { profileRepository.findActiveProfile() } returns Single.error(EmptyResultSetException(""))
    every { profileRepository.activateProfile(123L) } returns Completable.error(error)
    every { sessionStateHolder.handleEvent(SuplaClientEvent.Error(SuplaClientState.Reason.ProfileSwitchFailed)) } just Runs

    useCase(123L).test().assertError(error)

    verify {
      sessionStateHolder.handleEvent(SuplaClientEvent.Error(SuplaClientState.Reason.ProfileSwitchFailed))
      suplaCloudConfigHolder wasNot Called
      cloudApiTokenProvider wasNot Called
    }
  }
}
