package com.example.domain.model

enum class MemoryEra(val label: String, val ageRangeLabel: String) {
    CHILDHOOD("Childhood", "Ages 0 to 12"),
    TEENAGE("Teenage", "Ages 13 to 17")
}

object MemoryKeepsakeIds {
    // Childhood (Ages 0 to 12)
    const val BRASS_CRYSTAL_RADIO = "brass_crystal_radio"
    const val RED_PENCIL_LEDGER = "red_pencil_ledger"
    const val WOVEN_COLLAR_BELL = "woven_collar_bell"
    const val SCUFFED_CHROME_PEDAL = "scuffed_chrome_pedal"
    const val FADED_ORIGAMI_CRANE = "faded_origami_crane"
    const val CHIPPED_STAGE_TICKET = "chipped_stage_ticket"
    const val BENT_BRASS_KEY = "bent_brass_key"

    // Teenage (Ages 13 to 17)
    const val STAMPED_TIMECARD = "stamped_timecard"
    const val LUCKY_EXAM_PENCIL = "lucky_exam_pencil"
    const val FRAYED_SWEATBAND = "frayed_sweatband"
    const val TORN_BOARDING_STUB = "torn_boarding_stub"
    const val OILED_SOCKET_WRENCH = "oiled_socket_wrench"
    const val SCRATCHED_CASSETTE = "scratched_cassette"
    const val FADED_ARCADE_TOKEN = "faded_arcade_token"
}

data class MemoryKeepsake(
    val id: String,
    val storyId: String,
    val name: String,
    val storyTitle: String,
    val effectSummary: String,
    val era: MemoryEra = MemoryEra.CHILDHOOD
)

object MemoryKeepsakeCatalog {
    const val MAX_ACTIVE_SLOTS = 3

    val all: List<MemoryKeepsake> = listOf(
        // Childhood Memories
        MemoryKeepsake(
            id = MemoryKeepsakeIds.BRASS_CRYSTAL_RADIO,
            storyId = "tin_can_radio",
            name = "Brass Crystal Radio",
            storyTitle = "The Tin Can Radio",
            effectSummary = "Deep Study gives +2 Smarts & Coding. +10 on Logic Olympiad check.",
            era = MemoryEra.CHILDHOOD
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.RED_PENCIL_LEDGER,
            storyId = "corner_store_ledger",
            name = "Red Pencil Ledger",
            storyTitle = "The Corner Store Ledger",
            effectSummary = "+2.0% annual yield edge on Investments. Deep Study gives +2 Finance.",
            era = MemoryEra.CHILDHOOD
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.WOVEN_COLLAR_BELL,
            storyId = "stray_at_station",
            name = "Woven Collar Bell",
            storyTitle = "The Stray at the Station",
            effectSummary = "Closeness decays every other year. +3 Spend Time & Gift closeness. Softer grief (-10 Happiness).",
            era = MemoryEra.CHILDHOOD
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.SCUFFED_CHROME_PEDAL,
            storyId = "back_alley_bicycle",
            name = "Scuffed Chrome Pedal",
            storyTitle = "The Back-Alley Bicycle",
            effectSummary = "35% lower illness chance. -1 aging/illness Health drain. Clinic heals +4 extra Health.",
            era = MemoryEra.CHILDHOOD
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.FADED_ORIGAMI_CRANE,
            storyId = "paper_crane_promise",
            name = "Faded Origami Crane",
            storyTitle = "The Paper Crane Promise",
            effectSummary = "Meditate & Counseling give +4 Happiness & +2 Discipline. 40% lower prison/crime mood drain.",
            era = MemoryEra.CHILDHOOD
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.CHIPPED_STAGE_TICKET,
            storyId = "stage_behind_curtain",
            name = "Chipped Stage Ticket",
            storyTitle = "The Stage Behind the Curtain",
            effectSummary = "+10 on viral clip & Spotlight checks. +20% Fame royalties & follower growth.",
            era = MemoryEra.CHILDHOOD
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.BENT_BRASS_KEY,
            storyId = "midnight_shortcut",
            name = "Bent Brass Key",
            storyTitle = "The Midnight Shortcut",
            effectSummary = "+10% success on Pickpocket & Vault Heist. -10% audit risk on work shortcuts.",
            era = MemoryEra.CHILDHOOD
        ),
        // Teenage Memories
        MemoryKeepsake(
            id = MemoryKeepsakeIds.STAMPED_TIMECARD,
            storyId = "first_paycheck",
            name = "Stamped Timecard",
            storyTitle = "The First Paycheck",
            effectSummary = "+2 annual job performance gain, +2% merit raise (7%), and promotions unlock 3 mo earlier (21 mo).",
            era = MemoryEra.TEENAGE
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.LUCKY_EXAM_PENCIL,
            storyId = "cram_school_exam",
            name = "Lucky Exam Pencil",
            storyTitle = "The Cram School Exam",
            effectSummary = "Merit scholarship unlocks at Smarts 70+ (instead of 80+), and 20% off university tuition.",
            era = MemoryEra.TEENAGE
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.FRAYED_SWEATBAND,
            storyId = "locker_room_bench",
            name = "Frayed Sweatband",
            storyTitle = "The Locker Room Bench",
            effectSummary = "+2 Health/Strength/Looks & +1 Athletics on Gym Workouts. Looks decline every other year after 55.",
            era = MemoryEra.TEENAGE
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.TORN_BOARDING_STUB,
            storyId = "secondhand_passport_stamp",
            name = "Torn Boarding Stub",
            storyTitle = "The Secondhand Passport Stamp",
            effectSummary = "30% lower emigration relocation fee (0.35x COL). +8 extra Happiness on Weekend Retreats.",
            era = MemoryEra.TEENAGE
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.OILED_SOCKET_WRENCH,
            storyId = "garage_repair_project",
            name = "Oiled Socket Wrench",
            storyTitle = "The Garage Repair Project",
            effectSummary = "25% lower annual upkeep on owned assets, and 1.5% slower Vehicle depreciation per year.",
            era = MemoryEra.TEENAGE
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.SCRATCHED_CASSETTE,
            storyId = "rooftop_mixtape",
            name = "Scratched Cassette",
            storyTitle = "The Rooftop Mixtape",
            effectSummary = "+15% Proposal chance (unlocks at 60 closeness). +4 Happiness & +4 Karma on Community Service.",
            era = MemoryEra.TEENAGE
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.FADED_ARCADE_TOKEN,
            storyId = "arcade_token_jar",
            name = "Faded Arcade Token",
            storyTitle = "The Arcade Token Jar",
            effectSummary = "+2.5% Lottery jackpot & +8% scratch-win odds. +2 extra Happiness on Beach Dig finds.",
            era = MemoryEra.TEENAGE
        )
    )

    private val byIdMap: Map<String, MemoryKeepsake> = all.associateBy { it.id }

    fun byId(id: String): MemoryKeepsake? = byIdMap[id]

    fun byStoryId(storyId: String): MemoryKeepsake? = all.firstOrNull { it.storyId == storyId }
}
