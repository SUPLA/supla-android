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

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.reactivex.rxjava3.core.Single
import kotlinx.coroutines.launch
import org.supla.android.R
import org.supla.android.core.ui.BaseViewModel
import org.supla.android.data.source.ProfileRepository
import org.supla.android.extensions.subscribeBy
import org.supla.android.features.deleteaccountweb.DeleteAccountWebFragment
import org.supla.android.tools.SuplaThreading
import org.supla.android.ui.dialogs.AlertDialogState
import org.supla.android.usecases.profile.LoadProfileWithCredentialsUseCase
import org.supla.android.usecases.profile.ProfileDto
import org.supla.android.usecases.profile.ProfileSessionManager
import org.supla.android.usecases.profile.ProfileWithCredentials
import org.supla.android.usecases.profile.SaveProfileUseCase
import javax.inject.Inject

@HiltViewModel
class CreateAccountViewModel @Inject constructor(
  private val loadProfileWithCredentialsUseCase: LoadProfileWithCredentialsUseCase,
  private val profileSessionManager: ProfileSessionManager,
  private val profileRepository: ProfileRepository,
  threading: SuplaThreading
) : BaseViewModel<CreateAccountViewState, CreateAccountViewEvent>(CreateAccountViewState(), threading), CreateAccountViewScope {

  private var profileId: Long? = null
  private var firstProfile = false

  fun onCreate(profileId: Long?, firstProfile: Boolean) {
    this.profileId = profileId
    this.firstProfile = firstProfile
    loadProfile(profileId)
  }

  fun onBack() {
    if (!currentState().loading) sendEvent(CreateAccountViewEvent.Close)
  }

  override fun onSave() = saveProfile(profileId)

  override fun removeProfileLocally() {
    profileId?.let { id ->
      updateState { state ->
        state.copy(
          loading = true,
          showRemoveAccountDialog = false
        )
      }
      profileSessionManager.deleteProfile(
        id = id,
        onSuccess = {
          updateState { state -> state.copy(loading = false) }
          if (it.noAccountsRegistered) {
            sendEvent(CreateAccountViewEvent.RestartFlow)
          } else {
            sendEvent(CreateAccountViewEvent.Close)
          }
        },
        onError = {
          updateState {
            it.copy(
              loading = false,
              alertState = alertState(
                title = R.string.form_error,
                message = R.string.form_profile_removal_failure
              )
            )
          }
        }
      )
    }
  }

  override fun removeProfileWithCloud() {
    profileId?.let { id ->
      updateState { state ->
        state.copy(
          loading = true,
          showRemoveAccountDialog = false
        )
      }
      profileSessionManager.deleteProfile(
        id = id,
        onSuccess = {
          updateState { state -> state.copy(loading = false) }

          val destination = if (it.noAccountsRegistered) {
            DeleteAccountWebFragment.EndDestination.RESTART
          } else {
            DeleteAccountWebFragment.EndDestination.CLOSE
          }

          sendEvent(CreateAccountViewEvent.NavigateToWebRemoval(it.serverAddress, destination))
        },
        onError = {
          updateState {
            it.copy(
              loading = false,
              alertState = alertState(
                title = R.string.form_error,
                message = R.string.form_profile_removal_failure
              )
            )
          }
        }
      )
    }
  }

  override fun hideRemoveAccountDialog() {
    updateState { it.copy(showRemoveAccountDialog = false) }
  }

  fun loadProfile(profileId: Long?) {
    profileRepository.findAllProfiles()
      .attach()
      .subscribeBy(
        onNext = { profiles ->
          updateState {
            it.copy(
              profileNameVisible = profiles.isNotEmpty(),
              deleteButtonVisible = profiles.isNotEmpty() && profileId != null
            )
          }
        }
      )
      .disposeBySelf()

    if (profileId != null) {
      viewModelScope.launch {
        this@CreateAccountViewModel.threading.io { loadProfileWithCredentialsUseCase(profileId) }?.let {
          this@CreateAccountViewModel.threading.ui { onProfileLoaded(it) }
        }
      }
    }
  }

  private fun onProfileLoaded(profileWithCredentials: ProfileWithCredentials) = profileWithCredentials.profileEntity.apply {
    updateState {
      it.copy(
        advancedMode = advancedMode,
        accountName = name,
        emailAddress = email,
        authorizeByEmail = emailAuth,
        autoServerAddress = serverAutoDetect,
        emailAddressServer = serverForEmail,
        accessIdentifier = accessId.toAccessIdentifierString(),
        accessIdentifierPassword = profileWithCredentials.profileCredentials.accessIdPassword,
        accessIdentifierServer = serverForAccessId
      )
    }
  }

  override fun changeMode(advancedMode: Boolean) {
    updateState { it.copy(advancedMode = advancedMode) }

    if (!advancedMode && (!currentState().authorizeByEmail || !currentState().autoServerAddress)) {
      updateState {
        it.copy(
          advancedMode = true,
          alertState = alertState(
            title = R.string.basic_profile_warning,
            message = R.string.basic_config_unavailable,
          )
        )
      }
    }
  }

  override fun changeProfileName(profileName: String) {
    updateState { it.copy(accountName = profileName) }
  }

  override fun changeEmail(email: String) {
    updateState { it.copy(emailAddress = email) }
  }

  override fun changeAuthorizeByEmail(authorizeByEmail: Boolean) {
    updateState { it.copy(authorizeByEmail = authorizeByEmail) }
  }

  override fun changeEmailAddressServer(server: String) {
    updateState { it.copy(emailAddressServer = server) }
  }

  override fun changeAccessIdentifier(identifier: String) {
    updateState { it.copy(accessIdentifier = identifier) }
  }

  override fun changeAccessIdentifierPassword(password: String) {
    updateState { it.copy(accessIdentifierPassword = password) }
  }

  override fun changeAccessIdentifierServer(server: String) {
    updateState { it.copy(accessIdentifierServer = server) }
  }

  override fun createAccount() {
    sendEvent(CreateAccountViewEvent.NavigateToCreateAccount)
  }

  override fun toggleServerAutoDiscovery() {
    val currentState = currentState()
    val newState =
      if (currentState.autoServerAddress && currentState.emailAddressServer == "" && currentState.emailAddress.isNotEmpty()) {
        currentState.copy(
          autoServerAddress = false,
          emailAddressServer = currentState.emailAddress.substringAfter("@")
        )
      } else if (currentState.autoServerAddress) {
        currentState.copy(autoServerAddress = false)
      } else {
        currentState.copy(
          autoServerAddress = true,
          emailAddressServer = ""
        )
      }

    updateState { newState }
  }

  fun saveProfile(profileId: Long?) {
    getSaveSingle(profileId)
      .flatMapCompletable(profileSessionManager::saveProfile)
      .attach()
      .subscribeBy(
        onComplete = { sendEvent(if (firstProfile) CreateAccountViewEvent.NavigateToStatus else CreateAccountViewEvent.Close) },
        onError = this::handleSaveError
      )
      .disposeBySelf()
  }

  override fun setLoading(loading: Boolean) {
    updateState { it.copy(loading = loading) }
  }

  private fun getSaveSingle(profileId: Long?): Single<ProfileDto> =
    if (profileId == null) {
      Single.just(currentState().toProfileDto())
    } else {
      profileRepository.findProfile(profileId)
        .map { currentState().profileDtoFrom(it) }
    }

  private fun handleSaveError(error: Throwable) {
    val message = when (error) {
      is SaveProfileUseCase.SaveAccountException.EmptyName ->
        R.string.form_profile_name_missing
      is SaveProfileUseCase.SaveAccountException.DuplicatedName ->
        R.string.form_profile_duplicate
      is SaveProfileUseCase.SaveAccountException.DataIncomplete ->
        R.string.form_profile_required_data_missing
      else -> R.string.general_failure
    }

    updateState {
      it.copy(alertState = alertState(title = R.string.form_error, message = message))
    }
  }

  override fun onDeleteProfile() {
    updateState { it.copy(showRemoveAccountDialog = true) }
  }

  override fun hideAlertDialog() {
    updateState { it.copy(alertState = null) }
  }

  fun deleteProfile(profileId: Long?) {
    profileId?.let { id ->
      setLoading(true)
      profileSessionManager.deleteProfile(
        id = id,
        onSuccess = {
          updateState { state ->
            state.copy(
              loading = false,
              showRemoveAccountDialog = false
            )
          }

          if (it.noAccountsRegistered) {
            sendEvent(CreateAccountViewEvent.RestartFlow)
          } else {
            sendEvent(CreateAccountViewEvent.Close)
          }
        },
        onError = {
          updateState {
            it.copy(
              loading = false,
              alertState = alertState(
                title = R.string.form_error,
                message = R.string.form_profile_removal_failure
              )
            )
          }
        }
      )
    }
  }

  private fun Int.toAccessIdentifierString(): String = if (this == 0) {
    ""
  } else {
    this.toString()
  }
}

private fun alertState(
  title: Int,
  message: Int
): AlertDialogState =
  AlertDialogState(
    title = title,
    message = message,
    positiveButtonTitle = android.R.string.ok,
    negativeButtonTitle = null
  )
