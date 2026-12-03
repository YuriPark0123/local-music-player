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
import com.localmusic.player.data.AppDatabase
import com.localmusic.player.data.PlaylistEntity
import com.localmusic.player.data.PlaylistSongEntity
import com.localmusic.player.data.Prefs
import com.localmusic.player.data.SessionStore
import com.localmusic.player.data.key
import com.localmusic.player.data.Settings
import com.localmusic.player.data.Song
import com.localmusic.player.data.SongRepository
import com.localmusic.player.data.SortKey
import com.localmusic.player.data.sortSongs
import com.localmusic.player.playback.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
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
    val speed: Float = 1f,
)

data class PlaylistSummary(val id: Long, val name: String, val count: Int, val totalMs: Long)

/** entrySongId: DB에 저장된 songId (삭제·순서 변경용). 파일이 다시 스캔돼 song.id와 다를 수 있다. */
data class PlaylistItem(val entrySongId: Long, val song: Song, val position: Int)

data class PlaylistDetail(
    val id: Long,
    val name: String,
    /** null = 사용자 지정 순서 */
    val sortKey: SortKey?,
    val ascending: Boolean,
    val items: List<PlaylistItem>,
    val missing: Int,
)

data class FolderSummary(val path: String, val name: String, val count: Int, val totalMs: Long)

class UiMessage(val text: String, val actionLabel: String? = null, val action: (() -> Unit)? = null)

class MusicViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = Prefs(app)
    private val dao = AppDatabase.get(app).playlistDao()
    private val session = SessionStore(app)

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<UiMessage> = _messages

    /** 현재 재생 목록 이름 (전체 곡 / 플레이리스트 이름) */
    private val _queueLabel = MutableStateFlow("전체 곡")
    val queueLabel: StateFlow<String> = _queueLabel.asStateFlow()

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    private val _loaded = MutableStateFlow(false)
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    val settings: StateFlow<Settings> =
        prefs.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    /** 숨긴 폴더를 뺀, 현재 정렬 기준으로 정렬된 곡 (전체 곡·폴더·검색에 사용) */
    val sortedSongs: StateFlow<List<Song>> =
        combine(_songs, settings) { songs, s ->
            sortSongs(songs.filter { it.folder !in s.hiddenFolders }, s.sortKey, s.ascending)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private fun summarize(songs: List<Song>): List<FolderSummary> {
        val collator = java.text.Collator.getInstance(java.util.Locale.KOREAN)
        return songs.groupBy { it.folder }
            .map { (path, list) ->
                FolderSummary(path, path.substringAfterLast('/').ifEmpty { "/" }, list.size, list.sumOf { it.durationMs })
            }
            .sortedWith { a, b -> collator.compare(a.path, b.path) }
    }

    /** 보이는 폴더 목록 */
    val folders: StateFlow<List<FolderSummary>> =
        sortedSongs.map(::summarize).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** 숨긴 폴더 목록 (곡이 없어진 폴더도 0곡으로 표시) */
    val hiddenFolders: StateFlow<List<FolderSummary>> =
        combine(_songs, settings) { songs, s ->
            val found = summarize(songs.filter { it.folder in s.hiddenFolders }).associateBy { it.path }
            s.hiddenFolders.sorted().map { found[it] ?: FolderSummary(it, it.substringAfterLast('/'), 0, 0) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun setFolderHidden(path: String, hidden: Boolean) {
        viewModelScope.launch {
            prefs.setFolderHidden(path, hidden)
            if (hidden) {
                _messages.tryEmit(UiMessage("‘${path}’ 폴더를 숨겼습니다", "실행 취소") { setFolderHidden(path, false) })
            }
        }
    }

    val songById: StateFlow<Map<Long, Song>> =
        _songs.map { list -> list.associateBy { it.id } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val songByKey: StateFlow<Map<String, Song>> =
        _songs.map { list -> list.associateBy { it.key } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private fun resolve(e: PlaylistSongEntity, byId: Map<Long, Song>, byKey: Map<String, Song>): Song? =
        byId[e.songId] ?: byKey[e.songKey]

    val playlists: StateFlow<List<PlaylistSummary>> =
        combine(dao.observePlaylists(), dao.observeAllEntries(), songById, songByKey) { lists, entries, byId, byKey ->
            val grouped = entries.groupBy { it.playlistId }
            lists.map { p ->
                val songs = grouped[p.id].orEmpty().mapNotNull { resolve(it, byId, byKey) }
                PlaylistSummary(p.id, p.name, songs.size, songs.sumOf { it.durationMs })
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun playlistDetail(id: Long): Flow<PlaylistDetail?> =
        combine(dao.observePlaylist(id), dao.observeEntries(id), songById, songByKey) { p, entries, byId, byKey ->
            if (p == null) return@combine null
            val items = entries.mapNotNull { e -> resolve(e, byId, byKey)?.let { PlaylistItem(e.songId, it, e.position) } }
            val key = p.sortKey?.let { SortKey.from(it) }
            val ordered = if (key == null) items else {
                val sorted = sortSongs(items.map { it.song }, key, p.ascending)
                val byItem = items.associateBy { it.song.id }
                sorted.mapNotNull { byItem[it.id] }
            }
            PlaylistDetail(
                p.id, p.name, key, p.ascending, ordered,
                missing = if (byId.isEmpty()) 0 else entries.size - items.size,
            )
        }

    fun createPlaylist(name: String, addSongs: List<Song> = emptyList()) {
        viewModelScope.launch {
            val id = dao.insertPlaylist(PlaylistEntity(name = name.trim(), createdAt = System.currentTimeMillis()))
            if (addSongs.isNotEmpty()) {
                val n = dao.appendSongs(id, addSongs)
                _messages.tryEmit(UiMessage("‘${name.trim()}’ 플레이리스트를 만들고 ${n}곡을 추가했습니다"))
            } else {
                _messages.tryEmit(UiMessage("‘${name.trim()}’ 플레이리스트를 만들었습니다"))
            }
        }
    }

    fun renamePlaylist(id: Long, name: String) {
        viewModelScope.launch { dao.rename(id, name.trim()) }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch { dao.deletePlaylist(id) }
    }

    fun addToPlaylist(playlistId: Long, name: String, songs: List<Song>) {
        viewModelScope.launch {
            val added = dao.appendSongs(playlistId, songs)
            val skipped = songs.size - added
            val tail = if (skipped > 0) " (이미 있는 ${skipped}곡 제외)" else ""
            _messages.tryEmit(UiMessage("${added}곡을 ‘$name’에 추가했습니다$tail"))
        }
    }

    fun removeFromPlaylist(playlistId: Long, item: PlaylistItem) {
        viewModelScope.launch {
            dao.removeEntry(playlistId, item.entrySongId)
            _messages.tryEmit(
                UiMessage("‘${item.song.title}’ 삭제됨", "실행 취소") {
                    viewModelScope.launch {
                        dao.restoreEntry(PlaylistSongEntity(playlistId, item.entrySongId, item.song.key, item.position))
                    }
                }
            )
        }
    }

    /** 사용자 지정 순서로 바꾼 결과 저장 */
    fun reorderPlaylist(playlistId: Long, items: List<PlaylistItem>) {
        viewModelScope.launch { dao.reorder(playlistId, items.map { it.entrySongId }) }
    }

    /** 현재 보이는 순서를 사용자 지정 순서로 고정한 뒤 정렬 해제 */
    fun setPlaylistSort(playlistId: Long, key: SortKey?, ascending: Boolean, currentItems: List<PlaylistItem>) {
        viewModelScope.launch {
            if (key == null) dao.reorder(playlistId, currentItems.map { it.entrySongId })
            dao.setSort(playlistId, key?.name, ascending)
        }
    }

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
                // 새로 시작한 경우: 저장해 둔 반복·셔플·속도 설정 복원
                val s = prefs.settings.first()
                c.repeatMode = s.repeatMode
                c.shuffleModeEnabled = s.shuffle
                c.setPlaybackSpeed(s.speed)
                sync()
                restoreLastSession(c)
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
            _loaded.value = true
        }
    }

    /** 마지막으로 듣던 목록·곡·위치를 불러온다 (재생은 시작하지 않음) */
    private suspend fun restoreLastSession(c: MediaController) {
        val last = session.load() ?: return
        _loaded.first { it }                       // 곡 목록 로드 대기
        if (c.mediaItemCount > 0) return           // 그 사이 사용자가 재생을 시작함
        val byId = _songs.value.associateBy { it.id }
        val songs = last.ids.mapNotNull(byId::get)
        if (songs.isEmpty()) return
        val idx = songs.indexOfFirst { it.id == last.currentId }
        c.playlistMetadata = MediaMetadata.Builder().setTitle(last.label).build()
        c.setMediaItems(
            songs.map { it.toMediaItem() },
            if (idx >= 0) idx else 0,
            if (idx >= 0) last.positionMs else 0,
        )
        c.prepare()
    }

    fun setSort(key: SortKey, ascending: Boolean) {
        viewModelScope.launch { prefs.setSort(key, ascending) }
    }

    /** 목록의 index 곡부터 목록 전체를 재생 */
    fun playFrom(list: List<Song>, index: Int, label: String = "전체 곡") {
        val c = controller ?: return
        if (list.isEmpty()) return
        c.playlistMetadata = MediaMetadata.Builder().setTitle(label).build()
        c.setMediaItems(list.map { it.toMediaItem() }, index, 0)
        c.prepare()
        c.play()
    }

    fun shufflePlay(list: List<Song>, label: String = "전체 곡") {
        val c = controller ?: return
        if (list.isEmpty()) return
        c.shuffleModeEnabled = true
        viewModelScope.launch { prefs.setShuffle(true) }
        playFrom(list, list.indices.random(), label)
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

    /** 현재 위치에서 앞/뒤로 이동 (음수 = 뒤로) */
    fun seekBy(deltaMs: Long) {
        val c = controller ?: return
        val dur = c.duration.takeIf { it != C.TIME_UNSET } ?: Long.MAX_VALUE
        seekTo((c.currentPosition + deltaMs).coerceIn(0, dur))
    }

    fun setSpeed(speed: Float) {
        controller?.setPlaybackSpeed(speed)
        viewModelScope.launch { prefs.setSpeed(speed) }
    }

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
            speed = c.playbackParameters.speed,
        )
        _queueLabel.value = c.playlistMetadata.title?.toString() ?: "전체 곡"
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
