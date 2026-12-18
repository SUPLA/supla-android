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

import dagger.hilt.android.lifecycle.HiltViewModel
import org.supla.android.R
import org.supla.android.core.ui.BaseViewModel
import org.supla.android.core.ui.ViewEvent
import org.supla.android.data.source.local.entity.custom.ChannelWithChildren
import org.supla.android.extensions.subscribeBy
import org.supla.android.tools.SuplaThreading
import org.supla.android.ui.views.channelstate.ChannelCurrentData
import org.supla.android.usecases.channel.GetChannelStateUseCase
import org.supla.android.usecases.channel.ObserveChannelWithChildrenUseCase
import org.supla.android.usecases.icon.GetChannelIconUseCase
import org.supla.core.shared.data.model.general.SuplaFunction
import org.supla.core.shared.infrastructure.localizedString
import javax.inject.Inject

@HiltViewModel
class BinarySensorGeneralViewModel @Inject constructor(
  private val observeChannelWithChildrenUseCase: ObserveChannelWithChildrenUseCase,
  private val getChannelStateUseCase: GetChannelStateUseCase,
  private val getChannelIconUseCase: GetChannelIconUseCase,
  override val threading: SuplaThreading
) : BaseViewModel<BinarySensorGeneralViewState, BinarySensorGeneralViewEvent>(
  BinarySensorGeneralViewState(),
  threading
),
  BinarySensorGeneralScope {

  fun observeData(remoteId: Int) {
    observeChannelWithChildrenUseCase(remoteId)
      .subscribeOn(threading.schedulers.io)
      .observeOn(threading.schedulers.ui)
      .map(::buildViewState)
      .distinctUntilChanged()
      .subscribeBy(
        onNext = { state -> updateState { state } },
        onError = defaultErrorHandler("observeData($remoteId)")
      )
      .disposeBySelf()
  }

  private fun buildViewState(channelWithChildren: ChannelWithChildren): BinarySensorGeneralViewState {
    val channel = channelWithChildren.channel
    val channelState = getChannelStateUseCase(channel)
    val stateValue = when {
      channel.status.offline -> localizedString(R.string.offline)
      else -> getStateValue(channel.function, channelState.isActive)
    }

    return BinarySensorGeneralViewState(
      deviceStateData = ChannelCurrentData(
        label = localizedString(R.string.details_timer_state_label),
        icon = getChannelIconUseCase(channel),
        value = stateValue
      )
    )
  }

  private fun getStateValue(function: SuplaFunction, isActive: Boolean) =
    localizedString(
      when (function) {
        SuplaFunction.OPEN_SENSOR_GATEWAY,
        SuplaFunction.OPEN_SENSOR_GATE,
        SuplaFunction.OPEN_SENSOR_GARAGE_DOOR,
        SuplaFunction.OPEN_SENSOR_DOOR,
        SuplaFunction.OPEN_SENSOR_ROLLER_SHUTTER,
        SuplaFunction.OPEN_SENSOR_ROOF_WINDOW,
        SuplaFunction.OPENING_SENSOR_WINDOW ->
          if (isActive) R.string.binary_sensor_state_opened else R.string.binary_sensor_state_closed
        SuplaFunction.FLOOD_SENSOR,
        SuplaFunction.NO_LIQUID_SENSOR ->
          if (isActive) R.string.binary_sensor_state_flood_detected else R.string.binary_sensor_state_no_flood
        SuplaFunction.MOTION_SENSOR ->
          if (isActive) R.string.binary_sensor_state_no_motion else R.string.binary_sensor_state_motion_detected
        SuplaFunction.SMOKE_SENSOR,
        SuplaFunction.CARBON_MONOXIDE_SENSOR,
        SuplaFunction.GAS_SENSOR ->
          if (isActive) R.string.binary_sensor_state_threat_detected else R.string.binary_sensor_state_no_alarm
        SuplaFunction.ALARM_ARMAMENT_SENSOR ->
          if (isActive) R.string.binary_sensor_state_armed else R.string.binary_sensor_state_disarmed
        SuplaFunction.MAIL_SENSOR ->
          if (isActive) R.string.binary_sensor_state_mail_present else R.string.binary_sensor_state_no_mail
        SuplaFunction.HOTEL_CARD_SENSOR ->
          if (isActive) R.string.binary_sensor_state_card_present else R.string.binary_sensor_state_no_card
        SuplaFunction.CONTAINER_LEVEL_SENSOR ->
          if (isActive) R.string.binary_sensor_state_level_reached else R.string.binary_sensor_state_level_not_reached
        else ->
          if (isActive) R.string.binary_sensor_state_active else R.string.binary_sensor_state_inactive
      }
    )
}

sealed interface BinarySensorGeneralViewEvent : ViewEvent
