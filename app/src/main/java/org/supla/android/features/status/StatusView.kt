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

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.supla.android.R
import org.supla.android.core.branding.Configuration
import org.supla.android.core.ui.theme.Distance
import org.supla.android.core.ui.theme.SuplaTheme
import org.supla.android.ui.views.buttons.BlueTextButton
import org.supla.android.ui.views.buttons.Button
import org.supla.android.ui.views.buttons.OutlinedButton
import org.supla.android.ui.views.texts.BodyMedium
import org.supla.core.shared.infrastructure.localizedString

enum class StatusViewStateText(val stringRes: Int, val showAccountButton: Boolean) {
  INITIALIZING(R.string.status_initializing, false),
  CONNECTING(R.string.status_connecting, true),
  DISCONNECTING(R.string.status_disconnecting, false),
  AWAITING_NETWORK(R.string.status_awaiting_network, true)
}

interface StatusViewScope {
  fun onCancelAndGoToProfilesClick()
  fun onTryAgain()
}

@Composable
fun StatusViewScope.View(
  viewState: StatusViewState,
  onRequestLocalNetworkPermission: () -> Unit,
  onOpenAppSettings: () -> Unit
) {
  when (viewState.viewType) {
    StatusViewState.ViewType.CONNECTING ->
      ConnectionStatusView(
        viewState = viewState,
        onCancelAndGoToProfilesClick = { onCancelAndGoToProfilesClick() }
      )
    StatusViewState.ViewType.ERROR,
    StatusViewState.ViewType.INITIALIZATION_ERROR ->
      ErrorStatusView(
        viewState = viewState,
        onTryAgainClick = { onTryAgain() },
        onProfilesClick = { onCancelAndGoToProfilesClick() }
      )
    StatusViewState.ViewType.LOCAL_NETWORK_PERMISSION_NEEDED ->
      PermissionRequestView(
        viewState = viewState,
        onAskPermission = onRequestLocalNetworkPermission,
        onProfilesClick = { onCancelAndGoToProfilesClick() },
        onOpenAppSettings = onOpenAppSettings
      )
  }
}

@Composable
fun ConnectionStatusView(
  viewState: StatusViewState,
  onCancelAndGoToProfilesClick: () -> Unit = {}
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(color = MaterialTheme.colorScheme.background)
  ) {
    Column(
      modifier = Modifier.align(Alignment.Center),
      verticalArrangement = Arrangement.spacedBy(Distance.small),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Image(
        painter = painterResource(id = Configuration.Status.LOGO_RESOURCE),
        contentDescription = stringResource(id = R.string.app_name),
        colorFilter = Configuration.Status.COLOR_FILLER?.let { ColorFilter.tint(colorResource(it)) },
        modifier = Modifier.size(140.dp)
      )
      BodyMedium(stringRes = viewState.stateText.stringRes)
    }

    if (viewState.stateText.showAccountButton) {
      OutlinedButton(
        text = stringResource(id = R.string.profile_plural),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = Distance.default),
        onClick = onCancelAndGoToProfilesClick
      )
    }
  }
}

@Composable
fun ErrorStatusView(
  viewState: StatusViewState,
  onTryAgainClick: () -> Unit = {},
  onProfilesClick: () -> Unit = {}
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(color = MaterialTheme.colorScheme.background)
  ) {
    Column(
      modifier = Modifier
        .align(Alignment.Center)
        .padding(all = Distance.default),
      verticalArrangement = Arrangement.spacedBy(Distance.default),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Image(
        painter = painterResource(id = R.drawable.ic_status_error),
        contentDescription = null
      )
      viewState.errorDescription?.let { BodyMedium(it) }
      BlueTextButton(
        text = stringResource(id = R.string.status_try_again),
        onClick = onTryAgainClick
      )
    }

    if (viewState.viewType == StatusViewState.ViewType.ERROR) {
      Button(
        text = stringResource(id = R.string.profile_plural),
        onClick = onProfilesClick,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(all = Distance.default)
      )
    }
  }
}

@Composable
fun PermissionRequestView(
  viewState: StatusViewState,
  onAskPermission: () -> Unit = {},
  onProfilesClick: () -> Unit = {},
  onOpenAppSettings: () -> Unit = {}
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(color = MaterialTheme.colorScheme.background)
  ) {
    Column(
      modifier = Modifier
        .align(Alignment.Center)
        .padding(all = Distance.default),
      verticalArrangement = Arrangement.spacedBy(Distance.default),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Image(
        painter = painterResource(id = R.drawable.ic_status_error),
        contentDescription = null
      )
      viewState.errorDescription?.let { BodyMedium(it) }
      Button(
        text = stringResource(id = R.string.status_allow_local_network),
        onClick = onAskPermission
      )
      BlueTextButton(
        text = stringResource(id = R.string.status_open_app_settings),
        onClick = onOpenAppSettings
      )
    }

    OutlinedButton(
      text = stringResource(id = R.string.profile_plural),
      onClick = onProfilesClick,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(all = Distance.default)
    )
  }
}

@Preview
@Composable
private fun Preview() {
  SuplaTheme {
    ConnectionStatusView(StatusViewState(StatusViewStateText.CONNECTING))
  }
}

@Preview
@Composable
private fun PreviewError() {
  SuplaTheme {
    ErrorStatusView(
      StatusViewState(
        errorDescription = localizedString(R.string.err_hostnotfound)
      )
    )
  }
}

@Preview
@Composable
private fun PreviewPermission() {
  SuplaTheme {
    PermissionRequestView(
      StatusViewState(
        errorDescription = localizedString(R.string.status_local_network_permission_needed)
      )
    )
  }
}
