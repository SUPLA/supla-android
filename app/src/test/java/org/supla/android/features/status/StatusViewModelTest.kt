package org.supla.android.features.status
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

import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import io.mockk.MockKAnnotations
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.verify
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.core.Single
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.tuple
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.supla.android.R
import org.supla.android.core.BaseViewModelTest
import org.supla.android.core.MainDispatcherRule
import org.supla.android.core.infrastructure.WorkManagerProxy
import org.supla.android.core.networking.suplaclient.LocalNetworkPermission
import org.supla.android.core.networking.suplaclient.SuplaClientApi
import org.supla.android.core.networking.suplaclient.SuplaClientEvent
import org.supla.android.core.networking.suplaclient.SuplaClientProvider
import org.supla.android.core.networking.suplaclient.SuplaClientState
import org.supla.android.core.networking.suplaclient.SuplaClientStateHolder
import org.supla.android.core.networking.suplaclient.workers.InitializationWorker
import org.supla.android.core.permissions.PermissionsHelper
import org.supla.android.data.source.ProfileRepository
import org.supla.android.data.source.local.entity.ProfileEntity
import org.supla.android.lib.SuplaConst.SUPLA_RESULTCODE_BAD_CREDENTIALS
import org.supla.android.lib.SuplaConst.SUPLA_RESULTCODE_REGISTRATION_DISABLED
import org.supla.android.lib.SuplaRegisterError
import org.supla.android.tools.SuplaThreading
import org.supla.android.ui.dialogs.AuthorizationDialogState
import org.supla.android.usecases.client.AuthorizeUseCase
import org.supla.android.usecases.client.DisconnectUseCase
import org.supla.android.usecases.client.LoginUseCase
import org.supla.core.shared.infrastructure.localizedString

class StatusViewModelTest : BaseViewModelTest<StatusViewState, StatusViewEvent, StatusViewModel>(
  MockSchedulers.MOCKK
) {

  @get:Rule
  override val mainDispatcherRule = MainDispatcherRule()

  @MockK
  private lateinit var suplaClientStateHolder: SuplaClientStateHolder

  @MockK
  private lateinit var disconnectUseCase: DisconnectUseCase

  @MockK
  private lateinit var permissionsHelper: PermissionsHelper

  @MockK
  private lateinit var workManagerProxy: WorkManagerProxy

  @MockK
  private lateinit var suplaClientProvider: SuplaClientProvider

  @MockK
  private lateinit var profileRepository: ProfileRepository

  @MockK
  private lateinit var loginUseCase: LoginUseCase

  @MockK
  private lateinit var authorizeUseCase: AuthorizeUseCase

  @MockK
  override lateinit var threading: SuplaThreading

  @InjectMockKs
  override lateinit var viewModel: StatusViewModel

  @Before
  override fun setUp() {
    MockKAnnotations.init(this)
    super.setUp()
  }

  @Test
  fun `should navigate to main fragment when connected`() {
    // given
    every { suplaClientStateHolder.state() } returns Observable.just(SuplaClientState.Connected)

    // when
    viewModel.onStart()

    // then
    assertThat(events).containsExactly(StatusViewEvent.NavigateToMain)
    assertThat(states).isEmpty()
  }

  @Test
  fun `should show authorization dialog`() {
    // given
    val registerError = SuplaRegisterError()
    registerError.ResultCode = SUPLA_RESULTCODE_REGISTRATION_DISABLED
    val error = SuplaClientState.Reason.RegisterError(registerError)
    val finishedWithAuthNeeded = SuplaClientState.Finished(error)
    every { suplaClientStateHolder.state() } returns Observable.just(finishedWithAuthNeeded)

    val profile: ProfileEntity = mockk {
      every { email } returns "user@supla.org"
      every { isCloudAccount } returns true
    }
    every { profileRepository.findActiveProfile() } returns Single.just(profile)

    val suplaClient: SuplaClientApi = mockk {
      every { registered() } returns false
    }
    every { suplaClientProvider.provide() } returns suplaClient

    // when
    viewModel.onStart()

    // then
    val state = AuthorizationDialogState(
      userName = "user@supla.org",
      isCloudAccount = true,
      userNameEnabled = false
    )
    assertThat(events).isEmpty()
    assertThat(states)
      .extracting({ it.authorizationDialogState }, { it.viewType })
      .containsExactly(
        tuple(state, StatusViewState.ViewType.CONNECTING),
        tuple(state, StatusViewState.ViewType.ERROR)
      )
  }

  @Test
  fun `should show error without authorization dialog`() {
    // given
    val registerError = SuplaRegisterError()
    registerError.ResultCode = SUPLA_RESULTCODE_BAD_CREDENTIALS
    val error = SuplaClientState.Reason.RegisterError(registerError)
    val finishedWithAuthNeeded = SuplaClientState.Finished(error)
    every { suplaClientStateHolder.state() } returns Observable.just(finishedWithAuthNeeded)

    // when
    viewModel.onStart()

    // then
    assertThat(events).isEmpty()
    assertThat(states)
      .extracting({ it.authorizationDialogState }, { it.viewType })
      .containsExactly(
        tuple(null, StatusViewState.ViewType.ERROR)
      )
  }

  @Test
  fun `should show initialization`() {
    // given
    val state = StatusViewState(viewType = StatusViewState.ViewType.ERROR)
    viewModel.setState(state)
    every { suplaClientStateHolder.state() } returns Observable.just(SuplaClientState.Initialization())

    // when
    viewModel.onStart()

    // then
    assertThat(events).isEmpty()
    assertThat(states).containsExactly(
      state,
      StatusViewState(
        viewType = StatusViewState.ViewType.CONNECTING,
        stateText = StatusViewStateText.INITIALIZING
      )
    )
  }

  @Test
  fun `should show connecting`() {
    // given
    every { suplaClientStateHolder.state() } returns Observable.just(SuplaClientState.Connecting())

    // when
    viewModel.onStart()

    // then
    assertThat(events).isEmpty()
    assertThat(states).containsExactly(
      StatusViewState(
        viewType = StatusViewState.ViewType.CONNECTING,
        stateText = StatusViewStateText.CONNECTING
      )
    )
  }

  @Test
  fun `should show disconnecting`() {
    // given
    every { suplaClientStateHolder.state() } returns Observable.just(SuplaClientState.Disconnecting())

    // when
    viewModel.onStart()

    // then
    assertThat(events).isEmpty()
    assertThat(states).containsExactly(
      StatusViewState(
        viewType = StatusViewState.ViewType.CONNECTING,
        stateText = StatusViewStateText.DISCONNECTING
      )
    )
  }

  @Test
  fun `should disconnect and open profiles when connecting`() {
    // given
    every { disconnectUseCase.invoke() } returns Completable.complete()

    // when
    viewModel.onCancelAndGoToProfilesClick()

    // then
    assertThat(events).containsExactly(StatusViewEvent.NavigateToProfiles)
    assertThat(states).isEmpty()
  }

  @Test
  fun `should try again`() {
    // given
    every { suplaClientStateHolder.stateOrNull() } returns SuplaClientState.Finished()
    every { suplaClientStateHolder.handleEvent(SuplaClientEvent.Initialized) } answers {}

    // when
    viewModel.onTryAgain()

    // then
    verify {
      suplaClientStateHolder.stateOrNull()
      suplaClientStateHolder.handleEvent(SuplaClientEvent.Initialized)
    }
    confirmVerified(suplaClientStateHolder)
  }

  @Test
  fun `should retry initialization instead of reconnecting when lock settings are unavailable`() {
    val failure = SuplaClientState.InitializationFailed(started = true)
    val workRequest: OneTimeWorkRequest = mockk()
    every { suplaClientStateHolder.state() } returns Observable.just(failure)
    every { suplaClientStateHolder.stateOrNull() } returnsMany listOf(failure, SuplaClientState.Initialization(started = true))
    every { suplaClientStateHolder.retryInitialization() } returns true
    every { workManagerProxy.enqueueUniqueWork(InitializationWorker.NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, workRequest) } answers {}

    mockkObject(InitializationWorker) {
      every { InitializationWorker.build() } returns workRequest
      viewModel.onStart()
      viewModel.onTryAgain()
      viewModel.onTryAgain()
    }

    assertThat(states).containsExactly(
      StatusViewState(
        viewType = StatusViewState.ViewType.INITIALIZATION_ERROR,
        errorDescription = localizedString(R.string.status_lock_settings_unavailable)
      )
    )
    assertThat(events).isEmpty()
    verify(exactly = 1) {
      suplaClientStateHolder.retryInitialization()
      workManagerProxy.enqueueUniqueWork(InitializationWorker.NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, workRequest)
    }
    verify(exactly = 0) { suplaClientStateHolder.handleEvent(any()) }
  }

  @Test
  fun `should show local network permission action when connection needs it`() {
    every { suplaClientStateHolder.state() } returns
      Observable.just(SuplaClientState.Finished(SuplaClientState.Reason.LocalNetworkPermissionNeeded))

    viewModel.onStart()

    assertThat(states).containsExactly(
      StatusViewState(
        viewType = StatusViewState.ViewType.LOCAL_NETWORK_PERMISSION_NEEDED,
        errorDescription = localizedString(R.string.status_local_network_permission_needed)
      )
    )
  }

  @Test
  fun `should restart a blocked connection after permission is granted`() {
    every { suplaClientStateHolder.stateOrNull() } returns
      SuplaClientState.Finished(SuplaClientState.Reason.LocalNetworkPermissionNeeded)
    every { suplaClientStateHolder.handleEvent(SuplaClientEvent.Initialized) } answers {}

    viewModel.onLocalNetworkPermissionGranted()

    verify(exactly = 1) { suplaClientStateHolder.handleEvent(SuplaClientEvent.Initialized) }
  }

  @Test
  fun `should not restart a connection that is already running`() {
    every { suplaClientStateHolder.stateOrNull() } returns SuplaClientState.Connecting()

    viewModel.onLocalNetworkPermissionGranted()

    verify(exactly = 0) { suplaClientStateHolder.handleEvent(any()) }
  }

  @Test
  fun `should restart a blocked connection after permission is granted in settings`() {
    every { suplaClientStateHolder.stateOrNull() } returns
      SuplaClientState.Finished(SuplaClientState.Reason.LocalNetworkPermissionNeeded)
    every { suplaClientStateHolder.handleEvent(SuplaClientEvent.Initialized) } answers {}

    mockkObject(LocalNetworkPermission) {
      every { LocalNetworkPermission.status(permissionsHelper) } returns LocalNetworkPermission.Status.Granted
      viewModel.onResume()
    }

    verify(exactly = 1) { suplaClientStateHolder.handleEvent(SuplaClientEvent.Initialized) }
  }

  @Test
  fun `should keep waiting after returning from settings without permission`() {
    every { suplaClientStateHolder.stateOrNull() } returns
      SuplaClientState.Finished(SuplaClientState.Reason.LocalNetworkPermissionNeeded)

    mockkObject(LocalNetworkPermission) {
      every { LocalNetworkPermission.status(permissionsHelper) } returns LocalNetworkPermission.Status.Denied
      viewModel.onResume()
    }

    verify(exactly = 0) { suplaClientStateHolder.handleEvent(any()) }
  }
}
