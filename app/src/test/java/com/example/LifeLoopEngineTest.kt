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

    @Test
    fun staleIndonesiaSaveRehydratesCountryFxAndFixesClinicAndConversions() {
        val id = SimulationCatalog.countries.first { it.code == "ID" }
        val life = SimulationEngine.createNewLife(
            firstName = "Budi",
            lastName = "Santoso",
            gender = Gender.MALE,
            country = id,
            background = BackgroundTier.MODEST,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.WORKAHOLIC),
            seed = 10
        ).copy(money = 176_040_000_000_000.0)

        // Simulate an older save loaded with CountryProfile defaults (fxPercent=100, salaryMult=1, colMult=1)
        val staleJson = com.example.data.local.LifeJsonCodec.encodeLife(life)
            .replace(Regex(""""fxPercent"\s*:\s*[-0-9.]+"""), """"fxPercent":100.0""")
            .replace(Regex(""""salaryMult"\s*:\s*[-0-9.]+"""), """"salaryMult":1.0""")
            .replace(Regex(""""colMult"\s*:\s*[-0-9.]+"""), """"colMult":1.0""")

        val decoded = com.example.data.local.LifeJsonCodec.decodeLife(staleJson)
        assertNotNull(decoded)
        val restored = decoded!!
        assertEquals(0.9, restored.country.fxPercent, 0.0001)
        assertEquals(0.24, restored.country.salaryMult, 0.0001)
        assertEquals(0.49, restored.country.colMult, 0.0001)

        // 176.04T IDR at fxPercent=0.9% -> 1.584T JPY & ~9.78B USD (not 176.04T JPY / 1.09T USD)
        val jpy = SimulationEngine.toJpy(restored.money, restored.country)
        val usd = SimulationEngine.toUsd(restored.money, restored.country)
        assertEquals(1_584_360_000_000.0, jpy, 1_000_000.0)
        assertEquals(9_780_000_000.0, usd, 10_000_000.0)

        // Clinic visit should use real ID rate (not ~21,000 from default fxPercent=100)
        val clinicCost = SimulationEngine.localActivityCost(ActivityAction.DOCTOR_VISIT, restored.country)
        assertTrue("Expected realistic IDR clinic cost > 1,000,000 but got $clinicCost", clinicCost > 1_000_000.0)
    }

    @Test
    fun monthlyAgeLabelUsesFullMonthNames() {
        assertEquals("Age 24, January", LifeState.formatAgeLabel(24 * 12 + 0, TimeStepMode.MONTHLY))
        assertEquals("Age 24, June", LifeState.formatAgeLabel(24 * 12 + 5, TimeStepMode.MONTHLY))
        assertEquals("Age 24, December", LifeState.formatAgeLabel(24 * 12 + 11, TimeStepMode.MONTHLY))
        assertEquals("Age 24 (S1)", LifeState.formatAgeLabel(24 * 12 + 0, TimeStepMode.SEMESTER))
        assertEquals("Age 24 (S2)", LifeState.formatAgeLabel(24 * 12 + 6, TimeStepMode.SEMESTER))
        assertEquals("Age 24", LifeState.formatAgeLabel(24 * 12 + 3, TimeStepMode.ANNUM))
    }

    @Test
    fun timelineGroupingOrdersChronologicallyAndMergesSameAgeEvents() {
        // Engine stores newest-first
        val timeline = listOf(
            LifeEventEntry("e3", 24 * 12 + 2, "Age 24, 2m", EventCategory.CAREER, "Promotion", "Moved up."),
            LifeEventEntry("e2", 24 * 12 + 2, "Age 24, 2m", EventCategory.HEALTH, "Flu", "Caught flu."),
            LifeEventEntry("e1", 23 * 12 + 0, "Age 23", EventCategory.MILESTONE, "Graduated", "Finished college.")
        )
        val groups = com.example.ui.screens.buildChronologicalAgeGroups(timeline, TimeStepMode.MONTHLY)
        assertEquals(2, groups.size)
        assertEquals("Age 23, January", groups[0].headerLabel)
        assertEquals(1, groups[0].events.size)
        assertEquals("Age 24, March", groups[1].headerLabel)
        assertEquals(2, groups[1].events.size)
        assertEquals("Flu", groups[1].events[0].title)
        assertEquals("Promotion", groups[1].events[1].title)
    }

    @Test
    fun ownedAssetsGroupByTemplateAndPreserveIndividualUnits() {
        val assets = listOf(
            AssetItem("re_studio_a1", "Downtown Studio Loft", AssetCategory.REAL_ESTATE, 200_000.0, 0.045, 3200.0),
            AssetItem("re_studio_b2", "Downtown Studio Loft", AssetCategory.REAL_ESTATE, 250_000.0, 0.045, 3200.0),
            AssetItem("veh_used_c3", "Reliable Hatchback", AssetCategory.VEHICLE, 8_000.0, -0.08, 1200.0)
        )
        val groups = com.example.ui.screens.groupOwnedAssets(assets)
        assertEquals(2, groups.size)
        assertEquals("Downtown Studio Loft", groups[0].name)
        assertEquals(2, groups[0].count)
        assertEquals(450_000.0, groups[0].totalValue, 0.01)
        assertEquals(250_000.0, groups[0].items[0].value, 0.01)
        assertEquals(200_000.0, groups[0].items[1].value, 0.01)
        assertEquals(1, groups[1].count)
    }

    @Test
    fun devModeBypassEventsSkipsAllStepEventsAndClearsPendingDecision() {
        val us = SimulationCatalog.countries.first { it.code == "US" }
        val life = SimulationEngine.createNewLife(
            firstName = "Alex",
            lastName = "Rivera",
            gender = Gender.NON_BINARY,
            country = us,
            background = BackgroundTier.MIDDLE_CLASS,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.WORKAHOLIC),
            seed = 99
        ).copy(
            ageMonths = 22 * 12,
            pendingDecision = PendingDecision(
                id = "test_decision",
                category = EventCategory.CAREER,
                title = "Blocking Event",
                prompt = "Pick one.",
                choices = listOf(DecisionChoice("a", "Option A", "Hint"))
            )
        )
        val initialTimelineSize = life.timeline.size
        val result = SimulationEngine.advanceStep(life, godMode = false, seed = 99, bypassEvents = true)
        assertEquals(23 * 12, result.state.ageMonths)
        assertNull(result.state.pendingDecision)
        assertTrue("Expected monolithic feed to still record age-up progress", result.state.timeline.size > initialTimelineSize)
        assertEquals(23 * 12, result.state.timeline.first().ageMonths)
        assertTrue(result.state.activeIllnesses.isEmpty())
    }

    @Test
    fun emigrationEnforcesThreeTimesColFeeAndMandatoryJobResignation() {
        val id = SimulationCatalog.countries.first { it.code == "ID" }
        val jp = SimulationCatalog.countries.first { it.code == "JP" }
        val barista = SimulationCatalog.careerTemplates.first { it.id == "barista" }

        // Wealth too low (< 3x Japan COL = ¥3,000,000)
        val poorLife = SimulationEngine.createNewLife(
            firstName = "Rafi",
            lastName = "Wijaya",
            gender = Gender.MALE,
            country = id,
            background = BackgroundTier.MODEST,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.RESILIENT),
            seed = 3
        ).copy(
            ageMonths = 25 * 12,
            money = 10_000_000.0, // ~¥90,000, far below ¥3,000,000
            currentCareer = barista
        )
        val rejected = SimulationEngine.emigrateToCountry(poorLife, jp)
        assertEquals("ID", rejected.state.country.code)
        assertNotNull(rejected.state.currentCareer)

        // Under 18 rejected even with wealth
        val minorLife = poorLife.copy(ageMonths = 16 * 12, money = 1_000_000_000.0)
        assertEquals("ID", SimulationEngine.emigrateToCountry(minorLife, jp).state.country.code)

        // Eligible: 1,000,000,000 IDR == ¥9,000,000 (>= 3x ¥1,000,000 COL)
        // Relocation fee = 0.5x ¥1,000,000 = ¥500,000 (~55,555,600 IDR) -> remaining ~¥8,500,000
        val richLife = poorLife.copy(
            money = 1_000_000_000.0,
            assets = listOf(AssetItem("veh_1", "Reliable Hatchback", AssetCategory.VEHICLE, 100_000_000.0, -0.08, 1_000_000.0))
        )
        val moved = SimulationEngine.emigrateToCountry(richLife, jp)
        assertEquals("JP", moved.state.country.code)
        assertNull("Job resignation must be mandatory when emigrating", moved.state.currentCareer)
        assertEquals(8_500_000.0, moved.state.money, 5_000.0)
        assertEquals(900_000.0, moved.state.assets.first().value, 1_000.0)
    }

    @Test
    fun allSevenChildhoodStoriesHaveThreeChaptersFinishingByAgeTwelve() {
        assertEquals(7, ChildhoodStories.all.size)
        assertEquals(7, MemoryKeepsakeCatalog.all.size)
        ChildhoodStories.all.forEach { story ->
            assertEquals("Story ${story.id} must have 3 chapters", 3, story.chapters.size)
            assertNotNull(MemoryKeepsakeCatalog.byId(story.keepsakeId))
            story.chapters.forEachIndexed { idx, ch ->
                assertEquals(idx, ch.index)
                assertTrue("Chapter ${ch.title} minAgeYears must be <= 12", ch.minAgeYears <= ChildhoodStories.MAX_CHILDHOOD_AGE_YEARS)
                assertTrue("Chapter ${ch.title} must have choices", ch.choices.size >= 2)
            }
        }
    }

    @Test
    fun childhoodRunsExactlyOneRandomStoryAndGuaranteesKeepsakeWithoutDuplicates() {
        val us = SimulationCatalog.countries.first { it.code == "US" }
        var life = SimulationEngine.createNewLife(
            firstName = "Lina",
            lastName = "Sato",
            gender = Gender.FEMALE,
            country = us,
            background = BackgroundTier.MIDDLE_CLASS,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.PRODIGY),
            seed = 77
        )
        assertNotNull("Fresh childhood must receive 1 randomly picked story", life.activeStoryId)
        val assignedStoryId = life.activeStoryId!!
        val expectedKeepsakeId = ChildhoodStories.storyById(assignedStoryId)!!.keepsakeId

        var earnedKeepsakeId: String? = null
        var chaptersSeen = 0
        repeat(13) { step ->
            val advanced = SimulationEngine.advanceStep(life, godMode = true, seed = 200 + step)
            life = advanced.state
            val pending = life.pendingDecision
            if (pending != null) {
                val isStory = ChildhoodStories.isDecisionId(pending.id)
                if (isStory) {
                    assertTrue("Story chapters must resolve by age 12", life.ageYears <= 12)
                    chaptersSeen += 1
                }
                val resolved = SimulationEngine.resolveDecision(
                    state = life,
                    choiceId = pending.choices.last().id, // pick alternate choice every time to confirm guaranteed unlock
                    seed = 300 + step
                )
                life = resolved.state
                if (resolved.unlockedKeepsakeId != null) {
                    earnedKeepsakeId = resolved.unlockedKeepsakeId
                }
            }
        }
        assertEquals(3, chaptersSeen)
        assertEquals(expectedKeepsakeId, earnedKeepsakeId)
        assertEquals(listOf(assignedStoryId), life.completedStories)
        assertTrue(life.inheritedKeepsakes.contains(expectedKeepsakeId))
        assertNull(life.activeStoryId)

        // Replaying the same story when already owned globally must NOT grant a duplicate item
        val replayLife = SimulationEngine.createNewLife(
            firstName = "Tariq",
            lastName = "Sato",
            gender = Gender.MALE,
            country = us,
            background = BackgroundTier.MODEST,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.RESILIENT),
            seed = 88
        ).copy(
            ageMonths = 11 * 12,
            activeStoryId = assignedStoryId,
            storyChapter = 2,
            pendingDecision = ChildhoodStories.toPendingDecision(
                ChildhoodStories.storyById(assignedStoryId)!!,
                ChildhoodStories.storyById(assignedStoryId)!!.chapters[2]
            )
        )
        val replayResolved = SimulationEngine.resolveDecision(
            state = replayLife,
            choiceId = replayLife.pendingDecision!!.choices.first().id,
            knownKeepsakeIds = setOf(expectedKeepsakeId)
        )
        assertNull("Already owned keepsake must not emit a duplicate unlock", replayResolved.unlockedKeepsakeId)
        assertTrue(replayResolved.state.timeline.first().description.contains("already in your Collectibles"))
    }

    @Test
    fun memoryKeepsakeEffectsAndZeroTaxInheritanceAndEmigrationImmunity() {
        val id = SimulationCatalog.countries.first { it.code == "ID" }
        val jp = SimulationCatalog.countries.first { it.code == "JP" }
        val base = SimulationEngine.createNewLife(
            firstName = "Nadia",
            lastName = "Kusuma",
            gender = Gender.FEMALE,
            country = id,
            background = BackgroundTier.MIDDLE_CLASS,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.WORKAHOLIC),
            seed = 12
        ).copy(
            ageMonths = 25 * 12,
            money = 1_000_000_000.0,
            stats = RpgStats(health = 50, happiness = 50, smarts = 50, looks = 50, strength = 50, charisma = 50, karma = 50, discipline = 50),
            skills = SkillSet(coding = 10, finance = 10, athletics = 10, arts = 10, persuasion = 10, streetSmarts = 10),
            activeIllnesses = listOf("Seasonal Flu"),
            inheritedKeepsakes = listOf(MemoryKeepsakeIds.BRASS_CRYSTAL_RADIO, MemoryKeepsakeIds.RED_PENCIL_LEDGER)
        )

        // Brass Crystal Radio + Red Pencil Ledger on Library Study
        val plainStudy = SimulationEngine.performActivity(base, ActivityAction.LIBRARY_STUDY, seed = 1)
        val boostedStudy = SimulationEngine.performActivity(
            base,
            ActivityAction.LIBRARY_STUDY,
            seed = 1,
            activeKeepsakes = setOf(MemoryKeepsakeIds.BRASS_CRYSTAL_RADIO, MemoryKeepsakeIds.RED_PENCIL_LEDGER)
        )
        assertEquals(plainStudy.state.stats.smarts + 2, boostedStudy.state.stats.smarts)
        assertEquals(plainStudy.state.skills.coding + 2, boostedStudy.state.skills.coding)
        assertEquals(plainStudy.state.skills.finance + 2, boostedStudy.state.skills.finance)

        // Scuffed Chrome Pedal on Doctor Visit
        val plainDoc = SimulationEngine.performActivity(base, ActivityAction.DOCTOR_VISIT, seed = 1)
        val pedalDoc = SimulationEngine.performActivity(base, ActivityAction.DOCTOR_VISIT, seed = 1, activeKeepsakes = setOf(MemoryKeepsakeIds.SCUFFED_CHROME_PEDAL))
        assertEquals(plainDoc.state.stats.health + 4, pedalDoc.state.stats.health)

        // Faded Origami Crane on Meditate
        val plainMed = SimulationEngine.performActivity(base, ActivityAction.MEDITATE, seed = 1)
        val craneMed = SimulationEngine.performActivity(base, ActivityAction.MEDITATE, seed = 1, activeKeepsakes = setOf(MemoryKeepsakeIds.FADED_ORIGAMI_CRANE))
        assertEquals(plainMed.state.stats.happiness + 4, craneMed.state.stats.happiness)
        assertEquals(plainMed.state.stats.discipline + 2, craneMed.state.stats.discipline)

        // Woven Collar Bell on Spend Time
        val personId = base.relationships.first().id
        val plainRel = SimulationEngine.interactRelationship(base, personId, "spend_time", seed = 1)
        val bellRel = SimulationEngine.interactRelationship(base, personId, "spend_time", seed = 1, activeKeepsakes = setOf(MemoryKeepsakeIds.WOVEN_COLLAR_BELL))
        val plainClose = plainRel.state.relationships.first { it.id == personId }.closeness
        val bellClose = bellRel.state.relationships.first { it.id == personId }.closeness
        assertTrue(bellClose >= plainClose)

        // Emigration preserves inherited keepsakes intact (0 fee, 0 FX conversion)
        val moved = SimulationEngine.emigrateToCountry(base, jp)
        assertEquals(base.inheritedKeepsakes, moved.state.inheritedKeepsakes)

        // Next-generation inheritance preserves keepsakes with 0% tax even across countries
        val child = SimulationEngine.createNewLife(
            firstName = "Hana",
            lastName = "Kusuma",
            gender = Gender.FEMALE,
            country = jp,
            background = BackgroundTier.MIDDLE_CLASS,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.LUCKY),
            generation = 2,
            parentLegacy = base,
            inheritedChild = RelationshipPerson("c1", "Hana Kusuma", RelationRole.CHILD, 19 * 12, 95, 60),
            seed = 4
        )
        assertEquals(base.inheritedKeepsakes, child.inheritedKeepsakes)
        assertNull("Inherited adult child should not roll a childhood story", child.activeStoryId)
    }
}
