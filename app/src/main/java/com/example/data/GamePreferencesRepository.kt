package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.ControlMode
import com.example.game.model.ShipStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gameSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "neon_drift_settings"
)

data class GamePreferences(
    val soundEnabled: Boolean = true,
    val controlMode: ControlMode = ControlMode.DRAG,
    val shipStyle: ShipStyle = ShipStyle.CYAN_FALCON
)

class GamePreferencesRepository(private val context: Context) {
    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val CONTROL_MODE = stringPreferencesKey("control_mode")
        val SHIP_STYLE = stringPreferencesKey("ship_style")
    }

    val preferencesFlow: Flow<GamePreferences> = context.gameSettingsDataStore.data.map { prefs ->
        val mode = prefs[Keys.CONTROL_MODE]?.let { name ->
            runCatching { ControlMode.valueOf(name) }.getOrNull()
        } ?: ControlMode.DRAG

        val ship = prefs[Keys.SHIP_STYLE]?.let { name ->
            runCatching { ShipStyle.valueOf(name) }.getOrNull()
        } ?: ShipStyle.CYAN_FALCON

        GamePreferences(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            controlMode = mode,
            shipStyle = ship
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.gameSettingsDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setControlMode(mode: ControlMode) {
        context.gameSettingsDataStore.edit { it[Keys.CONTROL_MODE] = mode.name }
    }

    suspend fun setShipStyle(style: ShipStyle) {
        context.gameSettingsDataStore.edit { it[Keys.SHIP_STYLE] = style.name }
    }
}
