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

import io.mockk.every
import io.mockk.mockk
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.schedulers.Schedulers
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import org.supla.android.R
import org.supla.android.data.model.general.ChannelState
import org.supla.android.data.source.local.entity.complex.ChannelDataEntity
import org.supla.android.data.source.local.entity.custom.ChannelWithChildren
import org.supla.android.data.source.remote.channel.SuplaChannelAvailabilityStatus
import org.supla.android.images.ImageId
import org.supla.android.tools.SuplaThreading
import org.supla.android.ui.views.channelstate.ChannelCurrentData
import org.supla.android.usecases.channel.GetChannelStateUseCase
import org.supla.android.usecases.channel.ObserveChannelWithChildrenUseCase
import org.supla.android.usecases.icon.GetChannelIconUseCase
import org.supla.core.shared.data.model.general.SuplaFunction
import org.supla.core.shared.infrastructure.localizedString

class BinarySensorGeneralViewModelTest {

  @Test
  fun `should show active label for each binary sensor function`() {
    listOf(
      SuplaFunction.OPEN_SENSOR_GATEWAY to R.string.binary_sensor_state_opened,
      SuplaFunction.OPEN_SENSOR_GATE to R.string.binary_sensor_state_opened,
      SuplaFunction.OPEN_SENSOR_GARAGE_DOOR to R.string.binary_sensor_state_opened,
      SuplaFunction.OPEN_SENSOR_DOOR to R.string.binary_sensor_state_opened,
      SuplaFunction.OPEN_SENSOR_ROLLER_SHUTTER to R.string.binary_sensor_state_opened,
      SuplaFunction.OPEN_SENSOR_ROOF_WINDOW to R.string.binary_sensor_state_opened,
      SuplaFunction.OPENING_SENSOR_WINDOW to R.string.binary_sensor_state_opened,
      SuplaFunction.FLOOD_SENSOR to R.string.binary_sensor_state_flood_detected,
      SuplaFunction.NO_LIQUID_SENSOR to R.string.binary_sensor_state_flood_detected,
      SuplaFunction.MOTION_SENSOR to R.string.binary_sensor_state_no_motion,
      SuplaFunction.SMOKE_SENSOR to R.string.binary_sensor_state_threat_detected,
      SuplaFunction.CARBON_MONOXIDE_SENSOR to R.string.binary_sensor_state_threat_detected,
      SuplaFunction.GAS_SENSOR to R.string.binary_sensor_state_threat_detected,
      SuplaFunction.ALARM_ARMAMENT_SENSOR to R.string.binary_sensor_state_armed,
      SuplaFunction.MAIL_SENSOR to R.string.binary_sensor_state_mail_present,
      SuplaFunction.HOTEL_CARD_SENSOR to R.string.binary_sensor_state_card_present,
      SuplaFunction.CONTAINER_LEVEL_SENSOR to R.string.binary_sensor_state_level_reached,
      SuplaFunction.BINARY_SENSOR to R.string.binary_sensor_state_active
    ).forEach { (function, expectedValue) ->
      val state = buildViewState(function, isActive = true)

      assertThat(state.deviceStateData?.value).isEqualTo(localizedString(expectedValue))
    }
  }

  @Test
  fun `should show inactive label for each binary sensor function`() {
    listOf(
      SuplaFunction.OPEN_SENSOR_GATEWAY to R.string.binary_sensor_state_closed,
      SuplaFunction.OPEN_SENSOR_GATE to R.string.binary_sensor_state_closed,
      SuplaFunction.OPEN_SENSOR_GARAGE_DOOR to R.string.binary_sensor_state_closed,
      SuplaFunction.OPEN_SENSOR_DOOR to R.string.binary_sensor_state_closed,
      SuplaFunction.OPEN_SENSOR_ROLLER_SHUTTER to R.string.binary_sensor_state_closed,
      SuplaFunction.OPEN_SENSOR_ROOF_WINDOW to R.string.binary_sensor_state_closed,
      SuplaFunction.OPENING_SENSOR_WINDOW to R.string.binary_sensor_state_closed,
      SuplaFunction.FLOOD_SENSOR to R.string.binary_sensor_state_no_flood,
      SuplaFunction.NO_LIQUID_SENSOR to R.string.binary_sensor_state_no_flood,
      SuplaFunction.MOTION_SENSOR to R.string.binary_sensor_state_motion_detected,
      SuplaFunction.SMOKE_SENSOR to R.string.binary_sensor_state_no_alarm,
      SuplaFunction.CARBON_MONOXIDE_SENSOR to R.string.binary_sensor_state_no_alarm,
      SuplaFunction.GAS_SENSOR to R.string.binary_sensor_state_no_alarm,
      SuplaFunction.ALARM_ARMAMENT_SENSOR to R.string.binary_sensor_state_disarmed,
      SuplaFunction.MAIL_SENSOR to R.string.binary_sensor_state_no_mail,
      SuplaFunction.HOTEL_CARD_SENSOR to R.string.binary_sensor_state_no_card,
      SuplaFunction.CONTAINER_LEVEL_SENSOR to R.string.binary_sensor_state_level_not_reached,
      SuplaFunction.BINARY_SENSOR to R.string.binary_sensor_state_inactive
    ).forEach { (function, expectedValue) ->
      val state = buildViewState(function, isActive = false)

      assertThat(state.deviceStateData?.value).isEqualTo(localizedString(expectedValue))
    }
  }

  @Test
  fun `should show offline label regardless of sensor state`() {
    val state = buildViewState(
      function = SuplaFunction.SMOKE_SENSOR,
      isActive = true,
      status = SuplaChannelAvailabilityStatus.OFFLINE
    )

    assertThat(state.deviceStateData?.value).isEqualTo(localizedString(R.string.offline))
  }

  @Test
  fun `should provide status label and channel icon`() {
    val state = buildViewState(SuplaFunction.BINARY_SENSOR, isActive = true)

    assertThat(state.deviceStateData).isEqualTo(
      ChannelCurrentData(
        label = localizedString(R.string.details_timer_state_label),
        icon = ImageId(TEST_ICON_ID),
        value = localizedString(R.string.binary_sensor_state_active)
      )
    )
  }

  private fun buildViewState(
    function: SuplaFunction,
    isActive: Boolean,
    status: SuplaChannelAvailabilityStatus = SuplaChannelAvailabilityStatus.ONLINE
  ): BinarySensorGeneralViewState {
    val remoteId = 123
    val channel = mockk<ChannelDataEntity>()
    every { channel.function } returns function
    every { channel.status } returns status
    val channelWithChildren = ChannelWithChildren(channel)
    val observeChannelWithChildrenUseCase = mockk<ObserveChannelWithChildrenUseCase>()
    every { observeChannelWithChildrenUseCase.invoke(remoteId) } returns Observable.just(channelWithChildren)
    val getChannelStateUseCase = mockk<GetChannelStateUseCase>()
    every { getChannelStateUseCase.invoke(channel) } returns
      ChannelState.Default(if (isActive) ChannelState.Value.ON else ChannelState.Value.OFF)
    val getChannelIconUseCase = mockk<GetChannelIconUseCase>()
    every { getChannelIconUseCase.invoke(channel) } returns ImageId(TEST_ICON_ID)
    val threading = mockk<SuplaThreading>()
    every { threading.schedulers.io } returns Schedulers.trampoline()
    every { threading.schedulers.ui } returns Schedulers.trampoline()

    val viewModel = BinarySensorGeneralViewModel(
      observeChannelWithChildrenUseCase,
      getChannelStateUseCase,
      getChannelIconUseCase,
      threading
    )
    viewModel.observeData(remoteId)

    return viewModel.getViewState().value
  }

  private companion object {
    const val TEST_ICON_ID = 1234
  }
}
