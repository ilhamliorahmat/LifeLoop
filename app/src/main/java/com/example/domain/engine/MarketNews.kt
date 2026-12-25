package com.example.domain.engine

import com.example.domain.model.MarketAssetClass
import com.example.domain.model.MarketInstrument
import com.example.domain.model.MarketNewsItem
import com.example.domain.model.MarketRegime
import com.example.domain.model.NewsSentiment
import java.util.UUID
import kotlin.random.Random

object MarketNews {
    private val regimeHeadlines: Map<MarketRegime, List<Triple<String, String, NewsSentiment>>> = mapOf(
        MarketRegime.EXPANSION to listOf(
            Triple("Global Hiring Beats Forecasts", "Broad corporate earnings support steady equity gains.", NewsSentiment.BULLISH),
            Triple("Factory Orders Tick Higher", "Industrial and consumer demand expand at a healthy pace.", NewsSentiment.BULLISH),
            Triple("Credit Spreads Stay Calm", "Bond defaults remain low as liquidity flows freely.", NewsSentiment.NEUTRAL),
            Triple("Steady GDP Growth Projected", "Analysts favor balanced portfolios over pure cash.", NewsSentiment.BULLISH),
            Triple("Central Bank Signals Patience", "Interest rates hold near neutral as inflation behaves.", NewsSentiment.NEUTRAL)
        ),
        MarketRegime.BOOM_BUBBLE to listOf(
            Triple("Retail Mania Sweeps Tech & Coins", "Speculative volume surges to multi-year highs.", NewsSentiment.WARNING),
            Triple("Record Valuation Multiples Hit", "Pundits debate whether this cycle can defy gravity.", NewsSentiment.WARNING),
            Triple("Venture Capital Floods Startups", "Penny stocks and meme tokens post wild double-digit spikes.", NewsSentiment.BULLISH),
            Triple("Bubble Warnings From Veterans", "Seasoned funds quietly trim high-beta holdings.", NewsSentiment.WARNING),
            Triple("IPO Frenzy Ignites Market", "Momentum traders crowd into growth sectors.", NewsSentiment.BULLISH)
        ),
        MarketRegime.STAGFLATION to listOf(
            Triple("Supply Squeeze Lifts Commodity Prices", "Oil and agriculture push headline inflation higher.", NewsSentiment.WARNING),
            Triple("Bond Yields Surge on Rate Fears", "Long-duration bonds slide as inflation sticks.", NewsSentiment.BEARISH),
            Triple("Gold Draws Safe-Haven Inflows", "Investors hedge purchasing power with bullion.", NewsSentiment.BULLISH),
            Triple("Margin Pressure Hits Consumer Stocks", "Rising input costs squeeze corporate profits.", NewsSentiment.BEARISH),
            Triple("Inflation Shield Notes Shine", "Inflation-linked debt holds firm against cash erosion.", NewsSentiment.BULLISH)
        ),
        MarketRegime.RECESSION to listOf(
            Triple("Consumer Spending Slows Sharply", "Retailers trim guidance as households save more.", NewsSentiment.BEARISH),
            Triple("Rate Cuts Back on the Table", "Short-term treasuries catch defensive bids.", NewsSentiment.NEUTRAL),
            Triple("Layoffs Weigh on Growth Equities", "Blue-chip balance sheets outperform speculative names.", NewsSentiment.BEARISH),
            Triple("Safe-Haven Rush Into Gold", "Precious metals steady portfolios during downturn.", NewsSentiment.BULLISH),
            Triple("High-Yield Debt Stress Rising", "Junk bond spreads widen on default fears.", NewsSentiment.WARNING)
        ),
        MarketRegime.CRASH to listOf(
            Triple("Panic Selling Triggers Circuit Breakers", "Broad liquidation slams stocks and crypto alike.", NewsSentiment.BEARISH),
            Triple("Liquidity Crunch Rocks Risk Assets", "Forced selling sweeps meme coins and penny stocks.", NewsSentiment.WARNING),
            Triple("Volatility Index Spikes Hard", "Cash and treasuries act as emergency shelter.", NewsSentiment.BEARISH),
            Triple("Deep Value Emerges in Wreckage", "Contrarians eye quality index funds for long-term recovery.", NewsSentiment.NEUTRAL),
            Triple("Emergency Rate Response Announced", "Authorities step in to stabilize credit markets.", NewsSentiment.NEUTRAL)
        ),
        MarketRegime.RECOVERY to listOf(
            Triple("Green Shoots Across Earnings", "Early movers rebound strongly off cycle lows.", NewsSentiment.BULLISH),
            Triple("Central Bank Supports Liquidity", "Lower borrowing costs lift equities and credit.", NewsSentiment.BULLISH),
            Triple("Value Funds Attract Fresh Capital", "Broad ETFs reclaim prior breakdown levels.", NewsSentiment.BULLISH),
            Triple("Sentiment Shifts Off Fear", "Investors gradually rotate back from cash into stocks.", NewsSentiment.BULLISH),
            Triple("Credit Stress Continues to Ease", "Corporate bond prices recover steadily.", NewsSentiment.NEUTRAL)
        )
    )

    private val tickerBullish = listOf(
        "Whale accumulation spotted in %s",
        "%s beats earnings consensus by wide margin",
        "Major partnership rumored for %s",
        "Institutional desk upgrades %s to Buy",
        "Supply shock pushes %s higher"
    )

    private val tickerBearish = listOf(
        "Bubble jitters hit %s after steep run",
        "Key executive exits %s abruptly",
        "Regulators open inquiry into %s",
        "Weak forward guidance weighs on %s",
        "Profit-taking accelerates in %s"
    )

    private val cryptoBubbleWarnings = listOf(
        "Viral frenzy around %s shows bubble cracks",
        "On-chain outflows spike across %s wallets",
        "Influencer hype overheats %s valuation",
        "Liquidity thins abruptly on %s pairs"
    )

    fun generateRegimeNews(
        regime: MarketRegime,
        ageMonths: Int,
        ageLabel: String,
        financeSkill: Int,
        hasLedger: Boolean,
        r: Random
    ): MarketNewsItem {
        val pool = regimeHeadlines[regime].orEmpty()
        val (title, detail, sentiment) = pool.random(r)
        val reliability = (58 + financeSkill / 3 + if (hasLedger) 10 else 0).coerceIn(40, 98)
        return MarketNewsItem(
            id = UUID.randomUUID().toString(),
            ageMonths = ageMonths,
            ageLabel = ageLabel,
            headline = title,
            detail = detail,
            sentiment = sentiment,
            reliability = reliability
        )
    }

    fun generateTickerNews(
        instrument: MarketInstrument,
        bullishHint: Boolean,
        ageMonths: Int,
        ageLabel: String,
        financeSkill: Int,
        hasLedger: Boolean,
        r: Random
    ): MarketNewsItem {
        val isCryptoBear = instrument.assetClass == MarketAssetClass.CRYPTO && !bullishHint
        val headline = when {
            isCryptoBear -> String.format(cryptoBubbleWarnings.random(r), instrument.symbol)
            bullishHint -> String.format(tickerBullish.random(r), instrument.symbol)
            else -> String.format(tickerBearish.random(r), instrument.symbol)
        }
        val reliability = (52 + financeSkill / 2 + if (hasLedger) 12 else 0).coerceIn(35, 98)
        val detail = if (bullishHint) {
            "Desk commentary suggests potential upside momentum for ${instrument.name}."
        } else {
            "Analysts caution about near-term downside risk on ${instrument.name}."
        }
        return MarketNewsItem(
            id = UUID.randomUUID().toString(),
            ageMonths = ageMonths,
            ageLabel = ageLabel,
            headline = headline,
            detail = detail,
            sentiment = if (bullishHint) NewsSentiment.BULLISH else NewsSentiment.WARNING,
            relatedClass = instrument.assetClass,
            relatedSymbol = instrument.symbol,
            reliability = reliability
        )
    }
}
