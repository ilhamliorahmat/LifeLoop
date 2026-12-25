package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.MarketEngine
import com.example.domain.engine.SimulationEngine
import com.example.domain.model.LifeState
import com.example.domain.model.MarketInstrument
import com.example.domain.model.MarketPosition
import com.example.ui.theme.CrimsonAlert
import java.util.Locale

enum class TradeInputMode(val label: String) {
    UNITS("Units"),
    CASH("Cash")
}

@Composable
fun TradeStepperPanel(
    life: LifeState,
    instrument: MarketInstrument,
    position: MarketPosition?,
    isBuy: Boolean,
    feeRate: Double,
    onSubmitBuyCash: (Double) -> Unit,
    onSubmitSellUnits: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val country = life.country
    val sym = country.currencySymbol
    val livePriceLocal = SimulationEngine.fromJpy(instrument.priceJpy, country)
    val ownedUnits = position?.units ?: 0.0
    val ownedValueLocal = SimulationEngine.fromJpy(ownedUnits * instrument.priceJpy, country)
    val feePctLabel = String.format(Locale.US, "%.2f", feeRate * 100.0).trimEnd('0').trimEnd('.')

    val maxBuyUnits = remember(life.money, instrument.priceJpy, feeRate, country.code) {
        MarketEngine.maxBuyUnits(life.money, instrument.priceJpy, feeRate, country)
    }
    val maxBuyCash = life.money.coerceAtLeast(0.0)
    val maxSellUnits = ownedUnits.coerceAtLeast(0.0)
    val maxSellGrossCash = remember(ownedUnits, instrument.priceJpy, country.code) {
        MarketEngine.sellGrossCashForUnits(ownedUnits, instrument.priceJpy, country)
    }

    var inputMode by remember(instrument.id, isBuy) { mutableStateOf(TradeInputMode.UNITS) }
    var rawInput by remember(instrument.id, isBuy) { mutableStateOf("0") }
    var selectedUnitStep by remember(instrument.id, isBuy) { mutableStateOf(1.0) }
    val cashSteps = remember(country.code) { MarketEngine.cashStepsForCountry(country) }
    var selectedCashStep by remember(country.code, instrument.id, isBuy) {
        mutableStateOf(cashSteps.first().first)
    }

    val maxValue = when {
        isBuy && inputMode == TradeInputMode.UNITS -> maxBuyUnits
        isBuy && inputMode == TradeInputMode.CASH -> maxBuyCash
        !isBuy && inputMode == TradeInputMode.UNITS -> maxSellUnits
        else -> maxSellGrossCash
    }
    val activeStep = if (inputMode == TradeInputMode.UNITS) selectedUnitStep else selectedCashStep
    val parsedValue = rawInput.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0

    fun formatInputNumber(v: Double): String {
        if (!v.isFinite() || v <= 0.0) return "0"
        val s = String.format(Locale.US, "%.5f", v).trimEnd('0').trimEnd('.')
        return if (s.isEmpty() || s == "-0") "0" else s
    }

    fun switchMode(target: TradeInputMode) {
        if (target == inputMode) return
        val converted = when {
            isBuy && target == TradeInputMode.CASH ->
                MarketEngine.cashForBuyUnits(parsedValue, instrument.priceJpy, feeRate, country).coerceAtMost(maxBuyCash)
            isBuy && target == TradeInputMode.UNITS ->
                MarketEngine.unitsForBuyCash(parsedValue, instrument.priceJpy, feeRate, country).coerceAtMost(maxBuyUnits)
            !isBuy && target == TradeInputMode.CASH ->
                MarketEngine.sellGrossCashForUnits(parsedValue, instrument.priceJpy, country).coerceAtMost(maxSellGrossCash)
            else ->
                MarketEngine.unitsForSellCash(parsedValue, instrument.priceJpy, country).coerceAtMost(maxSellUnits)
        }
        inputMode = target
        rawInput = formatInputNumber(converted)
    }

    val computedBuyCash = if (isBuy) {
        if (inputMode == TradeInputMode.CASH) parsedValue.coerceAtMost(maxBuyCash)
        else MarketEngine.cashForBuyUnits(parsedValue, instrument.priceJpy, feeRate, country).coerceAtMost(maxBuyCash)
    } else 0.0

    val computedBuyUnits = if (isBuy) {
        MarketEngine.unitsForBuyCash(computedBuyCash, instrument.priceJpy, feeRate, country)
    } else 0.0

    val computedSellUnits = if (!isBuy) {
        if (inputMode == TradeInputMode.UNITS) parsedValue.coerceAtMost(maxSellUnits)
        else MarketEngine.unitsForSellCash(parsedValue, instrument.priceJpy, country).coerceAtMost(maxSellUnits)
    } else 0.0

    val computedSellNetCash = if (!isBuy) {
        MarketEngine.sellNetCashForUnits(computedSellUnits, instrument.priceJpy, feeRate, country)
    } else 0.0

    val canDecrement = parsedValue > 0.0
    val canIncrement = parsedValue < maxValue - 1e-6 && maxValue > 0.0
    val canSubmit = parsedValue > 0.0 && parsedValue <= maxValue * 1.0001 && (if (isBuy) computedBuyCash > 0.0 else computedSellUnits > 0.0)

    val outlineColor = MaterialTheme.colorScheme.outline
    val mutedBorder = MaterialTheme.colorScheme.outlineVariant
    val cardBg = MaterialTheme.colorScheme.surface
    val fieldBg = MaterialTheme.colorScheme.surfaceContainerLowest
    val activeAccent = if (isBuy) MaterialTheme.colorScheme.primary else CrimsonAlert
    val onActiveAccent = if (isBuy) MaterialTheme.colorScheme.onPrimary else Color.White
    val selectedStepBorder = MaterialTheme.colorScheme.secondary

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(2.dp, outlineColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${if (isBuy) "BUY" else "SELL"} ${instrument.symbol}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    AutoSizeText(
                        text = "Price ${SimulationEngine.formatTradeMoney(livePriceLocal, sym)} · holding ${MarketEngine.formatUnits(ownedUnits)} (${SimulationEngine.formatMoney(ownedValueLocal, sym)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Dual-mode toggle: Units | Cash
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TradeInputMode.entries.forEach { mode ->
                    val selected = inputMode == mode
                    TactileBoxButton(
                        onClick = { switchMode(mode) },
                        backgroundColor = if (selected) MaterialTheme.colorScheme.primaryContainer else fieldBg,
                        borderColor = if (selected) selectedStepBorder else outlineColor,
                        lipColor = if (selected) selectedStepBorder else outlineColor,
                        cornerRadius = 10.dp,
                        lipHeight = 2.dp,
                        testTag = "trade_mode_${mode.name.lowercase()}",
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (mode == TradeInputMode.UNITS) "Units" else "Cash ($sym)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }

            // Main Stepper Row: [-] [ input ] [+]
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TactileBoxButton(
                    onClick = {
                        val next = (parsedValue - activeStep).coerceAtLeast(0.0)
                        rawInput = formatInputNumber(next)
                    },
                    enabled = canDecrement,
                    backgroundColor = fieldBg,
                    borderColor = if (canDecrement) outlineColor else mutedBorder,
                    lipColor = if (canDecrement) outlineColor else mutedBorder,
                    cornerRadius = 12.dp,
                    lipHeight = 3.dp,
                    testTag = "trade_stepper_minus",
                    modifier = Modifier.size(54.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Decrease ${inputMode.label}",
                        tint = if (canDecrement) MaterialTheme.colorScheme.onSurface else mutedBorder,
                        modifier = Modifier.size(24.dp)
                    )
                }

                val dynamicTextSize = when {
                    rawInput.length > 14 -> 13.sp
                    rawInput.length > 10 -> 16.sp
                    rawInput.length > 7 -> 19.sp
                    else -> 22.sp
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(fieldBg)
                        .border(2.dp, outlineColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp)
                ) {
                    BasicTextField(
                        value = rawInput,
                        onValueChange = { rawInput = MarketEngine.sanitizeDecimalInput(it, 5) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = dynamicTextSize,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("trade_stepper_input")
                    )
                }

                TactileBoxButton(
                    onClick = {
                        val next = (parsedValue + activeStep).coerceAtMost(maxValue)
                        rawInput = formatInputNumber(next)
                    },
                    enabled = canIncrement,
                    backgroundColor = fieldBg,
                    borderColor = if (canIncrement) outlineColor else mutedBorder,
                    lipColor = if (canIncrement) outlineColor else mutedBorder,
                    cornerRadius = 12.dp,
                    lipHeight = 3.dp,
                    testTag = "trade_stepper_plus",
                    modifier = Modifier.size(54.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Increase ${inputMode.label}",
                        tint = if (canIncrement) MaterialTheme.colorScheme.onSurface else mutedBorder,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Step-size chip row: 4 increments + MAX
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (inputMode == TradeInputMode.UNITS) {
                    val unitChips = listOf(1.0 to "±1", 10.0 to "±10", 100.0 to "±100", 1000.0 to "±1000")
                    unitChips.forEach { (step, label) ->
                        val selected = selectedUnitStep == step
                        TactileBoxButton(
                            onClick = { selectedUnitStep = step },
                            backgroundColor = fieldBg,
                            borderColor = if (selected) selectedStepBorder else outlineColor,
                            lipColor = if (selected) selectedStepBorder else outlineColor,
                            cornerRadius = 11.dp,
                            lipHeight = 3.dp,
                            contentPadding = PaddingValues(horizontal = 2.dp),
                            testTag = "trade_step_${step.toInt()}",
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            AutoSizeText(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) selectedStepBorder else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                minFontSize = 8.sp
                            )
                        }
                    }
                } else {
                    cashSteps.forEach { (step, label) ->
                        val selected = selectedCashStep == step
                        TactileBoxButton(
                            onClick = { selectedCashStep = step },
                            backgroundColor = fieldBg,
                            borderColor = if (selected) selectedStepBorder else outlineColor,
                            lipColor = if (selected) selectedStepBorder else outlineColor,
                            cornerRadius = 11.dp,
                            lipHeight = 3.dp,
                            contentPadding = PaddingValues(horizontal = 2.dp),
                            testTag = "trade_cash_step_${step.toLong()}",
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            AutoSizeText(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) selectedStepBorder else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                minFontSize = 8.sp
                            )
                        }
                    }
                }

                TactileBoxButton(
                    onClick = { rawInput = formatInputNumber(maxValue) },
                    enabled = maxValue > 0.0,
                    backgroundColor = fieldBg,
                    borderColor = if (maxValue > 0.0) outlineColor else mutedBorder,
                    lipColor = if (maxValue > 0.0) outlineColor else mutedBorder,
                    cornerRadius = 11.dp,
                    lipHeight = 3.dp,
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    testTag = "trade_step_max",
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    AutoSizeText(
                        text = "MAX",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (maxValue > 0.0) MaterialTheme.colorScheme.onSurface else mutedBorder,
                        textAlign = TextAlign.Center,
                        minFontSize = 8.sp
                    )
                }
            }

            // Max & live estimate readout
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val maxLabel = when {
                    isBuy && inputMode == TradeInputMode.UNITS -> "Max ${MarketEngine.formatUnits(maxBuyUnits)} units"
                    isBuy && inputMode == TradeInputMode.CASH -> "Max ${SimulationEngine.formatTradeMoney(maxBuyCash, sym)}"
                    !isBuy && inputMode == TradeInputMode.UNITS -> "Max ${MarketEngine.formatUnits(maxSellUnits)} units"
                    else -> "Max ${SimulationEngine.formatTradeMoney(maxSellGrossCash, sym)}"
                }
                AutoSizeText(
                    text = maxLabel,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                val estLabel = when {
                    isBuy && inputMode == TradeInputMode.UNITS ->
                        "Est. Cost ${SimulationEngine.formatTradeMoney(computedBuyCash, sym)} · Fee $feePctLabel%"
                    isBuy && inputMode == TradeInputMode.CASH ->
                        "Est. ${MarketEngine.formatUnits(computedBuyUnits)} units · Fee $feePctLabel%"
                    !isBuy && inputMode == TradeInputMode.UNITS ->
                        "Est. Proceeds ${SimulationEngine.formatTradeMoney(computedSellNetCash, sym)} · Fee $feePctLabel%"
                    else ->
                        "Est. ${MarketEngine.formatUnits(computedSellUnits)} units sold · Fee $feePctLabel%"
                }
                AutoSizeText(
                    text = estLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // Full-width tactile CTA button
            TactileBoxButton(
                onClick = {
                    if (isBuy) {
                        onSubmitBuyCash(computedBuyCash)
                    } else {
                        onSubmitSellUnits(computedSellUnits)
                    }
                    rawInput = "0"
                },
                enabled = canSubmit,
                backgroundColor = if (canSubmit) activeAccent else activeAccent.copy(alpha = 0.25f),
                borderColor = if (canSubmit) outlineColor else mutedBorder,
                lipColor = if (canSubmit) outlineColor else mutedBorder,
                cornerRadius = 12.dp,
                lipHeight = 3.dp,
                testTag = if (isBuy) "ticker_buy_submit" else "ticker_sell_submit",
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(
                    text = if (isBuy) "BUY" else "SELL",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    color = if (canSubmit) onActiveAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TactileBoxButton(
    onClick: () -> Unit,
    backgroundColor: Color,
    borderColor: Color,
    lipColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = 12.dp,
    lipHeight: Dp = 3.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp),
    testTag: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseMod = if (testTag != null) modifier.testTag(testTag) else modifier
    Box(
        modifier = baseMod
            .background(lipColor, shape)
            .padding(bottom = lipHeight)
            .clip(shape)
            .background(backgroundColor, shape)
            .border(2.dp, borderColor, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
        content = content
    )
}
