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

import org.supla.core.shared.data.model.suplaclient.SuplaClientStateResult.Rejected
import org.supla.core.shared.data.model.suplaclient.SuplaClientStateResult.Stay
import org.supla.core.shared.data.model.suplaclient.SuplaClientStateResult.Transition

sealed interface SuplaClientStateResult {
  data object Stay : SuplaClientStateResult
  data class Transition(val state: SuplaClientState) : SuplaClientStateResult
  data class Rejected(val error: IllegalStateException) : SuplaClientStateResult
}

sealed interface SuplaClientState {

  fun nextState(event: SuplaClientEvent, foreground: Boolean): SuplaClientStateResult

  fun onEnter(holder: SuplaAppStateHolder, event: SuplaClientEvent) = Unit

  data class Initialization(val initialized: Boolean = false) : SuplaClientState {
    override fun onEnter(holder: SuplaAppStateHolder, event: SuplaClientEvent) {
      if (event == SuplaClientEvent.RetryRequested) holder.scheduleInitialization()
    }

    override fun nextState(event: SuplaClientEvent, foreground: Boolean): SuplaClientStateResult {
      return when (event) {
        SuplaClientEvent.OnStart -> if (initialized) Transition(Starting()) else Stay
        SuplaClientEvent.OnStop,
        SuplaClientEvent.NetworkConnected,
        SuplaClientEvent.RetryRequested,
        SuplaClientEvent.LocalNetworkPermissionGranted,
        SuplaClientEvent.ProfileActivated,
        is SuplaClientEvent.DisconnectRequested,
        is SuplaClientEvent.StopRequested,
        SuplaClientEvent.StopNotNeeded,
        is SuplaClientEvent.Finished -> Stay
        SuplaClientEvent.Lock -> Transition(Locked)
        SuplaClientEvent.Initialized -> if (foreground) Transition(Starting()) else Transition(copy(initialized = true))
        SuplaClientEvent.NoAccount -> Transition(FirstProfileCreation)
        // Unexpected events
        is SuplaClientEvent.AddWizardStarted -> rejectWizard("Unexpected event in Initialization")
        is SuplaClientEvent.ProfileSwitchStarted -> rejectProfileSwitch()
        SuplaClientEvent.FirstProfileCreated -> Rejected(IllegalEvent.IllegalFirstProfileCreatedEvent("Unexpected event in Initialization"))
        is SuplaClientEvent.LoginDataProvided -> Rejected(IllegalEvent.IllegalLoginDataProvidedEvent("Unexpected event in Initialization"))
        SuplaClientEvent.Error(Reason.LockSettingsUnavailable) -> Transition(InitializationFailed)
        else -> Rejected(IllegalStateException("Unexpected event in Initialization: $event"))
      }
    }
  }

  data object InitializationFailed : SuplaClientState {
    override fun nextState(event: SuplaClientEvent, foreground: Boolean): SuplaClientStateResult =
      when (event) {
        SuplaClientEvent.RetryRequested -> Transition(Initialization())
        is SuplaClientEvent.AddWizardStarted -> rejectWizard()
        is SuplaClientEvent.ProfileSwitchStarted -> rejectProfileSwitch()
        is SuplaClientEvent.LoginDataProvided ->
          Rejected(IllegalEvent.IllegalLoginDataProvidedEvent("Unexpected event in InitializationFailed"))
        else -> Stay
      }
  }

  data class SwitchingProfile(
    val lockRequested: Boolean = false,
    internal val waitingForClient: Boolean = true
  ) : SuplaClientState {
    override fun onEnter(holder: SuplaAppStateHolder, event: SuplaClientEvent) {
      when (event) {
        is SuplaClientEvent.ProfileSwitchStarted -> holder.stopClient(reason = null) { error ->
          if (error != null) holder.handleEvent(SuplaClientEvent.Error(Reason.ProfileSwitchFailed))
          event.onReady(error)
        }
        else -> Unit
      }
    }

    override fun nextState(event: SuplaClientEvent, foreground: Boolean): SuplaClientStateResult = when (event) {
      SuplaClientEvent.Lock -> if (!lockRequested) Transition(copy(lockRequested = true)) else Stay
      is SuplaClientEvent.StopRequested ->
        if (!foreground && event.lockRequested && !lockRequested) Transition(copy(lockRequested = true)) else Stay
      is SuplaClientEvent.Finished,
      SuplaClientEvent.StopNotNeeded -> if (waitingForClient) Transition(copy(waitingForClient = false)) else Stay
      SuplaClientEvent.ProfileActivated -> if (waitingForClient) Stay else finishSwitch(Starting(), foreground)
      SuplaClientEvent.NoAccount -> when {
        waitingForClient -> Stay
        lockRequested -> Transition(Locked)
        else -> Transition(FirstProfileCreation)
      }
      SuplaClientEvent.Error(Reason.ProfileSwitchFailed) -> finishSwitch(Finished(), foreground)
      is SuplaClientEvent.AddWizardStarted -> rejectWizard()
      is SuplaClientEvent.ProfileSwitchStarted -> rejectProfileSwitch()
      is SuplaClientEvent.DisconnectRequested -> rejectDisconnect()
      is SuplaClientEvent.LoginDataProvided -> Rejected(IllegalEvent.IllegalLoginDataProvidedEvent("Unexpected event in SwitchingProfile"))
      else -> Stay
    }

    private fun finishSwitch(nextState: SuplaClientState, foreground: Boolean): SuplaClientStateResult = when {
      lockRequested -> Transition(Locked)
      !foreground -> Transition(Finished(Reason.AppInBackground))
      else -> Transition(nextState)
    }
  }

  data object Locked : SuplaClientState {
    override fun nextState(event: SuplaClientEvent, foreground: Boolean): SuplaClientStateResult {
      return when (event) {
        SuplaClientEvent.Lock,
        SuplaClientEvent.OnStart,
        SuplaClientEvent.OnStop,
        SuplaClientEvent.NetworkConnected,
        SuplaClientEvent.RetryRequested,
        SuplaClientEvent.LocalNetworkPermissionGranted,
        SuplaClientEvent.ProfileActivated,
        SuplaClientEvent.FirstProfileCreated,
        is SuplaClientEvent.StopRequested,
        SuplaClientEvent.StopNotNeeded,
        is SuplaClientEvent.Finished -> Stay
        is SuplaClientEvent.DisconnectRequested -> Transition(Locking)
        SuplaClientEvent.Unlock -> Transition(Starting())
        SuplaClientEvent.NoAccount -> Transition(FirstProfileCreation)
        // others which should not occur
        SuplaClientEvent.Connected -> Rejected(IllegalEvent.IllegalConnectedEvent("Unexpected event in Locked"))
        SuplaClientEvent.Connecting -> Rejected(IllegalEvent.IllegalConnectingEvent("Unexpected event in Locked"))
        is SuplaClientEvent.Cancel -> Rejected(IllegalEvent.IllegalCancelEvent("Unexpected event in Locked"))
        is SuplaClientEvent.Error -> Rejected(IllegalEvent.IllegalErrorEvent("Unexpected event in Locked"))
        SuplaClientEvent.Initialized -> Rejected(IllegalEvent.IllegalInitializedEvent("Unexpected event in Locked"))
        is SuplaClientEvent.AddWizardStarted -> rejectWizard("Unexpected event in Locked")
        is SuplaClientEvent.ProfileSwitchStarted -> rejectProfileSwitch()
        SuplaClientEvent.AddWizardFinished -> Rejected(IllegalEvent.IllegalAddWizardFinishedEvent("Unexpected event in Locked"))
        is SuplaClientEvent.LoginDataProvided -> Rejected(IllegalEvent.IllegalLoginDataProvidedEvent("Unexpected event in Locked"))
      }
    }
  }

  data object FirstProfileCreation : SuplaClientState {
    override fun nextState(event: SuplaClientEvent, foreground: Boolean): SuplaClientStateResult {
      return when (event) {
        SuplaClientEvent.FirstProfileCreated -> Transition(Starting())
        SuplaClientEvent.OnStart,
        SuplaClientEvent.OnStop,
        SuplaClientEvent.NetworkConnected,
        SuplaClientEvent.RetryRequested,
        SuplaClientEvent.LocalNetworkPermissionGranted,
        SuplaClientEvent.ProfileActivated,
        is SuplaClientEvent.DisconnectRequested,
        is SuplaClientEvent.StopRequested,
        SuplaClientEvent.StopNotNeeded,
        is SuplaClientEvent.Finished -> Stay
        // others which should not occur
        SuplaClientEvent.Connecting -> Rejected(IllegalEvent.IllegalConnectingEvent("Unexpected event in FirstProfileCreation"))
        SuplaClientEvent.Connected -> Rejected(IllegalEvent.IllegalConnectedEvent("Unexpected event in FirstProfileCreation"))
        is SuplaClientEvent.Cancel -> Rejected(IllegalEvent.IllegalCancelEvent("Unexpected event in FirstProfileCreation"))
        is SuplaClientEvent.Error -> Rejected(IllegalEvent.IllegalErrorEvent("Unexpected event in FirstProfileCreation"))
        SuplaClientEvent.Initialized -> Rejected(IllegalEvent.IllegalInitializedEvent("Unexpected event in FirstProfileCreation"))
        SuplaClientEvent.Lock -> Rejected(IllegalEvent.IllegalLockEvent("Unexpected event in FirstProfileCreation"))
        SuplaClientEvent.NoAccount -> Rejected(IllegalEvent.IllegalNoAccountEvent("Unexpected event in FirstProfileCreation"))
        SuplaClientEvent.Unlock -> Rejected(IllegalEvent.IllegalUnlockEvent("Unexpected event in FirstProfileCreation"))
        is SuplaClientEvent.AddWizardStarted -> rejectWizard("Unexpected event in FirstProfileCreation")
        is SuplaClientEvent.ProfileSwitchStarted -> rejectProfileSwitch()
        SuplaClientEvent.AddWizardFinished ->
          Rejected(IllegalEvent.IllegalAddWizardFinishedEvent("Unexpected event in FirstProfileCreation"))
        is SuplaClientEvent.LoginDataProvided ->
          Rejected(IllegalEvent.IllegalLoginDataProvidedEvent("Unexpected ev. in FirstProfileCreation"))
      }
    }
  }

  data class Starting(val reason: Reason? = null) : SuplaClientState {
    override fun onEnter(holder: SuplaAppStateHolder, event: SuplaClientEvent) {
      val password = (event as? SuplaClientEvent.LoginDataProvided)?.password
      holder.startClient(password)
    }

    override fun nextState(event: SuplaClientEvent, foreground: Boolean): SuplaClientStateResult = when (event) {
      SuplaClientEvent.Connecting -> Transition(Connecting(reason.takeUnless { it == Reason.NoNetwork }))
      SuplaClientEvent.Connected -> Transition(Connected)
      is SuplaClientEvent.AddWizardStarted -> Transition(AddingDevice())
      is SuplaClientEvent.ProfileSwitchStarted -> Transition(SwitchingProfile())
      is SuplaClientEvent.DisconnectRequested -> Transition(Disconnecting(disconnectRequested = true))
      is SuplaClientEvent.StopRequested -> stop(event, foreground)
      SuplaClientEvent.Error(Reason.ClientStartFailed) -> Transition(Finished(Reason.ClientStartFailed))
      is SuplaClientEvent.Finished -> Transition(Finished(reason))
      is SuplaClientEvent.Cancel -> Transition(Disconnecting(event.reason))
      is SuplaClientEvent.LoginDataProvided -> Rejected(IllegalEvent.IllegalLoginDataProvidedEvent("Unexpected event in Starting"))
      SuplaClientEvent.NoAccount -> Rejected(IllegalEvent.IllegalNoAccountEvent("Unexpected event in Starting"))
      SuplaClientEvent.FirstProfileCreated -> Rejected(IllegalEvent.IllegalFirstProfileCreatedEvent("Unexpected event in Starting"))
      SuplaClientEvent.Unlock -> Rejected(IllegalEvent.IllegalUnlockEvent("Unexpected event in Starting"))
      else -> Stay
    }
  }

  data class Connecting(val reason: Reason? = null) : SuplaClientState {
    override fun nextState(event: SuplaClientEvent, foreground: Boolean): SuplaClientStateResult {
      return when (event) {
        SuplaClientEvent.Connected -> Transition(Connected)
        is SuplaClientEvent.AddWizardStarted -> Transition(AddingDevice())
        is SuplaClientEvent.ProfileSwitchStarted -> Transition(SwitchingProfile())
        is SuplaClientEvent.DisconnectRequested -> Transition(Disconnecting(disconnectRequested = true))
        SuplaClientEvent.Connecting,
        SuplaClientEvent.Initialized,
        SuplaClientEvent.RetryRequested,
        SuplaClientEvent.LocalNetworkPermissionGranted,
        SuplaClientEvent.ProfileActivated,
        SuplaClientEvent.OnStop,
        SuplaClientEvent.OnStart -> Stay
        SuplaClientEvent.Lock -> Transition(Locked)
        is SuplaClientEvent.StopRequested -> stop(event, foreground)
        SuplaClientEvent.StopNotNeeded -> Stay
        SuplaClientEvent.NetworkConnected -> if (reason != null) Transition(Connecting()) else Stay
        is SuplaClientEvent.Cancel -> Transition(Disconnecting(event.reason))
        is SuplaClientEvent.Error -> Transition(Connecting(event.reason))
        is SuplaClientEvent.Finished -> Transition(Finished(reason))
        // others which should not occur
        is SuplaClientEvent.LoginDataProvided -> Rejected(IllegalEvent.IllegalLoginDataProvidedEvent("Unexpected event in Connecting"))
        SuplaClientEvent.NoAccount -> Rejected(IllegalEvent.IllegalNoAccountEvent("Unexpected event in Connecting"))
        SuplaClientEvent.FirstProfileCreated -> Rejected(IllegalEvent.IllegalFirstProfileCreatedEvent("Unexpected event in Connecting"))
        SuplaClientEvent.Unlock -> Rejected(IllegalEvent.IllegalUnlockEvent("Unexpected event in Connecting"))
        SuplaClientEvent.AddWizardFinished -> Stay
      }
    }
  }

  data object Connected : SuplaClientState {
    override fun nextState(event: SuplaClientEvent, foreground: Boolean): SuplaClientStateResult {
      return when (event) {
        is SuplaClientEvent.AddWizardStarted -> Transition(AddingDevice())
        is SuplaClientEvent.ProfileSwitchStarted -> Transition(SwitchingProfile())
        is SuplaClientEvent.DisconnectRequested -> Transition(Disconnecting(disconnectRequested = true))
        SuplaClientEvent.OnStart,
        SuplaClientEvent.OnStop,
        SuplaClientEvent.RetryRequested,
        SuplaClientEvent.LocalNetworkPermissionGranted,
        SuplaClientEvent.ProfileActivated,
        SuplaClientEvent.FirstProfileCreated,
        SuplaClientEvent.NetworkConnected -> Stay
        SuplaClientEvent.Connecting -> Transition(Connecting())
        SuplaClientEvent.Lock -> Transition(Locked)
        is SuplaClientEvent.StopRequested -> stop(event, foreground)
        SuplaClientEvent.StopNotNeeded -> Stay
        is SuplaClientEvent.Cancel -> Transition(Disconnecting(event.reason))
        is SuplaClientEvent.Finished -> Transition(Finished())
        is SuplaClientEvent.Error -> Transition(Connecting(event.reason))
        // others which should not occur
        is SuplaClientEvent.LoginDataProvided -> Rejected(IllegalEvent.IllegalLoginDataProvidedEvent("Unexpected event in Connected"))
        SuplaClientEvent.Connected -> Rejected(IllegalEvent.IllegalConnectedEvent("Unexpected event in Connected"))
        SuplaClientEvent.Initialized -> Rejected(IllegalEvent.IllegalInitializedEvent("Unexpected event in Connected"))
        SuplaClientEvent.NoAccount -> Rejected(IllegalEvent.IllegalNoAccountEvent("Unexpected event in Connected"))
        SuplaClientEvent.Unlock -> Rejected(IllegalEvent.IllegalUnlockEvent("Unexpected event in Connected"))
        SuplaClientEvent.AddWizardFinished -> Stay
      }
    }
  }

  data class Disconnecting(val reason: Reason? = null, val disconnectRequested: Boolean = false) : SuplaClientState {
    override fun onEnter(holder: SuplaAppStateHolder, event: SuplaClientEvent) {
      when (event) {
        is SuplaClientEvent.StopRequested -> holder.stopClient(event.reason)
        is SuplaClientEvent.DisconnectRequested -> holder.stopClient(reason = null, event.onReady)
        else -> Unit
      }
    }

    override fun nextState(event: SuplaClientEvent, foreground: Boolean): SuplaClientStateResult {
      return when (event) {
        is SuplaClientEvent.AddWizardStarted -> if (disconnectRequested) rejectWizard() else Transition(AddingDevice())
        is SuplaClientEvent.ProfileSwitchStarted -> if (disconnectRequested) rejectProfileSwitch() else Transition(SwitchingProfile())
        is SuplaClientEvent.DisconnectRequested -> Transition(copy(disconnectRequested = true))
        is SuplaClientEvent.StopRequested -> if (disconnectRequested && !event.lockRequested) Stay else stop(event, foreground)
        SuplaClientEvent.OnStart,
        SuplaClientEvent.OnStop,
        is SuplaClientEvent.Cancel,
        SuplaClientEvent.Connecting,
        SuplaClientEvent.Connected,
        SuplaClientEvent.NetworkConnected,
        SuplaClientEvent.RetryRequested,
        SuplaClientEvent.LocalNetworkPermissionGranted,
        SuplaClientEvent.ProfileActivated,
        SuplaClientEvent.FirstProfileCreated,
        SuplaClientEvent.Initialized -> Stay
        SuplaClientEvent.Lock -> Transition(Locking)
        SuplaClientEvent.StopNotNeeded,
        is SuplaClientEvent.Finished ->
          if (!disconnectRequested && reason == Reason.AppInBackground &&
            foreground
          ) {
            Transition(Starting())
          } else {
            Transition(Finished(reason))
          }
        is SuplaClientEvent.Error -> if (reason == null) Transition(copy(reason = event.reason)) else Stay
        // others which should not occur
        is SuplaClientEvent.LoginDataProvided -> Rejected(IllegalEvent.IllegalLoginDataProvidedEvent("Unexpected event in Disconnecting"))
        SuplaClientEvent.NoAccount -> Rejected(IllegalEvent.IllegalNoAccountEvent("Unexpected event in Disconnecting"))
        SuplaClientEvent.Unlock -> Rejected(IllegalEvent.IllegalUnlockEvent("Unexpected event in Disconnecting"))
        SuplaClientEvent.AddWizardFinished -> Stay
      }
    }
  }

  data class AddingDevice(
    val waitingForClient: Boolean = true,
    val lockRequested: Boolean = false,
    val finishRequested: Boolean = false
  ) : SuplaClientState {
    override fun onEnter(holder: SuplaAppStateHolder, event: SuplaClientEvent) {
      when (event) {
        is SuplaClientEvent.AddWizardStarted -> {
          if (waitingForClient) holder.stopClient(Reason.AddWizardStarted, event.onReady) else event.onReady(null)
        }
        is SuplaClientEvent.Finished, SuplaClientEvent.StopNotNeeded -> {
          holder.completeClientStop(
            if (finishRequested) IllegalStateException("Device configuration has already ended") else null
          )
          if (finishRequested) holder.handleEvent(SuplaClientEvent.AddWizardFinished)
        }
        else -> Unit
      }
    }

    override fun nextState(event: SuplaClientEvent, foreground: Boolean): SuplaClientStateResult = when (event) {
      is SuplaClientEvent.AddWizardStarted -> if (finishRequested) rejectWizard() else Transition(this)
      is SuplaClientEvent.ProfileSwitchStarted -> rejectProfileSwitch()
      is SuplaClientEvent.DisconnectRequested -> rejectDisconnect()
      is SuplaClientEvent.Finished, SuplaClientEvent.StopNotNeeded ->
        if (waitingForClient) Transition(copy(waitingForClient = false)) else Stay
      SuplaClientEvent.Lock -> if (lockRequested) Stay else Transition(copy(lockRequested = true))
      is SuplaClientEvent.StopRequested ->
        if (!foreground && event.lockRequested && !lockRequested) Transition(copy(lockRequested = true)) else Stay
      SuplaClientEvent.AddWizardFinished -> when {
        waitingForClient -> if (finishRequested) Stay else Transition(copy(finishRequested = true))
        lockRequested -> Transition(Locked)
        foreground -> Transition(Starting())
        else -> Transition(Finished(Reason.AppInBackground))
      }
      else -> Stay
    }
  }

  data object Locking : SuplaClientState {
    override fun onEnter(holder: SuplaAppStateHolder, event: SuplaClientEvent) {
      when (event) {
        is SuplaClientEvent.StopRequested -> holder.stopClient(event.reason)
        is SuplaClientEvent.DisconnectRequested -> holder.stopClient(reason = null, event.onReady)
        else -> Unit
      }
    }

    override fun nextState(event: SuplaClientEvent, foreground: Boolean): SuplaClientStateResult {
      return when (event) {
        SuplaClientEvent.OnStart,
        SuplaClientEvent.OnStop,
        SuplaClientEvent.Lock,
        is SuplaClientEvent.StopRequested,
        is SuplaClientEvent.Cancel,
        SuplaClientEvent.RetryRequested,
        SuplaClientEvent.LocalNetworkPermissionGranted,
        SuplaClientEvent.ProfileActivated,
        SuplaClientEvent.FirstProfileCreated,
        SuplaClientEvent.NetworkConnected,
        SuplaClientEvent.Connected,
        SuplaClientEvent.Connecting,
        is SuplaClientEvent.Error -> Stay
        SuplaClientEvent.StopNotNeeded,
        is SuplaClientEvent.Finished -> Transition(Locked)
        is SuplaClientEvent.DisconnectRequested -> Transition(this)
        // others which should not occur
        is SuplaClientEvent.LoginDataProvided -> Rejected(IllegalEvent.IllegalLoginDataProvidedEvent("Unexpected event in Locking"))
        SuplaClientEvent.Initialized -> Rejected(IllegalEvent.IllegalInitializedEvent("Unexpected event in Locking"))
        SuplaClientEvent.NoAccount -> Rejected(IllegalEvent.IllegalNoAccountEvent("Unexpected event in Locking"))
        SuplaClientEvent.Unlock -> Rejected(IllegalEvent.IllegalUnlockEvent("Unexpected event in Locking"))
        SuplaClientEvent.AddWizardFinished -> Stay
        is SuplaClientEvent.AddWizardStarted -> rejectWizard()
        is SuplaClientEvent.ProfileSwitchStarted -> rejectProfileSwitch()
      }
    }
  }

  data class Finished(val reason: Reason? = null) : SuplaClientState {
    override fun nextState(event: SuplaClientEvent, foreground: Boolean): SuplaClientStateResult {
      if (reason == Reason.AddWizardStarted) return AddingDevice(waitingForClient = false).nextState(event, foreground)

      return when (event) {
        is SuplaClientEvent.AddWizardStarted -> Transition(AddingDevice())
        is SuplaClientEvent.ProfileSwitchStarted -> Transition(SwitchingProfile())
        is SuplaClientEvent.StopRequested -> stop(event, foreground)
        SuplaClientEvent.StopNotNeeded,
        is SuplaClientEvent.Finished,
        is SuplaClientEvent.Cancel,
        is SuplaClientEvent.DisconnectRequested,
        SuplaClientEvent.OnStop,
        SuplaClientEvent.ProfileActivated,
        SuplaClientEvent.FirstProfileCreated,
        SuplaClientEvent.NetworkConnected,
        SuplaClientEvent.AddWizardFinished -> Stay
        SuplaClientEvent.Initialized -> Transition(Starting())
        SuplaClientEvent.RetryRequested -> if (reason != Reason.LocalNetworkPermissionNeeded) Transition(Starting()) else Stay
        is SuplaClientEvent.LoginDataProvided -> when (reason) {
          Reason.LocalNetworkPermissionNeeded ->
            Rejected(IllegalEvent.IllegalLoginDataProvidedEvent("Cannot accept login data in Finished: $reason"))
          else -> Transition(Starting(reason))
        }
        SuplaClientEvent.LocalNetworkPermissionGranted ->
          if (reason == Reason.LocalNetworkPermissionNeeded) Transition(Starting()) else Stay
        SuplaClientEvent.Connecting -> Transition(Connecting())
        SuplaClientEvent.Lock -> Transition(Locked)
        SuplaClientEvent.OnStart ->
          when (reason) {
            Reason.LocalNetworkPermissionNeeded -> Stay
            is Reason.NoNetwork -> Transition(Starting(reason))
            else -> Transition(Starting())
          }
        SuplaClientEvent.NoAccount -> Transition(FirstProfileCreation)
        is SuplaClientEvent.Error ->
          if (event.reason != reason) Transition(Finished(event.reason)) else Stay
        // others which should not occur
        SuplaClientEvent.Connected -> Rejected(IllegalEvent.IllegalConnectedEvent("Unexpected event in Finished"))
        SuplaClientEvent.Unlock -> Rejected(IllegalEvent.IllegalUnlockEvent("Unexpected event in Finished"))
      }
    }
  }

  sealed interface Reason {
    data object LockSettingsUnavailable : Reason

    data object ProfileSwitchFailed : Reason

    data object ClientStartFailed : Reason

    data class ConnectionError(val code: Int) : Reason

    data class RegisterError(val code: Int) : Reason {
      fun shouldAuthorize(): Boolean = when (SuplaResultCode.from(code)) {
        SuplaResultCode.REGISTRATION_DISABLED, SuplaResultCode.ACCESS_ID_NOT_ASSIGNED -> true
        else -> false
      }
    }

    data object VersionError : Reason

    data object NoNetwork : Reason

    data object LocalNetworkPermissionNeeded : Reason

    data object AppInBackground : Reason

    data object AddWizardStarted : Reason
  }
}

private fun stop(event: SuplaClientEvent.StopRequested, foreground: Boolean): SuplaClientStateResult = when {
  foreground -> Stay
  event.lockRequested -> Transition(SuplaClientState.Locking)
  else -> Transition(SuplaClientState.Disconnecting(event.reason))
}

private fun rejectWizard(message: String = "Device configuration is unavailable in the current state") =
  Rejected(IllegalEvent.IllegalAddWizardStartedEvent(message))

private fun rejectProfileSwitch() =
  Rejected(IllegalEvent.IllegalProfileSwitchStartedEvent("Profile switch is unavailable in the current state"))

private fun rejectDisconnect() =
  Rejected(IllegalStateException("Disconnection is unavailable in the current state"))
