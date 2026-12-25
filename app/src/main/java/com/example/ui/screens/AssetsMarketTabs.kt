package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.engine.MarketAdvisor
import com.example.domain.engine.MarketEngine
import com.example.domain.engine.SimulationEngine
import com.example.domain.engine.TradingAccessStatus
import com.example.domain.model.AdvisorStrategy
import com.example.domain.model.AdvisorTier
import com.example.domain.model.LifeState
import com.example.domain.model.MarketAssetClass
import com.example.domain.model.MarketInstrument
import com.example.domain.model.NewsSentiment
import com.example.ui.components.AutoSizeText
import com.example.ui.components.MarketSparkline
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldPrimary
import kotlin.math.abs

@Composable
fun MarketTabContent(
    life: LifeState,
    onSelectInstrument: (MarketInstrument) -> Unit,
    onRequestCustodial: () -> Unit
) {
    val market = life.market
    val country = life.country
    val sym = country.currencySymbol
    val access = MarketEngine.accessStatus(life)

    var selectedFilter by remember { mutableStateOf("ALL") } // ALL, WATCH, or MarketAssetClass.name
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableIntStateOf(0) } // 0=Default, 1=Gainers, 2=Losers

    val filteredInstruments = remember(market.instruments, market.watchlistIds, selectedFilter, searchQuery, sortMode) {
        val base = market.instruments.filterNot { it.isDelisted }.filter { inst ->
            val classOk = when (selectedFilter) {
                "ALL" -> true
                "WATCH" -> market.watchlistIds.contains(inst.id)
                else -> inst.assetClass.name == selectedFilter
            }
            val queryOk = searchQuery.isBlank() ||
                inst.symbol.contains(searchQuery, ignoreCase = true) ||
                inst.name.contains(searchQuery, ignoreCase = true) ||
                inst.sector.contains(searchQuery, ignoreCase = true)
            classOk && queryOk
        }
        when (sortMode) {
            1 -> base.sortedByDescending { it.changePct }
            2 -> base.sortedBy { it.changePct }
            else -> base
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 30.dp),
        modifier = Modifier.fillMaxSize().testTag("market_tab_list")
    ) {
        // Macro Regime Banner
        item(key = "macro_banner") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(market.regime.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Rate ${String.format("%.2f", market.interestRatePct)}% · Infl ${String.format("%.1f", market.inflationPct)}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(market.regime.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Custodial / Access Gate Card (Orphans explicitly locked until 18!)
        if (access != TradingAccessStatus.FULL_ACCESS) {
            item(key = "access_banner") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                        val (title, body) = when (access) {
                            TradingAccessStatus.TOO_YOUNG -> "Youth Market Preview" to "Custodial investing opens at age 13 with parental approval. Full trading unlocks at 18."
                            TradingAccessStatus.ORPHAN_LOCKED_UNTIL_18 -> "Trading Locked Until 18" to "Orphans do not have custodial investing access. Full trading across all 6 asset classes unlocks at age 18."
                            TradingAccessStatus.NEEDS_PARENTAL_APPROVAL -> "Custodial Account Available" to "Ask your parents for safe-class access (Bonds, Funds & ETFs, Blue-Chip Stocks). Estimated approval: ${MarketEngine.custodialApprovalChance(life)}%."
                            TradingAccessStatus.CUSTODIAL_REJECTED_THIS_YEAR -> "Request Declined This Year" to "Boost GPA, Discipline, or parent closeness and try again next year."
                            TradingAccessStatus.CUSTODIAL_APPROVED -> "Custodial Account Active" to "You can trade Bonds, Funds & ETFs, and Blue-Chip Stocks. Penny Stocks, Crypto, and Commodities unlock at 18."
                            TradingAccessStatus.FULL_ACCESS -> "" to ""
                        }
                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (access == TradingAccessStatus.NEEDS_PARENTAL_APPROVAL) {
                            Button(
                                onClick = onRequestCustodial,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("request_custodial_button")
                            ) {
                                Text("Request Parental Approval")
                            }
                        }
                    }
                }
            }
        }

        // Latest News Strip
        if (market.news.isNotEmpty()) {
            item(key = "news_strip") {
                val top = market.news.first()
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Icon(
                            Icons.Filled.Newspaper,
                            contentDescription = "Market news",
                            tint = when (top.sentiment) {
                                NewsSentiment.BULLISH -> EmeraldPrimary
                                NewsSentiment.BEARISH, NewsSentiment.WARNING -> AmberGold
                                NewsSentiment.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp).padding(top = 2.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${top.headline} · ${top.reliability}% conf",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(top.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Search & Sort
        item(key = "search_sort") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search ticker, name, sector") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("market_search_input")
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(selected = selectedFilter == "ALL", onClick = { selectedFilter = "ALL" }, label = { Text("All (${market.instruments.count { !it.isDelisted }})") }, modifier = Modifier.heightIn(min = 48.dp))
                    FilterChip(selected = selectedFilter == "WATCH", onClick = { selectedFilter = "WATCH" }, label = { Text("Watch (${market.watchlistIds.size})") }, modifier = Modifier.heightIn(min = 48.dp))
                    MarketAssetClass.entries.forEach { cls ->
                        FilterChip(
                            selected = selectedFilter == cls.name,
                            onClick = { selectedFilter = cls.name },
                            label = { Text(cls.shortLabel) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("market_filter_${cls.name}")
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Default", "Top Gainers", "Top Losers").forEachIndexed { idx, lbl ->
                        FilterChip(selected = sortMode == idx, onClick = { sortMode = idx }, label = { Text(lbl) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
            }
        }

        if (filteredInstruments.isEmpty()) {
            item(key = "market_empty") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No instruments match your current filter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(filteredInstruments, key = { it.id }) { inst ->
                val localPx = SimulationEngine.fromJpy(inst.priceJpy, country)
                val pct = inst.changePct
                val isPos = pct >= 0.0
                val isWatched = market.watchlistIds.contains(inst.id)
                val held = market.positionFor(inst.id)
                val allowed = MarketEngine.canTradeClass(life, inst.assetClass)

                Surface(
                    color = if (allowed) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectInstrument(inst) }
                        .testTag("market_row_${inst.symbol}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 60.dp)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1.3f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(inst.symbol, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (isWatched) {
                                    Icon(Icons.Filled.Star, contentDescription = "Watched", tint = AmberGold, modifier = Modifier.size(14.dp))
                                }
                                if (held != null) {
                                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(4.dp)) {
                                        Text(
                                            "HELD",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                "${inst.name} · ${inst.assetClass.shortLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        MarketSparkline(
                            candles = inst.history,
                            isPositive = isPos,
                            modifier = Modifier.width(56.dp).height(28.dp)
                        )
                        Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1.05f)) {
                            AutoSizeText(
                                text = SimulationEngine.formatTradeMoney(localPx, sym),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.End
                            )
                            Text(
                                "${if (isPos) "+" else "-"}${String.format(java.util.Locale.US, "%.1f", abs(pct))}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isPos) EmeraldPrimary else CrimsonAlert
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PortfolioTabContent(
    life: LifeState,
    onSelectInstrument: (MarketInstrument) -> Unit,
    onCancelOrder: (String) -> Unit,
    onRemoveDca: (String) -> Unit,
    onHireAdvisor: (AdvisorTier) -> Unit,
    onFireAdvisor: () -> Unit,
    onUpdateAdvisor: (AdvisorStrategy, Boolean) -> Unit
) {
    val market = life.market
    val country = life.country
    val sym = country.currencySymbol
    val health = remember(market) { MarketAdvisor.evaluatePortfolio(market) }
    val portLocal = SimulationEngine.fromJpy(market.totalValueJpy(), country)
    val unrealLocal = SimulationEngine.fromJpy(market.unrealizedPnlJpy(), country)
    val realLocal = SimulationEngine.fromJpy(market.stats.realizedPnlJpy, country)
    val divLocal = SimulationEngine.fromJpy(market.stats.dividendsEarnedJpy + market.stats.couponsEarnedJpy, country)
    val taxLocal = SimulationEngine.fromJpy(market.stats.taxesPaidJpy, country)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 30.dp),
        modifier = Modifier.fillMaxSize().testTag("portfolio_tab_list")
    ) {
        // P&L & Tax Summary Card
        item(key = "pnl_summary") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                    Text("Market Portfolio", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    AutoSizeText(
                        text = SimulationEngine.formatMoney(portLocal, sym),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Unrealized", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            AutoSizeText(
                                text = "${if (unrealLocal >= 0) "+" else "-"}${SimulationEngine.formatMoney(abs(unrealLocal), sym)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (unrealLocal >= 0) EmeraldPrimary else CrimsonAlert
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Realized", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            AutoSizeText(
                                text = "${if (realLocal >= 0) "+" else "-"}${SimulationEngine.formatMoney(abs(realLocal), sym)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (realLocal >= 0) EmeraldPrimary else CrimsonAlert
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
                            Text("Div & Coupons", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            AutoSizeText(
                                text = "+${SimulationEngine.formatMoney(divLocal, sym)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary,
                                textAlign = TextAlign.End
                            )
                        }
                    }
                    Text(
                        "Taxes Paid: ${SimulationEngine.formatMoney(taxLocal, sym)} · Diversification: ${health.diversificationPct}% · Health: ${health.score}/100",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(health.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Holdings
        item(key = "holdings_header") {
            Text("Holdings (${market.positions.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        if (market.positions.isEmpty()) {
            item(key = "holdings_empty") {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No open market positions yet. Tap any ticker in the Market tab to invest.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(market.positions, key = { it.instrumentId }) { pos ->
                val inst = market.instrumentById(pos.instrumentId)
                val valLocal = SimulationEngine.fromJpy(pos.units * (inst?.priceJpy ?: pos.avgCostJpy), country)
                val costLocal = SimulationEngine.fromJpy(pos.totalCostJpy, country)
                val pnl = valLocal - costLocal
                val isPos = pnl >= 0.0
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { if (inst != null) onSelectInstrument(inst) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1.2f)) {
                            AutoSizeText(
                                text = "${pos.symbol} · ${MarketEngine.formatUnits(pos.units)} units",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            val matureNote = pos.bondMaturesAtAgeMonths?.let { " · Matures Yr ${it / 12}" } ?: ""
                            Text("${pos.name}${if (pos.dripEnabled) " · DRIP" else ""}$matureNote", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(0.9f)) {
                            AutoSizeText(
                                text = SimulationEngine.formatMoney(valLocal, sym),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.End
                            )
                            AutoSizeText(
                                text = "${if (isPos) "+" else "-"}${SimulationEngine.formatMoney(abs(pnl), sym)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPos) EmeraldPrimary else CrimsonAlert,
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
            }
        }

        // Pending Orders
        if (market.pendingOrders.isNotEmpty()) {
            item(key = "orders_header") {
                Text("Pending Orders (${market.pendingOrders.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(market.pendingOrders, key = { it.id }) { order ->
                val targetLocal = SimulationEngine.fromJpy(order.targetPriceJpy, country)
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${order.type.label}: ${order.symbol}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            AutoSizeText(
                                text = "Target ${SimulationEngine.formatTradeMoney(targetLocal, sym)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onCancelOrder(order.id) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Cancel order")
                        }
                    }
                }
            }
        }

        // DCA Plans
        if (market.dcaPlans.isNotEmpty()) {
            item(key = "dca_header") {
                Text("Auto-Invest (DCA) Plans (${market.dcaPlans.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(market.dcaPlans, key = { it.id }) { plan ->
                val annualLocal = SimulationEngine.fromJpy(plan.annualAmountJpy, country)
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(plan.symbol, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text("${SimulationEngine.formatMoney(annualLocal, sym)}/yr auto-buy", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onRemoveDca(plan.id) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove DCA plan")
                        }
                    }
                }
            }
        }

        // Financial Advisor Desk
        item(key = "advisor_section") {
            val adv = market.advisor
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Financial Advisor", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    if (adv == null) {
                        Text("Hire an advisor for sharper Buy/Hold/Sell ratings and allocation alerts.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AdvisorTier.entries.forEach { tier ->
                            val reqLocal = SimulationEngine.localFxFromUsd(tier.minNetWorthUsd, country)
                            val eligible = life.ageYears >= 18 && SimulationEngine.toUsd(life.netWorth, country) >= tier.minNetWorthUsd
                            OutlinedButton(
                                onClick = { onHireAdvisor(tier) },
                                enabled = eligible,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("hire_advisor_${tier.name}")
                            ) {
                                Text("${tier.label} (${(tier.commissionRate * 1000).toInt() / 10.0}% fee · min ${SimulationEngine.formatMoney(reqLocal, sym)})")
                            }
                        }
                    } else {
                        Text("${adv.name} · ${adv.tier.label} · Rep ${adv.reputation}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AdvisorStrategy.entries.forEach { st ->
                                FilterChip(
                                    selected = adv.strategy == st,
                                    onClick = { onUpdateAdvisor(st, adv.autoRebalance) },
                                    label = { Text(st.label) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Rebalance Drift Alerts", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = adv.autoRebalance, onCheckedChange = { onUpdateAdvisor(adv.strategy, it) })
                        }
                        TextButton(onClick = onFireAdvisor, modifier = Modifier.heightIn(min = 48.dp).testTag("fire_advisor_button")) {
                            Text("Dismiss Advisor", color = CrimsonAlert)
                        }
                    }
                }
            }
        }

        // Trade Ledger
        if (market.ledger.isNotEmpty()) {
            item(key = "ledger_header") {
                Text("Recent Ledger (${market.ledger.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(market.ledger.take(15), key = { it.id }) { row ->
                val amtLocal = SimulationEngine.fromJpy(row.amountJpy, country)
                val notePart = if (row.note.isNotBlank()) " · ${row.note}" else ""
                Text(
                    "${row.ageLabel}: ${row.action} ${row.symbol} ${SimulationEngine.formatTradeMoney(amtLocal, sym)}$notePart",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
