package com.example.domain.engine

import com.example.domain.model.*
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

data class SimulationResult(
    val state: LifeState,
    val tokensEarned: Int = 0,
    val soundCue: SoundCue = SoundCue.AGE_UP,
    val unlockedKeepsakeId: String? = null
)

enum class SoundCue {
    TAP,
    AGE_UP,
    MILESTONE,
    WARNING,
    REWIND,
    DIG,
    CHEAT
}

object SimulationEngine {
    const val JPY_PER_USD = 162.0
    private const val US_SALARY_MULT = 1.72
    private const val US_COL_MULT = 1.39

    fun toJpy(localAmount: Double, country: CountryProfile): Double =
        localAmount * (country.fxPercent / 100.0)

    fun fromJpy(jpyAmount: Double, country: CountryProfile): Double =
        jpyAmount * (100.0 / country.fxPercent.coerceAtLeast(0.01))

    fun toUsd(localAmount: Double, country: CountryProfile): Double =
        toJpy(localAmount, country) / JPY_PER_USD

    fun convertCurrency(amount: Double, from: CountryProfile, to: CountryProfile): Double =
        fromJpy(toJpy(amount, from), to)

    private fun roundForCurrency(raw: Double, country: CountryProfile): Double {
        if (raw == 0.0) return 0.0
        val sign = if (raw < 0) -1.0 else 1.0
        val absVal = kotlin.math.abs(raw)
        val rounded = when {
            country.fxPercent < 10.0 && absVal >= 10_000.0 -> ((absVal / 100.0).roundToInt() * 100.0)
            country.fxPercent <= 200.0 && absVal >= 1_000.0 -> ((absVal / 10.0).roundToInt() * 10.0)
            else -> absVal.roundToInt().toDouble()
        }
        return sign * rounded
    }

    fun localFxFromUsd(usdAmount: Double, country: CountryProfile): Double =
        roundForCurrency(fromJpy(usdAmount * JPY_PER_USD, country), country)

    fun localSalaryFromUsd(usdSalary: Double, country: CountryProfile): Double =
        roundForCurrency(fromJpy(usdSalary * (JPY_PER_USD / US_SALARY_MULT) * country.salaryMult, country), country)

    fun localCostFromUsd(usdCost: Double, country: CountryProfile): Double =
        roundForCurrency(fromJpy(usdCost * (JPY_PER_USD / US_COL_MULT) * country.colMult, country), country)

    fun annualCostOfLiving(country: CountryProfile): Double =
        fromJpy(1_000_000.0 * country.colMult, country)

    fun localAssetValue(template: AssetItem, country: CountryProfile): Double =
        if (template.category == AssetCategory.REAL_ESTATE) localCostFromUsd(template.value, country)
        else localFxFromUsd(template.value, country)

    fun localAssetUpkeep(template: AssetItem, country: CountryProfile): Double =
        localCostFromUsd(template.annualUpkeep, country)

    fun localActivityCost(action: ActivityAction, country: CountryProfile): Double =
        if (action.costMoney <= 0.0) 0.0 else localCostFromUsd(action.costMoney, country)

    fun formatQuickComparison(localAmount: Double, country: CountryProfile): String {
        val jpyText = formatMoney(toJpy(localAmount, country), "¥")
        val usdText = formatMoney(toUsd(localAmount, country), "$")
        return when (country.code) {
            "JP" -> "Eq: $usdText USD"
            "US" -> "Eq: $jpyText JPY"
            else -> "Eq: $jpyText · $usdText"
        }
    }

    fun createNewLife(
        firstName: String,
        lastName: String,
        gender: Gender,
        country: CountryProfile,
        background: BackgroundTier,
        timeStepMode: TimeStepMode,
        avatar: AvatarConfig,
        traits: List<LifeTrait>,
        generation: Int = 1,
        parentLegacy: LifeState? = null,
        inheritedChild: RelationshipPerson? = null,
        seed: Int = Random.nextInt()
    ): LifeState {
        val r = Random(seed)
        val lifeId = UUID.randomUUID().toString()

        val startAgeMonths = if (inheritedChild != null) max(18 * 12, inheritedChild.ageMonths) else 0
        val baseSmarts = (48 + r.nextInt(32)) + if (traits.contains(LifeTrait.PRODIGY)) 15 else 0
        val baseHealth = (72 + r.nextInt(25)) + if (traits.contains(LifeTrait.ATHLETE)) 12 else 0
        val baseLooks = 50 + r.nextInt(40)
        val baseStrength = (40 + r.nextInt(25)) + if (traits.contains(LifeTrait.ATHLETE)) 18 else 0
        val baseCharisma = (45 + r.nextInt(30)) + if (traits.contains(LifeTrait.CHARMING)) 16 else 0
        val baseKarma = if (traits.contains(LifeTrait.REBEL)) 35 else 60

        val baseStartingCash = localFxFromUsd(background.startingCash, country)
        val inheritedCash = if (parentLegacy != null) {
            val normalizedAfterTax = convertCurrency(
                amount = parentLegacy.money * (1.0 - country.taxRate),
                from = parentLegacy.country,
                to = country
            )
            roundForCurrency(normalizedAfterTax, country).coerceAtLeast(baseStartingCash)
        } else {
            baseStartingCash
        }
        val inheritedAssets = parentLegacy?.assets?.map { asset ->
            asset.copy(
                value = roundForCurrency(convertCurrency(asset.value, parentLegacy.country, country), country).coerceAtLeast(1.0),
                annualUpkeep = roundForCurrency(convertCurrency(asset.annualUpkeep, parentLegacy.country, country), country)
            )
        } ?: emptyList()

        val family = mutableListOf<RelationshipPerson>()
        if (inheritedChild == null) {
            family.add(
                RelationshipPerson(
                    id = UUID.randomUUID().toString(),
                    name = "${SimulationCatalog.firstNamesFemale.random(r)} $lastName",
                    role = RelationRole.MOTHER,
                    ageMonths = (24 + r.nextInt(12)) * 12,
                    closeness = 82 + background.familySupportBonus,
                    generosity = 55 + background.familySupportBonus
                )
            )
            family.add(
                RelationshipPerson(
                    id = UUID.randomUUID().toString(),
                    name = "${SimulationCatalog.firstNamesMale.random(r)} $lastName",
                    role = RelationRole.FATHER,
                    ageMonths = (25 + r.nextInt(13)) * 12,
                    closeness = 78 + background.familySupportBonus,
                    generosity = 55 + background.familySupportBonus
                )
            )
            if (r.nextFloat() < 0.55f) {
                family.add(
                    RelationshipPerson(
                        id = UUID.randomUUID().toString(),
                        name = "${(SimulationCatalog.firstNamesFemale + SimulationCatalog.firstNamesMale).random(r)} $lastName",
                        role = RelationRole.SIBLING,
                        ageMonths = (2 + r.nextInt(6)) * 12,
                        closeness = 68,
                        generosity = 45
                    )
                )
            }
        } else {
            family.add(
                RelationshipPerson(
                    id = UUID.randomUUID().toString(),
                    name = "${SimulationCatalog.firstNamesMale.random(r)} ${SimulationCatalog.lastNames.random(r)}",
                    role = RelationRole.FRIEND,
                    ageMonths = startAgeMonths,
                    closeness = 72,
                    generosity = 60
                )
            )
        }

        val initialEducation = when {
            startAgeMonths >= 18 * 12 -> EducationLevel.HIGH_SCHOOL
            startAgeMonths >= 6 * 12 -> EducationLevel.ELEMENTARY
            else -> EducationLevel.NONE
        }

        val stats = RpgStats(
            health = baseHealth,
            happiness = 82 + r.nextInt(12),
            smarts = baseSmarts,
            looks = baseLooks,
            strength = baseStrength,
            charisma = baseCharisma,
            karma = baseKarma,
            discipline = 50 + if (traits.contains(LifeTrait.WORKAHOLIC)) 18 else 0
        ).clamped()

        val introTitle = if (generation == 1) "A New Loop Begins" else "Generation $generation Begins"
        val introDesc = if (generation == 1) {
            "Born in ${country.name} into a ${background.label.lowercase()} household. Pace set to ${timeStepMode.label}."
        } else {
            "You step into the legacy of ${parentLegacy?.fullName ?: "your family"} in ${country.name}. Pace set to ${timeStepMode.label}."
        }

        val initialState = LifeState(
            lifeId = lifeId,
            generation = generation,
            parentLegacyName = parentLegacy?.fullName,
            firstName = firstName.ifBlank { "Aria" },
            lastName = lastName.ifBlank { "Mercier" },
            gender = gender,
            country = country,
            timeStepMode = timeStepMode,
            ageMonths = startAgeMonths,
            startedAtAgeMonths = startAgeMonths,
            avatar = avatar,
            stats = stats,
            skills = SkillSet(
                coding = if (traits.contains(LifeTrait.PRODIGY)) 22 else 10,
                finance = if (background == BackgroundTier.AFFLUENT) 20 else 10,
                athletics = if (traits.contains(LifeTrait.ATHLETE)) 28 else 14,
                arts = 12,
                persuasion = if (traits.contains(LifeTrait.CHARMING)) 24 else 14,
                streetSmarts = if (traits.contains(LifeTrait.REBEL)) 24 else 10
            ).clamped(),
            traits = traits,
            money = inheritedCash,
            peakNetWorth = inheritedCash + inheritedAssets.sumOf { it.value },
            education = initialEducation,
            assets = inheritedAssets,
            relationships = family,
            timeline = listOf(
                LifeEventEntry(
                    id = UUID.randomUUID().toString(),
                    ageMonths = startAgeMonths,
                    ageLabel = "Age ${startAgeMonths / 12}",
                    category = EventCategory.MILESTONE,
                    title = introTitle,
                    description = introDesc,
                    deltaSummary = if (inheritedCash > 0) "+${formatMoney(inheritedCash, country.currencySymbol)}" else ""
                )
            ),
            statHistory = listOf(
                LifeStatPoint(
                    ageMonths = startAgeMonths,
                    health = stats.health,
                    happiness = stats.happiness,
                    smarts = stats.smarts,
                    looks = stats.looks,
                    netWorth = inheritedCash + inheritedAssets.sumOf { it.value }
                )
            ),
            activeStoryId = if (startAgeMonths < ChildhoodStories.MAX_CHILDHOOD_AGE_YEARS * 12) {
                ChildhoodStories.pickRandomStoryId(r)
            } else {
                null
            },
            storyChapter = 0,
            completedStories = emptyList(),
            inheritedKeepsakes = parentLegacy?.inheritedKeepsakes.orEmpty().distinct()
        )
        return initialState
    }

    fun advanceStep(
        state: LifeState,
        godMode: Boolean,
        seed: Int = Random.nextInt(),
        bypassEvents: Boolean = false,
        activeKeepsakes: Set<String> = emptySet()
    ): SimulationResult {
        if (!state.isAlive) return SimulationResult(state, 0, SoundCue.WARNING)
        val r = Random(seed)
        val stepMonths = state.timeStepMode.monthsPerStep
        val fractionOfYear = stepMonths / 12.0
        val newAgeMonths = state.ageMonths + stepMonths
        val oldYears = state.ageYears
        val newYears = newAgeMonths / 12
        val crossedBirthday = newYears > oldYears

        val hasLedger = activeKeepsakes.contains(MemoryKeepsakeIds.RED_PENCIL_LEDGER)
        val hasBell = activeKeepsakes.contains(MemoryKeepsakeIds.WOVEN_COLLAR_BELL)
        val hasPedal = activeKeepsakes.contains(MemoryKeepsakeIds.SCUFFED_CHROME_PEDAL)
        val hasCrane = activeKeepsakes.contains(MemoryKeepsakeIds.FADED_ORIGAMI_CRANE)
        val hasTicket = activeKeepsakes.contains(MemoryKeepsakeIds.CHIPPED_STAGE_TICKET)

        val currentActiveStoryId = if (
            state.activeStoryId == null &&
            state.completedStories.isEmpty() &&
            state.startedAtAgeMonths < ChildhoodStories.MAX_CHILDHOOD_AGE_YEARS * 12 &&
            newYears <= ChildhoodStories.MAX_CHILDHOOD_AGE_YEARS
        ) {
            ChildhoodStories.pickRandomStoryId(r)
        } else {
            state.activeStoryId
        }

        var stats = state.stats
        var skills = state.skills
        var money = state.money
        var education = state.education
        var major = state.universityMajor
        var career = state.currentCareer
        var highestCareer = state.highestCareerTitle
        var prisonMonths = max(0, state.prisonMonthsRemaining - stepMonths)
        var fame = state.fame
        var followers = state.followers
        val illnesses = state.activeIllnesses.toMutableList()
        val newEntries = mutableListOf<LifeEventEntry>()
        val achievements = state.achievementsUnlocked.toMutableList()
        var tokensEarned = 0
        var cue = SoundCue.AGE_UP

        val ageLabel = state.copy(ageMonths = newAgeMonths).formattedAge()

        // 1. Prison status handling
        if (state.prisonMonthsRemaining > 0 && prisonMonths == 0) {
            newEntries.add(
                LifeEventEntry(
                    id = UUID.randomUUID().toString(),
                    ageMonths = newAgeMonths,
                    ageLabel = ageLabel,
                    category = EventCategory.CRIME,
                    title = "Released From Prison",
                    description = "You served your sentence and stepped back into society."
                )
            )
            cue = SoundCue.MILESTONE
        }

        // 2. Education progression when crossing birthdays
        if (prisonMonths == 0) {
            if (newYears == 4 && education == EducationLevel.NONE) {
                education = EducationLevel.PRESCHOOL
                newEntries.add(milestone(newAgeMonths, ageLabel, "Started Preschool", "Your early curiosity begins to take shape."))
                cue = SoundCue.MILESTONE
            } else if (newYears == 6 && education.rank < EducationLevel.ELEMENTARY.rank) {
                education = EducationLevel.ELEMENTARY
                newEntries.add(milestone(newAgeMonths, ageLabel, "Entered Elementary School", "New classmates, new rivalries, and spelling bees await."))
                cue = SoundCue.MILESTONE
            } else if (newYears == 12 && education.rank < EducationLevel.HIGH_SCHOOL.rank) {
                education = EducationLevel.HIGH_SCHOOL
                newEntries.add(milestone(newAgeMonths, ageLabel, "Entered High School", "Clubs, exams, and teenage drama enter the picture."))
                cue = SoundCue.MILESTONE
            } else if (newYears == 18 && education == EducationLevel.HIGH_SCHOOL) {
                newEntries.add(
                    LifeEventEntry(
                        id = UUID.randomUUID().toString(),
                        ageMonths = newAgeMonths,
                        ageLabel = ageLabel,
                        category = EventCategory.MILESTONE,
                        title = "Graduated High School",
                        description = "Apply for University in Career, or jump straight into the workforce."
                    )
                )
                cue = SoundCue.MILESTONE
            }
        }

        // 3. Salary, Taxes, Living Cost & Career Progression
        if (career != null && prisonMonths == 0) {
            val netSalary = career.salaryAnnual * (1.0 - state.country.taxRate) * fractionOfYear
            money += netSalary
            val monthsNow = career.monthsInRole + stepMonths
            val perfDelta = (if (state.traits.contains(LifeTrait.WORKAHOLIC)) 4 else 1) + r.nextInt(-3, 5)
            val updatedPerf = (career.performance + perfDelta).coerceIn(10, 100)
            career = career.copy(monthsInRole = monthsNow, performance = updatedPerf)

            // Promotion check on anniversary
            if (crossedBirthday && updatedPerf >= 80 && monthsNow >= 24) {
                val promo = SimulationCatalog.nextPromotion(career)
                if (promo != null && stats.smarts >= promo.minSmarts - 10) {
                    val localizedPromoSalary = localSalaryFromUsd(promo.salaryAnnual, state.country)
                    career = promo.copy(salaryAnnual = localizedPromoSalary, performance = 72, monthsInRole = 0)
                    highestCareer = promo.title
                    tokensEarned += 1
                    cue = SoundCue.MILESTONE
                    newEntries.add(
                        LifeEventEntry(
                            id = UUID.randomUUID().toString(),
                            ageMonths = newAgeMonths,
                            ageLabel = ageLabel,
                            category = EventCategory.CAREER,
                            title = "Promoted to ${promo.title}!",
                            description = "Your performance earned a major step up in ${promo.field}.",
                            deltaSummary = "+${formatMoney(localizedPromoSalary, state.country.currencySymbol)}/yr, +1 Token"
                        )
                    )
                } else {
                    val raise = (career.salaryAnnual * 0.05).roundToInt().toDouble()
                    career = career.copy(salaryAnnual = career.salaryAnnual + raise)
                    newEntries.add(
                        LifeEventEntry(
                            id = UUID.randomUUID().toString(),
                            ageMonths = newAgeMonths,
                            ageLabel = ageLabel,
                            category = EventCategory.CAREER,
                            title = "Annual Merit Raise",
                            description = "Strong reviews boosted your salary as ${career.title}.",
                            deltaSummary = "+${formatMoney(raise, state.country.currencySymbol)}/yr"
                        )
                    )
                }
            }
        }

        // Living expenses once adult (18+) and not in prison
        if (newYears >= 18 && prisonMonths == 0) {
            val col = annualCostOfLiving(state.country) * fractionOfYear * (if (state.assets.any { it.category == AssetCategory.REAL_ESTATE }) 0.55 else 1.0)
            money -= col
        }

        // 4. Assets & Investments compounding
        val minAssetValue = localFxFromUsd(100.0, state.country).coerceAtLeast(1.0)
        val updatedAssets = state.assets.map { asset ->
            val drift = when (asset.category) {
                AssetCategory.INVESTMENT -> {
                    val ledgerBonus = if (hasLedger) 0.02 else 0.0
                    val skillEdge = (skills.finance / 100.0) * 0.04 + (if (state.traits.contains(LifeTrait.LUCKY)) 0.02 else 0.0) + ledgerBonus
                    val volatility = when {
                        asset.id.contains("crypto") -> (r.nextDouble() - 0.42) * 0.55
                        asset.id.contains("tech") -> (r.nextDouble() - 0.38) * 0.30
                        else -> (r.nextDouble() - 0.35) * 0.14
                    }
                    (asset.annualYieldRate + skillEdge + volatility) * fractionOfYear
                }
                AssetCategory.REAL_ESTATE -> (asset.annualYieldRate + (r.nextDouble() - 0.45) * 0.04) * fractionOfYear
                AssetCategory.VEHICLE -> asset.annualYieldRate * fractionOfYear
                AssetCategory.COLLECTIBLE -> 0.03 * fractionOfYear
            }
            money -= asset.annualUpkeep * fractionOfYear
            val newVal = (asset.value * (1.0 + drift)).coerceAtLeast(minAssetValue)
            asset.copy(value = newVal)
        }

        // Fame passive royalties
        if (fame > 15 && prisonMonths == 0) {
            val ticketMult = if (hasTicket) 1.2 else 1.0
            val royalty = localSalaryFromUsd(fame * 120.0, state.country) * fractionOfYear * ticketMult
            money += royalty
            followers += ((fame * 240L * stepMonths) / 12L * ticketMult).toLong()
        }

        // 5. Health, Aging & Illnesses
        val rawAgingHealthDrain = when {
            newYears >= 80 -> (4 * fractionOfYear).roundToInt().coerceAtLeast(1)
            newYears >= 65 -> (2 * fractionOfYear).roundToInt()
            else -> 0
        }
        val rawIllnessDrain = illnesses.size * (3 * fractionOfYear).roundToInt().coerceAtLeast(1)
        val totalHealthDrain = if (hasPedal && (rawAgingHealthDrain > 0 || rawIllnessDrain > 0)) {
            max(0, rawAgingHealthDrain + rawIllnessDrain - 1)
        } else {
            rawAgingHealthDrain + rawIllnessDrain
        }
        val rawPrisonHappinessDrain = if (prisonMonths > 0) (4 * fractionOfYear).roundToInt().coerceAtLeast(1) else 0
        val prisonHappinessDrain = if (hasCrane && rawPrisonHappinessDrain > 0) {
            (rawPrisonHappinessDrain * 0.6).roundToInt()
        } else {
            rawPrisonHappinessDrain
        }

        if (!godMode) {
            stats = stats.copy(
                health = stats.health - totalHealthDrain + (if (newYears < 25) 1 else 0),
                happiness = stats.happiness - prisonHappinessDrain + r.nextInt(-2, 3),
                looks = stats.looks - (if (newYears > 55 && crossedBirthday) 1 else 0)
            ).clamped()
        } else {
            stats = stats.copy(health = 100, happiness = max(stats.happiness, 95)).clamped()
        }

        // Random illness chance
        val illnessBaseChance = 0.04f * fractionOfYear.toFloat() + if (newYears > 60) 0.05f else 0f
        val illnessChance = if (hasPedal) illnessBaseChance * 0.65f else illnessBaseChance
        if (!godMode && !bypassEvents && illnesses.isEmpty() && r.nextFloat() < illnessChance) {
            val bug = listOf("Seasonal Flu", "Migraine Cluster", "Hypertension", "Sports Sprain").random(r)
            illnesses.add(bug)
            cue = SoundCue.WARNING
            newEntries.add(
                LifeEventEntry(
                    id = UUID.randomUUID().toString(),
                    ageMonths = newAgeMonths,
                    ageLabel = ageLabel,
                    category = EventCategory.HEALTH,
                    title = "Diagnosed: $bug",
                    description = "Visit the Clinic in Activities to recover faster."
                )
            )
        }

        // 6. Relationship aging
        val updatedRelationships = state.relationships.map { rel ->
            if (!rel.isAlive) rel else {
                val relNewAge = rel.ageMonths + stepMonths
                val relYears = relNewAge / 12
                val diesNaturally = !bypassEvents && rel.role != RelationRole.CHILD && relYears > 82 && r.nextFloat() < (0.14f * fractionOfYear.toFloat())
                if (diesNaturally) {
                    newEntries.add(
                        LifeEventEntry(
                            id = UUID.randomUUID().toString(),
                            ageMonths = newAgeMonths,
                            ageLabel = ageLabel,
                            category = EventCategory.RELATIONSHIP,
                            title = "${rel.name} Passed Away",
                            description = "Your ${rel.role.label.lowercase()} passed peacefully at age $relYears."
                        )
                    )
                    val griefLoss = if (hasBell) 10 else 18
                    stats = stats.copy(happiness = stats.happiness - griefLoss).clamped()
                    rel.copy(ageMonths = relNewAge, isAlive = false)
                } else {
                    val decayCloseness = if (crossedBirthday && (!hasBell || newYears % 2 == 0)) 1 else 0
                    rel.copy(ageMonths = relNewAge, closeness = (rel.closeness - decayCloseness).coerceIn(5, 100))
                }
            }
        }

        // 7. Childhood Memory Story (ages 0 to 12, 1 per childhood) or Dynamic Branching Decision
        val stateForStoryCheck = state.copy(activeStoryId = currentActiveStoryId)
        val pendingDecision = if (bypassEvents) {
            null
        } else if (state.pendingDecision == null && prisonMonths == 0) {
            val dueStory = ChildhoodStories.dueChapter(stateForStoryCheck, newYears)
            if (dueStory != null) {
                ChildhoodStories.toPendingDecision(dueStory.first, dueStory.second)
            } else if (r.nextFloat() < (0.62f * fractionOfYear.toFloat().coerceAtLeast(0.32f))) {
                generateDecision(newYears, career, state.country, r)
            } else {
                null
            }
        } else {
            state.pendingDecision
        }

        // 8. Achievements & Token Rewards
        val netWorthNow = money + updatedAssets.sumOf { it.value }
        val peakNetWorth = max(state.peakNetWorth, netWorthNow)
        fun unlockAchievement(id: String, rewardTokens: Int, label: String) {
            if (!achievements.contains(id)) {
                achievements.add(id)
                tokensEarned += rewardTokens
                cue = SoundCue.MILESTONE
                newEntries.add(
                    LifeEventEntry(
                        id = UUID.randomUUID().toString(),
                        ageMonths = newAgeMonths,
                        ageLabel = ageLabel,
                        category = EventCategory.MILESTONE,
                        title = "Achievement: $label",
                        description = "Milestone unlocked!",
                        deltaSummary = "+$rewardTokens Token${if (rewardTokens > 1) "s" else ""}"
                    )
                )
            }
        }
        if (newYears >= 18 && oldYears < 18) unlockAchievement("adulthood", 1, "Coming of Age")
        if (netWorthNow >= localFxFromUsd(100_000.0, state.country)) unlockAchievement("six_figures", 2, "Six-Figure Club")
        if (netWorthNow >= localFxFromUsd(1_000_000.0, state.country)) unlockAchievement("millionaire", 3, "Self-Made Millionaire")
        if (fame >= 60) unlockAchievement("celebrity", 2, "Household Name")
        if (newYears >= 80) unlockAchievement("octogenarian", 2, "Golden Octogenarian")

        // 9. Mortality check
        var isAlive = true
        var deathCause: String? = null
        if (!godMode) {
            if (stats.health <= 0) {
                isAlive = false
                deathCause = if (illnesses.isNotEmpty()) "Complications from ${illnesses.first()}" else "Organ Failure"
            } else if (newYears >= 95 && r.nextFloat() < (0.28f * fractionOfYear.toFloat())) {
                isAlive = false
                deathCause = "Peaceful Old Age"
            } else if (newYears >= 112) {
                isAlive = false
                deathCause = "Natural Longevity Limit"
            }
        }
        if (!isAlive) {
            cue = SoundCue.WARNING
            newEntries.add(
                LifeEventEntry(
                    id = UUID.randomUUID().toString(),
                    ageMonths = newAgeMonths,
                    ageLabel = ageLabel,
                    category = EventCategory.SYSTEM,
                    title = "End of Life",
                    description = "${state.fullName} passed away at age $newYears ($deathCause)."
                )
            )
        } else if (newEntries.isEmpty()) {
            val quietLine = when {
                prisonMonths > 0 -> "Served another stretch behind bars keeping your head down."
                newYears < 6 -> "Learned new words and explored the living room."
                newYears < 18 -> "Focused on classes, friends, and growing up."
                career != null -> "Put in steady work as ${career.title}."
                else -> "Reflected on life and searched for your next opportunity."
            }
            newEntries.add(
                LifeEventEntry(
                    id = UUID.randomUUID().toString(),
                    ageMonths = newAgeMonths,
                    ageLabel = ageLabel,
                    category = EventCategory.SYSTEM,
                    title = ageLabel,
                    description = quietLine
                )
            )
        }

        val updatedStatHistory = (state.statHistory + LifeStatPoint(
            ageMonths = newAgeMonths,
            health = stats.health,
            happiness = stats.happiness,
            smarts = stats.smarts,
            looks = stats.looks,
            netWorth = netWorthNow
        )).takeLast(120)

        val updatedState = state.copy(
            ageMonths = newAgeMonths,
            isAlive = isAlive,
            deathCause = deathCause,
            stats = stats,
            skills = skills,
            money = money,
            peakNetWorth = peakNetWorth,
            education = education,
            universityMajor = major,
            currentCareer = career,
            highestCareerTitle = highestCareer,
            assets = updatedAssets,
            relationships = updatedRelationships,
            achievementsUnlocked = achievements,
            activeIllnesses = illnesses,
            fame = fame,
            followers = followers,
            prisonMonthsRemaining = prisonMonths,
            timeline = (newEntries + state.timeline).take(150),
            statHistory = updatedStatHistory,
            pendingDecision = if (isAlive && !bypassEvents) pendingDecision else null,
            activeStoryId = currentActiveStoryId
        )

        return SimulationResult(updatedState, tokensEarned, cue)
    }

    fun resolveDecision(
        state: LifeState,
        choiceId: String,
        seed: Int = Random.nextInt(),
        activeKeepsakes: Set<String> = emptySet(),
        knownKeepsakeIds: Set<String> = emptySet()
    ): SimulationResult {
        val decision = state.pendingDecision ?: return SimulationResult(state, 0, SoundCue.TAP)

        if (ChildhoodStories.isDecisionId(decision.id)) {
            val resolved = ChildhoodStories.resolveChoice(
                state = state,
                decisionId = decision.id,
                choiceId = choiceId,
                knownKeepsakeIds = knownKeepsakeIds
            ) ?: return SimulationResult(state.copy(pendingDecision = null), 0, SoundCue.TAP)

            val entry = LifeEventEntry(
                id = UUID.randomUUID().toString(),
                ageMonths = state.ageMonths,
                ageLabel = state.formattedAge(),
                category = EventCategory.MILESTONE,
                title = resolved.title,
                description = resolved.outcomeText,
                deltaSummary = resolved.deltaSummary
            )
            val newCompletedStories = if (resolved.storyCompleted && state.activeStoryId != null) {
                (state.completedStories + state.activeStoryId).distinct()
            } else {
                state.completedStories
            }
            val newInheritedKeepsakes = if (resolved.unlockedKeepsakeId != null) {
                (state.inheritedKeepsakes + resolved.unlockedKeepsakeId).distinct()
            } else {
                state.inheritedKeepsakes
            }
            return SimulationResult(
                state = state.copy(
                    stats = resolved.stats,
                    skills = resolved.skills,
                    money = resolved.money,
                    peakNetWorth = max(state.peakNetWorth, resolved.money + state.totalAssetValue),
                    fame = resolved.fame,
                    relationships = resolved.relationships,
                    pendingDecision = null,
                    activeStoryId = if (resolved.storyCompleted) null else state.activeStoryId,
                    storyChapter = if (resolved.storyCompleted) 3 else state.storyChapter + 1,
                    completedStories = newCompletedStories,
                    inheritedKeepsakes = newInheritedKeepsakes,
                    timeline = (listOf(entry) + state.timeline).take(150)
                ),
                tokensEarned = if (resolved.storyCompleted) 1 else 0,
                soundCue = SoundCue.MILESTONE,
                unlockedKeepsakeId = resolved.unlockedKeepsakeId
            )
        }

        val r = Random(seed)
        val ageLabel = state.formattedAge()
        val hasRadio = activeKeepsakes.contains(MemoryKeepsakeIds.BRASS_CRYSTAL_RADIO)
        val hasTicket = activeKeepsakes.contains(MemoryKeepsakeIds.CHIPPED_STAGE_TICKET)
        val hasKey = activeKeepsakes.contains(MemoryKeepsakeIds.BENT_BRASS_KEY)
        var stats = state.stats
        var skills = state.skills
        var money = state.money
        var karma = stats.karma
        var fame = state.fame
        var cue = SoundCue.TAP
        var tokens = 0

        val outcomeText: String
        val deltaText: String

        val sym = state.country.currencySymbol
        when {
            decision.id == "school_contest" && choiceId == "enter" -> {
                val score = stats.smarts + skills.coding + (if (hasRadio) 10 else 0) + r.nextInt(30)
                if (score >= 95) {
                    val prize = localCostFromUsd(1500.0, state.country)
                    money += prize
                    stats = stats.copy(smarts = stats.smarts + 6, happiness = stats.happiness + 10)
                    tokens += 1
                    cue = SoundCue.MILESTONE
                    outcomeText = "You won first place in the regional logic & coding challenge!"
                    deltaText = "+${formatMoney(prize, sym)}, +6 Smarts, +1 Token"
                } else {
                    stats = stats.copy(smarts = stats.smarts + 3, happiness = stats.happiness + 2)
                    outcomeText = "You finished in the top ten and sharpened your problem solving."
                    deltaText = "+3 Smarts"
                }
            }
            decision.id == "work_dilemma" && choiceId == "whistleblow" -> {
                karma += 14
                stats = stats.copy(karma = karma, discipline = stats.discipline + 6, happiness = stats.happiness + 4)
                cue = SoundCue.MILESTONE
                outcomeText = "Management commended your integrity and tightened compliance."
                deltaText = "+14 Karma, +6 Discipline"
            }
            decision.id == "work_dilemma" && choiceId == "profit" -> {
                val caughtChance = if (hasKey) 0.25f else 0.35f
                val caught = r.nextFloat() < caughtChance
                if (caught) {
                    val fine = localSalaryFromUsd(2500.0, state.country)
                    money = max(0.0, money - fine)
                    stats = stats.copy(karma = karma - 15, happiness = stats.happiness - 12)
                    cue = SoundCue.WARNING
                    outcomeText = "Auditors flagged the shortcut and fined you!"
                    deltaText = "-${formatMoney(fine, sym)}, -15 Karma"
                } else {
                    val bonus = localSalaryFromUsd(6500.0, state.country)
                    money += bonus
                    stats = stats.copy(karma = karma - 8, happiness = stats.happiness + 6)
                    skills = skills.copy(finance = skills.finance + 5)
                    cue = SoundCue.MILESTONE
                    outcomeText = "Your aggressive play paid off quietly with a fat bonus."
                    deltaText = "+${formatMoney(bonus, sym)}, +5 Finance"
                }
            }
            decision.id == "stranger_wallet" && choiceId == "return" -> {
                val reward = localCostFromUsd(250.0, state.country)
                stats = stats.copy(karma = karma + 15, happiness = stats.happiness + 8)
                money += reward
                cue = SoundCue.MILESTONE
                outcomeText = "The grateful owner insisted on giving you a reward."
                deltaText = "+${formatMoney(reward, sym)}, +15 Karma"
            }
            decision.id == "stranger_wallet" && choiceId == "keep" -> {
                val cash = localCostFromUsd(900.0, state.country)
                money += cash
                stats = stats.copy(karma = karma - 12)
                outcomeText = "You pocketed the cash, though guilt lingers."
                deltaText = "+${formatMoney(cash, sym)}, -12 Karma"
            }
            decision.id == "viral_collab" && choiceId == "accept" -> {
                val charmScore = stats.charisma + skills.persuasion + (if (hasTicket) 10 else 0) + r.nextInt(35)
                if (charmScore >= 90) {
                    val payout = localSalaryFromUsd(4200.0, state.country)
                    fame = (fame + 14).coerceAtMost(100)
                    money += payout
                    stats = stats.copy(happiness = stats.happiness + 12, charisma = stats.charisma + 4)
                    cue = SoundCue.MILESTONE
                    outcomeText = "The collaboration trended across feeds for days!"
                    deltaText = "+${formatMoney(payout, sym)}, +14 Fame"
                } else {
                    fame = (fame + 4).coerceAtMost(100)
                    stats = stats.copy(happiness = stats.happiness + 3)
                    outcomeText = "Modest views, good networking experience."
                    deltaText = "+4 Fame"
                }
            }
            else -> {
                stats = stats.copy(happiness = stats.happiness + 2, discipline = stats.discipline + 2)
                outcomeText = "You played it safe and stayed focused on your routine."
                deltaText = "+2 Discipline"
            }
        }

        val entry = LifeEventEntry(
            id = UUID.randomUUID().toString(),
            ageMonths = state.ageMonths,
            ageLabel = ageLabel,
            category = decision.category,
            title = decision.title,
            description = outcomeText,
            deltaSummary = deltaText
        )

        return SimulationResult(
            state = state.copy(
                stats = stats.clamped(),
                skills = skills.clamped(),
                money = money,
                fame = fame,
                pendingDecision = null,
                timeline = (listOf(entry) + state.timeline).take(150)
            ),
            tokensEarned = tokens,
            soundCue = cue
        )
    }

    fun performActivity(
        state: LifeState,
        action: ActivityAction,
        seed: Int = Random.nextInt(),
        activeKeepsakes: Set<String> = emptySet()
    ): SimulationResult {
        if (!state.isAlive) return SimulationResult(state, 0, SoundCue.WARNING)
        val actionCost = localActivityCost(action, state.country)
        if (state.money < actionCost) {
            val brokeEntry = milestone(state.ageMonths, state.formattedAge(), "Insufficient Funds", "You need ${formatMoney(actionCost, state.country.currencySymbol)} for ${action.title}.")
            return SimulationResult(state.copy(timeline = (listOf(brokeEntry) + state.timeline).take(150)), 0, SoundCue.WARNING)
        }

        val hasRadio = activeKeepsakes.contains(MemoryKeepsakeIds.BRASS_CRYSTAL_RADIO)
        val hasLedger = activeKeepsakes.contains(MemoryKeepsakeIds.RED_PENCIL_LEDGER)
        val hasPedal = activeKeepsakes.contains(MemoryKeepsakeIds.SCUFFED_CHROME_PEDAL)
        val hasCrane = activeKeepsakes.contains(MemoryKeepsakeIds.FADED_ORIGAMI_CRANE)
        val hasTicket = activeKeepsakes.contains(MemoryKeepsakeIds.CHIPPED_STAGE_TICKET)
        val hasKey = activeKeepsakes.contains(MemoryKeepsakeIds.BENT_BRASS_KEY)

        val r = Random(seed)
        var stats = state.stats
        var skills = state.skills
        var money = state.money - actionCost
        var illnesses = state.activeIllnesses
        var fame = state.fame
        var followers = state.followers
        var prisonMonths = state.prisonMonthsRemaining
        var criminalCount = state.criminalRecordCount
        var avatar = state.avatar
        var cue = SoundCue.TAP
        var tokens = 0

        val title: String
        val desc: String
        val delta: String
        val cat: EventCategory

        when (action) {
            ActivityAction.MEDITATE -> {
                cat = EventCategory.HEALTH
                val happyBoost = 7 + if (hasCrane) 4 else 0
                val discBoost = 4 + if (hasCrane) 2 else 0
                stats = stats.copy(happiness = stats.happiness + happyBoost, discipline = stats.discipline + discBoost, health = stats.health + 2)
                title = "Mindful Reset"
                desc = "Twenty quiet minutes cleared mental clutter."
                delta = "+$happyBoost Happiness, +$discBoost Discipline"
            }
            ActivityAction.LIBRARY_STUDY -> {
                cat = EventCategory.MILESTONE
                val boost = if (state.traits.contains(LifeTrait.PRODIGY)) 5 else 3
                val smartsBoost = boost + if (hasRadio) 2 else 0
                val codingBoost = boost + if (hasRadio) 2 else 0
                val financeBoost = boost + if (hasLedger) 2 else 0
                stats = stats.copy(smarts = stats.smarts + smartsBoost, discipline = stats.discipline + 2)
                skills = skills.copy(coding = skills.coding + codingBoost, finance = skills.finance + financeBoost)
                title = "Deep Study Session"
                desc = "You worked through technical textbooks and market notes."
                delta = "+$smartsBoost Smarts, +$codingBoost Coding, +$financeBoost Finance"
            }
            ActivityAction.DOCTOR_VISIT -> {
                cat = EventCategory.HEALTH
                val bonusHeal = if (hasPedal) 4 else 0
                if (illnesses.isNotEmpty()) {
                    val cured = illnesses.first()
                    illnesses = illnesses.drop(1)
                    val heal = 14 + bonusHeal
                    stats = stats.copy(health = stats.health + heal, happiness = stats.happiness + 5)
                    cue = SoundCue.MILESTONE
                    title = "Treated $cured"
                    desc = "Medication and rest cleared your symptoms."
                    delta = "+$heal Health, -${formatMoney(actionCost, state.country.currencySymbol)}"
                } else {
                    val heal = 4 + bonusHeal
                    stats = stats.copy(health = stats.health + heal)
                    title = "Routine Physical"
                    desc = "Doctor confirmed your vitals are steady."
                    delta = "+$heal Health"
                }
            }
            ActivityAction.THERAPY_SESSION -> {
                cat = EventCategory.HEALTH
                val happyBoost = 14 + if (hasCrane) 4 else 0
                val discBoost = 4 + if (hasCrane) 2 else 0
                stats = stats.copy(happiness = stats.happiness + happyBoost, discipline = stats.discipline + discBoost)
                cue = SoundCue.MILESTONE
                title = "Counseling Breakthrough"
                desc = "You unpacked old stress patterns with a specialist."
                delta = "+$happyBoost Happiness, +$discBoost Discipline"
            }
            ActivityAction.SOCIAL_MEDIA_POST -> {
                cat = EventCategory.MINIGAME
                val viralRoll = stats.charisma + skills.arts + (if (hasTicket) 10 else 0) + r.nextInt(40)
                if (viralRoll >= 95) {
                    val gain = 8500L + r.nextInt(15000)
                    val viralPayout = localSalaryFromUsd(750.0, state.country)
                    followers += gain
                    fame = (fame + 9).coerceAtMost(100)
                    money += viralPayout
                    cue = SoundCue.MILESTONE
                    title = "Clip Went Viral!"
                    desc = "Your post surged across the feed."
                    delta = "+$gain followers, +9 Fame, +${formatMoney(viralPayout, state.country.currencySymbol)}"
                } else {
                    val gain = 180L + r.nextInt(450)
                    followers += gain
                    skills = skills.copy(arts = skills.arts + 2)
                    title = "Published New Post"
                    desc = "Steady engagement from your growing niche."
                    delta = "+$gain followers, +2 Arts"
                }
            }
            ActivityAction.LOTTERY_TICKET -> {
                cat = EventCategory.FINANCE
                val luckyEdge = if (state.traits.contains(LifeTrait.LUCKY)) 0.05f else 0.015f
                val roll = r.nextFloat()
                when {
                    roll < luckyEdge -> {
                        val jackpot = localFxFromUsd(50000.0, state.country)
                        money += jackpot
                        stats = stats.copy(happiness = stats.happiness + 25)
                        tokens += 1
                        cue = SoundCue.MILESTONE
                        title = "Lottery Jackpot!"
                        desc = "Every single number lined up!"
                        delta = "+${formatMoney(jackpot, state.country.currencySymbol)}, +1 Token"
                    }
                    roll < 0.22f -> {
                        val win = localFxFromUsd(120.0, state.country)
                        money += win
                        title = "Small Scratch Win"
                        desc = "Matched two bonus numbers."
                        delta = "+${formatMoney(win, state.country.currencySymbol)}"
                    }
                    else -> {
                        stats = stats.copy(happiness = stats.happiness - 1)
                        title = "Blank Ticket"
                        desc = "Better luck next draw."
                        delta = "-${formatMoney(actionCost, state.country.currencySymbol)}"
                    }
                }
            }
            ActivityAction.SMALL_CRIME -> {
                cat = EventCategory.CRIME
                val keyBonus = if (hasKey) 0.10f else 0f
                val successChance = 0.50f + (skills.streetSmarts / 250f) + (if (state.traits.contains(LifeTrait.REBEL)) 0.12f else 0f) + keyBonus
                if (r.nextFloat() < successChance) {
                    val loot = localCostFromUsd(350.0 + r.nextInt(650), state.country)
                    money += loot
                    skills = skills.copy(streetSmarts = skills.streetSmarts + 4)
                    stats = stats.copy(karma = stats.karma - 10)
                    title = "Clean Pickpocket"
                    desc = "Slipped away into the crowd unnoticed."
                    delta = "+${formatMoney(loot, state.country.currencySymbol)}, -10 Karma"
                } else {
                    prisonMonths = 12
                    criminalCount += 1
                    avatar = avatar.copy(outfit = OutfitStyle.PRISON_JUMPSUIT)
                    val moodHit = if (hasCrane) (20 * 0.6).roundToInt() else 20
                    stats = stats.copy(happiness = stats.happiness - moodHit, karma = stats.karma - 15)
                    cue = SoundCue.WARNING
                    title = "Arrested!"
                    desc = "Security caught you red-handed. Sentenced to 12 months."
                    delta = "12 mo Prison, -$moodHit Happiness"
                }
            }
            ActivityAction.BIG_HEIST -> {
                cat = EventCategory.CRIME
                val keyBonus = if (hasKey) 0.10f else 0f
                val successChance = 0.25f + (skills.streetSmarts / 200f) + (stats.smarts / 300f) + keyBonus
                if (r.nextFloat() < successChance) {
                    val loot = localFxFromUsd(45000.0 + r.nextInt(35000), state.country)
                    money += loot
                    skills = skills.copy(streetSmarts = skills.streetSmarts + 8)
                    stats = stats.copy(karma = stats.karma - 25, happiness = stats.happiness + 12)
                    cue = SoundCue.MILESTONE
                    title = "Vault Heist Pulled Off!"
                    desc = "Bypassed the alarms before dawn."
                    delta = "+${formatMoney(loot, state.country.currencySymbol)}, -25 Karma"
                } else {
                    prisonMonths = 36
                    criminalCount += 1
                    avatar = avatar.copy(outfit = OutfitStyle.PRISON_JUMPSUIT)
                    val moodHit = if (hasCrane) (30 * 0.6).roundToInt() else 30
                    stats = stats.copy(happiness = stats.happiness - moodHit, karma = stats.karma - 25)
                    cue = SoundCue.WARNING
                    title = "Heist Busted!"
                    desc = "Police surrounded the perimeter. Sentenced to 3 years."
                    delta = "36 mo Prison, -$moodHit Happiness"
                }
            }
            ActivityAction.VOLUNTEER -> {
                cat = EventCategory.RELATIONSHIP
                stats = stats.copy(karma = stats.karma + 12, happiness = stats.happiness + 8, charisma = stats.charisma + 2)
                cue = SoundCue.MILESTONE
                title = "Community Kitchen Shift"
                desc = "Helped organize supplies for local families."
                delta = "+12 Karma, +8 Happiness"
            }
            ActivityAction.VACATION -> {
                cat = EventCategory.HEALTH
                stats = stats.copy(happiness = stats.happiness + 20, health = stats.health + 6)
                cue = SoundCue.MILESTONE
                title = "Coastal Escape"
                desc = "Three days off-grid restored your spark."
                delta = "+20 Happiness, +6 Health"
            }
            else -> {
                cat = EventCategory.MINIGAME
                title = action.title
                desc = "Completed activity."
                delta = ""
            }
        }

        val entry = LifeEventEntry(
            id = UUID.randomUUID().toString(),
            ageMonths = state.ageMonths,
            ageLabel = state.formattedAge(),
            category = cat,
            title = title,
            description = desc,
            deltaSummary = delta
        )

        return SimulationResult(
            state = state.copy(
                stats = stats.clamped(),
                skills = skills.clamped(),
                money = money,
                peakNetWorth = max(state.peakNetWorth, money + state.totalAssetValue),
                activeIllnesses = illnesses,
                fame = fame,
                followers = followers,
                prisonMonthsRemaining = prisonMonths,
                criminalRecordCount = criminalCount,
                avatar = avatar,
                timeline = (listOf(entry) + state.timeline).take(150)
            ),
            tokensEarned = tokens,
            soundCue = cue
        )
    }

    fun applyForCareer(state: LifeState, template: CareerInfo, unlockAll: Boolean): SimulationResult {
        if (!state.isAlive || state.prisonMonthsRemaining > 0) return SimulationResult(state, 0, SoundCue.WARNING)
        val meetsEdu = unlockAll || state.education.rank >= template.minEducation.rank
        val meetsStats = unlockAll || (state.stats.smarts >= template.minSmarts && state.stats.charisma >= template.minCharisma)

        return if (meetsEdu && meetsStats) {
            val outfit = when (template.field) {
                "Medicine" -> OutfitStyle.SCRUBS
                "Finance", "Law", "Corporate" -> OutfitStyle.BLAZER
                "Arts & Media" -> OutfitStyle.HOODIE
                else -> OutfitStyle.CASUAL_TEE
            }
            val localizedSalary = localSalaryFromUsd(template.salaryAnnual, state.country)
            val entry = milestone(
                state.ageMonths,
                state.formattedAge(),
                "Hired: ${template.title}",
                "You landed a role in ${template.field} paying ${formatMoney(localizedSalary, state.country.currencySymbol)}/yr."
            )
            SimulationResult(
                state = state.copy(
                    currentCareer = template.copy(salaryAnnual = localizedSalary, performance = 70, monthsInRole = 0),
                    highestCareerTitle = if (state.highestCareerTitle == "Unemployed") template.title else state.highestCareerTitle,
                    avatar = state.avatar.copy(outfit = outfit),
                    timeline = (listOf(entry) + state.timeline).take(150)
                ),
                soundCue = SoundCue.MILESTONE
            )
        } else {
            val reason = if (!meetsEdu) "Requires ${template.minEducation.label}." else "Needs Smarts ${template.minSmarts}+ & Charisma ${template.minCharisma}+."
            val entry = milestone(state.ageMonths, state.formattedAge(), "Application Rejected", "${template.title}: $reason")
            SimulationResult(
                state = state.copy(timeline = (listOf(entry) + state.timeline).take(150)),
                soundCue = SoundCue.WARNING
            )
        }
    }

    fun enrollUniversity(state: LifeState, major: String, gradSchool: Boolean = false): SimulationResult {
        val cost = localCostFromUsd(if (gradSchool) 18000.0 else 12000.0, state.country)
        val scholarship = state.stats.smarts >= 80
        val actualCost = if (scholarship) 0.0 else cost
        if (state.money < actualCost) {
            val entry = milestone(state.ageMonths, state.formattedAge(), "Tuition Shortfall", "Need ${formatMoney(actualCost, state.country.currencySymbol)} to enroll.")
            return SimulationResult(state.copy(timeline = (listOf(entry) + state.timeline).take(150)), soundCue = SoundCue.WARNING)
        }
        val nextLevel = if (gradSchool) EducationLevel.GRAD_SCHOOL else EducationLevel.UNIVERSITY
        val desc = if (scholarship) "Awarded a merit scholarship for $major!" else "Enrolled in $major (${formatMoney(actualCost, state.country.currencySymbol)})."
        val entry = milestone(state.ageMonths, state.formattedAge(), "${nextLevel.label} Enrolled", desc)
        return SimulationResult(
            state = state.copy(
                money = state.money - actualCost,
                education = nextLevel,
                universityMajor = major,
                stats = state.stats.copy(smarts = state.stats.smarts + 8, happiness = state.stats.happiness + 6).clamped(),
                timeline = (listOf(entry) + state.timeline).take(150)
            ),
            soundCue = SoundCue.MILESTONE
        )
    }

    fun interactRelationship(
        state: LifeState,
        personId: String,
        action: String,
        seed: Int = Random.nextInt(),
        activeKeepsakes: Set<String> = emptySet()
    ): SimulationResult {
        val person = state.relationships.firstOrNull { it.id == personId } ?: return SimulationResult(state)
        if (!person.isAlive) return SimulationResult(state, soundCue = SoundCue.WARNING)
        val hasBell = activeKeepsakes.contains(MemoryKeepsakeIds.WOVEN_COLLAR_BELL)
        val r = Random(seed)
        var money = state.money
        var stats = state.stats
        var relationships = state.relationships
        var cue = SoundCue.TAP
        val msg: String

        when (action) {
            "spend_time" -> {
                val gain = 10 + if (hasBell) 3 else 0
                relationships = relationships.map { if (it.id == personId) it.copy(closeness = (it.closeness + gain).coerceAtMost(100)) else it }
                stats = stats.copy(happiness = stats.happiness + 6)
                msg = "Spent quality time with ${person.name} (+$gain closeness)."
            }
            "gift" -> {
                val giftCost = localCostFromUsd(250.0, state.country)
                if (money < giftCost) return SimulationResult(state, soundCue = SoundCue.WARNING)
                money -= giftCost
                val gain = 16 + if (hasBell) 3 else 0
                relationships = relationships.map { if (it.id == personId) it.copy(closeness = (it.closeness + gain).coerceAtMost(100)) else it }
                stats = stats.copy(happiness = stats.happiness + 5, karma = stats.karma + 3)
                cue = SoundCue.MILESTONE
                msg = "Surprised ${person.name} with a thoughtful gift (+$gain closeness)."
            }
            "propose" -> {
                if (person.closeness >= 70 && r.nextFloat() < 0.85f) {
                    relationships = relationships.map { if (it.id == personId) it.copy(role = RelationRole.SPOUSE, closeness = 100) else it }
                    stats = stats.copy(happiness = stats.happiness + 20)
                    cue = SoundCue.MILESTONE
                    msg = "${person.name} said YES! You are now married."
                } else {
                    relationships = relationships.map { if (it.id == personId) it.copy(closeness = (it.closeness - 18).coerceAtLeast(0)) else it }
                    stats = stats.copy(happiness = stats.happiness - 12)
                    cue = SoundCue.WARNING
                    msg = "${person.name} declined the proposal."
                }
            }
            "have_child" -> {
                val childName = (SimulationCatalog.firstNamesFemale + SimulationCatalog.firstNamesMale).random(r)
                val child = RelationshipPerson(
                    id = UUID.randomUUID().toString(),
                    name = "$childName ${state.lastName}",
                    role = RelationRole.CHILD,
                    ageMonths = 0,
                    closeness = 95,
                    generosity = 60
                )
                relationships = relationships + child
                stats = stats.copy(happiness = stats.happiness + 18)
                cue = SoundCue.MILESTONE
                msg = "Welcomed ${child.name} into the world!"
            }
            else -> {
                relationships = relationships.filterNot { it.id == personId }
                stats = stats.copy(happiness = stats.happiness - 8)
                msg = "Parted ways with ${person.name}."
            }
        }

        val entry = LifeEventEntry(
            id = UUID.randomUUID().toString(),
            ageMonths = state.ageMonths,
            ageLabel = state.formattedAge(),
            category = EventCategory.RELATIONSHIP,
            title = person.name,
            description = msg
        )
        return SimulationResult(
            state = state.copy(
                money = money,
                stats = stats.clamped(),
                relationships = relationships,
                timeline = (listOf(entry) + state.timeline).take(150)
            ),
            soundCue = cue
        )
    }

    fun meetSomeoneNew(state: LifeState, kind: String, seed: Int = Random.nextInt()): SimulationResult {
        val r = Random(seed)
        val first = (SimulationCatalog.firstNamesFemale + SimulationCatalog.firstNamesMale).random(r)
        val last = SimulationCatalog.lastNames.random(r)
        val newPerson = when (kind) {
            "pet" -> RelationshipPerson(
                id = UUID.randomUUID().toString(),
                name = SimulationCatalog.petNames.random(r),
                role = RelationRole.PET,
                ageMonths = 12,
                closeness = 90,
                generosity = 100
            )
            "romance" -> RelationshipPerson(
                id = UUID.randomUUID().toString(),
                name = "$first $last",
                role = RelationRole.PARTNER,
                ageMonths = (state.ageMonths + r.nextInt(-24, 25)).coerceAtLeast(18 * 12),
                closeness = 68 + r.nextInt(20),
                generosity = 50 + r.nextInt(40)
            )
            else -> RelationshipPerson(
                id = UUID.randomUUID().toString(),
                name = "$first $last",
                role = RelationRole.FRIEND,
                ageMonths = state.ageMonths,
                closeness = 62 + r.nextInt(25),
                generosity = 50 + r.nextInt(40)
            )
        }
        val entry = milestone(state.ageMonths, state.formattedAge(), "New ${newPerson.role.label}", "You connected with ${newPerson.name}.")
        return SimulationResult(
            state = state.copy(
                relationships = state.relationships + newPerson,
                stats = state.stats.copy(happiness = state.stats.happiness + 6).clamped(),
                timeline = (listOf(entry) + state.timeline).take(150)
            ),
            soundCue = SoundCue.MILESTONE
        )
    }

    fun buyAsset(state: LifeState, template: AssetItem): SimulationResult {
        val assetPrice = localAssetValue(template, state.country)
        val assetUpkeep = localAssetUpkeep(template, state.country)
        if (state.money < assetPrice) {
            val entry = milestone(state.ageMonths, state.formattedAge(), "Cannot Afford ${template.name}", "Requires ${formatMoney(assetPrice, state.country.currencySymbol)}.")
            return SimulationResult(state.copy(timeline = (listOf(entry) + state.timeline).take(150)), soundCue = SoundCue.WARNING)
        }
        val bought = template.copy(
            id = "${template.id}_${UUID.randomUUID().toString().take(6)}",
            value = assetPrice,
            annualUpkeep = assetUpkeep
        )
        val entry = milestone(state.ageMonths, state.formattedAge(), "Acquired ${template.name}", "Added to your asset portfolio (${formatMoney(assetPrice, state.country.currencySymbol)}).")
        return SimulationResult(
            state = state.copy(
                money = state.money - assetPrice,
                assets = state.assets + bought,
                stats = state.stats.copy(happiness = state.stats.happiness + 7).clamped(),
                timeline = (listOf(entry) + state.timeline).take(150)
            ),
            soundCue = SoundCue.MILESTONE
        )
    }

    fun sellAsset(state: LifeState, assetId: String): SimulationResult {
        val asset = state.assets.firstOrNull { it.id == assetId } ?: return SimulationResult(state)
        val entry = milestone(state.ageMonths, state.formattedAge(), "Sold ${asset.name}", "Netted ${formatMoney(asset.value, state.country.currencySymbol)}.")
        return SimulationResult(
            state = state.copy(
                money = state.money + asset.value,
                assets = state.assets.filterNot { it.id == assetId },
                timeline = (listOf(entry) + state.timeline).take(150)
            ),
            soundCue = SoundCue.MILESTONE
        )
    }

    fun emigrationMinNetWorthInDest(destination: CountryProfile): Double =
        roundForCurrency(annualCostOfLiving(destination) * 3.0, destination)

    fun emigrationMinNetWorthInCurrent(from: CountryProfile, destination: CountryProfile): Double =
        roundForCurrency(convertCurrency(emigrationMinNetWorthInDest(destination), destination, from), from)

    fun emigrationCostInCurrent(from: CountryProfile, destination: CountryProfile): Double =
        roundForCurrency(convertCurrency(annualCostOfLiving(destination) * 0.5, destination, from), from)

    fun emigrateToCountry(state: LifeState, destination: CountryProfile): SimulationResult {
        if (!state.isAlive || state.prisonMonthsRemaining > 0) {
            return SimulationResult(state, soundCue = SoundCue.WARNING)
        }
        if (state.ageYears < 18) {
            val entry = milestone(state.ageMonths, state.formattedAge(), "Relocation Blocked", "You must be at least 18 to move abroad.")
            return SimulationResult(state.copy(timeline = (listOf(entry) + state.timeline).take(150)), soundCue = SoundCue.WARNING)
        }
        if (destination.code.equals(state.country.code, ignoreCase = true)) {
            return SimulationResult(state, soundCue = SoundCue.TAP)
        }

        val minNetWorthDest = emigrationMinNetWorthInDest(destination)
        val currentNetWorthInDest = convertCurrency(state.netWorth, state.country, destination)
        val relocationFee = emigrationCostInCurrent(state.country, destination)

        if (currentNetWorthInDest < minNetWorthDest) {
            val reqText = formatMoney(emigrationMinNetWorthInCurrent(state.country, destination), state.country.currencySymbol)
            val entry = milestone(
                state.ageMonths,
                state.formattedAge(),
                "Cannot Emigrate to ${destination.name}",
                "Requires net worth of at least $reqText (3x destination COL)."
            )
            return SimulationResult(state.copy(timeline = (listOf(entry) + state.timeline).take(150)), soundCue = SoundCue.WARNING)
        }

        if (state.money < relocationFee) {
            val feeText = formatMoney(relocationFee, state.country.currencySymbol)
            val entry = milestone(
                state.ageMonths,
                state.formattedAge(),
                "Cannot Afford Move to ${destination.name}",
                "Need $feeText in liquid cash for relocation expenses."
            )
            return SimulationResult(state.copy(timeline = (listOf(entry) + state.timeline).take(150)), soundCue = SoundCue.WARNING)
        }

        val oldCountry = state.country
        val oldJobTitle = state.currentCareer?.title
        val convertedMoney = roundForCurrency(
            convertCurrency(state.money - relocationFee, oldCountry, destination),
            destination
        ).coerceAtLeast(0.0)
        val convertedAssets = state.assets.map { asset ->
            asset.copy(
                value = roundForCurrency(convertCurrency(asset.value, oldCountry, destination), destination).coerceAtLeast(1.0),
                annualUpkeep = roundForCurrency(convertCurrency(asset.annualUpkeep, oldCountry, destination), destination)
            )
        }
        val convertedNetWorth = convertedMoney + convertedAssets.sumOf { it.value }
        val convertedPeak = max(
            roundForCurrency(convertCurrency(state.peakNetWorth, oldCountry, destination), destination),
            convertedNetWorth
        )

        val feeText = formatMoney(relocationFee, oldCountry.currencySymbol)
        val newCashText = formatMoney(convertedMoney, destination.currencySymbol)
        val jobClause = if (oldJobTitle != null) " Resigned from $oldJobTitle." else ""
        val entry = milestone(
            state.ageMonths,
            state.formattedAge(),
            "Relocated to ${destination.name}",
            "Moved from ${oldCountry.name} (paid $feeText).$jobClause Cash converted to $newCashText."
        )

        return SimulationResult(
            state = state.copy(
                country = destination,
                money = convertedMoney,
                assets = convertedAssets,
                peakNetWorth = convertedPeak,
                currentCareer = null,
                stats = state.stats.copy(happiness = state.stats.happiness + 4).clamped(),
                timeline = (listOf(entry) + state.timeline).take(150)
            ),
            soundCue = SoundCue.MILESTONE
        )
    }

    private fun generateDecision(
        years: Int,
        career: CareerInfo?,
        country: CountryProfile,
        r: Random
    ): PendingDecision {
        val bonusText = formatMoney(localSalaryFromUsd(6500.0, country), country.currencySymbol)
        val walletText = formatMoney(localCostFromUsd(900.0, country), country.currencySymbol)
        return when {
            years in 7..17 -> PendingDecision(
                id = "school_contest",
                category = EventCategory.MILESTONE,
                title = "Regional Logic Olympiad",
                prompt = "Your teacher nominated you for an academic challenge with a cash prize.",
                choices = listOf(
                    DecisionChoice("enter", "Compete All-Out", "Tests Smarts & Coding skills", "Skill Check"),
                    DecisionChoice("skip", "Skip & Relax", "Focus on daily routine", "Safe")
                )
            )
            career != null && r.nextFloat() < 0.45f -> PendingDecision(
                id = "work_dilemma",
                category = EventCategory.CAREER,
                title = "Quarterly Ledger Shortcut",
                prompt = "A colleague suggests booking next quarter's contract early to inflate bonuses.",
                choices = listOf(
                    DecisionChoice("whistleblow", "Report to Compliance", "Protects Karma & Discipline", "High Karma"),
                    DecisionChoice("profit", "Take the Aggressive Bonus", "Chance at +$bonusText or audit fine", "High Risk")
                )
            )
            years >= 18 && r.nextFloat() < 0.5f -> PendingDecision(
                id = "viral_collab",
                category = EventCategory.MINIGAME,
                title = "Creator Spotlight Offer",
                prompt = "A rising media host invited you onto a live roundtable.",
                choices = listOf(
                    DecisionChoice("accept", "Join the Broadcast", "Tests Charisma & Persuasion for Fame", "Fame Check"),
                    DecisionChoice("decline", "Politely Decline", "Stay low-key", "Safe")
                )
            )
            else -> PendingDecision(
                id = "stranger_wallet",
                category = EventCategory.RELATIONSHIP,
                title = "Dropped Leather Wallet",
                prompt = "Outside a coffee shop, you spot a thick wallet resting by a bench.",
                choices = listOf(
                    DecisionChoice("return", "Track Down the Owner", "+Karma and possible reward", "Good"),
                    DecisionChoice("keep", "Pocket the Cash", "+$walletText, -Karma", "Shady")
                )
            )
        }
    }

    private fun milestone(ageMonths: Int, ageLabel: String, title: String, desc: String): LifeEventEntry =
        LifeEventEntry(
            id = UUID.randomUUID().toString(),
            ageMonths = ageMonths,
            ageLabel = ageLabel,
            category = EventCategory.MILESTONE,
            title = title,
            description = desc
        )

    fun formatMoney(amount: Double, symbol: String = "$"): String {
        val absVal = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            absVal >= 1_000_000_000_000.0 -> "$sign$symbol${String.format(Locale.US, "%.2f", absVal / 1_000_000_000_000.0)}T"
            absVal >= 1_000_000_000.0 -> "$sign$symbol${String.format(Locale.US, "%.2f", absVal / 1_000_000_000.0)}B"
            absVal >= 1_000_000.0 -> "$sign$symbol${String.format(Locale.US, "%.2f", absVal / 1_000_000.0)}M"
            absVal >= 10_000.0 -> "$sign$symbol${String.format(Locale.US, "%.1f", absVal / 1_000.0)}K"
            else -> "$sign$symbol${String.format(Locale.US, "%,d", absVal.roundToInt())}"
        }
    }
}
