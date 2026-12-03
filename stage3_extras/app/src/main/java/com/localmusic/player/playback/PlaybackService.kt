package com.localmusic.player.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.localmusic.player.data.SessionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * 백그라운드 재생 서비스. 알림·잠금화면·이어폰 버튼 컨트롤은 MediaSession이 처리한다.
 * 재생 목록과 위치를 저장해 두어 다음 실행 때 이어서 들을 수 있게 한다.
 */
class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var store: SessionStore

    override fun onCreate() {
        super.onCreate()
        store = SessionStore(this)
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true) // 이어폰 분리 시 일시정지
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        player.addListener(object : Player.Listener {
            override fun onEvents(p: Player, events: Player.Events) {
                if (events.contains(Player.EVENT_TIMELINE_CHANGED)) saveQueue(p)
                if (events.containsAny(
                        Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_IS_PLAYING_CHANGED,
                        Player.EVENT_POSITION_DISCONTINUITY,
                    )
                ) savePosition(p)
            }
        })
        // 재생 중에는 5초마다 위치 저장
        scope.launch {
            while (isActive) {
                delay(5_000)
                if (player.isPlaying) savePosition(player)
            }
        }

        val launch = packageManager.getLaunchIntentForPackage(packageName)
        val sessionActivity = PendingIntent.getActivity(
            this, 0, launch,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        session = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .setCallback(object : MediaSession.Callback {
                // 컨트롤러에서 넘어온 MediaItem의 URI를 requestMetadata에서 복원
                override fun onAddMediaItems(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    mediaItems: MutableList<MediaItem>,
                ): ListenableFuture<MutableList<MediaItem>> =
                    Futures.immediateFuture(
                        mediaItems.map { item ->
                            val uri = item.requestMetadata.mediaUri
                            if (uri != null) item.buildUpon().setUri(uri).build() else item
                        }.toMutableList()
                    )
            })
            .build()
    }

    private fun saveQueue(p: Player) {
        if (p.mediaItemCount == 0) return
        val ids = (0 until p.mediaItemCount).mapNotNull { p.getMediaItemAt(it).mediaId.toLongOrNull() }
        scope.launch { store.saveQueue(ids) }
    }

    private fun positionSnapshot(p: Player): Triple<Long, Long, String>? {
        val id = p.currentMediaItem?.mediaId?.toLongOrNull() ?: return null
        return Triple(id, p.currentPosition, p.playlistMetadata.title?.toString() ?: "전체 곡")
    }

    private fun savePosition(p: Player) {
        val (id, pos, label) = positionSnapshot(p) ?: return
        scope.launch { store.savePosition(id, pos, label) }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        // 재생 중이 아니면 앱을 스와이프로 닫을 때 서비스도 종료
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        session?.run {
            // 마지막 위치는 확실히 저장한 뒤 종료
            positionSnapshot(player)?.let { (id, pos, label) ->
                runBlocking { store.savePosition(id, pos, label) }
            }
            player.release()
            release()
        }
        session = null
        scope.cancel()
        super.onDestroy()
    }
}
