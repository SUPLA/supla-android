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

import android.Manifest
import android.os.Build.VERSION_CODES
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test

class LocalNetworkPermissionTest {
  @Test
  fun `should not check permission below Android 17`() {
    val status = LocalNetworkPermission.status(VERSION_CODES.BAKLAVA) { error("Permission should not be checked") }

    assertThat(status).isEqualTo(LocalNetworkPermission.Status.NotRequired)
  }

  @Test
  fun `should distinguish granted and denied permission on Android 17`() {
    val granted = LocalNetworkPermission.status(VERSION_CODES.CINNAMON_BUN) { permission ->
      permission == Manifest.permission.ACCESS_LOCAL_NETWORK
    }
    val denied = LocalNetworkPermission.status(VERSION_CODES.CINNAMON_BUN) { false }

    assertThat(granted).isEqualTo(LocalNetworkPermission.Status.Granted)
    assertThat(denied).isEqualTo(LocalNetworkPermission.Status.Denied)
  }

  @Test
  fun `should recognize mDNS host names`() {
    assertThat(listOf("server.local", "Server.LOCAL.", " server.local ")).allMatch(LocalNetworkPermission::isMdnsHost)
  }

  @Test
  fun `should leave other hosts to the connection code`() {
    assertThat(listOf("192.168.4.1", "fe80::1", "100.64.0.1", "server.lan", "server.local.example.org", ""))
      .noneMatch(LocalNetworkPermission::isMdnsHost)
  }
}
