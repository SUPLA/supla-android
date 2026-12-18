package org.supla.core.shared.data.model.suplaclient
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

import org.supla.core.shared.networking.SuplaClientSharedApi
import kotlin.concurrent.Volatile

interface SuplaSessionPlatform {
  fun publishState(state: SuplaClientState)
  fun scheduleInitialization()
  fun buildAndStartClient(password: String?): SuplaClientSharedApi
  fun reportClientStartFailure(error: Throwable)
  fun isSameClient(current: SuplaClientSharedApi, finished: SuplaClientSharedApi): Boolean = current === finished
}

/** The platform delivers events and executes these operations on the same serial queue. */
class SuplaAppStateHolder(private val platform: SuplaSessionPlatform) {
  var state: SuplaClientState = SuplaClientState.Initialization()
    private set

  private var foreground = false
  private var pendingClientStop: ((Throwable?) -> Unit)? = null

  @Volatile
  var client: SuplaClientSharedApi? = null
    private set

  fun handleEvent(event: SuplaClientEvent) {
    when (event) {
      SuplaClientEvent.OnStart -> foreground = true
      SuplaClientEvent.OnStop -> foreground = false
      is SuplaClientEvent.Finished -> if (!releaseFinishedClient(event.client)) return
      else -> Unit
    }

    when (val result = state.nextState(event, foreground)) {
      SuplaClientStateResult.Stay -> if (event is SuplaClientEvent.DisconnectRequested) event.onReady(null)
      is SuplaClientStateResult.Transition -> applyTransition(result.state, event)
      is SuplaClientStateResult.Rejected -> rejectEvent(event, result.error)
    }

    if (event is SuplaClientEvent.Finished || event == SuplaClientEvent.StopNotNeeded) completeClientStop()
  }

  internal fun scheduleInitialization() = platform.scheduleInitialization()

  internal fun startClient(password: String?) {
    try {
      check(client == null) { "Another SUPLA client is still active" }
      client = platform.buildAndStartClient(password)
    } catch (error: RuntimeException) {
      platform.reportClientStartFailure(error)
      handleEvent(SuplaClientEvent.Error(SuplaClientState.Reason.ClientStartFailed))
    }
  }

  internal fun stopClient(reason: SuplaClientState.Reason?, onStopped: ((Throwable?) -> Unit)? = null) {
    if (onStopped != null) {
      if (pendingClientStop != null) {
        onStopped(IllegalStateException("The client is already stopping"))
        return
      }
      pendingClientStop = onStopped
    }

    val activeClient = client
    if (activeClient == null) {
      handleEvent(SuplaClientEvent.StopNotNeeded)
      return
    }

    try {
      if (!activeClient.canceled()) activeClient.cancel(reason)
    } catch (error: RuntimeException) {
      if (onStopped == null) throw error
      completeClientStop(error)
    }
  }

  internal fun completeClientStop(error: Throwable? = null) {
    val onStopped = pendingClientStop ?: return
    pendingClientStop = null
    onStopped(error)
  }

  private fun releaseFinishedClient(finishedClient: SuplaClientSharedApi): Boolean {
    val currentClient = client ?: return false
    if (!platform.isSameClient(currentClient, finishedClient)) return false
    client = null
    return true
  }

  private fun applyTransition(nextState: SuplaClientState, event: SuplaClientEvent) {
    state = nextState
    platform.publishState(nextState)
    nextState.onEnter(this, event)
  }

  private fun rejectEvent(event: SuplaClientEvent, error: IllegalStateException) {
    when (event) {
      is SuplaClientEvent.ProfileSwitchStarted -> event.onReady(error)
      is SuplaClientEvent.AddWizardStarted -> event.onReady(error)
      is SuplaClientEvent.DisconnectRequested -> event.onReady(error)
      else -> throw error
    }
  }
}
