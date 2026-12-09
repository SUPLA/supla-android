package org.supla.android.usecases.app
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

import android.content.Context
import org.supla.android.core.infrastructure.BuildConfigProxy
import org.supla.android.core.infrastructure.DateProvider
import org.supla.android.core.infrastructure.ThreadHandler
import org.supla.android.core.infrastructure.storage.DebugFileLoggingTree
import org.supla.android.core.networking.suplaclient.SuplaClientEvent
import org.supla.android.core.networking.suplaclient.SuplaClientState
import org.supla.android.core.networking.suplaclient.SuplaClientStateHolder
import org.supla.android.core.notifications.NotificationsHelper
import org.supla.android.core.storage.EncryptedPreferences
import org.supla.android.data.source.ProfileRepository
import org.supla.android.db.room.app.AppDatabase
import org.supla.android.db.room.measurements.MeasurementsDatabase
import org.supla.android.usecases.icon.LoadUserIconsIntoCacheUseCase
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

private const val INITIALIZATION_MIN_TIME_MS = 500

@Singleton
class InitializationUseCase @Inject constructor(
  private val loadUserIconsIntoCacheUseCase: LoadUserIconsIntoCacheUseCase,
  private val measurementsDatabase: MeasurementsDatabase,
  private val encryptedPreferences: EncryptedPreferences,
  private val debugFileLoggingTree: DebugFileLoggingTree,
  private val notificationsHelper: NotificationsHelper,
  private val profileRepository: ProfileRepository,
  private val stateHolder: SuplaClientStateHolder,
  private val buildConfigProxy: BuildConfigProxy,
  private val threadHandler: ThreadHandler,
  private val dateProvider: DateProvider,
  private val appDatabase: AppDatabase
) {
  operator fun invoke(context: Context) {
    setupDebugFileLogging()
    val initializationStartTime = dateProvider.currentTimestamp()

    // Open databases and migrate if needed.
    migrateDatabases(context)

    // Check if there is an active profile
    val profileFound = try {
      profileRepository.findActiveProfile().blockingGet().active
    } catch (_: Exception) {
      // No active profile
      false
    }

    // Check pin
    val pinRequired = try {
      encryptedPreferences.lockScreenSettings.pinForAppRequired
    } catch (exception: Exception) {
      Timber.e(exception, "Could not check lock screen settings!")
      stateHolder.handleEvent(SuplaClientEvent.Error(SuplaClientState.Reason.LockSettingsUnavailable))
      return
    }

    // Wait a moment to avoid screen blinking
    val initializationEndTime = dateProvider.currentTimestamp()
    val initializationTime = initializationEndTime - initializationStartTime
    if (initializationTime < INITIALIZATION_MIN_TIME_MS) {
      try {
        threadHandler.sleep(INITIALIZATION_MIN_TIME_MS - initializationTime)
      } catch (_: Exception) {
        // Nothing to do
      }
    }

    if (profileFound) {
      loadUserIconsIntoCacheUseCase.invoke().blockingAwait()
    }

    notificationsHelper.registerForToken()

    // Go to next state
    Timber.d("Active profile found: $profileFound, pin required: $pinRequired")
    if (pinRequired) {
      stateHolder.handleEvent(SuplaClientEvent.Lock)
    } else if (profileFound) {
      stateHolder.handleEvent(SuplaClientEvent.Initialized)
    } else {
      stateHolder.handleEvent(SuplaClientEvent.NoAccount)
    }
  }

  private fun setupDebugFileLogging() {
    val enabled = try {
      encryptedPreferences.devLogActive
    } catch (exception: Exception) {
      Timber.w(exception, "Could not read the debug file logging setting")
      return
    }

    if (enabled && debugFileLoggingTree !in Timber.forest()) {
      Timber.plant(debugFileLoggingTree)
    }
  }

  private fun migrateDatabases(context: Context) {
    try {
      appDatabase.openHelper.readableDatabase
      measurementsDatabase.openHelper.readableDatabase
    } catch (exception: Exception) {
      if (buildConfigProxy.debug) {
        throw exception
      }

      Timber.e(exception, "Could not migrate database, trying to delete it")
      context.deleteDatabase(AppDatabase.NAME)
      context.deleteDatabase(MeasurementsDatabase.NAME)
      Timber.e("Database deletion finished")
    }
  }
}
