package org.supla.android.usecases.details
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
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.InjectMocks
import org.mockito.junit.MockitoJUnitRunner
import org.supla.android.data.source.local.entity.ChannelEntity
import org.supla.android.data.source.local.entity.ChannelValueEntity
import org.supla.android.data.source.local.entity.complex.ChannelChildEntity
import org.supla.android.data.source.local.entity.complex.ChannelDataEntity
import org.supla.android.data.source.local.entity.custom.ChannelWithChildren
import org.supla.android.features.details.detailbase.base.DetailPage
import org.supla.android.lib.SuplaChannelValue.SUBV_TYPE_ELECTRICITY_MEASUREMENTS
import org.supla.android.lib.SuplaChannelValue.SUBV_TYPE_IC_MEASUREMENTS
import org.supla.android.lib.SuplaConst.SUPLA_MFR_DOYLETRATT
import org.supla.android.lib.SuplaConst.SUPLA_MFR_ZAMEL
import org.supla.android.lib.SuplaConst.ZAM_PRODID_DIW_01
import org.supla.core.shared.data.model.channel.ChannelRelationType
import org.supla.core.shared.data.model.channel.SuplaChannelFlag
import org.supla.core.shared.data.model.general.SuplaFunction

@RunWith(MockitoJUnitRunner::class)
class ProvideChannelDetailTypeUseCaseTest {

  @InjectMocks
  private lateinit var useCase: ProvideChannelDetailTypeUseCase

  @Test
  fun `should provide detail for dimmer`() {
    testDetailType(SuplaFunction.DIMMER, StandardDetailType(listOf(DetailPage.DIMMER)))
  }

  @Test
  fun `should provide detail for dimmer with settings (DIW-01)`() {
    testDetailType(SuplaFunction.DIMMER, StandardDetailType(listOf(DetailPage.DIMMER, DetailPage.DIMMER_SETTINGS))) {
      val channel = it.channelEntity
      every { channel.manufacturerId } returns SUPLA_MFR_ZAMEL.toShort()
      every { channel.productId } returns ZAM_PRODID_DIW_01.toShort()
    }
  }

  @Test
  fun `should provide detail for dimmer with settings (Varilight)`() {
    testDetailType(SuplaFunction.DIMMER, StandardDetailType(listOf(DetailPage.DIMMER, DetailPage.DIMMER_SETTINGS))) {
      val channel = it.channelEntity
      every { channel.manufacturerId } returns SUPLA_MFR_DOYLETRATT.toShort()
      every { channel.productId } returns 1
    }
  }

  @Test
  fun `should provide detail for dimmer and RGB`() {
    testDetailType(
      SuplaFunction.DIMMER_AND_RGB_LIGHTING,
      StandardDetailType(listOf(DetailPage.RGB, DetailPage.DIMMER))
    )
  }

  @Test
  fun `should provide detail for RGB`() {
    testDetailType(SuplaFunction.RGB_LIGHTING, StandardDetailType(listOf(DetailPage.RGB)))
  }

  @Test
  fun `should provide detail for roller shutter`() {
    testDetailType(SuplaFunction.CONTROLLING_THE_ROLLER_SHUTTER, StandardDetailType(listOf(DetailPage.ROLLER_SHUTTER)))
  }

  @Test
  fun `should provide detail for roof window`() {
    testDetailType(SuplaFunction.CONTROLLING_THE_ROOF_WINDOW, StandardDetailType(listOf(DetailPage.ROOF_WINDOW)))
  }

  @Test
  fun `should provide detail for facade blinds`() {
    testDetailType(SuplaFunction.CONTROLLING_THE_FACADE_BLIND, StandardDetailType(listOf(DetailPage.FACADE_BLINDS)))
  }

  @Test
  fun `should provide detail for light switch with impulse counter`() {
    testDetailType(
      SuplaFunction.LIGHTSWITCH,
      StandardDetailType(listOf(DetailPage.SWITCH, DetailPage.IC_HISTORY, DetailPage.IC_SETTINGS))
    ) { channel ->
      val channelValue: ChannelValueEntity = mockk()
      every { channelValue.subValueType } returns SUBV_TYPE_IC_MEASUREMENTS.toShort()
      every { channel.flags } returns 0
      every { channel.channelValueEntity } returns channelValue
    }
  }

  @Test
  fun `should provide detail for power switch with impulse counter`() {
    testDetailType(
      SuplaFunction.POWER_SWITCH,
      StandardDetailType(listOf(DetailPage.SWITCH, DetailPage.IC_HISTORY, DetailPage.IC_SETTINGS))
    ) { channel ->
      val channelValue: ChannelValueEntity = mockk()
      every { channelValue.subValueType } returns SUBV_TYPE_IC_MEASUREMENTS.toShort()
      every { channel.flags } returns 0
      every { channel.channelValueEntity } returns channelValue
    }
  }

  @Test
  fun `should provide detail for stair case timer with impulse counter`() {
    testDetailType(
      SuplaFunction.STAIRCASE_TIMER,
      StandardDetailType(listOf(DetailPage.SWITCH, DetailPage.IC_HISTORY, DetailPage.IC_SETTINGS))
    ) { channel ->
      val channelValue: ChannelValueEntity = mockk()
      every { channelValue.subValueType } returns SUBV_TYPE_IC_MEASUREMENTS.toShort()
      every { channel.flags } returns 0
      every { channel.channelValueEntity } returns channelValue
    }
  }

  @Test
  fun `should provide detail for light switch with measurement`() {
    testDetailType(
      SuplaFunction.LIGHTSWITCH,
      StandardDetailType(listOf(DetailPage.SWITCH, DetailPage.EM_HISTORY, DetailPage.EM_SETTINGS))
    ) { channel ->
      val channelValue: ChannelValueEntity = mockk()
      every { channelValue.subValueType } returns SUBV_TYPE_ELECTRICITY_MEASUREMENTS.toShort()
      every { channel.flags } returns 0
      every { channel.channelValueEntity } returns channelValue
    }
  }

  @Test
  fun `should provide detail for power switch with measurement`() {
    testDetailType(
      SuplaFunction.POWER_SWITCH,
      StandardDetailType(listOf(DetailPage.SWITCH, DetailPage.EM_HISTORY, DetailPage.EM_SETTINGS))
    ) { channel ->
      val channelValue: ChannelValueEntity = mockk()
      every { channelValue.subValueType } returns SUBV_TYPE_ELECTRICITY_MEASUREMENTS.toShort()
      every { channel.flags } returns 0
      every { channel.channelValueEntity } returns channelValue
    }
  }

  @Test
  fun `should provide detail for stair case timer with measurement and without timer even if supported`() {
    testDetailType(
      SuplaFunction.STAIRCASE_TIMER,
      StandardDetailType(listOf(DetailPage.SWITCH, DetailPage.EM_HISTORY, DetailPage.EM_SETTINGS))
    ) { channel ->
      val channelValue: ChannelValueEntity = mockk()
      every { channelValue.subValueType } returns SUBV_TYPE_ELECTRICITY_MEASUREMENTS.toShort()
      every { channel.flags } returns SuplaChannelFlag.COUNTDOWN_TIMER_SUPPORTED.rawValue
      every { channel.channelValueEntity } returns channelValue
    }
  }

  @Test
  fun `should provide detail for light switch with measurement and timer support`() {
    testDetailType(
      SuplaFunction.LIGHTSWITCH,
      StandardDetailType(listOf(DetailPage.SWITCH, DetailPage.SWITCH_TIMER, DetailPage.EM_HISTORY, DetailPage.EM_SETTINGS))
    ) { channel ->
      val channelValue: ChannelValueEntity = mockk()
      every { channelValue.subValueType } returns SUBV_TYPE_ELECTRICITY_MEASUREMENTS.toShort()
      every { channel.flags } returns SuplaChannelFlag.COUNTDOWN_TIMER_SUPPORTED.rawValue
      every { channel.channelValueEntity } returns channelValue
    }
  }

  @Test
  fun `should provide detail for power switch with measurement and timer support`() {
    testDetailType(
      SuplaFunction.POWER_SWITCH,
      StandardDetailType(listOf(DetailPage.SWITCH, DetailPage.SWITCH_TIMER, DetailPage.EM_HISTORY, DetailPage.EM_SETTINGS))
    ) { channel ->
      val channelValue: ChannelValueEntity = mockk()
      every { channelValue.subValueType } returns SUBV_TYPE_ELECTRICITY_MEASUREMENTS.toShort()
      every { channel.flags } returns SuplaChannelFlag.COUNTDOWN_TIMER_SUPPORTED.rawValue
      every { channel.channelValueEntity } returns channelValue
    }
  }

  @Test
  fun `should provide detail for stair case timer with measurement`() {
    testDetailType(
      SuplaFunction.STAIRCASE_TIMER,
      StandardDetailType(listOf(DetailPage.SWITCH, DetailPage.EM_HISTORY, DetailPage.EM_SETTINGS))
    ) { channel ->
      val channelValue: ChannelValueEntity = mockk()
      every { channelValue.subValueType } returns SUBV_TYPE_ELECTRICITY_MEASUREMENTS.toShort()
      every { channel.flags } returns 0
      every { channel.channelValueEntity } returns channelValue
    }
  }

  @Test
  fun `should provide detail for light switch`() {
    testDetailType(SuplaFunction.LIGHTSWITCH, StandardDetailType(listOf(DetailPage.SWITCH))) { channel ->
      every { channel.channelValueEntity } returns mockk {
        every { subValueType } returns 0
      }
      every { channel.flags } returns 0
    }
  }

  @Test
  fun `should provide detail for power switch`() {
    testDetailType(SuplaFunction.POWER_SWITCH, StandardDetailType(listOf(DetailPage.SWITCH))) { channel ->
      every { channel.channelValueEntity } returns mockk {
        every { subValueType } returns 0
      }
      every { channel.flags } returns 0
    }
  }

  @Test
  fun `should provide detail for stair case timer`() {
    testDetailType(SuplaFunction.STAIRCASE_TIMER, StandardDetailType(listOf(DetailPage.SWITCH))) { channel ->
      every { channel.channelValueEntity } returns mockk {
        every { subValueType } returns 0
      }
      every { channel.flags } returns 0
    }
  }

  @Test
  fun `should provide detail for electricity meter`() {
    testDetailType(
      SuplaFunction.ELECTRICITY_METER,
      StandardDetailType(listOf(DetailPage.EM_GENERAL, DetailPage.EM_HISTORY, DetailPage.EM_SETTINGS))
    )
  }

  @Test
  fun `should provide detail for electricity IC`() {
    testDetailType(
      SuplaFunction.IC_ELECTRICITY_METER,
      StandardDetailType(listOf(DetailPage.IC_GENERAL, DetailPage.IC_HISTORY, DetailPage.IC_SETTINGS))
    ) { channel ->
      every { channel.flags } returns 0
    }
  }

  @Test
  fun `should provide detail for gas IC`() {
    testDetailType(
      SuplaFunction.IC_GAS_METER,
      StandardDetailType(listOf(DetailPage.IC_GENERAL, DetailPage.IC_HISTORY, DetailPage.IC_OCR, DetailPage.IC_SETTINGS))
    ) { channel ->
      every { channel.flags } returns SuplaChannelFlag.OCR.rawValue
    }
  }

  @Test
  fun `should provide detail for water IC`() {
    testDetailType(
      SuplaFunction.IC_WATER_METER,
      StandardDetailType(listOf(DetailPage.IC_GENERAL, DetailPage.IC_HISTORY, DetailPage.IC_SETTINGS))
    ) { channel ->
      every { channel.flags } returns 0
    }
  }

  @Test
  fun `should provide detail for heat IC`() {
    testDetailType(
      SuplaFunction.IC_HEAT_METER,
      StandardDetailType(listOf(DetailPage.IC_GENERAL, DetailPage.IC_HISTORY, DetailPage.IC_SETTINGS))
    ) { channel ->
      every { channel.flags } returns 0
    }
  }

  @Test
  fun `should provide detail for thermometer`() {
    testDetailType(SuplaFunction.THERMOMETER, StandardDetailType(listOf(DetailPage.THERMOMETER_HISTORY)))
  }

  @Test
  fun `should provide detail for thermometer with humidity`() {
    testDetailType(SuplaFunction.HUMIDITY_AND_TEMPERATURE, StandardDetailType(listOf(DetailPage.THERMOMETER_HISTORY)))
  }

  @Test
  fun `should provide detail for HP thermostat`() {
    testDetailType(
      SuplaFunction.THERMOSTAT_HEATPOL_HOMEPLUS,
      StandardDetailType(listOf(DetailPage.THERMOSTAT_HEATPOL_GENERAL, DetailPage.THERMOSTAT_HEATPOL_HISTORY))
    )
  }

  @Test
  fun `should provide detail for digiglass`() {
    testDetailType(SuplaFunction.DIGIGLASS_VERTICAL, LegacyDetailType.DIGIGLASS)
    testDetailType(SuplaFunction.DIGIGLASS_HORIZONTAL, LegacyDetailType.DIGIGLASS)
  }

  @Test
  fun `should not provide detail for unsupported channel function`() {
    testDetailType(SuplaFunction.DEPTH_SENSOR, null)
  }

  @Test
  fun `should provide binary sensor general detail for binary sensor functions`() {
    listOf(
      SuplaFunction.OPEN_SENSOR_GATEWAY,
      SuplaFunction.OPEN_SENSOR_GATE,
      SuplaFunction.OPEN_SENSOR_GARAGE_DOOR,
      SuplaFunction.OPEN_SENSOR_DOOR,
      SuplaFunction.OPEN_SENSOR_ROLLER_SHUTTER,
      SuplaFunction.OPEN_SENSOR_ROOF_WINDOW,
      SuplaFunction.OPENING_SENSOR_WINDOW,
      SuplaFunction.FLOOD_SENSOR,
      SuplaFunction.NO_LIQUID_SENSOR,
      SuplaFunction.MOTION_SENSOR,
      SuplaFunction.SMOKE_SENSOR,
      SuplaFunction.CARBON_MONOXIDE_SENSOR,
      SuplaFunction.GAS_SENSOR,
      SuplaFunction.ALARM_ARMAMENT_SENSOR,
      SuplaFunction.MAIL_SENSOR,
      SuplaFunction.HOTEL_CARD_SENSOR,
      SuplaFunction.CONTAINER_LEVEL_SENSOR,
      SuplaFunction.BINARY_SENSOR
    ).forEach { function ->
      testDetailType(function, StandardDetailType(listOf(DetailPage.BINARY_SENSOR_GENERAL)))
    }
  }

  @Test
  fun `should provide binary sensor detail with action trigger tab when action trigger is connected`() {
    val actionTrigger = mockk<ChannelChildEntity> {
      every { relationType } returns ChannelRelationType.DEFAULT
      every { function } returns SuplaFunction.ACTION_TRIGGER
      every { children } returns emptyList()
    }

    testBinarySensorDetailType(
      children = listOf(actionTrigger),
      expectedPages = listOf(DetailPage.BINARY_SENSOR_GENERAL, DetailPage.ACTION_TRIGGER_LIST)
    )
  }

  @Test
  fun `should provide binary sensor detail without action trigger tab when action trigger is absent`() {
    testBinarySensorDetailType(
      children = emptyList(),
      expectedPages = listOf(DetailPage.BINARY_SENSOR_GENERAL)
    )
  }

  @Test
  fun `should provide detail for gate`() {
    val withoutFlags: (ChannelDataEntity) -> Unit = { every { it.flags } returns 0 }
    testDetailType(SuplaFunction.CONTROLLING_THE_GATE, StandardDetailType(listOf(DetailPage.GATE_GENERAL)), withoutFlags)
    testDetailType(SuplaFunction.CONTROLLING_THE_GARAGE_DOOR, StandardDetailType(listOf(DetailPage.GATE_GENERAL)), withoutFlags)
    testDetailType(SuplaFunction.CONTROLLING_THE_GATEWAY_LOCK, StandardDetailType(listOf(DetailPage.GATE_GENERAL)), withoutFlags)
    testDetailType(SuplaFunction.CONTROLLING_THE_DOOR_LOCK, StandardDetailType(listOf(DetailPage.GATE_GENERAL)), withoutFlags)
  }

  @Test
  fun `should provide detail for action trigger`() {
    val flagsCallback: (ChannelDataEntity) -> Unit = { every { it.flags } returns 0 }
    testDetailType(SuplaFunction.ACTION_TRIGGER, StandardDetailType(listOf(DetailPage.ACTION_TRIGGER_GENERAL)), flagsCallback)
  }

  @Test
  fun `should provide detail for action trigger with schedule`() {
    val flagsCallback: (ChannelDataEntity) -> Unit = { every { it.flags } returns SuplaChannelFlag.WEEKLY_SCHEDULE.rawValue }
    testDetailType(
      SuplaFunction.ACTION_TRIGGER,
      StandardDetailType(listOf(DetailPage.ACTION_TRIGGER_GENERAL, DetailPage.ACTION_TRIGGER_SCHEDULE)),
      flagsCallback
    )
  }

  @Test
  fun `should provide schedule detail for gate`() {
    testDetailType(
      SuplaFunction.CONTROLLING_THE_GATE,
      StandardDetailType(listOf(DetailPage.GATE_GENERAL, DetailPage.GATE_SCHEDULE))
    ) { channel ->
      every { channel.flags } returns SuplaChannelFlag.WEEKLY_SCHEDULE.rawValue
    }
  }

  @Test
  fun `should provide detail for hvac thermostat heat`() {
    testDetailType(
      SuplaFunction.HVAC_THERMOSTAT,
      StandardDetailType(listOf(DetailPage.THERMOSTAT, DetailPage.SCHEDULE, DetailPage.THERMOSTAT_TIMER, DetailPage.THERMOSTAT_HISTORY))
    )
  }

  @Test
  fun `should provide detail for hvac thermostat auto`() {
    testDetailType(
      SuplaFunction.HVAC_THERMOSTAT_HEAT_COOL,
      StandardDetailType(listOf(DetailPage.THERMOSTAT, DetailPage.SCHEDULE, DetailPage.THERMOSTAT_TIMER, DetailPage.THERMOSTAT_HISTORY))
    )
  }

  @Test
  fun `should provide detail for general purpose measurement`() {
    testDetailType(SuplaFunction.GENERAL_PURPOSE_MEASUREMENT, StandardDetailType(listOf(DetailPage.GPM_HISTORY)))
  }

  @Test
  fun `should provide detail for general purpose meter`() {
    testDetailType(SuplaFunction.GENERAL_PURPOSE_METER, StandardDetailType(listOf(DetailPage.GPM_HISTORY)))
  }

  @Test
  fun `should provide detail for terrace awning`() {
    testDetailType(SuplaFunction.TERRACE_AWNING, StandardDetailType(listOf(DetailPage.TERRACE_AWNING)))
  }

  @Test
  fun `should provide detail for projector screen`() {
    testDetailType(SuplaFunction.PROJECTOR_SCREEN, StandardDetailType(listOf(DetailPage.PROJECTOR_SCREEN)))
  }

  @Test
  fun `should provide detail for curtain`() {
    testDetailType(SuplaFunction.CURTAIN, StandardDetailType(listOf(DetailPage.CURTAIN)))
  }

  @Test
  fun `should provide detail for vertical blind`() {
    testDetailType(SuplaFunction.VERTICAL_BLIND, StandardDetailType(listOf(DetailPage.VERTICAL_BLIND)))
  }

  private fun testDetailType(function: SuplaFunction, result: DetailType?, extraMocks: ((ChannelDataEntity) -> Unit) = { }) {
    // given
    val channel: ChannelEntity = mockk {
      every { manufacturerId } returns 0
      every { productId } returns 0
    }
    val channelData: ChannelDataEntity = mockk()
    every { channelData.function } returns function
    every { channelData.channelEntity } returns channel
    extraMocks(channelData)

    // when
    val detailType = useCase(ChannelWithChildren(channelData, emptyList()))

    // then
    if (result == null) {
      assertThat(detailType).isNull()
    } else {
      assertThat(detailType).isEqualTo(result)
    }
  }

  private fun testBinarySensorDetailType(children: List<ChannelChildEntity>, expectedPages: List<DetailPage>) {
    // given
    val channel: ChannelEntity = mockk {
      every { manufacturerId } returns 0
      every { productId } returns 0
    }
    val channelData: ChannelDataEntity = mockk()
    every { channelData.function } returns SuplaFunction.BINARY_SENSOR
    every { channelData.channelEntity } returns channel

    // when
    val detailType = useCase(ChannelWithChildren(channelData, children))

    // then
    assertThat(detailType).isEqualTo(StandardDetailType(expectedPages))
  }
}
