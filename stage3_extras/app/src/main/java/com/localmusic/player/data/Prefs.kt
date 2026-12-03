package com.localmusic.player.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.media3.common.Player
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class Settings(
    val sortKey: SortKey = SortKey.NAME,
    val ascending: Boolean = true,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffle: Boolean = false,
    val speed: Float = 1f,
    /** 숨긴 폴더 경로 (예: /Recordings/Call) */
    val hiddenFolders: Set<String> = emptySet(),
)

class Prefs(private val context: Context) {
    private val kSort = stringPreferencesKey("sort_key")
    private val kAsc = booleanPreferencesKey("sort_asc")
    private val kRepeat = intPreferencesKey("repeat_mode")
    private val kShuffle = booleanPreferencesKey("shuffle")
    private val kSpeed = floatPreferencesKey("speed")
    private val kHidden = stringSetPreferencesKey("hidden_folders")

    val settings: Flow<Settings> = context.dataStore.data.map { p: Preferences ->
        Settings(
            sortKey = SortKey.from(p[kSort]),
            ascending = p[kAsc] ?: true,
            repeatMode = p[kRepeat] ?: Player.REPEAT_MODE_OFF,
            shuffle = p[kShuffle] ?: false,
            speed = p[kSpeed] ?: 1f,
            hiddenFolders = p[kHidden] ?: emptySet(),
        )
    }

    suspend fun setSort(key: SortKey, ascending: Boolean) {
        context.dataStore.edit { it[kSort] = key.name; it[kAsc] = ascending }
    }

    suspend fun setRepeat(mode: Int) {
        context.dataStore.edit { it[kRepeat] = mode }
    }

    suspend fun setShuffle(on: Boolean) {
        context.dataStore.edit { it[kShuffle] = on }
    }

    suspend fun setSpeed(speed: Float) {
        context.dataStore.edit { it[kSpeed] = speed }
    }

    suspend fun setFolderHidden(folder: String, hidden: Boolean) {
        context.dataStore.edit {
            val cur = it[kHidden] ?: emptySet()
            it[kHidden] = if (hidden) cur + folder else cur - folder
        }
    }
}
