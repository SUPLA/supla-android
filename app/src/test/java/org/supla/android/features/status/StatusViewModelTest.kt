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

import io.mockk.MockKAnnotations
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.slot
import io.mockk.verify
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
import org.supla.android.core.networking.suplaclient.LocalNetworkPermission
import org.supla.android.core.networking.suplaclient.SuplaClientApi
import org.supla.android.core.networking.suplaclient.SuplaClientProvider
import org.supla.android.core.networking.suplaclient.SuplaClientStateHolder
import org.supla.android.core.permissions.PermissionsHelper
import org.supla.android.data.source.ProfileRepository
import org.supla.android.data.source.local.entity.ProfileEntity
import org.supla.android.lib.SuplaConst.SUPLA_RESULTCODE_BAD_CREDENTIALS
import org.supla.android.lib.SuplaConst.SUPLA_RESULTCODE_REGISTRATION_DISABLED
import org.supla.android.lib.SuplaRegisterError
import org.supla.android.tools.SuplaThreading
import org.supla.android.ui.dialogs.AuthorizationDialogState
import org.supla.android.usecases.client.AuthorizeUseCase
import org.supla.android.usecases.client.LoginUseCase
import org.supla.core.shared.data.model.suplaclient.SuplaClientEvent
import org.supla.core.shared.data.model.suplaclient.SuplaClientState
import org.supla.core.shared.infrastructure.localizedString

class StatusViewModelTest : BaseViewModelTest<StatusViewState, StatusViewEvent, StatusViewModel>(
  MockSchedulers.MOCKK
) {

  @get:Rule
  override val mainDispatcherRule = MainDispatcherRule()

  @MockK
  private lateinit var suplaClientStateHolder: SuplaClientStateHolder

  @MockK
  private lateinit var permissionsHelper: PermissionsHelper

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
    val error = SuplaClientState.Reason.RegisterError(registerError.ResultCode)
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
    val error = SuplaClientState.Reason.RegisterError(registerError.ResultCode)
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
    val request = slot<SuplaClientEvent.DisconnectRequested>()
    every { suplaClientStateHolder.handleEvent(capture(request)) } answers {}

    // when
    viewModel.onCancelAndGoToProfilesClick()

    // then
    assertThat(events).isEmpty()
    request.captured.onReady(null)
    assertThat(events).containsExactly(StatusViewEvent.NavigateToProfiles)
    assertThat(states).isEmpty()
  }

  @Test
  fun `should try again`() {
    // given
    every { suplaClientStateHolder.handleEvent(SuplaClientEvent.RetryRequested) } answers {}

    // when
    viewModel.onTryAgain()

    // then
    verify { suplaClientStateHolder.handleEvent(SuplaClientEvent.RetryRequested) }
    confirmVerified(suplaClientStateHolder)
  }

  @Test
  fun `should show initialization error when lock settings are unavailable`() {
    val failure = SuplaClientState.InitializationFailed
    every { suplaClientStateHolder.state() } returns Observable.just(failure)

    viewModel.onStart()

    assertThat(states).containsExactly(
      StatusViewState(
        viewType = StatusViewState.ViewType.INITIALIZATION_ERROR,
        errorDescription = localizedString(R.string.status_lock_settings_unavailable)
      )
    )
    assertThat(events).isEmpty()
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
  fun `should report when local network permission is granted`() {
    every { suplaClientStateHolder.handleEvent(SuplaClientEvent.LocalNetworkPermissionGranted) } answers {}

    viewModel.onLocalNetworkPermissionGranted()

    verify(exactly = 1) { suplaClientStateHolder.handleEvent(SuplaClientEvent.LocalNetworkPermissionGranted) }
  }

  @Test
  fun `should restart a blocked connection after permission is granted in settings`() {
    every { suplaClientStateHolder.stateOrNull() } returns
      SuplaClientState.Finished(SuplaClientState.Reason.LocalNetworkPermissionNeeded)
    every { suplaClientStateHolder.handleEvent(SuplaClientEvent.LocalNetworkPermissionGranted) } answers {}

    mockkObject(LocalNetworkPermission) {
      every { LocalNetworkPermission.status(permissionsHelper) } returns LocalNetworkPermission.Status.Granted
      viewModel.onResume()
    }

    verify(exactly = 1) { suplaClientStateHolder.handleEvent(SuplaClientEvent.LocalNetworkPermissionGranted) }
  }

  @Test
  fun `should keep waiting after returning from settings without permission`() {
    every { suplaClientStateHolder.stateOrNull() } returns
      SuplaClientState.Finished(SuplaClientState.Reason.LocalNetworkPermissionNeeded)

    mockkObject(LocalNetworkPermission) {
      every { LocalNetworkPermission.status(permissionsHelper) } returns LocalNetworkPermission.Status.Denied
      viewModel.onResume()
    }

    verify(exactly = 0) { suplaClientStateHolder.handleEvent(any<SuplaClientEvent>()) }
  }
}
