package org.supla.android.features.deleteaccountweb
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

import android.os.Bundle
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.fragment.compose.AndroidFragment
import org.supla.android.main.scaffold.BackScaffold
import org.supla.android.main.scaffold.LocalScaffoldPadding
import org.supla.android.main.topbar.ManageTopBar
import org.supla.android.main.topbar.TopBarState

@Composable
internal fun DeleteAccountFragmentScreen(arguments: Bundle) {
  ManageTopBar(state = TopBarState())
  BackScaffold {
    val padding = LocalScaffoldPadding.current
    AndroidFragment<DeleteAccountWebFragment>(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .consumeWindowInsets(padding)
        .imePadding(),
      arguments = arguments
    )
  }
}
