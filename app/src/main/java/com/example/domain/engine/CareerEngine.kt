package com.example.domain.engine

import com.example.domain.model.CareerHistoryEntry
import com.example.domain.model.CareerInfo
import com.example.domain.model.CoworkerInfo
import com.example.domain.model.EducationLevel
import com.example.domain.model.EventCategory
import com.example.domain.model.FreelanceGig
import com.example.domain.model.HiringHeat
import com.example.domain.model.JobPosting
import com.example.domain.model.LifeEventEntry
import com.example.domain.model.LifeState
import com.example.domain.model.LifeTrait
import com.example.domain.model.MarketRegime
import com.example.domain.model.MemoryKeepsakeIds
import com.example.domain.model.OutfitStyle
import com.example.domain.model.PartTimeJob
import com.example.domain.model.PendingJobOffer
import com.example.domain.model.RpgStats
import com.example.domain.model.WorkArrangement
import com.example.domain.model.WorkLoad
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

data class RoleEligibility(
    val isEligible: Boolean,
    val majorMatched: Boolean,
    val blockReason: String?
)

data class CareerTickResult(
    val career: CareerInfo?,
    val partTimeJob: PartTimeJob?,
    val workStress: Int,
    val stats: RpgStats,
    val moneyLocal: Double,
    val netSalaryEarned: Double,
    val highestCareerTitle: String,
    val highestCareerTier: Int,
    val highestCareerSalary: Double,
    val careerHistory: List<CareerHistoryEntry>,
    val coworkers: List<CoworkerInfo>,
    val tokensEarned: Int,
    val events: List<LifeEventEntry>,
    val cue: SoundCue?
)

object CareerEngine {

    fun hiringHeat(regime: MarketRegime): HiringHeat = when (regime) {
        MarketRegime.EXPANSION, MarketRegime.BOOM_BUBBLE -> HiringHeat.HOT
        MarketRegime.RECOVERY, MarketRegime.STAGFLATION -> HiringHeat.NORMAL
        MarketRegime.RECESSION, MarketRegime.CRASH -> HiringHeat.TIGHT
    }

    /** Extracts every unique major earned across completedDegrees and legacy universityMajor. */
    fun earnedMajors(state: LifeState): Set<String> {
        val out = mutableSetOf<String>()
        state.universityMajor?.trim()?.takeIf { it.isNotEmpty() }?.let { out.add(it) }
        state.completedDegrees.forEach { raw ->
            val clean = raw.substringBefore(" (").trim()
            if (clean.isNotEmpty()) out.add(clean)
        }
        return out
    }

    fun totalYearsExperience(state: LifeState): Int {
        val historyMonths = state.careerHistory.sumOf { (it.endAgeMonths - it.startAgeMonths).coerceAtLeast(0) }
        val currentMonths = state.currentCareer?.monthsInRole ?: 0
        val ptMonths = (state.partTimeJob?.monthsWorked ?: 0) / 2
        return (historyMonths + currentMonths + ptMonths) / 12
    }

    fun checkEligibility(state: LifeState, role: CareerInfo, unlockAll: Boolean): RoleEligibility {
        val majors = earnedMajors(state)
        val majorMatched = role.requiredMajor == null || majors.contains(role.requiredMajor)
        if (unlockAll) return RoleEligibility(true, majorMatched, null)
        if (!state.isAlive) return RoleEligibility(false, majorMatched, "Inactive")
        if (state.prisonMonthsRemaining > 0) return RoleEligibility(false, majorMatched, "In prison")
        if (state.ageYears < 16) return RoleEligibility(false, majorMatched, "Age 16+ required")
        if (state.education.rank < role.minEducation.rank) {
            return RoleEligibility(false, majorMatched, "Needs ${role.minEducation.label}")
        }
        if (role.requiredMajor != null && !majorMatched) {
            return RoleEligibility(false, false, "Needs ${role.requiredMajor} degree")
        }
        if (role.requiresCleanRecord && state.criminalRecordCount > 0) {
            return RoleEligibility(false, majorMatched, "Clean record required")
        }
        val yearsExp = totalYearsExperience(state)
        if (yearsExp < role.minYearsExp) {
            return RoleEligibility(false, majorMatched, "Needs ${role.minYearsExp} yr exp")
        }
        if (state.stats.smarts < role.minSmarts) {
            return RoleEligibility(false, majorMatched, "Needs Smarts ${role.minSmarts}+")
        }
        if (state.stats.charisma < role.minCharisma) {
            return RoleEligibility(false, majorMatched, "Needs Charisma ${role.minCharisma}+")
        }
        return RoleEligibility(true, majorMatched, null)
    }

    /** Deterministically rotates ~20 full-time postings per (lifeId, ageMonths) across all 12 tracks. */
    fun rotatingFullTimeListings(state: LifeState, unlockAll: Boolean = false): List<JobPosting> {
        val seed = ((state.lifeId.hashCode() * 31) + state.ageMonths) * 31 + 701
        val r = Random(seed)
        val heat = hiringHeat(state.market.regime)

        val pickedRoles = mutableListOf<CareerInfo>()
        CareerCatalog.allFields.forEach { field ->
            val ladder = CareerCatalog.ladderForField(field)
            // Always surface at least 1 role per field (preferring entry/eligible tier) plus 1 rotating role
            val entry = ladder.first()
            val others = ladder.drop(1)
            val chosen = mutableListOf<CareerInfo>()
            chosen.add(if (r.nextDouble() < 0.72) entry else others.random(r))
            if (others.isNotEmpty() && r.nextDouble() < 0.75) {
                chosen.add(others.random(r))
            }
            pickedRoles.addAll(chosen.distinctBy { it.id })
        }

        return pickedRoles
            .distinctBy { it.id }
            .map { role ->
                val empPool = CareerCatalog.employersByField[role.field] ?: listOf("Civic Group")
                val employer = empPool[r.nextInt(empPool.size)]
                val variance = 0.94 + r.nextDouble() * 0.14
                val baseLocal = SimulationEngine.localSalaryFromUsd(role.salaryAnnual, state.country)
                val offerLocal = (baseLocal * heat.payMult * variance).coerceAtLeast(1.0)
                val elig = checkEligibility(state, role, unlockAll)
                JobPosting(
                    id = "${role.id}_${state.ageMonths}",
                    role = role,
                    employerName = employer,
                    workArrangement = role.workArrangement,
                    salaryLocal = offerLocal,
                    isEligible = elig.isEligible,
                    blockReason = elig.blockReason,
                    majorMatched = elig.majorMatched
                )
            }
            .sortedWith(compareByDescending<JobPosting> { it.isEligible }.thenBy { it.role.field }.thenBy { it.role.tier })
    }

    /** Deterministically rotates 6 part-time postings per (lifeId, ageMonths). */
    fun rotatingPartTimeListings(state: LifeState): List<PartTimeJob> {
        val seed = ((state.lifeId.hashCode() * 31) + state.ageMonths) * 31 + 919
        val r = Random(seed)
        return CareerCatalog.partTimeTemplates
            .shuffled(r)
            .take(6)
            .map { tpl ->
                val localPay = SimulationEngine.localSalaryFromUsd(tpl.annualPayLocal, state.country)
                tpl.copy(annualPayLocal = localPay)
            }
            .sortedBy { it.minAge }
    }

    fun startApplication(
        state: LifeState,
        posting: JobPosting,
        unlockAll: Boolean,
        seed: Int = Random.nextInt()
    ): SimulationResult {
        val elig = checkEligibility(state, posting.role, unlockAll)
        if (!elig.isEligible) {
            return SimulationResult(
                addEvent(state, EventCategory.CAREER, "Application Rejected", "${posting.role.title} at ${posting.employerName}: ${elig.blockReason ?: "Not eligible"}."),
                soundCue = SoundCue.WARNING
            )
        }
        val r = Random(seed)
        val q = CareerCatalog.questionForField(posting.role.field, r)
        val offer = PendingJobOffer(
            templateId = posting.role.id,
            title = posting.role.title,
            field = posting.role.field,
            tier = posting.role.tier,
            employerName = posting.employerName,
            workArrangement = posting.workArrangement,
            offeredSalaryLocal = posting.salaryLocal,
            requiredMajor = posting.role.requiredMajor,
            minEducation = posting.role.minEducation,
            minSmarts = posting.role.minSmarts,
            minCharisma = posting.role.minCharisma,
            requiresCleanRecord = posting.role.requiresCleanRecord,
            minYearsExp = posting.role.minYearsExp,
            stage = "INTERVIEW",
            questionPrompt = q.prompt,
            choices = q.choices
        )
        return SimulationResult(state.copy(pendingJobOffer = offer), soundCue = SoundCue.TAP)
    }

    fun answerInterview(
        state: LifeState,
        choiceIndex: Int,
        activeKeepsakes: Set<String> = emptySet(),
        seed: Int = Random.nextInt()
    ): SimulationResult {
        val offer = state.pendingJobOffer ?: return SimulationResult(state, soundCue = SoundCue.WARNING)
        if (offer.stage != "INTERVIEW") return SimulationResult(state, soundCue = SoundCue.WARNING)
        val choice = offer.choices.getOrNull(choiceIndex) ?: return SimulationResult(state, soundCue = SoundCue.WARNING)
        val r = Random(seed)
        val heat = hiringHeat(state.market.regime)
        val hasTimecard = activeKeepsakes.contains(MemoryKeepsakeIds.STAMPED_TIMECARD)
        val score = 48 + choice.scoreDelta +
            ((state.stats.charisma - 45) * 0.35).roundToInt() +
            ((state.stats.smarts - 45) * 0.25).roundToInt() +
            heat.interviewBonus +
            (if (hasTimecard) 8 else 0) +
            r.nextInt(-8, 12)
        if (score >= 58) {
            return SimulationResult(
                state.copy(pendingJobOffer = offer.copy(stage = "OFFER", interviewScore = score)),
                soundCue = SoundCue.MILESTONE
            )
        }
        val msg = "${offer.employerName} passed on your interview for ${offer.title}. Keep building stats or try another opening."
        return SimulationResult(
            addEvent(state.copy(pendingJobOffer = null), EventCategory.CAREER, "Interview Rejected", msg),
            soundCue = SoundCue.WARNING
        )
    }

    fun negotiateOffer(state: LifeState, seed: Int = Random.nextInt()): SimulationResult {
        val offer = state.pendingJobOffer ?: return SimulationResult(state, soundCue = SoundCue.WARNING)
        if (offer.stage != "OFFER" || offer.negotiated) return SimulationResult(state, soundCue = SoundCue.WARNING)
        val r = Random(seed)
        val heat = hiringHeat(state.market.regime)
        val roll = r.nextInt(100) + ((state.stats.charisma - 50) * 0.5).roundToInt() + heat.interviewBonus
        return when {
            roll >= 62 -> {
                val bumped = offer.offeredSalaryLocal * 1.10
                SimulationResult(
                    state.copy(pendingJobOffer = offer.copy(offeredSalaryLocal = bumped, negotiated = true)),
                    soundCue = SoundCue.MILESTONE
                )
            }
            roll >= 20 -> {
                SimulationResult(
                    addEvent(
                        state.copy(pendingJobOffer = offer.copy(negotiated = true)),
                        EventCategory.CAREER,
                        "Offer Held Firm",
                        "${offer.employerName} kept their original salary offer for ${offer.title}."
                    ),
                    soundCue = SoundCue.TAP
                )
            }
            else -> {
                SimulationResult(
                    addEvent(
                        state.copy(pendingJobOffer = null),
                        EventCategory.CAREER,
                        "Offer Rescinded",
                        "${offer.employerName} withdrew the ${offer.title} offer after pushy negotiation."
                    ),
                    soundCue = SoundCue.WARNING
                )
            }
        }
    }

    fun acceptOffer(state: LifeState, seed: Int = Random.nextInt()): SimulationResult {
        val offer = state.pendingJobOffer ?: return SimulationResult(state, soundCue = SoundCue.WARNING)
        if (offer.stage != "OFFER") return SimulationResult(state, soundCue = SoundCue.WARNING)

        val archived = archiveCurrentJob(state, "Switched Jobs")
        val newCareer = CareerInfo(
            id = offer.templateId,
            title = offer.title,
            field = offer.field,
            tier = offer.tier,
            salaryAnnual = offer.offeredSalaryLocal,
            performance = 70,
            monthsInRole = 0,
            minEducation = offer.minEducation,
            minSmarts = offer.minSmarts,
            minCharisma = offer.minCharisma,
            requiredMajor = offer.requiredMajor,
            employerName = offer.employerName,
            workArrangement = offer.workArrangement,
            workload = WorkLoad.BALANCED,
            requiresCleanRecord = offer.requiresCleanRecord,
            minYearsExp = offer.minYearsExp,
            startedAgeMonths = state.ageMonths
        )
        val (hTitle, hTier, hSal) = computeHighestCareer(state, newCareer)
        val coworkers = generateCoworkers(offer.field, seed)
        val updated = state.copy(
            currentCareer = newCareer,
            careerHistory = archived,
            coworkers = coworkers,
            isRetired = false,
            pendingJobOffer = null,
            highestCareerTitle = hTitle,
            highestCareerTier = hTier,
            highestCareerSalary = hSal,
            avatar = state.avatar.copy(outfit = outfitForField(offer.field))
        )
        val sym = state.country.currencySymbol
        return SimulationResult(
            addEvent(
                updated,
                EventCategory.CAREER,
                "Hired: ${offer.title}",
                "Joined ${offer.employerName} (${offer.workArrangement.label}) at ${SimulationEngine.formatMoney(offer.offeredSalaryLocal, sym)}/yr."
            ),
            soundCue = SoundCue.MILESTONE
        )
    }

    fun declineOffer(state: LifeState): SimulationResult =
        SimulationResult(state.copy(pendingJobOffer = null), soundCue = SoundCue.TAP)

    fun setWorkload(state: LifeState, workload: WorkLoad): SimulationResult {
        val job = state.currentCareer ?: return SimulationResult(state, soundCue = SoundCue.WARNING)
        return SimulationResult(state.copy(currentCareer = job.copy(workload = workload)), soundCue = SoundCue.TAP)
    }

    fun workHarder(state: LifeState, activeKeepsakes: Set<String> = emptySet()): SimulationResult {
        val job = state.currentCareer ?: return SimulationResult(state, soundCue = SoundCue.WARNING)
        if (!state.isAlive || state.prisonMonthsRemaining > 0) return SimulationResult(state, soundCue = SoundCue.WARNING)
        val hasTimecard = activeKeepsakes.contains(MemoryKeepsakeIds.STAMPED_TIMECARD)
        val perfGain = 7 + (if (hasTimecard) 3 else 0)
        val stressGain = if (job.workArrangement == WorkArrangement.REMOTE) 6 else 9
        val newPerf = (job.performance + perfGain).coerceIn(10, 100)
        val newStress = (state.workStress + stressGain).coerceIn(0, 100)
        val happyDelta = if (newStress >= 80) -5 else -1
        val updated = state.copy(
            currentCareer = job.copy(performance = newPerf, warningActive = if (newPerf >= 50) false else job.warningActive),
            workStress = newStress,
            stats = state.stats.copy(
                smarts = state.stats.smarts + 1,
                happiness = state.stats.happiness + happyDelta
            ).clamped()
        )
        return SimulationResult(
            addEvent(updated, EventCategory.CAREER, "Worked Harder", "Put in extra effort as ${job.title} (Perf $newPerf%, Stress $newStress%)."),
            soundCue = SoundCue.TAP
        )
    }

    fun askForRaise(
        state: LifeState,
        activeKeepsakes: Set<String> = emptySet(),
        seed: Int = Random.nextInt()
    ): SimulationResult {
        val job = state.currentCareer ?: return SimulationResult(state, soundCue = SoundCue.WARNING)
        if (!state.isAlive || state.prisonMonthsRemaining > 0) return SimulationResult(state, soundCue = SoundCue.WARNING)
        if (job.monthsSinceRaise < 12) {
            return SimulationResult(
                addEvent(state, EventCategory.CAREER, "Raise Cooldown", "Wait ${12 - job.monthsSinceRaise} more months before asking again."),
                soundCue = SoundCue.WARNING
            )
        }
        val r = Random(seed)
        val boss = state.coworkers.firstOrNull { it.isBoss }
        val heat = hiringHeat(state.market.regime)
        val hasTimecard = activeKeepsakes.contains(MemoryKeepsakeIds.STAMPED_TIMECARD)
        val score = job.performance + (state.stats.charisma / 3) + ((boss?.closeness ?: 50) / 5) + heat.interviewBonus + (if (hasTimecard) 10 else 0) + r.nextInt(-15, 16)
        return if (score >= 102) {
            val pct = 0.06 + r.nextDouble() * 0.08
            val raise = job.salaryAnnual * pct
            val newSalary = job.salaryAnnual + raise
            val updatedJob = job.copy(salaryAnnual = newSalary, monthsSinceRaise = 0)
            val (hTitle, hTier, hSal) = computeHighestCareer(state, updatedJob)
            val sym = state.country.currencySymbol
            SimulationResult(
                addEvent(
                    state.copy(
                        currentCareer = updatedJob,
                        highestCareerTitle = hTitle,
                        highestCareerTier = hTier,
                        highestCareerSalary = hSal,
                        stats = state.stats.copy(happiness = state.stats.happiness + 6).clamped()
                    ),
                    EventCategory.CAREER,
                    "Raise Approved!",
                    "Received +${SimulationEngine.formatMoney(raise, sym)}/yr as ${job.title}."
                ),
                soundCue = SoundCue.MILESTONE
            )
        } else {
            val updatedJob = job.copy(monthsSinceRaise = 0, performance = (job.performance - 2).coerceAtLeast(10))
            SimulationResult(
                addEvent(
                    state.copy(
                        currentCareer = updatedJob,
                        stats = state.stats.copy(happiness = state.stats.happiness - 3).clamped()
                    ),
                    EventCategory.CAREER,
                    "Raise Denied",
                    "${job.employerName.ifBlank { "Management" }} declined your raise request this cycle."
                ),
                soundCue = SoundCue.WARNING
            )
        }
    }

    fun askForPromotion(
        state: LifeState,
        activeKeepsakes: Set<String> = emptySet(),
        seed: Int = Random.nextInt()
    ): SimulationResult {
        val job = state.currentCareer ?: return SimulationResult(state, soundCue = SoundCue.WARNING)
        val promo = CareerCatalog.nextPromotion(job)
            ?: return SimulationResult(
                addEvent(state, EventCategory.CAREER, "Top of Ladder", "You already hold the highest tier in ${job.field}."),
                soundCue = SoundCue.TAP
            )
        val majors = earnedMajors(state)
        if (state.education.rank < promo.minEducation.rank) {
            return SimulationResult(
                addEvent(state, EventCategory.CAREER, "Degree Required", "${promo.title} requires ${promo.minEducation.label}."),
                soundCue = SoundCue.WARNING
            )
        }
        if (promo.requiredMajor != null && !majors.contains(promo.requiredMajor)) {
            return SimulationResult(
                addEvent(state, EventCategory.CAREER, "Major Required", "${promo.title} strictly requires a ${promo.requiredMajor} degree."),
                soundCue = SoundCue.WARNING
            )
        }
        if (job.monthsInRole < 12 || job.performance < 72) {
            return SimulationResult(
                addEvent(state, EventCategory.CAREER, "Not Ready Yet", "Build at least 12 mo tenure and 72%+ performance for ${promo.title}."),
                soundCue = SoundCue.WARNING
            )
        }
        val r = Random(seed)
        val boss = state.coworkers.firstOrNull { it.isBoss }
        val hasTimecard = activeKeepsakes.contains(MemoryKeepsakeIds.STAMPED_TIMECARD)
        val chance = (job.performance - 10 + ((boss?.closeness ?: 50) / 4) + (if (hasTimecard) 12 else 0)).coerceIn(20, 95)
        return if (r.nextInt(100) < chance) {
            val localizedSal = max(job.salaryAnnual * 1.18, SimulationEngine.localSalaryFromUsd(promo.salaryAnnual, state.country))
            val archived = archiveCurrentJob(state, "Promoted")
            val newJob = promo.copy(
                salaryAnnual = localizedSal,
                performance = 74,
                monthsInRole = 0,
                employerName = job.employerName,
                workload = job.workload,
                startedAgeMonths = state.ageMonths,
                monthsSinceRaise = 0
            )
            val (hTitle, hTier, hSal) = computeHighestCareer(state, newJob)
            val sym = state.country.currencySymbol
            SimulationResult(
                addEvent(
                    state.copy(
                        currentCareer = newJob,
                        careerHistory = archived,
                        highestCareerTitle = hTitle,
                        highestCareerTier = hTier,
                        highestCareerSalary = hSal,
                        stats = state.stats.copy(happiness = state.stats.happiness + 9).clamped()
                    ),
                    EventCategory.CAREER,
                    "Promoted to ${promo.title}!",
                    "Moved up in ${promo.field} at ${SimulationEngine.formatMoney(localizedSal, sym)}/yr."
                ),
                tokensEarned = 1,
                soundCue = SoundCue.MILESTONE
            )
        } else {
            SimulationResult(
                addEvent(state, EventCategory.CAREER, "Promotion Passed Over", "Leadership chose another candidate for ${promo.title} this time."),
                soundCue = SoundCue.WARNING
            )
        }
    }

    fun networkWithCoworkers(state: LifeState, seed: Int = Random.nextInt()): SimulationResult {
        val job = state.currentCareer ?: return SimulationResult(state, soundCue = SoundCue.WARNING)
        val r = Random(seed)
        val team = if (state.coworkers.isEmpty()) generateCoworkers(job.field, seed) else state.coworkers
        val updatedTeam = team.map { c -> c.copy(closeness = (c.closeness + r.nextInt(4, 11)).coerceIn(0, 100)) }
        val updated = state.copy(
            coworkers = updatedTeam,
            workStress = (state.workStress - 4).coerceAtLeast(0),
            stats = state.stats.copy(charisma = state.stats.charisma + 1, happiness = state.stats.happiness + 3).clamped()
        )
        return SimulationResult(
            addEvent(updated, EventCategory.CAREER, "Team Networking", "Shared lunch and connected with your boss and coworkers at ${job.employerName.ifBlank { "work" }}."),
            soundCue = SoundCue.TAP
        )
    }

    fun takePto(state: LifeState): SimulationResult {
        val job = state.currentCareer ?: return SimulationResult(state, soundCue = SoundCue.WARNING)
        val newStress = (state.workStress - 22).coerceAtLeast(0)
        val updated = state.copy(
            workStress = newStress,
            currentCareer = job.copy(performance = (job.performance - 1).coerceAtLeast(10)),
            stats = state.stats.copy(happiness = state.stats.happiness + 7, health = state.stats.health + 2).clamped()
        )
        return SimulationResult(
            addEvent(updated, EventCategory.CAREER, "Took Paid Time Off", "Recharged away from work (Stress now $newStress%)."),
            soundCue = SoundCue.TAP
        )
    }

    fun takePartTimeJob(state: LifeState, template: PartTimeJob): SimulationResult {
        if (!state.isAlive || state.prisonMonthsRemaining > 0) return SimulationResult(state, soundCue = SoundCue.WARNING)
        if (state.ageYears < template.minAge) {
            return SimulationResult(
                addEvent(state, EventCategory.CAREER, "Too Young", "Age ${template.minAge}+ required for ${template.title}."),
                soundCue = SoundCue.WARNING
            )
        }
        val updated = state.copy(partTimeJob = template.copy(monthsWorked = 0, performance = 70))
        val sym = state.country.currencySymbol
        return SimulationResult(
            addEvent(updated, EventCategory.CAREER, "Started Part-Time Job", "${template.title} at ${template.employerName} (${SimulationEngine.formatMoney(template.annualPayLocal, sym)}/yr)."),
            soundCue = SoundCue.MILESTONE
        )
    }

    fun quitPartTimeJob(state: LifeState): SimulationResult {
        val pt = state.partTimeJob ?: return SimulationResult(state, soundCue = SoundCue.WARNING)
        return SimulationResult(
            addEvent(state.copy(partTimeJob = null), EventCategory.CAREER, "Left Part-Time Job", "Stopped working as ${pt.title}."),
            soundCue = SoundCue.TAP
        )
    }

    fun doFreelanceGig(state: LifeState, gig: FreelanceGig): SimulationResult {
        if (!state.isAlive || state.prisonMonthsRemaining > 0 || state.ageYears < 18) {
            return SimulationResult(state, soundCue = SoundCue.WARNING)
        }
        val countThisYear = if (state.freelanceUsedThisYearAge == state.ageYears) state.freelanceCountThisYear else 0
        if (countThisYear >= 3) {
            return SimulationResult(
                addEvent(state, EventCategory.CAREER, "Gig Limit Reached", "Completed 3 freelance gigs this year. Try again next year."),
                soundCue = SoundCue.WARNING
            )
        }
        if (gig.requiredMajor != null && !earnedMajors(state).contains(gig.requiredMajor)) {
            return SimulationResult(
                addEvent(state, EventCategory.CAREER, "Major Required", "${gig.title} requires a ${gig.requiredMajor} degree."),
                soundCue = SoundCue.WARNING
            )
        }
        if (state.stats.smarts < gig.minSmarts || state.stats.charisma < gig.minCharisma) {
            return SimulationResult(
                addEvent(state, EventCategory.CAREER, "Stats Too Low", "Needs Smarts ${gig.minSmarts}+ & Charisma ${gig.minCharisma}+."),
                soundCue = SoundCue.WARNING
            )
        }
        val grossLocal = SimulationEngine.localSalaryFromUsd(gig.payoutUsd, state.country)
        val netLocal = grossLocal * (1.0 - state.country.taxRate)
        val newStress = (state.workStress + gig.stressCost).coerceIn(0, 100)
        val sym = state.country.currencySymbol
        val updated = state.copy(
            money = state.money + netLocal,
            workStress = newStress,
            freelanceUsedThisYearAge = state.ageYears,
            freelanceCountThisYear = countThisYear + 1,
            peakNetWorth = max(state.peakNetWorth, state.netWorth + netLocal)
        )
        return SimulationResult(
            addEvent(updated, EventCategory.CAREER, "Gig Completed: ${gig.title}", "Earned ${SimulationEngine.formatMoney(netLocal, sym)} after tax."),
            soundCue = SoundCue.MILESTONE
        )
    }

    fun resignFullTime(state: LifeState): SimulationResult {
        val job = state.currentCareer ?: return SimulationResult(state, soundCue = SoundCue.WARNING)
        val archived = archiveCurrentJob(state, "Resigned")
        return SimulationResult(
            addEvent(
                state.copy(currentCareer = null, careerHistory = archived, coworkers = emptyList(), workStress = (state.workStress - 25).coerceAtLeast(0)),
                EventCategory.CAREER,
                "Resigned",
                "Left position as ${job.title}."
            ),
            soundCue = SoundCue.TAP
        )
    }

    fun retire(state: LifeState): SimulationResult {
        if (!state.isAlive || state.ageYears < 60 || state.isRetired) {
            return SimulationResult(state, soundCue = SoundCue.WARNING)
        }
        val totalYears = totalYearsExperience(state)
        val refSalary = max(state.highestCareerSalary, state.currentCareer?.salaryAnnual ?: 0.0)
        val pensionRatio = (0.18 + totalYears * 0.014).coerceIn(0.18, 0.65)
        val minPensionLocal = SimulationEngine.localCostFromUsd(8_000.0, state.country)
        val pensionAnnual = max(minPensionLocal, refSalary * pensionRatio)
        val archived = archiveCurrentJob(state, "Retired")
        val sym = state.country.currencySymbol
        return SimulationResult(
            addEvent(
                state.copy(
                    currentCareer = null,
                    partTimeJob = null,
                    coworkers = emptyList(),
                    careerHistory = archived,
                    isRetired = true,
                    retiredPensionAnnual = pensionAnnual,
                    workStress = 0,
                    stats = state.stats.copy(happiness = state.stats.happiness + 12).clamped()
                ),
                EventCategory.CAREER,
                "Retired!",
                "Started retirement with ${SimulationEngine.formatMoney(pensionAnnual, sym)}/yr pension."
            ),
            soundCue = SoundCue.MILESTONE
        )
    }

    fun tick(
        state: LifeState,
        newAgeMonths: Int,
        stepMonths: Int,
        fractionOfYear: Double,
        crossedBirthday: Boolean,
        ageLabel: String,
        bypassEvents: Boolean,
        hasTimecard: Boolean,
        r: Random
    ): CareerTickResult {
        var money = state.money
        var stats = state.stats
        var career = state.currentCareer
        var partTime = state.partTimeJob
        var stress = state.workStress
        var highestTitle = state.highestCareerTitle
        var highestTier = state.highestCareerTier
        var highestSalary = state.highestCareerSalary
        var history = state.careerHistory
        var coworkers = state.coworkers
        var tokens = 0
        var netSalaryTotal = 0.0
        val events = mutableListOf<LifeEventEntry>()
        var cue: SoundCue? = null
        val heat = hiringHeat(state.market.regime)

        if (state.prisonMonthsRemaining == 0) {
            // Retirement pension
            if (state.isRetired && state.retiredPensionAnnual > 0.0) {
                val netPension = state.retiredPensionAnnual * (1.0 - state.country.taxRate * 0.5) * fractionOfYear
                money += netPension
                netSalaryTotal += netPension
            }

            // Part-time income
            if (partTime != null) {
                val netPt = partTime.annualPayLocal * (1.0 - state.country.taxRate * 0.5) * fractionOfYear
                money += netPt
                netSalaryTotal += netPt
                partTime = partTime.copy(monthsWorked = partTime.monthsWorked + stepMonths)
                stress = (stress + (partTime.stressCost * fractionOfYear).roundToInt()).coerceIn(0, 100)
            }

            // Full-time career progression
            if (career != null) {
                val netSalary = career.salaryAnnual * (1.0 - state.country.taxRate) * fractionOfYear
                money += netSalary
                netSalaryTotal += netSalary

                val monthsNow = career.monthsInRole + stepMonths
                val raiseMonthsNow = career.monthsSinceRaise + stepMonths
                val timecardPerfBonus = if (hasTimecard && crossedBirthday) 2 else 0
                val boss = coworkers.firstOrNull { it.isBoss }
                val bossSupport = if ((boss?.closeness ?: 50) >= 75) 1 else 0
                val workloadPerf = (career.workload.perfDelta * fractionOfYear).roundToInt()
                val perfDelta = (if (state.traits.contains(LifeTrait.WORKAHOLIC)) 3 else 0) +
                    workloadPerf + bossSupport + timecardPerfBonus + r.nextInt(-3, 4)
                val updatedPerf = (career.performance + perfDelta).coerceIn(10, 100)
                val stressDelta = ((career.workload.stressDelta + career.workArrangement.stressMod) * fractionOfYear).roundToInt()
                stress = (stress + stressDelta).coerceIn(0, 100)

                career = career.copy(
                    monthsInRole = monthsNow,
                    monthsSinceRaise = raiseMonthsNow,
                    performance = updatedPerf,
                    warningActive = if (updatedPerf >= 55) false else career.warningActive
                )

                // Burnout consequences
                if (stress >= 85 && crossedBirthday) {
                    stats = stats.copy(health = stats.health - 4, happiness = stats.happiness - 6).clamped()
                    if (!bypassEvents) {
                        events.add(
                            LifeEventEntry(
                                id = UUID.randomUUID().toString(),
                                ageMonths = newAgeMonths,
                                ageLabel = ageLabel,
                                category = EventCategory.CAREER,
                                title = "Workplace Burnout",
                                description = "Extreme stress (${stress}%) from ${career.title} hurt your health. Take PTO or lower workload."
                            )
                        )
                        cue = SoundCue.WARNING
                    }
                }

                // Firing / PIP / Recession layoff check on birthday
                if (crossedBirthday && !bypassEvents) {
                    if (updatedPerf < 32 && career.warningActive) {
                        history = listOf(historyEntry(career, newAgeMonths, "Terminated")) + history
                        events.add(
                            LifeEventEntry(
                                id = UUID.randomUUID().toString(),
                                ageMonths = newAgeMonths,
                                ageLabel = ageLabel,
                                category = EventCategory.CAREER,
                                title = "Fired from ${career.title}",
                                description = "Sustained low performance led to termination."
                            )
                        )
                        career = null
                        coworkers = emptyList()
                        cue = SoundCue.WARNING
                    } else if (updatedPerf < 38 && !career.warningActive) {
                        career = career.copy(warningActive = true)
                        events.add(
                            LifeEventEntry(
                                id = UUID.randomUUID().toString(),
                                ageMonths = newAgeMonths,
                                ageLabel = ageLabel,
                                category = EventCategory.CAREER,
                                title = "Performance Warning (PIP)",
                                description = "Raise performance above 55% or risk termination."
                            )
                        )
                        cue = SoundCue.WARNING
                    } else if (r.nextFloat() < heat.layoffChance && updatedPerf < 72) {
                        history = listOf(historyEntry(career, newAgeMonths, "Laid Off")) + history
                        events.add(
                            LifeEventEntry(
                                id = UUID.randomUUID().toString(),
                                ageMonths = newAgeMonths,
                                ageLabel = ageLabel,
                                category = EventCategory.CAREER,
                                title = "Company Layoffs",
                                description = "${career.employerName.ifBlank { "Your employer" }} cut roles during a ${state.market.regime.label} market."
                            )
                        )
                        career = null
                        coworkers = emptyList()
                        cue = SoundCue.WARNING
                    }
                }

                // Promotion / merit raise on birthday if still employed
                if (career != null && crossedBirthday) {
                    val minPromoMonths = if (hasTimecard) 21 else 24
                    if (career.performance >= 80 && career.monthsInRole >= minPromoMonths) {
                        val promo = CareerCatalog.nextPromotion(career)
                        val majors = earnedMajors(state)
                        val meetsPromoEdu = promo != null &&
                            state.education.rank >= promo.minEducation.rank &&
                            (promo.requiredMajor == null || majors.contains(promo.requiredMajor)) &&
                            stats.smarts >= promo.minSmarts - 10
                        if (promo != null && meetsPromoEdu) {
                            val localizedPromoSalary = max(career.salaryAnnual * 1.15, SimulationEngine.localSalaryFromUsd(promo.salaryAnnual, state.country))
                            history = listOf(historyEntry(career, newAgeMonths, "Promoted")) + history
                            career = promo.copy(
                                salaryAnnual = localizedPromoSalary,
                                performance = 72,
                                monthsInRole = 0,
                                employerName = career.employerName,
                                workload = career.workload,
                                startedAgeMonths = newAgeMonths,
                                monthsSinceRaise = 0
                            )
                            val updatedHigh = computeHighestCareer(state.copy(highestCareerTitle = highestTitle, highestCareerTier = highestTier, highestCareerSalary = highestSalary), career)
                            highestTitle = updatedHigh.first
                            highestTier = updatedHigh.second
                            highestSalary = updatedHigh.third
                            tokens += 1
                            cue = SoundCue.MILESTONE
                            events.add(
                                LifeEventEntry(
                                    id = UUID.randomUUID().toString(),
                                    ageMonths = newAgeMonths,
                                    ageLabel = ageLabel,
                                    category = EventCategory.CAREER,
                                    title = "Promoted to ${promo.title}!",
                                    description = "Your performance earned a major step up in ${promo.field}.",
                                    deltaSummary = "+${SimulationEngine.formatMoney(localizedPromoSalary, state.country.currencySymbol)}/yr, +1 Token"
                                )
                            )
                        } else {
                            val raiseRate = if (hasTimecard) 0.07 else 0.05
                            val raise = (career.salaryAnnual * raiseRate).roundToInt().toDouble()
                            career = career.copy(salaryAnnual = career.salaryAnnual + raise, monthsSinceRaise = 0)
                            if (career.salaryAnnual > highestSalary) {
                                highestSalary = career.salaryAnnual
                                highestTitle = career.title
                                highestTier = career.tier
                            }
                            events.add(
                                LifeEventEntry(
                                    id = UUID.randomUUID().toString(),
                                    ageMonths = newAgeMonths,
                                    ageLabel = ageLabel,
                                    category = EventCategory.CAREER,
                                    title = "Annual Merit Raise",
                                    description = "Strong reviews boosted your salary as ${career.title}.",
                                    deltaSummary = "+${SimulationEngine.formatMoney(raise, state.country.currencySymbol)}/yr"
                                )
                            )
                        }
                    }
                }
            } else {
                // Natural stress recovery when unemployed
                stress = (stress - (10 * fractionOfYear).roundToInt()).coerceAtLeast(0)
            }
        }

        return CareerTickResult(
            career = career,
            partTimeJob = partTime,
            workStress = stress,
            stats = stats,
            moneyLocal = money,
            netSalaryEarned = netSalaryTotal,
            highestCareerTitle = highestTitle,
            highestCareerTier = highestTier,
            highestCareerSalary = highestSalary,
            careerHistory = history.take(30),
            coworkers = coworkers,
            tokensEarned = tokens,
            events = events,
            cue = cue
        )
    }

    fun computeHighestCareer(state: LifeState, candidate: CareerInfo): Triple<String, Int, Double> {
        val currentIsBetter = state.highestCareerTitle != "Unemployed" &&
            (state.highestCareerTier > candidate.tier ||
                (state.highestCareerTier == candidate.tier && state.highestCareerSalary >= candidate.salaryAnnual))
        return if (currentIsBetter) {
            Triple(state.highestCareerTitle, state.highestCareerTier, state.highestCareerSalary)
        } else {
            Triple(candidate.title, candidate.tier, candidate.salaryAnnual)
        }
    }

    private fun archiveCurrentJob(state: LifeState, reason: String): List<CareerHistoryEntry> {
        val job = state.currentCareer ?: return state.careerHistory
        return (listOf(historyEntry(job, state.ageMonths, reason)) + state.careerHistory).take(30)
    }

    private fun historyEntry(job: CareerInfo, endAgeMonths: Int, reason: String) = CareerHistoryEntry(
        id = UUID.randomUUID().toString(),
        title = job.title,
        field = job.field,
        employerName = job.employerName.ifBlank { "Employer" },
        startAgeMonths = if (job.startedAgeMonths > 0) job.startedAgeMonths else (endAgeMonths - job.monthsInRole).coerceAtLeast(0),
        endAgeMonths = endAgeMonths,
        endReason = reason,
        peakSalaryAnnual = job.salaryAnnual
    )

    private fun generateCoworkers(field: String, seed: Int): List<CoworkerInfo> {
        val r = Random(seed xor 0x1337)
        val firsts = CareerCatalog.coworkerFirstNames.shuffled(r)
        val lasts = CareerCatalog.coworkerLastNames.shuffled(r)
        return listOf(
            CoworkerInfo(UUID.randomUUID().toString(), "${firsts[0]} ${lasts[0]}", "$field Manager", closeness = 42 + r.nextInt(30), isBoss = true),
            CoworkerInfo(UUID.randomUUID().toString(), "${firsts[1]} ${lasts[1]}", "Senior Teammate", closeness = 45 + r.nextInt(30), isBoss = false),
            CoworkerInfo(UUID.randomUUID().toString(), "${firsts[2]} ${lasts[2]}", "Peer Specialist", closeness = 45 + r.nextInt(30), isBoss = false)
        )
    }

    private fun outfitForField(field: String): OutfitStyle = when (field) {
        "Medicine" -> OutfitStyle.SCRUBS
        "Finance", "Law", "Corporate", "Aviation" -> OutfitStyle.BLAZER
        "Arts & Media", "Architecture" -> OutfitStyle.HOODIE
        else -> OutfitStyle.CASUAL_TEE
    }

    private fun addEvent(state: LifeState, category: EventCategory, title: String, desc: String): LifeState {
        val entry = LifeEventEntry(
            id = UUID.randomUUID().toString(),
            ageMonths = state.ageMonths,
            ageLabel = state.formattedAge(),
            category = category,
            title = title,
            description = desc
        )
        return state.copy(timeline = (listOf(entry) + state.timeline).take(150))
    }
}
