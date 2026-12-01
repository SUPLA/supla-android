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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.supla.android.R
import org.supla.android.core.ui.theme.Distance
import org.supla.android.core.ui.theme.SuplaTheme
import org.supla.android.tools.SuplaPreview
import org.supla.android.ui.views.BoxSize
import org.supla.android.ui.views.IconItem
import org.supla.android.ui.views.SegmentedComponent

@Composable
fun SettingsColumnScope.SettingChannelHeightItem(
  label: String,
  options: List<Int>,
  selectedIndex: Int,
  modifier: Modifier = Modifier,
  onOptionSelected: (Int) -> Unit
) {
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
          drawableItem = item,
          enabled = true,
          active = options.getOrNull(selectedIndex) == item,
          boxSize = BoxSize.Custom,
          onClick = { onOptionSelected(options.indexOf(item)) }
        )
      }
    )
  }
}

@SuplaPreview
@Composable
private fun SettingChannelHeightItemPreview() {
  SuplaTheme {
    SettingBlock {
      SettingChannelHeightItem(
        label = stringResource(R.string.cfg_channel_height),
        options = listOf(R.drawable.channel_height_small, R.drawable.channel_height_normal, R.drawable.channel_height_big),
        selectedIndex = 0,
        onOptionSelected = {}
      )
    }
  }
}
