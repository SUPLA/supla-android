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

import org.supla.android.data.model.general.ChannelDataBase
import org.supla.android.data.source.local.entity.custom.ChannelWithChildren
import org.supla.android.data.source.local.entity.isElectricityMeter
import org.supla.android.data.source.local.entity.isImpulseCounter
import org.supla.android.features.details.detailbase.base.DetailPage
import org.supla.android.lib.SuplaChannelValue.SUBV_TYPE_ELECTRICITY_MEASUREMENTS
import org.supla.android.lib.SuplaChannelValue.SUBV_TYPE_IC_MEASUREMENTS
import org.supla.android.lib.SuplaConst
import org.supla.core.shared.data.model.channel.ChannelRelationType
import org.supla.core.shared.data.model.channel.SuplaChannelFlag
import org.supla.core.shared.data.model.general.SuplaFunction
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProvideChannelDetailTypeUseCase @Inject constructor() : BaseDetailTypeProviderUseCase() {

  operator fun invoke(channelWithChildren: ChannelWithChildren): DetailType? =
    when (val function = channelWithChildren.channel.function) {
      SuplaFunction.DIMMER,
      SuplaFunction.DIMMER_CCT,
      SuplaFunction.RGB_LIGHTING,
      SuplaFunction.DIMMER_CCT_AND_RGB,
      SuplaFunction.DIMMER_AND_RGB_LIGHTING -> StandardDetailType(getDimmerAndRgbDetailPages(channelWithChildren))
      SuplaFunction.ACTION_TRIGGER -> StandardDetailType(getActionTriggerDetailPages(channelWithChildren))
      SuplaFunction.OPEN_SENSOR_GATEWAY,
      SuplaFunction.OPEN_SENSOR_GATE,
      SuplaFunction.OPEN_SENSOR_GARAGE_DOOR,
      SuplaFunction.NO_LIQUID_SENSOR,
      SuplaFunction.OPEN_SENSOR_DOOR,
      SuplaFunction.OPEN_SENSOR_ROLLER_SHUTTER,
      SuplaFunction.OPEN_SENSOR_ROOF_WINDOW,
      SuplaFunction.OPENING_SENSOR_WINDOW,
      SuplaFunction.HOTEL_CARD_SENSOR,
      SuplaFunction.ALARM_ARMAMENT_SENSOR,
      SuplaFunction.MAIL_SENSOR,
      SuplaFunction.FLOOD_SENSOR,
      SuplaFunction.MOTION_SENSOR,
      SuplaFunction.SMOKE_SENSOR,
      SuplaFunction.CARBON_MONOXIDE_SENSOR,
      SuplaFunction.GAS_SENSOR,
      SuplaFunction.CONTAINER_LEVEL_SENSOR,
      SuplaFunction.BINARY_SENSOR -> StandardDetailType(getBinarySensorDetailPages(channelWithChildren))
      SuplaFunction.LIGHTSWITCH,
      SuplaFunction.POWER_SWITCH,
      SuplaFunction.STAIRCASE_TIMER,
      SuplaFunction.PUMP_SWITCH,
      SuplaFunction.HEAT_OR_COLD_SOURCE_SWITCH -> StandardDetailType(getSwitchDetailPages(channelWithChildren))
      SuplaFunction.CONTROLLING_THE_GATE,
      SuplaFunction.CONTROLLING_THE_DOOR_LOCK,
      SuplaFunction.CONTROLLING_THE_GARAGE_DOOR,
      SuplaFunction.CONTROLLING_THE_GATEWAY_LOCK -> StandardDetailType(getGateDetailPages(channelWithChildren))
      SuplaFunction.HVAC_THERMOSTAT,
      SuplaFunction.HVAC_THERMOSTAT_HEAT_COOL -> StandardDetailType(getThermostatDetailPages(channelWithChildren))
      SuplaFunction.IC_ELECTRICITY_METER,
      SuplaFunction.IC_GAS_METER,
      SuplaFunction.IC_HEAT_METER,
      SuplaFunction.IC_WATER_METER -> StandardDetailType(getImpulseCounterPages(channelWithChildren))
      SuplaFunction.VALVE_OPEN_CLOSE,
      SuplaFunction.VALVE_PERCENTAGE -> StandardDetailType(DetailPage.VALVE_GENERAL)
      SuplaFunction.THERMOSTAT_HEATPOL_HOMEPLUS ->
        StandardDetailType(listOf(DetailPage.THERMOSTAT_HEATPOL_GENERAL, DetailPage.THERMOSTAT_HEATPOL_HISTORY))
      SuplaFunction.CONTROLLING_THE_ROLLER_SHUTTER,
      SuplaFunction.CONTROLLING_THE_ROOF_WINDOW,
      SuplaFunction.CONTROLLING_THE_FACADE_BLIND,
      SuplaFunction.TERRACE_AWNING,
      SuplaFunction.PROJECTOR_SCREEN,
      SuplaFunction.CURTAIN,
      SuplaFunction.VERTICAL_BLIND,
      SuplaFunction.ROLLER_GARAGE_DOOR -> attachActionTriggerList(channelWithChildren)
      else -> provide(function)
    }

  private fun getImpulseCounterPages(channelWithChildren: ChannelWithChildren): List<DetailPage> =
    if (SuplaChannelFlag.OCR inside channelWithChildren.flags) {
      listOf(DetailPage.IC_GENERAL, DetailPage.IC_HISTORY, DetailPage.IC_OCR, DetailPage.IC_SETTINGS)
    } else {
      listOf(DetailPage.IC_GENERAL, DetailPage.IC_HISTORY, DetailPage.IC_SETTINGS)
    }

  private fun getSwitchDetailPages(channelWithChildren: ChannelWithChildren): List<DetailPage> {
    val list = mutableListOf(DetailPage.SWITCH)
    if (SuplaChannelFlag.WEEKLY_SCHEDULE inside channelWithChildren.flags) {
      list.add(DetailPage.SWITCH_SCHEDULE)
    }
    if (supportsTimer(channelWithChildren.channel)) {
      list.add(DetailPage.SWITCH_TIMER)
    }

    if (channelWithChildren.hasActionTriggers) {
      list.add(DetailPage.ACTION_TRIGGER_LIST)
    }

    val meterChild = channelWithChildren.children.firstOrNull { it.relationType == ChannelRelationType.METER }
    if (meterChild?.channel?.isElectricityMeter() == true) {
      list.add(DetailPage.EM_HISTORY)
      list.add(DetailPage.EM_SETTINGS)
    } else if (meterChild?.channel?.isImpulseCounter() == true) {
      list.add(DetailPage.IC_HISTORY)
      list.add(DetailPage.IC_SETTINGS)
    } else if (channelWithChildren.channel.channelValueEntity.subValueType == SUBV_TYPE_IC_MEASUREMENTS.toShort()) {
      list.add(DetailPage.IC_HISTORY)
      list.add(DetailPage.IC_SETTINGS)
    } else if (channelWithChildren.channel.channelValueEntity.subValueType == SUBV_TYPE_ELECTRICITY_MEASUREMENTS.toShort()) {
      list.add(DetailPage.EM_HISTORY)
      list.add(DetailPage.EM_SETTINGS)
    }

    return list
  }

  private fun getGateDetailPages(channelWithChildren: ChannelWithChildren): List<DetailPage> =
    mutableListOf(DetailPage.GATE_GENERAL).apply {
      if (SuplaChannelFlag.WEEKLY_SCHEDULE inside channelWithChildren.flags) {
        add(DetailPage.GATE_SCHEDULE)
      }
      if (channelWithChildren.hasActionTriggers) {
        add(DetailPage.ACTION_TRIGGER_LIST)
      }
    }

  private fun getBinarySensorDetailPages(channelWithChildren: ChannelWithChildren): List<DetailPage> =
    mutableListOf(DetailPage.BINARY_SENSOR_GENERAL).apply {
      if (channelWithChildren.hasActionTriggers) {
        add(DetailPage.ACTION_TRIGGER_LIST)
      }
    }

  private fun getActionTriggerDetailPages(channelWithChildren: ChannelWithChildren): List<DetailPage> =
    mutableListOf(DetailPage.ACTION_TRIGGER_GENERAL).apply {
      if (SuplaChannelFlag.WEEKLY_SCHEDULE inside channelWithChildren.flags) {
        add(DetailPage.ACTION_TRIGGER_SCHEDULE)
      }
    }

  private fun getThermostatDetailPages(channelWithChildren: ChannelWithChildren): List<DetailPage> {
    val list = mutableListOf(DetailPage.THERMOSTAT)

    val slaveThermostat = channelWithChildren.children.firstOrNull { it.relationType == ChannelRelationType.MASTER_THERMOSTAT }
    if (slaveThermostat != null) {
      list.add(DetailPage.THERMOSTAT_LIST)
    }

    list.add(DetailPage.SCHEDULE)
    list.add(DetailPage.THERMOSTAT_TIMER)
    list.add(DetailPage.THERMOSTAT_HISTORY)

    return list
  }

  private fun getDimmerAndRgbDetailPages(channelWithChildren: ChannelWithChildren): List<DetailPage> {
    val list = (provide(channelWithChildren.function) as StandardDetailType).pages.toMutableList()

    if (channelWithChildren.hasActionTriggers) {
      list.add(DetailPage.ACTION_TRIGGER_LIST)
    }

    return if (hasDimmerSettings(channelWithChildren)) {
      list + DetailPage.DIMMER_SETTINGS
    } else {
      list
    }
  }

  private fun attachActionTriggerList(channelWithChildren: ChannelWithChildren): DetailType? {
    val list = when (val detailType = provide(channelWithChildren.function)) {
      LegacyDetailType.THERMOSTAT_HP -> return detailType
      LegacyDetailType.DIGIGLASS -> return detailType
      is StandardDetailType -> detailType.pages
      null -> return null
    }

    return if (channelWithChildren.hasActionTriggers) {
      StandardDetailType(list + DetailPage.ACTION_TRIGGER_LIST)
    } else {
      StandardDetailType(list)
    }
  }

  private fun hasDimmerSettings(channelWithChildren: ChannelWithChildren): Boolean {
    val channel = channelWithChildren.channel.channelEntity
    val manufacturerId = channel.manufacturerId.toInt()
    val productId = channel.productId.toInt()

    return (manufacturerId == SuplaConst.SUPLA_MFR_DOYLETRATT && productId == 1) ||
      (manufacturerId == SuplaConst.SUPLA_MFR_DOYLETRATT && productId == 10) ||
      (manufacturerId == SuplaConst.SUPLA_MFR_ZAMEL && productId == SuplaConst.ZAM_PRODID_DIW_01) ||
      (manufacturerId == SuplaConst.SUPLA_MFR_COMELIT && productId == SuplaConst.COM_PRODID_WDIM100)
  }

  private fun supportsTimer(channelDataBase: ChannelDataBase) =
    SuplaChannelFlag.COUNTDOWN_TIMER_SUPPORTED inside channelDataBase.flags &&
      channelDataBase.function != SuplaFunction.STAIRCASE_TIMER

  private val ChannelWithChildren.hasActionTriggers: Boolean
    get() = allDescendantFlat.any { it.relationType == ChannelRelationType.DEFAULT && it.function == SuplaFunction.ACTION_TRIGGER }
}
