package com.example.domain.engine

import com.example.domain.model.BackgroundTier
import com.example.domain.model.EducationLevel
import com.example.domain.model.LifeState
import com.example.domain.model.MemoryKeepsakeIds
import kotlin.math.roundToInt
import kotlin.random.Random

enum class CampusTier(val label: String) {
    PUBLIC("Public"),
    MAGNET("Select"),
    PRIVATE("Private")
}

data class SchoolOption(
    val id: String,
    val name: String,
    val stage: EducationLevel,
    val tier: CampusTier,
    val tuitionUsd: Double,
    val durationMonths: Int,
    val smartsBonus: Int,
    val charismaBonus: Int,
    val description: String
)

data class ApprovalBreakdown(
    val isParentsPick: Boolean,
    val chancePercent: Int,
    val base: Int,
    val gpaBonus: Int,
    val closenessBonus: Int,
    val generosityBonus: Int,
    val scholarshipBonus: Int,
    val tuitionGapPenalty: Int
)

object EducationSystem {
    const val MANDATORY_ORPHANAGE_AGE = 16
    const val MAX_ORPHANAGE_AGE = 22
    const val STUDENT_LOAN_ANNUAL_RATE = 0.04
    const val DECISION_ORPHANAGE_16 = "orphanage_age_16"
    const val DECISION_ORPHANAGE_LATE = "orphanage_late_entry"

    val elementarySchools = listOf(
        SchoolOption(
            id = "elem_public",
            name = "Neighborhood Public Elementary",
            stage = EducationLevel.ELEMENTARY,
            tier = CampusTier.PUBLIC,
            tuitionUsd = 0.0,
            durationMonths = 72,
            smartsBonus = 0,
            charismaBonus = 0,
            description = "Free local school with a balanced routine."
        ),
        SchoolOption(
            id = "elem_magnet",
            name = "Civic Magnet Elementary",
            stage = EducationLevel.ELEMENTARY,
            tier = CampusTier.MAGNET,
            tuitionUsd = 1200.0,
            durationMonths = 72,
            smartsBonus = 1,
            charismaBonus = 0,
            description = "Project-focused classes (+1 Smarts/yr)."
        ),
        SchoolOption(
            id = "elem_private",
            name = "Oakridge Prep Academy",
            stage = EducationLevel.ELEMENTARY,
            tier = CampusTier.PRIVATE,
            tuitionUsd = 4500.0,
            durationMonths = 72,
            smartsBonus = 2,
            charismaBonus = 1,
            description = "Small cohorts and tutors (+2 Smarts, +1 Charisma/yr)."
        )
    )

    val middleSchools = listOf(
        SchoolOption(
            id = "mid_public",
            name = "District Middle School",
            stage = EducationLevel.MIDDLE_SCHOOL,
            tier = CampusTier.PUBLIC,
            tuitionUsd = 0.0,
            durationMonths = 36,
            smartsBonus = 0,
            charismaBonus = 0,
            description = "Standard curriculum and neighborhood friends."
        ),
        SchoolOption(
            id = "mid_magnet",
            name = "Science & Arts Middle",
            stage = EducationLevel.MIDDLE_SCHOOL,
            tier = CampusTier.MAGNET,
            tuitionUsd = 2000.0,
            durationMonths = 36,
            smartsBonus = 1,
            charismaBonus = 0,
            description = "Lab workshops and debate clubs (+1 Smarts/yr)."
        ),
        SchoolOption(
            id = "mid_private",
            name = "Crestview Preparatory",
            stage = EducationLevel.MIDDLE_SCHOOL,
            tier = CampusTier.PRIVATE,
            tuitionUsd = 6000.0,
            durationMonths = 36,
            smartsBonus = 2,
            charismaBonus = 1,
            description = "Accelerated tracks and networking (+2 Smarts, +1 Charisma/yr)."
        )
    )

    val highSchools = listOf(
        SchoolOption(
            id = "hs_public",
            name = "Central Public High",
            stage = EducationLevel.HIGH_SCHOOL,
            tier = CampusTier.PUBLIC,
            tuitionUsd = 0.0,
            durationMonths = 36,
            smartsBonus = 0,
            charismaBonus = 0,
            description = "Free public high school with wide club variety."
        ),
        SchoolOption(
            id = "hs_magnet",
            name = "Regional Honors High",
            stage = EducationLevel.HIGH_SCHOOL,
            tier = CampusTier.MAGNET,
            tuitionUsd = 3000.0,
            durationMonths = 36,
            smartsBonus = 2,
            charismaBonus = 0,
            description = "Strong exam prep and science track (+2 Smarts/yr)."
        ),
        SchoolOption(
            id = "hs_private",
            name = "Sovereign Prep High",
            stage = EducationLevel.HIGH_SCHOOL,
            tier = CampusTier.PRIVATE,
            tuitionUsd = 9000.0,
            durationMonths = 36,
            smartsBonus = 3,
            charismaBonus = 2,
            description = "Elite college feeder (+3 Smarts, +2 Charisma/yr)."
        )
    )

    val universityCampuses = listOf(
        SchoolOption(
            id = "uni_community",
            name = "Metro Community College",
            stage = EducationLevel.UNIVERSITY,
            tier = CampusTier.PUBLIC,
            tuitionUsd = 6000.0,
            durationMonths = 48,
            smartsBonus = 6,
            charismaBonus = 1,
            description = "Affordable 4-year path with practical training."
        ),
        SchoolOption(
            id = "uni_national",
            name = "National State University",
            stage = EducationLevel.UNIVERSITY,
            tier = CampusTier.MAGNET,
            tuitionUsd = 12000.0,
            durationMonths = 48,
            smartsBonus = 9,
            charismaBonus = 3,
            description = "Balanced 4-year campus with broad alumni network."
        ),
        SchoolOption(
            id = "uni_elite",
            name = "Summit Elite Institute",
            stage = EducationLevel.UNIVERSITY,
            tier = CampusTier.PRIVATE,
            tuitionUsd = 26000.0,
            durationMonths = 48,
            smartsBonus = 13,
            charismaBonus = 5,
            description = "Prestigious 4-year campus with top graduate edge."
        )
    )

    val gradSchoolCampuses = listOf(
        SchoolOption(
            id = "grad_state",
            name = "State Graduate Center",
            stage = EducationLevel.GRAD_SCHOOL,
            tier = CampusTier.PUBLIC,
            tuitionUsd = 10000.0,
            durationMonths = 24,
            smartsBonus = 6,
            charismaBonus = 1,
            description = "Low-cost 2-year graduate program."
        ),
        SchoolOption(
            id = "grad_national",
            name = "National Research School",
            stage = EducationLevel.GRAD_SCHOOL,
            tier = CampusTier.MAGNET,
            tuitionUsd = 18000.0,
            durationMonths = 24,
            smartsBonus = 9,
            charismaBonus = 3,
            description = "Respected 2-year research and professional track."
        ),
        SchoolOption(
            id = "grad_elite",
            name = "Apex Global Graduate School",
            stage = EducationLevel.GRAD_SCHOOL,
            tier = CampusTier.PRIVATE,
            tuitionUsd = 36000.0,
            durationMonths = 24,
            smartsBonus = 14,
            charismaBonus = 6,
            description = "World-class 2-year fellowship and executive prestige."
        )
    )

    val allSchools: List<SchoolOption> =
        elementarySchools + middleSchools + highSchools + universityCampuses + gradSchoolCampuses

    fun optionsForStage(stage: EducationLevel): List<SchoolOption> = when (stage) {
        EducationLevel.ELEMENTARY -> elementarySchools
        EducationLevel.MIDDLE_SCHOOL -> middleSchools
        EducationLevel.HIGH_SCHOOL -> highSchools
        EducationLevel.UNIVERSITY -> universityCampuses
        EducationLevel.GRAD_SCHOOL -> gradSchoolCampuses
        else -> emptyList()
    }

    fun optionById(id: String?): SchoolOption? = id?.let { key -> allSchools.firstOrNull { it.id == key } }

    fun defaultPublicSchool(stage: EducationLevel): SchoolOption? =
        optionsForStage(stage).firstOrNull { it.tier == CampusTier.PUBLIC }

    fun pickParentsPreferredSchool(
        stage: EducationLevel,
        state: LifeState,
        r: Random
    ): SchoolOption {
        val options = optionsForStage(stage)
        val living = state.livingParents
        if (living.isEmpty() || options.size == 1) return options.first()
        val avgGen = living.map { it.generosity }.average()
        val avgClose = living.map { it.closeness }.average()
        val wealthProxy = avgGen * 0.65 + avgClose * 0.35
        return when {
            wealthProxy >= 78.0 -> if (r.nextFloat() < 0.65f) options[2] else options[1]
            wealthProxy >= 58.0 -> if (r.nextFloat() < 0.65f) options[1] else options[0]
            else -> options[0]
        }
    }

    fun pickParentsPreferredSchool(
        stage: EducationLevel,
        background: BackgroundTier
    ): SchoolOption {
        val options = optionsForStage(stage)
        return when (background) {
            BackgroundTier.AFFLUENT -> options[2]
            BackgroundTier.MIDDLE_CLASS -> options[1]
            BackgroundTier.MODEST -> options[0]
        }
    }

    fun hasMeritScholarship(
        smarts: Int,
        activeKeepsakes: Set<String>
    ): Boolean {
        val threshold = if (activeKeepsakes.contains(MemoryKeepsakeIds.LUCKY_EXAM_PENCIL)) 70 else 80
        return smarts >= threshold
    }

    fun computeApprovalBreakdown(
        state: LifeState,
        chosen: SchoolOption,
        parentsPick: SchoolOption,
        hasScholarship: Boolean
    ): ApprovalBreakdown {
        if (chosen.id == parentsPick.id) {
            return ApprovalBreakdown(
                isParentsPick = true,
                chancePercent = 100,
                base = 100,
                gpaBonus = 0,
                closenessBonus = 0,
                generosityBonus = 0,
                scholarshipBonus = 0,
                tuitionGapPenalty = 0
            )
        }
        val living = state.livingParents
        if (living.isEmpty()) {
            return ApprovalBreakdown(
                isParentsPick = false,
                chancePercent = 0,
                base = 0,
                gpaBonus = 0,
                closenessBonus = 0,
                generosityBonus = 0,
                scholarshipBonus = 0,
                tuitionGapPenalty = 0
            )
        }

        val avgCloseness = living.map { it.closeness }.average()
        val avgGenerosity = living.map { it.generosity }.average()
        val base = 30
        val gpaBonus = ((state.gpa - 60) * 0.5).roundToInt().coerceIn(-12, 20)
        val closenessBonus = ((avgCloseness - 50.0) * 0.4).roundToInt().coerceIn(-15, 20)
        val generosityBonus = ((avgGenerosity - 50.0) * 0.45).roundToInt().coerceIn(-15, 22)
        val scholarshipBonus = if (hasScholarship) 22 else 0
        val tuitionGapUsd = (chosen.tuitionUsd - parentsPick.tuitionUsd).coerceAtLeast(0.0)
        val tuitionGapPenalty = when {
            tuitionGapUsd <= 0.0 -> 0
            tuitionGapUsd <= 5_000.0 -> -10
            tuitionGapUsd <= 12_000.0 -> -20
            else -> -30
        }
        val chance = (base + gpaBonus + closenessBonus + generosityBonus + scholarshipBonus + tuitionGapPenalty)
            .coerceIn(5, 95)

        return ApprovalBreakdown(
            isParentsPick = false,
            chancePercent = chance,
            base = base,
            gpaBonus = gpaBonus,
            closenessBonus = closenessBonus,
            generosityBonus = generosityBonus,
            scholarshipBonus = scholarshipBonus,
            tuitionGapPenalty = tuitionGapPenalty
        )
    }

    fun isPreCollegeStage(stage: EducationLevel): Boolean =
        stage == EducationLevel.ELEMENTARY ||
            stage == EducationLevel.MIDDLE_SCHOOL ||
            stage == EducationLevel.HIGH_SCHOOL

    fun isHigherEdStage(stage: EducationLevel): Boolean =
        stage == EducationLevel.UNIVERSITY ||
            stage == EducationLevel.GRAD_SCHOOL
}
