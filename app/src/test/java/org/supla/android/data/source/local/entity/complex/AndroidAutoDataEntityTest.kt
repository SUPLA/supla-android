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

import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.supla.android.data.model.general.ChannelState
import org.supla.android.data.source.local.entity.ChannelEntity
import org.supla.android.data.source.local.entity.ChannelValueEntity
import org.supla.android.data.source.remote.channel.SuplaChannelAvailabilityStatus
import org.supla.android.lib.SuplaChannelValue.SUBV_TYPE_NOT_SET_OR_OFFLINE
import org.supla.android.lib.SuplaChannelValue.SUBV_TYPE_SENSOR
import org.supla.android.usecases.channel.GetChannelStateUseCase
import org.supla.core.shared.data.model.general.SuplaFunction

class AndroidAutoDataEntityTest {

  private val getChannelStateUseCase = GetChannelStateUseCase(mockk())

  @Test
  fun `should get state of gate with opening sensor`() {
    val open = item(SuplaFunction.CONTROLLING_THE_GATE, subValueType = SUBV_TYPE_SENSOR, subValueHi = 0)
    val closed = item(SuplaFunction.CONTROLLING_THE_GATE, subValueType = SUBV_TYPE_SENSOR, subValueHi = 1)

    assertEquals(ChannelState.Default(ChannelState.Value.OPEN), open.currentState(getChannelStateUseCase))
    assertEquals(ChannelState.Default(ChannelState.Value.CLOSED), closed.currentState(getChannelStateUseCase))
  }

  @Test
  fun `should not get state of gate without opening sensor`() {
    val item = item(SuplaFunction.CONTROLLING_THE_GATE, subValueType = SUBV_TYPE_NOT_SET_OR_OFFLINE)

    assertNull(item.currentState(getChannelStateUseCase))
    assertFalse(item.isOffline)
  }

  @Test
  fun `should get state of light`() {
    val item = item(SuplaFunction.LIGHTSWITCH, closed = true)

    assertEquals(ChannelState.Default(ChannelState.Value.ON), item.currentState(getChannelStateUseCase))
  }

  @Test
  fun `should not get state when channel is offline`() {
    val item = item(SuplaFunction.LIGHTSWITCH, closed = true, status = SuplaChannelAvailabilityStatus.OFFLINE)

    assertNull(item.currentState(getChannelStateUseCase))
    assertTrue(item.isOffline)
  }

  @Test
  fun `should use inactive state for offline channel icon`() {
    val light = item(SuplaFunction.LIGHTSWITCH, closed = true, status = SuplaChannelAvailabilityStatus.OFFLINE)
    val gate = item(SuplaFunction.CONTROLLING_THE_GATE, status = SuplaChannelAvailabilityStatus.OFFLINE)

    assertEquals(GetChannelStateUseCase.getOfflineState(SuplaFunction.LIGHTSWITCH), light.offlineState)
    assertEquals(ChannelState.Value.OFF, light.offlineState?.value)
    assertEquals(GetChannelStateUseCase.getOfflineState(SuplaFunction.CONTROLLING_THE_GATE), gate.offlineState)
  }

  @Test
  fun `should not get state of group or scene`() {
    val item = AndroidAutoDataEntity(null, null, mockk(), null, mockk(), mockk())

    assertNull(item.currentState(getChannelStateUseCase))
    assertFalse(item.isOffline)
  }

  private fun item(
    function: SuplaFunction,
    status: SuplaChannelAvailabilityStatus = SuplaChannelAvailabilityStatus.ONLINE,
    subValueType: Int = 0,
    subValueHi: Int = 0,
    closed: Boolean = false
  ): AndroidAutoDataEntity {
    val channel: ChannelEntity = mockk { every { this@mockk.function } returns function }
    val value: ChannelValueEntity = mockk {
      every { this@mockk.status } returns status
      every { this@mockk.subValueType } returns subValueType.toShort()
      every { getSubValueHi() } returns subValueHi
      every { isClosed() } returns closed
    }

    return AndroidAutoDataEntity(channel, value, null, null, mockk(), mockk())
  }
}
