package org.supla.android.features.details.binarysensordetail.general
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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.supla.android.R
import org.supla.android.core.ui.ViewState
import org.supla.android.core.ui.theme.SuplaTheme
import org.supla.android.images.ImageId
import org.supla.android.tools.SuplaPreview
import org.supla.android.tools.SuplaPreviewLandscape
import org.supla.android.ui.views.channelstate.ChannelCurrentData
import org.supla.android.ui.views.channelstate.ChannelState
import org.supla.core.shared.infrastructure.localizedString

data class BinarySensorGeneralViewState(
  val deviceStateData: ChannelCurrentData? = null
) : ViewState()

interface BinarySensorGeneralScope

@Composable
fun BinarySensorGeneralScope.View(state: BinarySensorGeneralViewState) {
  Column {
    ChannelState(state.deviceStateData)
    Spacer(modifier = Modifier.weight(1f))
  }
}

private val previewScope = object : BinarySensorGeneralScope {}

@SuplaPreview
@SuplaPreviewLandscape
@Composable
private fun PreviewActive() {
  SuplaTheme {
    previewScope.View(
      state = BinarySensorGeneralViewState(
        deviceStateData = ChannelCurrentData(
          label = localizedString(R.string.details_timer_state_label),
          icon = ImageId(R.drawable.fnc_binary_sensor_on),
          value = localizedString(R.string.binary_sensor_state_active)
        )
      )
    )
  }
}

@SuplaPreview
@SuplaPreviewLandscape
@Composable
private fun PreviewInactive() {
  SuplaTheme {
    previewScope.View(
      state = BinarySensorGeneralViewState(
        deviceStateData = ChannelCurrentData(
          label = localizedString(R.string.details_timer_state_label),
          icon = ImageId(R.drawable.fnc_binary_sensor_off),
          value = localizedString(R.string.binary_sensor_state_inactive)
        )
      )
    )
  }
}
