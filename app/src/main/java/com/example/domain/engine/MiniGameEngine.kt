package com.example.domain.engine

import com.example.domain.model.CountryProfile
import kotlin.math.abs
import kotlin.random.Random

enum class BeachTileOutcome(
    val label: String,
    val cashReward: Double,
    val tokenReward: Int,
    val healthDelta: Int,
    val happinessDelta: Int
) {
    EMPTY_SAND("Wet Sand", 0.0, 0, 0, -1),
    SEA_SHELL("Rare Shell", 65.0, 0, 0, 3),
    BURIED_COINS("Old Wallet", 280.0, 0, 0, 5),
    GOLD_RING("Gold Watch", 1250.0, 0, 0, 10),
    CHRONO_TOKEN("Lost Token", 150.0, 1, 0, 12),
    CRAB_PINCH("Snapping Crab!", 0.0, 0, -8, -4)
}

data class BeachTile(
    val index: Int,
    val revealed: Boolean = false,
    val outcome: BeachTileOutcome
)

data class BeachDigSession(
    val tiles: List<BeachTile>,
    val totalCashFound: Double = 0.0,
    val totalTokensFound: Int = 0,
    val lastMessage: String = "Tap sand tiles to dig with your Shovel."
)

data class WorkoutRoundResult(
    val quality: String,
    val healthGain: Int,
    val strengthGain: Int,
    val looksGain: Int,
    val staminaCost: Int
)

object MiniGameEngine {
    const val SHOVEL_COOLDOWN_MS = 20_000L
    const val SHOVEL_REFILL_TOKEN_COST = 1

    fun createBeachSession(luckyTrait: Boolean, seed: Int = Random.nextInt()): BeachDigSession {
        val r = Random(seed)
        val pool = mutableListOf<BeachTileOutcome>().apply {
            repeat(6) { add(BeachTileOutcome.EMPTY_SAND) }
            repeat(3) { add(BeachTileOutcome.SEA_SHELL) }
            repeat(3) { add(BeachTileOutcome.BURIED_COINS) }
            add(BeachTileOutcome.GOLD_RING)
            add(BeachTileOutcome.CHRONO_TOKEN)
            if (luckyTrait) add(BeachTileOutcome.BURIED_COINS) else add(BeachTileOutcome.CRAB_PINCH)
            add(BeachTileOutcome.CRAB_PINCH)
        }.shuffled(r)

        return BeachDigSession(
            tiles = pool.mapIndexed { idx, outcome -> BeachTile(index = idx, revealed = false, outcome = outcome) }
        )
    }

    fun digTile(
        session: BeachDigSession,
        tileIndex: Int,
        country: CountryProfile = SimulationCatalog.countries.first { it.code == "US" }
    ): Pair<BeachDigSession, BeachTileOutcome?> {
        val target = session.tiles.getOrNull(tileIndex) ?: return session to null
        if (target.revealed) return session to null

        val updatedTiles = session.tiles.map {
            if (it.index == tileIndex) it.copy(revealed = true) else it
        }
        val outcome = target.outcome
        val localCash = if (outcome.cashReward > 0.0) SimulationEngine.localFxFromUsd(outcome.cashReward, country) else 0.0
        val cashText = SimulationEngine.formatMoney(localCash, country.currencySymbol)
        val msg = when (outcome) {
            BeachTileOutcome.EMPTY_SAND -> "Just wet sand and driftwood."
            BeachTileOutcome.SEA_SHELL -> "Found a collector shell (+$cashText)."
            BeachTileOutcome.BURIED_COINS -> "Dug up a lost coin pouch (+$cashText)!"
            BeachTileOutcome.GOLD_RING -> "Jackpot! Polished gold watch (+$cashText)!"
            BeachTileOutcome.CHRONO_TOKEN -> "Discovered a gleaming Token (+1 Token, +$cashText)!"
            BeachTileOutcome.CRAB_PINCH -> "Ouch! A shore crab pinched you (-8 Health)."
        }
        return session.copy(
            tiles = updatedTiles,
            totalCashFound = session.totalCashFound + localCash,
            totalTokensFound = session.totalTokensFound + outcome.tokenReward,
            lastMessage = msg
        ) to outcome
    }

    /**
     * Evaluates a Workout timing hit where [cursor] is in 0f..1f and sweet spot center is 0.5f.
     */
    fun evaluateWorkoutHit(cursor: Float, hasAthleteTrait: Boolean): WorkoutRoundResult {
        val distance = abs(cursor - 0.5f)
        val bonus = if (hasAthleteTrait) 2 else 0
        return when {
            distance <= 0.08f -> WorkoutRoundResult(
                quality = "PERFECT REP",
                healthGain = 4 + bonus,
                strengthGain = 5 + bonus,
                looksGain = 3,
                staminaCost = 18
            )
            distance <= 0.20f -> WorkoutRoundResult(
                quality = "GOOD FORM",
                healthGain = 2 + bonus,
                strengthGain = 3 + bonus,
                looksGain = 1,
                staminaCost = 22
            )
            else -> WorkoutRoundResult(
                quality = "STRAINED!",
                healthGain = -2,
                strengthGain = 1,
                looksGain = 0,
                staminaCost = 30
            )
        }
    }
}
