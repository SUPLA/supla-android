package org.supla.android.features.profileslist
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
import org.supla.android.main.MainComposeNavigator
import org.supla.android.main.MainRoute
import org.supla.android.main.ViewModelHost
import org.supla.android.main.topbar.TopBarState
import org.supla.core.shared.infrastructure.localizedString

@Composable
fun ProfilesListScreen(
  navigator: MainComposeNavigator,
  viewModel: ProfilesListViewModel = hiltViewModel()
) {
  BackHandler { viewModel.onBack() }

  ViewModelHost(
    viewModel = viewModel,
    topBarState = TopBarState(title = localizedString(R.string.profiles_title)),
    eventHandler = { event ->
      if (navigator.current() == MainRoute.Profiles) {
        when (event) {
          ProfilesListViewEvent.BackToStatus -> navigator.replaceTop(MainRoute.Status)
          ProfilesListViewEvent.Back -> navigator.back()
          ProfilesListViewEvent.NavigateToProfileCreate -> navigator.navigateTo(MainRoute.EditProfile())
          is ProfilesListViewEvent.NavigateToProfileEdit -> navigator.navigateTo(MainRoute.EditProfile(event.profileId))
          is ProfilesListViewEvent.NavigateToLockScreen -> navigator.navigateTo(MainRoute.Unlock(event.unlockAction))
        }
      }
    }
  ) { state ->
    viewModel.View(state.viewState)
  }
}
