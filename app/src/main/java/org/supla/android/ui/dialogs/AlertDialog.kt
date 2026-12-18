package org.supla.android.ui.dialogs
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

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import org.supla.android.R
import org.supla.android.core.ui.theme.Distance
import org.supla.android.core.ui.theme.SuplaTheme
import org.supla.android.ui.views.buttons.Button
import org.supla.android.ui.views.buttons.OutlinedButton

data class AlertDialogState(
  val title: Int,
  val message: Int,
  val negativeButtonTitle: Int? = R.string.cancel,
  val positiveButtonTitle: Int? = R.string.save
) {

  @Composable
  fun Dialog(
    onDismiss: () -> Unit = {},
    onNegativeClick: () -> Unit = {},
    onPositiveClick: () -> Unit = {}
  ) {
    AlertDialog(
      title = stringResource(title),
      message = stringResource(message),
      negativeButtonTitle = negativeButtonTitle?.let { stringResource(it) },
      positiveButtonTitle = positiveButtonTitle?.let { stringResource(it) },
      onDismiss = onDismiss,
      onNegativeClick = onNegativeClick,
      onPositiveClick = onPositiveClick
    )
  }
}

@Composable
fun AlertDialog(
  title: String,
  message: String,
  negativeButtonTitle: String? = stringResource(id = R.string.cancel),
  positiveButtonTitle: String? = stringResource(id = R.string.save),
  onDismiss: () -> Unit = {},
  onNegativeClick: () -> Unit = {},
  onPositiveClick: () -> Unit = {}
) {
  Dialog(onDismiss = onDismiss) {
    DialogHeader(title = title)
    DialogMessage(message = message)
    DialogButtonsRow {
      negativeButtonTitle?.let {
        OutlinedButton(
          onClick = onNegativeClick,
          text = it,
          modifier = Modifier.weight(1f),
          singleLine = true
        )
      }
      positiveButtonTitle?.let {
        Button(
          onClick = onPositiveClick,
          text = it,
          modifier = Modifier.weight(1f),
          singleLine = true
        )
      }
    }
  }
}

@Composable
fun DialogMessage(message: String) =
  Text(
    text = message,
    style = MaterialTheme.typography.bodyMedium,
    textAlign = TextAlign.Center,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier
      .padding(vertical = Distance.tiny, horizontal = Distance.default)
      .fillMaxWidth()
  )

@Composable
@Preview
private fun Preview() {
  SuplaTheme {
    AlertDialog(
      title = stringResource(R.string.notification_delete_all_title),
      message = stringResource(R.string.notification_delete_all_message),
      positiveButtonTitle = stringResource(R.string.notification_delete_all_proceed),
      negativeButtonTitle = stringResource(R.string.cancel)
    )
  }
}
