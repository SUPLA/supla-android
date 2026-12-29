package org.supla.android.data.source.local.entity.complex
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

import androidx.room.Embedded
import org.supla.android.data.model.general.ChannelState
import org.supla.android.data.source.local.entity.AndroidAutoItemEntity
import org.supla.android.data.source.local.entity.ChannelEntity
import org.supla.android.data.source.local.entity.ChannelGroupEntity
import org.supla.android.data.source.local.entity.ChannelValueEntity
import org.supla.android.data.source.local.entity.ProfileEntity
import org.supla.android.data.source.local.entity.SceneEntity
import org.supla.android.data.source.remote.hvac.ThermostatSubfunction
import org.supla.android.images.ImageId
import org.supla.android.lib.SuplaChannelValue.SUBV_TYPE_SENSOR
import org.supla.android.lib.actions.SubjectType
import org.supla.android.usecases.channel.GetChannelStateUseCase
import org.supla.android.usecases.icon.GetChannelIconUseCase
import org.supla.android.usecases.icon.GetSceneIconUseCase
import org.supla.core.shared.data.model.general.SuplaFunction
import org.supla.core.shared.extensions.forTrue

data class AndroidAutoDataEntity(
  @Embedded(prefix = "channel_") val channelEntity: ChannelEntity?,
  @Embedded(prefix = "value_") val channelValueEntity: ChannelValueEntity?,
  @Embedded(prefix = "group_") val groupEntity: ChannelGroupEntity?,
  @Embedded(prefix = "scene_") val sceneEntity: SceneEntity?,

  @Embedded(prefix = "profile_") val profileEntity: ProfileEntity,
  @Embedded(prefix = "item_") val androidAutoItemEntity: AndroidAutoItemEntity
) {
  fun icon(
    getChannelIconUseCase: GetChannelIconUseCase,
    getSceneIconUseCase: GetSceneIconUseCase,
    currentState: ChannelState? = null
  ): ImageId =
    when (androidAutoItemEntity.subjectType) {
      SubjectType.GROUP -> getChannelIconUseCase.forState(groupEntity!!, state)
      SubjectType.SCENE -> getSceneIconUseCase(sceneEntity!!)
      SubjectType.CHANNEL -> getChannelIconUseCase.forState(channelEntity!!, currentState ?: state)
    }

  val isOffline: Boolean
    get() = channelValueEntity?.status?.offline == true

  val offlineState: ChannelState?
    get() = channelEntity?.let {
      GetChannelStateUseCase.getOfflineState(it.function, thermostatSubfunction)
    }

  private val thermostatSubfunction: ThermostatSubfunction?
    get() = channelEntity?.function?.hasThermostatSubfunction?.forTrue { channelValueEntity?.asThermostatValue()?.subfunction }

  /**
   * State reported by the device or null if it is not known - groups, scenes, offline channels and gates without opening sensor.
   */
  fun currentState(getChannelStateUseCase: GetChannelStateUseCase): ChannelState? {
    val channel = channelEntity ?: return null
    val value = channelValueEntity ?: return null

    if (value.status.offline) return null
    if (channel.function.stateFromSensor && value.subValueType.toInt() != SUBV_TYPE_SENSOR) return null

    return getChannelStateUseCase(channel, value)
  }

  private val SuplaFunction.stateFromSensor: Boolean
    get() = when (this) {
      SuplaFunction.CONTROLLING_THE_GATEWAY_LOCK,
      SuplaFunction.CONTROLLING_THE_GATE,
      SuplaFunction.CONTROLLING_THE_GARAGE_DOOR,
      SuplaFunction.CONTROLLING_THE_DOOR_LOCK -> true
      else -> false
    }

  private val state: ChannelState
    get() {
      val function = channelEntity?.function ?: groupEntity?.function
      val thermostatSubfunction = function?.hasThermostatSubfunction?.forTrue { channelValueEntity?.asThermostatValue()?.subfunction }

      return if (function != null) {
        GetChannelStateUseCase.getState(
          function = function,
          actionId = androidAutoItemEntity.action,
          thermostatSubfunction = thermostatSubfunction
        )
      } else {
        ChannelState.Default(ChannelState.Value.NOT_USED)
      }
    }
}
