package com.example.domain.model

import com.squareup.moshi.JsonClass

enum class WorkArrangement(val label: String, val stressMod: Int) {
    ONSITE("Onsite", 2),
    HYBRID("Hybrid", 0),
    REMOTE("Remote", -3)
}

enum class WorkLoad(val label: String, val perfDelta: Int, val stressDelta: Int) {
    SLACK("Slack", -3, -6),
    BALANCED("Balanced", 1, 2),
    GRIND("Grind", 5, 9)
}

enum class HiringHeat(val label: String, val payMult: Double, val interviewBonus: Int, val layoffChance: Float) {
    HOT("Hot", 1.08, 10, 0.008f),
    NORMAL("Normal", 1.00, 0, 0.020f),
    TIGHT("Tight", 0.94, -10, 0.055f)
}

@JsonClass(generateAdapter = true)
data class CareerHistoryEntry(
    val id: String,
    val title: String,
    val field: String,
    val employerName: String,
    val startAgeMonths: Int,
    val endAgeMonths: Int,
    val endReason: String,
    val peakSalaryAnnual: Double
)

@JsonClass(generateAdapter = true)
data class PartTimeJob(
    val id: String,
    val title: String,
    val employerName: String,
    val annualPayLocal: Double,
    val stressCost: Int = 5,
    val minAge: Int = 14,
    val monthsWorked: Int = 0,
    val performance: Int = 70
)

@JsonClass(generateAdapter = true)
data class FreelanceGig(
    val id: String,
    val title: String,
    val field: String,
    val payoutUsd: Double,
    val stressCost: Int = 6,
    val minSmarts: Int = 35,
    val minCharisma: Int = 25,
    val requiredMajor: String? = null
)

@JsonClass(generateAdapter = true)
data class CoworkerInfo(
    val id: String,
    val name: String,
    val roleTitle: String,
    val closeness: Int = 50,
    val isBoss: Boolean = false
)

@JsonClass(generateAdapter = true)
data class InterviewChoice(
    val label: String,
    val scoreDelta: Int
)

@JsonClass(generateAdapter = true)
data class PendingJobOffer(
    val templateId: String,
    val title: String,
    val field: String,
    val tier: Int,
    val employerName: String,
    val workArrangement: WorkArrangement,
    val offeredSalaryLocal: Double,
    val requiredMajor: String? = null,
    val minEducation: EducationLevel = EducationLevel.HIGH_SCHOOL,
    val minSmarts: Int = 40,
    val minCharisma: Int = 30,
    val requiresCleanRecord: Boolean = false,
    val minYearsExp: Int = 0,
    val stage: String = "INTERVIEW", // "INTERVIEW" or "OFFER"
    val questionPrompt: String = "",
    val choices: List<InterviewChoice> = emptyList(),
    val negotiated: Boolean = false,
    val interviewScore: Int = 0
)

@JsonClass(generateAdapter = true)
data class JobPosting(
    val id: String,
    val role: CareerInfo,
    val employerName: String,
    val workArrangement: WorkArrangement,
    val salaryLocal: Double,
    val isEligible: Boolean,
    val blockReason: String? = null,
    val majorMatched: Boolean = false
)
