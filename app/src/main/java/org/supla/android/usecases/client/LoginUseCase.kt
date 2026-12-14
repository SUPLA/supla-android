package org.supla.android.usecases.client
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

import io.reactivex.rxjava3.core.Single
import org.supla.android.core.infrastructure.ThreadHandler
import org.supla.android.core.networking.suplaclient.SuplaClientMessageHandlerWrapper
import org.supla.android.core.networking.suplaclient.SuplaClientStateHolder
import org.supla.android.tools.SuplaThreading
import org.supla.core.shared.data.model.suplaclient.SuplaClientEvent
import org.supla.core.shared.infrastructure.messaging.SuplaClientMessage
import org.supla.core.shared.infrastructure.messaging.SuplaClientMessageHandler
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LoginUseCase @Inject constructor(
  private val stateHolder: SuplaClientStateHolder,
  private val suplaClientMessageHandlerWrapper: SuplaClientMessageHandlerWrapper,
  private val threading: SuplaThreading,
  threadHandler: ThreadHandler
) : BaseCredentialsUseCase(threadHandler) {

  operator fun invoke(password: String): Single<Result> =
    Single.create { emitter ->
      val registration = AtomicReference<SuplaClientMessage?>(null)
      val listener = getLoginMessageListener { registration.compareAndSet(null, it) }

      try {
        suplaClientMessageHandlerWrapper.registerMessageListener(listener)
        stateHolder.handleEvent(SuplaClientEvent.LoginDataProvided(password))

        waitForResponse(
          authorizedProvider = { if (registration.get() == SuplaClientMessage.ClientRegistered) true else null },
          errorMessageProvider = {
            (registration.get() as? SuplaClientMessage.ClientRegistrationError)?.resultCode?.message(true)
          },
          emitter = emitter
        )
        if (!emitter.isDisposed) {
          emitter.onSuccess(if (registration.get() == SuplaClientMessage.ClientRegistered) Result.Authorized else Result.Unauthorized)
        }
      } catch (exception: Exception) {
        emitter.tryOnError(exception)
      } finally {
        suplaClientMessageHandlerWrapper.unregisterMessageListener(listener)
      }
    }.subscribeOn(threading.schedulers.io)

  private fun getLoginMessageListener(onRegistrationResult: (SuplaClientMessage) -> Unit): SuplaClientMessageHandler.Listener =
    object : SuplaClientMessageHandler.Listener {
      override fun onReceived(message: SuplaClientMessage) {
        when (message) {
          SuplaClientMessage.ClientRegistered,
          is SuplaClientMessage.ClientRegistrationError -> onRegistrationResult(message)
          else -> Unit
        }
      }
    }

  sealed interface Result {
    fun isAuthorized(): Boolean

    data object Authorized : Result {
      override fun isAuthorized() = true
    }

    data object Unauthorized : Result {
      override fun isAuthorized() = false
    }
  }
}
