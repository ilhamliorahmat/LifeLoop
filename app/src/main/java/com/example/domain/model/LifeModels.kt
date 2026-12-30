package com.example.domain.model

import com.squareup.moshi.JsonClass

enum class TimeStepMode(
    val monthsPerStep: Int,
    val label: String,
    val shortLabel: String,
    val description: String
) {
    MONTHLY(1, "Monthly", "1 mo", "12 ticks per year. High detail for mini-events, bills, and careers."),
    SEMESTER(6, "Per Semester", "6 mo", "2 ticks per year. Balanced pace across school and work."),
    ANNUM(12, "Annually", "1 yr", "1 tick per year. Classic fast-paced generational playthrough.")
}

enum class Gender(val label: String) {
    FEMALE("Female"),
    MALE("Male"),
    NON_BINARY("Non-Binary")
}

enum class BackgroundTier(val label: String, val startingCash: Double, val familySupportBonus: Int) {
    MODEST("Modest Roots", 250.0, 0),
    MIDDLE_CLASS("Middle Class", 2500.0, 5),
    AFFLUENT("Affluent Family", 25000.0, 12)
}

enum class LifeTrait(val label: String, val summary: String) {
    PRODIGY("Prodigy", "+15 Smarts & faster skill gain"),
    ATHLETE("Natural Athlete", "+15 Strength & Health resilience"),
    CHARMING("Silver Tongue", "+15 Charisma & relationship boost"),
    LUCKY("Charmed", "Better odds in investments, lottery & beach digs"),
    REBEL("Rulebreaker", "Higher crime payoff, lower starting karma"),
    WORKAHOLIC("Driven", "Faster promotions & bonus salary scaling"),
    RESILIENT("Iron Will", "Stronger recovery from illness & hardship")
}

enum class EducationLevel(val label: String, val rank: Int) {
    NONE("None", 0),
    PRESCHOOL("Preschool", 1),
    ELEMENTARY("Elementary School", 2),
    MIDDLE_SCHOOL("Middle School", 3),
    HIGH_SCHOOL("High School", 4),
    UNIVERSITY("University", 5),
    GRAD_SCHOOL("Graduate School", 6),
    DROPOUT("Left School", 2)
}

enum class EnrollmentFunding(val label: String) {
    SCHOLARSHIP("Scholarship"),
    SELF_PAY("Self-Pay"),
    PARENTS("Parents' Funding"),
    STUDENT_LOAN("Student Loan"),
    ORPHANAGE_WARD("Orphanage Ward")
}

enum class EventCategory(val label: String) {
    MILESTONE("Milestone"),
    CAREER("Career"),
    FINANCE("Finance"),
    RELATIONSHIP("Social"),
    HEALTH("Health"),
    CRIME("Crime"),
    MINIGAME("Activity"),
    SYSTEM("Chronicle")
}

enum class AssetCategory(val label: String) {
    REAL_ESTATE("Real Estate"),
    VEHICLE("Vehicle"),
    INVESTMENT("Investment"),
    COLLECTIBLE("Collectible")
}

enum class RelationRole(val label: String) {
    MOTHER("Mother"),
    FATHER("Father"),
    SIBLING("Sibling"),
    FRIEND("Friend"),
    PARTNER("Partner"),
    SPOUSE("Spouse"),
    CHILD("Child"),
    PET("Pet")
}

@JsonClass(generateAdapter = true)
data class CountryProfile(
    val code: String,
    val name: String,
    val currencySymbol: String,
    val taxRate: Double,
    val costOfLivingAnnual: Double,
    val healthcareRating: Int,
    val fxPercent: Double = 100.0,
    val salaryMult: Double = 1.0,
    val colMult: Double = 1.0
)

@JsonClass(generateAdapter = true)
data class RpgStats(
    val health: Int = 85,
    val happiness: Int = 80,
    val smarts: Int = 60,
    val looks: Int = 65,
    val strength: Int = 50,
    val charisma: Int = 55,
    val karma: Int = 50,
    val discipline: Int = 55
) {
    fun clamped(): RpgStats = copy(
        health = health.coerceIn(0, 100),
        happiness = happiness.coerceIn(0, 100),
        smarts = smarts.coerceIn(0, 100),
        looks = looks.coerceIn(0, 100),
        strength = strength.coerceIn(0, 100),
        charisma = charisma.coerceIn(0, 100),
        karma = karma.coerceIn(0, 100),
        discipline = discipline.coerceIn(0, 100)
    )
}

@JsonClass(generateAdapter = true)
data class SkillSet(
    val coding: Int = 10,
    val finance: Int = 10,
    val athletics: Int = 15,
    val arts: Int = 10,
    val persuasion: Int = 15,
    val streetSmarts: Int = 10
) {
    fun clamped(): SkillSet = copy(
        coding = coding.coerceIn(0, 100),
        finance = finance.coerceIn(0, 100),
        athletics = athletics.coerceIn(0, 100),
        arts = arts.coerceIn(0, 100),
        persuasion = persuasion.coerceIn(0, 100),
        streetSmarts = streetSmarts.coerceIn(0, 100)
    )
}

@JsonClass(generateAdapter = true)
data class CareerInfo(
    val id: String,
    val title: String,
    val field: String,
    val tier: Int,
    val salaryAnnual: Double,
    val performance: Int = 65,
    val monthsInRole: Int = 0,
    val minEducation: EducationLevel = EducationLevel.HIGH_SCHOOL,
    val minSmarts: Int = 40,
    val minCharisma: Int = 30,
    val requiredMajor: String? = null,
    val employerName: String = "",
    val workArrangement: WorkArrangement = WorkArrangement.ONSITE,
    val workload: WorkLoad = WorkLoad.BALANCED,
    val requiresCleanRecord: Boolean = false,
    val minYearsExp: Int = 0,
    val startedAgeMonths: Int = 0,
    val monthsSinceRaise: Int = 0,
    val warningActive: Boolean = false
)

@JsonClass(generateAdapter = true)
data class AssetItem(
    val id: String,
    val name: String,
    val category: AssetCategory,
    val value: Double,
    val annualYieldRate: Double,
    val annualUpkeep: Double,
    val condition: Int = 100
)

@JsonClass(generateAdapter = true)
data class RelationshipPerson(
    val id: String,
    val name: String,
    val role: RelationRole,
    val ageMonths: Int,
    val closeness: Int,
    val generosity: Int,
    val isAlive: Boolean = true
)

@JsonClass(generateAdapter = true)
data class LifeEventEntry(
    val id: String,
    val ageMonths: Int,
    val ageLabel: String,
    val category: EventCategory,
    val title: String,
    val description: String,
    val deltaSummary: String = ""
)

@JsonClass(generateAdapter = true)
data class DecisionChoice(
    val id: String,
    val label: String,
    val hint: String,
    val riskTag: String = ""
)

@JsonClass(generateAdapter = true)
data class PendingDecision(
    val id: String,
    val category: EventCategory,
    val title: String,
    val prompt: String,
    val choices: List<DecisionChoice>
)

@JsonClass(generateAdapter = true)
data class LifeStatPoint(
    val ageMonths: Int,
    val health: Int,
    val happiness: Int,
    val smarts: Int,
    val looks: Int,
    val netWorth: Double
)

@JsonClass(generateAdapter = true)
data class LifeState(
    val lifeId: String,
    val generation: Int,
    val parentLegacyName: String?,
    val firstName: String,
    val lastName: String,
    val gender: Gender,
    val country: CountryProfile,
    val timeStepMode: TimeStepMode,
    val ageMonths: Int,
    val startedAtAgeMonths: Int,
    val isAlive: Boolean = true,
    val deathCause: String? = null,
    val avatar: AvatarConfig,
    val stats: RpgStats,
    val skills: SkillSet,
    val traits: List<LifeTrait>,
    val money: Double,
    val peakNetWorth: Double,
    val education: EducationLevel,
    val universityMajor: String? = null,
    val gpa: Int = 78,
    val currentCareer: CareerInfo? = null,
    val highestCareerTitle: String = "Unemployed",
    val assets: List<AssetItem> = emptyList(),
    val relationships: List<RelationshipPerson> = emptyList(),
    val achievementsUnlocked: List<String> = emptyList(),
    val activeIllnesses: List<String> = emptyList(),
    val fame: Int = 0,
    val followers: Long = 0L,
    val prisonMonthsRemaining: Int = 0,
    val criminalRecordCount: Int = 0,
    val isCheatedRun: Boolean = false,
    val timeline: List<LifeEventEntry> = emptyList(),
    val statHistory: List<LifeStatPoint> = emptyList(),
    val pendingDecision: PendingDecision? = null,
    val activeStoryId: String? = null,
    val storyChapter: Int = 0,
    val completedStories: List<String> = emptyList(),
    val inheritedKeepsakes: List<String> = emptyList(),
    val activeTeenStoryId: String? = null,
    val teenStoryChapter: Int = 0,
    val completedTeenStories: List<String> = emptyList(),
    val currentSchoolName: String? = null,
    val currentCampusTier: String? = null,
    val enrolledProgramLevel: EducationLevel? = null,
    val enrolledMajor: String? = null,
    val enrolledMonthsRemaining: Int = 0,
    val completedDegrees: List<String> = emptyList(),
    val studentLoanBalance: Double = 0.0,
    val pendingSchoolStage: EducationLevel? = null,
    val parentsPickSchoolId: String? = null,
    val rejectedSchoolIds: List<String> = emptyList(),
    val collegeParentsPickCampusId: String? = null,
    val collegeParentsPickAgeYears: Int = -1,
    val rejectedCollegeCampusIds: List<String> = emptyList(),
    val rejectedCollegeAgeYears: Int = -1,
    val isOrphan: Boolean = false,
    val inOrphanage: Boolean = false,
    val orphanageOptionalCare: Boolean = false,
    val leftOrphanage: Boolean = false,
    val droppedOutFromStage: EducationLevel? = null,
    val pendingDecisionQueue: List<PendingDecision> = emptyList(),
    val generalDecisionMonthsLog: List<Int> = emptyList(),
    val recentDecisionIds: List<String> = emptyList(),
    val market: MarketState = MarketState(),
    val partTimeJob: PartTimeJob? = null,
    val workStress: Int = 0,
    val coworkers: List<CoworkerInfo> = emptyList(),
    val careerHistory: List<CareerHistoryEntry> = emptyList(),
    val retiredPensionAnnual: Double = 0.0,
    val isRetired: Boolean = false,
    val freelanceUsedThisYearAge: Int = -1,
    val freelanceCountThisYear: Int = 0,
    val highestCareerTier: Int = 0,
    val highestCareerSalary: Double = 0.0,
    val pendingJobOffer: PendingJobOffer? = null
) {
    val fullName: String get() = "$firstName $lastName"
    val ageYears: Int get() = ageMonths / 12
    val remainingMonths: Int get() = ageMonths % 12
    val marketPortfolioValueLocal: Double
        get() = market.totalValueJpy() * (100.0 / country.fxPercent.coerceAtLeast(0.01))
    val totalAssetValue: Double get() = assets.sumOf { it.value } + marketPortfolioValueLocal
    val netWorth: Double get() = money + totalAssetValue - studentLoanBalance
    val minRewindAgeMonths: Int get() = maxOf(startedAtAgeMonths, ageMonths - 60)
    val livingParents: List<RelationshipPerson>
        get() = relationships.filter { it.isAlive && (it.role == RelationRole.MOTHER || it.role == RelationRole.FATHER) }

    fun formattedAge(): String = formatAgeLabel(ageMonths, timeStepMode)

    companion object {
        private val MONTH_NAMES = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )

        fun formatAgeLabel(ageMonths: Int, mode: TimeStepMode): String {
            val years = ageMonths / 12
            val monthIndex = (ageMonths % 12).coerceIn(0, 11)
            return when (mode) {
                TimeStepMode.ANNUM -> "Year $years"
                TimeStepMode.SEMESTER -> if (monthIndex >= 6) {
                    "Year $years, ${MONTH_NAMES[monthIndex]} (S2)"
                } else {
                    "Year $years, ${MONTH_NAMES[monthIndex]} (S1)"
                }
                TimeStepMode.MONTHLY -> "Year $years, ${MONTH_NAMES[monthIndex]}"
            }
        }
    }
}
