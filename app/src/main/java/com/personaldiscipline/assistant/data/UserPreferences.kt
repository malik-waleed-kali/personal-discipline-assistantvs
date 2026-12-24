package com.personaldiscipline.assistant.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore by preferencesDataStore(name = "user_preferences")

data class UserPreferences(
    val name: String = "",
    val theme: String = "SYSTEM"
)

class UserPreferencesRepository(context: Context) {
    private val dataStore = context.userPreferencesDataStore
    private val nameKey = stringPreferencesKey("name")
    private val themeKey = stringPreferencesKey("theme")

    val preferences: Flow<UserPreferences> = dataStore.data.map { values ->
        UserPreferences(
            name = values[nameKey].orEmpty(),
            theme = values[themeKey] ?: "SYSTEM"
        )
    }

    suspend fun updateName(name: String) {
        dataStore.edit { it[nameKey] = name.trim() }
    }

    suspend fun updateTheme(theme: String) {
        dataStore.edit { it[themeKey] = theme }
    }
}
