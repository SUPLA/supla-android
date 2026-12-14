package org.supla.android.core.networking.suplaclient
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

import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import org.supla.core.shared.data.model.suplaclient.SuplaClientEvent
import org.supla.core.shared.data.model.suplaclient.SuplaClientState
import org.supla.core.shared.data.model.suplaclient.SuplaClientStateResult.Stay
import org.supla.core.shared.data.model.suplaclient.SuplaClientStateResult.Transition

class SuplaClientLocalNetworkPermissionTest {
  @Test
  fun `should wait for permission instead of restarting in the foreground`() {
    val reason = SuplaClientState.Reason.LocalNetworkPermissionNeeded
    val finished = SuplaClientState.Finished(reason)

    val disconnecting = SuplaClientState.Disconnecting(reason)
    assertThat(SuplaClientState.Connecting().nextState(SuplaClientEvent.Cancel(reason), foreground = true))
      .isEqualTo(Transition(disconnecting))
    assertThat(disconnecting.nextState(SuplaClientEvent.Finished(mockk()), foreground = true)).isEqualTo(Transition(finished))
    assertThat(finished.nextState(SuplaClientEvent.OnStart, foreground = true)).isEqualTo(Stay)
    assertThat(finished.nextState(SuplaClientEvent.RetryRequested, foreground = true)).isEqualTo(Stay)
    assertThat(finished.nextState(SuplaClientEvent.LocalNetworkPermissionGranted, foreground = true))
      .isEqualTo(Transition(SuplaClientState.Starting()))
  }

  @Test
  fun `should ignore a permission callback once the connection is running`() {
    assertThat(SuplaClientState.Connecting().nextState(SuplaClientEvent.LocalNetworkPermissionGranted, foreground = true)).isEqualTo(Stay)
  }
}
