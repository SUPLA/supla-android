package org.supla.android.features.main.rate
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.supla.android.R
import org.supla.android.core.ui.theme.Distance
import org.supla.android.core.ui.theme.SuplaTheme
import org.supla.android.tools.SuplaPreview
import org.supla.android.ui.dialogs.Dialog
import org.supla.android.ui.dialogs.DialogButtonsColumn
import org.supla.android.ui.dialogs.DialogMessage
import org.supla.android.ui.views.buttons.Button
import org.supla.android.ui.views.buttons.OutlinedButton
import org.supla.android.ui.views.buttons.TextButton

@Composable
fun RateAppDialog(
  onDismiss: () -> Unit,
  onRateNow: () -> Unit,
  onRateLater: () -> Unit,
  onNoThanks: () -> Unit
) {
  Dialog(onDismiss = onDismiss) {
    Spacer(modifier = Modifier.padding(top = Distance.default))
    DialogMessage(message = stringResource(R.string.rate_msg))

    DialogButtonsColumn(spacing = Distance.tiny) {
      Button(
        text = stringResource(R.string.rate_now),
        modifier = Modifier.fillMaxWidth(),
        singleLine = false,
        onClick = onRateNow
      )
      OutlinedButton(
        text = stringResource(R.string.rate_later),
        modifier = Modifier.fillMaxWidth(),
        singleLine = false,
        onClick = onRateLater
      )
      TextButton(
        text = stringResource(R.string.rate_no_thanks),
        modifier = Modifier.fillMaxWidth(),
        singleLine = false,
        onClick = onNoThanks
      )
    }
  }
}

@Composable
@SuplaPreview
private fun Preview() {
  SuplaTheme {
    RateAppDialog(
      onDismiss = {},
      onRateNow = {},
      onRateLater = {},
      onNoThanks = {}
    )
  }
}
