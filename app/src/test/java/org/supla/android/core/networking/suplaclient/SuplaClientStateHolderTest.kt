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

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import dagger.Lazy
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.verify
import io.reactivex.rxjava3.schedulers.Schedulers
import io.reactivex.rxjava3.schedulers.TestScheduler
import io.reactivex.rxjava3.subjects.CompletableSubject
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.Test
import org.supla.android.core.infrastructure.WorkManagerProxy
import org.supla.android.core.networking.suplaclient.workers.InitializationWorker
import org.supla.android.tools.SuplaThreading
import org.supla.core.shared.data.model.suplaclient.IllegalEvent
import org.supla.core.shared.data.model.suplaclient.SuplaClientEvent
import org.supla.core.shared.data.model.suplaclient.SuplaClientState
import org.supla.core.shared.data.model.suplaclient.SuplaClientStateResult.Rejected

class SuplaClientStateHolderTest {
  private val context: Context = mockk()
  private val client: SuplaClientApi = mockk()
  private val clientBuilder: SuplaClientBuilder = mockk {
    every { buildAndStart(context, null) } returns client
  }
  private val threading: SuplaThreading = mockk { every { schedulers.suplaClient } returns Schedulers.trampoline() }
  private val workManagerProxy: WorkManagerProxy = mockk()
  private val stateHolder = SuplaClientStateHolder(context, Lazy { clientBuilder }, workManagerProxy, threading)

  @Test
  fun `should start when initialization finishes in the foreground`() {
    every { clientBuilder.buildAndStart(context, null) } answers {
      assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Starting())
      client
    }
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    verify(exactly = 0) { clientBuilder.buildAndStart(context, null) }
    stateHolder.handleEvent(SuplaClientEvent.Initialized)

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Starting())
    verify(exactly = 1) { clientBuilder.buildAndStart(context, null) }
  }

  @Test
  fun `should release only the client owned by the holder`() {
    val replacement: SuplaClientApi = mockk()
    every { clientBuilder.buildAndStart(context, null) } returnsMany listOf(client, replacement)
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)

    stateHolder.handleEvent(SuplaClientEvent.Finished(replacement))
    assertThat(stateHolder.currentClient()).isSameAs(client)

    stateHolder.handleEvent(SuplaClientEvent.Finished(client))
    assertThat(stateHolder.currentClient()).isNull()
    stateHolder.handleEvent(SuplaClientEvent.RetryRequested)

    assertThat(stateHolder.currentClient()).isSameAs(replacement)
  }

  @Test
  fun `should confirm disconnection only after the active client finishes`() {
    val disconnected = CompletableSubject.create()
    val otherClient: SuplaClientApi = mockk()
    every { client.canceled() } returns false
    every { client.cancel(null) } just Runs
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.Connected)

    stateHolder.handleEvent(
      SuplaClientEvent.DisconnectRequested { error ->
        if (error == null) disconnected.onComplete() else disconnected.onError(error)
      }
    )
    stateHolder.handleEvent(SuplaClientEvent.Finished(otherClient))

    disconnected.test().assertNotComplete()
    verify(exactly = 1) { client.cancel(null) }

    stateHolder.handleEvent(SuplaClientEvent.Finished(client))

    disconnected.test().assertComplete()
    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Finished())
    verify(exactly = 1) { clientBuilder.buildAndStart(context, null) }
  }

  @Test
  fun `should hold the connection stopped until the last profile is removed`() {
    every { client.canceled() } returns false
    every { client.cancel(null) } just Runs
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.ProfileSwitchStarted {})
    stateHolder.handleEvent(SuplaClientEvent.Finished(client))

    stateHolder.handleEvent(SuplaClientEvent.OnStop)
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.NoAccount)

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.FirstProfileCreation)
    verify(exactly = 1) { clientBuilder.buildAndStart(context, null) }
  }

  @Test
  fun `should wait for foreground when initialization finishes in background`() {
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.OnStop)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Initialization(initialized = true))
    verify(exactly = 0) { clientBuilder.buildAndStart(any(), null) }

    stateHolder.handleEvent(SuplaClientEvent.OnStart)

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Starting())
    verify(exactly = 1) { clientBuilder.buildAndStart(context, null) }
  }

  @Test
  fun `should retry initialization once and preserve background state`() {
    val workRequest: OneTimeWorkRequest = mockk()
    every { workManagerProxy.enqueueUniqueWork(InitializationWorker.NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, workRequest) } answers {}
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Error(SuplaClientState.Reason.LockSettingsUnavailable))
    stateHolder.handleEvent(SuplaClientEvent.OnStop)

    mockkObject(InitializationWorker) {
      every { InitializationWorker.build() } returns workRequest
      stateHolder.handleEvent(SuplaClientEvent.RetryRequested)
      stateHolder.handleEvent(SuplaClientEvent.RetryRequested)
    }
    stateHolder.handleEvent(SuplaClientEvent.Initialized)

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Initialization(initialized = true))
    verify(exactly = 1) {
      workManagerProxy.enqueueUniqueWork(InitializationWorker.NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, workRequest)
    }
    verify(exactly = 0) { clientBuilder.buildAndStart(any(), null) }
  }

  @Test
  fun `should ignore a retry after the last profile is removed`() {
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.Connecting)
    stateHolder.handleEvent(SuplaClientEvent.Finished(client))
    stateHolder.handleEvent(SuplaClientEvent.NoAccount)

    stateHolder.handleEvent(SuplaClientEvent.RetryRequested)

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.FirstProfileCreation)
    verify(exactly = 1) { clientBuilder.buildAndStart(context, null) }
  }

  @Test
  fun `should reject first profile creation during initialization`() {
    assertThatThrownBy {
      stateHolder.handleEvent(SuplaClientEvent.FirstProfileCreated)
    }.isInstanceOf(IllegalEvent.IllegalFirstProfileCreatedEvent::class.java)

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Initialization())
  }

  @Test
  fun `should reject profile switching during first profile creation`() {
    stateHolder.handleEvent(SuplaClientEvent.NoAccount)

    val clientStopped = CompletableSubject.create()
    stateHolder.handleEvent(
      SuplaClientEvent.ProfileSwitchStarted { error ->
        if (error == null) clientStopped.onComplete() else clientStopped.onError(error)
      }
    )
    clientStopped.test().assertError(IllegalEvent.IllegalProfileSwitchStartedEvent::class.java)
    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.FirstProfileCreation)
  }

  @Test
  fun `should reject connecting before the first profile is created`() {
    stateHolder.handleEvent(SuplaClientEvent.NoAccount)

    assertThatThrownBy {
      stateHolder.handleEvent(SuplaClientEvent.Connecting)
    }.isInstanceOf(IllegalEvent.IllegalConnectingEvent::class.java)
    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.FirstProfileCreation)
    verify(exactly = 0) { clientBuilder.buildAndStart(any(), null) }
  }

  @Test
  fun `should reject first profile creation while starting`() {
    stateHolder.handleEvent(SuplaClientEvent.NoAccount)
    stateHolder.handleEvent(SuplaClientEvent.FirstProfileCreated)

    assertThatThrownBy {
      stateHolder.handleEvent(SuplaClientEvent.FirstProfileCreated)
    }.isInstanceOf(IllegalEvent.IllegalFirstProfileCreatedEvent::class.java)
    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Starting())
    verify(exactly = 1) { clientBuilder.buildAndStart(context, null) }
  }

  @Test
  fun `should reject authorization during initialization`() {
    assertThatThrownBy {
      stateHolder.handleEvent(SuplaClientEvent.LoginDataProvided("password"))
    }.isInstanceOf(IllegalEvent.IllegalLoginDataProvidedEvent::class.java)

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Initialization())
    verify(exactly = 0) { clientBuilder.buildAndStart(context, "password") }
  }

  @Test
  fun `should reject authorization while locked`() {
    stateHolder.handleEvent(SuplaClientEvent.Lock)

    assertThatThrownBy {
      stateHolder.handleEvent(SuplaClientEvent.LoginDataProvided("password"))
    }.isInstanceOf(IllegalEvent.IllegalLoginDataProvidedEvent::class.java)

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Locked)
    verify(exactly = 0) { clientBuilder.buildAndStart(context, "password") }
  }

  @Test
  fun `should reject authorization before the first profile is created`() {
    stateHolder.handleEvent(SuplaClientEvent.NoAccount)

    assertThatThrownBy {
      stateHolder.handleEvent(SuplaClientEvent.LoginDataProvided("password"))
    }.isInstanceOf(IllegalEvent.IllegalLoginDataProvidedEvent::class.java)

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.FirstProfileCreation)
    verify(exactly = 0) { clientBuilder.buildAndStart(context, "password") }
  }

  @Test
  fun `should start the client with the password while keeping it out of the event log`() {
    val event = SuplaClientEvent.LoginDataProvided("password")
    val scheduler = TestScheduler()
    val replacement: SuplaClientApi = mockk()
    every { clientBuilder.buildAndStart(context, "password") } returns replacement
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.Connecting)
    stateHolder.handleEvent(SuplaClientEvent.Finished(client))
    every { threading.schedulers.suplaClient } returns scheduler

    stateHolder.handleEvent(event)
    stateHolder.handleEvent(SuplaClientEvent.Finished(client))

    assertThat(event.toString()).isEqualTo("LoginDataProvided")
    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Finished())
    verify(exactly = 0) { clientBuilder.buildAndStart(context, "password") }

    scheduler.triggerActions()

    verify(exactly = 1) { clientBuilder.buildAndStart(context, "password") }
    assertThat(stateHolder.currentClient()).isSameAs(replacement)
  }

  @Test
  fun `should settle a running start before the background stop and the next start`() {
    val scheduler = TestScheduler()
    every { threading.schedulers.suplaClient } returns scheduler
    val stop = SuplaClientEvent.StopRequested(SuplaClientState.Reason.AppInBackground, lockRequested = false)
    var starts = 0
    every { clientBuilder.buildAndStart(context, null) } answers {
      if (++starts == 1) {
        stateHolder.handleEvent(stop)
        stateHolder.handleEvent(SuplaClientEvent.OnStart)
        assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Starting())
        assertThat(starts).isEqualTo(1)
        error("Unable to create the first client")
      }
      client
    }
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.OnStop)

    scheduler.triggerActions()

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Starting())
    verify(exactly = 2) { clientBuilder.buildAndStart(context, null) }
  }

  @Test
  fun `should wait for the client to finish before locking after a background stop`() {
    val stop = SuplaClientEvent.StopRequested(SuplaClientState.Reason.AppInBackground, lockRequested = true)
    every { client.canceled() } returns false
    every { client.cancel(stop.reason) } answers {
      assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Locking)
    }
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.Connecting)
    stateHolder.handleEvent(SuplaClientEvent.OnStop)

    stateHolder.handleEvent(stop)
    stateHolder.handleEvent(SuplaClientEvent.OnStart)

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Locking)
    verify(exactly = 1) { client.cancel(stop.reason) }
    stateHolder.handleEvent(SuplaClientEvent.Finished(client))

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Locked)
    verify(exactly = 1) { clientBuilder.buildAndStart(context, null) }

    stateHolder.handleEvent(SuplaClientEvent.Unlock)

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Starting())
    verify(exactly = 2) { clientBuilder.buildAndStart(context, null) }
  }

  @Test
  fun `should start before processing a later background stop`() {
    val scheduler = TestScheduler()
    every { threading.schedulers.suplaClient } returns scheduler
    val reason = SuplaClientState.Reason.AppInBackground
    every { client.canceled() } returns false
    every { client.cancel(reason) } just Runs
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.OnStop)
    stateHolder.handleEvent(SuplaClientEvent.StopRequested(reason, lockRequested = false))

    scheduler.triggerActions()

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Disconnecting(reason))
    verify(exactly = 1) { clientBuilder.buildAndStart(context, null) }
    verify(exactly = 1) { client.cancel(reason) }

    stateHolder.handleEvent(SuplaClientEvent.Finished(client))
    scheduler.triggerActions()
    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Finished(reason))
  }

  @Test
  fun `should ignore a background stop received after returning to the foreground`() {
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.Connected)
    stateHolder.handleEvent(SuplaClientEvent.OnStop)
    stateHolder.handleEvent(SuplaClientEvent.OnStart)

    stateHolder.handleEvent(SuplaClientEvent.StopRequested(SuplaClientState.Reason.AppInBackground, lockRequested = true))

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Connected)
    verify(exactly = 0) { client.cancel(any()) }
  }

  @Test
  fun `should finish when the current start fails`() {
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.Connecting)
    stateHolder.handleEvent(SuplaClientEvent.Finished(client))
    every { clientBuilder.buildAndStart(context, "password") } throws IllegalStateException()

    stateHolder.handleEvent(SuplaClientEvent.LoginDataProvided("password"))

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Finished(SuplaClientState.Reason.ClientStartFailed))
  }

  @Test
  fun `should keep the fatal connection error until the client has finished`() {
    val reason = SuplaClientState.Reason.VersionError
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.Connecting)
    stateHolder.handleEvent(SuplaClientEvent.Cancel())
    stateHolder.handleEvent(SuplaClientEvent.Error(reason))
    stateHolder.handleEvent(SuplaClientEvent.RetryRequested)

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Disconnecting(reason))
    verify(exactly = 1) { clientBuilder.buildAndStart(context, null) }

    stateHolder.handleEvent(SuplaClientEvent.Finished(client))

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Finished(reason))
  }

  @Test
  fun `should update the state without scheduling a second start when the client reports connecting`() {
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.Connecting)
    stateHolder.handleEvent(SuplaClientEvent.Connecting)

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Connecting())
    verify(exactly = 1) { clientBuilder.buildAndStart(context, null) }
  }

  @Test
  fun `should process the return of the network after the foreground start`() {
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.Connecting)
    stateHolder.handleEvent(SuplaClientEvent.Error(SuplaClientState.Reason.NoNetwork))
    stateHolder.handleEvent(SuplaClientEvent.Finished(client))
    val scheduler = TestScheduler()
    every { threading.schedulers.suplaClient } returns scheduler

    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.NetworkConnected)

    scheduler.triggerActions()
    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Starting(SuplaClientState.Reason.NoNetwork))
    stateHolder.handleEvent(SuplaClientEvent.Connecting)
    scheduler.triggerActions()

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Connecting())
    verify(exactly = 2) { clientBuilder.buildAndStart(context, null) }
  }

  @Test
  fun `should keep the local network permission state when authorization is requested`() {
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.Connecting)
    stateHolder.handleEvent(SuplaClientEvent.Cancel(SuplaClientState.Reason.LocalNetworkPermissionNeeded))
    stateHolder.handleEvent(SuplaClientEvent.Finished(client))

    assertThatThrownBy {
      stateHolder.handleEvent(SuplaClientEvent.LoginDataProvided("password"))
    }.isInstanceOf(IllegalEvent.IllegalLoginDataProvidedEvent::class.java)

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Finished(SuplaClientState.Reason.LocalNetworkPermissionNeeded))
    verify(exactly = 0) { clientBuilder.buildAndStart(context, "password") }
  }

  @Test
  fun `should reject a start request while the add wizard is active`() {
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.Connecting)
    stateHolder.handleEvent(SuplaClientEvent.Cancel(SuplaClientState.Reason.AddWizardStarted))
    stateHolder.handleEvent(SuplaClientEvent.Finished(client))

    stateHolder.handleEvent(SuplaClientEvent.LoginDataProvided("password"))
    stateHolder.handleEvent(SuplaClientEvent.RetryRequested)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.OnStart)

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Finished(SuplaClientState.Reason.AddWizardStarted))
    verify(exactly = 1) { clientBuilder.buildAndStart(context, null) }
  }

  @Test
  fun `should reject starting device configuration during initialization`() {
    val stopped = CompletableSubject.create()
    val event = SuplaClientEvent.AddWizardStarted { error ->
      if (error == null) stopped.onComplete() else stopped.onError(error)
    }

    val result = SuplaClientState.Initialization().nextState(event, foreground = true)
    assertThat((result as? Rejected)?.error).isInstanceOf(IllegalEvent.IllegalAddWizardStartedEvent::class.java)

    stateHolder.handleEvent(event)

    stopped.test().assertError(IllegalEvent.IllegalAddWizardStartedEvent::class.java)
    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Initialization())
  }

  @Test
  fun `should reject finishing device configuration during initialization`() {
    val result = SuplaClientState.Initialization().nextState(SuplaClientEvent.AddWizardFinished, foreground = true)

    assertThat((result as? Rejected)?.error)
      .isInstanceOf(IllegalStateException::class.java)
      .hasMessage("Unexpected event in Initialization: AddWizardFinished")
  }

  @Test
  fun `should reject device configuration events while locked`() {
    val stopped = CompletableSubject.create()
    val started = SuplaClientEvent.AddWizardStarted { error ->
      if (error == null) stopped.onComplete() else stopped.onError(error)
    }

    val startResult = SuplaClientState.Locked.nextState(started, foreground = true)
    val finishResult = SuplaClientState.Locked.nextState(SuplaClientEvent.AddWizardFinished, foreground = true)
    assertThat((startResult as? Rejected)?.error).isInstanceOf(IllegalEvent.IllegalAddWizardStartedEvent::class.java)
    assertThat((finishResult as? Rejected)?.error).isInstanceOf(IllegalEvent.IllegalAddWizardFinishedEvent::class.java)

    stateHolder.handleEvent(SuplaClientEvent.Lock)
    stateHolder.handleEvent(started)

    stopped.test().assertError(IllegalEvent.IllegalAddWizardStartedEvent::class.java)
    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Locked)
  }

  @Test
  fun `should reject device configuration events while creating the first profile`() {
    val state = SuplaClientState.FirstProfileCreation
    val started = SuplaClientEvent.AddWizardStarted {}

    val startResult = state.nextState(started, foreground = true)
    val finishResult = state.nextState(SuplaClientEvent.AddWizardFinished, foreground = true)
    assertThat((startResult as? Rejected)?.error).isInstanceOf(IllegalEvent.IllegalAddWizardStartedEvent::class.java)
    assertThat((finishResult as? Rejected)?.error).isInstanceOf(IllegalEvent.IllegalAddWizardFinishedEvent::class.java)
  }

  @Test
  fun `should keep the client stopped until device configuration finishes`() {
    val stopped = CompletableSubject.create()
    val rejectedProfileSwitch = CompletableSubject.create()
    val otherClient: SuplaClientApi = mockk()
    every { client.canceled() } returns false
    every { client.cancel(SuplaClientState.Reason.AddWizardStarted) } just Runs
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.Connected)

    stateHolder.handleEvent(
      SuplaClientEvent.AddWizardStarted { error ->
        if (error == null) stopped.onComplete() else stopped.onError(error)
      }
    )
    stateHolder.handleEvent(SuplaClientEvent.Finished(otherClient))
    stopped.test().assertNotComplete()
    verify(exactly = 1) { client.cancel(SuplaClientState.Reason.AddWizardStarted) }

    stateHolder.handleEvent(SuplaClientEvent.Finished(client))
    stopped.test().assertComplete()
    stateHolder.handleEvent(SuplaClientEvent.OnStop)
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.NetworkConnected)
    stateHolder.handleEvent(SuplaClientEvent.RetryRequested)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.LoginDataProvided("password"))
    stateHolder.handleEvent(
      SuplaClientEvent.ProfileSwitchStarted { error ->
        if (error == null) rejectedProfileSwitch.onComplete() else rejectedProfileSwitch.onError(error)
      }
    )

    assertThat(stateHolder.currentClient()).isNull()
    rejectedProfileSwitch.test().assertError(IllegalEvent.IllegalProfileSwitchStartedEvent::class.java)
    verify(exactly = 1) { clientBuilder.buildAndStart(context, null) }
    verify(exactly = 0) { clientBuilder.buildAndStart(context, "password") }

    stateHolder.handleEvent(SuplaClientEvent.AddWizardFinished)
    stateHolder.handleEvent(SuplaClientEvent.AddWizardFinished)
    verify(exactly = 2) { clientBuilder.buildAndStart(context, null) }
  }

  @Test
  fun `should defer ending the wizard until the client stops and respect the pending lock`() {
    val stopped = CompletableSubject.create()
    every { client.canceled() } returns false
    every { client.cancel(SuplaClientState.Reason.AddWizardStarted) } just Runs
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(
      SuplaClientEvent.AddWizardStarted { error ->
        if (error == null) stopped.onComplete() else stopped.onError(error)
      }
    )
    stateHolder.handleEvent(SuplaClientEvent.Lock)
    stateHolder.handleEvent(SuplaClientEvent.AddWizardFinished)

    assertThat(stateHolder.currentClient()).isSameAs(client)
    stopped.test().assertNotComplete()

    stateHolder.handleEvent(SuplaClientEvent.Finished(client))

    stopped.test().assertError(IllegalStateException::class.java)
    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Locked)
    verify(exactly = 1) { clientBuilder.buildAndStart(context, null) }
  }

  @Test
  fun `should reject login data when a client start or shutdown is in progress`() {
    val states = listOf(
      SuplaClientState.InitializationFailed,
      SuplaClientState.SwitchingProfile(),
      SuplaClientState.Starting(),
      SuplaClientState.Connecting(),
      SuplaClientState.Connected,
      SuplaClientState.Disconnecting(),
      SuplaClientState.Locking
    )

    states.forEach { state ->
      val result = state.nextState(SuplaClientEvent.LoginDataProvided("password"), foreground = true)
      assertThat((result as? Rejected)?.error).isInstanceOf(IllegalEvent.IllegalLoginDataProvidedEvent::class.java)
    }
  }

  @Test
  fun `should reconnect after a connection error when retry is requested`() {
    stateHolder.handleEvent(SuplaClientEvent.OnStart)
    stateHolder.handleEvent(SuplaClientEvent.Initialized)
    stateHolder.handleEvent(SuplaClientEvent.Connecting)
    stateHolder.handleEvent(SuplaClientEvent.Error(SuplaClientState.Reason.VersionError))
    stateHolder.handleEvent(SuplaClientEvent.Finished(client))

    stateHolder.handleEvent(SuplaClientEvent.RetryRequested)

    assertThat(stateHolder.stateOrNull()).isEqualTo(SuplaClientState.Starting())
    verify(exactly = 2) { clientBuilder.buildAndStart(context, null) }
  }
}
