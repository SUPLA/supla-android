package org.supla.android.features.details.impulsecounter.general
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

import androidx.work.ExistingWorkPolicy
import dagger.hilt.android.lifecycle.HiltViewModel
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.subjects.BehaviorSubject
import org.supla.android.core.infrastructure.DateProvider
import org.supla.android.core.infrastructure.WorkManagerProxy
import org.supla.android.core.ui.BaseViewModel
import org.supla.android.core.ui.ViewEvent
import org.supla.android.core.ui.ViewState
import org.supla.android.data.source.local.entity.custom.ChannelWithChildren
import org.supla.android.events.DownloadEventsManager
import org.supla.android.extensions.monthStart
import org.supla.android.extensions.subscribeBy
import org.supla.android.features.details.detailbase.impulsecounter.ImpulseCounterGeneralStateHandler
import org.supla.android.features.details.detailbase.impulsecounter.ImpulseCounterState
import org.supla.android.features.details.impulsecounter.counterphoto.DownloadPhotoWorker
import org.supla.android.tools.SuplaThreading
import org.supla.android.usecases.channel.DownloadChannelMeasurementsUseCase
import org.supla.android.usecases.channel.ReadChannelWithChildrenUseCase
import org.supla.android.usecases.channel.measurements.ImpulseCounterMeasurements
import org.supla.android.usecases.channel.measurements.impulsecounter.LoadImpulseCounterMeasurementsUseCase
import org.supla.core.shared.data.model.channel.SuplaChannelFlag
import org.supla.core.shared.usecase.channel.CheckOcrPhotoExistsUseCase
import javax.inject.Inject

@HiltViewModel
class ImpulseCounterGeneralViewModel @Inject constructor(
  private val loadImpulseCounterMeasurementsUseCase: LoadImpulseCounterMeasurementsUseCase,
  private val downloadChannelMeasurementsUseCase: DownloadChannelMeasurementsUseCase,
  private val impulseCounterGeneralStateHandler: ImpulseCounterGeneralStateHandler,
  private val readChannelWithChildrenUseCase: ReadChannelWithChildrenUseCase,
  private val checkOcrPhotoExistsUseCase: CheckOcrPhotoExistsUseCase,
  private val downloadEventsManager: DownloadEventsManager,
  private val workManagerProxy: WorkManagerProxy,
  private val dateProvider: DateProvider,
  threading: SuplaThreading
) : BaseViewModel<ImpulseCounterGeneralViewModelState, ImpulseCounterGeneralViewEvent>(
  ImpulseCounterGeneralViewModelState(),
  threading
) {

  private val measurementsUpdateSubject = BehaviorSubject.createDefault(Unit)

  fun onViewCreated(remoteId: Int) {
    observeData(remoteId)

    downloadEventsManager.observeProgress(remoteId).attachSilent()
      .distinctUntilChanged()
      .subscribeBy(
        onNext = { handleDownloadEvents(it) },
        onError = defaultErrorHandler("configureDownloadObserver")
      )
      .disposeBySelf()
  }

  private fun observeData(remoteId: Int) {
    Observable.combineLatest(
      readChannelWithChildrenUseCase(remoteId),
      measurementsUpdateSubject.hide()
    ) { channel, _ -> channel }
      .flatMapMaybe { channel ->
        loadImpulseCounterMeasurementsUseCase(remoteId, dateProvider.currentDate().monthStart())
          .map { Pair(channel, it) }
      }
      .attach()
      .subscribeBy(
        onNext = { (channel, measurements) -> handleChannel(channel, measurements) },
        onError = defaultErrorHandler("loadData")
      )
      .disposeBySelf()
  }

  private fun handleChannel(
    channelWithChildren: ChannelWithChildren,
    measurements: ImpulseCounterMeasurements,
  ) {
    updateState { state ->
      if (!state.initialDataLoadStarted) {
        downloadChannelMeasurementsUseCase(channelWithChildren)
      }

      impulseCounterGeneralStateHandler.updateState(state.viewState, channelWithChildren, measurements)?.let {
        state.copy(
          remoteId = channelWithChildren.remoteId,
          initialDataLoadStarted = true,
          viewState = it
        )
      } ?: state
    }

    if (SuplaChannelFlag.OCR notInside channelWithChildren.flags) {
      updateState {
        val hasPhoto = checkOcrPhotoExistsUseCase(channelWithChildren.profileId, channelWithChildren.remoteId)

        if (it.photoDownloaded) {
          it.copy(hasPhoto = hasPhoto)
        } else {
          workManagerProxy.enqueueUniqueWork(
            "${DownloadPhotoWorker.WORK_ID}.${channelWithChildren.remoteId}",
            ExistingWorkPolicy.KEEP,
            DownloadPhotoWorker.build(channelWithChildren.remoteId, channelWithChildren.profileId)
          )

          it.copy(photoDownloaded = true, hasPhoto = hasPhoto)
        }
      }
    }
  }

  private fun handleDownloadEvents(downloadState: DownloadEventsManager.State) {
    when (downloadState) {
      is DownloadEventsManager.State.InProgress,
      is DownloadEventsManager.State.Started -> {
        updateState { it.copy(viewState = it.viewState.copy(currentMonthDownloading = true)) }
      }
      else -> {
        updateState { it.copy(viewState = it.viewState.copy(currentMonthDownloading = false)) }
        measurementsUpdateSubject.onNext(Unit)
      }
    }
  }
}

sealed class ImpulseCounterGeneralViewEvent : ViewEvent

data class ImpulseCounterGeneralViewModelState(
  val remoteId: Int = 0,
  val initialDataLoadStarted: Boolean = false,
  val photoDownloaded: Boolean = false,
  val hasPhoto: Boolean = false,
  val viewState: ImpulseCounterState = ImpulseCounterState()
) : ViewState()
