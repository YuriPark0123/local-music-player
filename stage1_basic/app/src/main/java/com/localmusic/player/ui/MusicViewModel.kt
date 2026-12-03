package com.localmusic.player.ui

import android.app.Application
import android.content.ComponentName
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.localmusic.player.data.Prefs
import com.localmusic.player.data.Settings
import com.localmusic.player.data.Song
import com.localmusic.player.data.SongRepository
import com.localmusic.player.data.SortKey
import com.localmusic.player.data.sortSongs
import com.localmusic.player.playback.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlaybackUi(
    val currentId: Long? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffle: Boolean = false,
    val index: Int = 0,
    val count: Int = 0,
    val upNextIds: List<Long> = emptyList(),
)

class MusicViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = Prefs(app)

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    val settings: StateFlow<Settings> =
        prefs.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    val sortedSongs: StateFlow<List<Song>> =
        combine(_songs, settings) { songs, s -> sortSongs(songs, s.sortKey, s.ascending) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val songById: StateFlow<Map<Long, Song>> =
        _songs.map { list -> list.associateBy { it.id } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _playback = MutableStateFlow(PlaybackUi())
    val playback: StateFlow<PlaybackUi> = _playback.asStateFlow()

    private var controller: MediaController? = null
    private val controllerFuture: ListenableFuture<MediaController> =
        MediaController.Builder(
            app,
            SessionToken(app, ComponentName(app, PlaybackService::class.java)),
        ).buildAsync()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = sync()
    }

    init {
        viewModelScope.launch {
            val c = controllerFuture.await()
            controller = c
            c.addListener(listener)
            if (c.mediaItemCount == 0) {
                // 새로 시작한 경우: 저장해 둔 반복·셔플 설정 복원
                val s = prefs.settings.first()
                c.repeatMode = s.repeatMode
                c.shuffleModeEnabled = s.shuffle
            }
            sync()
        }
        // 재생 위치 갱신
        viewModelScope.launch {
            while (true) {
                controller?.let { c ->
                    if (c.isPlaying) {
                        _playback.value = _playback.value.copy(
                            positionMs = c.currentPosition,
                            durationMs = c.duration.takeIf { it != C.TIME_UNSET } ?: 0,
                        )
                    }
                }
                delay(500)
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _loading.value = true
            _songs.value = withContext(Dispatchers.IO) { SongRepository.load(getApplication()) }
            _loading.value = false
        }
    }

    fun setSort(key: SortKey, ascending: Boolean) {
        viewModelScope.launch { prefs.setSort(key, ascending) }
    }

    /** 목록의 index 곡부터 목록 전체를 재생 */
    fun playFrom(list: List<Song>, index: Int) {
        val c = controller ?: return
        c.setMediaItems(list.map { it.toMediaItem() }, index, 0)
        c.prepare()
        c.play()
    }

    fun shufflePlay(list: List<Song>) {
        val c = controller ?: return
        if (list.isEmpty()) return
        c.shuffleModeEnabled = true
        viewModelScope.launch { prefs.setShuffle(true) }
        playFrom(list, list.indices.random())
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else {
            if (c.playbackState == Player.STATE_ENDED) c.seekTo(0, 0)
            c.play()
        }
    }

    fun next() { controller?.seekToNext() }
    fun previous() { controller?.seekToPrevious() }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms)
        _playback.value = _playback.value.copy(positionMs = ms)
    }

    /** 끔 → 전체 반복 → 한 곡 반복 → 끔 */
    fun cycleRepeat() {
        val c = controller ?: return
        val nextMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        c.repeatMode = nextMode
        viewModelScope.launch { prefs.setRepeat(nextMode) }
    }

    fun toggleShuffle() {
        val c = controller ?: return
        val on = !c.shuffleModeEnabled
        c.shuffleModeEnabled = on
        viewModelScope.launch { prefs.setShuffle(on) }
    }

    private fun sync() {
        val c = controller ?: return
        val idx = c.currentMediaItemIndex
        val timeline = c.currentTimeline
        val upNext = ArrayList<Long>(2)
        if (!timeline.isEmpty && c.repeatMode != Player.REPEAT_MODE_ONE) {
            var i = idx
            for (n in 0 until 2) {
                i = timeline.getNextWindowIndex(i, c.repeatMode, c.shuffleModeEnabled)
                if (i == C.INDEX_UNSET || i == idx) break
                c.getMediaItemAt(i).mediaId.toLongOrNull()?.let(upNext::add)
            }
        }
        _playback.value = PlaybackUi(
            currentId = c.currentMediaItem?.mediaId?.toLongOrNull(),
            isPlaying = c.isPlaying,
            positionMs = c.currentPosition,
            durationMs = c.duration.takeIf { it != C.TIME_UNSET } ?: 0,
            repeatMode = c.repeatMode,
            shuffle = c.shuffleModeEnabled,
            index = idx,
            count = c.mediaItemCount,
            upNextIds = upNext,
        )
    }

    override fun onCleared() {
        controller?.removeListener(listener)
        MediaController.releaseFuture(controllerFuture)
        super.onCleared()
    }
}

private fun Song.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setDisplayTitle(title)
                .build()
        )
        .build()
