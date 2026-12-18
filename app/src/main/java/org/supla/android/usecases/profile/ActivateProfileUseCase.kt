package org.supla.android.usecases.profile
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

import androidx.room.rxjava3.EmptyResultSetException
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Single
import org.supla.android.core.networking.suplaclient.SuplaClientStateHolder
import org.supla.android.core.networking.suplacloud.CloudApiTokenProvider
import org.supla.android.core.networking.suplacloud.SuplaCloudConfigHolder
import org.supla.android.data.source.ProfileRepository
import org.supla.android.tools.SuplaThreading
import org.supla.core.shared.data.model.suplaclient.SuplaClientEvent
import org.supla.core.shared.data.model.suplaclient.SuplaClientState
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ActivateProfileUseCase @Inject constructor(
  private val profileRepository: ProfileRepository,
  private val suplaCloudConfigHolder: SuplaCloudConfigHolder,
  private val cloudApiTokenProvider: CloudApiTokenProvider,
  private val sessionStateHolder: SuplaClientStateHolder,
  private val threading: SuplaThreading
) {

  operator fun invoke(id: Long, force: Boolean = false): Completable =
    shouldActivate(id, force)
      .flatMapCompletable { shouldActivate ->
        if (shouldActivate) {
          replaceSession(profileRepository.activateProfile(id))
        } else {
          Completable.complete()
        }
      }

  internal fun replaceSession(
    updateProfile: Completable,
    completionEvent: SuplaClientEvent = SuplaClientEvent.ProfileActivated
  ): Completable =
    Completable.create { emitter ->
      sessionStateHolder.handleEvent(
        SuplaClientEvent.ProfileSwitchStarted { error ->
          if (error == null) emitter.onComplete() else emitter.tryOnError(error)
        }
      )
    }
      .observeOn(threading.schedulers.suplaClient)
      .andThen(
        updateProfile
          .andThen(
            Completable.fromAction {
              suplaCloudConfigHolder.clean()
              cloudApiTokenProvider.clean()
              sessionStateHolder.handleEvent(completionEvent)
            }
          )
          .doOnError { sessionStateHolder.handleEvent(SuplaClientEvent.Error(SuplaClientState.Reason.ProfileSwitchFailed)) }
      )
      .subscribeOn(threading.schedulers.suplaClient)
      // Finish the switch once accepted, even if the caller disposes its subscription.
      .cache()

  private fun shouldActivate(id: Long, force: Boolean): Single<Boolean> =
    profileRepository.findActiveProfile()
      .map { it.id != id || force }
      .onErrorResumeNext { error ->
        if (error is EmptyResultSetException) {
          Single.just(true)
        } else {
          Single.error(error)
        }
      }
}
