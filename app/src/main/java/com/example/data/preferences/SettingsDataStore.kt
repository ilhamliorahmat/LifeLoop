package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppSettings
import com.example.domain.model.WalletState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lifeLoopDataStore by preferencesDataStore(name = "lifeloop_prefs")

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val TOKENS = intPreferencesKey("tokens")
        val SHOVEL_CHARGES = intPreferencesKey("shovel_charges")
        val SHOVEL_COOLDOWN = longPreferencesKey("shovel_cooldown_ms")
        val TM_FREE = booleanPreferencesKey("cheat_tm_free")
        val GOD_MODE = booleanPreferencesKey("cheat_god_mode")
        val ALL_CAREERS = booleanPreferencesKey("cheat_all_careers")
        val BYPASS_EVENTS = booleanPreferencesKey("dev_bypass_events")
        val SOUND = booleanPreferencesKey("sound_enabled")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val DARK_MODE = booleanPreferencesKey("dark_mode_enabled")
        val CHEAT_UNLOCKED = booleanPreferencesKey("cheat_console_unlocked")
        val TIME_MACHINE_ENABLED = booleanPreferencesKey("time_machine_enabled")
    }

    val walletFlow: Flow<WalletState> = context.lifeLoopDataStore.data.map { prefs ->
        WalletState(
            tokens = prefs[Keys.TOKENS] ?: 5,
            shovelCharges = prefs[Keys.SHOVEL_CHARGES] ?: 3,
            maxShovelCharges = 3,
            shovelCooldownUntilEpochMs = prefs[Keys.SHOVEL_COOLDOWN] ?: 0L,
            timeMachineFreeUnlocked = prefs[Keys.TM_FREE] ?: false,
            godModeUnlocked = prefs[Keys.GOD_MODE] ?: false,
            allCareersUnlocked = prefs[Keys.ALL_CAREERS] ?: false,
            bypassEventsEnabled = prefs[Keys.BYPASS_EVENTS] ?: false
        )
    }

    val settingsFlow: Flow<AppSettings> = context.lifeLoopDataStore.data.map { prefs ->
        AppSettings(
            soundEnabled = prefs[Keys.SOUND] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            darkModeEnabled = prefs[Keys.DARK_MODE] ?: false,
            cheatConsoleUnlocked = prefs[Keys.CHEAT_UNLOCKED] ?: false,
            timeMachineEnabled = prefs[Keys.TIME_MACHINE_ENABLED] ?: true
        )
    }

    suspend fun addTokens(delta: Int) {
        context.lifeLoopDataStore.edit { prefs ->
            val current = prefs[Keys.TOKENS] ?: 5
            prefs[Keys.TOKENS] = (current + delta).coerceAtLeast(0)
        }
    }

    suspend fun spendToken(cost: Int): Boolean {
        var success = false
        context.lifeLoopDataStore.edit { prefs ->
            val current = prefs[Keys.TOKENS] ?: 5
            if (current >= cost) {
                prefs[Keys.TOKENS] = current - cost
                success = true
            }
        }
        return success
    }

    suspend fun updateShovel(charges: Int, cooldownUntilMs: Long) {
        context.lifeLoopDataStore.edit { prefs ->
            prefs[Keys.SHOVEL_CHARGES] = charges.coerceIn(0, 3)
            prefs[Keys.SHOVEL_COOLDOWN] = cooldownUntilMs
        }
    }

    suspend fun unlockCheatConsole() {
        context.lifeLoopDataStore.edit { it[Keys.CHEAT_UNLOCKED] = true }
    }

    suspend fun setCheatFlags(
        tmFree: Boolean? = null,
        godMode: Boolean? = null,
        allCareers: Boolean? = null,
        bypassEvents: Boolean? = null
    ) {
        context.lifeLoopDataStore.edit { prefs ->
            tmFree?.let { prefs[Keys.TM_FREE] = it }
            godMode?.let { prefs[Keys.GOD_MODE] = it }
            allCareers?.let { prefs[Keys.ALL_CAREERS] = it }
            bypassEvents?.let { prefs[Keys.BYPASS_EVENTS] = it }
        }
    }

    suspend fun updateSettings(
        soundEnabled: Boolean? = null,
        hapticsEnabled: Boolean? = null,
        darkModeEnabled: Boolean? = null,
        timeMachineEnabled: Boolean? = null
    ) {
        context.lifeLoopDataStore.edit { prefs ->
            soundEnabled?.let { prefs[Keys.SOUND] = it }
            hapticsEnabled?.let { prefs[Keys.HAPTICS] = it }
            darkModeEnabled?.let { prefs[Keys.DARK_MODE] = it }
            timeMachineEnabled?.let { prefs[Keys.TIME_MACHINE_ENABLED] = it }
        }
    }
}
