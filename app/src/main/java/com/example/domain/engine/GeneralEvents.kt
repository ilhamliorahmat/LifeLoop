package com.example.domain.engine

import com.example.domain.model.DecisionChoice
import com.example.domain.model.EventCategory
import com.example.domain.model.LifeState
import com.example.domain.model.MemoryKeepsakeIds
import com.example.domain.model.PendingDecision
import com.example.domain.model.RelationRole
import com.example.domain.model.RpgStats
import com.example.domain.model.SkillSet
import com.example.domain.model.TimeStepMode
import kotlin.math.max
import kotlin.random.Random

data class GeneralChoiceEffect(
    val outcomeText: String,
    val health: Int = 0,
    val happiness: Int = 0,
    val smarts: Int = 0,
    val looks: Int = 0,
    val strength: Int = 0,
    val charisma: Int = 0,
    val karma: Int = 0,
    val discipline: Int = 0,
    val coding: Int = 0,
    val finance: Int = 0,
    val athletics: Int = 0,
    val arts: Int = 0,
    val persuasion: Int = 0,
    val streetSmarts: Int = 0,
    val fame: Int = 0,
    val followers: Long = 0L,
    val gpa: Int = 0,
    val cashUsd: Double = 0.0,
    val salaryCashUsd: Double = 0.0,
    val relationshipDelta: Int = 0,
    val tokens: Int = 0
)

data class GeneralChoiceTemplate(
    val id: String,
    val label: String,
    val hint: String,
    val riskTag: String = "",
    val effect: GeneralChoiceEffect
)

data class GeneralEventTemplate(
    val id: String,
    val minAgeYears: Int,
    val maxAgeYears: Int,
    val category: EventCategory,
    val title: String,
    val prompt: String,
    val choices: List<GeneralChoiceTemplate>,
    val requiresCareer: Boolean = false,
    val careerFields: Set<String> = emptySet(),
    val requiresSchool: Boolean = false,
    val allowInPrison: Boolean = false
)

data class GeneralResolution(
    val title: String,
    val category: EventCategory,
    val outcomeText: String,
    val deltaSummary: String,
    val stats: RpgStats,
    val skills: SkillSet,
    val money: Double,
    val fame: Int,
    val followers: Long,
    val gpa: Int,
    val relationships: List<com.example.domain.model.RelationshipPerson>,
    val tokensEarned: Int
)

object GeneralEvents {
    const val DECISION_PREFIX = "gen:"
    const val MAX_PER_12_MONTHS = 4
    const val RECENT_COOLDOWN_SIZE = 18

    val all: List<GeneralEventTemplate> by lazy {
        EarlyGeneralEvents.all + AdultGeneralEvents.all
    }

    private val byId: Map<String, GeneralEventTemplate> by lazy {
        all.associateBy { it.id }
    }

    fun isDecisionId(id: String): Boolean = id.startsWith(DECISION_PREFIX)

    fun extractEventId(decisionId: String): String = decisionId.removePrefix(DECISION_PREFIX)

    fun eventById(id: String): GeneralEventTemplate? = byId[id]

    fun eligibleEventsFor(
        years: Int,
        careerField: String?,
        inSchool: Boolean,
        inPrison: Boolean,
        excludeIds: Set<String>
    ): List<GeneralEventTemplate> {
        val pool = all.filter { ev ->
            years in ev.minAgeYears..ev.maxAgeYears &&
                (!ev.requiresCareer || careerField != null) &&
                (ev.careerFields.isEmpty() || (careerField != null && ev.careerFields.contains(careerField))) &&
                (!ev.requiresSchool || inSchool) &&
                (!inPrison || ev.allowInPrison)
        }
        val filtered = pool.filterNot { excludeIds.contains(it.id) }
        return if (filtered.isNotEmpty()) filtered else pool
    }

    fun rollQuotaCountForStep(
        mode: TimeStepMode,
        remainingQuota: Int,
        r: Random
    ): Int {
        if (remainingQuota <= 0) return 0
        val desired = when (mode) {
            TimeStepMode.MONTHLY -> if (r.nextFloat() < 0.34f) 1 else 0
            TimeStepMode.SEMESTER -> when {
                r.nextFloat() < 0.72f -> 2
                else -> 1
            }
            TimeStepMode.ANNUM -> when {
                r.nextFloat() < 0.75f -> 4
                else -> 3
            }
        }
        return desired.coerceAtMost(remainingQuota)
    }

    fun pickGeneralEvents(
        years: Int,
        careerField: String?,
        inSchool: Boolean,
        inPrison: Boolean,
        recentIds: List<String>,
        count: Int,
        r: Random
    ): List<GeneralEventTemplate> {
        if (count <= 0) return emptyList()
        val chosen = mutableListOf<GeneralEventTemplate>()
        val excluded = recentIds.toMutableSet()
        repeat(count) {
            val candidates = eligibleEventsFor(years, careerField, inSchool, inPrison, excluded)
            if (candidates.isEmpty()) return chosen
            val pick = candidates.random(r)
            chosen.add(pick)
            excluded.add(pick.id)
        }
        return chosen
    }

    fun toPendingDecision(template: GeneralEventTemplate): PendingDecision = PendingDecision(
        id = "$DECISION_PREFIX${template.id}",
        category = template.category,
        title = template.title,
        prompt = template.prompt,
        choices = template.choices.map { ch ->
            DecisionChoice(
                id = ch.id,
                label = ch.label,
                hint = ch.hint,
                riskTag = ch.riskTag
            )
        }
    )

    fun resolveChoice(
        state: LifeState,
        decisionId: String,
        choiceId: String,
        activeKeepsakes: Set<String>
    ): GeneralResolution? {
        val template = eventById(extractEventId(decisionId)) ?: return null
        val choice = template.choices.firstOrNull { it.id == choiceId } ?: template.choices.first()
        val e = choice.effect

        val hasRadio = activeKeepsakes.contains(MemoryKeepsakeIds.BRASS_CRYSTAL_RADIO)
        val hasTicket = activeKeepsakes.contains(MemoryKeepsakeIds.CHIPPED_STAGE_TICKET)
        val hasBell = activeKeepsakes.contains(MemoryKeepsakeIds.WOVEN_COLLAR_BELL)

        val smartsDelta = e.smarts + if (hasRadio && e.smarts > 0) 1 else 0
        val fameDelta = e.fame + if (hasTicket && e.fame > 0) 2 else 0
        val relDelta = e.relationshipDelta + if (hasBell && e.relationshipDelta > 0) 2 else 0

        val newStats = state.stats.copy(
            health = state.stats.health + e.health,
            happiness = state.stats.happiness + e.happiness,
            smarts = state.stats.smarts + smartsDelta,
            looks = state.stats.looks + e.looks,
            strength = state.stats.strength + e.strength,
            charisma = state.stats.charisma + e.charisma,
            karma = state.stats.karma + e.karma,
            discipline = state.stats.discipline + e.discipline
        ).clamped()

        val newSkills = state.skills.copy(
            coding = state.skills.coding + e.coding,
            finance = state.skills.finance + e.finance,
            athletics = state.skills.athletics + e.athletics,
            arts = state.skills.arts + e.arts,
            persuasion = state.skills.persuasion + e.persuasion,
            streetSmarts = state.skills.streetSmarts + e.streetSmarts
        ).clamped()

        val rawLocalCash = when {
            e.salaryCashUsd != 0.0 -> SimulationEngine.localSalaryFromUsd(kotlin.math.abs(e.salaryCashUsd), state.country) * if (e.salaryCashUsd < 0) -1.0 else 1.0
            e.cashUsd != 0.0 -> SimulationEngine.localCostFromUsd(kotlin.math.abs(e.cashUsd), state.country) * if (e.cashUsd < 0) -1.0 else 1.0
            else -> 0.0
        }
        val newMoney = max(0.0, state.money + rawLocalCash)
        val newFame = (state.fame + fameDelta).coerceIn(0, 100)
        val newFollowers = max(0L, state.followers + e.followers)
        val newGpa = (state.gpa + e.gpa).coerceIn(35, 100)

        val newRelationships = if (relDelta != 0 && state.relationships.isNotEmpty()) {
            state.relationships.map { rel ->
                if (rel.isAlive && rel.role != RelationRole.PET) {
                    rel.copy(closeness = (rel.closeness + relDelta).coerceIn(5, 100))
                } else rel
            }
        } else {
            state.relationships
        }

        val deltas = buildList {
            if (rawLocalCash != 0.0) {
                val sign = if (rawLocalCash > 0) "+" else "-"
                add("$sign${SimulationEngine.formatMoney(kotlin.math.abs(rawLocalCash), state.country.currencySymbol)}")
            }
            if (e.health != 0) add("${signed(e.health)} Health")
            if (e.happiness != 0) add("${signed(e.happiness)} Happiness")
            if (smartsDelta != 0) add("${signed(smartsDelta)} Smarts")
            if (e.looks != 0) add("${signed(e.looks)} Looks")
            if (e.strength != 0) add("${signed(e.strength)} Strength")
            if (e.charisma != 0) add("${signed(e.charisma)} Charisma")
            if (e.karma != 0) add("${signed(e.karma)} Karma")
            if (e.discipline != 0) add("${signed(e.discipline)} Discipline")
            if (e.gpa != 0) add("${signed(e.gpa)} GPA")
            if (e.coding != 0) add("${signed(e.coding)} Coding")
            if (e.finance != 0) add("${signed(e.finance)} Finance")
            if (e.athletics != 0) add("${signed(e.athletics)} Athletics")
            if (e.arts != 0) add("${signed(e.arts)} Arts")
            if (e.persuasion != 0) add("${signed(e.persuasion)} Persuasion")
            if (e.streetSmarts != 0) add("${signed(e.streetSmarts)} Street Smarts")
            if (fameDelta != 0) add("${signed(fameDelta)} Fame")
            if (e.followers != 0L) add("${signedLong(e.followers)} Followers")
            if (relDelta != 0) add("${signed(relDelta)} Closeness")
            if (e.tokens > 0) add("+${e.tokens} Token")
        }.joinToString(", ")

        return GeneralResolution(
            title = template.title,
            category = template.category,
            outcomeText = e.outcomeText,
            deltaSummary = deltas,
            stats = newStats,
            skills = newSkills,
            money = newMoney,
            fame = newFame,
            followers = newFollowers,
            gpa = newGpa,
            relationships = newRelationships,
            tokensEarned = e.tokens
        )
    }

    private fun signed(v: Int): String = if (v > 0) "+$v" else "$v"

    private fun signedLong(v: Long): String = if (v > 0L) "+$v" else "$v"

    fun choice(
        id: String,
        label: String,
        hint: String,
        riskTag: String = "",
        outcome: String,
        health: Int = 0,
        happiness: Int = 0,
        smarts: Int = 0,
        looks: Int = 0,
        strength: Int = 0,
        charisma: Int = 0,
        karma: Int = 0,
        discipline: Int = 0,
        coding: Int = 0,
        finance: Int = 0,
        athletics: Int = 0,
        arts: Int = 0,
        persuasion: Int = 0,
        streetSmarts: Int = 0,
        fame: Int = 0,
        followers: Long = 0L,
        gpa: Int = 0,
        cashUsd: Double = 0.0,
        salaryCashUsd: Double = 0.0,
        rel: Int = 0,
        tokens: Int = 0
    ): GeneralChoiceTemplate = GeneralChoiceTemplate(
        id = id,
        label = label,
        hint = hint,
        riskTag = riskTag,
        effect = GeneralChoiceEffect(
            outcomeText = outcome,
            health = health,
            happiness = happiness,
            smarts = smarts,
            looks = looks,
            strength = strength,
            charisma = charisma,
            karma = karma,
            discipline = discipline,
            coding = coding,
            finance = finance,
            athletics = athletics,
            arts = arts,
            persuasion = persuasion,
            streetSmarts = streetSmarts,
            fame = fame,
            followers = followers,
            gpa = gpa,
            cashUsd = cashUsd,
            salaryCashUsd = salaryCashUsd,
            relationshipDelta = rel,
            tokens = tokens
        )
    )
}
