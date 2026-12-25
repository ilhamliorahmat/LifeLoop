package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.engine.MarketAdvisor
import com.example.domain.engine.MarketEngine
import com.example.domain.engine.SimulationEngine
import com.example.domain.engine.TradingAccessStatus
import com.example.domain.model.LifeState
import com.example.domain.model.MarketInstrument
import com.example.domain.model.MarketOrderType
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldPrimary
import java.util.Locale
import kotlin.math.abs

@Composable
fun TickerDetailDialog(
    life: LifeState,
    instrument: MarketInstrument,
    onDismiss: () -> Unit,
    onBuy: (String, Double) -> Unit,
    onSell: (String, Double) -> Unit,
    onPlaceOrder: (String, MarketOrderType, Double, Double, Boolean) -> Unit,
    onSetDca: (String, Double) -> Unit,
    onToggleWatchlist: (String) -> Unit,
    onToggleDrip: (String) -> Unit,
    onAskOpinion: (String) -> Unit,
    activeKeepsakes: Set<String> = emptySet()
) {
    val country = life.country
    val sym = country.currencySymbol
    val livePriceLocal = SimulationEngine.fromJpy(instrument.priceJpy, country)
    val pos = life.market.positionFor(instrument.id)
    val access = MarketEngine.accessStatus(life)
    val canTradeThis = MarketEngine.canTradeClass(life, instrument.assetClass) && !instrument.isDelisted && life.isAlive && life.prisonMonthsRemaining == 0
    val isWatched = life.market.watchlistIds.contains(instrument.id)
    val rating = MarketAdvisor.ratingFor(instrument, life.market, life.market.advisor)
    val changePct = instrument.changePct
    val isPos = changePct >= 0.0
    val changeColor = if (isPos) EmeraldPrimary else CrimsonAlert

    var chartCandles by remember { mutableStateOf(false) }
    var actionTab by remember { mutableIntStateOf(0) } // 0=Buy, 1=Sell, 2=Order, 3=DCA
    var buyAmountText by remember(instrument.id) { mutableStateOf("") }
    var sellUnitsText by remember(instrument.id) { mutableStateOf("") }
    var orderType by remember { mutableStateOf(MarketOrderType.LIMIT_BUY) }
    var orderPriceText by remember(instrument.id) {
        mutableStateOf(String.format(Locale.US, "%.5f", livePriceLocal * 0.90))
    }
    var orderSizeText by remember(instrument.id) { mutableStateOf("") }
    var dcaAnnualText by remember(instrument.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(instrument.symbol, fontWeight = FontWeight.Bold)
                        Surface(
                            color = when (rating) {
                                "BUY" -> EmeraldPrimary.copy(alpha = 0.16f)
                                "SELL", "DELISTED" -> CrimsonAlert.copy(alpha = 0.16f)
                                else -> AmberGold.copy(alpha = 0.18f)
                            },
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = rating,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = when (rating) {
                                    "BUY" -> EmeraldPrimary
                                    "SELL", "DELISTED" -> CrimsonAlert
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        "${instrument.name} · ${instrument.assetClass.shortLabel} · ${instrument.sector}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { onToggleWatchlist(instrument.id) },
                    modifier = Modifier.testTag("ticker_watchlist_toggle")
                ) {
                    Icon(
                        imageVector = if (isWatched) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = if (isWatched) "Remove from watchlist" else "Add to watchlist",
                        tint = if (isWatched) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Price + Chart toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        AutoSizeText(
                            text = if (instrument.isDelisted) "Delisted" else SimulationEngine.formatTradeMoney(livePriceLocal, sym),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        val sign = if (isPos) "+" else "-"
                        Text(
                            text = if (instrument.isDelisted) "Halted" else "$sign${String.format(Locale.US, "%.2f", abs(changePct))}% last tick",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = changeColor
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = !chartCandles,
                            onClick = { chartCandles = false },
                            label = { Text("Line") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = chartCandles,
                            onClick = { chartCandles = true },
                            label = { Text("OHLC") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MarketDetailedChart(
                        candles = instrument.history,
                        candlestickMode = chartCandles,
                        isPositive = isPos,
                        gridColor = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .padding(8.dp)
                    )
                }

                // Instrument attributes strip
                val metaText = buildList {
                    if (instrument.dividendYield > 0.0) add("Div ${(instrument.dividendYield * 100).let { String.format("%.1f", it) }}%/yr")
                    if (instrument.couponRate > 0.0) add("Coupon ${(instrument.couponRate * 100).let { String.format("%.1f", it) }}%/yr")
                    if (instrument.bondMaturityYears > 0) add("Term ${instrument.bondMaturityYears}y")
                    if (instrument.isTaxExempt) add("Tax-Exempt")
                    if (instrument.defaultRisk > 0.0) add("Default Risk ${(instrument.defaultRisk * 100).toInt()}%/yr")
                    add("Vol ${(instrument.volatility * 100).toInt()}%")
                }.joinToString(" · ")
                Text(metaText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                // Current holding summary
                if (pos != null) {
                    val valueLocal = SimulationEngine.fromJpy(pos.units * instrument.priceJpy, country)
                    val costLocal = SimulationEngine.fromJpy(pos.totalCostJpy, country)
                    val pnlLocal = valueLocal - costLocal
                    val pnlPos = pnlLocal >= 0.0
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            AutoSizeText(
                                text = "Owned: ${MarketEngine.formatUnits(pos.units)} ${pos.symbol} (${SimulationEngine.formatMoney(valueLocal, sym)})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            AutoSizeText(
                                text = "Avg ${SimulationEngine.formatTradeMoney(SimulationEngine.fromJpy(pos.avgCostJpy, country), sym)} · P&L ${if (pnlPos) "+" else "-"}${SimulationEngine.formatMoney(abs(pnlLocal), sym)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (pnlPos) EmeraldPrimary else CrimsonAlert
                            )
                            if (instrument.dividendYield > 0.0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("DRIP (Reinvest Dividends)", style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = pos.dripEnabled,
                                        onCheckedChange = { onToggleDrip(instrument.id) },
                                        modifier = Modifier.testTag("ticker_drip_switch")
                                    )
                                }
                            }
                        }
                    }
                }

                if (!canTradeThis) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val reason = when {
                            instrument.isDelisted -> "This instrument is delisted and halted."
                            !life.isAlive -> "Life has ended."
                            life.prisonMonthsRemaining > 0 -> "Trading paused while incarcerated."
                            access == TradingAccessStatus.ORPHAN_LOCKED_UNTIL_18 -> "Orphans do not have custodial investing access. Trading unlocks at age 18."
                            access == TradingAccessStatus.TOO_YOUNG -> "Custodial investing opens at age 13 with parental approval."
                            access == TradingAccessStatus.CUSTODIAL_APPROVED -> "${instrument.assetClass.label} unlock at age 18. Custodial accounts allow Bonds, Funds & ETFs, and Blue-Chip Stocks."
                            else -> "Request parental approval for a custodial account in the Market tab first."
                        }
                        Text(
                            reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    TabRow(selectedTabIndex = actionTab) {
                        listOf("Buy", "Sell", "Order", "DCA").forEachIndexed { idx, label ->
                            Tab(
                                selected = actionTab == idx,
                                onClick = { actionTab = idx },
                                text = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("ticker_action_tab_$label")
                            )
                        }
                    }

                    when (actionTab) {
                        0 -> {
                            AutoSizeText(
                                text = "Available: ${SimulationEngine.formatMoney(life.money, sym)} · Fee ${(MarketEngine.commissionRate(life, activeKeepsakes) * 1000).toInt() / 10.0}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(0.25 to "25%", 0.50 to "50%", 1.0 to "100%").forEach { (pct, lbl) ->
                                    OutlinedButton(
                                        onClick = {
                                            val v = life.money * pct
                                            buyAmountText = String.format(Locale.US, "%.5f", v).trimEnd('0').trimEnd('.')
                                        },
                                        contentPadding = PaddingValues(horizontal = 4.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) { Text(lbl) }
                                }
                            }
                            OutlinedTextField(
                                value = buyAmountText,
                                onValueChange = { buyAmountText = MarketEngine.sanitizeDecimalInput(it, 5) },
                                label = { Text("Cash to invest ($sym)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth().testTag("ticker_buy_input")
                            )
                            val parsedBuy = buyAmountText.toDoubleOrNull() ?: 0.0
                            Button(
                                onClick = {
                                    onBuy(instrument.id, parsedBuy)
                                    buyAmountText = ""
                                },
                                enabled = parsedBuy > 0.0 && life.money >= parsedBuy,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ticker_buy_submit")
                            ) {
                                Text("Buy ${instrument.symbol}")
                            }
                        }
                        1 -> {
                            if (pos == null) {
                                Text("You do not own ${instrument.symbol}.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(0.25 to "25%", 0.50 to "50%", 1.0 to "All").forEach { (pct, lbl) ->
                                        OutlinedButton(
                                            onClick = { sellUnitsText = String.format(Locale.US, "%.5f", pos.units * pct) },
                                            contentPadding = PaddingValues(horizontal = 4.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) { Text(lbl) }
                                    }
                                }
                                OutlinedTextField(
                                    value = sellUnitsText,
                                    onValueChange = { sellUnitsText = MarketEngine.sanitizeDecimalInput(it, 5) },
                                    label = { Text("Units to sell (max ${MarketEngine.formatUnits(pos.units)})") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth().testTag("ticker_sell_input")
                                )
                                val parsedSell = sellUnitsText.toDoubleOrNull() ?: 0.0
                                Button(
                                    onClick = {
                                        onSell(instrument.id, parsedSell)
                                        sellUnitsText = ""
                                    },
                                    enabled = parsedSell > 0.0,
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ticker_sell_submit")
                                ) {
                                    Text("Sell ${instrument.symbol}")
                                }
                            }
                        }
                        2 -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                                MarketOrderType.entries.forEach { t ->
                                    FilterChip(
                                        selected = orderType == t,
                                        onClick = {
                                            orderType = t
                                            orderPriceText = String.format(
                                                Locale.US,
                                                "%.5f",
                                                livePriceLocal * when (t) {
                                                    MarketOrderType.LIMIT_BUY -> 0.88
                                                    MarketOrderType.TAKE_PROFIT -> 1.25
                                                    MarketOrderType.STOP_LOSS -> 0.82
                                                }
                                            )
                                        },
                                        label = { Text(t.label.replace(" ", "\n"), maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = orderPriceText,
                                onValueChange = { orderPriceText = MarketEngine.sanitizeDecimalInput(it, 5) },
                                label = { Text("Trigger price ($sym)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (orderType == MarketOrderType.LIMIT_BUY) {
                                OutlinedTextField(
                                    value = orderSizeText,
                                    onValueChange = { orderSizeText = MarketEngine.sanitizeDecimalInput(it, 5) },
                                    label = { Text("Cash budget ($sym)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            val targetPx = orderPriceText.toDoubleOrNull() ?: 0.0
                            val budget = orderSizeText.toDoubleOrNull() ?: 0.0
                            val canSubmitOrder = targetPx > 0.0 && (
                                (orderType == MarketOrderType.LIMIT_BUY && budget > 0.0) ||
                                    (orderType != MarketOrderType.LIMIT_BUY && pos != null)
                                )
                            Button(
                                onClick = {
                                    onPlaceOrder(
                                        instrument.id,
                                        orderType,
                                        targetPx,
                                        if (orderType == MarketOrderType.LIMIT_BUY) budget else (pos?.units ?: 0.0),
                                        orderType != MarketOrderType.LIMIT_BUY
                                    )
                                    orderSizeText = ""
                                },
                                enabled = canSubmitOrder,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ticker_order_submit")
                            ) {
                                Text(if (orderType == MarketOrderType.LIMIT_BUY) "Place Limit Buy" else "Place ${orderType.label} (All Units)")
                            }
                        }
                        3 -> {
                            Text(
                                "Auto-invest scales automatically with your pace (Monthly, Semester, or Annually).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = dcaAnnualText,
                                onValueChange = { dcaAnnualText = MarketEngine.sanitizeDecimalInput(it, 5) },
                                label = { Text("Annual auto-invest amount ($sym/yr)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                            val annual = dcaAnnualText.toDoubleOrNull() ?: 0.0
                            Button(
                                onClick = {
                                    onSetDca(instrument.id, annual)
                                    dcaAnnualText = ""
                                },
                                enabled = annual > 0.0,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ticker_dca_submit")
                            ) {
                                Text("Save Auto-Invest Plan")
                            }
                        }
                    }
                }

                // NPC Opinion Button
                OutlinedButton(
                    onClick = { onAskOpinion(instrument.id) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ticker_ask_opinion")
                ) {
                    Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ask Family / Friend Opinion")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp).testTag("ticker_dialog_close")
            ) {
                Text("Close")
            }
        }
    )
}
