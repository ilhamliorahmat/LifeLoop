package com.example.data.repository

import com.example.data.local.*
import com.example.data.preferences.SettingsDataStore
import com.example.domain.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext

class GameRepository(
    private val dao: LifeLoopDao,
    private val prefs: SettingsDataStore
) {
    val walletFlow: Flow<WalletState> = prefs.walletFlow
    val settingsFlow: Flow<AppSettings> = prefs.settingsFlow

    val activeLifeFlow: Flow<LifeState?> = dao.observeActiveLife()
        .map { entity -> entity?.let { LifeJsonCodec.decodeLife(it.stateJson) } }
        .flowOn(Dispatchers.Default)

    @OptIn(ExperimentalCoroutinesApi::class)
    val timeSnapshotsFlow: Flow<List<TimeSnapshotSummary>> = activeLifeFlow
        .flatMapLatest { life ->
            if (life == null) {
                flowOf(emptyList())
            } else {
                dao.observeSnapshots(life.lifeId, life.minRewindAgeMonths).map { rows ->
                    rows.map { row ->
                        TimeSnapshotSummary(
                            lifeId = row.lifeId,
                            ageMonths = row.ageMonths,
                            ageLabel = row.ageLabel,
                            netWorth = row.netWorth,
                            careerTitle = row.careerTitle,
                            health = row.health,
                            happiness = row.happiness
                        )
                    }
                }
            }
        }
        .flowOn(Dispatchers.Default)

    val legaciesFlow: Flow<List<LegacySummary>> = dao.observeLegacies()
        .map { list -> list.mapNotNull { LifeJsonCodec.decodeLegacy(it.summaryJson) } }
        .flowOn(Dispatchers.Default)

    suspend fun saveLifeState(state: LifeState, recordSnapshot: Boolean = true) = withContext(Dispatchers.IO) {
        val json = LifeJsonCodec.encodeLife(state)
        dao.upsertActiveLife(
            ActiveLifeEntity(
                slotId = 1,
                lifeId = state.lifeId,
                stateJson = json,
                updatedAtMs = System.currentTimeMillis()
            )
        )
        if (recordSnapshot) {
            dao.upsertSnapshot(
                TimeSnapshotEntity(
                    lifeId = state.lifeId,
                    ageMonths = state.ageMonths,
                    ageLabel = state.formattedAge(),
                    netWorth = state.netWorth,
                    careerTitle = state.currentCareer?.title ?: state.education.label,
                    health = state.stats.health,
                    happiness = state.stats.happiness,
                    stateJson = json
                )
            )
            dao.trimOldSnapshots(state.lifeId, state.minRewindAgeMonths)
            dao.clearOtherLifeSnapshots(state.lifeId)
        }
        if (!state.isAlive) {
            val summary = LegacySummary(
                lifeId = state.lifeId,
                fullName = state.fullName,
                generation = state.generation,
                countryName = state.country.name,
                currencySymbol = state.country.currencySymbol,
                ageYears = state.ageYears,
                timeStepMode = state.timeStepMode,
                topCareer = state.highestCareerTitle,
                peakNetWorth = state.peakNetWorth,
                finalNetWorth = state.netWorth,
                fame = state.fame,
                karma = state.stats.karma,
                isCheatedRun = state.isCheatedRun,
                deathCause = state.deathCause ?: "Natural Causes",
                avatar = state.avatar,
                createdAtMs = System.currentTimeMillis()
            )
            dao.insertLegacy(
                LegacyEntity(
                    lifeId = state.lifeId,
                    summaryJson = LifeJsonCodec.encodeLegacy(summary),
                    createdAtMs = summary.createdAtMs
                )
            )
        }
    }

    suspend fun rewindToSnapshot(lifeId: String, targetAgeMonths: Int): LifeState? = withContext(Dispatchers.IO) {
        val snapshot = dao.getSnapshot(lifeId, targetAgeMonths) ?: return@withContext null
        val restored = LifeJsonCodec.decodeLife(snapshot.stateJson) ?: return@withContext null
        dao.deleteFutureSnapshots(lifeId, targetAgeMonths)
        dao.upsertActiveLife(
            ActiveLifeEntity(
                slotId = 1,
                lifeId = restored.lifeId,
                stateJson = LifeJsonCodec.encodeLife(restored),
                updatedAtMs = System.currentTimeMillis()
            )
        )
        restored
    }

    suspend fun addTokens(delta: Int) = prefs.addTokens(delta)
    suspend fun spendToken(cost: Int): Boolean = prefs.spendToken(cost)
    suspend fun updateShovel(charges: Int, cooldownUntilMs: Long) = prefs.updateShovel(charges, cooldownUntilMs)
    suspend fun unlockCheatConsole() = prefs.unlockCheatConsole()
    suspend fun setCheatFlags(
        tmFree: Boolean? = null,
        godMode: Boolean? = null,
        allCareers: Boolean? = null,
        bypassEvents: Boolean? = null
    ) = prefs.setCheatFlags(tmFree, godMode, allCareers, bypassEvents)
    suspend fun updateSettings(
        soundEnabled: Boolean? = null,
        hapticsEnabled: Boolean? = null,
        darkModeEnabled: Boolean? = null,
        timeMachineEnabled: Boolean? = null
    ) = prefs.updateSettings(soundEnabled, hapticsEnabled, darkModeEnabled, timeMachineEnabled)

    suspend fun unlockKeepsake(id: String, autoActivateIfSlotFree: Boolean = true): Pair<Boolean, Boolean> =
        prefs.unlockKeepsake(id, autoActivateIfSlotFree)

    suspend fun activateKeepsake(id: String, replaceId: String? = null): Boolean =
        prefs.activateKeepsake(id, replaceId)

    suspend fun deactivateKeepsake(id: String) = prefs.deactivateKeepsake(id)
}
