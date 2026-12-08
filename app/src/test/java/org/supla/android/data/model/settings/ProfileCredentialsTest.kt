package org.supla.android.data.model.settings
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

import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test

class ProfileCredentialsTest {

  private val gson = GsonBuilder()
    .setFieldNamingStrategy { "renamed_${it.name}" }
    .create()

  private val storedCredentials = """{"accessIdPassword":"example","guid":[1,2],"authKey":[3,4]}"""
  private val credentials = ProfileCredentials("example", byteArrayOf(1, 2), byteArrayOf(3, 4))

  @Test
  fun `should read existing credentials when field names change`() {
    assertThat(gson.fromJson(storedCredentials, ProfileCredentials::class.java)).isEqualTo(credentials)
  }

  @Test
  fun `should write stable keys when field names change`() {
    assertThat(JsonParser.parseString(gson.toJson(credentials))).isEqualTo(JsonParser.parseString(storedCredentials))
  }
}
