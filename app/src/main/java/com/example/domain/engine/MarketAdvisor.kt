package com.example.domain.engine

import com.example.domain.model.AdvisorStrategy
import com.example.domain.model.AdvisorTier
import com.example.domain.model.FinancialAdvisorState
import com.example.domain.model.LifeState
import com.example.domain.model.MarketAssetClass
import com.example.domain.model.MarketInstrument
import com.example.domain.model.MarketRegime
import com.example.domain.model.MarketState
import kotlin.math.abs
import kotlin.random.Random

data class PortfolioHealthReport(
    val score: Int,
    val diversificationPct: Int,
    val summary: String,
    val allocations: Map<MarketAssetClass, Double>
)

object MarketAdvisor {
    fun targetAllocations(strategy: AdvisorStrategy): Map<MarketAssetClass, Double> = when (strategy) {
        AdvisorStrategy.DEFENSIVE -> mapOf(
            MarketAssetClass.BOND to 0.50,
            MarketAssetClass.ETF_FUND to 0.30,
            MarketAssetClass.BLUE_CHIP to 0.12,
            MarketAssetClass.COMMODITY to 0.08
        )
        AdvisorStrategy.BALANCED -> mapOf(
            MarketAssetClass.ETF_FUND to 0.35,
            MarketAssetClass.BLUE_CHIP to 0.30,
            MarketAssetClass.BOND to 0.22,
            MarketAssetClass.COMMODITY to 0.08,
            MarketAssetClass.CRYPTO to 0.05
        )
        AdvisorStrategy.AGGRESSIVE -> mapOf(
            MarketAssetClass.BLUE_CHIP to 0.35,
            MarketAssetClass.ETF_FUND to 0.25,
            MarketAssetClass.CRYPTO to 0.20,
            MarketAssetClass.PENNY_STOCK to 0.10,
            MarketAssetClass.COMMODITY to 0.05,
            MarketAssetClass.BOND to 0.05
        )
    }

    fun ratingFor(
        instrument: MarketInstrument,
        market: MarketState,
        advisor: FinancialAdvisorState?
    ): String {
        if (instrument.isDelisted) return "DELISTED"
        val accuracy = advisor?.reputation ?: 40
        val signal = instrument.pendingSignal + when {
            market.regime == MarketRegime.CRASH && instrument.assetClass in setOf(MarketAssetClass.ETF_FUND, MarketAssetClass.BLUE_CHIP) -> 0.08
            market.regime == MarketRegime.BOOM_BUBBLE && instrument.assetClass in setOf(MarketAssetClass.CRYPTO, MarketAssetClass.PENNY_STOCK) -> -0.07
            market.regime == MarketRegime.STAGFLATION && instrument.assetClass == MarketAssetClass.COMMODITY -> 0.08
            market.regime == MarketRegime.RECESSION && instrument.assetClass == MarketAssetClass.BOND -> 0.05
            else -> 0.0
        }
        val noise = if (accuracy >= 85) 0.0 else if (accuracy >= 65) (if (instrument.id.hashCode() % 3 == 0) 0.03 else 0.0) else (if (instrument.id.hashCode() % 2 == 0) -0.04 else 0.04)
        val score = signal + noise
        return when {
            score >= 0.055 -> "BUY"
            score <= -0.055 -> "SELL"
            else -> "HOLD"
        }
    }

    fun evaluatePortfolio(market: MarketState): PortfolioHealthReport {
        val total = market.totalValueJpy()
        if (total <= 0.0 || market.positions.isEmpty()) {
            return PortfolioHealthReport(
                score = 0,
                diversificationPct = 0,
                summary = "Open your first position to generate diversification insights.",
                allocations = emptyMap()
            )
        }
        val byClass = mutableMapOf<MarketAssetClass, Double>()
        market.positions.forEach { pos ->
            val px = market.instrumentById(pos.instrumentId)?.priceJpy ?: pos.avgCostJpy
            val valJpy = (pos.units * px).coerceAtLeast(0.0)
            byClass[pos.assetClass] = (byClass[pos.assetClass] ?: 0.0) + valJpy
        }
        val allocs = byClass.mapValues { (_, v) -> v / total }
        val hhi = allocs.values.sumOf { it * it }
        val diversification = ((1.0 - hhi) / 0.80 * 100.0).toInt().coerceIn(5, 100)
        val riskyShare = (allocs[MarketAssetClass.CRYPTO] ?: 0.0) + (allocs[MarketAssetClass.PENNY_STOCK] ?: 0.0)
        val anchorShare = (allocs[MarketAssetClass.ETF_FUND] ?: 0.0) + (allocs[MarketAssetClass.BOND] ?: 0.0) + (allocs[MarketAssetClass.BLUE_CHIP] ?: 0.0)
        val rawScore = (diversification * 0.6 + anchorShare * 35.0 - (riskyShare - 0.35).coerceAtLeast(0.0) * 45.0).toInt()
        val score = rawScore.coerceIn(10, 100)
        val summary = when {
            riskyShare > 0.65 -> "Heavy concentration in high-risk crypto/penny assets."
            diversification < 35 -> "Concentrated portfolio. Adding ETFs or bonds lowers drawdown risk."
            anchorShare >= 0.70 && diversification >= 55 -> "Well-balanced mix built for steady compounding."
            else -> "Moderate diversification. Consider rebalancing periodically."
        }
        return PortfolioHealthReport(score, diversification, summary, allocs)
    }

    fun hireAdvisor(state: LifeState, tier: AdvisorTier, seed: Int = Random.nextInt()): FinancialAdvisorState? {
        val nwUsd = SimulationEngine.toUsd(state.netWorth, state.country)
        if (nwUsd < tier.minNetWorthUsd) return null
        val r = Random(seed)
        val name = MarketCatalog.advisorNames[tier]?.random(r) ?: "Loop Advisor"
        val rep = (tier.baseReputation + r.nextInt(-5, 6)).coerceIn(35, 98)
        return FinancialAdvisorState(
            tier = tier,
            name = name,
            reputation = rep,
            commissionRate = tier.commissionRate,
            strategy = AdvisorStrategy.BALANCED,
            autoRebalance = false,
            hiredAtAgeMonths = state.ageMonths
        )
    }

    fun rebalanceDriftNote(market: MarketState, strategy: AdvisorStrategy): Boolean {
        val total = market.totalValueJpy()
        if (total <= 0.0) return false
        val report = evaluatePortfolio(market)
        val targets = targetAllocations(strategy)
        return targets.any { (cls, tgt) -> abs((report.allocations[cls] ?: 0.0) - tgt) > 0.14 }
    }
}
