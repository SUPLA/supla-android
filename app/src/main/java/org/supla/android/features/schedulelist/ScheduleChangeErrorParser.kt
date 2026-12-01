package org.supla.android.features.schedulelist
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

import androidx.annotation.StringRes
import org.json.JSONObject
import org.supla.android.R
import retrofit2.HttpException

internal object ScheduleChangeErrorParser {

  @StringRes
  fun messageResource(error: Exception): Int {
    val httpException = error as? HttpException ?: return R.string.schedule_change_error_generic
    val serverMessage = readApiErrorMessage(httpException)

    return when (httpException.code()) {
      400 -> parseBadRequestMessage(serverMessage)
      403 -> R.string.schedule_change_error_forbidden
      404 -> R.string.schedule_change_error_not_found
      409 -> if (serverMessage?.startsWith(VALVE_MANUALLY_CLOSED_ERROR_PREFIX) == true) {
        R.string.schedule_change_error_valve_manually_closed
      } else {
        R.string.schedule_change_error_generic
      }
      else -> R.string.schedule_change_error_generic
    }
  }

  private fun parseBadRequestMessage(serverMessage: String?): Int = when {
    serverMessage == DEVICE_DISABLED_MESSAGE -> R.string.schedule_change_error_device_disabled
    serverMessage == NO_UPCOMING_EXECUTION_MESSAGE -> R.string.schedule_change_error_no_upcoming_execution
    serverMessage in INVALID_SCHEDULE_TIMING_ERRORS -> R.string.schedule_change_error_invalid_timing
    isScheduleConfigurationError(serverMessage) -> R.string.schedule_change_error_invalid_configuration
    else -> R.string.schedule_change_error_generic
  }

  private fun readApiErrorMessage(error: HttpException): String? =
    runCatching {
      error.response()
        ?.errorBody()
        ?.string()
        ?.let { JSONObject(it).optString("message").takeIf(String::isNotBlank) }
    }.getOrNull()

  private fun isScheduleConfigurationError(message: String?): Boolean {
    if (message == null) return false

    return message in INVALID_SCHEDULE_CONFIGURATION_ERRORS ||
      message.startsWith("Invalid schedule config") ||
      (message.startsWith("Action ") && message.endsWith(" cannot be executed on this channel.")) ||
      message.startsWith("Invalid color definition ") ||
      message.startsWith("You cant set ") ||
      (message.startsWith("Mode ") && message.contains(" cannot be used with this channel."))
  }

  private const val DEVICE_DISABLED_MESSAGE = "The device is disabled"
  private const val NO_UPCOMING_EXECUTION_MESSAGE = "Cannot calculate when to run the schedule - incorrect configuration?"
  private const val VALVE_MANUALLY_CLOSED_ERROR_PREFIX =
    "The valve cannot be opened via a direct link or via API once it has been closed manually."

  private val INVALID_SCHEDULE_TIMING_ERRORS = setOf(
    "Invalid schedule.",
    "Invalid CRON expression.",
    "Invalid year.",
    "Impossible cron expression."
  )

  private val INVALID_SCHEDULE_CONFIGURATION_ERRORS = setOf(
    "No schedule mode given.",
    "You cannot control schedule with schedule.",
    "No schedule configuration.",
    "Config of the schedule is too complicated.",
    "Too many actions in this schedule.",
    "This action is not supported in schedules.",
    "This action is not supported by the hardware.",
    "This action is not supposed to have any parameters.",
    "Cannot execute the requested action on channel group.",
    "Cannot execute the requested action CLOSE on channel group.",
    "SET DIGIGLASS action can be executed on channels only.",
    "Only durationMs parameter is allowed.",
    "Maximum duration is one year.",
    "Invalid number of parameters.",
    "You have to set either percentage and/or tilt.",
    "Opening percent missing.",
    "Choose the source channel.",
    "Source and target channel must be different.",
    "Source channel must have the same function.",
    "You need to specify at least brightness or color for this action.",
    "Invalid action parameters",
    "Parameter temperature is required.",
    "At least one of temperatureHeat, temperatureCool is required.",
    "Too small difference between heat and cool temperatures.",
    "Cannot set temperatureHeat.",
    "Cannot set temperatureCool.",
    "Notification must have a body.",
    "Notification must have recipients.",
    "You must set sections with transparent or opaque parameters or both."
  )
}
