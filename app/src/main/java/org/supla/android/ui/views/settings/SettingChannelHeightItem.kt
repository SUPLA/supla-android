package org.supla.android.ui.views.settings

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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.supla.android.R
import org.supla.android.core.ui.theme.Distance
import org.supla.android.core.ui.theme.SuplaTheme
import org.supla.android.data.source.runtime.appsettings.ChannelHeight
import org.supla.android.tools.SuplaPreview
import org.supla.android.ui.views.BoxSize
import org.supla.android.ui.views.IconItem
import org.supla.android.ui.views.SegmentedComponent

@Composable
fun SettingsColumnScope.SettingChannelHeightItem(
  label: String,
  selectedIndex: Int,
  modifier: Modifier = Modifier,
  onOptionSelected: (Int) -> Unit
) {
  val options = ChannelHeight.entries
  SettingRow(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(Distance.default)
  ) {
    SettingLabel(label, modifier = Modifier.weight(1f))
    SegmentedComponent(
      items = options,
      boxSize = BoxSize.Custom,
      composable = { item ->
        IconItem(
          drawableItem = imageRes(item),
          enabled = true,
          active = options.getOrNull(selectedIndex) == item,
          boxSize = BoxSize.Custom,
          description = stringResource(imageDescription(item)),
          onClick = { onOptionSelected(options.indexOf(item)) }
        )
      }
    )
  }
}

@DrawableRes
private fun imageRes(height: ChannelHeight) =
  when (height) {
    ChannelHeight.HEIGHT_60 -> R.drawable.channel_height_small
    ChannelHeight.HEIGHT_100 -> R.drawable.channel_height_normal
    ChannelHeight.HEIGHT_150 -> R.drawable.channel_height_big
  }

@StringRes
private fun imageDescription(height: ChannelHeight): Int =
  when (height) {
    ChannelHeight.HEIGHT_60 -> R.string.settings_channel_height_compact
    ChannelHeight.HEIGHT_100 -> R.string.settings_channel_height_standard
    ChannelHeight.HEIGHT_150 -> R.string.settings_channel_height_large
  }

@SuplaPreview
@Composable
private fun SettingChannelHeightItemPreview() {
  SuplaTheme {
    SettingBlock {
      SettingChannelHeightItem(
        label = stringResource(R.string.cfg_channel_height),
        selectedIndex = 0,
        onOptionSelected = {}
      )
    }
  }
}
