package org.supla.android.features.status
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

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.supla.android.core.networking.suplaclient.LocalNetworkPermission
import org.supla.android.main.MainComposeNavigator
import org.supla.android.main.MainRoute
import org.supla.android.main.ViewModelHost
import org.supla.android.ui.dialogs.AuthorizationDialog

@Composable
fun StatusScreen(
  navigator: MainComposeNavigator,
  viewModel: StatusViewModel = hiltViewModel()
) {
  val context = LocalContext.current
  val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
    if (granted) {
      viewModel.onLocalNetworkPermissionGranted()
    }
  }

  ViewModelHost(
    viewModel = viewModel,
    onResume = viewModel::onResume,
    eventHandler = { event ->
      when (event) {
        StatusViewEvent.NavigateToMain -> navigator.replaceTop(MainRoute.List)
        StatusViewEvent.NavigateToProfiles -> navigator.navigateTo(MainRoute.Profiles)
      }
    }
  ) { viewState ->
    viewState.authorizationDialogState?.let {
      viewModel.AuthorizationDialog(state = it)
    }
    viewModel.View(
      viewState = viewState,
      onRequestLocalNetworkPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN &&
          LocalNetworkPermission.status(context) != LocalNetworkPermission.Status.NotRequired
        ) {
          permissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
      },
      onOpenAppSettings = navigator::navigateToSystemSettings
    )
  }
}
