package com.example.domain.engine

import com.example.domain.model.AdvisorStrategy
import com.example.domain.model.AdvisorTier
import com.example.domain.model.AssetCategory
import com.example.domain.model.CountryProfile
import com.example.domain.model.DecisionChoice
import com.example.domain.model.EventCategory
import com.example.domain.model.InsiderTipState
import com.example.domain.model.LifeEventEntry
import com.example.domain.model.LifeState
import com.example.domain.model.LifeTrait
import com.example.domain.model.MarketAssetClass
import com.example.domain.model.MarketInstrument
import com.example.domain.model.MarketNewsItem
import com.example.domain.model.MarketOrderType
import com.example.domain.model.MarketPosition
import com.example.domain.model.MarketRegime
import com.example.domain.model.MarketState
import com.example.domain.model.MarketStats
import com.example.domain.model.MarketTaxLot
import com.example.domain.model.MemoryKeepsakeIds
import com.example.domain.model.NewsSentiment
import com.example.domain.model.OhlcCandle
import com.example.domain.model.PendingDecision
import com.example.domain.model.PendingMarketOrder
import com.example.domain.model.DcaPlan
import com.example.domain.model.TradeLedgerEntry
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

enum class TradingAccessStatus {
    TOO_YOUNG,
    ORPHAN_LOCKED_UNTIL_18,
    NEEDS_PARENTAL_APPROVAL,
    CUSTODIAL_REJECTED_THIS_YEAR,
    CUSTODIAL_APPROVED,
    FULL_ACCESS
}

data class MarketTickResult(
    val market: MarketState,
    val moneyLocal: Double,
    val events: List<LifeEventEntry>,
    val insiderDecision: PendingDecision? = null,
    val cue: SoundCue? = null
)

object MarketEngine {
    private const val DUST_UNITS = 1e-6

    fun accessStatus(state: LifeState): TradingAccessStatus {
        val age = state.ageYears
        return when {
            age >= MarketCatalog.FULL_TRADING_MIN_AGE -> TradingAccessStatus.FULL_ACCESS
            age < MarketCatalog.CUSTODIAL_MIN_AGE -> TradingAccessStatus.TOO_YOUNG
            state.isOrphan || state.inOrphanage || state.livingParents.isEmpty() -> TradingAccessStatus.ORPHAN_LOCKED_UNTIL_18
            state.market.custodialApproved -> TradingAccessStatus.CUSTODIAL_APPROVED
            state.market.custodialRejectedAgeYears == age -> TradingAccessStatus.CUSTODIAL_REJECTED_THIS_YEAR
            else -> TradingAccessStatus.NEEDS_PARENTAL_APPROVAL
        }
    }

    fun canTradeClass(state: LifeState, assetClass: MarketAssetClass): Boolean = when (accessStatus(state)) {
        TradingAccessStatus.FULL_ACCESS -> true
        TradingAccessStatus.CUSTODIAL_APPROVED -> assetClass.isCustodialSafe
        else -> false
    }

    fun ensureInitialized(state: LifeState, seed: Int = state.lifeId.hashCode()): LifeState {
        var market = state.market
        val r = Random(seed + state.ageMonths * 31)
        if (!market.initialized || market.instruments.isEmpty()) {
            val universe = MarketCatalog.createInitialUniverse(state.ageMonths, r)
            val introNews = MarketNews.generateRegimeNews(
                regime = market.regime,
                ageMonths = state.ageMonths,
                ageLabel = state.formattedAge(),
                financeSkill = state.skills.finance,
                hasLedger = false,
                r = r
            )
            market = market.copy(
                initialized = true,
                instruments = universe,
                news = (listOf(introNews) + market.news).take(MarketCatalog.NEWS_CAP),
                stats = market.stats.copy(taxYear = state.ageYears)
            )
        }

        // Seamless one-time migration of legacy AssetCategory.INVESTMENT items into live positions
        val legacyInvestments = state.assets.filter { it.category == AssetCategory.INVESTMENT }
        if (legacyInvestments.isEmpty()) {
            return if (market !== state.market) state.copy(market = market) else state
        }
        val remainingAssets = state.assets.filterNot { it.category == AssetCategory.INVESTMENT }
        var positions = market.positions
        var ledger = market.ledger
        legacyInvestments.forEach { legacy ->
            val targetId = when {
                legacy.id.contains("crypto") -> market.instruments.firstOrNull { it.assetClass == MarketAssetClass.CRYPTO }?.id
                legacy.id.contains("tech") -> "bc_kuro"
                legacy.id.contains("bond") -> "bnd_tlong"
                else -> "etf_world"
            } ?: return@forEach
            val inst = market.instrumentById(targetId) ?: return@forEach
            val valueJpy = SimulationEngine.toJpy(legacy.value, state.country).coerceAtLeast(1.0)
            val units = valueJpy / inst.priceJpy.coerceAtLeast(1.0)
            positions = addUnitsToPositions(
                positions = positions,
                instrument = inst,
                unitsToAdd = units,
                costJpyPerUnit = inst.priceJpy,
                ageMonths = state.ageMonths
            )
            ledger = (listOf(
                TradeLedgerEntry(
                    id = UUID.randomUUID().toString(),
                    ageMonths = state.ageMonths,
                    ageLabel = state.formattedAge(),
                    action = "MIGRATE",
                    symbol = inst.symbol,
                    units = units,
                    priceJpy = inst.priceJpy,
                    amountJpy = valueJpy,
                    note = "Migrated ${legacy.name}"
                )
            ) + ledger).take(MarketCatalog.LEDGER_CAP)
        }
        return state.copy(
            assets = remainingAssets,
            market = market.copy(positions = positions, ledger = ledger)
        )
    }

    fun custodialApprovalChance(state: LifeState): Int {
        val parents = state.livingParents
        if (parents.isEmpty()) return 0
        val avgClose = parents.map { it.closeness }.average()
        val avgGen = parents.map { it.generosity }.average()
        val raw = 28.0 + avgClose * 0.34 + avgGen * 0.22 + (state.gpa - 60) * 0.45 + (state.stats.discipline - 50) * 0.25
        return raw.roundToInt().coerceIn(8, 95)
    }

    fun requestCustodialApproval(state: LifeState, seed: Int = Random.nextInt()): SimulationResult {
        val ensured = ensureInitialized(state)
        val status = accessStatus(ensured)
        if (status != TradingAccessStatus.NEEDS_PARENTAL_APPROVAL) {
            val msg = when (status) {
                TradingAccessStatus.ORPHAN_LOCKED_UNTIL_18 -> "Orphans do not have custodial investing access. Full trading unlocks at age 18."
                TradingAccessStatus.CUSTODIAL_REJECTED_THIS_YEAR -> "Your parents already declined custodial access this year. Try again next year."
                TradingAccessStatus.TOO_YOUNG -> "Custodial accounts open at age ${MarketCatalog.CUSTODIAL_MIN_AGE}."
                else -> "Trading access is already unlocked."
            }
            return SimulationResult(withEvent(ensured, EventCategory.FINANCE, "Custodial Account", msg), soundCue = SoundCue.WARNING)
        }
        val chance = custodialApprovalChance(ensured)
        val approved = Random(seed).nextInt(100) < chance
        return if (approved) {
            val next = ensured.copy(
                market = ensured.market.copy(custodialApproved = true),
                stats = ensured.stats.copy(happiness = ensured.stats.happiness + 4).clamped()
            )
            SimulationResult(
                withEvent(
                    next,
                    EventCategory.MILESTONE,
                    "Custodial Account Approved",
                    "Your parents approved safe-class trading (Bonds, Funds & ETFs, Blue-Chip Stocks) at age ${ensured.ageYears}. Full access unlocks at 18."
                ),
                soundCue = SoundCue.MILESTONE
            )
        } else {
            val next = ensured.copy(
                market = ensured.market.copy(custodialRejectedAgeYears = ensured.ageYears)
            )
            SimulationResult(
                withEvent(
                    next,
                    EventCategory.FINANCE,
                    "Custodial Request Declined",
                    "Your parents declined this year ($chance% approval chance). Boost GPA, Discipline, or closeness and retry next year."
                ),
                soundCue = SoundCue.WARNING
            )
        }
    }

    fun commissionRate(state: LifeState, activeKeepsakes: Set<String>): Double {
        val base = state.market.advisor?.commissionRate ?: 0.0025
        val ledgerDiscount = if (activeKeepsakes.contains(MemoryKeepsakeIds.RED_PENCIL_LEDGER)) 0.65 else 1.0
        return (base * ledgerDiscount).coerceAtLeast(0.0)
    }

    fun buyMarket(
        state: LifeState,
        instrumentId: String,
        cashLocal: Double,
        activeKeepsakes: Set<String> = emptySet()
    ): SimulationResult {
        if (!state.isAlive || state.prisonMonthsRemaining > 0) {
            return SimulationResult(state, soundCue = SoundCue.WARNING)
        }
        if (!cashLocal.isFinite() || cashLocal <= 0.0) {
            return SimulationResult(state, soundCue = SoundCue.WARNING)
        }
        val ensured = ensureInitialized(state)
        val market = ensured.market
        val inst = market.instrumentById(instrumentId) ?: return SimulationResult(ensured, soundCue = SoundCue.WARNING)
        if (inst.isDelisted) {
            return SimulationResult(withEvent(ensured, EventCategory.FINANCE, "Delisted Instrument", "${inst.symbol} is no longer trading."), soundCue = SoundCue.WARNING)
        }
        if (!canTradeClass(ensured, inst.assetClass)) {
            val reason = when (accessStatus(ensured)) {
                TradingAccessStatus.ORPHAN_LOCKED_UNTIL_18 -> "Orphans unlock trading at age 18."
                TradingAccessStatus.CUSTODIAL_APPROVED -> "${inst.assetClass.label} unlock at age 18."
                TradingAccessStatus.TOO_YOUNG -> "Investing opens at age ${MarketCatalog.CUSTODIAL_MIN_AGE} with parental approval."
                else -> "Request parental approval for custodial investing first."
            }
            return SimulationResult(withEvent(ensured, EventCategory.FINANCE, "Trading Restricted", reason), soundCue = SoundCue.WARNING)
        }
        val spendLocal = cashLocal.coerceAtMost(ensured.money)
        if (spendLocal <= 0.0) {
            return SimulationResult(withEvent(ensured, EventCategory.FINANCE, "Insufficient Cash", "Add liquid funds to buy ${inst.symbol}."), soundCue = SoundCue.WARNING)
        }

        val feeRate = commissionRate(ensured, activeKeepsakes)
        val grossJpy = SimulationEngine.toJpy(spendLocal, ensured.country)
        val feeJpy = grossJpy * feeRate
        val netInvestJpy = (grossJpy - feeJpy).coerceAtLeast(0.0)
        if (netInvestJpy <= 0.0 || inst.priceJpy <= 0.0) return SimulationResult(ensured, soundCue = SoundCue.WARNING)

        val units = netInvestJpy / inst.priceJpy
        val updatedPositions = addUnitsToPositions(
            positions = market.positions,
            instrument = inst,
            unitsToAdd = units,
            costJpyPerUnit = inst.priceJpy,
            ageMonths = ensured.ageMonths
        )
        val sym = ensured.country.currencySymbol
        val entry = TradeLedgerEntry(
            id = UUID.randomUUID().toString(),
            ageMonths = ensured.ageMonths,
            ageLabel = ensured.formattedAge(),
            action = "BUY",
            symbol = inst.symbol,
            units = units,
            priceJpy = inst.priceJpy,
            amountJpy = grossJpy,
            note = if (feeJpy > 0.0) "Fee ${SimulationEngine.formatMoney(SimulationEngine.fromJpy(feeJpy, ensured.country), sym)}" else ""
        )
        val newStats = market.stats.copy(
            feesPaidJpy = market.stats.feesPaidJpy + feeJpy,
            tradesExecuted = market.stats.tradesExecuted + 1
        )
        val newAdvisor = market.advisor?.copy(totalFeesPaidJpy = market.advisor.totalFeesPaidJpy + feeJpy)
        val newMoney = (ensured.money - spendLocal).coerceAtLeast(0.0)
        val updatedState = ensured.copy(
            money = newMoney,
            market = market.copy(
                positions = updatedPositions,
                ledger = (listOf(entry) + market.ledger).take(MarketCatalog.LEDGER_CAP),
                stats = newStats,
                advisor = newAdvisor
            )
        )
        val unitText = formatUnits(units)
        val eventDesc = "Bought $unitText ${inst.symbol} for ${SimulationEngine.formatTradeMoney(spendLocal, sym)}."
        return SimulationResult(
            withEvent(updatedState.copy(peakNetWorth = max(updatedState.peakNetWorth, updatedState.netWorth)), EventCategory.FINANCE, "Bought ${inst.symbol}", eventDesc),
            soundCue = SoundCue.TAP
        )
    }

    fun sellMarket(
        state: LifeState,
        instrumentId: String,
        unitsToSellRequested: Double,
        activeKeepsakes: Set<String> = emptySet(),
        actionTag: String = "SELL"
    ): SimulationResult {
        if (!state.isAlive || state.prisonMonthsRemaining > 0) {
            return SimulationResult(state, soundCue = SoundCue.WARNING)
        }
        val ensured = ensureInitialized(state)
        val market = ensured.market
        val pos = market.positionFor(instrumentId) ?: return SimulationResult(ensured, soundCue = SoundCue.WARNING)
        val inst = market.instrumentById(instrumentId) ?: return SimulationResult(ensured, soundCue = SoundCue.WARNING)
        if (!unitsToSellRequested.isFinite() || unitsToSellRequested <= 0.0) {
            return SimulationResult(ensured, soundCue = SoundCue.WARNING)
        }

        val sellUnits = unitsToSellRequested.coerceAtMost(pos.units)
        val salePriceJpy = if (inst.isDelisted) 0.0 else inst.priceJpy
        val grossProceedsJpy = sellUnits * salePriceJpy
        val feeRate = if (inst.isDelisted) 0.0 else commissionRate(ensured, activeKeepsakes)
        val feeJpy = grossProceedsJpy * feeRate

        // Match FIFO tax lots for accurate Short-Term (< 12 mo) vs Long-Term (>= 12 mo) gains
        var remaining = sellUnits
        val newLots = mutableListOf<MarketTaxLot>()
        var stGainJpy = 0.0
        var ltGainJpy = 0.0
        var lossJpy = 0.0
        val sourceLots = if (pos.lots.isNotEmpty()) pos.lots else listOf(
            MarketTaxLot(UUID.randomUUID().toString(), pos.units, pos.avgCostJpy, pos.acquiredAgeMonths)
        )
        sourceLots.forEach { lot ->
            if (remaining <= DUST_UNITS) {
                newLots.add(lot)
            } else {
                val taken = min(lot.units, remaining)
                val cost = taken * lot.costBasisJpyPerUnit
                val proceeds = taken * salePriceJpy - (if (grossProceedsJpy > 0.0) feeJpy * (taken / sellUnits) else 0.0)
                val gain = proceeds - cost
                val heldMonths = (ensured.ageMonths - lot.acquiredAgeMonths).coerceAtLeast(0)
                if (gain >= 0.0) {
                    if (heldMonths >= 12) ltGainJpy += gain else stGainJpy += gain
                } else {
                    lossJpy += abs(gain)
                }
                val left = lot.units - taken
                if (left > DUST_UNITS) {
                    newLots.add(lot.copy(units = left))
                }
                remaining -= taken
            }
        }

        val baseStats = rolloverTaxYear(market.stats, ensured.ageYears)
        // Tax-loss harvesting: losses offset ST gains first, then LT gains within the same year
        val prevTaxableSt = (baseStats.shortTermGainsYearJpy - baseStats.lossesYearJpy).coerceAtLeast(0.0)
        val prevCarryLossAfterSt = (baseStats.lossesYearJpy - baseStats.shortTermGainsYearJpy).coerceAtLeast(0.0)
        val prevTaxableLt = (baseStats.longTermGainsYearJpy - prevCarryLossAfterSt).coerceAtLeast(0.0)

        val newStTotal = baseStats.shortTermGainsYearJpy + stGainJpy
        val newLtTotal = baseStats.longTermGainsYearJpy + ltGainJpy
        val newLossTotal = baseStats.lossesYearJpy + lossJpy

        val newTaxableSt = (newStTotal - newLossTotal).coerceAtLeast(0.0)
        val newCarryLossAfterSt = (newLossTotal - newStTotal).coerceAtLeast(0.0)
        val newTaxableLt = (newLtTotal - newCarryLossAfterSt).coerceAtLeast(0.0)

        val deltaTaxableSt = (newTaxableSt - prevTaxableSt).coerceAtLeast(0.0)
        val deltaTaxableLt = (newTaxableLt - prevTaxableLt).coerceAtLeast(0.0)
        val stRate = ensured.country.taxRate
        val ltRate = stRate * 0.5
        val taxJpy = deltaTaxableSt * stRate + deltaTaxableLt * ltRate

        val realizedPnlJpy = stGainJpy + ltGainJpy - lossJpy
        val netProceedsJpy = (grossProceedsJpy - feeJpy - taxJpy).coerceAtLeast(0.0)
        val netProceedsLocal = SimulationEngine.fromJpy(netProceedsJpy, ensured.country)

        val remainingUnits = newLots.sumOf { it.units }
        val updatedPositions = if (remainingUnits <= DUST_UNITS) {
            market.positions.filterNot { it.instrumentId == instrumentId }
        } else {
            val newAvg = newLots.sumOf { it.units * it.costBasisJpyPerUnit } / remainingUnits
            market.positions.map {
                if (it.instrumentId == instrumentId) {
                    it.copy(units = remainingUnits, avgCostJpy = newAvg, lots = newLots)
                } else it
            }
        }

        val sym = ensured.country.currencySymbol
        val taxLocal = SimulationEngine.fromJpy(taxJpy, ensured.country)
        val pnlLocal = SimulationEngine.fromJpy(realizedPnlJpy, ensured.country)
        val ledgerNote = buildString {
            if (taxJpy > 0.0) append("Tax ${SimulationEngine.formatMoney(taxLocal, sym)}")
            if (feeJpy > 0.0) {
                if (isNotEmpty()) append(", ")
                append("Fee ${SimulationEngine.formatMoney(SimulationEngine.fromJpy(feeJpy, ensured.country), sym)}")
            }
        }
        val entry = TradeLedgerEntry(
            id = UUID.randomUUID().toString(),
            ageMonths = ensured.ageMonths,
            ageLabel = ensured.formattedAge(),
            action = actionTag,
            symbol = inst.symbol,
            units = sellUnits,
            priceJpy = salePriceJpy,
            amountJpy = netProceedsJpy,
            pnlJpy = realizedPnlJpy,
            note = ledgerNote
        )
        val updatedStats = baseStats.copy(
            realizedPnlJpy = baseStats.realizedPnlJpy + realizedPnlJpy,
            shortTermGainsYearJpy = newStTotal,
            longTermGainsYearJpy = newLtTotal,
            lossesYearJpy = newLossTotal,
            taxesPaidJpy = baseStats.taxesPaidJpy + taxJpy,
            feesPaidJpy = baseStats.feesPaidJpy + feeJpy,
            tradesExecuted = baseStats.tradesExecuted + 1
        )
        val updatedOrders = if (remainingUnits <= DUST_UNITS) {
            market.pendingOrders.filterNot { it.instrumentId == instrumentId && it.type != MarketOrderType.LIMIT_BUY }
        } else market.pendingOrders

        val updatedState = ensured.copy(
            money = ensured.money + netProceedsLocal,
            market = market.copy(
                positions = updatedPositions,
                pendingOrders = updatedOrders,
                ledger = (listOf(entry) + market.ledger).take(MarketCatalog.LEDGER_CAP),
                stats = updatedStats,
                advisor = market.advisor?.copy(totalFeesPaidJpy = market.advisor.totalFeesPaidJpy + feeJpy)
            )
        )
        val sign = if (pnlLocal >= 0.0) "+" else "-"
        val desc = "Sold ${formatUnits(sellUnits)} ${inst.symbol} for ${SimulationEngine.formatTradeMoney(netProceedsLocal, sym)} (P&L $sign${SimulationEngine.formatTradeMoney(abs(pnlLocal), sym)})."
        return SimulationResult(
            withEvent(
                updatedState.copy(peakNetWorth = max(updatedState.peakNetWorth, updatedState.netWorth)),
                EventCategory.FINANCE,
                "Sold ${inst.symbol}",
                desc,
                deltaSummary = "$sign${SimulationEngine.formatMoney(abs(pnlLocal), sym)}"
            ),
            soundCue = if (realizedPnlJpy >= 0.0) SoundCue.MILESTONE else SoundCue.WARNING
        )
    }

    fun placeOrder(
        state: LifeState,
        instrumentId: String,
        type: MarketOrderType,
        targetPriceLocal: Double,
        amountLocalOrUnits: Double,
        sellAll: Boolean = false
    ): SimulationResult {
        val ensured = ensureInitialized(state)
        val inst = ensured.market.instrumentById(instrumentId) ?: return SimulationResult(ensured, soundCue = SoundCue.WARNING)
        if (!canTradeClass(ensured, inst.assetClass) || inst.isDelisted) {
            return SimulationResult(withEvent(ensured, EventCategory.FINANCE, "Order Blocked", "Cannot place orders on ${inst.symbol} right now."), soundCue = SoundCue.WARNING)
        }
        if (!targetPriceLocal.isFinite() || targetPriceLocal <= 0.0) return SimulationResult(ensured, soundCue = SoundCue.WARNING)
        val targetJpy = SimulationEngine.toJpy(targetPriceLocal, ensured.country)
        val storedValue = if (type == MarketOrderType.LIMIT_BUY) {
            if (!amountLocalOrUnits.isFinite() || amountLocalOrUnits <= 0.0) return SimulationResult(ensured, soundCue = SoundCue.WARNING)
            SimulationEngine.toJpy(amountLocalOrUnits, ensured.country)
        } else {
            val pos = ensured.market.positionFor(instrumentId) ?: return SimulationResult(ensured, soundCue = SoundCue.WARNING)
            if (sellAll) pos.units else amountLocalOrUnits.coerceIn(0.0, pos.units)
        }
        if (storedValue <= 0.0) return SimulationResult(ensured, soundCue = SoundCue.WARNING)
        val order = PendingMarketOrder(
            id = UUID.randomUUID().toString(),
            instrumentId = inst.id,
            symbol = inst.symbol,
            type = type,
            targetPriceJpy = targetJpy,
            amountOrUnits = storedValue,
            sellAll = sellAll,
            createdAgeMonths = ensured.ageMonths
        )
        val sym = ensured.country.currencySymbol
        val desc = "${type.label} set on ${inst.symbol} at ${SimulationEngine.formatTradeMoney(targetPriceLocal, sym)}."
        return SimulationResult(
            withEvent(ensured.copy(market = ensured.market.copy(pendingOrders = ensured.market.pendingOrders + order)), EventCategory.FINANCE, "Order Placed", desc),
            soundCue = SoundCue.TAP
        )
    }

    fun cancelOrder(state: LifeState, orderId: String): SimulationResult = SimulationResult(
        state.copy(market = state.market.copy(pendingOrders = state.market.pendingOrders.filterNot { it.id == orderId })),
        soundCue = SoundCue.TAP
    )

    fun setDcaPlan(state: LifeState, instrumentId: String, annualAmountLocal: Double): SimulationResult {
        val ensured = ensureInitialized(state)
        val inst = ensured.market.instrumentById(instrumentId) ?: return SimulationResult(ensured, soundCue = SoundCue.WARNING)
        if (!canTradeClass(ensured, inst.assetClass) || inst.isDelisted || !annualAmountLocal.isFinite() || annualAmountLocal <= 0.0) {
            return SimulationResult(ensured, soundCue = SoundCue.WARNING)
        }
        val annualJpy = SimulationEngine.toJpy(annualAmountLocal, ensured.country)
        val others = ensured.market.dcaPlans.filterNot { it.instrumentId == instrumentId }
        val plan = DcaPlan(UUID.randomUUID().toString(), inst.id, inst.symbol, annualJpy, enabled = true)
        val sym = ensured.country.currencySymbol
        return SimulationResult(
            withEvent(
                ensured.copy(market = ensured.market.copy(dcaPlans = others + plan)),
                EventCategory.FINANCE,
                "Auto-Invest Set",
                "DCA plan set for ${inst.symbol}: ${SimulationEngine.formatMoney(annualAmountLocal, sym)}/yr."
            ),
            soundCue = SoundCue.TAP
        )
    }

    fun removeDcaPlan(state: LifeState, planId: String): SimulationResult = SimulationResult(
        state.copy(market = state.market.copy(dcaPlans = state.market.dcaPlans.filterNot { it.id == planId })),
        soundCue = SoundCue.TAP
    )

    fun toggleWatchlist(state: LifeState, instrumentId: String): LifeState {
        val list = state.market.watchlistIds
        val next = if (list.contains(instrumentId)) list - instrumentId else list + instrumentId
        return state.copy(market = state.market.copy(watchlistIds = next))
    }

    fun toggleDrip(state: LifeState, instrumentId: String): LifeState {
        val nextPositions = state.market.positions.map {
            if (it.instrumentId == instrumentId) it.copy(dripEnabled = !it.dripEnabled) else it
        }
        return state.copy(market = state.market.copy(positions = nextPositions))
    }

    fun hireAdvisor(state: LifeState, tier: AdvisorTier, seed: Int = Random.nextInt()): SimulationResult {
        val ensured = ensureInitialized(state)
        val advisor = MarketAdvisor.hireAdvisor(ensured, tier, seed)
            ?: return SimulationResult(
                withEvent(ensured, EventCategory.FINANCE, "Advisor Unavailable", "${tier.label} requires higher net worth."),
                soundCue = SoundCue.WARNING
            )
        return SimulationResult(
            withEvent(
                ensured.copy(market = ensured.market.copy(advisor = advisor)),
                EventCategory.FINANCE,
                "Hired ${advisor.name}",
                "${tier.label} (Rep ${advisor.reputation}, ${(advisor.commissionRate * 1000).roundToInt() / 10.0}% fee)."
            ),
            soundCue = SoundCue.MILESTONE
        )
    }

    fun fireAdvisor(state: LifeState): SimulationResult = SimulationResult(
        withEvent(state.copy(market = state.market.copy(advisor = null)), EventCategory.FINANCE, "Advisor Dismissed", "You switched back to self-directed trading."),
        soundCue = SoundCue.TAP
    )

    fun updateAdvisorSettings(state: LifeState, strategy: AdvisorStrategy, autoRebalance: Boolean): LifeState {
        val adv = state.market.advisor ?: return state
        return state.copy(market = state.market.copy(advisor = adv.copy(strategy = strategy, autoRebalance = autoRebalance)))
    }

    fun askNpcOpinion(state: LifeState, instrumentId: String, seed: Int = Random.nextInt()): SimulationResult {
        val ensured = ensureInitialized(state)
        val inst = ensured.market.instrumentById(instrumentId) ?: return SimulationResult(ensured, soundCue = SoundCue.TAP)
        val people = ensured.relationships.filter { it.isAlive && it.role.name != "PET" && it.ageMonths >= 12 * 12 }
        val r = Random(seed)
        val quote = if (people.isEmpty()) {
            "Nobody in your circle knows enough about ${inst.symbol} to weigh in."
        } else {
            val person = people.random(r)
            MarketCatalog.pickOpinionLine(person.name, person.role.label, inst, person.closeness, ensured.stats.smarts, r)
        }
        return SimulationResult(withEvent(ensured, EventCategory.RELATIONSHIP, "Market Opinion", quote), soundCue = SoundCue.TAP)
    }

    fun isInsiderDecisionId(id: String): Boolean = id.startsWith(MarketCatalog.INSIDER_DECISION_PREFIX)

    fun resolveInsiderDecision(state: LifeState, choiceId: String, seed: Int = Random.nextInt()): SimulationResult {
        val tip = state.market.activeInsiderTip
            ?: return SimulationResult(state, soundCue = SoundCue.TAP)
        val cleared = state.copy(market = state.market.copy(activeInsiderTip = null))
        if (choiceId != "act") {
            return SimulationResult(
                withEvent(
                    cleared.copy(stats = cleared.stats.copy(karma = cleared.stats.karma + 6, discipline = cleared.stats.discipline + 3).clamped()),
                    EventCategory.FINANCE,
                    "Declined Insider Tip",
                    "You ignored the whispered tip on ${tip.symbol} and kept your record clean.",
                    deltaSummary = "+6 Karma"
                ),
                soundCue = SoundCue.TAP
            )
        }
        val r = Random(seed)
        val sym = cleared.country.currencySymbol
        val spendLocal = SimulationEngine.fromJpy(tip.suggestedCashJpy, cleared.country).coerceAtMost(cleared.money * 0.5).coerceAtLeast(0.0)
        val caught = r.nextFloat() < (0.34f - (cleared.skills.streetSmarts / 250f)).coerceAtLeast(0.15f)
        return if (caught) {
            val fine = spendLocal * 0.65 + SimulationEngine.localCostFromUsd(4_000.0, cleared.country)
            val newMoney = (cleared.money - fine).coerceAtLeast(0.0)
            val prisonAdd = if (r.nextFloat() < 0.45f) 18 else 0
            val next = cleared.copy(
                money = newMoney,
                prisonMonthsRemaining = cleared.prisonMonthsRemaining + prisonAdd,
                criminalRecordCount = cleared.criminalRecordCount + 1,
                stats = cleared.stats.copy(karma = cleared.stats.karma - 18, happiness = cleared.stats.happiness - 14).clamped()
            )
            val jailNote = if (prisonAdd > 0) " and $prisonAdd months in prison" else ""
            SimulationResult(
                withEvent(
                    next,
                    EventCategory.CRIME,
                    "Insider Trading Busted",
                    "Regulators flagged your ${tip.symbol} trade! Fined ${SimulationEngine.formatMoney(fine, sym)}$jailNote.",
                    deltaSummary = "-${SimulationEngine.formatMoney(fine, sym)}, -18 Karma"
                ),
                soundCue = SoundCue.WARNING
            )
        } else {
            val accurate = r.nextDouble() < tip.accuracyChance
            val pnlLocal = if (accurate) spendLocal * (tip.magnitudePct / 100.0) else -spendLocal * 0.25
            val newMoney = (cleared.money + pnlLocal).coerceAtLeast(0.0)
            val pnlJpy = SimulationEngine.toJpy(pnlLocal, cleared.country)
            val ledger = TradeLedgerEntry(
                id = UUID.randomUUID().toString(),
                ageMonths = cleared.ageMonths,
                ageLabel = cleared.formattedAge(),
                action = "INSIDER",
                symbol = tip.symbol,
                units = 0.0,
                priceJpy = 0.0,
                amountJpy = pnlJpy,
                pnlJpy = pnlJpy,
                note = if (accurate) "Tip hit" else "Tip flopped"
            )
            val next = cleared.copy(
                money = newMoney,
                peakNetWorth = max(cleared.peakNetWorth, newMoney + cleared.totalAssetValue),
                stats = cleared.stats.copy(karma = cleared.stats.karma - 10, happiness = cleared.stats.happiness + if (accurate) 10 else -6).clamped(),
                market = cleared.market.copy(
                    ledger = (listOf(ledger) + cleared.market.ledger).take(MarketCatalog.LEDGER_CAP),
                    stats = cleared.market.stats.copy(realizedPnlJpy = cleared.market.stats.realizedPnlJpy + pnlJpy)
                )
            )
            val sign = if (pnlLocal >= 0) "+" else "-"
            SimulationResult(
                withEvent(
                    next,
                    EventCategory.CRIME,
                    if (accurate) "Insider Trade Paid Off" else "Insider Tip Backfired",
                    "You traded on whispered news around ${tip.symbol} ($sign${SimulationEngine.formatMoney(abs(pnlLocal), sym)}).",
                    deltaSummary = "$sign${SimulationEngine.formatMoney(abs(pnlLocal), sym)}, -10 Karma"
                ),
                soundCue = if (accurate) SoundCue.MILESTONE else SoundCue.WARNING
            )
        }
    }

    fun tick(
        state: LifeState,
        newAgeMonths: Int,
        stepMonths: Int,
        ageLabel: String,
        bypassEvents: Boolean,
        activeKeepsakes: Set<String>,
        r: Random
    ): MarketTickResult {
        val fractionOfYear = stepMonths / 12.0
        val newYears = newAgeMonths / 12
        val hasLedger = activeKeepsakes.contains(MemoryKeepsakeIds.RED_PENCIL_LEDGER)
        var market = ensureInitialized(state).market
        var moneyLocal = state.money
        val events = mutableListOf<LifeEventEntry>()
        var cue: SoundCue? = null
        var news = market.news.toMutableList()
        var ledger = market.ledger.toMutableList()
        var stats = rolloverTaxYear(market.stats, newYears)
        var advisor = market.advisor

        // 1. Macro Regime transition & rates/inflation
        var regime = market.regime
        var regimeMonthsLeft = market.regimeMonthsLeft - stepMonths
        var interestRate = market.interestRatePct
        var inflation = market.inflationPct
        if (regimeMonthsLeft <= 0) {
            regime = nextRegime(regime, r)
            regimeMonthsLeft = 18 + r.nextInt(31)
            val regimeNews = MarketNews.generateRegimeNews(regime, newAgeMonths, ageLabel, state.skills.finance, hasLedger, r)
            news.add(0, regimeNews)
            if (state.ageYears >= MarketCatalog.CUSTODIAL_MIN_AGE) {
                events.add(
                    LifeEventEntry(
                        id = UUID.randomUUID().toString(),
                        ageMonths = newAgeMonths,
                        ageLabel = ageLabel,
                        category = EventCategory.FINANCE,
                        title = "Market Shift: ${regime.label}",
                        description = regime.summary
                    )
                )
            }
        }
        val (targetRate, targetInfl) = when (regime) {
            MarketRegime.EXPANSION -> 3.5 to 2.5
            MarketRegime.BOOM_BUBBLE -> 4.6 to 3.8
            MarketRegime.STAGFLATION -> 6.4 to 6.2
            MarketRegime.RECESSION -> 2.1 to 1.6
            MarketRegime.CRASH -> 1.2 to 0.8
            MarketRegime.RECOVERY -> 2.8 to 2.2
        }
        interestRate = (interestRate + (targetRate - interestRate) * 0.35 * fractionOfYear + (r.nextDouble() - 0.5) * 0.35 * fractionOfYear).coerceIn(0.25, 10.5)
        inflation = (inflation + (targetInfl - inflation) * 0.35 * fractionOfYear + (r.nextDouble() - 0.5) * 0.4 * fractionOfYear).coerceIn(-0.5, 12.0)

        // 2. Tick all instruments (sector/regime/rate correlation + earnings + splits + delistings + replacements)
        val rateDelta = interestRate - market.interestRatePct
        val replacementQueue = mutableListOf<MarketInstrument>()
        var replacementCounter = market.replacementCounter
        val skillEdge = (state.skills.finance / 100.0) * 0.025 + (if (state.traits.contains(LifeTrait.LUCKY)) 0.015 else 0.0) + (if (hasLedger) 0.02 else 0.0)

        val updatedInstruments = market.instruments.map { inst ->
            if (inst.isDelisted) return@map inst
            val open = inst.priceJpy
            val regimeDrift = regimeDriftFor(regime, inst.assetClass)
            val rateDrag = when (inst.assetClass) {
                MarketAssetClass.BOND -> {
                    val dur = when (inst.bondMaturityYears) {
                        2 -> 1.6
                        4 -> 2.8
                        5 -> 3.6
                        7 -> 4.8
                        10 -> 6.5
                        else -> 3.0
                    }
                    val tipsBonus = if (inst.id == "bnd_tips") (inflation - 2.5) * 0.012 else 0.0
                    -rateDelta * dur * 0.01 + tipsBonus
                }
                MarketAssetClass.COMMODITY -> (inflation - 2.5) * 0.018 * fractionOfYear
                else -> 0.0
            }
            val shock = (r.nextDouble() - 0.48) * 2.0 * inst.volatility * kotlin.math.sqrt(fractionOfYear)
            val earningsSwing = if (inst.assetClass == MarketAssetClass.BLUE_CHIP && r.nextDouble() < 0.25 * fractionOfYear) {
                if (r.nextDouble() < 0.58) 0.06 + r.nextDouble() * 0.07 else -(0.05 + r.nextDouble() * 0.07)
            } else 0.0
            val cryptoCycle = if (inst.assetClass == MarketAssetClass.CRYPTO && r.nextDouble() < 0.14 * fractionOfYear) {
                if (r.nextDouble() < 0.52) 0.45 + r.nextDouble() * 0.95 else -(0.32 + r.nextDouble() * 0.30)
            } else 0.0
            val appliedSignal = inst.pendingSignal * 0.65
            val totalMove = (inst.annualDrift + regimeDrift + skillEdge * 0.5) * fractionOfYear + rateDrag + shock + earningsSwing + cryptoCycle + appliedSignal

            // Delisting / rug pull / junk bond default
            val defaultChance = inst.defaultRisk * fractionOfYear * when (regime) {
                MarketRegime.CRASH -> 1.9
                MarketRegime.RECESSION -> 1.4
                else -> 1.0
            }
            if (inst.defaultRisk > 0.0 && r.nextDouble() < defaultChance) {
                val label = if (inst.assetClass == MarketAssetClass.CRYPTO) "Rug-Pulled" else if (inst.assetClass == MarketAssetClass.BOND) "Defaulted" else "Delisted"
                news.add(
                    0,
                    MarketNewsItem(
                        id = UUID.randomUUID().toString(),
                        ageMonths = newAgeMonths,
                        ageLabel = ageLabel,
                        headline = "${inst.symbol} $label",
                        detail = "${inst.name} collapsed and halted trading.",
                        sentiment = NewsSentiment.WARNING,
                        relatedClass = inst.assetClass,
                        relatedSymbol = inst.symbol,
                        reliability = 100
                    )
                )
                if (market.positionFor(inst.id) != null || market.watchlistIds.contains(inst.id)) {
                    events.add(
                        LifeEventEntry(
                            id = UUID.randomUUID().toString(),
                            ageMonths = newAgeMonths,
                            ageLabel = ageLabel,
                            category = EventCategory.FINANCE,
                            title = "${inst.symbol} $label",
                            description = "${inst.name} collapsed to zero."
                        )
                    )
                    cue = SoundCue.WARNING
                }
                replacementCounter += 1
                replacementQueue += spawnReplacement(inst, replacementCounter, newAgeMonths, r)
                return@map inst.copy(
                    prevPriceJpy = open,
                    priceJpy = 0.0,
                    isDelisted = true,
                    delistedAtAgeMonths = newAgeMonths,
                    pendingSignal = 0.0,
                    history = (inst.history + OhlcCandle(newAgeMonths, open, open, 0.0, 0.0)).takeLast(MarketCatalog.HISTORY_CAP)
                )
            }

            val close = (open * (1.0 + totalMove)).coerceAtLeast(if (inst.assetClass == MarketAssetClass.BOND) open * 0.55 else 0.5)
            val spread = max(open, close) * (0.012 + r.nextDouble() * inst.volatility * 0.14 * fractionOfYear)
            val candle = OhlcCandle(
                ageMonths = newAgeMonths,
                open = open,
                high = max(open, close) + spread,
                low = (min(open, close) - spread).coerceAtLeast(0.2),
                close = close
            )
            // Seed a fresh forward signal occasionally for news/advisor alignment
            val nextSignal = if (r.nextDouble() < 0.20 * fractionOfYear) {
                if (r.nextDouble() < 0.52) 0.08 + r.nextDouble() * 0.10 else -(0.07 + r.nextDouble() * 0.10)
            } else 0.0
            if (nextSignal != 0.0) {
                val tickerNews = MarketNews.generateTickerNews(inst, nextSignal > 0.0, newAgeMonths, ageLabel, state.skills.finance, hasLedger, r)
                if (news.size < MarketCatalog.NEWS_CAP * 2) {
                    news.add(0, tickerNews)
                }
            }
            inst.copy(
                prevPriceJpy = open,
                priceJpy = close,
                pendingSignal = nextSignal,
                history = (inst.history + candle).takeLast(MarketCatalog.HISTORY_CAP)
            )
        } + replacementQueue

        val instMap = updatedInstruments.associateBy { it.id }

        // 3. Watchlist price swing alerts
        market.watchlistIds.forEach { wid ->
            val inst = instMap[wid] ?: return@forEach
            if (!inst.isDelisted && abs(inst.changePct) >= 18.0 && state.ageYears >= MarketCatalog.CUSTODIAL_MIN_AGE) {
                val dir = if (inst.changePct > 0) "jumped" else "dropped"
                events.add(
                    LifeEventEntry(
                        id = UUID.randomUUID().toString(),
                        ageMonths = newAgeMonths,
                        ageLabel = ageLabel,
                        category = EventCategory.FINANCE,
                        title = "Watchlist Alert: ${inst.symbol}",
                        description = "${inst.name} $dir ${String.format("%.1f", abs(inst.changePct))}%."
                    )
                )
            }
        }

        // 4. Clean out delisted holdings, pay dividends & bond coupons, settle bond maturities
        var positions = market.positions.toMutableList()
        val survivingPositions = mutableListOf<MarketPosition>()
        var dividendsTotalJpy = 0.0
        var couponsTotalJpy = 0.0
        var extraTaxJpy = 0.0
        val sym = state.country.currencySymbol

        positions.forEach { pos ->
            val inst = instMap[pos.instrumentId]
            if (inst == null || inst.isDelisted) {
                val lossJpy = pos.totalCostJpy
                stats = stats.copy(
                    realizedPnlJpy = stats.realizedPnlJpy - lossJpy,
                    lossesYearJpy = stats.lossesYearJpy + lossJpy
                )
                ledger.add(
                    0,
                    TradeLedgerEntry(
                        id = UUID.randomUUID().toString(),
                        ageMonths = newAgeMonths,
                        ageLabel = ageLabel,
                        action = "DELIST",
                        symbol = pos.symbol,
                        units = pos.units,
                        priceJpy = 0.0,
                        amountJpy = 0.0,
                        pnlJpy = -lossJpy,
                        note = "Written off"
                    )
                )
                return@forEach
            }

            // Bond Maturity (settled once)
            if (pos.assetClass == MarketAssetClass.BOND && pos.bondMaturesAtAgeMonths != null && newAgeMonths >= pos.bondMaturesAtAgeMonths) {
                val principalJpy = if (pos.faceValueJpy > 0.0) pos.faceValueJpy else pos.units * inst.priceJpy
                val principalLocal = SimulationEngine.fromJpy(principalJpy, state.country)
                moneyLocal += principalLocal
                ledger.add(
                    0,
                    TradeLedgerEntry(
                        id = UUID.randomUUID().toString(),
                        ageMonths = newAgeMonths,
                        ageLabel = ageLabel,
                        action = "MATURITY",
                        symbol = pos.symbol,
                        units = pos.units,
                        priceJpy = inst.priceJpy,
                        amountJpy = principalJpy,
                        note = "Bond matured"
                    )
                )
                events.add(
                    LifeEventEntry(
                        id = UUID.randomUUID().toString(),
                        ageMonths = newAgeMonths,
                        ageLabel = ageLabel,
                        category = EventCategory.FINANCE,
                        title = "Bond Matured: ${pos.symbol}",
                        description = "Principal of ${SimulationEngine.formatMoney(principalLocal, sym)} returned to cash."
                    )
                )
                cue = SoundCue.MILESTONE
                return@forEach
            }

            var updatedPos = pos
            // Dividends (stocks & ETFs)
            if (inst.dividendYield > 0.0) {
                val grossDivJpy = pos.units * inst.priceJpy * inst.dividendYield * fractionOfYear
                if (grossDivJpy > 1.0) {
                    val tax = grossDivJpy * (state.country.taxRate * 0.5)
                    val netDivJpy = grossDivJpy - tax
                    dividendsTotalJpy += netDivJpy
                    extraTaxJpy += tax
                    if (pos.dripEnabled && inst.priceJpy > 0.0) {
                        val added = netDivJpy / inst.priceJpy
                        val newUnits = pos.units + added
                        val newAvg = ((pos.units * pos.avgCostJpy) + netDivJpy) / newUnits
                        updatedPos = pos.copy(
                            units = newUnits,
                            avgCostJpy = newAvg,
                            lots = pos.lots + MarketTaxLot(UUID.randomUUID().toString(), added, inst.priceJpy, newAgeMonths)
                        )
                    } else {
                        moneyLocal += SimulationEngine.fromJpy(netDivJpy, state.country)
                    }
                    ledger.add(
                        0,
                        TradeLedgerEntry(
                            id = UUID.randomUUID().toString(),
                            ageMonths = newAgeMonths,
                            ageLabel = ageLabel,
                            action = "DIVIDEND",
                            symbol = pos.symbol,
                            units = 0.0,
                            priceJpy = inst.priceJpy,
                            amountJpy = netDivJpy,
                            note = if (pos.dripEnabled) "DRIP reinvested" else "Cash payout"
                        )
                    )
                }
            }
            // Bond coupons (municipal bonds are tax-exempt!)
            if (inst.couponRate > 0.0) {
                val baseVal = if (pos.faceValueJpy > 0.0) pos.faceValueJpy else pos.units * inst.priceJpy
                val grossCouponJpy = baseVal * inst.couponRate * fractionOfYear
                if (grossCouponJpy > 1.0) {
                    val tax = if (inst.isTaxExempt) 0.0 else grossCouponJpy * state.country.taxRate
                    val netCouponJpy = grossCouponJpy - tax
                    couponsTotalJpy += netCouponJpy
                    extraTaxJpy += tax
                    moneyLocal += SimulationEngine.fromJpy(netCouponJpy, state.country)
                    ledger.add(
                        0,
                        TradeLedgerEntry(
                            id = UUID.randomUUID().toString(),
                            ageMonths = newAgeMonths,
                            ageLabel = ageLabel,
                            action = "COUPON",
                            symbol = pos.symbol,
                            units = 0.0,
                            priceJpy = inst.priceJpy,
                            amountJpy = netCouponJpy,
                            note = if (inst.isTaxExempt) "Tax-exempt" else "Bond coupon"
                        )
                    )
                }
            }
            survivingPositions.add(updatedPos)
        }
        stats = stats.copy(
            dividendsEarnedJpy = stats.dividendsEarnedJpy + dividendsTotalJpy,
            couponsEarnedJpy = stats.couponsEarnedJpy + couponsTotalJpy,
            taxesPaidJpy = stats.taxesPaidJpy + extraTaxJpy
        )

        // Assemble working state for automated DCA / Limit / TP / SL / Advisor actions
        var workingMarket = market.copy(
            regime = regime,
            regimeMonthsLeft = regimeMonthsLeft,
            interestRatePct = interestRate,
            inflationPct = inflation,
            instruments = updatedInstruments,
            positions = survivingPositions,
            news = news.take(MarketCatalog.NEWS_CAP),
            ledger = ledger.take(MarketCatalog.LEDGER_CAP),
            stats = stats,
            advisor = advisor,
            replacementCounter = replacementCounter
        )
        var workingState = state.copy(ageMonths = newAgeMonths, money = moneyLocal, market = workingMarket)

        // 5. Execute Recurring Auto-Invest (DCA) plans
        if (state.prisonMonthsRemaining == 0) {
            workingMarket.dcaPlans.filter { it.enabled }.forEach { plan ->
                val inst = workingState.market.instrumentById(plan.instrumentId) ?: return@forEach
                if (inst.isDelisted || !canTradeClass(workingState, inst.assetClass)) return@forEach
                val stepLocal = SimulationEngine.fromJpy(plan.annualAmountJpy * fractionOfYear, workingState.country)
                if (stepLocal > 0.0 && workingState.money >= stepLocal) {
                    val res = buyMarket(workingState, inst.id, stepLocal, activeKeepsakes)
                    workingState = res.state
                }
            }
        }

        // 6. Execute pending Limit Buy / Take Profit / Stop Loss orders
        val triggeredIds = mutableSetOf<String>()
        workingState.market.pendingOrders.forEach { order ->
            val inst = workingState.market.instrumentById(order.instrumentId) ?: run {
                triggeredIds.add(order.id)
                return@forEach
            }
            if (inst.isDelisted) {
                triggeredIds.add(order.id)
                return@forEach
            }
            when (order.type) {
                MarketOrderType.LIMIT_BUY -> if (inst.priceJpy <= order.targetPriceJpy) {
                    val cashLocal = SimulationEngine.fromJpy(order.amountOrUnits, workingState.country)
                    if (workingState.money >= cashLocal && cashLocal > 0.0) {
                        workingState = buyMarket(workingState, inst.id, cashLocal, activeKeepsakes).state
                        cue = SoundCue.MILESTONE
                    }
                    triggeredIds.add(order.id)
                }
                MarketOrderType.TAKE_PROFIT -> if (inst.priceJpy >= order.targetPriceJpy) {
                    val pos = workingState.market.positionFor(inst.id)
                    if (pos != null) {
                        val qty = if (order.sellAll) pos.units else order.amountOrUnits.coerceAtMost(pos.units)
                        workingState = sellMarket(workingState, inst.id, qty, activeKeepsakes, actionTag = "TAKE_PROFIT").state
                        cue = SoundCue.MILESTONE
                    }
                    triggeredIds.add(order.id)
                }
                MarketOrderType.STOP_LOSS -> if (inst.priceJpy <= order.targetPriceJpy) {
                    val pos = workingState.market.positionFor(inst.id)
                    if (pos != null) {
                        val qty = if (order.sellAll) pos.units else order.amountOrUnits.coerceAtMost(pos.units)
                        workingState = sellMarket(workingState, inst.id, qty, activeKeepsakes, actionTag = "STOP_LOSS").state
                        cue = SoundCue.WARNING
                    }
                    triggeredIds.add(order.id)
                }
            }
        }
        if (triggeredIds.isNotEmpty()) {
            workingState = workingState.copy(
                market = workingState.market.copy(
                    pendingOrders = workingState.market.pendingOrders.filterNot { triggeredIds.contains(it.id) }
                )
            )
        }

        // 7. Advisor annual management fee & optional rebalance check
        val adv = workingState.market.advisor
        if (adv != null && workingState.market.totalValueJpy() > 0.0) {
            val feeJpy = workingState.market.totalValueJpy() * adv.tier.annualFeeRate * fractionOfYear
            val feeLocal = SimulationEngine.fromJpy(feeJpy, workingState.country).coerceAtMost(workingState.money)
            workingState = workingState.copy(
                money = (workingState.money - feeLocal).coerceAtLeast(0.0),
                market = workingState.market.copy(
                    advisor = adv.copy(totalFeesPaidJpy = adv.totalFeesPaidJpy + SimulationEngine.toJpy(feeLocal, workingState.country)),
                    stats = workingState.market.stats.copy(feesPaidJpy = workingState.market.stats.feesPaidJpy + SimulationEngine.toJpy(feeLocal, workingState.country))
                )
            )
            if (adv.autoRebalance && state.prisonMonthsRemaining == 0 && MarketAdvisor.rebalanceDriftNote(workingState.market, adv.strategy)) {
                events.add(
                    LifeEventEntry(
                        id = UUID.randomUUID().toString(),
                        ageMonths = newAgeMonths,
                        ageLabel = ageLabel,
                        category = EventCategory.FINANCE,
                        title = "Advisor Rebalanced Notes",
                        description = "${adv.name} flagged allocation drift against your ${adv.strategy.label} target."
                    )
                )
            }
        }

        // 8. Rare Insider Trading Tip Decision (adults 18+ outside prison, outside general 4/12mo quota)
        var insiderDecision: PendingDecision? = null
        if (!bypassEvents && newYears >= MarketCatalog.FULL_TRADING_MIN_AGE && state.prisonMonthsRemaining == 0 && workingState.money >= SimulationEngine.localCostFromUsd(2_500.0, state.country)) {
            if (workingState.market.activeInsiderTip == null) {
                val insiderSeed = (((state.lifeId.hashCode() * 31) + newAgeMonths) * 31 + stepMonths) xor 0x5A5A5A5A
                val insiderRng = Random(insiderSeed)
                if (insiderRng.nextDouble() < 0.045 * fractionOfYear) {
                    val candidates = workingState.market.instruments.filter { !it.isDelisted && (it.assetClass == MarketAssetClass.BLUE_CHIP || it.assetClass == MarketAssetClass.PENNY_STOCK) }
                    if (candidates.isNotEmpty()) {
                        val target = candidates.random(insiderRng)
                        val bullish = insiderRng.nextBoolean()
                        val mag = 22 + insiderRng.nextInt(28)
                        val suggestedJpy = SimulationEngine.toJpy(workingState.money * 0.30, state.country)
                        val tip = InsiderTipState(
                            id = UUID.randomUUID().toString(),
                            instrumentId = target.id,
                            symbol = target.symbol,
                            name = target.name,
                            bullish = bullish,
                            magnitudePct = mag,
                            suggestedCashJpy = suggestedJpy,
                            accuracyChance = if (hasLedger) 0.85 else 0.72
                        )
                        workingState = workingState.copy(market = workingState.market.copy(activeInsiderTip = tip))
                        val dirWord = if (bullish) "surge" else "drop"
                        insiderDecision = PendingDecision(
                            id = "${MarketCatalog.INSIDER_DECISION_PREFIX}${tip.id}",
                            category = EventCategory.CRIME,
                            title = "Whispered Insider Tip",
                            prompt = "A friend inside ${target.name} whispers ${target.symbol} will $dirWord ~${mag}% before next earnings.",
                            choices = listOf(
                                DecisionChoice("act", "Trade on the Tip", "High payout, risks regulator fine or prison", "Illegal"),
                                DecisionChoice("decline", "Decline & Report", "+Karma, clean record", "Safe")
                            )
                        )
                    }
                }
            }
        }

        return MarketTickResult(
            market = workingState.market,
            moneyLocal = workingState.money,
            events = events,
            insiderDecision = insiderDecision,
            cue = cue
        )
    }

    private fun rolloverTaxYear(stats: MarketStats, newYears: Int): MarketStats =
        if (newYears > stats.taxYear) {
            stats.copy(
                taxYear = newYears,
                shortTermGainsYearJpy = 0.0,
                longTermGainsYearJpy = 0.0,
                lossesYearJpy = 0.0
            )
        } else stats

    private fun nextRegime(current: MarketRegime, r: Random): MarketRegime {
        val roll = r.nextFloat()
        return when (current) {
            MarketRegime.EXPANSION -> when {
                roll < 0.34f -> MarketRegime.BOOM_BUBBLE
                roll < 0.56f -> MarketRegime.STAGFLATION
                roll < 0.78f -> MarketRegime.RECESSION
                else -> MarketRegime.EXPANSION
            }
            MarketRegime.BOOM_BUBBLE -> when {
                roll < 0.45f -> MarketRegime.CRASH
                roll < 0.75f -> MarketRegime.RECESSION
                else -> MarketRegime.STAGFLATION
            }
            MarketRegime.STAGFLATION -> when {
                roll < 0.42f -> MarketRegime.RECESSION
                roll < 0.72f -> MarketRegime.RECOVERY
                else -> MarketRegime.EXPANSION
            }
            MarketRegime.RECESSION -> when {
                roll < 0.30f -> MarketRegime.CRASH
                roll < 0.80f -> MarketRegime.RECOVERY
                else -> MarketRegime.STAGFLATION
            }
            MarketRegime.CRASH -> MarketRegime.RECOVERY
            MarketRegime.RECOVERY -> if (roll < 0.75f) MarketRegime.EXPANSION else MarketRegime.BOOM_BUBBLE
        }
    }

    private fun regimeDriftFor(regime: MarketRegime, assetClass: MarketAssetClass): Double = when (regime) {
        MarketRegime.EXPANSION -> when (assetClass) {
            MarketAssetClass.BLUE_CHIP -> 0.04
            MarketAssetClass.PENNY_STOCK -> 0.06
            MarketAssetClass.ETF_FUND -> 0.03
            MarketAssetClass.CRYPTO -> 0.08
            MarketAssetClass.BOND -> 0.00
            MarketAssetClass.COMMODITY -> 0.01
        }
        MarketRegime.BOOM_BUBBLE -> when (assetClass) {
            MarketAssetClass.BLUE_CHIP -> 0.11
            MarketAssetClass.PENNY_STOCK -> 0.24
            MarketAssetClass.ETF_FUND -> 0.09
            MarketAssetClass.CRYPTO -> 0.38
            MarketAssetClass.BOND -> -0.02
            MarketAssetClass.COMMODITY -> 0.03
        }
        MarketRegime.STAGFLATION -> when (assetClass) {
            MarketAssetClass.BLUE_CHIP -> -0.04
            MarketAssetClass.PENNY_STOCK -> -0.10
            MarketAssetClass.ETF_FUND -> -0.03
            MarketAssetClass.CRYPTO -> -0.12
            MarketAssetClass.BOND -> -0.04
            MarketAssetClass.COMMODITY -> 0.12
        }
        MarketRegime.RECESSION -> when (assetClass) {
            MarketAssetClass.BLUE_CHIP -> -0.12
            MarketAssetClass.PENNY_STOCK -> -0.22
            MarketAssetClass.ETF_FUND -> -0.09
            MarketAssetClass.CRYPTO -> -0.26
            MarketAssetClass.BOND -> 0.04
            MarketAssetClass.COMMODITY -> 0.05
        }
        MarketRegime.CRASH -> when (assetClass) {
            MarketAssetClass.BLUE_CHIP -> -0.24
            MarketAssetClass.PENNY_STOCK -> -0.36
            MarketAssetClass.ETF_FUND -> -0.20
            MarketAssetClass.CRYPTO -> -0.45
            MarketAssetClass.BOND -> 0.05
            MarketAssetClass.COMMODITY -> 0.04
        }
        MarketRegime.RECOVERY -> when (assetClass) {
            MarketAssetClass.BLUE_CHIP -> 0.12
            MarketAssetClass.PENNY_STOCK -> 0.18
            MarketAssetClass.ETF_FUND -> 0.10
            MarketAssetClass.CRYPTO -> 0.22
            MarketAssetClass.BOND -> 0.02
            MarketAssetClass.COMMODITY -> 0.02
        }
    }

    private fun spawnReplacement(dead: MarketInstrument, counter: Int, ageMonths: Int, r: Random): MarketInstrument {
        val baseUsd = when (dead.assetClass) {
            MarketAssetClass.PENNY_STOCK -> 0.90 + r.nextDouble() * 1.8
            MarketAssetClass.CRYPTO -> 0.12 + r.nextDouble() * 1.4
            else -> 100.0
        }
        val (sym, nm, sec) = when (dead.assetClass) {
            MarketAssetClass.PENNY_STOCK -> MarketCatalog.replacementPennyNames[counter % MarketCatalog.replacementPennyNames.size]
            MarketAssetClass.CRYPTO -> MarketCatalog.replacementCryptoNames[counter % MarketCatalog.replacementCryptoNames.size]
            else -> Triple("BOND$counter", "Refi Credit Bond $counter", "High Yield")
        }
        val px = baseUsd * SimulationEngine.JPY_PER_USD
        return dead.copy(
            id = "${dead.assetClass.name.lowercase()}_rep_$counter",
            symbol = "$sym$counter",
            name = nm,
            sector = sec,
            priceJpy = px,
            prevPriceJpy = px,
            isDelisted = false,
            delistedAtAgeMonths = -1,
            pendingSignal = 0.0,
            history = listOf(OhlcCandle(ageMonths, px, px, px, px))
        )
    }

    private fun addUnitsToPositions(
        positions: List<MarketPosition>,
        instrument: MarketInstrument,
        unitsToAdd: Double,
        costJpyPerUnit: Double,
        ageMonths: Int
    ): List<MarketPosition> {
        val newLot = MarketTaxLot(UUID.randomUUID().toString(), unitsToAdd, costJpyPerUnit, ageMonths)
        val existing = positions.firstOrNull { it.instrumentId == instrument.id }
        return if (existing == null) {
            val maturesAt = if (instrument.assetClass == MarketAssetClass.BOND && instrument.bondMaturityYears > 0) {
                ageMonths + instrument.bondMaturityYears * 12
            } else null
            positions + MarketPosition(
                instrumentId = instrument.id,
                symbol = instrument.symbol,
                name = instrument.name,
                assetClass = instrument.assetClass,
                units = unitsToAdd,
                avgCostJpy = costJpyPerUnit,
                acquiredAgeMonths = ageMonths,
                dripEnabled = instrument.dividendYield > 0.0,
                bondMaturesAtAgeMonths = maturesAt,
                faceValueJpy = if (instrument.assetClass == MarketAssetClass.BOND) unitsToAdd * costJpyPerUnit else 0.0,
                lots = listOf(newLot)
            )
        } else {
            val totalUnits = existing.units + unitsToAdd
            val newAvg = ((existing.units * existing.avgCostJpy) + (unitsToAdd * costJpyPerUnit)) / totalUnits
            positions.map {
                if (it.instrumentId == instrument.id) {
                    it.copy(
                        units = totalUnits,
                        avgCostJpy = newAvg,
                        faceValueJpy = if (instrument.assetClass == MarketAssetClass.BOND) it.faceValueJpy + (unitsToAdd * costJpyPerUnit) else 0.0,
                        lots = it.lots + newLot
                    )
                } else it
            }
        }
    }

    private fun withEvent(
        state: LifeState,
        category: EventCategory,
        title: String,
        description: String,
        deltaSummary: String = ""
    ): LifeState {
        val entry = LifeEventEntry(
            id = UUID.randomUUID().toString(),
            ageMonths = state.ageMonths,
            ageLabel = state.formattedAge(),
            category = category,
            title = title,
            description = description,
            deltaSummary = deltaSummary
        )
        return state.copy(timeline = (listOf(entry) + state.timeline).take(150))
    }

    fun formatUnits(units: Double): String {
        if (units.isNaN()) return "0.00000"
        if (!units.isFinite()) return "∞"
        return String.format(java.util.Locale.US, "%.5f", units)
    }

    fun sanitizeDecimalInput(raw: String, maxDecimals: Int = 5): String {
        val sb = StringBuilder()
        var dotSeen = false
        var decimals = 0
        for (ch in raw) {
            if (ch.isDigit()) {
                if (dotSeen) {
                    if (decimals >= maxDecimals) continue
                    decimals += 1
                }
                sb.append(ch)
            } else if (ch == '.' && !dotSeen) {
                dotSeen = true
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun maxBuyUnits(cashLocal: Double, priceJpy: Double, feeRate: Double, country: CountryProfile): Double {
        if (!cashLocal.isFinite() || !priceJpy.isFinite() || !feeRate.isFinite()) return 0.0
        if (cashLocal <= 0.0 || priceJpy <= 0.0 || feeRate >= 1.0) return 0.0
        val grossJpy = SimulationEngine.toJpy(cashLocal, country)
        return ((grossJpy * (1.0 - feeRate)).coerceAtLeast(0.0)) / priceJpy
    }

    fun cashForBuyUnits(units: Double, priceJpy: Double, feeRate: Double, country: CountryProfile): Double {
        if (!units.isFinite() || !priceJpy.isFinite() || !feeRate.isFinite()) return 0.0
        if (units <= 0.0 || priceJpy <= 0.0 || feeRate >= 1.0) return 0.0
        val denom = (1.0 - feeRate).coerceAtLeast(1e-6)
        return SimulationEngine.fromJpy((units * priceJpy) / denom, country)
    }

    fun unitsForBuyCash(cashLocal: Double, priceJpy: Double, feeRate: Double, country: CountryProfile): Double =
        maxBuyUnits(cashLocal, priceJpy, feeRate, country)

    fun sellGrossCashForUnits(units: Double, priceJpy: Double, country: CountryProfile): Double {
        if (!units.isFinite() || !priceJpy.isFinite() || units <= 0.0 || priceJpy <= 0.0) return 0.0
        return SimulationEngine.fromJpy(units * priceJpy, country)
    }

    fun sellNetCashForUnits(units: Double, priceJpy: Double, feeRate: Double, country: CountryProfile): Double {
        if (!units.isFinite() || !priceJpy.isFinite() || !feeRate.isFinite()) return 0.0
        if (units <= 0.0 || priceJpy <= 0.0 || feeRate >= 1.0) return 0.0
        return SimulationEngine.fromJpy(units * priceJpy * (1.0 - feeRate), country)
    }

    fun unitsForSellCash(targetGrossLocal: Double, priceJpy: Double, country: CountryProfile): Double {
        if (!targetGrossLocal.isFinite() || !priceJpy.isFinite() || targetGrossLocal <= 0.0 || priceJpy <= 0.0) return 0.0
        return SimulationEngine.toJpy(targetGrossLocal, country) / priceJpy
    }

    fun cashStepsForCountry(country: CountryProfile): List<Pair<Double, String>> {
        val usd100Local = SimulationEngine.localFxFromUsd(100.0, country).coerceAtLeast(1.0)
        val exp = kotlin.math.round(kotlin.math.log10(usd100Local)).toInt().coerceIn(0, 12)
        val base = Math.pow(10.0, exp.toDouble())
        return listOf(base, base * 10.0, base * 100.0, base * 1000.0).map { v ->
            v to "±${formatCompactStep(v)}"
        }
    }

    private fun formatCompactStep(value: Double): String {
        val absVal = kotlin.math.abs(value)
        return when {
            absVal >= 1e12 -> "${(absVal / 1e12).toLong()}T"
            absVal >= 1e9 -> "${(absVal / 1e9).toLong()}B"
            absVal >= 1e6 -> "${(absVal / 1e6).toLong()}M"
            absVal >= 1e3 -> "${(absVal / 1e3).toLong()}K"
            else -> absVal.toLong().toString()
        }
    }
}
