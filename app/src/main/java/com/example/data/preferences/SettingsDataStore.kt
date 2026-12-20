package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppSettings
import com.example.domain.model.MemoryKeepsakeCatalog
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
        val UNLOCKED_KEEPSAKES = stringPreferencesKey("memory_unlocked_keepsakes")
        val ACTIVE_KEEPSAKES = stringPreferencesKey("memory_active_keepsakes")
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
            bypassEventsEnabled = prefs[Keys.BYPASS_EVENTS] ?: false,
            unlockedKeepsakes = parseIdList(prefs[Keys.UNLOCKED_KEEPSAKES]).toSet(),
            activeKeepsakes = parseIdList(prefs[Keys.ACTIVE_KEEPSAKES])
                .filter { MemoryKeepsakeCatalog.byId(it) != null }
                .distinct()
                .take(MemoryKeepsakeCatalog.MAX_ACTIVE_SLOTS)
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

    suspend fun unlockKeepsake(id: String, autoActivateIfSlotFree: Boolean = true): Pair<Boolean, Boolean> {
        if (MemoryKeepsakeCatalog.byId(id) == null) return false to false
        var newlyUnlocked = false
        var autoActivated = false
        context.lifeLoopDataStore.edit { prefs ->
            val unlocked = parseIdList(prefs[Keys.UNLOCKED_KEEPSAKES]).toMutableSet()
            if (unlocked.add(id)) {
                newlyUnlocked = true
                prefs[Keys.UNLOCKED_KEEPSAKES] = unlocked.joinToString(",")
                if (autoActivateIfSlotFree) {
                    val active = parseIdList(prefs[Keys.ACTIVE_KEEPSAKES])
                        .filter { unlocked.contains(it) && MemoryKeepsakeCatalog.byId(it) != null }
                        .distinct()
                        .toMutableList()
                    if (!active.contains(id) && active.size < MemoryKeepsakeCatalog.MAX_ACTIVE_SLOTS) {
                        active.add(id)
                        autoActivated = true
                        prefs[Keys.ACTIVE_KEEPSAKES] = active.joinToString(",")
                    }
                }
            }
        }
        return newlyUnlocked to autoActivated
    }

    suspend fun activateKeepsake(id: String, replaceId: String? = null): Boolean {
        if (MemoryKeepsakeCatalog.byId(id) == null) return false
        var activated = false
        context.lifeLoopDataStore.edit { prefs ->
            val unlocked = parseIdList(prefs[Keys.UNLOCKED_KEEPSAKES]).toSet()
            if (!unlocked.contains(id)) return@edit
            val active = parseIdList(prefs[Keys.ACTIVE_KEEPSAKES])
                .filter { unlocked.contains(it) && MemoryKeepsakeCatalog.byId(it) != null }
                .distinct()
                .toMutableList()
            if (active.contains(id)) {
                activated = true
                return@edit
            }
            if (active.size < MemoryKeepsakeCatalog.MAX_ACTIVE_SLOTS) {
                active.add(id)
                prefs[Keys.ACTIVE_KEEPSAKES] = active.joinToString(",")
                activated = true
            } else if (replaceId != null && active.remove(replaceId)) {
                active.add(id)
                prefs[Keys.ACTIVE_KEEPSAKES] = active.joinToString(",")
                activated = true
            }
        }
        return activated
    }

    suspend fun deactivateKeepsake(id: String) {
        context.lifeLoopDataStore.edit { prefs ->
            val active = parseIdList(prefs[Keys.ACTIVE_KEEPSAKES]).filterNot { it == id }
            prefs[Keys.ACTIVE_KEEPSAKES] = active.joinToString(",")
        }
    }

    private fun parseIdList(raw: String?): List<String> =
        raw.orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
}
