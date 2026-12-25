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
        raisedAsOrphan: Boolean = false,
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

        val startAsOrphan = inheritedChild == null && raisedAsOrphan
        val family = mutableListOf<RelationshipPerson>()
        if (inheritedChild == null && !startAsOrphan) {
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
        } else if (startAsOrphan) {
            family.add(
                RelationshipPerson(
                    id = UUID.randomUUID().toString(),
                    name = "${SimulationCatalog.firstNamesFemale.random(r)} ${SimulationCatalog.lastNames.random(r)}",
                    role = RelationRole.FRIEND,
                    ageMonths = startAgeMonths,
                    closeness = 70,
                    generosity = 55
                )
            )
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
        val introDesc = if (generation == 1 && startAsOrphan) {
            "Born in ${country.name} and raised in a local orphanage (mandatory care until age 16). Pace set to ${timeStepMode.label}."
        } else if (generation == 1) {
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
                    ageLabel = LifeState.formatAgeLabel(startAgeMonths, timeStepMode),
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
            inheritedKeepsakes = parentLegacy?.inheritedKeepsakes.orEmpty().distinct(),
            activeTeenStoryId = if (startAgeMonths < TeenageStories.MAX_TEEN_AGE_YEARS * 12) {
                TeenageStories.pickRandomStoryId(r)
            } else {
                null
            },
            teenStoryChapter = 0,
            completedTeenStories = emptyList(),
            isOrphan = startAsOrphan,
            inOrphanage = startAsOrphan,
            market = if (parentLegacy != null && parentLegacy.market.initialized) {
                parentLegacy.market.copy(
                    pendingOrders = emptyList(),
                    dcaPlans = emptyList(),
                    advisor = null,
                    custodialApproved = false,
                    custodialRejectedAgeYears = -1,
                    activeInsiderTip = null,
                    stats = parentLegacy.market.stats.copy(
                        taxYear = startAgeMonths / 12,
                        shortTermGainsYearJpy = 0.0,
                        longTermGainsYearJpy = 0.0,
                        lossesYearJpy = 0.0
                    )
                )
            } else {
                MarketState()
            }
        )
        return MarketEngine.ensureInitialized(initialState, seed)
    }

    fun advanceStep(
        state: LifeState,
        godMode: Boolean,
        seed: Int = Random.nextInt(),
        bypassEvents: Boolean = false,
        activeKeepsakes: Set<String> = emptySet()
    ): SimulationResult {
        if (!state.isAlive) return SimulationResult(state, 0, SoundCue.WARNING)
        val migratedInput = MarketEngine.ensureInitialized(state, seed)
        val r = Random(seed)
        val stepMonths = if (
            state.ageMonths < 12 &&
            (state.timeStepMode == TimeStepMode.MONTHLY || state.timeStepMode == TimeStepMode.SEMESTER)
        ) {
            12 - state.ageMonths
        } else {
            state.timeStepMode.monthsPerStep
        }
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
        val hasTimecard = activeKeepsakes.contains(MemoryKeepsakeIds.STAMPED_TIMECARD)
        val hasSweatband = activeKeepsakes.contains(MemoryKeepsakeIds.FRAYED_SWEATBAND)
        val hasWrench = activeKeepsakes.contains(MemoryKeepsakeIds.OILED_SOCKET_WRENCH)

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
        val currentActiveTeenStoryId = if (
            state.activeTeenStoryId == null &&
            state.completedTeenStories.isEmpty() &&
            state.startedAtAgeMonths < TeenageStories.MAX_TEEN_AGE_YEARS * 12 &&
            newYears in TeenageStories.MIN_TEEN_AGE_YEARS..TeenageStories.MAX_TEEN_AGE_YEARS
        ) {
            TeenageStories.pickRandomStoryId(r)
        } else {
            state.activeTeenStoryId
        }

        var stats = state.stats
        var skills = state.skills
        var money = state.money
        var education = state.education
        var major = state.universityMajor
        var gpa = state.gpa
        var currentSchoolName = state.currentSchoolName
        var currentCampusTier = state.currentCampusTier
        var enrolledProgramLevel = state.enrolledProgramLevel
        var enrolledMajor = state.enrolledMajor
        var enrolledMonthsRemaining = state.enrolledMonthsRemaining
        var completedDegrees = state.completedDegrees
        var studentLoanBalance = state.studentLoanBalance
        var pendingSchoolStage = state.pendingSchoolStage
        var parentsPickSchoolId = state.parentsPickSchoolId
        var rejectedSchoolIds = state.rejectedSchoolIds
        var collegeParentsPickCampusId = state.collegeParentsPickCampusId
        var collegeParentsPickAgeYears = state.collegeParentsPickAgeYears
        var rejectedCollegeCampusIds = state.rejectedCollegeCampusIds
        var rejectedCollegeAgeYears = state.rejectedCollegeAgeYears
        var isOrphan = state.isOrphan
        var inOrphanage = state.inOrphanage
        var orphanageOptionalCare = state.orphanageOptionalCare
        var leftOrphanage = state.leftOrphanage
        var droppedOutFromStage = state.droppedOutFromStage
        var lastNetSalary = 0.0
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

        if (crossedBirthday && rejectedCollegeAgeYears != newYears) {
            rejectedCollegeCampusIds = emptyList()
            collegeParentsPickCampusId = null
            collegeParentsPickAgeYears = -1
        }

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

        // 2. Education progression, GPA & timed college degrees
        if (prisonMonths == 0) {
            val isActivelyInPreCollege = education == EducationLevel.ELEMENTARY ||
                education == EducationLevel.MIDDLE_SCHOOL ||
                (education == EducationLevel.HIGH_SCHOOL && newYears < 18 && droppedOutFromStage == null)
            val isActivelyInHigherEd = enrolledProgramLevel != null

            if (crossedBirthday && (isActivelyInPreCollege || isActivelyInHigherEd)) {
                val gpaTarget = (stats.smarts * 0.55 + stats.discipline * 0.45).roundToInt()
                val gpaShift = ((gpaTarget - gpa) * 0.25).roundToInt().coerceIn(-6, 6)
                gpa = (gpa + gpaShift + r.nextInt(-3, 4)).coerceIn(35, 100)

                if (isActivelyInPreCollege && currentSchoolName != null) {
                    val activeSchool = EducationSystem.allSchools.firstOrNull { it.name == currentSchoolName }
                    if (activeSchool != null && (activeSchool.smartsBonus > 0 || activeSchool.charismaBonus > 0)) {
                        stats = stats.copy(
                            smarts = stats.smarts + activeSchool.smartsBonus,
                            charisma = stats.charisma + activeSchool.charismaBonus
                        ).clamped()
                    }
                }
            }

            if (enrolledProgramLevel != null) {
                enrolledMonthsRemaining = max(0, enrolledMonthsRemaining - stepMonths)
                if (enrolledMonthsRemaining == 0) {
                    val gradStage = enrolledProgramLevel!!
                    val gradCampus = EducationSystem.allSchools.firstOrNull { it.name == currentSchoolName }
                    val degreeLabel = "${enrolledMajor ?: "General"} (${currentSchoolName ?: gradStage.label})"
                    education = gradStage
                    major = enrolledMajor
                    completedDegrees = (completedDegrees + degreeLabel).distinct()
                    stats = stats.copy(
                        smarts = stats.smarts + (gradCampus?.smartsBonus ?: 8),
                        charisma = stats.charisma + (gradCampus?.charismaBonus ?: 2),
                        happiness = stats.happiness + 10
                    ).clamped()
                    newEntries.add(
                        milestone(
                            newAgeMonths,
                            ageLabel,
                            "Graduated ${gradStage.label}",
                            "Earned your degree in $degreeLabel with GPA $gpa."
                        )
                    )
                    enrolledProgramLevel = null
                    enrolledMajor = null
                    tokensEarned += 1
                    cue = SoundCue.MILESTONE
                }
            }

            if (droppedOutFromStage == null && education != EducationLevel.DROPOUT) {
                val hasParentsNow = state.livingParents.isNotEmpty()
                if (newYears == 4 && education == EducationLevel.NONE) {
                    education = EducationLevel.PRESCHOOL
                    newEntries.add(milestone(newAgeMonths, ageLabel, "Started Preschool", "Your early curiosity begins to take shape."))
                    cue = SoundCue.MILESTONE
                } else if (newYears == 6 && education.rank < EducationLevel.ELEMENTARY.rank) {
                    if (inOrphanage || !hasParentsNow) {
                        val ward = EducationSystem.defaultPublicSchool(EducationLevel.ELEMENTARY)!!
                        education = EducationLevel.ELEMENTARY
                        currentSchoolName = ward.name
                        currentCampusTier = ward.tier.name
                        newEntries.add(milestone(newAgeMonths, ageLabel, "Entered Elementary School", "Assigned to ${ward.name} by the orphanage."))
                    } else if (bypassEvents) {
                        val pick = EducationSystem.pickParentsPreferredSchool(EducationLevel.ELEMENTARY, state, r)
                        education = EducationLevel.ELEMENTARY
                        currentSchoolName = pick.name
                        currentCampusTier = pick.tier.name
                        newEntries.add(milestone(newAgeMonths, ageLabel, "Entered Elementary School", "Enrolled at ${pick.name}."))
                    } else {
                        val pick = EducationSystem.pickParentsPreferredSchool(EducationLevel.ELEMENTARY, state, r)
                        pendingSchoolStage = EducationLevel.ELEMENTARY
                        parentsPickSchoolId = pick.id
                        rejectedSchoolIds = emptyList()
                        newEntries.add(milestone(newAgeMonths, ageLabel, "Elementary School Choice", "Pick your Elementary school. Parents' pick: ${pick.name}."))
                    }
                    cue = SoundCue.MILESTONE
                } else if (newYears == 12 && education.rank < EducationLevel.MIDDLE_SCHOOL.rank) {
                    if (inOrphanage || !hasParentsNow) {
                        val ward = EducationSystem.defaultPublicSchool(EducationLevel.MIDDLE_SCHOOL)!!
                        education = EducationLevel.MIDDLE_SCHOOL
                        currentSchoolName = ward.name
                        currentCampusTier = ward.tier.name
                        newEntries.add(milestone(newAgeMonths, ageLabel, "Entered Middle School", "Assigned to ${ward.name} by the orphanage."))
                    } else if (bypassEvents) {
                        val pick = EducationSystem.pickParentsPreferredSchool(EducationLevel.MIDDLE_SCHOOL, state, r)
                        education = EducationLevel.MIDDLE_SCHOOL
                        currentSchoolName = pick.name
                        currentCampusTier = pick.tier.name
                        newEntries.add(milestone(newAgeMonths, ageLabel, "Entered Middle School", "Enrolled at ${pick.name}."))
                    } else {
                        val pick = EducationSystem.pickParentsPreferredSchool(EducationLevel.MIDDLE_SCHOOL, state, r)
                        pendingSchoolStage = EducationLevel.MIDDLE_SCHOOL
                        parentsPickSchoolId = pick.id
                        rejectedSchoolIds = emptyList()
                        newEntries.add(milestone(newAgeMonths, ageLabel, "Middle School Choice", "Pick your Middle School. Parents' pick: ${pick.name}."))
                    }
                    cue = SoundCue.MILESTONE
                } else if (newYears == 15 && education.rank < EducationLevel.HIGH_SCHOOL.rank) {
                    if (inOrphanage || !hasParentsNow) {
                        val ward = EducationSystem.defaultPublicSchool(EducationLevel.HIGH_SCHOOL)!!
                        education = EducationLevel.HIGH_SCHOOL
                        currentSchoolName = ward.name
                        currentCampusTier = ward.tier.name
                        newEntries.add(milestone(newAgeMonths, ageLabel, "Entered High School", "Assigned to ${ward.name} by the orphanage."))
                    } else if (bypassEvents) {
                        val pick = EducationSystem.pickParentsPreferredSchool(EducationLevel.HIGH_SCHOOL, state, r)
                        education = EducationLevel.HIGH_SCHOOL
                        currentSchoolName = pick.name
                        currentCampusTier = pick.tier.name
                        newEntries.add(milestone(newAgeMonths, ageLabel, "Entered High School", "Enrolled at ${pick.name}."))
                    } else {
                        val pick = EducationSystem.pickParentsPreferredSchool(EducationLevel.HIGH_SCHOOL, state, r)
                        pendingSchoolStage = EducationLevel.HIGH_SCHOOL
                        parentsPickSchoolId = pick.id
                        rejectedSchoolIds = emptyList()
                        newEntries.add(milestone(newAgeMonths, ageLabel, "High School Choice", "Pick your High School. Parents' pick: ${pick.name}."))
                    }
                    cue = SoundCue.MILESTONE
                } else if (newYears == 18 && education == EducationLevel.HIGH_SCHOOL) {
                    newEntries.add(
                        LifeEventEntry(
                            id = UUID.randomUUID().toString(),
                            ageMonths = newAgeMonths,
                            ageLabel = ageLabel,
                            category = EventCategory.MILESTONE,
                            title = "Graduated High School",
                            description = "Apply for University in Occupation, or jump straight into the workforce."
                        )
                    )
                    cue = SoundCue.MILESTONE
                }
            }
        }

        // 3. Salary, Taxes, Living Cost & Career Progression
        if (career != null && prisonMonths == 0) {
            val netSalary = career.salaryAnnual * (1.0 - state.country.taxRate) * fractionOfYear
            lastNetSalary = netSalary
            money += netSalary
            val monthsNow = career.monthsInRole + stepMonths
            val timecardPerfBonus = if (hasTimecard && crossedBirthday) 2 else 0
            val perfDelta = (if (state.traits.contains(LifeTrait.WORKAHOLIC)) 4 else 1) + timecardPerfBonus + r.nextInt(-3, 5)
            val updatedPerf = (career.performance + perfDelta).coerceIn(10, 100)
            career = career.copy(monthsInRole = monthsNow, performance = updatedPerf)

            // Promotion check on anniversary
            val minPromoMonths = if (hasTimecard) 21 else 24
            if (crossedBirthday && updatedPerf >= 80 && monthsNow >= minPromoMonths) {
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
                    val raiseRate = if (hasTimecard) 0.07 else 0.05
                    val raise = (career.salaryAnnual * raiseRate).roundToInt().toDouble()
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

        // 4. Assets (Real Estate, Vehicles, Collectibles) + Live Market Engine Tick
        val minAssetValue = localFxFromUsd(100.0, migratedInput.country).coerceAtLeast(1.0)
        val updatedAssets = migratedInput.assets.map { asset ->
            val drift = when (asset.category) {
                AssetCategory.INVESTMENT -> 0.0 // Legacy investments migrated by MarketEngine.ensureInitialized
                AssetCategory.REAL_ESTATE -> (asset.annualYieldRate + (r.nextDouble() - 0.45) * 0.04) * fractionOfYear
                AssetCategory.VEHICLE -> {
                    val adjustedRate = if (hasWrench) (asset.annualYieldRate + 0.015).coerceAtMost(0.0) else asset.annualYieldRate
                    adjustedRate * fractionOfYear
                }
                AssetCategory.COLLECTIBLE -> 0.03 * fractionOfYear
            }
            val upkeepMult = if (hasWrench) 0.75 else 1.0
            money -= asset.annualUpkeep * upkeepMult * fractionOfYear
            val newVal = (asset.value * (1.0 + drift)).coerceAtLeast(minAssetValue)
            asset.copy(value = newVal)
        }
        val marketSeed = ((migratedInput.lifeId.hashCode() * 31) + newAgeMonths) * 31 + stepMonths
        val marketTick = MarketEngine.tick(
            state = migratedInput.copy(
                money = money,
                skills = skills,
                prisonMonthsRemaining = prisonMonths
            ),
            newAgeMonths = newAgeMonths,
            stepMonths = stepMonths,
            ageLabel = ageLabel,
            bypassEvents = bypassEvents,
            activeKeepsakes = activeKeepsakes,
            r = Random(marketSeed)
        )
        money = marketTick.moneyLocal
        newEntries.addAll(marketTick.events)
        if (marketTick.cue == SoundCue.WARNING) cue = SoundCue.WARNING
        else if (marketTick.cue == SoundCue.MILESTONE && cue != SoundCue.WARNING) cue = SoundCue.MILESTONE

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
                looks = stats.looks - (if (newYears > 55 && crossedBirthday && (!hasSweatband || newYears % 2 == 0)) 1 else 0)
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

        // 6b. Student Loan Interest & Auto-Repayment
        if (studentLoanBalance > 0.0) {
            studentLoanBalance += studentLoanBalance * EducationSystem.STUDENT_LOAN_ANNUAL_RATE * fractionOfYear
            if (lastNetSalary > 0.0 && enrolledProgramLevel == null && prisonMonths == 0) {
                val autoPayment = (lastNetSalary * 0.10).coerceAtMost(studentLoanBalance).coerceAtMost(money.coerceAtLeast(0.0))
                if (autoPayment > 0.0) {
                    money -= autoPayment
                    studentLoanBalance = (studentLoanBalance - autoPayment).coerceAtLeast(0.0)
                }
                if (studentLoanBalance < 1.0) {
                    studentLoanBalance = 0.0
                    newEntries.add(milestone(newAgeMonths, ageLabel, "Student Loan Paid Off", "You are officially debt-free!"))
                    cue = SoundCue.MILESTONE
                }
            }
        }

        // 6c. Orphanage status checks (mandatory until 16, optional until 22)
        val livingParentsNow = updatedRelationships.filter {
            it.isAlive && (it.role == RelationRole.MOTHER || it.role == RelationRole.FATHER)
        }
        var orphanageDecision: PendingDecision? = null
        if (!isOrphan && livingParentsNow.isEmpty() && state.startedAtAgeMonths < 18 * 12) {
            isOrphan = true
            if (newYears < EducationSystem.MANDATORY_ORPHANAGE_AGE) {
                inOrphanage = true
                orphanageOptionalCare = false
                leftOrphanage = false
                newEntries.add(
                    milestone(
                        newAgeMonths,
                        ageLabel,
                        "Placed in Orphanage",
                        "With no living parents, you entered mandatory orphanage care until age 16."
                    )
                )
                if (pendingSchoolStage != null) {
                    val ward = EducationSystem.defaultPublicSchool(pendingSchoolStage!!)
                    if (ward != null) {
                        education = pendingSchoolStage!!
                        currentSchoolName = ward.name
                        currentCampusTier = ward.tier.name
                    }
                    pendingSchoolStage = null
                    parentsPickSchoolId = null
                    rejectedSchoolIds = emptyList()
                }
                cue = SoundCue.WARNING
            } else if (newYears in EducationSystem.MANDATORY_ORPHANAGE_AGE until EducationSystem.MAX_ORPHANAGE_AGE && !inOrphanage && !leftOrphanage) {
                if (bypassEvents) {
                    inOrphanage = true
                    orphanageOptionalCare = true
                } else {
                    orphanageDecision = PendingDecision(
                        id = EducationSystem.DECISION_ORPHANAGE_LATE,
                        category = EventCategory.MILESTONE,
                        title = "No Living Parents Remaining",
                        prompt = "You are past the mandatory care age (16), but still under 22. Would you like to enter orphanage care or live independently?",
                        choices = listOf(
                            DecisionChoice("enter", "Enter Orphanage Care", "Capped at age 22; assigned public school only."),
                            DecisionChoice("independent", "Live Independently", "Step out on your own right now.")
                        )
                    )
                }
            }
        }
        if (newYears == EducationSystem.MANDATORY_ORPHANAGE_AGE && inOrphanage && !orphanageOptionalCare && !leftOrphanage) {
            if (bypassEvents) {
                orphanageOptionalCare = true
            } else if (orphanageDecision == null) {
                orphanageDecision = PendingDecision(
                    id = EducationSystem.DECISION_ORPHANAGE_16,
                    category = EventCategory.MILESTONE,
                    title = "Turning 16 in the Orphanage",
                    prompt = "Mandatory orphanage care ends at age 16. Do you want to stay until up to age 22, or leave now?",
                    choices = listOf(
                        DecisionChoice("stay", "Stay in Orphanage", "Safe housing until max age 22. You can leave anytime."),
                        DecisionChoice("leave", "Leave Now", "Start living independently at age 16.")
                    )
                )
            }
        }
        if (newYears >= EducationSystem.MAX_ORPHANAGE_AGE && inOrphanage) {
            inOrphanage = false
            orphanageOptionalCare = false
            leftOrphanage = true
            newEntries.add(
                milestone(
                    newAgeMonths,
                    ageLabel,
                    "Aged Out of Orphanage",
                    "At age 22, optional orphanage care reached its cap and you stepped out on your own."
                )
            )
            cue = SoundCue.MILESTONE
        }

        // 7. Mandatory Milestones/Stories (outside general quota) + Rolling 4-per-12mo General Events
        val prunedGeneralLog = state.generalDecisionMonthsLog.filter { newAgeMonths - it < 12 }
        val remainingGeneralQuota = (GeneralEvents.MAX_PER_12_MONTHS - prunedGeneralLog.size).coerceAtLeast(0)
        val isInSchoolNow = education == EducationLevel.ELEMENTARY ||
            education == EducationLevel.MIDDLE_SCHOOL ||
            (education == EducationLevel.HIGH_SCHOOL && newYears < 18 && droppedOutFromStage == null) ||
            enrolledProgramLevel != null
        val stateForStoryCheck = state.copy(
            activeStoryId = currentActiveStoryId,
            activeTeenStoryId = currentActiveTeenStoryId
        )

        val pendingDecision: PendingDecision?
        val pendingDecisionQueue: List<PendingDecision>
        val updatedGeneralLog: List<Int>
        val updatedRecentIds: List<String>

        if (bypassEvents) {
            pendingDecision = null
            pendingDecisionQueue = emptyList()
            updatedGeneralLog = prunedGeneralLog
            updatedRecentIds = state.recentDecisionIds
        } else if (state.pendingDecision == null && prisonMonths == 0) {
            val dueChildStory = ChildhoodStories.dueChapter(stateForStoryCheck, newYears)
            val dueTeenStory = if (dueChildStory == null) TeenageStories.dueChapter(stateForStoryCheck, newYears) else null
            val mandatoryDecisions = buildList {
                if (orphanageDecision != null) add(orphanageDecision)
                if (marketTick.insiderDecision != null) add(marketTick.insiderDecision)
                if (dueChildStory != null) add(ChildhoodStories.toPendingDecision(dueChildStory.first, dueChildStory.second))
                if (dueTeenStory != null) add(TeenageStories.toPendingDecision(dueTeenStory.first, dueTeenStory.second))
            }
            val generalCount = GeneralEvents.rollQuotaCountForStep(state.timeStepMode, remainingGeneralQuota, r)
            val rolledGeneral = GeneralEvents.pickGeneralEvents(
                years = newYears,
                careerField = career?.field,
                inSchool = isInSchoolNow,
                inPrison = false,
                recentIds = state.recentDecisionIds,
                count = generalCount,
                r = r
            )
            val combinedNewDecisions = mandatoryDecisions + rolledGeneral.map { GeneralEvents.toPendingDecision(it) }
            pendingDecision = combinedNewDecisions.firstOrNull()
            pendingDecisionQueue = combinedNewDecisions.drop(1)
            updatedGeneralLog = prunedGeneralLog + List(rolledGeneral.size) { newAgeMonths }
            updatedRecentIds = (state.recentDecisionIds + rolledGeneral.map { it.id }).takeLast(GeneralEvents.RECENT_COOLDOWN_SIZE)
        } else {
            pendingDecision = state.pendingDecision
            pendingDecisionQueue = state.pendingDecisionQueue
            updatedGeneralLog = prunedGeneralLog
            updatedRecentIds = state.recentDecisionIds
        }

        // 8. Achievements & Token Rewards
        val marketValueNowLocal = fromJpy(marketTick.market.totalValueJpy(), migratedInput.country)
        val netWorthNow = money + updatedAssets.sumOf { it.value } + marketValueNowLocal - studentLoanBalance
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
            pendingDecisionQueue = if (isAlive && !bypassEvents) pendingDecisionQueue else emptyList(),
            generalDecisionMonthsLog = updatedGeneralLog,
            recentDecisionIds = updatedRecentIds,
            activeStoryId = currentActiveStoryId,
            activeTeenStoryId = currentActiveTeenStoryId,
            gpa = gpa,
            currentSchoolName = currentSchoolName,
            currentCampusTier = currentCampusTier,
            enrolledProgramLevel = enrolledProgramLevel,
            enrolledMajor = enrolledMajor,
            enrolledMonthsRemaining = enrolledMonthsRemaining,
            completedDegrees = completedDegrees,
            studentLoanBalance = studentLoanBalance,
            pendingSchoolStage = if (isAlive) pendingSchoolStage else null,
            parentsPickSchoolId = parentsPickSchoolId,
            rejectedSchoolIds = rejectedSchoolIds,
            collegeParentsPickCampusId = collegeParentsPickCampusId,
            collegeParentsPickAgeYears = collegeParentsPickAgeYears,
            rejectedCollegeCampusIds = rejectedCollegeCampusIds,
            rejectedCollegeAgeYears = rejectedCollegeAgeYears,
            isOrphan = isOrphan,
            inOrphanage = inOrphanage,
            orphanageOptionalCare = orphanageOptionalCare,
            leftOrphanage = leftOrphanage,
            droppedOutFromStage = droppedOutFromStage,
            market = if (bypassEvents) marketTick.market.copy(activeInsiderTip = null) else marketTick.market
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
        val nextPending = state.pendingDecisionQueue.firstOrNull()
        val nextQueue = if (state.pendingDecisionQueue.isNotEmpty()) state.pendingDecisionQueue.drop(1) else emptyList()

        if (ChildhoodStories.isDecisionId(decision.id)) {
            val resolved = ChildhoodStories.resolveChoice(
                state = state,
                decisionId = decision.id,
                choiceId = choiceId,
                knownKeepsakeIds = knownKeepsakeIds
            ) ?: return SimulationResult(
                state.copy(pendingDecision = nextPending, pendingDecisionQueue = nextQueue),
                0,
                SoundCue.TAP
            )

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
                    pendingDecision = nextPending,
                    pendingDecisionQueue = nextQueue,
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

        if (TeenageStories.isDecisionId(decision.id)) {
            val resolved = TeenageStories.resolveChoice(
                state = state,
                decisionId = decision.id,
                choiceId = choiceId,
                knownKeepsakeIds = knownKeepsakeIds
            ) ?: return SimulationResult(
                state.copy(pendingDecision = nextPending, pendingDecisionQueue = nextQueue),
                0,
                SoundCue.TAP
            )

            val entry = LifeEventEntry(
                id = UUID.randomUUID().toString(),
                ageMonths = state.ageMonths,
                ageLabel = state.formattedAge(),
                category = EventCategory.MILESTONE,
                title = resolved.title,
                description = resolved.outcomeText,
                deltaSummary = resolved.deltaSummary
            )
            val newCompletedTeenStories = if (resolved.storyCompleted && state.activeTeenStoryId != null) {
                (state.completedTeenStories + state.activeTeenStoryId).distinct()
            } else {
                state.completedTeenStories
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
                    pendingDecision = nextPending,
                    pendingDecisionQueue = nextQueue,
                    activeTeenStoryId = if (resolved.storyCompleted) null else state.activeTeenStoryId,
                    teenStoryChapter = if (resolved.storyCompleted) 3 else state.teenStoryChapter + 1,
                    completedTeenStories = newCompletedTeenStories,
                    inheritedKeepsakes = newInheritedKeepsakes,
                    timeline = (listOf(entry) + state.timeline).take(150)
                ),
                tokensEarned = if (resolved.storyCompleted) 1 else 0,
                soundCue = SoundCue.MILESTONE,
                unlockedKeepsakeId = resolved.unlockedKeepsakeId
            )
        }

        if (decision.id == EducationSystem.DECISION_ORPHANAGE_16) {
            val stay = choiceId == "stay"
            val entry = milestone(
                state.ageMonths,
                state.formattedAge(),
                if (stay) "Stayed in Orphanage Care" else "Left Orphanage Care",
                if (stay) "You chose to stay in optional care (capped at age 22). You can leave anytime from Occupation."
                else "You stepped out of the orphanage at age 16 to build your own life."
            )
            return SimulationResult(
                state = state.copy(
                    pendingDecision = nextPending,
                    pendingDecisionQueue = nextQueue,
                    inOrphanage = stay,
                    orphanageOptionalCare = stay,
                    leftOrphanage = !stay,
                    stats = state.stats.copy(happiness = state.stats.happiness + if (stay) 2 else 4).clamped(),
                    timeline = (listOf(entry) + state.timeline).take(150)
                ),
                soundCue = SoundCue.MILESTONE
            )
        }

        if (decision.id == EducationSystem.DECISION_ORPHANAGE_LATE) {
            val enter = choiceId == "enter"
            val entry = milestone(
                state.ageMonths,
                state.formattedAge(),
                if (enter) "Entered Orphanage Care" else "Chose Independence",
                if (enter) "You entered optional orphanage care (capped at age 22)."
                else "You chose to live independently."
            )
            return SimulationResult(
                state = state.copy(
                    pendingDecision = nextPending,
                    pendingDecisionQueue = nextQueue,
                    inOrphanage = enter,
                    orphanageOptionalCare = enter,
                    leftOrphanage = !enter,
                    timeline = (listOf(entry) + state.timeline).take(150)
                ),
                soundCue = SoundCue.MILESTONE
            )
        }

        if (MarketEngine.isInsiderDecisionId(decision.id)) {
            val res = MarketEngine.resolveInsiderDecision(
                state = state.copy(pendingDecision = nextPending, pendingDecisionQueue = nextQueue),
                choiceId = choiceId,
                seed = seed
            )
            return res
        }

        if (MarketEngine.isInsiderDecisionId(decision.id)) {
            val res = MarketEngine.resolveInsiderDecision(
                state = state.copy(pendingDecision = nextPending, pendingDecisionQueue = nextQueue),
                choiceId = choiceId,
                seed = seed
            )
            return res
        }

        if (GeneralEvents.isDecisionId(decision.id)) {
            val resolved = GeneralEvents.resolveChoice(
                state = state,
                decisionId = decision.id,
                choiceId = choiceId,
                activeKeepsakes = activeKeepsakes
            ) ?: return SimulationResult(
                state.copy(pendingDecision = nextPending, pendingDecisionQueue = nextQueue),
                0,
                SoundCue.TAP
            )

            val entry = LifeEventEntry(
                id = UUID.randomUUID().toString(),
                ageMonths = state.ageMonths,
                ageLabel = state.formattedAge(),
                category = resolved.category,
                title = resolved.title,
                description = resolved.outcomeText,
                deltaSummary = resolved.deltaSummary
            )
            val cue = when {
                resolved.tokensEarned > 0 || resolved.money > state.money || resolved.fame > state.fame -> SoundCue.MILESTONE
                resolved.money < state.money || resolved.stats.health < state.stats.health -> SoundCue.WARNING
                else -> SoundCue.TAP
            }
            return SimulationResult(
                state = state.copy(
                    stats = resolved.stats,
                    skills = resolved.skills,
                    money = resolved.money,
                    peakNetWorth = max(state.peakNetWorth, resolved.money + state.totalAssetValue),
                    fame = resolved.fame,
                    followers = resolved.followers,
                    gpa = resolved.gpa,
                    relationships = resolved.relationships,
                    pendingDecision = nextPending,
                    pendingDecisionQueue = nextQueue,
                    timeline = (listOf(entry) + state.timeline).take(150)
                ),
                tokensEarned = resolved.tokensEarned,
                soundCue = cue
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
                peakNetWorth = max(state.peakNetWorth, money + state.totalAssetValue),
                fame = fame,
                pendingDecision = nextPending,
                pendingDecisionQueue = nextQueue,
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
        val hasBoardingStub = activeKeepsakes.contains(MemoryKeepsakeIds.TORN_BOARDING_STUB)
        val hasCassette = activeKeepsakes.contains(MemoryKeepsakeIds.SCRATCHED_CASSETTE)
        val hasArcadeToken = activeKeepsakes.contains(MemoryKeepsakeIds.FADED_ARCADE_TOKEN)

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
                val luckyEdge = (if (state.traits.contains(LifeTrait.LUCKY)) 0.05f else 0.015f) + if (hasArcadeToken) 0.025f else 0f
                val smallWinThreshold = if (hasArcadeToken) 0.30f else 0.22f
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
                    roll < smallWinThreshold -> {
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
                val karmaGain = 12 + if (hasCassette) 4 else 0
                val happyGain = 8 + if (hasCassette) 4 else 0
                stats = stats.copy(karma = stats.karma + karmaGain, happiness = stats.happiness + happyGain, charisma = stats.charisma + 2)
                cue = SoundCue.MILESTONE
                title = "Community Kitchen Shift"
                desc = "Helped organize supplies for local families."
                delta = "+$karmaGain Karma, +$happyGain Happiness"
            }
            ActivityAction.VACATION -> {
                cat = EventCategory.HEALTH
                val happyGain = 20 + if (hasBoardingStub) 8 else 0
                stats = stats.copy(happiness = stats.happiness + happyGain, health = stats.health + 6)
                cue = SoundCue.MILESTONE
                title = "Coastal Escape"
                desc = "Three days off-grid restored your spark."
                delta = "+$happyGain Happiness, +6 Health"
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

    fun selectPreCollegeSchool(
        state: LifeState,
        schoolId: String,
        activeKeepsakes: Set<String> = emptySet(),
        seed: Int = Random.nextInt()
    ): SimulationResult {
        val stage = state.pendingSchoolStage ?: return SimulationResult(state, soundCue = SoundCue.WARNING)
        if (state.rejectedSchoolIds.contains(schoolId)) {
            return SimulationResult(state, soundCue = SoundCue.WARNING)
        }
        val chosen = EducationSystem.optionById(schoolId) ?: return SimulationResult(state, soundCue = SoundCue.WARNING)
        if (chosen.stage != stage) return SimulationResult(state, soundCue = SoundCue.WARNING)

        val livingParents = state.livingParents
        if (livingParents.isEmpty() || state.inOrphanage) {
            val ward = EducationSystem.defaultPublicSchool(stage) ?: chosen
            val entry = milestone(state.ageMonths, state.formattedAge(), "Enrolled: ${ward.name}", "Assigned by the orphanage.")
            return SimulationResult(
                state = state.copy(
                    education = stage,
                    currentSchoolName = ward.name,
                    currentCampusTier = ward.tier.name,
                    pendingSchoolStage = null,
                    parentsPickSchoolId = null,
                    rejectedSchoolIds = emptyList(),
                    timeline = (listOf(entry) + state.timeline).take(150)
                ),
                soundCue = SoundCue.MILESTONE
            )
        }

        val parentsPick = EducationSystem.optionById(state.parentsPickSchoolId)
            ?: EducationSystem.defaultPublicSchool(stage)!!
        val hasScholarship = EducationSystem.hasMeritScholarship(state.stats.smarts, activeKeepsakes)
        val breakdown = EducationSystem.computeApprovalBreakdown(state, chosen, parentsPick, hasScholarship)
        val approved = breakdown.isParentsPick || Random(seed).nextInt(100) < breakdown.chancePercent

        return if (approved) {
            val note = if (breakdown.isParentsPick) {
                "Enrolled in your parents' preferred school."
            } else {
                "Parents approved your choice (${breakdown.chancePercent}% approval chance)!"
            }
            val entry = milestone(state.ageMonths, state.formattedAge(), "Enrolled: ${chosen.name}", note)
            SimulationResult(
                state = state.copy(
                    education = stage,
                    currentSchoolName = chosen.name,
                    currentCampusTier = chosen.tier.name,
                    pendingSchoolStage = null,
                    parentsPickSchoolId = null,
                    rejectedSchoolIds = emptyList(),
                    stats = state.stats.copy(happiness = state.stats.happiness + if (breakdown.isParentsPick) 2 else 5).clamped(),
                    timeline = (listOf(entry) + state.timeline).take(150)
                ),
                soundCue = SoundCue.MILESTONE
            )
        } else {
            val updatedRelationships = state.relationships.map { rel ->
                if (rel.isAlive && (rel.role == RelationRole.MOTHER || rel.role == RelationRole.FATHER)) {
                    rel.copy(closeness = (rel.closeness - 2).coerceAtLeast(5))
                } else rel
            }
            val entry = LifeEventEntry(
                id = UUID.randomUUID().toString(),
                ageMonths = state.ageMonths,
                ageLabel = state.formattedAge(),
                category = EventCategory.MILESTONE,
                title = "Parents Declined ${chosen.name}",
                description = "Approval roll failed (${breakdown.chancePercent}% chance). Pick a different school for this year."
            )
            SimulationResult(
                state = state.copy(
                    rejectedSchoolIds = (state.rejectedSchoolIds + chosen.id).distinct(),
                    relationships = updatedRelationships,
                    stats = state.stats.copy(happiness = state.stats.happiness - 3).clamped(),
                    timeline = (listOf(entry) + state.timeline).take(150)
                ),
                soundCue = SoundCue.WARNING
            )
        }
    }

    fun ensureCollegeParentsPick(
        state: LifeState,
        gradSchool: Boolean,
        seed: Int = state.lifeId.hashCode() + state.ageYears * 31 + if (gradSchool) 7 else 0
    ): SchoolOption {
        val stage = if (gradSchool) EducationLevel.GRAD_SCHOOL else EducationLevel.UNIVERSITY
        val existing = EducationSystem.optionById(state.collegeParentsPickCampusId)
        if (existing != null && existing.stage == stage && state.collegeParentsPickAgeYears == state.ageYears) {
            return existing
        }
        return EducationSystem.pickParentsPreferredSchool(stage, state, Random(seed))
    }

    fun campusNetTuitionLocal(
        campus: SchoolOption,
        country: CountryProfile,
        smarts: Int,
        activeKeepsakes: Set<String>
    ): Pair<Double, Boolean> {
        val scholarship = EducationSystem.hasMeritScholarship(smarts, activeKeepsakes)
        if (scholarship) return 0.0 to true
        val base = localCostFromUsd(campus.tuitionUsd, country)
        val discounted = if (activeKeepsakes.contains(MemoryKeepsakeIds.LUCKY_EXAM_PENCIL)) {
            roundForCurrency(base * 0.8, country)
        } else base
        return discounted to false
    }

    fun enrollHigherEducation(
        state: LifeState,
        campusId: String,
        major: String,
        gradSchool: Boolean = false,
        funding: EnrollmentFunding,
        activeKeepsakes: Set<String> = emptySet(),
        seed: Int = Random.nextInt()
    ): SimulationResult {
        val stage = if (gradSchool) EducationLevel.GRAD_SCHOOL else EducationLevel.UNIVERSITY
        val campus = EducationSystem.optionById(campusId)
            ?: EducationSystem.optionsForStage(stage).first()
        val (netTuition, hasScholarship) = campusNetTuitionLocal(campus, state.country, state.stats.smarts, activeKeepsakes)
        val parentsPick = ensureCollegeParentsPick(state, gradSchool)
        val sym = state.country.currencySymbol

        val updatedRejected = if (state.rejectedCollegeAgeYears == state.ageYears) state.rejectedCollegeCampusIds else emptyList()

        if (funding == EnrollmentFunding.PARENTS) {
            if (state.livingParents.isEmpty()) {
                val entry = milestone(state.ageMonths, state.formattedAge(), "No Parental Backing", "Use Self-Pay, Scholarship, or Student Loan instead.")
                return SimulationResult(state.copy(timeline = (listOf(entry) + state.timeline).take(150)), soundCue = SoundCue.WARNING)
            }
            if (updatedRejected.contains(campus.id)) {
                return SimulationResult(state, soundCue = SoundCue.WARNING)
            }
            val breakdown = EducationSystem.computeApprovalBreakdown(state, campus, parentsPick, hasScholarship)
            val approved = breakdown.isParentsPick || Random(seed).nextInt(100) < breakdown.chancePercent
            if (!approved) {
                val updatedRelationships = state.relationships.map { rel ->
                    if (rel.isAlive && (rel.role == RelationRole.MOTHER || rel.role == RelationRole.FATHER)) {
                        rel.copy(closeness = (rel.closeness - 2).coerceAtLeast(5))
                    } else rel
                }
                val entry = LifeEventEntry(
                    id = UUID.randomUUID().toString(),
                    ageMonths = state.ageMonths,
                    ageLabel = state.formattedAge(),
                    category = EventCategory.MILESTONE,
                    title = "Parents Declined ${campus.name}",
                    description = "Approval failed (${breakdown.chancePercent}%). Try another campus, Self-Pay, Scholarship, or Student Loan."
                )
                return SimulationResult(
                    state = state.copy(
                        collegeParentsPickCampusId = parentsPick.id,
                        collegeParentsPickAgeYears = state.ageYears,
                        rejectedCollegeCampusIds = (updatedRejected + campus.id).distinct(),
                        rejectedCollegeAgeYears = state.ageYears,
                        relationships = updatedRelationships,
                        stats = state.stats.copy(happiness = state.stats.happiness - 3).clamped(),
                        timeline = (listOf(entry) + state.timeline).take(150)
                    ),
                    soundCue = SoundCue.WARNING
                )
            }
        }

        val moneyAfter: Double
        val loanAfter: Double
        val fundingNote: String
        when (funding) {
            EnrollmentFunding.SCHOLARSHIP -> {
                if (!hasScholarship) {
                    val entry = milestone(state.ageMonths, state.formattedAge(), "Scholarship Unavailable", "Raise Smarts to qualify for a merit scholarship.")
                    return SimulationResult(state.copy(timeline = (listOf(entry) + state.timeline).take(150)), soundCue = SoundCue.WARNING)
                }
                moneyAfter = state.money
                loanAfter = state.studentLoanBalance
                fundingNote = "Awarded full merit scholarship for $major at ${campus.name}!"
            }
            EnrollmentFunding.SELF_PAY -> {
                if (state.money < netTuition) {
                    val entry = milestone(state.ageMonths, state.formattedAge(), "Tuition Shortfall", "Need ${formatMoney(netTuition, sym)} to self-pay.")
                    return SimulationResult(state.copy(timeline = (listOf(entry) + state.timeline).take(150)), soundCue = SoundCue.WARNING)
                }
                moneyAfter = state.money - netTuition
                loanAfter = state.studentLoanBalance
                fundingNote = "Self-paid ${formatMoney(netTuition, sym)} (no consent needed) for $major at ${campus.name}."
            }
            EnrollmentFunding.PARENTS -> {
                moneyAfter = state.money
                loanAfter = state.studentLoanBalance
                fundingNote = if (campus.id == parentsPick.id) {
                    "Parents covered tuition (${formatMoney(netTuition, sym)}) for their pick, ${campus.name}."
                } else {
                    "Parents approved and covered tuition (${formatMoney(netTuition, sym)}) for ${campus.name}."
                }
            }
            EnrollmentFunding.STUDENT_LOAN -> {
                moneyAfter = state.money
                loanAfter = state.studentLoanBalance + netTuition
                fundingNote = "Enrolled in $major at ${campus.name} with ${formatMoney(netTuition, sym)} student loan (4% APR)."
            }
            EnrollmentFunding.ORPHANAGE_WARD -> {
                val entry = milestone(state.ageMonths, state.formattedAge(), "Use Loan or Self-Pay", "Orphanage care does not cover college tuition.")
                return SimulationResult(state.copy(timeline = (listOf(entry) + state.timeline).take(150)), soundCue = SoundCue.WARNING)
            }
        }

        val entry = milestone(state.ageMonths, state.formattedAge(), "${stage.label} Enrolled", fundingNote)
        return SimulationResult(
            state = state.copy(
                money = moneyAfter,
                studentLoanBalance = loanAfter,
                enrolledProgramLevel = stage,
                enrolledMajor = major,
                enrolledMonthsRemaining = campus.durationMonths,
                currentSchoolName = campus.name,
                currentCampusTier = campus.tier.name,
                droppedOutFromStage = null,
                collegeParentsPickCampusId = parentsPick.id,
                collegeParentsPickAgeYears = state.ageYears,
                rejectedCollegeCampusIds = emptyList(),
                stats = state.stats.copy(smarts = state.stats.smarts + 2, happiness = state.stats.happiness + 6).clamped(),
                timeline = (listOf(entry) + state.timeline).take(150)
            ),
            soundCue = SoundCue.MILESTONE
        )
    }

    fun enrollUniversity(
        state: LifeState,
        major: String,
        gradSchool: Boolean = false,
        activeKeepsakes: Set<String> = emptySet()
    ): SimulationResult {
        val defaultCampusId = if (gradSchool) "grad_national" else "uni_national"
        val funding = if (EducationSystem.hasMeritScholarship(state.stats.smarts, activeKeepsakes)) {
            EnrollmentFunding.SCHOLARSHIP
        } else {
            EnrollmentFunding.SELF_PAY
        }
        return enrollHigherEducation(
            state = state,
            campusId = defaultCampusId,
            major = major,
            gradSchool = gradSchool,
            funding = funding,
            activeKeepsakes = activeKeepsakes
        )
    }

    fun studyHarder(
        state: LifeState,
        activeKeepsakes: Set<String> = emptySet(),
        seed: Int = Random.nextInt()
    ): SimulationResult {
        val isStudying = state.enrolledProgramLevel != null ||
            state.education == EducationLevel.ELEMENTARY ||
            state.education == EducationLevel.MIDDLE_SCHOOL ||
            (state.education == EducationLevel.HIGH_SCHOOL && state.ageYears < 18 && state.droppedOutFromStage == null)
        if (!state.isAlive || !isStudying) return SimulationResult(state, soundCue = SoundCue.WARNING)
        val hasRadio = activeKeepsakes.contains(MemoryKeepsakeIds.BRASS_CRYSTAL_RADIO)
        val gpaGain = Random(seed).nextInt(4, 8) + if (hasRadio) 2 else 0
        val newGpa = (state.gpa + gpaGain).coerceIn(35, 100)
        val entry = LifeEventEntry(
            id = UUID.randomUUID().toString(),
            ageMonths = state.ageMonths,
            ageLabel = state.formattedAge(),
            category = EventCategory.MILESTONE,
            title = "Studied Harder",
            description = "Put extra hours into homework and exam prep.",
            deltaSummary = "+$gpaGain GPA (now $newGpa), +2 Smarts, +2 Discipline"
        )
        return SimulationResult(
            state = state.copy(
                gpa = newGpa,
                stats = state.stats.copy(
                    smarts = state.stats.smarts + 2,
                    discipline = state.stats.discipline + 2,
                    happiness = state.stats.happiness - 2
                ).clamped(),
                timeline = (listOf(entry) + state.timeline).take(150)
            ),
            soundCue = SoundCue.TAP
        )
    }

    fun dropOutOfSchool(state: LifeState): SimulationResult {
        if (!state.isAlive || state.pendingSchoolStage != null) return SimulationResult(state, soundCue = SoundCue.WARNING)
        if (state.enrolledProgramLevel != null) {
            val droppedLabel = state.enrolledProgramLevel!!.label
            val entry = milestone(
                state.ageMonths,
                state.formattedAge(),
                "Dropped Out of $droppedLabel",
                "You withdrew from ${state.currentSchoolName ?: droppedLabel}. Any student loans remain active."
            )
            return SimulationResult(
                state = state.copy(
                    enrolledProgramLevel = null,
                    enrolledMajor = null,
                    enrolledMonthsRemaining = 0,
                    stats = state.stats.copy(happiness = state.stats.happiness - 4).clamped(),
                    timeline = (listOf(entry) + state.timeline).take(150)
                ),
                soundCue = SoundCue.WARNING
            )
        }
        if (state.education == EducationLevel.HIGH_SCHOOL && state.ageYears >= 16 && state.droppedOutFromStage == null) {
            val entry = milestone(
                state.ageMonths,
                state.formattedAge(),
                "Dropped Out of High School",
                "You left ${state.currentSchoolName ?: "High School"} early."
            )
            return SimulationResult(
                state = state.copy(
                    education = EducationLevel.DROPOUT,
                    droppedOutFromStage = EducationLevel.HIGH_SCHOOL,
                    currentSchoolName = null,
                    stats = state.stats.copy(happiness = state.stats.happiness - 4).clamped(),
                    timeline = (listOf(entry) + state.timeline).take(150)
                ),
                soundCue = SoundCue.WARNING
            )
        }
        return SimulationResult(state, soundCue = SoundCue.WARNING)
    }

    fun leaveOrphanageEarly(state: LifeState): SimulationResult {
        if (!state.inOrphanage || !state.orphanageOptionalCare || state.ageYears < EducationSystem.MANDATORY_ORPHANAGE_AGE) {
            return SimulationResult(state, soundCue = SoundCue.WARNING)
        }
        val entry = milestone(
            state.ageMonths,
            state.formattedAge(),
            "Left Orphanage Early",
            "You moved out of optional orphanage care to live independently."
        )
        return SimulationResult(
            state = state.copy(
                inOrphanage = false,
                orphanageOptionalCare = false,
                leftOrphanage = true,
                stats = state.stats.copy(happiness = state.stats.happiness + 4).clamped(),
                timeline = (listOf(entry) + state.timeline).take(150)
            ),
            soundCue = SoundCue.MILESTONE
        )
    }

    fun payOffStudentLoan(state: LifeState, amount: Double? = null): SimulationResult {
        if (!state.isAlive || state.studentLoanBalance <= 0.0 || state.money <= 0.0) {
            return SimulationResult(state, soundCue = SoundCue.WARNING)
        }
        val requested = amount ?: state.studentLoanBalance
        val paid = requested.coerceAtMost(state.studentLoanBalance).coerceAtMost(state.money).coerceAtLeast(0.0)
        if (paid <= 0.0) return SimulationResult(state, soundCue = SoundCue.WARNING)
        val remaining = (state.studentLoanBalance - paid).let { if (it < 1.0) 0.0 else it }
        val desc = if (remaining == 0.0) {
            "Paid ${formatMoney(paid, state.country.currencySymbol)} and cleared your student loan!"
        } else {
            "Paid ${formatMoney(paid, state.country.currencySymbol)} toward your loan. Remaining: ${formatMoney(remaining, state.country.currencySymbol)}."
        }
        val entry = milestone(state.ageMonths, state.formattedAge(), "Student Loan Payment", desc)
        return SimulationResult(
            state = state.copy(
                money = state.money - paid,
                studentLoanBalance = remaining,
                stats = state.stats.copy(happiness = state.stats.happiness + if (remaining == 0.0) 8 else 2).clamped(),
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
        val hasCassette = activeKeepsakes.contains(MemoryKeepsakeIds.SCRATCHED_CASSETTE)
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
                val minCloseness = if (hasCassette) 60 else 70
                val acceptChance = if (hasCassette) 1.0f else 0.85f
                if (person.closeness >= minCloseness && r.nextFloat() < acceptChance) {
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

    fun emigrationCostInCurrent(
        from: CountryProfile,
        destination: CountryProfile,
        activeKeepsakes: Set<String> = emptySet()
    ): Double {
        val feeMult = if (activeKeepsakes.contains(MemoryKeepsakeIds.TORN_BOARDING_STUB)) 0.35 else 0.5
        return roundForCurrency(convertCurrency(annualCostOfLiving(destination) * feeMult, destination, from), from)
    }

    fun emigrateToCountry(
        state: LifeState,
        destination: CountryProfile,
        activeKeepsakes: Set<String> = emptySet()
    ): SimulationResult {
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
        val relocationFee = emigrationCostInCurrent(state.country, destination, activeKeepsakes)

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
        val convertedLoan = if (state.studentLoanBalance > 0.0) {
            roundForCurrency(convertCurrency(state.studentLoanBalance, oldCountry, destination), destination)
        } else 0.0
        val convertedNetWorth = convertedMoney + convertedAssets.sumOf { it.value } - convertedLoan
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
                studentLoanBalance = convertedLoan,
                peakNetWorth = convertedPeak,
                currentCareer = null,
                stats = state.stats.copy(happiness = state.stats.happiness + 4).clamped(),
                timeline = (listOf(entry) + state.timeline).take(150)
            ),
            soundCue = SoundCue.MILESTONE
        )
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

    private data class MoneyTier(val threshold: Double, val suffix: String, val decimals: Int)

    private val moneyTiers = listOf(
        MoneyTier(1_000.0, "K", 1),
        MoneyTier(1_000_000.0, "M", 2),
        MoneyTier(1_000_000_000.0, "B", 2),
        MoneyTier(1_000_000_000_000.0, "T", 2),
        MoneyTier(1_000_000_000_000_000.0, "Quad", 2),
        MoneyTier(1e18, "Quin", 2),
        MoneyTier(1e21, "Sext", 2),
        MoneyTier(1e24, "Sept", 2),
        MoneyTier(1e27, "Oct", 2),
        MoneyTier(1e30, "Non", 2),
        MoneyTier(1e33, "Dec", 2),
        MoneyTier(1e36, "Undec", 2),
        MoneyTier(1e39, "Duodec", 2),
        MoneyTier(1e42, "Tredec", 2)
    )

    fun formatMoney(amount: Double, symbol: String = "$"): String {
        if (amount.isNaN()) return "${symbol}0"
        val sign = if (amount < 0.0) "-" else ""
        if (!amount.isFinite()) return "$sign${symbol}∞"
        val absVal = kotlin.math.abs(amount)
        if (absVal < 10_000.0) {
            return "$sign$symbol${String.format(Locale.US, "%,d", absVal.roundToInt())}"
        }
        var tierIdx = moneyTiers.indexOfLast { absVal >= it.threshold }.coerceAtLeast(0)
        while (tierIdx < moneyTiers.size) {
            val tier = moneyTiers[tierIdx]
            val scaled = absVal / tier.threshold
            val formatted = String.format(Locale.US, "%.${tier.decimals}f", scaled)
            val rounded = formatted.toDoubleOrNull() ?: scaled
            if (rounded >= 1000.0) {
                tierIdx += 1
                continue
            }
            return "$sign$symbol$formatted${tier.suffix}"
        }
        return "$sign$symbol${String.format(Locale.US, "%.2e", absVal)}"
    }

    fun formatTradeMoney(amount: Double, symbol: String = "$"): String {
        if (amount.isNaN()) return "${symbol}0.00000"
        val sign = if (amount < 0.0) "-" else ""
        if (!amount.isFinite()) return "$sign${symbol}∞"
        val absVal = kotlin.math.abs(amount)
        if (absVal >= 1_000_000.0) {
            return formatMoney(amount, symbol)
        }
        return "$sign$symbol${String.format(Locale.US, "%,.5f", absVal)}"
    }
}
