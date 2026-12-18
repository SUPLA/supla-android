@file:OptIn(ExperimentalMaterial3Api::class)

package org.supla.android.features.details.detailbase.base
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ResizeableNavigationBar
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.supla.android.features.details.actiontrigger.general.ActionTriggerGeneralScreen
import org.supla.android.features.details.actiontrigger.list.ActionTriggerListScreen
import org.supla.android.features.details.actiontrigger.schedule.ActionTriggerScheduleScreen
import org.supla.android.features.details.binarysensordetail.general.BinarySensorGeneralScreen
import org.supla.android.features.details.containerdetail.general.ContainerGeneralScreen
import org.supla.android.features.details.electricitymeterdetail.general.ElectricityMeterGeneralScreen
import org.supla.android.features.details.electricitymeterdetail.history.ElectricityMeterHistoryScreen
import org.supla.android.features.details.gatedetail.general.GateGeneralScreen
import org.supla.android.features.details.gatedetail.schedule.GateScheduleScreen
import org.supla.android.features.details.gpmdetail.history.GpmHistoryScreen
import org.supla.android.features.details.humiditydetail.history.HumidityHistoryScreen
import org.supla.android.features.details.impulsecounter.counterphoto.CounterPhotoScreen
import org.supla.android.features.details.impulsecounter.general.ImpulseCounterGeneralScreen
import org.supla.android.features.details.impulsecounter.history.ImpulseCounterHistoryScreen
import org.supla.android.features.details.legacydetail.ThermostatHeatpolGeneralScreen
import org.supla.android.features.details.recuperator.general.RecuperatorGeneralScreen
import org.supla.android.features.details.recuperator.schedule.RecuperatorScheduleScreen
import org.supla.android.features.details.rgbanddimmer.dimmer.DimmerDetailScreen
import org.supla.android.features.details.rgbanddimmer.dimmercct.DimmerCctDetailScreen
import org.supla.android.features.details.rgbanddimmer.rgb.RgbDetailScreen
import org.supla.android.features.details.switchdetail.general.SwitchGeneralScreen
import org.supla.android.features.details.switchdetail.schedule.SwitchScheduleScreen
import org.supla.android.features.details.switchdetail.timer.SwitchTimerScreen
import org.supla.android.features.details.thermometerdetail.history.ThermometerHistoryScreen
import org.supla.android.features.details.thermostatdetail.general.ThermostatGeneralScreen
import org.supla.android.features.details.thermostatdetail.heatpolhistory.HeatpolHistoryScreen
import org.supla.android.features.details.thermostatdetail.history.ThermostatHistoryScreen
import org.supla.android.features.details.thermostatdetail.schedule.ThermostatScheduleScreen
import org.supla.android.features.details.thermostatdetail.slaves.ThermostatSlavesListScreen
import org.supla.android.features.details.thermostatdetail.timer.ThermostatTimerScreen
import org.supla.android.features.details.valveDetail.general.ValveGeneralScreen
import org.supla.android.features.details.windowdetail.curtain.CurtainScreen
import org.supla.android.features.details.windowdetail.facadeblinds.FacadeBlindsScreen
import org.supla.android.features.details.windowdetail.garagedoor.GarageDoorScreen
import org.supla.android.features.details.windowdetail.projectorscreen.ProjectorScreenScreen
import org.supla.android.features.details.windowdetail.rollershutter.RollerShutterScreen
import org.supla.android.features.details.windowdetail.roofwindow.RoofWindowScreen
import org.supla.android.features.details.windowdetail.terraceawning.TerraceAwningScreen
import org.supla.android.features.details.windowdetail.verticalblinds.VerticalBlindsScreen
import org.supla.android.main.EventHandler
import org.supla.android.main.LifeCycleObserver
import org.supla.android.main.LocalNavigator
import org.supla.android.main.MainComposeNavigator
import org.supla.android.main.MainRoute
import org.supla.android.main.scaffold.LocalScaffoldPadding
import org.supla.android.main.scaffold.withLeftPanel
import org.supla.android.main.topbar.ManageTopBar
import org.supla.android.main.topbar.RegisterTopBarAction
import org.supla.android.main.topbar.TopBarAction
import org.supla.android.main.view.NavigationBarLabel
import org.supla.android.main.view.SetDetailRailVisible
import org.supla.android.main.view.StandardTopBar
import org.supla.android.ui.extensions.isPhoneLandscape
import org.supla.android.ui.navigation.LeftNavigationRail
import org.supla.android.ui.navigation.SuplaNavigationBarItem
import org.supla.android.ui.navigation.SuplaRailItem
import timber.log.Timber

@Composable
fun DetailScreen(
  item: ItemBundle,
  pages: List<DetailPage>,
  viewModel: DetailViewModel = hiltViewModel()
) {
  val navigator = LocalNavigator.current
  val bottomTabs = remember(pages) { pages.filter { it.iconDestination == DetailPage.IconDestination.BOTTOM } }
  var page by remember(item.remoteId, bottomTabs) { mutableStateOf(viewModel.firstPage(item.remoteId, bottomTabs)) }

  viewModel.LifeCycleObserver(
    onCreate = { viewModel.setup(item) }
  )

  EventHandler(viewModel) { handleEvent(it, navigator) }
  ManageTopBar(viewModel)

  val topActions = remember(pages) { pages.filter { it.iconDestination == DetailPage.IconDestination.TOP } }
  topActions.forEach { topPage ->
    RegisterTopBarAction(
      action = topPage.topBarAction(),
      handler = { topPage.route(item)?.let { navigator?.navigateTo(it) } }
    )
  }

  BackHandler {
    val firstPage = pages.first()
    if (page != firstPage) {
      page = viewModel.onPageChanged(firstPage, pages)
    } else {
      navigator?.back()
    }
  }

  if (LocalConfiguration.current.isPhoneLandscape) {
    LandscapeScreen(item, page, bottomTabs) { page = viewModel.onPageChanged(it, pages) }
  } else {
    PortraitScreen(item, page, bottomTabs) { page = viewModel.onPageChanged(it, pages) }
  }
}

@Composable
private fun PortraitScreen(
  item: ItemBundle,
  page: DetailPage,
  pages: List<DetailPage>,
  onPageChange: (DetailPage) -> Unit
) {
  Scaffold(
    topBar = { StandardTopBar() },
    bottomBar = {
      if (pages.size > 1) {
        ResizeableNavigationBar {
          pages.forEach {
            SuplaNavigationBarItem(
              selected = page == it,
              onClick = { onPageChange(it) },
              icon = { it.item.Icon(page == it) },
              label = { NavigationBarLabel(it.item.stringRes) }
            )
          }
        }
      }
    }
  ) { paddings ->
    CompositionLocalProvider(LocalScaffoldPadding provides paddings) {
      Content(item, page)
    }
  }
}

@Composable
private fun LandscapeScreen(
  item: ItemBundle,
  page: DetailPage,
  pages: List<DetailPage>,
  onPageChange: (DetailPage) -> Unit
) {
  Scaffold(
    topBar = { StandardTopBar() },
    contentWindowInsets = WindowInsets.systemBars
  ) {
    SetDetailRailVisible(pages.size > 1)

    val paddings = if (pages.size > 1) it.withLeftPanel() else it
    Row {
      if (pages.size > 1) {
        DetailScreenNavigationRail(
          page = page,
          pages = pages,
          onPageChange = onPageChange
        )
      }

      CompositionLocalProvider(LocalScaffoldPadding provides paddings) {
        Content(item, page)
      }
    }
  }
}

@Composable
private fun DetailScreenNavigationRail(page: DetailPage, pages: List<DetailPage>, onPageChange: (DetailPage) -> Unit) =
  LeftNavigationRail {
    pages.forEach {
      SuplaRailItem(
        selected = page == it,
        onClick = { onPageChange(it) },
        icon = { it.item.Icon(page == it) },
        label = { NavigationBarLabel(it.item.stringRes) }
      )
    }
  }

private fun DetailPage.topBarAction(): TopBarAction =
  when (this) {
    DetailPage.DIMMER_SETTINGS -> TopBarAction.DetailDimmerSettings
    DetailPage.EM_SETTINGS -> TopBarAction.DetailElectricityMeterSettings
    DetailPage.IC_SETTINGS -> TopBarAction.DetailImpulseCounterSettings
    else -> error("$this is not a top bar destination")
  }

private fun DetailPage.route(item: ItemBundle): MainRoute? =
  when (this) {
    DetailPage.DIMMER_SETTINGS -> MainRoute.LegacyDimmerSettings(item)
    DetailPage.EM_SETTINGS -> MainRoute.ElectricityMeterSettings(item)
    DetailPage.IC_SETTINGS -> MainRoute.ImpulseCounterSettings(item)
    else -> {
      Timber.e("$this is not a top bar destination")
      return null
    }
  }

@Composable
private fun Content(item: ItemBundle, page: DetailPage) =
  when (page) {
    DetailPage.SWITCH -> SwitchGeneralScreen(item)
    DetailPage.SWITCH_TIMER -> SwitchTimerScreen(item)
    DetailPage.SWITCH_SCHEDULE -> SwitchScheduleScreen(item)
    DetailPage.THERMOSTAT -> ThermostatGeneralScreen(item)
    DetailPage.THERMOSTAT_LIST -> ThermostatSlavesListScreen(item)
    DetailPage.SCHEDULE -> ThermostatScheduleScreen(item)
    DetailPage.THERMOSTAT_HISTORY -> ThermostatHistoryScreen(item)
    DetailPage.THERMOSTAT_TIMER -> ThermostatTimerScreen(item)
    DetailPage.THERMOSTAT_HEATPOL_GENERAL -> ThermostatHeatpolGeneralScreen(item)
    DetailPage.THERMOSTAT_HEATPOL_HISTORY -> HeatpolHistoryScreen(item)
    DetailPage.RECUPERATOR_GENERAL -> RecuperatorGeneralScreen(item)
    DetailPage.RECUPERATOR_SCHEDULE -> RecuperatorScheduleScreen(item)
    DetailPage.THERMOMETER_HISTORY -> ThermometerHistoryScreen(item)
    DetailPage.HUMIDITY_HISTORY -> HumidityHistoryScreen(item)
    DetailPage.GPM_HISTORY -> GpmHistoryScreen(item)
    DetailPage.ROLLER_SHUTTER -> RollerShutterScreen(item)
    DetailPage.ROOF_WINDOW -> RoofWindowScreen(item)
    DetailPage.FACADE_BLINDS -> FacadeBlindsScreen(item)
    DetailPage.TERRACE_AWNING -> TerraceAwningScreen(item)
    DetailPage.PROJECTOR_SCREEN -> ProjectorScreenScreen(item)
    DetailPage.CURTAIN -> CurtainScreen(item)
    DetailPage.VERTICAL_BLIND -> VerticalBlindsScreen(item)
    DetailPage.GARAGE_DOOR_ROLLER -> GarageDoorScreen(item)
    DetailPage.EM_GENERAL -> ElectricityMeterGeneralScreen(item)
    DetailPage.EM_HISTORY -> ElectricityMeterHistoryScreen(item)
    DetailPage.CONTAINER_GENERAL -> ContainerGeneralScreen(item)
    DetailPage.IC_GENERAL -> ImpulseCounterGeneralScreen(item)
    DetailPage.IC_HISTORY -> ImpulseCounterHistoryScreen(item)
    DetailPage.IC_OCR -> CounterPhotoScreen(item.remoteId)
    DetailPage.VALVE_GENERAL -> ValveGeneralScreen(item)
    DetailPage.GATE_GENERAL -> GateGeneralScreen(item)
    DetailPage.GATE_SCHEDULE -> GateScheduleScreen(item)
    DetailPage.BINARY_SENSOR_GENERAL -> BinarySensorGeneralScreen(item)
    DetailPage.ACTION_TRIGGER_GENERAL -> ActionTriggerGeneralScreen(item)
    DetailPage.ACTION_TRIGGER_SCHEDULE -> ActionTriggerScheduleScreen(item)
    DetailPage.ACTION_TRIGGER_LIST -> ActionTriggerListScreen(item)
    DetailPage.RGB -> RgbDetailScreen(item)
    DetailPage.DIMMER -> DimmerDetailScreen(item)
    DetailPage.DIMMER_CCT -> DimmerCctDetailScreen(item)
    DetailPage.DIMMER_SETTINGS,
    DetailPage.EM_SETTINGS,
    DetailPage.IC_SETTINGS -> error("$page is not a bottom bar page")
  }

private fun handleEvent(event: DetailViewEvent, navigator: MainComposeNavigator?) =
  when (event) {
    DetailViewEvent.Close -> navigator?.back()
  }
