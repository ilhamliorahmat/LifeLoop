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

        // First Semester tap jumps Year 0 -> Year 1 January (12 mo), next 3 taps add 18 mo -> 30 mo
        repeat(4) {
            life = SimulationEngine.advanceStep(life, godMode = false, seed = 42 + it).state
        }
        assertEquals(30, life.ageMonths)
        assertEquals(0, life.minRewindAgeMonths)

        // Advance 10 more semesters (+60 mo -> 90 mo total)
        repeat(10) {
            life = SimulationEngine.advanceStep(life, godMode = false, seed = 100 + it).state
        }
        assertEquals(90, life.ageMonths)
        assertEquals(30, life.minRewindAgeMonths) // Strictly capped at 60 months back (90 - 60 = 30)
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
        assertEquals("Year 24, January", LifeState.formatAgeLabel(24 * 12 + 0, TimeStepMode.MONTHLY))
        assertEquals("Year 24, June", LifeState.formatAgeLabel(24 * 12 + 5, TimeStepMode.MONTHLY))
        assertEquals("Year 24, December", LifeState.formatAgeLabel(24 * 12 + 11, TimeStepMode.MONTHLY))
        assertEquals("Year 24, January (S1)", LifeState.formatAgeLabel(24 * 12 + 0, TimeStepMode.SEMESTER))
        assertEquals("Year 24, July (S2)", LifeState.formatAgeLabel(24 * 12 + 6, TimeStepMode.SEMESTER))
        assertEquals("Year 24", LifeState.formatAgeLabel(24 * 12 + 3, TimeStepMode.ANNUM))
    }

    @Test
    fun yearZeroJumpsDirectlyToYearOneJanuaryInMonthlyAndSemesterModes() {
        val us = SimulationCatalog.countries.first { it.code == "US" }
        var monthly = SimulationEngine.createNewLife(
            firstName = "Mina",
            lastName = "Tan",
            gender = Gender.FEMALE,
            country = us,
            background = BackgroundTier.MIDDLE_CLASS,
            timeStepMode = TimeStepMode.MONTHLY,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.LUCKY),
            seed = 1
        )
        assertEquals("Year 0, January", monthly.formattedAge())
        assertEquals("Year 0, January", monthly.timeline.first().ageLabel)
        monthly = SimulationEngine.advanceStep(monthly, godMode = true, seed = 2).state
        assertEquals(12, monthly.ageMonths)
        assertEquals("Year 1, January", monthly.formattedAge())
        monthly = SimulationEngine.advanceStep(monthly, godMode = true, seed = 3).state
        assertEquals(13, monthly.ageMonths)
        assertEquals("Year 1, February", monthly.formattedAge())

        var semester = monthly.copy(ageMonths = 0, timeStepMode = TimeStepMode.SEMESTER)
        assertEquals("Year 0, January (S1)", semester.formattedAge())
        semester = SimulationEngine.advanceStep(semester, godMode = true, seed = 4).state
        assertEquals(12, semester.ageMonths)
        assertEquals("Year 1, January (S1)", semester.formattedAge())
        semester = SimulationEngine.advanceStep(semester, godMode = true, seed = 5).state
        assertEquals(18, semester.ageMonths)
        assertEquals("Year 1, July (S2)", semester.formattedAge())
    }

    @Test
    fun timelineGroupingOrdersChronologicallyAndMergesSameAgeEvents() {
        // Engine stores newest-first
        val timeline = listOf(
            LifeEventEntry("e3", 24 * 12 + 2, "Year 24, March", EventCategory.CAREER, "Promotion", "Moved up."),
            LifeEventEntry("e2", 24 * 12 + 2, "Year 24, March", EventCategory.HEALTH, "Flu", "Caught flu."),
            LifeEventEntry("e1", 23 * 12 + 0, "Year 23, January", EventCategory.MILESTONE, "Graduated", "Finished college.")
        )
        val groups = com.example.ui.screens.buildChronologicalAgeGroups(timeline, TimeStepMode.MONTHLY)
        assertEquals(2, groups.size)
        assertEquals("Year 23, January", groups[0].headerLabel)
        assertEquals(1, groups[0].events.size)
        assertEquals("Year 24, March", groups[1].headerLabel)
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
        assertEquals(7, TeenageStories.all.size)
        assertEquals(14, MemoryKeepsakeCatalog.all.size)
        assertEquals(7, MemoryKeepsakeCatalog.all.count { it.era == MemoryEra.CHILDHOOD })
        assertEquals(7, MemoryKeepsakeCatalog.all.count { it.era == MemoryEra.TEENAGE })
        assertEquals(3, MemoryKeepsakeCatalog.MAX_ACTIVE_SLOTS)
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
            while (life.pendingDecision != null) {
                val pending = life.pendingDecision ?: break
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
        assertNull("Inherited adult child should not roll a teenage story", child.activeTeenStoryId)
    }

    @Test
    fun allSevenTeenageStoriesHaveThreeChaptersFinishingBeforeCollege() {
        assertEquals(7, TeenageStories.all.size)
        TeenageStories.all.forEach { story ->
            assertEquals("Teen story ${story.id} must have 3 chapters", 3, story.chapters.size)
            val keepsake = MemoryKeepsakeCatalog.byId(story.keepsakeId)
            assertNotNull(keepsake)
            assertEquals(MemoryEra.TEENAGE, keepsake!!.era)
            story.chapters.forEachIndexed { idx, ch ->
                assertEquals(idx, ch.index)
                assertTrue(
                    "Chapter ${ch.title} minAgeYears must be in 13..17",
                    ch.minAgeYears in TeenageStories.MIN_TEEN_AGE_YEARS..TeenageStories.MAX_TEEN_AGE_YEARS
                )
                assertTrue("Chapter ${ch.title} must have choices", ch.choices.size >= 2)
            }
        }
    }

    @Test
    fun ageZeroToEighteenCompletesOneChildhoodAndOneTeenStoryWithoutDuplicates() {
        val us = SimulationCatalog.countries.first { it.code == "US" }
        var life = SimulationEngine.createNewLife(
            firstName = "Kenji",
            lastName = "Mori",
            gender = Gender.MALE,
            country = us,
            background = BackgroundTier.MIDDLE_CLASS,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.PRODIGY),
            seed = 123
        )
        assertNotNull("Fresh life must roll 1 childhood story", life.activeStoryId)
        assertNotNull("Fresh life must roll 1 teenage story", life.activeTeenStoryId)
        val expectedChildStoryId = life.activeStoryId!!
        val expectedTeenStoryId = life.activeTeenStoryId!!
        val expectedChildKeepsake = ChildhoodStories.storyById(expectedChildStoryId)!!.keepsakeId
        val expectedTeenKeepsake = TeenageStories.storyById(expectedTeenStoryId)!!.keepsakeId

        val unlockedIds = mutableListOf<String>()
        var childChapters = 0
        var teenChapters = 0

        repeat(19) { step ->
            val advanced = SimulationEngine.advanceStep(life, godMode = true, seed = 400 + step)
            life = advanced.state
            while (life.pendingDecision != null) {
                val pending = life.pendingDecision ?: break
                when {
                    ChildhoodStories.isDecisionId(pending.id) -> {
                        assertTrue("Childhood chapter must occur by age 12", life.ageYears <= 12)
                        childChapters += 1
                    }
                    TeenageStories.isDecisionId(pending.id) -> {
                        assertTrue("Teenage chapter must occur in ages 13..17", life.ageYears in 13..17)
                        teenChapters += 1
                    }
                }
                val resolved = SimulationEngine.resolveDecision(
                    state = life,
                    choiceId = pending.choices.last().id,
                    seed = 500 + step
                )
                life = resolved.state
                resolved.unlockedKeepsakeId?.let { unlockedIds.add(it) }
            }
        }

        assertEquals(3, childChapters)
        assertEquals(3, teenChapters)
        assertEquals(listOf(expectedChildStoryId), life.completedStories)
        assertEquals(listOf(expectedTeenStoryId), life.completedTeenStories)
        assertEquals(listOf(expectedChildKeepsake, expectedTeenKeepsake), unlockedIds)
        assertTrue(life.inheritedKeepsakes.containsAll(listOf(expectedChildKeepsake, expectedTeenKeepsake)))
        assertNull(life.activeStoryId)
        assertNull(life.activeTeenStoryId)

        // Duplicate global unlock check for teenage keepsake
        val replayStory = TeenageStories.storyById(expectedTeenStoryId)!!
        val replay = SimulationEngine.createNewLife(
            firstName = "Sora",
            lastName = "Mori",
            gender = Gender.FEMALE,
            country = us,
            background = BackgroundTier.MODEST,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.RESILIENT),
            seed = 124
        ).copy(
            ageMonths = 17 * 12,
            activeTeenStoryId = expectedTeenStoryId,
            teenStoryChapter = 2,
            pendingDecision = TeenageStories.toPendingDecision(
                replayStory,
                replayStory.chapters[2]
            )
        )
        val replayResolved = SimulationEngine.resolveDecision(
            state = replay,
            choiceId = replay.pendingDecision!!.choices.first().id,
            knownKeepsakeIds = setOf(expectedTeenKeepsake)
        )
        assertNull("Already owned teen keepsake must not duplicate", replayResolved.unlockedKeepsakeId)
        assertTrue(replayResolved.state.timeline.first().description.contains("already in your Collectibles"))
    }

    @Test
    fun teenageKeepsakeEffectsApplyAcrossSystemsWithoutChangingColGate() {
        val id = SimulationCatalog.countries.first { it.code == "ID" }
        val jp = SimulationCatalog.countries.first { it.code == "JP" }
        val barista = SimulationCatalog.careerTemplates.first { it.id == "barista" }
        val vehicle = AssetItem("veh_1", "Reliable Hatchback", AssetCategory.VEHICLE, 100_000_000.0, -0.08, 10_000_000.0)
        val partner = RelationshipPerson("p1", "Ken", RelationRole.PARTNER, 25 * 12, closeness = 62, generosity = 70)

        val base = SimulationEngine.createNewLife(
            firstName = "Ayu",
            lastName = "Pratama",
            gender = Gender.FEMALE,
            country = id,
            background = BackgroundTier.MIDDLE_CLASS,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.RESILIENT),
            seed = 55
        ).copy(
            ageMonths = 25 * 12,
            money = 1_000_000_000.0,
            stats = RpgStats(health = 70, happiness = 50, smarts = 72, looks = 60, strength = 50, charisma = 50, karma = 50, discipline = 50),
            currentCareer = barista.copy(salaryAnnual = 100_000_000.0, performance = 90, monthsInRole = 12),
            assets = listOf(vehicle),
            relationships = listOf(partner)
        )

        // 1. LUCKY_EXAM_PENCIL: scholarship at Smarts 70+ (vs 80+) and 20% off tuition when below threshold
        val plainUni = SimulationEngine.enrollUniversity(base, "Computer Science", gradSchool = false)
        val pencilUni = SimulationEngine.enrollUniversity(
            base,
            "Computer Science",
            gradSchool = false,
            activeKeepsakes = setOf(MemoryKeepsakeIds.LUCKY_EXAM_PENCIL)
        )
        assertTrue("Without pencil Smarts 72 should pay tuition", plainUni.state.money < base.money)
        assertEquals("With pencil Smarts 72 should earn full scholarship", base.money, pencilUni.state.money, 0.01)

        val lowSmarts = base.copy(stats = base.stats.copy(smarts = 60))
        val plainTuition = base.money - SimulationEngine.enrollUniversity(lowSmarts, "History").state.money
        val pencilTuition = base.money - SimulationEngine.enrollUniversity(
            lowSmarts,
            "History",
            activeKeepsakes = setOf(MemoryKeepsakeIds.LUCKY_EXAM_PENCIL)
        ).state.money
        assertEquals(plainTuition * 0.8, pencilTuition, 100.0)

        // 2. TORN_BOARDING_STUB: 30% cheaper emigration fee (0.35x vs 0.5x), 3x COL wealth gate unchanged, +8 vacation happiness
        val minGatePlain = SimulationEngine.emigrationMinNetWorthInDest(jp)
        assertEquals(SimulationEngine.annualCostOfLiving(jp) * 3.0, minGatePlain, 1.0)
        val feePlain = SimulationEngine.emigrationCostInCurrent(id, jp)
        val feeStub = SimulationEngine.emigrationCostInCurrent(id, jp, setOf(MemoryKeepsakeIds.TORN_BOARDING_STUB))
        assertTrue("Boarding stub must reduce relocation fee", feeStub < feePlain)
        val movedPlain = SimulationEngine.emigrateToCountry(base, jp)
        val movedStub = SimulationEngine.emigrateToCountry(base, jp, setOf(MemoryKeepsakeIds.TORN_BOARDING_STUB))
        assertTrue("Boarding stub must leave more cash after relocation", movedStub.state.money > movedPlain.state.money)
        val vacPlain = SimulationEngine.performActivity(base, ActivityAction.VACATION, seed = 3)
        val vacStub = SimulationEngine.performActivity(base, ActivityAction.VACATION, seed = 3, activeKeepsakes = setOf(MemoryKeepsakeIds.TORN_BOARDING_STUB))
        assertEquals(vacPlain.state.stats.happiness + 8, vacStub.state.stats.happiness)

        // 3. SCRATCHED_CASSETTE: propose at closeness 60 with 100% acceptance, +4 volunteer karma & happiness
        val propPlain = SimulationEngine.interactRelationship(base, "p1", "propose", seed = 7)
        val propCassette = SimulationEngine.interactRelationship(base, "p1", "propose", seed = 7, activeKeepsakes = setOf(MemoryKeepsakeIds.SCRATCHED_CASSETTE))
        assertEquals(RelationRole.PARTNER, propPlain.state.relationships.first { it.id == "p1" }.role)
        assertEquals(RelationRole.SPOUSE, propCassette.state.relationships.first { it.id == "p1" }.role)
        val volPlain = SimulationEngine.performActivity(base, ActivityAction.VOLUNTEER, seed = 7)
        val volCassette = SimulationEngine.performActivity(base, ActivityAction.VOLUNTEER, seed = 7, activeKeepsakes = setOf(MemoryKeepsakeIds.SCRATCHED_CASSETTE))
        assertEquals(volPlain.state.stats.karma + 4, volCassette.state.stats.karma)
        assertEquals(volPlain.state.stats.happiness + 4, volCassette.state.stats.happiness)

        // 4. STAMPED_TIMECARD: +2 annual perf and 7% merit raise (vs 5%), plus 21-month promo check
        val stepPlain = SimulationEngine.advanceStep(base, godMode = true, seed = 42, bypassEvents = true)
        val stepTimecard = SimulationEngine.advanceStep(
            base,
            godMode = true,
            seed = 42,
            bypassEvents = true,
            activeKeepsakes = setOf(MemoryKeepsakeIds.STAMPED_TIMECARD)
        )
        assertEquals(stepPlain.state.currentCareer!!.performance + 2, stepTimecard.state.currentCareer!!.performance)
        assertTrue(stepTimecard.state.currentCareer!!.salaryAnnual > stepPlain.state.currentCareer!!.salaryAnnual)

        // 5. OILED_SOCKET_WRENCH: 25% lower upkeep and slower vehicle depreciation
        val wrenchStep = SimulationEngine.advanceStep(
            base,
            godMode = true,
            seed = 42,
            bypassEvents = true,
            activeKeepsakes = setOf(MemoryKeepsakeIds.OILED_SOCKET_WRENCH)
        )
        assertTrue(wrenchStep.state.assets.first().value > stepPlain.state.assets.first().value)
        assertTrue(wrenchStep.state.money > stepPlain.state.money)

        // 6. FRAYED_SWEATBAND: looks decay after 55 skipped on odd ages
        val age56 = base.copy(ageMonths = 56 * 12) // advances to 57 (odd)
        val looksPlain57 = SimulationEngine.advanceStep(age56, godMode = false, seed = 10, bypassEvents = true).state.stats.looks
        val looksBand57 = SimulationEngine.advanceStep(
            age56,
            godMode = false,
            seed = 10,
            bypassEvents = true,
            activeKeepsakes = setOf(MemoryKeepsakeIds.FRAYED_SWEATBAND)
        ).state.stats.looks
        assertEquals(looksPlain57 + 1, looksBand57)

        // 7. FADED_ARCADE_TOKEN: increases lottery win rate across many seeds
        val plainWins = (1..200).count { seed ->
            SimulationEngine.performActivity(base, ActivityAction.LOTTERY_TICKET, seed = seed).state.money > base.money
        }
        val tokenWins = (1..200).count { seed ->
            SimulationEngine.performActivity(
                base,
                ActivityAction.LOTTERY_TICKET,
                seed = seed,
                activeKeepsakes = setOf(MemoryKeepsakeIds.FADED_ARCADE_TOKEN)
            ).state.money > base.money
        }
        assertTrue("Expected more lottery wins with Faded Arcade Token ($tokenWins vs $plainWins)", tokenWins > plainWins)
    }

    @Test
    fun schoolChoiceApprovalRetryBlockAndPostEnrollmentDropoutRules() {
        val us = SimulationCatalog.countries.first { it.code == "US" }
        var life = SimulationEngine.createNewLife(
            firstName = "Noah",
            lastName = "Chen",
            gender = Gender.MALE,
            country = us,
            background = BackgroundTier.MODEST,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.PRODIGY),
            seed = 10
        ).copy(
            ageMonths = 14 * 12,
            education = EducationLevel.MIDDLE_SCHOOL,
            gpa = 48,
            relationships = listOf(
                RelationshipPerson("m1", "Mei Chen", RelationRole.MOTHER, 40 * 12, closeness = 35, generosity = 30),
                RelationshipPerson("f1", "David Chen", RelationRole.FATHER, 42 * 12, closeness = 35, generosity = 30)
            )
        )

        // Advance to age 15 -> triggers High School selection with Parents' Pick
        life = SimulationEngine.advanceStep(life, godMode = true, seed = 1).state
        assertEquals(EducationLevel.HIGH_SCHOOL, life.pendingSchoolStage)
        val parentsPickId = life.parentsPickSchoolId!!
        val privateHs = EducationSystem.highSchools.first { it.id == "hs_private" }
        val publicHs = EducationSystem.highSchools.first { it.id == "hs_public" }

        // Cannot drop out while still in school selection (no gap year!)
        val blockedDrop = SimulationEngine.dropOutOfSchool(life)
        assertEquals(EducationLevel.MIDDLE_SCHOOL, blockedDrop.state.education)
        assertEquals(EducationLevel.HIGH_SCHOOL, blockedDrop.state.pendingSchoolStage)

        // Approval breakdown responds to GPA, closeness, generosity, scholarship, and cost gap
        val lowChance = EducationSystem.computeApprovalBreakdown(life, privateHs, publicHs, hasScholarship = false)
        val boostedLife = life.copy(
            gpa = 95,
            relationships = life.relationships.map { it.copy(closeness = 95, generosity = 90) }
        )
        val highChance = EducationSystem.computeApprovalBreakdown(boostedLife, privateHs, publicHs, hasScholarship = true)
        assertTrue("Better stats and scholarship must raise approval (${highChance.chancePercent} vs ${lowChance.chancePercent})", highChance.chancePercent > lowChance.chancePercent)
        assertEquals(100, EducationSystem.computeApprovalBreakdown(life, publicHs, publicHs, hasScholarship = false).chancePercent)

        // Force rejection of hs_private and verify it is blocked from re-picking
        val rejected = (0..50).map { s -> SimulationEngine.selectPreCollegeSchool(life, privateHs.id, seed = s).state }
            .firstOrNull { it.rejectedSchoolIds.contains(privateHs.id) }
        assertNotNull("Expected low-approval private pick to fail at least one seed", rejected)
        val retrySame = SimulationEngine.selectPreCollegeSchool(rejected!!, privateHs.id, seed = 0)
        assertEquals(EducationLevel.HIGH_SCHOOL, retrySame.state.pendingSchoolStage)

        // Picking Parents' Pick is guaranteed approved
        val accepted = SimulationEngine.selectPreCollegeSchool(rejected, parentsPickId, seed = 0).state
        assertNull(accepted.pendingSchoolStage)
        assertEquals(EducationLevel.HIGH_SCHOOL, accepted.education)

        // Dropout IS allowed after accepted & enrolled in High School at age 16+
        val at16 = accepted.copy(ageMonths = 16 * 12)
        val dropped = SimulationEngine.dropOutOfSchool(at16).state
        assertEquals(EducationLevel.DROPOUT, dropped.education)
        assertEquals(EducationLevel.HIGH_SCHOOL, dropped.droppedOutFromStage)
    }

    @Test
    fun collegeSelfPayBypassTimedDegreesStudentLoansAndOrphanageLifecycle() {
        val us = SimulationCatalog.countries.first { it.code == "US" }
        val jp = SimulationCatalog.countries.first { it.code == "JP" }
        val barista = SimulationCatalog.careerTemplates.first { it.id == "barista" }

        // Orphan starts with no living parents and mandatory care until age 16
        var orphan = SimulationEngine.createNewLife(
            firstName = "Hana",
            lastName = "Kuro",
            gender = Gender.FEMALE,
            country = us,
            background = BackgroundTier.MODEST,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.RESILIENT),
            raisedAsOrphan = true,
            seed = 21
        )
        assertTrue(orphan.isOrphan)
        assertTrue(orphan.inOrphanage)
        assertTrue(orphan.livingParents.isEmpty())

        // Age 6 -> auto-assigned ward/public elementary with NO pending choice
        orphan = orphan.copy(ageMonths = 5 * 12)
        orphan = SimulationEngine.advanceStep(orphan, godMode = true, seed = 2).state
        assertEquals(EducationLevel.ELEMENTARY, orphan.education)
        assertNull(orphan.pendingSchoolStage)
        assertEquals("Neighborhood Public Elementary", orphan.currentSchoolName)

        // Age 16 -> triggers stay-or-leave decision
        orphan = orphan.copy(ageMonths = 15 * 12, education = EducationLevel.HIGH_SCHOOL, pendingDecision = null)
        orphan = SimulationEngine.advanceStep(orphan, godMode = true, seed = 3).state
        assertEquals(EducationSystem.DECISION_ORPHANAGE_16, orphan.pendingDecision?.id)

        // Choose stay -> optional care until 22
        orphan = SimulationEngine.resolveDecision(orphan, "stay").state
        assertTrue(orphan.inOrphanage)
        assertTrue(orphan.orphanageOptionalCare)

        // Self-pay college bypasses parental consent even for an orphan
        val richOrphan = orphan.copy(ageMonths = 18 * 12, money = 50_000.0, stats = orphan.stats.copy(smarts = 60))
        val selfPaid = SimulationEngine.enrollHigherEducation(
            state = richOrphan,
            campusId = "uni_elite",
            major = "Computer Science",
            gradSchool = false,
            funding = EnrollmentFunding.SELF_PAY
        ).state
        assertEquals(EducationLevel.UNIVERSITY, selfPaid.enrolledProgramLevel)
        assertEquals(48, selfPaid.enrolledMonthsRemaining)
        assertEquals(24_000.0, selfPaid.money, 0.01)

        // Student loan enrollment (4% APR), timed graduation, net worth deduction, and emigration FX conversion
        val loaned = SimulationEngine.enrollHigherEducation(
            state = orphan.copy(ageMonths = 18 * 12, money = 0.0, stats = orphan.stats.copy(smarts = 60)),
            campusId = "uni_national",
            major = "Finance & Economics",
            gradSchool = false,
            funding = EnrollmentFunding.STUDENT_LOAN
        ).state
        assertEquals(12_000.0, loaned.studentLoanBalance, 0.01)
        assertEquals(-12_000.0, loaned.netWorth, 0.01)

        // Advance 4 years -> ages out of orphanage at 22 and graduates University!
        var progressing = loaned
        repeat(4) { step ->
            progressing = SimulationEngine.advanceStep(progressing, godMode = true, seed = 30 + step, bypassEvents = true).state
        }
        assertEquals(22, progressing.ageYears)
        assertFalse("Orphanage care must cap at age 22", progressing.inOrphanage)
        assertTrue(progressing.leftOrphanage)
        assertEquals(EducationLevel.UNIVERSITY, progressing.education)
        assertNull(progressing.enrolledProgramLevel)
        assertTrue(progressing.completedDegrees.any { it.contains("Finance & Economics") })
        assertTrue("Student loan accrues interest", progressing.studentLoanBalance > 12_000.0)

        // Auto-repayment runs when employed and loan converts on emigration
        val working = progressing.copy(currentCareer = barista.copy(salaryAnnual = 40_000.0), money = 20_000.0)
        val afterPay = SimulationEngine.advanceStep(working, godMode = true, seed = 40, bypassEvents = true).state
        assertTrue("Expected auto-repayment to lower loan balance", afterPay.studentLoanBalance < working.studentLoanBalance * 1.04)
        val emigrated = SimulationEngine.emigrateToCountry(afterPay.copy(money = 200_000.0), jp).state
        assertTrue("Loan must convert to JPY on emigration", emigrated.studentLoanBalance > afterPay.studentLoanBalance * 100.0)

        // Grad School preserves undergrad degree in completedDegrees
        val grad = SimulationEngine.enrollHigherEducation(
            state = working.copy(money = 50_000.0, stats = working.stats.copy(smarts = 60)),
            campusId = "grad_state",
            major = "Law & Policy",
            gradSchool = true,
            funding = EnrollmentFunding.SELF_PAY
        ).state
        var gradDone = grad
        repeat(2) { step ->
            gradDone = SimulationEngine.advanceStep(gradDone, godMode = true, seed = 60 + step, bypassEvents = true).state
        }
        assertEquals(EducationLevel.GRAD_SCHOOL, gradDone.education)
        assertEquals(2, gradDone.completedDegrees.size)

        // Early manual exit from optional orphanage care (ages 16..21)
        val earlyOut = SimulationEngine.leaveOrphanageEarly(orphan).state
        assertFalse(earlyOut.inOrphanage)
        assertTrue(earlyOut.leftOrphanage)

        // Losing both parents between ages 16 and 21 offers optional orphanage entry
        val teenWithParents = SimulationEngine.createNewLife(
            firstName = "Sam",
            lastName = "Lee",
            gender = Gender.MALE,
            country = us,
            background = BackgroundTier.MIDDLE_CLASS,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.LUCKY),
            seed = 90
        ).copy(
            ageMonths = 17 * 12,
            relationships = listOf(
                RelationshipPerson("m2", "Ana Lee", RelationRole.MOTHER, 90 * 12, 80, 60, isAlive = false),
                RelationshipPerson("f2", "Ben Lee", RelationRole.FATHER, 90 * 12, 80, 60, isAlive = false)
            )
        )
        val lateOrphanStep = SimulationEngine.advanceStep(teenWithParents, godMode = true, seed = 91).state
        assertEquals(EducationSystem.DECISION_ORPHANAGE_LATE, lateOrphanStep.pendingDecision?.id)
    }

    @Test
    fun generalEventsCatalogHasExactly100UniqueAgeAccurateEntries() {
        val all = GeneralEvents.all
        assertEquals("Expected exactly 100 general events", 100, all.size)
        assertEquals("All general event IDs must be unique", 100, all.map { it.id }.distinct().size)

        all.forEach { ev ->
            assertTrue("minAgeYears <= maxAgeYears for ${ev.id}", ev.minAgeYears <= ev.maxAgeYears)
            assertTrue("Event ${ev.id} must have at least 2 choices", ev.choices.size >= 2)
            assertTrue("Event ${ev.id} must have non-blank title/prompt", ev.title.isNotBlank() && ev.prompt.isNotBlank())
            assertFalse("No em dash in title/prompt for ${ev.id}", ev.title.contains('—') || ev.prompt.contains('—'))
            ev.choices.forEach { ch ->
                assertFalse(
                    "No em dash in choice copy for ${ev.id}.${ch.id}",
                    ch.label.contains('—') || ch.hint.contains('—') || ch.effect.outcomeText.contains('—')
                )
            }
        }

        // Infant/toddler events (max age <= 3) must be strictly non-financial, non-career, non-school
        val infantEvents = all.filter { it.maxAgeYears <= 3 }
        assertTrue("Expected at least 12 infant/toddler events", infantEvents.size >= 12)
        infantEvents.forEach { ev ->
            assertFalse("${ev.id} cannot require career", ev.requiresCareer)
            assertTrue("${ev.id} cannot target career fields", ev.careerFields.isEmpty())
            assertFalse("${ev.id} cannot require school", ev.requiresSchool)
            ev.choices.forEach { ch ->
                assertEquals("${ev.id}.${ch.id} must have zero cashUsd", 0.0, ch.effect.cashUsd, 0.0)
                assertEquals("${ev.id}.${ch.id} must have zero salaryCashUsd", 0.0, ch.effect.salaryCashUsd, 0.0)
            }
        }

        // Rolling infant/toddler ages 0..3 across many seeds never yields adult/school/wallet events
        val forbiddenIds = setOf("stranger_wallet", "work_dilemma", "viral_collab", "school_contest")
        for (age in 0..3) {
            for (seed in 1..40) {
                val rolled = GeneralEvents.pickGeneralEvents(
                    years = age,
                    careerField = null,
                    inSchool = false,
                    inPrison = false,
                    recentIds = emptyList(),
                    count = 4,
                    r = kotlin.random.Random(seed + age * 100)
                )
                rolled.forEach { ev ->
                    assertFalse("Age $age rolled forbidden event ${ev.id}", forbiddenIds.contains(ev.id))
                    assertTrue("Age $age rolled out-of-range event ${ev.id}", age in ev.minAgeYears..ev.maxAgeYears)
                    ev.choices.forEach { ch ->
                        assertEquals(0.0, ch.effect.cashUsd, 0.0)
                        assertEquals(0.0, ch.effect.salaryCashUsd, 0.0)
                    }
                }
            }
        }

        // Career-field-specific events only appear when employed in a matching field
        val techPool = GeneralEvents.eligibleEventsFor(30, "Technology", false, false, emptySet()).map { it.id }.toSet()
        val medPool = GeneralEvents.eligibleEventsFor(30, "Medicine", false, false, emptySet()).map { it.id }.toSet()
        val unemployedPool = GeneralEvents.eligibleEventsFor(30, null, false, false, emptySet()).map { it.id }.toSet()
        assertTrue(techPool.contains("car_tech_outage"))
        assertFalse(medPool.contains("car_tech_outage"))
        assertFalse(unemployedPool.contains("car_tech_outage"))
        assertTrue(medPool.contains("car_med_shift"))
        assertFalse(techPool.contains("car_med_shift"))
    }

    @Test
    fun generalEventQuotaHoldsAcrossModesAndExcludesStoriesWithFifoQueue() {
        val us = SimulationCatalog.countries.first { it.code == "US" }

        // Helper to drain FIFO queue cleanly
        fun drainAll(start: LifeState): Pair<LifeState, List<String>> {
            var cur = start
            val resolvedIds = mutableListOf<String>()
            while (cur.pendingDecision != null) {
                val active = cur.pendingDecision ?: break
                resolvedIds.add(active.id)
                cur = SimulationEngine.resolveDecision(cur, active.choices.first().id, seed = resolvedIds.size).state
            }
            assertTrue(cur.pendingDecisionQueue.isEmpty())
            return cur to resolvedIds
        }

        // 1. Annum mode: 1 step yields <= 4 general events logged in rolling 12 months
        var annumLife = SimulationEngine.createNewLife(
            firstName = "Aria",
            lastName = "Moss",
            gender = Gender.FEMALE,
            country = us,
            background = BackgroundTier.MIDDLE_CLASS,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.LUCKY),
            seed = 101
        ).copy(ageMonths = 25 * 12)
        annumLife = SimulationEngine.advanceStep(annumLife, godMode = true, seed = 101).state
        assertTrue("Annum general quota <= 4", annumLife.generalDecisionMonthsLog.size <= 4)
        val (afterAnnum, annumIds) = drainAll(annumLife)
        assertTrue("Annum turn resolved 3..4 general events", annumIds.size in 3..4)
        assertEquals(annumIds.size, afterAnnum.generalDecisionMonthsLog.size)

        // 2. Semester mode: 2 steps in 12 months stay strictly <= 4 general events
        var semLife = SimulationEngine.createNewLife(
            firstName = "Leo",
            lastName = "Vance",
            gender = Gender.MALE,
            country = us,
            background = BackgroundTier.MIDDLE_CLASS,
            timeStepMode = TimeStepMode.SEMESTER,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.PRODIGY),
            seed = 202
        ).copy(ageMonths = 25 * 12)
        var semTotal = 0
        repeat(2) { i ->
            semLife = SimulationEngine.advanceStep(semLife, godMode = true, seed = 210 + i).state
            val (drained, ids) = drainAll(semLife)
            semTotal += ids.size
            semLife = drained
            assertTrue("Semester rolling log <= 4", semLife.generalDecisionMonthsLog.size <= 4)
        }
        assertTrue("Semester year stays <= 4 general events (got $semTotal)", semTotal <= 4)

        // 3. Monthly mode: 12 steps in 12 months stay strictly <= 4 general events
        var monLife = SimulationEngine.createNewLife(
            firstName = "Maya",
            lastName = "Lin",
            gender = Gender.FEMALE,
            country = us,
            background = BackgroundTier.MIDDLE_CLASS,
            timeStepMode = TimeStepMode.MONTHLY,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.RESILIENT),
            seed = 303
        ).copy(ageMonths = 25 * 12)
        var monTotal = 0
        repeat(12) { i ->
            monLife = SimulationEngine.advanceStep(monLife, godMode = true, seed = 310 + i).state
            val (drained, ids) = drainAll(monLife)
            monTotal += ids.size
            monLife = drained
            assertTrue("Monthly rolling log <= 4 at step $i", monLife.generalDecisionMonthsLog.size <= 4)
        }
        assertTrue("Monthly year stays <= 4 general events (got $monTotal)", monTotal <= 4)

        // 4. Story events stay OUTSIDE the 4-per-12-month general quota (can yield 5 total in one year)
        val storyYearSeed = (1..20).firstOrNull { s ->
            val testLife = SimulationEngine.createNewLife(
                firstName = "Kai",
                lastName = "Tan",
                gender = Gender.MALE,
                country = us,
                background = BackgroundTier.MIDDLE_CLASS,
                timeStepMode = TimeStepMode.ANNUM,
                avatar = AvatarConfig(),
                traits = listOf(LifeTrait.PRODIGY),
                seed = s
            ).copy(ageMonths = 4 * 12, activeStoryId = ChildhoodStories.all.first().id, storyChapter = 0)
            val stepped = SimulationEngine.advanceStep(testLife, godMode = true, seed = s).state
            val totalQueued = (if (stepped.pendingDecision != null) 1 else 0) + stepped.pendingDecisionQueue.size
            totalQueued == 5 && stepped.generalDecisionMonthsLog.size == 4
        }
        assertNotNull("Expected a childhood story chapter + 4 general events (= 5 queued, quota log == 4)", storyYearSeed)

        val storyLife = SimulationEngine.createNewLife(
            firstName = "Kai",
            lastName = "Tan",
            gender = Gender.MALE,
            country = us,
            background = BackgroundTier.MIDDLE_CLASS,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.PRODIGY),
            seed = storyYearSeed!!
        ).copy(ageMonths = 4 * 12, activeStoryId = ChildhoodStories.all.first().id, storyChapter = 0)
        val steppedStory = SimulationEngine.advanceStep(storyLife, godMode = true, seed = storyYearSeed).state
        assertTrue(ChildhoodStories.isDecisionId(steppedStory.pendingDecision!!.id))
        assertEquals(4, steppedStory.pendingDecisionQueue.size)
        assertEquals(4, steppedStory.generalDecisionMonthsLog.size)

        val (_, storyOrder) = drainAll(steppedStory)
        assertEquals(5, storyOrder.size)
        assertTrue("Story resolves first in FIFO order", ChildhoodStories.isDecisionId(storyOrder.first()))
        assertTrue("Remaining 4 are general events", storyOrder.drop(1).all { GeneralEvents.isDecisionId(it) })

        // 5. bypassEvents clears both pendingDecision and pendingDecisionQueue
        val bypassed = SimulationEngine.advanceStep(
            steppedStory.copy(pendingDecision = null, pendingDecisionQueue = emptyList()),
            godMode = true,
            seed = 999,
            bypassEvents = true
        ).state
        assertNull(bypassed.pendingDecision)
        assertTrue(bypassed.pendingDecisionQueue.isEmpty())
    }

    @Test
    fun generalEventsApplyEffectsAndKeepsakeBonuses() {
        val us = SimulationCatalog.countries.first { it.code == "US" }
        val base = SimulationEngine.createNewLife(
            firstName = "Eva",
            lastName = "Hart",
            gender = Gender.FEMALE,
            country = us,
            background = BackgroundTier.MIDDLE_CLASS,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.PRODIGY),
            seed = 404
        ).copy(
            ageMonths = 25 * 12,
            stats = RpgStats(60, 60, 60, 60, 60, 60, 50, 60),
            relationships = listOf(
                RelationshipPerson("r1", "Mina", RelationRole.FRIEND, 25 * 12, closeness = 50, generosity = 50)
            )
        )

        val smartsEv = GeneralEvents.all.first { ev -> ev.choices.any { it.effect.smarts > 0 } }
        val smartsCh = smartsEv.choices.first { it.effect.smarts > 0 }
        val plainSmarts = GeneralEvents.resolveChoice(base, "${GeneralEvents.DECISION_PREFIX}${smartsEv.id}", smartsCh.id, emptySet())!!
        val radioSmarts = GeneralEvents.resolveChoice(base, "${GeneralEvents.DECISION_PREFIX}${smartsEv.id}", smartsCh.id, setOf(MemoryKeepsakeIds.BRASS_CRYSTAL_RADIO))!!
        assertEquals(plainSmarts.stats.smarts + 1, radioSmarts.stats.smarts)

        val fameEv = GeneralEvents.all.first { ev -> ev.choices.any { it.effect.fame > 0 } }
        val fameCh = fameEv.choices.first { it.effect.fame > 0 }
        val plainFame = GeneralEvents.resolveChoice(base, "${GeneralEvents.DECISION_PREFIX}${fameEv.id}", fameCh.id, emptySet())!!
        val ticketFame = GeneralEvents.resolveChoice(base, "${GeneralEvents.DECISION_PREFIX}${fameEv.id}", fameCh.id, setOf(MemoryKeepsakeIds.CHIPPED_STAGE_TICKET))!!
        assertEquals(plainFame.fame + 2, ticketFame.fame)

        val relEv = GeneralEvents.all.first { ev -> ev.choices.any { it.effect.relationshipDelta > 0 } }
        val relCh = relEv.choices.first { it.effect.relationshipDelta > 0 }
        val plainRel = GeneralEvents.resolveChoice(base, "${GeneralEvents.DECISION_PREFIX}${relEv.id}", relCh.id, emptySet())!!
        val bellRel = GeneralEvents.resolveChoice(base, "${GeneralEvents.DECISION_PREFIX}${relEv.id}", relCh.id, setOf(MemoryKeepsakeIds.WOVEN_COLLAR_BELL))!!
        assertEquals(plainRel.relationships.first().closeness + 2, bellRel.relationships.first().closeness)
    }

    @Test
    fun marketUniverseHas38InstrumentsAndEnforcesOrphanAndCustodialRules() {
        val us = SimulationCatalog.countries.first { it.code == "US" }
        val nonOrphanTeen = SimulationEngine.createNewLife(
            firstName = "Lina",
            lastName = "Park",
            gender = Gender.FEMALE,
            country = us,
            background = BackgroundTier.AFFLUENT,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.PRODIGY),
            seed = 701
        ).copy(ageMonths = 13 * 12, money = 50_000.0)

        assertEquals(38, nonOrphanTeen.market.instruments.size)
        assertEquals(8, nonOrphanTeen.market.instruments.count { it.assetClass == MarketAssetClass.BLUE_CHIP })
        assertEquals(6, nonOrphanTeen.market.instruments.count { it.assetClass == MarketAssetClass.PENNY_STOCK })
        assertEquals(6, nonOrphanTeen.market.instruments.count { it.assetClass == MarketAssetClass.ETF_FUND })
        assertEquals(6, nonOrphanTeen.market.instruments.count { it.assetClass == MarketAssetClass.BOND })
        assertEquals(8, nonOrphanTeen.market.instruments.count { it.assetClass == MarketAssetClass.CRYPTO })
        assertEquals(4, nonOrphanTeen.market.instruments.count { it.assetClass == MarketAssetClass.COMMODITY })

        // Non-orphan at age 13 needs parental approval
        assertEquals(TradingAccessStatus.NEEDS_PARENTAL_APPROVAL, MarketEngine.accessStatus(nonOrphanTeen))
        assertFalse(MarketEngine.canTradeClass(nonOrphanTeen, MarketAssetClass.BLUE_CHIP))

        // Force approval -> safe classes allowed, Crypto/Penny/Commodities locked until 18
        val approved = (0..50).map { s -> MarketEngine.requestCustodialApproval(nonOrphanTeen, seed = s).state }
            .firstOrNull { it.market.custodialApproved }
        assertNotNull("Expected custodial approval on at least one seed", approved)
        assertEquals(TradingAccessStatus.CUSTODIAL_APPROVED, MarketEngine.accessStatus(approved!!))
        assertTrue(MarketEngine.canTradeClass(approved, MarketAssetClass.BOND))
        assertTrue(MarketEngine.canTradeClass(approved, MarketAssetClass.ETF_FUND))
        assertTrue(MarketEngine.canTradeClass(approved, MarketAssetClass.BLUE_CHIP))
        assertFalse(MarketEngine.canTradeClass(approved, MarketAssetClass.CRYPTO))
        assertFalse(MarketEngine.canTradeClass(approved, MarketAssetClass.PENNY_STOCK))
        assertFalse(MarketEngine.canTradeClass(approved, MarketAssetClass.COMMODITY))

        // Orphan age 13..17 has NO custodial option at all
        val orphanTeen = SimulationEngine.createNewLife(
            firstName = "Ren",
            lastName = "Sato",
            gender = Gender.MALE,
            country = us,
            background = BackgroundTier.MODEST,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.RESILIENT),
            raisedAsOrphan = true,
            seed = 702
        ).copy(ageMonths = 15 * 12, money = 20_000.0)
        assertEquals(TradingAccessStatus.ORPHAN_LOCKED_UNTIL_18, MarketEngine.accessStatus(orphanTeen))
        val orphanReq = MarketEngine.requestCustodialApproval(orphanTeen, seed = 1).state
        assertFalse(orphanReq.market.custodialApproved)
        assertFalse(MarketEngine.canTradeClass(orphanReq, MarketAssetClass.BOND))
        assertFalse(MarketEngine.canTradeClass(orphanReq, MarketAssetClass.BLUE_CHIP))

        // Age 18 unlocks full market even for orphans
        val orphanAdult = orphanTeen.copy(ageMonths = 18 * 12)
        assertEquals(TradingAccessStatus.FULL_ACCESS, MarketEngine.accessStatus(orphanAdult))
        assertTrue(MarketEngine.canTradeClass(orphanAdult, MarketAssetClass.CRYPTO))
    }

    @Test
    fun marketOrdersTaxHarvestingBondMaturityMigrationAndEmigrationFxWork() {
        val us = SimulationCatalog.countries.first { it.code == "US" }
        val jp = SimulationCatalog.countries.first { it.code == "JP" }
        var life = SimulationEngine.createNewLife(
            firstName = "Elena",
            lastName = "Voss",
            gender = Gender.FEMALE,
            country = us,
            background = BackgroundTier.AFFLUENT,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.LUCKY),
            seed = 808
        ).copy(ageMonths = 25 * 12, money = 250_000.0)

        // Red Pencil Ledger lowers commission rate
        val plainFee = MarketEngine.commissionRate(life, emptySet())
        val ledgerFee = MarketEngine.commissionRate(life, setOf(MemoryKeepsakeIds.RED_PENCIL_LEDGER))
        assertTrue("Expected ledger fee discount ($ledgerFee < $plainFee)", ledgerFee < plainFee)

        // Buy & sell with short-term capital gain (taxed) vs long-term gain (half tax rate)
        val bought = MarketEngine.buyMarket(life, "bc_kuro", 10_000.0).state
        val pos = bought.market.positionFor("bc_kuro")!!
        val doubledInst = bought.market.instruments.map { if (it.id == "bc_kuro") it.copy(priceJpy = it.priceJpy * 2.0) else it }
        val stSold = MarketEngine.sellMarket(
            bought.copy(market = bought.market.copy(instruments = doubledInst)),
            "bc_kuro",
            pos.units
        ).state
        val ltSold = MarketEngine.sellMarket(
            bought.copy(ageMonths = bought.ageMonths + 14, market = bought.market.copy(instruments = doubledInst)),
            "bc_kuro",
            pos.units
        ).state
        assertTrue("Long-term gain tax should be lower than short-term gain tax", ltSold.market.stats.taxesPaidJpy < stSold.market.stats.taxesPaidJpy)

        // Legacy AssetCategory.INVESTMENT migrates seamlessly into live positions without value loss
        val legacyInv = AssetItem("inv_etf_old", "Global Equity Index ETF", AssetCategory.INVESTMENT, 12_000.0, 0.08, 0.0)
        val preMigration = life.copy(assets = listOf(legacyInv), market = life.market.copy(positions = emptyList()))
        val migrated = MarketEngine.ensureInitialized(preMigration, seed = 10)
        assertTrue(migrated.assets.isEmpty())
        assertEquals(1, migrated.market.positions.size)
        assertEquals(12_000.0, migrated.marketPortfolioValueLocal, 1.0)

        // Emigration keeps JPY market portfolio value invariant
        val preEmigrateJpy = bought.market.totalValueJpy()
        val relocated = SimulationEngine.emigrateToCountry(bought.copy(money = 250_000.0), jp).state
        assertEquals(preEmigrateJpy, relocated.market.totalValueJpy(), 0.01)

        // Bond maturity returns principal once and removes position
        val bondBuy = MarketEngine.buyMarket(life, "bnd_tshort", 5_000.0).state
        val matured = MarketEngine.tick(
            state = bondBuy,
            newAgeMonths = bondBuy.ageMonths + 24,
            stepMonths = 12,
            ageLabel = "Year 27",
            bypassEvents = true,
            activeKeepsakes = emptySet(),
            r = kotlin.random.Random(12)
        )
        assertNull("2Y bond should mature and close", matured.market.positionFor("bnd_tshort"))
        assertTrue(matured.moneyLocal > bondBuy.money)

        // Limit Buy & DCA execute safely on tick
        val kuroPxLocal = SimulationEngine.fromJpy(life.market.instrumentById("bc_kuro")!!.priceJpy, us)
        val ordered = MarketEngine.placeOrder(life, "bc_kuro", MarketOrderType.LIMIT_BUY, kuroPxLocal * 5.0, 2_000.0).state
        val withDca = MarketEngine.setDcaPlan(ordered, "etf_world", 1_200.0).state
        val afterTick = SimulationEngine.advanceStep(withDca, godMode = true, seed = 99, bypassEvents = true).state
        assertNotNull("Limit buy should fill", afterTick.market.positionFor("bc_kuro"))
        assertNotNull("DCA should buy ETF", afterTick.market.positionFor("etf_world"))
        assertTrue("Pending limit buy should be removed after fill", afterTick.market.pendingOrders.isEmpty())

        // Advisor hiring works when meeting net worth floor
        val withAdvisor = MarketEngine.hireAdvisor(life, AdvisorTier.BOUTIQUE, seed = 7).state
        assertNotNull(withAdvisor.market.advisor)
        assertEquals(AdvisorTier.BOUTIQUE, withAdvisor.market.advisor!!.tier)
    }

    @Test
    fun marketRewindAndBuyReplaysExactSamePricesBitLifeStyle() {
        val us = SimulationCatalog.countries.first { it.code == "US" }
        val snapshot = SimulationEngine.createNewLife(
            firstName = "Ken",
            lastName = "Mori",
            gender = Gender.MALE,
            country = us,
            background = BackgroundTier.AFFLUENT,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.PRODIGY),
            seed = 909
        ).copy(ageMonths = 25 * 12, money = 250_000.0)

        // First timeline run with seed 111
        val run1 = SimulationEngine.advanceStep(snapshot, godMode = true, seed = 111, bypassEvents = true).state

        // Simulate Time Machine rewind: buy a blue-chip stock and a crypto coin, then advance with a completely different seed 999
        val boughtStock = MarketEngine.buyMarket(snapshot, "bc_kuro", 15_000.0).state
        val cryptoId = boughtStock.market.instruments.first { it.assetClass == MarketAssetClass.CRYPTO }.id
        val boughtBoth = MarketEngine.buyMarket(boughtStock, cryptoId, 5_000.0).state
        val run2 = SimulationEngine.advanceStep(boughtBoth, godMode = true, seed = 999, bypassEvents = true).state

        assertEquals(run1.market.regime, run2.market.regime)
        assertEquals(run1.market.interestRatePct, run2.market.interestRatePct, 0.0)
        assertEquals(run1.market.inflationPct, run2.market.inflationPct, 0.0)
        assertEquals(run1.market.instruments.size, run2.market.instruments.size)
        run1.market.instruments.zip(run2.market.instruments).forEach { (i1, i2) ->
            assertEquals("Symbol mismatch", i1.symbol, i2.symbol)
            assertEquals("Price mismatch for ${i1.symbol}", i1.priceJpy, i2.priceJpy, 0.0)
            assertEquals("Delisted mismatch for ${i1.symbol}", i1.isDelisted, i2.isDelisted)
        }
        assertNotNull("Player should keep purchased stock", run2.market.positionFor("bc_kuro"))
        assertNotNull("Player should keep purchased crypto", run2.market.positionFor(cryptoId))
    }

    @Test
    fun extendedMoneyTiersAndFiveDecimalTradePrecisionWork() {
        // 10 short-word tiers above Trillion
        assertEquals("$1.50Quad", SimulationEngine.formatMoney(1.5e15, "$"))
        assertEquals("$2.34Quin", SimulationEngine.formatMoney(2.34e18, "$"))
        assertEquals("$3.45Sext", SimulationEngine.formatMoney(3.45e21, "$"))
        assertEquals("$4.56Sept", SimulationEngine.formatMoney(4.56e24, "$"))
        assertEquals("$5.67Oct", SimulationEngine.formatMoney(5.67e27, "$"))
        assertEquals("$6.78Non", SimulationEngine.formatMoney(6.78e30, "$"))
        assertEquals("$7.89Dec", SimulationEngine.formatMoney(7.89e33, "$"))
        assertEquals("$8.90Undec", SimulationEngine.formatMoney(8.90e36, "$"))
        assertEquals("$9.12Duodec", SimulationEngine.formatMoney(9.12e39, "$"))
        assertEquals("$1.23Tredec", SimulationEngine.formatMoney(1.23e42, "$"))

        // Negative values, rounding rollover, scientific fallback, and non-finite guards
        assertEquals("-$4.20Quad", SimulationEngine.formatMoney(-4.2e15, "$"))
        assertEquals("$1.00Quad", SimulationEngine.formatMoney(999_999_999_999_999.0, "$"))
        assertEquals("$1.00e+45", SimulationEngine.formatMoney(1.0e45, "$"))
        assertEquals("$0", SimulationEngine.formatMoney(Double.NaN, "$"))
        assertEquals("$∞", SimulationEngine.formatMoney(Double.POSITIVE_INFINITY, "$"))
        assertEquals("-$∞", SimulationEngine.formatMoney(Double.NEGATIVE_INFINITY, "$"))

        // 5-decimal trade pricing below 1M and Option 2 compacting at 1M+
        assertEquals("$0.01234", SimulationEngine.formatTradeMoney(0.01234, "$"))
        assertEquals("$142.50891", SimulationEngine.formatTradeMoney(142.50891, "$"))
        assertEquals("$12,345.67890", SimulationEngine.formatTradeMoney(12_345.6789, "$"))
        assertEquals("-$0.00045", SimulationEngine.formatTradeMoney(-0.00045, "$"))
        assertEquals("$2.50Quad", SimulationEngine.formatTradeMoney(2.5e15, "$"))
        assertEquals("$0.00000", SimulationEngine.formatTradeMoney(Double.NaN, "$"))
        assertEquals("$0.00000", SimulationEngine.formatTradeMoney(-0.0, "$"))

        // 5-decimal unit formatting across all magnitudes
        assertEquals("125.50000", MarketEngine.formatUnits(125.5))
        assertEquals("12.34568", MarketEngine.formatUnits(12.345678))
        assertEquals("0.00123", MarketEngine.formatUnits(0.001234))
        assertEquals("0.00000", MarketEngine.formatUnits(Double.NaN))
        assertEquals("∞", MarketEngine.formatUnits(Double.POSITIVE_INFINITY))

        // Input sanitization: max 1 dot and max 5 decimal digits
        assertEquals("12.34567", MarketEngine.sanitizeDecimalInput("12.3.456789", 5))
        assertEquals(".12345", MarketEngine.sanitizeDecimalInput(".1234567", 5))
        assertEquals("4500", MarketEngine.sanitizeDecimalInput("$4,500abc", 5))
    }

    @Test
    fun tradeStepperConversionAndCashStepsWork() {
        val us = SimulationCatalog.countries.first { it.code == "US" }
        val jp = SimulationCatalog.countries.first { it.code == "JP" }
        val id = SimulationCatalog.countries.first { it.code == "ID" }
        val priceJpy = SimulationEngine.toJpy(10.0, us)
        val feeRate = 0.0025

        // Buy round-trip with fee deducted inside gross cash
        val cash = 1_000.0
        val maxU = MarketEngine.maxBuyUnits(cash, priceJpy, feeRate, us)
        val backToCash = MarketEngine.cashForBuyUnits(maxU, priceJpy, feeRate, us)
        assertEquals(cash, backToCash, 0.001)
        assertEquals(maxU, MarketEngine.unitsForBuyCash(cash, priceJpy, feeRate, us), 1e-6)

        // Sell round-trip
        val grossSell = MarketEngine.sellGrossCashForUnits(12.5, priceJpy, us)
        assertEquals(125.0, grossSell, 0.001)
        assertEquals(12.5, MarketEngine.unitsForSellCash(grossSell, priceJpy, us), 1e-6)
        assertEquals(125.0 * (1.0 - feeRate), MarketEngine.sellNetCashForUnits(12.5, priceJpy, feeRate, us), 0.001)

        // Safe guards for zero/negative/non-finite/100% fee
        assertEquals(0.0, MarketEngine.maxBuyUnits(-50.0, priceJpy, feeRate, us), 0.0)
        assertEquals(0.0, MarketEngine.maxBuyUnits(Double.NaN, priceJpy, feeRate, us), 0.0)
        assertEquals(0.0, MarketEngine.maxBuyUnits(100.0, 0.0, feeRate, us), 0.0)
        assertEquals(0.0, MarketEngine.maxBuyUnits(100.0, priceJpy, 1.0, us), 0.0)
        assertEquals(0.0, MarketEngine.unitsForSellCash(100.0, 0.0, us), 0.0)

        // FX-scaled cash step labels across USD, JPY, and IDR
        val usSteps = MarketEngine.cashStepsForCountry(us)
        val jpSteps = MarketEngine.cashStepsForCountry(jp)
        val idSteps = MarketEngine.cashStepsForCountry(id)
        assertEquals(4, usSteps.size)
        assertEquals("±100", usSteps.first().second)
        assertTrue("JPY cash steps should scale up past USD", jpSteps.first().first > usSteps.first().first)
        assertTrue("IDR cash steps should scale up past JPY", idSteps.first().first > jpSteps.first().first)
    }

    @Test
    fun careerCatalogHas12TracksStrictMajorGatingAndMultiDegreeSupport() {
        assertEquals(11, CareerCatalog.majors.size)
        assertEquals(12, CareerCatalog.allFields.size)
        assertEquals(48, CareerCatalog.fullTimeRoles.size)
        assertEquals(8, CareerCatalog.partTimeTemplates.size)
        assertEquals(6, CareerCatalog.freelanceGigs.size)
        CareerCatalog.allFields.forEach { field ->
            assertEquals("Field $field must have 4 tiers", 4, CareerCatalog.ladderForField(field).size)
        }

        val us = SimulationCatalog.countries.first { it.code == "US" }
        var life = SimulationEngine.createNewLife(
            firstName = "Nadia",
            lastName = "Chen",
            gender = Gender.FEMALE,
            country = us,
            background = BackgroundTier.AFFLUENT,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.PRODIGY),
            seed = 910
        ).copy(
            ageMonths = 22 * 12,
            money = 500_000.0,
            education = EducationLevel.GRAD_SCHOOL,
            universityMajor = "Computer Science",
            completedDegrees = listOf("Computer Science (National University)"),
            stats = RpgStats(90, 90, 90, 90, 80, 80, 60, 80)
        )

        val techEntry = CareerCatalog.fullTimeRoles.first { it.id == "tech_1" }
        val finEntry = CareerCatalog.fullTimeRoles.first { it.id == "fin_1" }
        assertTrue(CareerEngine.checkEligibility(life, techEntry, unlockAll = false).isEligible)
        assertFalse(CareerEngine.checkEligibility(life, finEntry, unlockAll = false).isEligible)

        // Return for a 2nd Bachelor's in Finance & Economics -> 24 mo transfer credits & no downgrade from GRAD_SCHOOL
        val enrolled = SimulationEngine.enrollHigherEducation(
            state = life,
            campusId = "uni_national",
            major = "Finance & Economics",
            gradSchool = false,
            funding = EnrollmentFunding.SELF_PAY
        ).state
        assertEquals(24, enrolled.enrolledMonthsRemaining)

        life = enrolled
        repeat(2) {
            life = SimulationEngine.advanceStep(life, godMode = true, seed = 920 + it, bypassEvents = true).state
        }
        assertEquals(EducationLevel.GRAD_SCHOOL, life.education)
        assertTrue(CareerEngine.earnedMajors(life).contains("Computer Science"))
        assertTrue(CareerEngine.earnedMajors(life).contains("Finance & Economics"))
        assertTrue(CareerEngine.checkEligibility(life, techEntry, unlockAll = false).isEligible)
        assertTrue(CareerEngine.checkEligibility(life, finEntry, unlockAll = false).isEligible)
    }

    @Test
    fun rotatingJobMarketIsDeterministicAndInterviewOfferLoopWorks() {
        val us = SimulationCatalog.countries.first { it.code == "US" }
        val base = SimulationEngine.createNewLife(
            firstName = "Omar",
            lastName = "Reyes",
            gender = Gender.MALE,
            country = us,
            background = BackgroundTier.MIDDLE_CLASS,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.LUCKY),
            seed = 930
        ).copy(
            ageMonths = 24 * 12,
            money = 50_000.0,
            education = EducationLevel.UNIVERSITY,
            universityMajor = "Computer Science",
            completedDegrees = listOf("Computer Science (National University)"),
            stats = RpgStats(85, 85, 85, 80, 75, 75, 60, 75)
        )

        val ftA = CareerEngine.rotatingFullTimeListings(base)
        val ftB = CareerEngine.rotatingFullTimeListings(base)
        val ptA = CareerEngine.rotatingPartTimeListings(base)
        val ptB = CareerEngine.rotatingPartTimeListings(base)
        assertEquals(ftA.map { it.id to it.employerName }, ftB.map { it.id to it.employerName })
        assertEquals(ptA.map { it.id }, ptB.map { it.id })
        assertEquals(6, ptA.size)

        val posting = ftA.first { it.isEligible && it.role.field == "Technology" }
        val interviewed = CareerEngine.startApplication(base, posting, unlockAll = false, seed = 11).state
        assertEquals("INTERVIEW", interviewed.pendingJobOffer?.stage)

        val bestIdx = interviewed.pendingJobOffer!!.choices.indices.maxBy { interviewed.pendingJobOffer!!.choices[it].scoreDelta }
        val offered = CareerEngine.answerInterview(interviewed, bestIdx, seed = 12).state
        assertEquals("OFFER", offered.pendingJobOffer?.stage)

        val negotiated = (0..40).map { s -> CareerEngine.negotiateOffer(offered, seed = s).state }
            .firstOrNull { (it.pendingJobOffer?.offeredSalaryLocal ?: 0.0) > offered.pendingJobOffer!!.offeredSalaryLocal }
        assertNotNull("Expected successful +10% negotiation on at least one seed", negotiated)

        val hired = CareerEngine.acceptOffer(negotiated!!, seed = 15).state
        assertNull(hired.pendingJobOffer)
        assertNotNull(hired.currentCareer)
        assertEquals(3, hired.coworkers.size)
        assertEquals(posting.role.title, hired.highestCareerTitle)
        assertEquals(posting.role.tier, hired.highestCareerTier)

        // Switching to a lower role via legacy applyForCareer must NOT overwrite highestCareerTitle
        val barista = CareerCatalog.fullTimeRoles.first { it.id == "barista" }
        val downgraded = SimulationEngine.applyForCareer(hired, barista, unlockAll = false).state
        assertEquals("barista", downgraded.currentCareer?.id)
        assertEquals(posting.role.title, downgraded.highestCareerTitle)
    }

    @Test
    fun activeCareerActionsPartTimeFreelanceCapBurnoutAndRetirementWork() {
        val us = SimulationCatalog.countries.first { it.code == "US" }
        var life = SimulationEngine.createNewLife(
            firstName = "Tara",
            lastName = "Kim",
            gender = Gender.FEMALE,
            country = us,
            background = BackgroundTier.MIDDLE_CLASS,
            timeStepMode = TimeStepMode.ANNUM,
            avatar = AvatarConfig(),
            traits = listOf(LifeTrait.WORKAHOLIC),
            seed = 940
        ).copy(
            ageMonths = 60 * 12,
            money = 100_000.0,
            education = EducationLevel.UNIVERSITY,
            universityMajor = "Computer Science",
            completedDegrees = listOf("Computer Science (National University)"),
            stats = RpgStats(85, 85, 85, 80, 75, 75, 60, 75)
        )

        val tech1 = CareerCatalog.fullTimeRoles.first { it.id == "tech_1" }
        life = SimulationEngine.applyForCareer(life, tech1, unlockAll = false).state
        val beforePerf = life.currentCareer!!.performance
        life = CareerEngine.workHarder(life).state
        assertTrue(life.currentCareer!!.performance > beforePerf)
        assertTrue(life.workStress > 0)

        val stressed = life.workStress
        life = CareerEngine.takePto(life).state
        assertTrue(life.workStress < stressed)

        life = CareerEngine.networkWithCoworkers(life, seed = 21).state
        assertEquals(3, life.coworkers.size)

        // Stackable part-time job
        val pt = CareerEngine.rotatingPartTimeListings(life).first()
        life = CareerEngine.takePartTimeJob(life, pt).state
        assertEquals(pt.id, life.partTimeJob?.id)
        life = CareerEngine.quitPartTimeJob(life).state
        assertNull(life.partTimeJob)

        // Freelance 3/year cap
        val freeGig = CareerCatalog.freelanceGigs.first { it.requiredMajor == null }
        repeat(3) {
            life = CareerEngine.doFreelanceGig(life, freeGig).state
        }
        val moneyAfter3 = life.money
        life = CareerEngine.doFreelanceGig(life, freeGig).state
        assertEquals(moneyAfter3, life.money, 0.001)

        // PIP warning and firing on birthday tick
        val warnedState = life.copy(
            currentCareer = life.currentCareer!!.copy(performance = 20, warningActive = false),
            workStress = 90
        )
        val afterWarning = CareerEngine.tick(
            state = warnedState,
            newAgeMonths = warnedState.ageMonths + 12,
            stepMonths = 12,
            fractionOfYear = 1.0,
            crossedBirthday = true,
            ageLabel = "Year 61",
            bypassEvents = false,
            hasTimecard = false,
            r = kotlin.random.Random(1)
        )
        assertTrue("Expected PIP warning on low performance", afterWarning.career?.warningActive == true)
        assertTrue("Expected burnout health drop", afterWarning.stats.health < warnedState.stats.health)

        // Retirement pension at age 60+
        val retired = CareerEngine.retire(life).state
        assertTrue(retired.isRetired)
        assertNull(retired.currentCareer)
        assertTrue(retired.retiredPensionAnnual > 0.0)
        assertTrue(retired.careerHistory.isNotEmpty())
    }
}
