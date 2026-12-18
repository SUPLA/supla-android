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

import android.annotation.SuppressLint
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.supla.android.R
import org.supla.android.core.ui.theme.Distance
import org.supla.android.core.ui.theme.SuplaTheme
import org.supla.android.main.scaffold.LocalScaffoldPadding
import org.supla.android.tools.SuplaPreview
import org.supla.android.tools.SuplaPreviewLandscape
import org.supla.android.ui.extensions.ifFalse
import org.supla.android.ui.extensions.ifTrue
import org.supla.android.ui.extensions.isPhoneLandscape
import org.supla.android.ui.views.SegmentedComponent
import org.supla.android.ui.views.SegmentedComponentItem
import org.supla.android.ui.views.Switch
import org.supla.android.ui.views.buttons.Button
import org.supla.android.ui.views.buttons.TextButton
import org.supla.android.ui.views.forms.Checkbox
import org.supla.android.ui.views.forms.Error
import org.supla.android.ui.views.forms.InfoMessage
import org.supla.android.ui.views.forms.TextField
import org.supla.android.ui.views.forms.TextFieldLabel
import org.supla.android.ui.views.texts.HeadlineMedium
import org.supla.core.shared.infrastructure.LocalizedString
import org.supla.core.shared.infrastructure.localizedString

interface CreateAccountViewScope {
  fun changeMode(advancedMode: Boolean)
  fun changeProfileName(profileName: String)
  fun changeEmail(email: String)
  fun changeAuthorizeByEmail(authorizeByEmail: Boolean)
  fun changeEmailAddressServer(server: String)
  fun changeAccessIdentifier(identifier: String)
  fun changeAccessIdentifierPassword(password: String)
  fun changeAccessIdentifierServer(server: String)
  fun toggleServerAutoDiscovery()
  fun createAccount()
  fun onSave()
  fun onDeleteProfile()
  fun hideAlertDialog()
  fun removeProfileLocally()
  fun removeProfileWithCloud()
  fun hideRemoveAccountDialog()
}

@Composable
fun CreateAccountViewScope.View(state: CreateAccountViewState) {
  if (LocalConfiguration.current.isPhoneLandscape) {
    LandscapeView(state)
  } else {
    PortraitView(state)
  }

  state.alertState?.Dialog(
    onPositiveClick = ::hideAlertDialog,
    onDismiss = ::hideAlertDialog
  )
  state.showRemoveAccountDialog.ifTrue {
    RemoveProfileDialog(
      onDismiss = ::hideRemoveAccountDialog,
      onDeleteLocally = ::removeProfileLocally,
      onDeleteWithCloud = ::removeProfileWithCloud
    )
  }
}

@Composable
fun CreateAccountViewScope.PortraitView(state: CreateAccountViewState) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .consumeWindowInsets(LocalScaffoldPadding.current)
      .imePadding()
      .verticalScroll(rememberScrollState())
      .padding(Distance.default),
    verticalArrangement = Arrangement.spacedBy(Distance.small)
  ) {
    AdvancedSwitch(
      checked = state.advancedMode,
      enabled = !state.loading,
      modifier = Modifier
        .align(Alignment.End)
        .padding(bottom = Distance.default)
    )

    Header(Modifier.align(Alignment.CenterHorizontally))

    if (state.profileNameVisible) {
      ProfileField(R.string.profile_name_label, state.accountName, ::changeProfileName, enabled = !state.loading)
    }
    if (state.advancedMode) {
      SegmentedComponent(
        items = AuthenticationMethod.entries,
        modifier = Modifier.fillMaxWidth(),
        activeItem = if (state.authorizeByEmail) AuthenticationMethod.EMAIL else AuthenticationMethod.ACCESS_ID,
        enabled = !state.loading,
        onClick = { changeAuthorizeByEmail(it == AuthenticationMethod.EMAIL) }
      )
    }

    if (!state.advancedMode || state.authorizeByEmail) {
      ProfileField(R.string.email, state.emailAddress, ::changeEmail, !state.loading, keyboardType = KeyboardType.Email)
      if (state.advancedMode) {
        ServerData(state)
      }
    } else {
      AccessIdentifierData(state)
      ProfileField(
        R.string.server_address,
        state.accessIdentifierServer,
        ::changeAccessIdentifierServer,
        !state.loading,
        keyboardType = KeyboardType.Uri
      )
      InfoMessage(stringResource(R.string.add_device_warning), type = Error)
    }

    Spacer(modifier = Modifier.weight(1f))
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      PortraitButtons(state)
    }
  }
}

@Composable
fun CreateAccountViewScope.LandscapeView(state: CreateAccountViewState) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .consumeWindowInsets(LocalScaffoldPadding.current)
      .imePadding()
      .verticalScroll(rememberScrollState())
      .padding(Distance.default),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(Distance.small)
  ) {
    Box(
      modifier = Modifier.fillMaxWidth(),
      contentAlignment = Alignment.Center
    ) {
      Header(Modifier.align(Alignment.Center))

      AdvancedSwitch(
        checked = state.advancedMode,
        enabled = !state.loading,
        modifier = Modifier.align(Alignment.TopEnd)
      )
    }

    if (state.advancedMode) {
      LandscapeAdvancedView(state, this@LandscapeView)
    } else {
      LandscapeBasicView(state, this@LandscapeView)
    }
  }
}

@Composable
fun ColumnScope.LandscapeAdvancedView(state: CreateAccountViewState, scope: CreateAccountViewScope) {
  if (state.profileNameVisible) {
    ProfileField(R.string.profile_name_label, state.accountName, scope::changeProfileName, enabled = !state.loading)
  }
  SegmentedComponent(
    items = AuthenticationMethod.entries,
    modifier = Modifier
      .widthIn(max = 520.dp)
      .fillMaxWidth(),
    activeItem = if (state.authorizeByEmail) AuthenticationMethod.EMAIL else AuthenticationMethod.ACCESS_ID,
    enabled = !state.loading,
    onClick = { scope.changeAuthorizeByEmail(it == AuthenticationMethod.EMAIL) }
  )
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(Distance.default)
  ) {
    if (state.authorizeByEmail) {
      ProfileField(
        label = R.string.email,
        value = state.emailAddress,
        onValueChange = scope::changeEmail,
        enabled = !state.loading,
        modifier = Modifier.weight(1f),
        keyboardType = KeyboardType.Email
      )
      scope.ServerData(state, Modifier.weight(1f))
    } else {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(Distance.small)
      ) {
        scope.AccessIdentifierData(state)
      }
      ProfileField(
        R.string.server_address,
        state.accessIdentifierServer,
        scope::changeAccessIdentifierServer,
        !state.loading,
        keyboardType = KeyboardType.Uri,
        modifier = Modifier.weight(1f)
      )
    }
  }
  if (!state.authorizeByEmail) {
    InfoMessage(stringResource(R.string.add_device_warning), type = Error)
  }
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    scope.LandscapeButtons(state)
  }
}

@Composable
private fun CreateAccountViewScope.AccessIdentifierData(state: CreateAccountViewState) {
  ProfileField(
    label = R.string.access_id,
    value = state.accessIdentifier,
    onValueChange = ::changeAccessIdentifier,
    enabled = !state.loading,
    keyboardType = KeyboardType.Number
  )
  TextField(
    value = state.accessIdentifierPassword,
    onValueChange = ::changeAccessIdentifierPassword,
    modifier = Modifier.fillMaxWidth(),
    label = { TextFieldLabel(R.string.password) },
    singleLine = true,
    enabled = !state.loading,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    textObfuscationMode = TextObfuscationMode.Hidden
  )
}

@Composable
fun ColumnScope.LandscapeBasicView(state: CreateAccountViewState, scope: CreateAccountViewScope) {
  Column(
    modifier = Modifier
      .widthIn(max = 520.dp)
      .fillMaxWidth()
      .align(Alignment.CenterHorizontally),
    verticalArrangement = Arrangement.spacedBy(Distance.small)
  ) {
    if (state.profileNameVisible) {
      ProfileField(R.string.profile_name_label, state.accountName, scope::changeProfileName, enabled = !state.loading)
    }
    ProfileField(R.string.email, state.emailAddress, scope::changeEmail, !state.loading, keyboardType = KeyboardType.Email)
  }

  Spacer(modifier = Modifier.weight(1f))

  Column(
    modifier = Modifier
      .widthIn(max = 520.dp)
      .fillMaxWidth()
      .align(Alignment.CenterHorizontally),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    scope.LandscapeButtons(state)
  }
}

@Composable
private fun CreateAccountViewScope.AdvancedSwitch(
  checked: Boolean,
  enabled: Boolean,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(Distance.small),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(stringResource(R.string.advanced_settings))
    Switch(checked, enabled = enabled, onCheckedChange = ::changeMode)
  }
}

@Composable
private fun ProfileField(
  @StringRes label: Int,
  value: String,
  onValueChange: (String) -> Unit,
  enabled: Boolean,
  @SuppressLint("ModifierParameter") modifier: Modifier? = null,
  keyboardType: KeyboardType = KeyboardType.Text
) {
  TextField(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier ?: Modifier.fillMaxWidth(),
    label = {
      TextFieldLabel(
        stringId = label,
        color = enabled.ifTrue { MaterialTheme.colorScheme.onSurfaceVariant } ?: MaterialTheme.colorScheme.outline
      )
    },
    singleLine = true,
    enabled = enabled,
    keyboardOptions = KeyboardOptions(keyboardType = keyboardType)
  )
}

@Composable
private fun CreateAccountViewScope.ServerData(
  state: CreateAccountViewState,
  modifier: Modifier = Modifier
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(Distance.tiny),
    modifier = modifier
  ) {
    ProfileField(
      R.string.server_address,
      state.emailAddressServer,
      ::changeEmailAddressServer,
      enabled = !state.loading && !state.autoServerAddress,
      modifier = Modifier.weight(1f),
      keyboardType = KeyboardType.Uri,
    )
    Checkbox(
      checked = state.autoServerAddress,
      label = stringResource(R.string.cfg_checkbox_server_auto),
      labelColor = MaterialTheme.colorScheme.onSurface,
      checkmarkColor = MaterialTheme.colorScheme.onPrimary,
      uncheckedColor = MaterialTheme.colorScheme.primary,
      checkedColor = MaterialTheme.colorScheme.primary,
      enabled = !state.loading,
      onCheckedChange = { toggleServerAutoDiscovery() }
    )
  }
}

@Composable
private fun CreateAccountViewScope.PortraitButtons(
  state: CreateAccountViewState,
) {
  ConfirmButton(
    enabled = !state.loading,
    modifier = Modifier
      .fillMaxWidth()
      .padding(bottom = state.deleteButtonVisible.ifFalse { Distance.default } ?: 0.dp)
  )
  if (!state.profileNameVisible) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      CreateAccountInfo(enabled = !state.loading)
    }
  }
  if (state.deleteButtonVisible) {
    DeleteButton(!state.loading, Modifier.padding(top = Distance.tiny))
  }
}

@Composable
private fun CreateAccountViewScope.LandscapeButtons(
  state: CreateAccountViewState,
) {
  Row(
    horizontalArrangement = Arrangement.spacedBy(Distance.default)
  ) {
    if (state.deleteButtonVisible) {
      DeleteButton(
        enabled = !state.loading,
        modifier = Modifier.weight(1f)
      )
    }

    ConfirmButton(
      enabled = !state.loading,
      modifier = Modifier.weight(1f)
    )
  }

  if (!state.profileNameVisible) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      CreateAccountInfo(enabled = !state.loading)
    }
  }
}

@Composable
private fun CreateAccountViewScope.DeleteButton(
  enabled: Boolean,
  modifier: Modifier = Modifier
) =
  TextButton(
    text = stringResource(R.string.delete_account),
    modifier = modifier,
    enabled = enabled,
    onClick = ::onDeleteProfile
  )

@Composable
private fun CreateAccountViewScope.ConfirmButton(
  enabled: Boolean,
  modifier: Modifier = Modifier
) {
  Button(
    text = stringResource(R.string.confirm_button_text),
    modifier = modifier,
    enabled = enabled,
    onClick = ::onSave
  )
}

@Composable
private fun CreateAccountViewScope.CreateAccountInfo(enabled: Boolean) {
  Text(stringResource(R.string.dont_have_account_yet))
  TextButton(
    text = stringResource(R.string.create_account),
    enabled = enabled,
    onClick = ::createAccount
  )
}

@Composable
private fun Header(modifier: Modifier) =
  HeadlineMedium(
    stringRes = R.string.profile,
    modifier = modifier.padding(bottom = Distance.default)
  )

private enum class AuthenticationMethod(override val label: LocalizedString) : SegmentedComponentItem {
  EMAIL(localizedString(R.string.cfg_label_email_auth)),
  ACCESS_ID(localizedString(R.string.cfg_label_access_id_auth))
}

@SuplaPreview
@SuplaPreviewLandscape
@Composable
private fun FirstProfilePreview() {
  SuplaTheme {
    previewScope.View(CreateAccountViewState())
  }
}

@SuplaPreview
@SuplaPreviewLandscape
@Composable
private fun AdvancedProfilePreview() {
  SuplaTheme {
    previewScope.View(
      CreateAccountViewState(
        advancedMode = true,
        accountName = "Home",
        authorizeByEmail = true,
        accessIdentifier = "123456",
        accessIdentifierPassword = "sample-password",
        accessIdentifierServer = "server.example.com",
        profileNameVisible = true,
        deleteButtonVisible = true
      )
    )
  }
}

@SuplaPreview
@SuplaPreviewLandscape
@Composable
private fun AdvancedAccessIdProfilePreview() {
  SuplaTheme {
    previewScope.View(
      CreateAccountViewState(
        advancedMode = true,
        accountName = "Home",
        authorizeByEmail = false,
        accessIdentifier = "123456",
        accessIdentifierPassword = "sample-password",
        accessIdentifierServer = "server.example.com",
        profileNameVisible = false,
        deleteButtonVisible = false
      )
    )
  }
}

private val previewScope = object : CreateAccountViewScope {
  override fun changeMode(advancedMode: Boolean) {}
  override fun changeProfileName(profileName: String) {}
  override fun changeEmail(email: String) {}
  override fun changeAuthorizeByEmail(authorizeByEmail: Boolean) {}
  override fun changeEmailAddressServer(server: String) {}
  override fun changeAccessIdentifier(identifier: String) {}
  override fun changeAccessIdentifierPassword(password: String) {}
  override fun changeAccessIdentifierServer(server: String) {}
  override fun toggleServerAutoDiscovery() {}
  override fun createAccount() {}
  override fun onSave() {}
  override fun onDeleteProfile() {}
  override fun hideAlertDialog() {}
  override fun removeProfileLocally() {}
  override fun removeProfileWithCloud() {}
  override fun hideRemoveAccountDialog() {}
}
