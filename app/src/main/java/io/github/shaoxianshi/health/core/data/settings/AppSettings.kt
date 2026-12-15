package io.github.shaoxianshi.health.core.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.healthDataStore by preferencesDataStore(name = "health_settings")

/** 非敏感的应用偏好。凭据不在这里，见 [CredentialStore]。 */
class AppSettings(context: Context) {
    private val appContext = context.applicationContext

    val dynamicColor: Flow<Boolean> = appContext.healthDataStore.data.map { prefs ->
        prefs[DYNAMIC_COLOR] ?: false
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        appContext.healthDataStore.edit { prefs -> prefs[DYNAMIC_COLOR] = enabled }
    }

    private companion object {
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
    }
}
