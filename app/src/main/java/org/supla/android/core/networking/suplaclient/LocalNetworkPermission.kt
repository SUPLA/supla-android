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
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import org.supla.android.core.permissions.PermissionsHelper

object LocalNetworkPermission {
  enum class Status { NotRequired, Granted, Denied }

  fun status(context: Context): Status = status(Build.VERSION.SDK_INT) { permission ->
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
  }

  fun status(permissionsHelper: PermissionsHelper): Status =
    status(Build.VERSION.SDK_INT, permissionsHelper::checkPermissionGranted)

  internal fun status(sdkInt: Int, checkPermissionGranted: (String) -> Boolean): Status =
    when {
      sdkInt < Build.VERSION_CODES.CINNAMON_BUN -> Status.NotRequired
      checkPermissionGranted(Manifest.permission.ACCESS_LOCAL_NETWORK) -> Status.Granted
      else -> Status.Denied
    }

  @JvmStatic
  fun isNeededForMdns(context: Context, host: String): Boolean =
    isMdnsHost(host) && status(context) == Status.Denied

  internal fun isMdnsHost(host: String): Boolean =
    host.trim().removeSuffix(".").endsWith(".local", ignoreCase = true)
}
