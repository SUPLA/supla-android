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

import android.annotation.SuppressLint
import android.content.Context
import androidx.work.ExistingWorkPolicy
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.subjects.BehaviorSubject
import org.supla.android.core.infrastructure.WorkManagerProxy
import org.supla.android.core.networking.suplaclient.workers.InitializationWorker
import org.supla.android.tools.SuplaThreading
import org.supla.core.shared.data.model.suplaclient.SuplaAppStateHolder
import org.supla.core.shared.data.model.suplaclient.SuplaClientEvent
import org.supla.core.shared.data.model.suplaclient.SuplaClientState
import org.supla.core.shared.data.model.suplaclient.SuplaSessionPlatform
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SuplaClientStateHolder @Inject constructor(
  @param:ApplicationContext private val context: Context,
  private val clientBuilder: Lazy<SuplaClientBuilder>,
  private val workManagerProxy: WorkManagerProxy,
  private val threading: SuplaThreading
) {

  private val machine: SuplaAppStateHolder = SuplaAppStateHolder(object : SuplaSessionPlatform {
    override fun publishState(state: SuplaClientState) {
      Timber.i("SUPLA client state: $state")
      stateSubject.onNext(state)
    }

    override fun scheduleInitialization() {
      workManagerProxy.enqueueUniqueWork(InitializationWorker.NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, InitializationWorker.build())
    }

    override fun buildAndStartClient(password: String?): SuplaClientApi =
      try {
        clientBuilder.get().buildAndStart(context, password)
      } catch (error: LinkageError) {
        throw IllegalStateException("Could not link the SUPLA client", error)
      }

    override fun reportClientStartFailure(error: Throwable) {
      Timber.e(error, "Could not start the SUPLA client")
    }
  })

  private val stateSubject = BehaviorSubject.createDefault(machine.state)

  fun state(): Observable<SuplaClientState> = stateSubject.hide()

  fun stateOrNull(): SuplaClientState? = stateSubject.value

  fun currentClient(): SuplaClientApi? = machine.client as SuplaClientApi?

  @SuppressLint("CheckResult")
  fun handleEvent(event: SuplaClientEvent) {
    threading.schedulers.suplaClient.scheduleDirect {
      Timber.i("Got event: $event")
      machine.handleEvent(event)
    }
  }
}
