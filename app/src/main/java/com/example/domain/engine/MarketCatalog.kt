package com.example.domain.engine

import com.example.domain.model.AdvisorTier
import com.example.domain.model.MarketAssetClass
import com.example.domain.model.MarketInstrument
import com.example.domain.model.OhlcCandle
import kotlin.random.Random

object MarketCatalog {
    const val CUSTODIAL_MIN_AGE = 13
    const val FULL_TRADING_MIN_AGE = 18
    const val HISTORY_CAP = 36
    const val NEWS_CAP = 12
    const val LEDGER_CAP = 50
    const val INSIDER_DECISION_PREFIX = "mkt_insider:"

    private const val JPY_PER_USD = SimulationEngine.JPY_PER_USD

    private fun seedHistory(
        startPriceJpy: Double,
        volatility: Double,
        drift: Double,
        startAgeMonths: Int,
        r: Random
    ): Pair<Double, List<OhlcCandle>> {
        val candles = mutableListOf<OhlcCandle>()
        var px = (startPriceJpy * (0.82 + r.nextDouble() * 0.28)).coerceAtLeast(1.0)
        val count = 12
        for (i in count downTo 1) {
            val open = px
            val stepMove = (drift / 12.0) + (r.nextDouble() - 0.5) * volatility * 0.48
            val close = (open * (1.0 + stepMove)).coerceAtLeast(1.0)
            val spread = maxOf(open, close) * (0.01 + r.nextDouble() * volatility * 0.14)
            val high = maxOf(open, close) + spread
            val low = (minOf(open, close) - spread).coerceAtLeast(0.5)
            candles.add(OhlcCandle(ageMonths = startAgeMonths - i, open = open, high = high, low = low, close = close))
            px = close
        }
        return px to candles
    }

    private fun buildInstrument(
        id: String,
        symbol: String,
        name: String,
        assetClass: MarketAssetClass,
        sector: String,
        basePriceUsd: Double,
        annualDrift: Double,
        volatility: Double,
        dividendYield: Double = 0.0,
        couponRate: Double = 0.0,
        bondMaturityYears: Int = 0,
        defaultRisk: Double = 0.0,
        isTaxExempt: Boolean = false,
        startAgeMonths: Int,
        r: Random
    ): MarketInstrument {
        val (lastPx, hist) = seedHistory(basePriceUsd * JPY_PER_USD, volatility, annualDrift, startAgeMonths, r)
        val prev = hist.lastOrNull()?.open ?: lastPx
        return MarketInstrument(
            id = id,
            symbol = symbol,
            name = name,
            assetClass = assetClass,
            sector = sector,
            priceJpy = lastPx,
            prevPriceJpy = prev,
            annualDrift = annualDrift,
            volatility = volatility,
            dividendYield = dividendYield,
            couponRate = couponRate,
            bondMaturityYears = bondMaturityYears,
            defaultRisk = defaultRisk,
            isTaxExempt = isTaxExempt,
            history = hist
        )
    }

    private val cryptoPool = listOf(
        Triple("BTCX", "BitCore", 32_000.0) to 0.72,
        Triple("ETHX", "EtherLink", 2_400.0) to 0.85,
        Triple("SOLV", "Solarix", 110.0) to 1.05,
        Triple("ORBT", "OrbitChain", 18.0) to 1.25,
        Triple("VOLT", "VoltMesh", 6.5) to 1.30,
        Triple("ZENO", "ZenoLayer", 12.0) to 1.20,
        Triple("PUPB", "PupBux", 0.35) to 1.95,
        Triple("BUSS", "BussinCoin", 0.08) to 2.25,
        Triple("MOON", "MoonDoodle", 0.04) to 2.45,
        Triple("FROG", "RibbitToken", 0.14) to 2.10,
        Triple("CATZ", "NekoBytes", 0.22) to 2.00,
        Triple("HYPR", "HyperPulse", 4.2) to 1.45
    )

    val advisorNames = mapOf(
        AdvisorTier.BUDGET to listOf("LoopRobo AI", "PennyPilot Index", "ClearPath Robo"),
        AdvisorTier.BOUTIQUE to listOf("Hana Takahashi", "Arthur Vance", "Claire Moreau", "David Okafor"),
        AdvisorTier.PRIVATE_WEALTH to listOf("Julian Sterling", "Reiko Sato", "Beatrice Laurent", "Henrik Lind")
    )

    val replacementPennyNames = listOf(
        Triple("QBIO", "QuarkBio Labs", "Healthcare"),
        Triple("NANO", "NanoWeave Corp", "Technology"),
        Triple("SOLR", "SunGrid Micro", "Energy"),
        Triple("DRON", "SkyCart Robotics", "Industrials"),
        Triple("VRTX", "Vortex Retail", "Consumer"),
        Triple("BYTE", "PocketCloud AI", "Technology")
    )

    val replacementCryptoNames = listOf(
        Triple("NOVA", "NovaPulse Coin", "DeFi"),
        Triple("SHIBX", "ShibaMint", "Meme"),
        Triple("KRON", "KronosSwap", "Utility"),
        Triple("WAVY", "WaveDoggy", "Meme")
    )

    fun createInitialUniverse(startAgeMonths: Int, r: Random): List<MarketInstrument> {
        val list = mutableListOf<MarketInstrument>()

        // 8 Blue-Chip Stocks
        list += buildInstrument("bc_kuro", "KROX", "Kuroda Systems", MarketAssetClass.BLUE_CHIP, "Technology", 185.0, 0.095, 0.22, dividendYield = 0.012, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("bc_meridian", "MRDB", "Meridian Bank", MarketAssetClass.BLUE_CHIP, "Finance", 94.0, 0.068, 0.18, dividendYield = 0.036, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("bc_helios", "HLTH", "Helios Pharma", MarketAssetClass.BLUE_CHIP, "Healthcare", 142.0, 0.082, 0.20, dividendYield = 0.024, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("bc_atlas", "ATLE", "Atlas Energy", MarketAssetClass.BLUE_CHIP, "Energy", 78.0, 0.062, 0.24, dividendYield = 0.044, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("bc_verve", "VRVC", "Verve Consumer", MarketAssetClass.BLUE_CHIP, "Consumer", 112.0, 0.072, 0.16, dividendYield = 0.028, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("bc_foundry", "FNDX", "Ironclad Works", MarketAssetClass.BLUE_CHIP, "Industrials", 126.0, 0.075, 0.19, dividendYield = 0.021, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("bc_pulse", "PLSM", "Pulse Media", MarketAssetClass.BLUE_CHIP, "Media", 68.0, 0.086, 0.26, dividendYield = 0.008, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("bc_maison", "MSNL", "Maison Doré", MarketAssetClass.BLUE_CHIP, "Luxury", 240.0, 0.088, 0.23, dividendYield = 0.018, startAgeMonths = startAgeMonths, r = r)

        // 6 Penny / Growth Stocks (delist risk included)
        list += buildInstrument("pn_aero", "AERO", "AeroLeaf Drone", MarketAssetClass.PENNY_STOCK, "Industrials", 1.85, 0.12, 0.68, defaultRisk = 0.07, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("pn_helix", "HLIX", "HelixGene Bio", MarketAssetClass.PENNY_STOCK, "Healthcare", 2.40, 0.14, 0.78, defaultRisk = 0.09, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("pn_spark", "SPRK", "SparkCell Battery", MarketAssetClass.PENNY_STOCK, "Energy", 1.15, 0.11, 0.72, defaultRisk = 0.08, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("pn_cloud", "CLDM", "CloudMint Micro", MarketAssetClass.PENNY_STOCK, "Technology", 3.10, 0.15, 0.65, defaultRisk = 0.06, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("pn_snack", "SNKQ", "QuickBite Foods", MarketAssetClass.PENNY_STOCK, "Consumer", 0.75, 0.09, 0.62, defaultRisk = 0.08, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("pn_arcade", "ARCD", "ArcadiaVR Labs", MarketAssetClass.PENNY_STOCK, "Media", 1.60, 0.13, 0.80, defaultRisk = 0.10, startAgeMonths = startAgeMonths, r = r)

        // 6 Index & Sector Funds / ETFs
        list += buildInstrument("etf_world", "WLDX", "Global Core Index", MarketAssetClass.ETF_FUND, "Broad Market", 160.0, 0.080, 0.14, dividendYield = 0.019, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("etf_div", "DIVA", "Dividend Aristocrats", MarketAssetClass.ETF_FUND, "Income", 118.0, 0.062, 0.11, dividendYield = 0.042, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("etf_tech", "QTEC", "Frontier Tech Basket", MarketAssetClass.ETF_FUND, "Technology", 210.0, 0.105, 0.24, dividendYield = 0.005, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("etf_em", "EMKT", "Emerging Nations ETF", MarketAssetClass.ETF_FUND, "Emerging", 58.0, 0.088, 0.22, dividendYield = 0.025, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("etf_health", "HCAR", "MedCare Sector Fund", MarketAssetClass.ETF_FUND, "Healthcare", 132.0, 0.076, 0.16, dividendYield = 0.016, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("etf_mm", "CASH", "Reserve Money Market", MarketAssetClass.ETF_FUND, "Cash Eq", 100.0, 0.036, 0.015, dividendYield = 0.034, startAgeMonths = startAgeMonths, r = r)

        // 6 Bonds (real maturity, coupons, rate sensitivity, municipal tax-exempt, junk default risk)
        list += buildInstrument("bnd_tshort", "UST2", "2Y Treasury Note", MarketAssetClass.BOND, "Sovereign", 100.0, 0.005, 0.03, couponRate = 0.042, bondMaturityYears = 2, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("bnd_tlong", "UST10", "10Y Sovereign Bond", MarketAssetClass.BOND, "Sovereign", 100.0, 0.008, 0.09, couponRate = 0.048, bondMaturityYears = 10, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("bnd_corp", "IGCB", "Prime Corporate Bond", MarketAssetClass.BOND, "Corporate", 100.0, 0.008, 0.07, couponRate = 0.056, bondMaturityYears = 5, defaultRisk = 0.005, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("bnd_junk", "HYLD", "High-Yield Junk Bond", MarketAssetClass.BOND, "High Yield", 100.0, 0.004, 0.16, couponRate = 0.098, bondMaturityYears = 4, defaultRisk = 0.055, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("bnd_muni", "MUNI", "Civic Municipal Bond", MarketAssetClass.BOND, "Municipal", 100.0, 0.005, 0.05, couponRate = 0.038, bondMaturityYears = 7, isTaxExempt = true, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("bnd_tips", "TIPS", "Inflation Shield Bond", MarketAssetClass.BOND, "Inflation", 100.0, 0.012, 0.06, couponRate = 0.032, bondMaturityYears = 5, startAgeMonths = startAgeMonths, r = r)

        // 8 Crypto (randomized per playthrough from cryptoPool, anchored with top 2 large caps)
        val pickedCrypto = cryptoPool.take(2) + cryptoPool.drop(2).shuffled(r).take(6)
        pickedCrypto.forEachIndexed { idx, (triple, vol) ->
            val (sym, nm, baseUsd) = triple
            val isMeme = vol >= 1.9
            val sector = when {
                idx < 2 -> "Layer 1"
                isMeme -> "Meme"
                else -> "Utility"
            }
            val drift = when {
                idx < 2 -> 0.18
                isMeme -> 0.16
                else -> 0.15
            }
            val rugRisk = if (isMeme) 0.09 else if (idx >= 2) 0.025 else 0.0
            list += buildInstrument(
                id = "cr_${sym.lowercase()}",
                symbol = sym,
                name = nm,
                assetClass = MarketAssetClass.CRYPTO,
                sector = sector,
                basePriceUsd = baseUsd,
                annualDrift = drift,
                volatility = vol,
                defaultRisk = rugRisk,
                startAgeMonths = startAgeMonths,
                r = r
            )
        }

        // 4 Commodities (inflation & recession hedges)
        list += buildInstrument("cmd_gold", "GOLD", "Spot Gold Bullion", MarketAssetClass.COMMODITY, "Precious Metals", 2_350.0, 0.048, 0.14, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("cmd_silver", "SLVR", "Spot Silver Bar", MarketAssetClass.COMMODITY, "Precious Metals", 29.0, 0.052, 0.24, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("cmd_oil", "CRDE", "Brent Crude Oil", MarketAssetClass.COMMODITY, "Energy", 76.0, 0.035, 0.30, startAgeMonths = startAgeMonths, r = r)
        list += buildInstrument("cmd_agri", "AGRI", "Grain & Harvest Index", MarketAssetClass.COMMODITY, "Agriculture", 44.0, 0.042, 0.21, startAgeMonths = startAgeMonths, r = r)

        return list
    }

    fun pickOpinionLine(
        personName: String,
        roleLabel: String,
        instrument: MarketInstrument,
        closeness: Int,
        smartsBias: Int,
        r: Random
    ): String {
        val bullishReal = instrument.pendingSignal > 0.0 || instrument.changePct > 6.0
        val accurate = r.nextInt(100) < (42 + smartsBias / 3 + closeness / 5)
        val thinkBullish = if (accurate) bullishReal else !bullishReal
        val verb = if (thinkBullish) {
            listOf(
                "says ${instrument.symbol} looks ready for a run.",
                "thinks buying a dip in ${instrument.symbol} could pay off.",
                "heard strong chatter around ${instrument.name}."
            ).random(r)
        } else {
            listOf(
                "warns ${instrument.symbol} feels overpriced right now.",
                "would wait on the sidelines before touching ${instrument.name}.",
                "thinks ${instrument.symbol} could cool off soon."
            ).random(r)
        }
        return "$personName ($roleLabel) $verb"
    }
}
