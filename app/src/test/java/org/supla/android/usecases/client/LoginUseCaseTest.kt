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

import io.mockk.MockKAnnotations
import io.mockk.Runs
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.just
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifyOrder
import io.reactivex.rxjava3.observers.TestObserver
import io.reactivex.rxjava3.schedulers.TestScheduler
import org.junit.Before
import org.junit.Test
import org.supla.android.R
import org.supla.android.core.infrastructure.ThreadHandler
import org.supla.android.core.networking.suplaclient.SuplaClientMessageHandlerWrapper
import org.supla.android.core.networking.suplaclient.SuplaClientStateHolder
import org.supla.android.tools.SuplaThreading
import org.supla.core.shared.data.model.suplaclient.SuplaClientEvent
import org.supla.core.shared.data.model.suplaclient.SuplaResultCode
import org.supla.core.shared.infrastructure.LocalizedStringId
import org.supla.core.shared.infrastructure.localizedString
import org.supla.core.shared.infrastructure.messaging.SuplaClientMessage
import org.supla.core.shared.infrastructure.messaging.SuplaClientMessageHandler

class LoginUseCaseTest {

  @MockK
  private lateinit var stateHolder: SuplaClientStateHolder

  @MockK
  private lateinit var suplaClientMessageHandlerWrapper: SuplaClientMessageHandlerWrapper

  @MockK
  private lateinit var threading: SuplaThreading

  @MockK
  private lateinit var threadHandler: ThreadHandler

  @InjectMockKs
  private lateinit var useCase: LoginUseCase

  private val password = "password"
  private val listener = slot<SuplaClientMessageHandler.Listener>()
  private val waitingScheduler = TestScheduler()

  @Before
  fun setUp() {
    MockKAnnotations.init(this)
    every { threading.schedulers.io } returns waitingScheduler
    every { suplaClientMessageHandlerWrapper.registerMessageListener(capture(listener)) } just Runs
    every { suplaClientMessageHandlerWrapper.unregisterMessageListener(any()) } just Runs
  }

  @Test
  fun `should keep a registration result received while starting the client`() {
    every { stateHolder.handleEvent(any<SuplaClientEvent.LoginDataProvided>()) } answers {
      listener.captured.onReceived(SuplaClientMessage.ClientRegistered)
    }

    val observer = useCase(password).test()
    waitingScheduler.triggerActions()

    observer.assertResult(LoginUseCase.Result.Authorized)
    verify(exactly = 1) { suplaClientMessageHandlerWrapper.unregisterMessageListener(listener.captured) }
  }

  @Test
  fun `should return the registration error from the server`() {
    every { stateHolder.handleEvent(any<SuplaClientEvent.LoginDataProvided>()) } answers {
      listener.captured.onReceived(SuplaClientMessage.ClientRegistrationError(SuplaResultCode.CLIENT_LIMIT_EXCEEDED))
    }

    val observer = useCase(password).test()
    waitingScheduler.triggerActions()

    observer.assertError(AuthorizationException.WithLocalizedString(localizedString(LocalizedStringId.RESULT_CODE_CLIENT_LIMIT_EXCEEDED)))
    verify(exactly = 1) { suplaClientMessageHandlerWrapper.unregisterMessageListener(listener.captured) }
  }

  @Test
  fun `should wait for registration on the io scheduler after requesting authorization`() {
    every { stateHolder.handleEvent(any<SuplaClientEvent.LoginDataProvided>()) } just Runs
    every { threadHandler.sleep(1000L) } answers { listener.captured.onReceived(SuplaClientMessage.ClientRegistered) }

    val observer = useCase(password).test()

    verify(exactly = 0) { stateHolder.handleEvent(any<SuplaClientEvent.LoginDataProvided>()) }
    verify(exactly = 0) { threadHandler.sleep(any()) }
    observer.assertNotComplete()

    waitingScheduler.triggerActions()

    verifyOrder {
      stateHolder.handleEvent(any<SuplaClientEvent.LoginDataProvided>())
      threadHandler.sleep(1000L)
    }
    observer.assertResult(LoginUseCase.Result.Authorized)
  }

  @Test
  fun `should time out after the existing registration wait limit`() {
    every { stateHolder.handleEvent(any<SuplaClientEvent.LoginDataProvided>()) } just Runs
    every { threadHandler.sleep(1000L) } just Runs

    val observer = useCase(password).test()
    waitingScheduler.triggerActions()

    observer.assertError(AuthorizationException.WithResource(R.string.time_exceeded))
    verify(exactly = 10) { threadHandler.sleep(1000L) }
  }

  @Test
  fun `should unregister the listener when login is cancelled`() {
    every { stateHolder.handleEvent(any<SuplaClientEvent.LoginDataProvided>()) } just Runs
    val observer = TestObserver<LoginUseCase.Result>()
    every { threadHandler.sleep(1000L) } answers { observer.dispose() }

    useCase(password).subscribe(observer)
    waitingScheduler.triggerActions()

    observer.assertNotComplete()
    verify(exactly = 1) { threadHandler.sleep(1000L) }
    verify(exactly = 1) { suplaClientMessageHandlerWrapper.unregisterMessageListener(listener.captured) }
  }
}
