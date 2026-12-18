package org.supla.android.features.createaccount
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

import androidx.annotation.StringRes
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import io.mockk.MockKAnnotations
import io.mockk.coEvery
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.core.Single
import org.assertj.core.api.Assertions.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.junit.MockitoJUnitRunner
import org.supla.android.R
import org.supla.android.core.BaseViewModelTest
import org.supla.android.core.MainDispatcherRule
import org.supla.android.data.model.settings.ProfileCredentials
import org.supla.android.data.source.ProfileRepository
import org.supla.android.data.source.local.entity.ProfileEntity
import org.supla.android.features.deleteaccountweb.DeleteAccountWebFragment
import org.supla.android.testhelpers.extensions.mock
import org.supla.android.testhelpers.extensions.mockWithEmail
import org.supla.android.tools.SuplaThreading
import org.supla.android.ui.dialogs.AlertDialogState
import org.supla.android.usecases.profile.LoadProfileWithCredentialsUseCase
import org.supla.android.usecases.profile.ProfileDto
import org.supla.android.usecases.profile.ProfileSessionManager
import org.supla.android.usecases.profile.ProfileWithCredentials
import org.supla.android.usecases.profile.SaveProfileUseCase

@RunWith(MockitoJUnitRunner::class)
class CreateAccountViewModelTest : BaseViewModelTest<CreateAccountViewState, CreateAccountViewEvent, CreateAccountViewModel>(
  MockSchedulers.MOCKK
) {

  @get:Rule
  var instantTaskExecutorRule = InstantTaskExecutorRule()

  @get:Rule
  override val mainDispatcherRule = MainDispatcherRule()

  @MockK
  private lateinit var loadProfileWithCredentialsUseCase: LoadProfileWithCredentialsUseCase

  @MockK
  private lateinit var profileSessionManager: ProfileSessionManager

  @MockK
  private lateinit var profileRepository: ProfileRepository

  @MockK
  override lateinit var threading: SuplaThreading

  @InjectMockKs
  override lateinit var viewModel: CreateAccountViewModel

  @Before
  override fun setUp() {
    MockKAnnotations.init(this)
    super.setUp()
  }

  @Test
  fun `should only update state when creating new profile`() {
    // given
    every { profileRepository.findAllProfiles() } returns Observable.just(listOf(mockk()))
    // when
    viewModel.onCreate(profileId = null, firstProfile = false)

    // then
    assertThat(states).containsExactly(
      CreateAccountViewState(profileNameVisible = true)
    )
    assertThat(events).isEmpty()
  }

  @Test
  fun `should load profile and update state according to profile`() {
    // given
    val profileId = 123L
    val accessIdPassword = "*****"
    val profile = ProfileEntity.mock(accessId = 12345)
    val credentials: ProfileCredentials = mockk {
      every { this@mockk.accessIdPassword } returns accessIdPassword
    }

    every { profileRepository.findAllProfiles() } returns Observable.just(listOf())
    coEvery { loadProfileWithCredentialsUseCase.invoke(profileId) } returns ProfileWithCredentials(profile, credentials)

    // when
    viewModel.onCreate(profileId, firstProfile = false)

    // then
    assertThat(states).containsExactly(
      CreateAccountViewState(
        profileNameVisible = false,
        deleteButtonVisible = false,
        advancedMode = profile.advancedMode,
        accountName = profile.name,
        emailAddress = profile.email,
        authorizeByEmail = profile.emailAuth,
        autoServerAddress = profile.serverAutoDetect,
        emailAddressServer = profile.serverForEmail,
        accessIdentifier = profile.accessId.toString(),
        accessIdentifierPassword = accessIdPassword,
        accessIdentifierServer = profile.serverForAccessId
      )
    )
    assertThat(events).isEmpty()
  }

  @Test
  fun `should change mode to advanced and back to basic`() {
    // when
    viewModel.changeMode(advancedMode = true)
    viewModel.changeMode(advancedMode = false)

    // then
    assertThat(states).containsExactly(
      CreateAccountViewState(advancedMode = true),
      CreateAccountViewState()
    )
    assertThat(events).isEmpty()
  }

  @Test
  fun `should not change mode to basic, when authorize by id`() {
    // given
    viewModel.changeMode(advancedMode = true)
    viewModel.changeAuthorizeByEmail(false)

    // when
    viewModel.changeMode(advancedMode = false)

    // then
    assertThat(states).containsExactly(
      CreateAccountViewState(advancedMode = true),
      CreateAccountViewState(advancedMode = true, authorizeByEmail = false),
      CreateAccountViewState(advancedMode = false, authorizeByEmail = false),
      CreateAccountViewState(
        advancedMode = true,
        authorizeByEmail = false,
        alertState = alertState(R.string.basic_profile_warning, R.string.basic_config_unavailable)
      )
    )
    assertThat(events).isEmpty()
  }

  @Test
  fun `should not change mode to basic, when server automatic detection disabled`() {
    // given
    viewModel.changeMode(advancedMode = true)
    viewModel.toggleServerAutoDiscovery()

    // when
    viewModel.changeMode(advancedMode = false)

    // then
    assertThat(states).containsExactly(
      CreateAccountViewState(advancedMode = true),
      CreateAccountViewState(advancedMode = true, autoServerAddress = false),
      CreateAccountViewState(advancedMode = false, autoServerAddress = false),
      CreateAccountViewState(
        advancedMode = true,
        autoServerAddress = false,
        alertState = alertState(R.string.basic_profile_warning, R.string.basic_config_unavailable)
      )
    )
    assertThat(events).isEmpty()
  }

  @Test
  fun `should change profile name`() {
    // given
    val newName = "new name"

    // when
    viewModel.changeProfileName(newName)

    // then
    assertThat(states).containsExactly(
      CreateAccountViewState(accountName = newName)
    )
    assertThat(events).isEmpty()
  }

  @Test
  fun `should change profile email`() {
    // given
    val email = "new email"

    // when
    viewModel.changeEmail(email)

    // then
    assertThat(states).containsExactly(
      CreateAccountViewState(emailAddress = email)
    )
    assertThat(events).isEmpty()
  }

  @Test
  fun `should change authorization type`() {
    // when
    viewModel.changeAuthorizeByEmail(false)

    // then
    assertThat(states).containsExactly(
      CreateAccountViewState(authorizeByEmail = false)
    )
    assertThat(events).isEmpty()
  }

  @Test
  fun `should change email server address`() {
    // given
    val address = "some.supla.org"

    // when
    viewModel.changeEmailAddressServer(address)

    // then
    assertThat(states).containsExactly(
      CreateAccountViewState(emailAddressServer = address)
    )
    assertThat(events).isEmpty()
  }

  @Test
  fun `should change access identifier`() {
    // given
    val id = "12334"

    // when
    viewModel.changeAccessIdentifier(id)

    // then
    assertThat(states).containsExactly(
      CreateAccountViewState(accessIdentifier = id)
    )
    assertThat(events).isEmpty()
  }

  @Test
  fun `should change access identifier password`() {
    // given
    val password = "pass"

    // when
    viewModel.changeAccessIdentifierPassword(password)

    // then
    assertThat(states).containsExactly(
      CreateAccountViewState(accessIdentifierPassword = password)
    )
    assertThat(events).isEmpty()
  }

  @Test
  fun `should change access identifier server`() {
    // given
    val server = "some-server.supla.org"

    // when
    viewModel.changeAccessIdentifierServer(server)

    // then
    assertThat(states).containsExactly(
      CreateAccountViewState(accessIdentifierServer = server)
    )
    assertThat(events).isEmpty()
  }

  @Test
  fun `should navigate to create account`() {
    // when
    viewModel.createAccount()

    // then
    assertThat(states).isEmpty()
    assertThat(events).containsExactly(
      CreateAccountViewEvent.NavigateToCreateAccount
    )
  }

  @Test
  fun `should update server address when auto discovery gets disabled`() {
    // given
    viewModel.changeEmail("some@test.supla.org")

    // when
    viewModel.toggleServerAutoDiscovery()

    // then
    assertThat(states).containsExactly(
      CreateAccountViewState(emailAddress = "some@test.supla.org"),
      CreateAccountViewState(
        emailAddress = "some@test.supla.org",
        autoServerAddress = false,
        emailAddressServer = "test.supla.org"
      )
    )
    assertThat(events).isEmpty()
  }

  @Test
  fun `should clean server address when discovery gets enabled`() {
    // given
    viewModel.toggleServerAutoDiscovery()
    viewModel.changeEmailAddressServer("test.supla.org")

    // when
    viewModel.toggleServerAutoDiscovery()

    // then
    assertThat(states).containsExactly(
      CreateAccountViewState(autoServerAddress = false),
      CreateAccountViewState(autoServerAddress = false, emailAddressServer = "test.supla.org"),
      CreateAccountViewState(autoServerAddress = true)
    )
    assertThat(events).isEmpty()
  }

  @Test
  fun `should save first profile and navigate to status`() {
    // given
    val profileSlot = slot<ProfileDto>()
    every { profileSessionManager.saveProfile(capture(profileSlot)) } returns Completable.complete()
    every { profileRepository.findAllProfiles() } returns Observable.just(listOf())

    val email = "test@supla.org"
    viewModel.onCreate(profileId = null, firstProfile = true)
    viewModel.changeEmail(email)

    // when
    viewModel.onSave()

    // then
    assertThat(states).containsExactly(
      CreateAccountViewState(emailAddress = email)
    )
    assertThat(events).containsExactly(CreateAccountViewEvent.NavigateToStatus)

    verify {
      profileSessionManager.saveProfile(any())
    }
    assertThat(profileSlot.captured.active).isFalse
    assertThat(profileSlot.captured.name).isEmpty()
    assertThat(profileSlot.captured.emailAuth).isTrue
    assertThat(profileSlot.captured.email).isEqualTo(email)
    assertThat(profileSlot.captured.advancedMode).isFalse
  }

  @Test
  fun `should pass changes to the session manager`() {
    // given
    val profileId = 123L
    val newName = "new name"

    val profile = ProfileEntity.mockWithEmail()
    val profileCredentials: ProfileCredentials = mockk { every { accessIdPassword } returns "" }
    every { profileRepository.findProfile(profileId) } returns Single.just(profile)
    every { profileRepository.findAllProfiles() } returns Observable.just(listOf(mockk()))
    coEvery { loadProfileWithCredentialsUseCase.invoke(profileId) } returns ProfileWithCredentials(profile, profileCredentials)

    val profileSlot = slot<ProfileDto>()
    every { profileSessionManager.saveProfile(capture(profileSlot)) } returns Completable.complete()

    // when
    viewModel.onCreate(profileId, firstProfile = false)
    viewModel.changeProfileName(newName)
    viewModel.onSave()

    // then
    val state = CreateAccountViewState(profileNameVisible = true, deleteButtonVisible = true)
    assertThat(states).containsExactly(
      state,
      state.copy(emailAddress = profile.email, accountName = profile.name),
      state.copy(emailAddress = profile.email, accountName = newName)
    )
    assertThat(events).containsExactly(
      CreateAccountViewEvent.Close
    )

    verify {
      profileSessionManager.saveProfile(any())
    }
    assertThat(profileSlot.captured.active).isFalse
    assertThat(profileSlot.captured.name).isEqualTo(newName)
    assertThat(profileSlot.captured.emailAuth).isTrue
    assertThat(profileSlot.captured.advancedMode).isFalse
  }

  @Test
  fun `should show empty name dialog`() {
    testSaveFailure(
      Completable.error(SaveProfileUseCase.SaveAccountException.EmptyName()),
      R.string.form_profile_name_missing
    )
  }

  @Test
  fun `should show duplicated name dialog`() {
    testSaveFailure(
      Completable.error(SaveProfileUseCase.SaveAccountException.DuplicatedName()),
      R.string.form_profile_duplicate
    )
  }

  @Test
  fun `should show incomplete data dialog`() {
    testSaveFailure(
      Completable.error(SaveProfileUseCase.SaveAccountException.DataIncomplete()),
      R.string.form_profile_required_data_missing
    )
  }

  @Test
  fun `should show unknown error dialog`() {
    testSaveFailure(
      Completable.error(Exception()),
      R.string.general_failure
    )
  }

  private fun testSaveFailure(saveResult: Completable, @StringRes expectedMessage: Int) {
    // given
    every { profileRepository.findAllProfiles() } returns Observable.just(listOf(mockk()))

    val profileId = 123L
    val profile = ProfileEntity.mockWithEmail()
    every { profileRepository.findProfile(profileId) } returns Single.just(profile)

    val profileSlot = slot<ProfileDto>()
    every { profileSessionManager.saveProfile(capture(profileSlot)) } returns saveResult

    val credentials: ProfileCredentials = mockk {
      every { accessIdPassword } returns ""
    }

    coEvery { loadProfileWithCredentialsUseCase.invoke(profileId) } returns ProfileWithCredentials(profile, credentials)

    // when
    viewModel.onCreate(profileId, firstProfile = false)
    viewModel.onSave()

    // then
    val state = CreateAccountViewState(profileNameVisible = true, deleteButtonVisible = true)
    val loadedState = state.copy(emailAddress = profile.email, accountName = profile.name)
    assertThat(states).containsExactly(
      state,
      loadedState,
      loadedState.copy(alertState = alertState(R.string.form_error, expectedMessage))
    )
    assertThat(events).isEmpty()
    verify {
      profileSessionManager.saveProfile(profileSlot.captured)
    }
  }

  @Test
  fun `should delete profile and close screen`() {
    localDeleteTest(noAccountsRegistered = false, CreateAccountViewEvent.Close)
  }

  @Test
  fun `should delete profile and restart`() {
    localDeleteTest(noAccountsRegistered = true, CreateAccountViewEvent.RestartFlow)
  }

  private fun localDeleteTest(noAccountsRegistered: Boolean, event: CreateAccountViewEvent) {
    // given
    val profileId = 123L
    every { profileSessionManager.deleteProfile(profileId, any(), any()) } answers {
      secondArg<(ProfileSessionManager.RemovalResult) -> Unit>().invoke(
        ProfileSessionManager.RemovalResult(
          serverAddress = "",
          noAccountsRegistered = noAccountsRegistered
        )
      )
    }

    val state = openProfileForRemoval(profileId)

    // when
    viewModel.removeProfileLocally()

    // then
    assertThat(states).containsExactly(
      state.copy(loading = true, showRemoveAccountDialog = false),
      state.copy(showRemoveAccountDialog = false)
    )
    assertThat(events).containsExactly(event)

    verify { profileSessionManager.deleteProfile(profileId, any(), any()) }
  }

  @Test
  fun `should delete profile and navigate to web removal`() {
    val serverAddress = "beta-cloud.supla.org"
    localAndWebDeleteTest(
      serverAddress = serverAddress,
      noAccountsRegistered = false,
      CreateAccountViewEvent.NavigateToWebRemoval(
        serverAddress,
        DeleteAccountWebFragment.EndDestination.CLOSE
      )
    )
  }

  @Test
  fun `should delete profile and navigate to web removal with restart`() {
    localAndWebDeleteTest(
      serverAddress = "",
      noAccountsRegistered = true,
      CreateAccountViewEvent.NavigateToWebRemoval(
        serverAddress = "",
        DeleteAccountWebFragment.EndDestination.RESTART
      )
    )
  }

  private fun localAndWebDeleteTest(serverAddress: String, noAccountsRegistered: Boolean, event: CreateAccountViewEvent) {
    // given
    val profileId = 123L
    every { profileSessionManager.deleteProfile(profileId, any(), any()) } answers {
      secondArg<(ProfileSessionManager.RemovalResult) -> Unit>().invoke(
        ProfileSessionManager.RemovalResult(
          serverAddress = serverAddress,
          noAccountsRegistered = noAccountsRegistered
        )
      )
    }

    val state = openProfileForRemoval(profileId)

    // when
    viewModel.removeProfileWithCloud()

    // then
    assertThat(states).containsExactly(
      state.copy(loading = true, showRemoveAccountDialog = false),
      state.copy(showRemoveAccountDialog = false)
    )
    assertThat(events).containsExactly(event)
    verify { profileSessionManager.deleteProfile(profileId, any(), any()) }
  }

  private fun openProfileForRemoval(profileId: Long): CreateAccountViewState {
    every { profileRepository.findAllProfiles() } returns Observable.just(listOf(mockk()))
    coEvery { loadProfileWithCredentialsUseCase.invoke(profileId) } returns null
    viewModel.onCreate(profileId, firstProfile = false)
    viewModel.onDeleteProfile()

    val state = CreateAccountViewState(profileNameVisible = true, deleteButtonVisible = true, showRemoveAccountDialog = true)
    assertThat(states.last()).isEqualTo(state)
    states.clear()
    return state
  }

  private fun alertState(@StringRes title: Int, @StringRes message: Int) = AlertDialogState(
    title = title,
    message = message,
    positiveButtonTitle = android.R.string.ok,
    negativeButtonTitle = null
  )

  @Test
  fun `back emits close`() {
    viewModel.onBack()

    assertThat(events).containsExactly(CreateAccountViewEvent.Close)
  }
}
