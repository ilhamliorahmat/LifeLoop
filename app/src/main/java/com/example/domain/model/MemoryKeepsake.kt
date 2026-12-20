package com.example.domain.model

object MemoryKeepsakeIds {
    const val BRASS_CRYSTAL_RADIO = "brass_crystal_radio"
    const val RED_PENCIL_LEDGER = "red_pencil_ledger"
    const val WOVEN_COLLAR_BELL = "woven_collar_bell"
    const val SCUFFED_CHROME_PEDAL = "scuffed_chrome_pedal"
    const val FADED_ORIGAMI_CRANE = "faded_origami_crane"
    const val CHIPPED_STAGE_TICKET = "chipped_stage_ticket"
    const val BENT_BRASS_KEY = "bent_brass_key"
}

data class MemoryKeepsake(
    val id: String,
    val storyId: String,
    val name: String,
    val storyTitle: String,
    val effectSummary: String
)

object MemoryKeepsakeCatalog {
    const val MAX_ACTIVE_SLOTS = 3

    val all: List<MemoryKeepsake> = listOf(
        MemoryKeepsake(
            id = MemoryKeepsakeIds.BRASS_CRYSTAL_RADIO,
            storyId = "tin_can_radio",
            name = "Brass Crystal Radio",
            storyTitle = "The Tin Can Radio",
            effectSummary = "Deep Study gives +2 Smarts & Coding. +10 on Logic Olympiad check."
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.RED_PENCIL_LEDGER,
            storyId = "corner_store_ledger",
            name = "Red Pencil Ledger",
            storyTitle = "The Corner Store Ledger",
            effectSummary = "+2.0% annual yield edge on Investments. Deep Study gives +2 Finance."
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.WOVEN_COLLAR_BELL,
            storyId = "stray_at_station",
            name = "Woven Collar Bell",
            storyTitle = "The Stray at the Station",
            effectSummary = "Closeness decays every other year. +3 Spend Time & Gift closeness. Softer grief (-10 Happiness)."
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.SCUFFED_CHROME_PEDAL,
            storyId = "back_alley_bicycle",
            name = "Scuffed Chrome Pedal",
            storyTitle = "The Back-Alley Bicycle",
            effectSummary = "35% lower illness chance. -1 aging/illness Health drain. Clinic heals +4 extra Health."
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.FADED_ORIGAMI_CRANE,
            storyId = "paper_crane_promise",
            name = "Faded Origami Crane",
            storyTitle = "The Paper Crane Promise",
            effectSummary = "Meditate & Counseling give +4 Happiness & +2 Discipline. 40% lower prison/crime mood drain."
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.CHIPPED_STAGE_TICKET,
            storyId = "stage_behind_curtain",
            name = "Chipped Stage Ticket",
            storyTitle = "The Stage Behind the Curtain",
            effectSummary = "+10 on viral clip & Spotlight checks. +20% Fame royalties & follower growth."
        ),
        MemoryKeepsake(
            id = MemoryKeepsakeIds.BENT_BRASS_KEY,
            storyId = "midnight_shortcut",
            name = "Bent Brass Key",
            storyTitle = "The Midnight Shortcut",
            effectSummary = "+10% success on Pickpocket & Vault Heist. -10% audit risk on work shortcuts."
        )
    )

    private val byIdMap: Map<String, MemoryKeepsake> = all.associateBy { it.id }

    fun byId(id: String): MemoryKeepsake? = byIdMap[id]

    fun byStoryId(storyId: String): MemoryKeepsake? = all.firstOrNull { it.storyId == storyId }
}
