package com.localmusic.player.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

// 재생 목록(길 수 있음)은 바뀔 때만, 재생 위치는 자주 저장하므로 파일을 나눈다.
private val Context.queueStore by preferencesDataStore(name = "session_queue")
private val Context.positionStore by preferencesDataStore(name = "session_position")

data class LastSession(
    val ids: List<Long>,
    val currentId: Long,
    val positionMs: Long,
    val label: String,
)

/** 마지막 재생 상태 저장·복원. 재생 서비스가 저장하고, 앱 시작 시 ViewModel이 복원한다. */
class SessionStore(private val context: Context) {
    private val kIds = stringPreferencesKey("ids")
    private val kCurrent = longPreferencesKey("current_id")
    private val kPosition = longPreferencesKey("position_ms")
    private val kLabel = stringPreferencesKey("label")

    suspend fun saveQueue(ids: List<Long>) {
        context.queueStore.edit { it[kIds] = ids.joinToString(",") }
    }

    suspend fun savePosition(currentId: Long, positionMs: Long, label: String) {
        context.positionStore.edit {
            it[kCurrent] = currentId
            it[kPosition] = positionMs
            it[kLabel] = label
        }
    }

    suspend fun load(): LastSession? {
        val ids = context.queueStore.data.first()[kIds]
            ?.split(',')?.mapNotNull { it.toLongOrNull() }
            ?.takeIf { it.isNotEmpty() } ?: return null
        val p = context.positionStore.data.first()
        return LastSession(
            ids = ids,
            currentId = p[kCurrent] ?: ids.first(),
            positionMs = p[kPosition] ?: 0L,
            label = p[kLabel] ?: "전체 곡",
        )
    }
}
