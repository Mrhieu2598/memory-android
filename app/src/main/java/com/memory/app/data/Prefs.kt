package com.memory.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("settings")

/** Cài đặt widget: phong cách, mốc cho widget nhỏ, mốc cho widget Bên nhau. */
data class Settings(
    val theme: String = "hong",
    /** 0 = tự động chọn mốc gần nhất */
    val smallEventId: Long = 0,
    /** 0 = tự tìm mốc "Yêu nhau" hoặc "Ngày cưới" */
    val togetherEventId: Long = 0,
    val seeded: Boolean = false,
)

class Prefs(private val context: Context) {
    private val kTheme = stringPreferencesKey("theme")
    private val kSmall = longPreferencesKey("small")
    private val kTogether = longPreferencesKey("together")
    private val kSeeded = booleanPreferencesKey("seeded")

    val flow: Flow<Settings> = context.store.data.map {
        Settings(it[kTheme] ?: "hong", it[kSmall] ?: 0, it[kTogether] ?: 0, it[kSeeded] ?: false)
    }

    suspend fun get(): Settings = flow.first()
    suspend fun setTheme(v: String) = context.store.edit { it[kTheme] = v }
    suspend fun setSmall(v: Long) = context.store.edit { it[kSmall] = v }
    suspend fun setTogether(v: Long) = context.store.edit { it[kTogether] = v }
    suspend fun setSeeded() = context.store.edit { it[kSeeded] = true }
}
