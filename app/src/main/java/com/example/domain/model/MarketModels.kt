package com.example.domain.model

import com.squareup.moshi.JsonClass

enum class MarketAssetClass(
    val label: String,
    val shortLabel: String,
    val isCustodialSafe: Boolean
) {
    BLUE_CHIP("Blue-Chip Stocks", "Stocks", isCustodialSafe = true),
    PENNY_STOCK("Penny Stocks", "Penny", isCustodialSafe = false),
    ETF_FUND("Funds & ETFs", "Funds", isCustodialSafe = true),
    BOND("Bonds", "Bonds", isCustodialSafe = true),
    CRYPTO("Crypto", "Crypto", isCustodialSafe = false),
    COMMODITY("Commodities", "Commodities", isCustodialSafe = false)
}

enum class MarketRegime(
    val label: String,
    val summary: String
) {
    EXPANSION("Expansion", "Steady growth across equities and credit."),
    BOOM_BUBBLE("Boom / Bubble", "Euphoric rally across growth and crypto. Mind reversals."),
    STAGFLATION("Stagflation", "High inflation pressures bonds; commodities often outperform."),
    RECESSION("Recession", "Weak demand weighs on stocks; gold and short bonds hold steadier."),
    CRASH("Market Crash", "Broad selloff across risk assets. Deep dips emerge."),
    RECOVERY("Recovery", "Rebounding sentiment favors equities and quality funds.")
}

enum class MarketOrderType(val label: String) {
    LIMIT_BUY("Limit Buy"),
    TAKE_PROFIT("Take Profit"),
    STOP_LOSS("Stop Loss")
}

enum class AdvisorTier(
    val label: String,
    val commissionRate: Double,
    val baseReputation: Int,
    val minNetWorthUsd: Double,
    val annualFeeRate: Double,
    val summary: String
) {
    BUDGET("Budget Robo", 0.008, 54, 0.0, 0.003, "Low-cost algorithmic guidance and basic ratings."),
    BOUTIQUE("Boutique Planner", 0.015, 76, 50_000.0, 0.007, "Experienced analyst with sharper cycle calls."),
    PRIVATE_WEALTH("Private Wealth", 0.022, 92, 500_000.0, 0.011, "Elite advisory desk with auto-rebalance priority.")
}

enum class AdvisorStrategy(val label: String) {
    DEFENSIVE("Defensive"),
    BALANCED("Balanced"),
    AGGRESSIVE("Aggressive")
}

enum class NewsSentiment(val label: String) {
    BULLISH("Bullish"),
    BEARISH("Bearish"),
    WARNING("Alert"),
    NEUTRAL("Update")
}

@JsonClass(generateAdapter = true)
data class OhlcCandle(
    val ageMonths: Int,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double
)

@JsonClass(generateAdapter = true)
data class MarketInstrument(
    val id: String,
    val symbol: String,
    val name: String,
    val assetClass: MarketAssetClass,
    val sector: String,
    val priceJpy: Double,
    val prevPriceJpy: Double,
    val annualDrift: Double,
    val volatility: Double,
    val dividendYield: Double = 0.0,
    val couponRate: Double = 0.0,
    val bondMaturityYears: Int = 0,
    val defaultRisk: Double = 0.0,
    val isTaxExempt: Boolean = false,
    val isDelisted: Boolean = false,
    val delistedAtAgeMonths: Int = -1,
    val pendingSignal: Double = 0.0,
    val history: List<OhlcCandle> = emptyList()
) {
    val changePct: Double
        get() = if (prevPriceJpy > 0.0) ((priceJpy - prevPriceJpy) / prevPriceJpy) * 100.0 else 0.0
}

@JsonClass(generateAdapter = true)
data class MarketTaxLot(
    val id: String,
    val units: Double,
    val costBasisJpyPerUnit: Double,
    val acquiredAgeMonths: Int
)

@JsonClass(generateAdapter = true)
data class MarketPosition(
    val instrumentId: String,
    val symbol: String,
    val name: String,
    val assetClass: MarketAssetClass,
    val units: Double,
    val avgCostJpy: Double,
    val acquiredAgeMonths: Int,
    val dripEnabled: Boolean = false,
    val bondMaturesAtAgeMonths: Int? = null,
    val faceValueJpy: Double = 0.0,
    val lots: List<MarketTaxLot> = emptyList()
) {
    val totalCostJpy: Double get() = units * avgCostJpy
}

@JsonClass(generateAdapter = true)
data class PendingMarketOrder(
    val id: String,
    val instrumentId: String,
    val symbol: String,
    val type: MarketOrderType,
    val targetPriceJpy: Double,
    val amountOrUnits: Double,
    val sellAll: Boolean = false,
    val createdAgeMonths: Int
)

@JsonClass(generateAdapter = true)
data class DcaPlan(
    val id: String,
    val instrumentId: String,
    val symbol: String,
    val annualAmountJpy: Double,
    val enabled: Boolean = true
)

@JsonClass(generateAdapter = true)
data class MarketNewsItem(
    val id: String,
    val ageMonths: Int,
    val ageLabel: String,
    val headline: String,
    val detail: String,
    val sentiment: NewsSentiment,
    val relatedClass: MarketAssetClass? = null,
    val relatedSymbol: String? = null,
    val reliability: Int = 70
)

@JsonClass(generateAdapter = true)
data class TradeLedgerEntry(
    val id: String,
    val ageMonths: Int,
    val ageLabel: String,
    val action: String,
    val symbol: String,
    val units: Double,
    val priceJpy: Double,
    val amountJpy: Double,
    val pnlJpy: Double = 0.0,
    val note: String = ""
)

@JsonClass(generateAdapter = true)
data class FinancialAdvisorState(
    val tier: AdvisorTier,
    val name: String,
    val reputation: Int,
    val commissionRate: Double,
    val strategy: AdvisorStrategy = AdvisorStrategy.BALANCED,
    val autoRebalance: Boolean = false,
    val hiredAtAgeMonths: Int,
    val totalFeesPaidJpy: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class InsiderTipState(
    val id: String,
    val instrumentId: String,
    val symbol: String,
    val name: String,
    val bullish: Boolean,
    val magnitudePct: Int,
    val suggestedCashJpy: Double,
    val accuracyChance: Double
)

@JsonClass(generateAdapter = true)
data class MarketStats(
    val realizedPnlJpy: Double = 0.0,
    val shortTermGainsYearJpy: Double = 0.0,
    val longTermGainsYearJpy: Double = 0.0,
    val lossesYearJpy: Double = 0.0,
    val taxYear: Int = 0,
    val dividendsEarnedJpy: Double = 0.0,
    val couponsEarnedJpy: Double = 0.0,
    val taxesPaidJpy: Double = 0.0,
    val feesPaidJpy: Double = 0.0,
    val tradesExecuted: Int = 0
)

@JsonClass(generateAdapter = true)
data class MarketState(
    val initialized: Boolean = false,
    val regime: MarketRegime = MarketRegime.EXPANSION,
    val regimeMonthsLeft: Int = 24,
    val interestRatePct: Double = 3.75,
    val inflationPct: Double = 2.6,
    val instruments: List<MarketInstrument> = emptyList(),
    val positions: List<MarketPosition> = emptyList(),
    val pendingOrders: List<PendingMarketOrder> = emptyList(),
    val dcaPlans: List<DcaPlan> = emptyList(),
    val watchlistIds: List<String> = emptyList(),
    val news: List<MarketNewsItem> = emptyList(),
    val ledger: List<TradeLedgerEntry> = emptyList(),
    val advisor: FinancialAdvisorState? = null,
    val stats: MarketStats = MarketStats(),
    val custodialApproved: Boolean = false,
    val custodialRejectedAgeYears: Int = -1,
    val activeInsiderTip: InsiderTipState? = null,
    val replacementCounter: Int = 0
) {
    fun instrumentById(id: String): MarketInstrument? = instruments.firstOrNull { it.id == id }

    fun positionFor(instrumentId: String): MarketPosition? = positions.firstOrNull { it.instrumentId == instrumentId }

    fun totalValueJpy(): Double = positions.sumOf { pos ->
        val px = instrumentById(pos.instrumentId)?.priceJpy ?: pos.avgCostJpy
        if (pos.assetClass == MarketAssetClass.BOND && pos.faceValueJpy > 0.0 && instrumentById(pos.instrumentId)?.isDelisted == true) {
            0.0
        } else {
            (pos.units * px).coerceAtLeast(0.0)
        }
    }

    fun totalCostBasisJpy(): Double = positions.sumOf { it.totalCostJpy.coerceAtLeast(0.0) }

    fun unrealizedPnlJpy(): Double = totalValueJpy() - totalCostBasisJpy()
}
