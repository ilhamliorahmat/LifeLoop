package com.example.domain.model

import com.squareup.moshi.JsonClass

data class WalletState(
    val tokens: Int = 5,
    val shovelCharges: Int = 3,
    val maxShovelCharges: Int = 3,
    val shovelCooldownUntilEpochMs: Long = 0L,
    val timeMachineFreeUnlocked: Boolean = false,
    val godModeUnlocked: Boolean = false,
    val allCareersUnlocked: Boolean = false,
    val bypassEventsEnabled: Boolean = false,
    val unlockedKeepsakes: Set<String> = emptySet(),
    val activeKeepsakes: List<String> = emptyList()
)

data class AppSettings(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val darkModeEnabled: Boolean = false,
    val cheatConsoleUnlocked: Boolean = false,
    val timeMachineEnabled: Boolean = true
)

@JsonClass(generateAdapter = true)
data class LegacySummary(
    val lifeId: String,
    val fullName: String,
    val generation: Int,
    val countryName: String,
    val currencySymbol: String = "$",
    val ageYears: Int,
    val timeStepMode: TimeStepMode,
    val topCareer: String,
    val peakNetWorth: Double,
    val finalNetWorth: Double,
    val fame: Int,
    val karma: Int,
    val isCheatedRun: Boolean,
    val deathCause: String,
    val avatar: AvatarConfig,
    val createdAtMs: Long
)

data class TimeSnapshotSummary(
    val lifeId: String,
    val ageMonths: Int,
    val ageLabel: String,
    val netWorth: Double,
    val careerTitle: String,
    val health: Int,
    val happiness: Int
)

enum class ActivityAction(
    val title: String,
    val subtitle: String,
    val category: String,
    val costMoney: Double = 0.0
) {
    WORKOUT_MINIGAME("Gym Workout", "Play the interactive rep timing mini-game", "Mind & Body", 25.0),
    BEACH_MINIGAME("Beach Treasure Dig", "Dig the coast for loot & Tokens (uses Shovel)", "Mind & Body", 0.0),
    MEDITATE("Meditate & Journal", "Restore calm, boost discipline & happiness", "Mind & Body", 0.0),
    LIBRARY_STUDY("Deep Study", "Level up Smarts, Coding & Finance skills", "Mind & Body", 0.0),
    DOCTOR_VISIT("Clinic Checkup", "Treat active illnesses & check vitals", "Health", 180.0),
    THERAPY_SESSION("Counseling Session", "Heal trauma, stress & mood lows", "Health", 220.0),
    SOCIAL_MEDIA_POST("Post Viral Clip", "Grow followers, Arts skill & Fame", "Fame", 0.0),
    LOTTERY_TICKET("Buy Scratch Ticket", "Take a low-cost shot at a jackpot", "Risk", 20.0),
    SMALL_CRIME("Pickpocket", "Quick cash risk. Low reward, arrest danger", "Underworld", 0.0),
    BIG_HEIST("Vault Heist", "High stakes Street Smarts check", "Underworld", 0.0),
    VOLUNTEER("Community Service", "Boost Karma & social reputation", "Lifestyle", 0.0),
    VACATION("Weekend Retreat", "Big happiness recovery & stress reset", "Lifestyle", 1200.0)
}
