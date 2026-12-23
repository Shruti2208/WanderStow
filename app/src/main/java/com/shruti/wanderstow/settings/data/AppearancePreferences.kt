package com.shruti.wanderstow.settings.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shruti.wanderstow.settings.AppearanceMode
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.appearanceDataStore by preferencesDataStore(
    name = "appearance",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

internal class AppearancePreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val dataStore = context.appearanceDataStore

    val appearance: Flow<AppearanceMode> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            AppearanceMode.entries.firstOrNull { it.name == preferences[MODE] } ?: AppearanceMode.System
        }

    suspend fun setAppearance(mode: AppearanceMode) {
        dataStore.edit { preferences -> preferences[MODE] = mode.name }
    }

    private companion object {
        val MODE = stringPreferencesKey("mode")
    }
}
