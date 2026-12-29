package org.supla.android.automotive.screen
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

import android.graphics.Bitmap
import android.graphics.drawable.Icon
import androidx.annotation.StringRes
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.GridItem
import androidx.car.app.model.GridTemplate
import androidx.car.app.model.Header
import androidx.car.app.model.ItemList
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.coroutineScope
import io.reactivex.rxjava3.disposables.CompositeDisposable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.supla.android.R
import org.supla.android.core.infrastructure.DateProvider
import org.supla.android.core.infrastructure.TextToSpeechHelper
import org.supla.android.core.infrastructure.suplaclient.SingleCallProvider
import org.supla.android.core.networking.suplaclient.SuplaClientState
import org.supla.android.core.networking.suplaclient.SuplaClientStateHolder
import org.supla.android.core.storage.ApplicationPreferences
import org.supla.android.data.model.general.ChannelState
import org.supla.android.data.source.AndroidAutoItemRepository
import org.supla.android.data.source.local.entity.AndroidAutoItemEntity
import org.supla.android.data.source.local.entity.complex.AndroidAutoDataEntity
import org.supla.android.extensions.subscribeBy
import org.supla.android.extensions.ucFirst
import org.supla.android.images.ImageCache
import org.supla.android.lib.actions.ActionParameters
import org.supla.android.lib.singlecall.SingleCall
import org.supla.android.tools.SuplaThreading
import org.supla.android.usecases.channel.GetChannelStateUseCase
import org.supla.android.usecases.icon.GetChannelIconUseCase
import org.supla.android.usecases.icon.GetSceneIconUseCase
import timber.log.Timber
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

class MainScreen(
  private val androidAutoItemRepository: AndroidAutoItemRepository,
  private val getChannelIconUseCase: GetChannelIconUseCase,
  private val getSceneIconUseCase: GetSceneIconUseCase,
  private val getChannelStateUseCase: GetChannelStateUseCase,
  private val suplaClientStateHolder: SuplaClientStateHolder,
  private val singleCallProvider: SingleCallProvider,
  private val preferences: ApplicationPreferences,
  private val threading: SuplaThreading,
  dateProvider: DateProvider,
  carContext: CarContext
) : Screen(carContext) {

  private val state = MainScreenState()
  private val tileActions = mutableMapOf<Long, Job>()

  private val disposables = CompositeDisposable()

  private val textToSpeechHelper = TextToSpeechHelper(carContext, dateProvider)

  private var observer = object : DefaultLifecycleObserver {
    override fun onCreate(owner: LifecycleOwner) {
      textToSpeechHelper.onCreate()
    }

    override fun onResume(owner: LifecycleOwner) {
    }

    override fun onDestroy(owner: LifecycleOwner) {
      disposables.dispose()
      textToSpeechHelper.onDestroy()
    }
  }

  init {
    observeAndroidAutoItems()
    observeConnection()
    lifecycle.addObserver(observer)
  }

  private fun observeAndroidAutoItems() {
    state.loading = true
    invalidate()
    disposables.add(
      androidAutoItemRepository.findAll()
        // The query emits after every channel update, also of channels which are not on the screen.
        .distinctUntilChanged()
        .throttleLatest(1, TimeUnit.SECONDS, true)
        .subscribeOn(threading.schedulers.io)
        .observeOn(threading.schedulers.ui)
        .subscribeBy(
          onNext = { items ->
            state.items = items
            state.loading = false
            invalidate()
          }
        )
    )
  }

  private fun observeConnection() {
    disposables.add(
      suplaClientStateHolder.state()
        .map { it is SuplaClientState.Connected }
        .distinctUntilChanged()
        .subscribeOn(threading.schedulers.io)
        .observeOn(threading.schedulers.ui)
        .subscribeBy(
          onNext = { connected ->
            state.connected = connected
            invalidate()
          }
        )
    )
  }

  override fun onGetTemplate(): Template =
    if (state.loading) {
      GridTemplate.Builder()
        .setHeader(createHeader(R.string.app_name).build())
        .setLoading(true)
        .build()
    } else if (state.items.isEmpty()) {
      MessageTemplate.Builder(carContext.getString(R.string.android_auto_empty_message))
        .setIcon(CarIcon.ALERT)
        .setHeader(createHeader(R.string.android_auto_empty_header).build())
        .build()
    } else {
      GridTemplate.Builder()
        .setHeader(createHeader(R.string.app_name).build())
        .setSingleList(getGridList())
        .build()
    }

  private fun createHeader(@StringRes titleRes: Int) =
    Header.Builder()
      .setTitle(carContext.getString(titleRes))
      .setStartHeaderAction(Action.APP_ICON)

  private fun getGridList(): ItemList {
    val list = ItemList.Builder()
    state.items.forEach { item ->
      val gridItem = GridItem.Builder()
        .setTitle(item.androidAutoItemEntity.caption)

      // Only channels of the active profile are updated, for others the stored state may be outdated.
      val isLive = state.connected && item.profileEntity.active
      val isOffline = isLive && item.isOffline
      val channelState = if (isLive) item.currentState(getChannelStateUseCase) else null

      val imageId = item.icon(getChannelIconUseCase, getSceneIconUseCase, if (isOffline) item.offlineState else channelState)
      if (imageId.userImage) {
        val cachedBitmap = ImageCache.getBitmapForAuto(carContext, imageId, true)
        // Android Auto can show an error icon when given the cached bitmap directly.
        val bitmap = cachedBitmap.copy(Bitmap.Config.ARGB_8888, false) ?: cachedBitmap
        val icon = IconCompat.createWithBitmap(bitmap)
        gridItem.setImage(CarIcon.Builder(icon).build())
      } else {
        IconCompat.createFromIcon(carContext, Icon.createWithResource(carContext, imageId.id)).let { icon ->
          gridItem.setImage(CarIcon.Builder(icon).setTint(getTint(channelState, isOffline)).build())
        }
      }

      val status = state.actionStatuses[item.androidAutoItemEntity.id]
      val textRes = status ?: getStateText(channelState, isOffline) ?: item.androidAutoItemEntity.defaultText
      gridItem.setText(carContext.getString(textRes).ucFirst())

      gridItem.setOnClickListener { executeAction(item) }

      list.addItem(gridItem.build())
    }

    return list.build()
  }

  private fun getTint(channelState: ChannelState?, isOffline: Boolean): CarColor =
    if (isOffline) {
      carContext.getColor(R.color.on_surface_variant).let { CarColor.createCustom(it, it) }
    } else {
      when (channelState?.value) {
        ChannelState.Value.OPEN,
        ChannelState.Value.PARTIALLY_OPENED,
        ChannelState.Value.ON -> CarColor.YELLOW
        else -> CarColor.PRIMARY
      }
    }

  private fun getStateText(channelState: ChannelState?, isOffline: Boolean): Int? =
    if (isOffline) {
      R.string.offline
    } else {
      when (channelState?.value) {
        ChannelState.Value.OPEN -> R.string.android_auto_state_open
        ChannelState.Value.PARTIALLY_OPENED -> R.string.android_auto_state_partially_open
        ChannelState.Value.CLOSED -> R.string.android_auto_state_closed
        ChannelState.Value.ON -> R.string.android_auto_state_on
        ChannelState.Value.OFF -> R.string.android_auto_state_off
        else -> null
      }
    }

  private val AndroidAutoItemEntity.defaultText: Int
    get() = action.nameRes ?: subjectType.nameRes

  private fun executeAction(item: AndroidAutoDataEntity) {
    val tile = item.androidAutoItemEntity
    val tileId = tile.id
    if (state.actionStatuses[tileId] == R.string.android_auto_executing) return

    tileActions[tileId]?.cancel()
    tileActions[tileId] = lifecycle.coroutineScope.launch {
      state.actionStatuses[tileId] = R.string.android_auto_executing
      invalidate()

      val result = withContext(Dispatchers.IO) {
        singleCallProvider.provide(tile.profileId).executeAction(
          ActionParameters(
            action = tile.action,
            subjectType = tile.subjectType,
            subjectId = tile.subjectId
          )
        )
      }

      val message = if (result is SingleCall.Result.Success) {
        R.string.widget_command_started
      } else {
        Timber.e("Action execution failed with result: `$result`")
        getErrorMessage(result, tile).also { error ->
          if (preferences.playAndroidAuto) {
            textToSpeechHelper.speak(carContext.getString(error))
          }
        }
      }
      state.actionStatuses[tileId] = message
      invalidate()

      delay(3.seconds)
      state.actionStatuses.remove(tileId)
      tileActions.remove(tileId)
      invalidate()
    }
  }

  private fun getErrorMessage(result: SingleCall.Result, item: AndroidAutoItemEntity): Int {
    return when (result) {
      SingleCall.Result.Offline -> R.string.channel_offline
      SingleCall.Result.NotFound -> R.string.channel_not_found
      SingleCall.Result.Inactive -> if (item.subjectType.isScene) R.string.scene_inactive else R.string.android_auto_error
      else -> R.string.android_auto_error
    }
  }
}

private data class MainScreenState(
  var items: List<AndroidAutoDataEntity> = emptyList(),
  var loading: Boolean = true,
  var connected: Boolean = false,
  val actionStatuses: MutableMap<Long, Int> = mutableMapOf()
)
