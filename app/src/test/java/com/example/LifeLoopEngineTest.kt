package com.example

import com.example.domain.engine.*
import com.example.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class LifeLoopEngineTest {

    @Test
    fun cheatValidatorAcceptsExactMasterKeyOnly() {
        assertTrue(CheatValidator.verifyMasterKey("Fourberies.1.liorahmat"))
        assertTrue(CheatValidator.verifyMasterKey("  Fourberies.1.liorahmat "))
        assertFalse(CheatValidator.verifyMasterKey("fourberies.1.liorahmat"))
        assertFalse(CheatValidator.verifyMasterKey("wrong_key"))
        assertFalse(CheatValidator.verifyMasterKey(""))
    }

    @Test
    fun timeStepModeAdvancesExactMonthsAndCapsTimeMachineAtFiveYears() {
        val country = SimulationCatalog.countries.first()
        var life = SimulationEngine.createNewLife(
            firstName = "Claire",
            lastName = "Mercier",
            gender = Gender.FEMALE,
            country = country,
            background = BackgroundTier.MIDDLE_CLASS,
            timeStepMode = TimeStepMode.SEMESTER,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.PRODIGY, LifeTrait.LUCKY),
            seed = 42
        )

        // Session under 5 years -> minRewindAgeMonths stays at startedAtAgeMonths (0)
        repeat(4) {
            life = SimulationEngine.advanceStep(life, godMode = false, seed = 42 + it).state
        }
        assertEquals(24, life.ageMonths)
        assertEquals(0, life.minRewindAgeMonths)

        // Advance past 5 years (14 semesters = 7 years = 84 months)
        repeat(10) {
            life = SimulationEngine.advanceStep(life, godMode = false, seed = 100 + it).state
        }
        assertEquals(84, life.ageMonths)
        assertEquals(24, life.minRewindAgeMonths) // Strictly capped at 60 months back (84 - 60 = 24)
        assertEquals("Monthly", TimeStepMode.MONTHLY.label)
        assertEquals("Per Semester", TimeStepMode.SEMESTER.label)
        assertEquals("Annually", TimeStepMode.ANNUM.label)
    }

    @Test
    fun nextGenerationSupportsDifferentTimeStepModeAndInheritance() {
        val country = SimulationCatalog.countries.first()
        val gen1 = SimulationEngine.createNewLife(
            firstName = "Arthur",
            lastName = "Vance",
            gender = Gender.MALE,
            country = country,
            background = BackgroundTier.AFFLUENT,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.WORKAHOLIC, LifeTrait.CHARMING),
            seed = 7
        ).copy(money = 100_000.0)

        val child = RelationshipPerson(
            id = "child_1",
            name = "Elena Vance",
            role = RelationRole.CHILD,
            ageMonths = 22 * 12,
            closeness = 95,
            generosity = 70
        )

        val gen2 = SimulationEngine.createNewLife(
            firstName = "Elena",
            lastName = "Vance",
            gender = Gender.FEMALE,
            country = country,
            background = BackgroundTier.AFFLUENT,
            timeStepMode = TimeStepMode.MONTHLY,
            avatar = AvatarConfig.inheritFrom(gen1.avatar, seed = 9),
            traits = listOf(LifeTrait.PRODIGY, LifeTrait.RESILIENT),
            generation = 2,
            parentLegacy = gen1,
            inheritedChild = child,
            seed = 9
        )

        assertEquals(2, gen2.generation)
        assertEquals(TimeStepMode.MONTHLY, gen2.timeStepMode)
        assertEquals(22 * 12, gen2.ageMonths)
        assertEquals(22 * 12, gen2.minRewindAgeMonths)
        assertTrue(gen2.money > 50_000.0)
    }

    @Test
    fun beachAndWorkoutMiniGamesProduceValidDeltas() {
        val session = MiniGameEngine.createBeachSession(luckyTrait = true, seed = 11)
        assertEquals(16, session.tiles.size)
        val (afterDig, outcome) = MiniGameEngine.digTile(session, 0)
        assertNotNull(outcome)
        assertTrue(afterDig.tiles[0].revealed)

        val perfect = MiniGameEngine.evaluateWorkoutHit(0.50f, hasAthleteTrait = true)
        assertEquals("PERFECT REP", perfect.quality)
        assertTrue(perfect.healthGain > 0 && perfect.strengthGain > 0)

        val miss = MiniGameEngine.evaluateWorkoutHit(0.02f, hasAthleteTrait = false)
        assertEquals("STRAINED!", miss.quality)
        assertTrue(miss.healthGain < 0)
    }

    @Test
    fun moshiCodegenRoundTripSucceeds() {
        val country = SimulationCatalog.countries.first()
        val life = SimulationEngine.createNewLife(
            firstName = "Aria",
            lastName = "Moreau",
            gender = Gender.FEMALE,
            country = country,
            background = BackgroundTier.MIDDLE_CLASS,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.PRODIGY, LifeTrait.CHARMING),
            seed = 5
        )
        val json = com.example.data.local.LifeJsonCodec.encodeLife(life)
        val decoded = com.example.data.local.LifeJsonCodec.decodeLife(json)
        assertNotNull(decoded)
        assertEquals(life.fullName, decoded?.fullName)
        assertEquals(life.timeStepMode, decoded?.timeStepMode)
    }

    @Test
    fun currencyConversionMatchesFxPercentSalaryAndColMultipliers() {
        val jp = SimulationCatalog.countries.first { it.code == "JP" }
        val us = SimulationCatalog.countries.first { it.code == "US" }
        val id = SimulationCatalog.countries.first { it.code == "ID" }

        assertEquals(162.0, SimulationEngine.localFxFromUsd(1.0, jp), 1.0)
        assertEquals(18_000.0, SimulationEngine.localFxFromUsd(1.0, id), 100.0)
        assertEquals(28_000.0, SimulationEngine.localSalaryFromUsd(28_000.0, us), 1.0)

        // Entry-level Barista net income should exceed basic annual living cost in every country
        val barista = SimulationCatalog.careerTemplates.first { it.id == "barista" }
        SimulationCatalog.countries.forEach { country ->
            val gross = SimulationEngine.localSalaryFromUsd(barista.salaryAnnual, country)
            val net = gross * (1.0 - country.taxRate)
            val col = SimulationEngine.annualCostOfLiving(country)
            assertTrue("Net $net should cover COL $col in ${country.code}", net > col)
        }
    }

    @Test
    fun crossGenerationInheritanceNormalizesAcrossCurrencies() {
        val id = SimulationCatalog.countries.first { it.code == "ID" }
        val us = SimulationCatalog.countries.first { it.code == "US" }

        val parentInId = SimulationEngine.createNewLife(
            firstName = "Budi",
            lastName = "Wijaya",
            gender = Gender.MALE,
            country = id,
            background = BackgroundTier.MODEST,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.WORKAHOLIC, LifeTrait.RESILIENT),
            seed = 1
        ).copy(money = 18_000_000.0) // 18M IDR == $1,000 USD

        val childInUs = SimulationEngine.createNewLife(
            firstName = "Maya",
            lastName = "Wijaya",
            gender = Gender.FEMALE,
            country = us,
            background = BackgroundTier.MODEST,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.PRODIGY, LifeTrait.LUCKY),
            generation = 2,
            parentLegacy = parentInId,
            seed = 2
        )

        // $1,000 after 22% US tax = $780 (not $18,000,000)
        assertEquals(780.0, childInUs.money, 2.0)
    }

    @Test
    fun formatMoneySupportsTrillionsAndQuickComparison() {
        val id = SimulationCatalog.countries.first { it.code == "ID" }
        assertEquals("Rp2.45T", SimulationEngine.formatMoney(2_450_000_000_000.0, id.currencySymbol))
        val cmp = SimulationEngine.formatQuickComparison(18_000_000.0, id)
        assertTrue(cmp.contains("¥"))
        assertTrue(cmp.contains("$"))
    }
}
