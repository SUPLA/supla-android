package org.supla.android.data.source.remote.rest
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

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import org.supla.android.core.networking.suplacloud.SuplaDateConverter
import org.supla.android.data.source.remote.rest.channel.HistoryMeasurement
import org.supla.core.shared.data.model.rest.channel.ElectricityChannelDto
import org.supla.core.shared.data.model.rest.channel.ElectricityMeterConfigDto
import java.util.Date

class GsonModelNamesTest {

  private val gson = GsonBuilder()
    .setFieldNamingStrategy { "renamed_${it.name}" }
    .registerTypeAdapter(Date::class.java, SuplaDateConverter())
    .create()

  @Test
  fun `should write the Cloud login request with expected keys`() {
    val result = gson.toJson(CloudApiAuthRequest("user", "password"))

    assertThat(JsonParser.parseString(result))
      .isEqualTo(JsonParser.parseString("""{"username":"user","password":"password"}"""))
  }

  @Test
  fun `should read history measurements with original keys`() {
    val json = """{"date_timestamp":123,"phaseNo":2,"min":1.0,"max":3.0,"avg":2.0}"""

    assertThat(gson.fromJson(json, HistoryMeasurement::class.java))
      .isEqualTo(HistoryMeasurement(Date(123_000), 2, 1f, 3f, 2f))
  }

  @Test
  fun `should read shared channel models with original keys`() {
    val json = """
      {
        "remoteId":42,
        "config":{
          "pricePerUnit":0.5,
          "currency":"PLN",
          "voltageLoggerEnabled":true,
          "currentLoggerEnabled":false,
          "powerActiveLoggerEnabled":true
        }
      }
    """.trimIndent()

    assertThat(Gson().fromJson(json, ElectricityChannelDto::class.java))
      .isEqualTo(ElectricityChannelDto(42, ElectricityMeterConfigDto(0.5f, "PLN", true, false, true)))
  }
}
