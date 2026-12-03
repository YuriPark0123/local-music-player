package com.localmusic.player.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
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
)

class Prefs(private val context: Context) {
    private val kSort = stringPreferencesKey("sort_key")
    private val kAsc = booleanPreferencesKey("sort_asc")
    private val kRepeat = intPreferencesKey("repeat_mode")
    private val kShuffle = booleanPreferencesKey("shuffle")

    val settings: Flow<Settings> = context.dataStore.data.map { p: Preferences ->
        Settings(
            sortKey = SortKey.from(p[kSort]),
            ascending = p[kAsc] ?: true,
            repeatMode = p[kRepeat] ?: Player.REPEAT_MODE_OFF,
            shuffle = p[kShuffle] ?: false,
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
}
