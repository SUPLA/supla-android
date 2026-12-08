package org.supla.android.data.source.remote.rest.channel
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

import com.google.gson.annotations.SerializedName
import java.util.Date

enum class HistoryMeasurementType(val type: String) {
  VOLTAGE("voltageHistory"),
  CURRENT("currentHistory"),
  POWER_ACTIVE("powerActiveHistory")
}

data class HistoryMeasurement(
  @SerializedName("date_timestamp") override val date: Date,
  @SerializedName("phaseNo") val phaseNo: Int,
  @SerializedName("min") val min: Float,
  @SerializedName("max") val max: Float,
  @SerializedName("avg") val avg: Float
) : Measurement
