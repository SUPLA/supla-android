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

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.supla.android.R
import org.supla.android.main.LocalNavigator
import org.supla.android.main.MainRoute
import org.supla.android.main.ViewModelHost
import org.supla.android.main.topbar.TopBarState
import org.supla.android.ui.views.LoadingScrim
import org.supla.core.shared.infrastructure.localizedString

@Composable
fun CreateAccountScreen(
  route: MainRoute,
  viewModel: CreateAccountViewModel = hiltViewModel()
) {
  val navigator = LocalNavigator.current

  BackHandler(onBack = viewModel::onBack)

  val title = when (route) {
    is MainRoute.EditProfile -> if (route.profileId == null) R.string.add_account else R.string.edit_account
    else -> R.string.menubar_title
  }

  ViewModelHost(
    viewModel = viewModel,
    topBarState = TopBarState(title = localizedString(title)),
    onCreate = { viewModel.onCreate((route as? MainRoute.EditProfile)?.profileId, route == MainRoute.FirstProfile) },
    eventHandler = { event ->
      when (event) {
        CreateAccountViewEvent.Close -> navigator?.back()
        CreateAccountViewEvent.RestartFlow -> navigator?.replaceTop(MainRoute.FirstProfile)
        CreateAccountViewEvent.NavigateToStatus -> navigator?.replaceTop(MainRoute.Status)
        CreateAccountViewEvent.NavigateToCreateAccount -> navigator?.navigateTo(MainRoute.CreateAccountWeb)
        is CreateAccountViewEvent.NavigateToWebRemoval ->
          navigator?.replace(MainRoute.DeleteAccountWeb(event.serverAddress, event.destination))
      }
    }
  ) { state ->
    viewModel.View(state)
    if (state.loading) LoadingScrim()
  }
}
