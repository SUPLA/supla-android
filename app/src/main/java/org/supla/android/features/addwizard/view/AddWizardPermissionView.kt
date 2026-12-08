package org.supla.android.features.addwizard.view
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

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import org.supla.android.R
import org.supla.android.core.ui.theme.SuplaTheme
import org.supla.android.features.addwizard.model.AddWizardScreen
import org.supla.android.features.addwizard.view.components.AddWizardActionButton
import org.supla.android.features.addwizard.view.components.AddWizardContentText
import org.supla.android.features.addwizard.view.components.AddWizardScaffold

@Composable
fun AddWizardMessageScope.AddWizardPermissionView(
  step: AddWizardScreen.PermissionRequired,
  onRequestPermissions: () -> Unit,
  onOpenAppSettings: () -> Unit
) {
  AddWizardScaffold(
    iconRes = R.drawable.add_wizard_error,
    buttonTextId = R.string.exit,
    onNext = { onStepFinished(step) }
  ) {
    if (step.locationMissing) {
      AddWizardContentText(stringResource(R.string.add_wizard_location_permission_needed))
    }
    if (step.localNetworkMissing) {
      AddWizardContentText(stringResource(R.string.add_wizard_local_network_permission_needed))
    }

    Spacer(modifier = Modifier.weight(1f))
    if (step.canRequestAgain) {
      AddWizardActionButton(textRes = R.string.add_wizard_repeat, onClick = onRequestPermissions)
    } else {
      AddWizardActionButton(textRes = R.string.status_open_app_settings, icon = null, onClick = onOpenAppSettings)
    }
    Spacer(modifier = Modifier.weight(1f))
  }
}

private val previewScope = object : AddWizardMessageScope {
  override fun onStepFinished(step: AddWizardScreen) {}
  override fun onClose() {}
  override fun onAgain() {}
}

@Preview(name = "Retry permission request", backgroundColor = 0xFF12A71E, showBackground = true)
@Composable
private fun RetryPermissionPreview() {
  PermissionPreview(
    AddWizardScreen.PermissionRequired(
      locationMissing = false,
      localNetworkMissing = true,
      canRequestAgain = true
    )
  )
}

@Preview(name = "Open app settings", backgroundColor = 0xFF12A71E, showBackground = true)
@Composable
private fun OpenSettingsPreview() {
  PermissionPreview(
    AddWizardScreen.PermissionRequired(
      locationMissing = true,
      localNetworkMissing = true,
      canRequestAgain = false
    )
  )
}

@Composable
private fun PermissionPreview(step: AddWizardScreen.PermissionRequired) {
  SuplaTheme {
    previewScope.AddWizardPermissionView(step, onRequestPermissions = {}, onOpenAppSettings = {})
  }
}
