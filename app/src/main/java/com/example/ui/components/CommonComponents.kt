package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.SimulationEngine
import com.example.domain.model.*
import com.example.ui.theme.*

@Composable
fun LifeLoopTopBar(
    life: LifeState?,
    wallet: WalletState,
    timeMachineEnabled: Boolean,
    cheatUnlocked: Boolean = false,
    onAvatarClick: () -> Unit,
    onTokenClick: () -> Unit,
    onTimeMachineClick: () -> Unit,
    onCheatClick: () -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (life != null) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onAvatarClick)
                            .testTag("top_avatar_button")
                    ) {
                        AvatarView(
                            avatar = life.avatar,
                            ageYears = life.ageYears,
                            happiness = life.stats.happiness,
                            size = 44.dp,
                            borderColor = if (life.isAlive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = life.fullName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "G${life.generation} · ${life.timeStepMode.shortLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "${life.formattedAge()} · ${SimulationEngine.formatMoney(life.money, life.country.currencySymbol)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    Text(
                        text = "LifeLoop",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Tokens HUD pill (48dp touch target)
                Surface(
                    onClick = onTokenClick,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("tokens_hud_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Toll,
                            contentDescription = "Tokens",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${wallet.tokens}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (life != null && timeMachineEnabled) {
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = onTimeMachineClick,
                        modifier = Modifier.testTag("time_machine_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = "Time Machine",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                if (life != null && cheatUnlocked) {
                    IconButton(
                        onClick = onCheatClick,
                        modifier = Modifier.testTag("topbar_cheat_drawer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Terminal,
                            contentDescription = "Cheat Drawer",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatProgressRow(
    label: String,
    value: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = (value.coerceIn(0, 100) / 100f),
        animationSpec = tween(durationMillis = 320),
        label = "stat_bar_$label"
    )
    Column(modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = "$value%", style = MaterialTheme.typography.labelSmall, color = accentColor)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(accentColor)
            )
        }
    }
}

@Composable
fun StatTrajectoryChart(
    history: List<LifeStatPoint>,
    modifier: Modifier = Modifier
) {
    if (history.size < 2) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Text(
                text = "Advance a few steps to plot your life trajectory.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val healthColor = EmeraldPrimary
    val happyColor = AmberGold
    val smartsColor = SkyAccent

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(12.dp)
    ) {
        val w = size.width
        val h = size.height

        // Horizontal grid guides
        listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
            drawLine(
                color = Color.White.copy(alpha = 0.06f),
                start = Offset(0f, h * frac),
                end = Offset(w, h * frac),
                strokeWidth = 1.dp.toPx()
            )
        }

        fun drawSeries(values: List<Int>, color: Color) {
            val path = Path()
            values.forEachIndexed { idx, v ->
                val x = (idx.toFloat() / (values.size - 1).coerceAtLeast(1)) * w
                val y = h - (v.coerceIn(0, 100) / 100f) * h
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        drawSeries(history.map { it.health }, healthColor)
        drawSeries(history.map { it.happiness }, happyColor)
        drawSeries(history.map { it.smarts }, smartsColor)
    }
}

@Composable
fun TokenShopDialog(
    tokens: Int,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Toll,
                contentDescription = "Token Store",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = { Text("Token Vault") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Current Balance: $tokens Tokens",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Tokens power instant Beach Shovel refills and 5-year Time Machine rewinds. Earn free Tokens by unlocking career promotions, milestones, and beach discoveries.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Token Bundles: Coming soon",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "In-app Token purchases will launch in a future update.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("close_token_shop_button")) {
                Text("Got It")
            }
        }
    )
}

@Composable
fun CheatKeyDialog(
    errorText: String?,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Key,
                contentDescription = "Developer Key",
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Developer Console") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter master key to unlock the LifeLoop Cheat Console.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Master Key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    isError = errorText != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cheat_key_input")
                )
                if (errorText != null) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(code) },
                modifier = Modifier.testTag("cheat_key_submit")
            ) {
                Text("Unlock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheatMenuModalSheet(
    wallet: WalletState,
    country: CountryProfile,
    onDismiss: () -> Unit,
    onAddMoney: (Double) -> Unit,
    onAddTokens: (Int) -> Unit,
    onMaxStats: () -> Unit,
    onRefillShovel: () -> Unit,
    onToggleFreeTimeMachine: (Boolean) -> Unit,
    onToggleGodMode: (Boolean) -> Unit,
    onToggleAllCareers: (Boolean) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Terminal, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Master Cheat Menu", style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                text = "Sandbox perks apply immediately and mark the active timeline as a Cheat Run.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                val cheatCashText = SimulationEngine.formatMoney(
                    SimulationEngine.localFxFromUsd(100_000.0, country),
                    country.currencySymbol
                )
                Button(
                    onClick = { onAddMoney(100_000.0) },
                    modifier = Modifier.weight(1f).testTag("cheat_add_money")
                ) {
                    Text("+$cheatCashText")
                }
                Button(
                    onClick = { onAddTokens(25) },
                    modifier = Modifier.weight(1f).testTag("cheat_add_tokens")
                ) {
                    Text("+25 Tokens")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onMaxStats,
                    modifier = Modifier.weight(1f).testTag("cheat_max_stats")
                ) {
                    Text("Max Stats & Skills")
                }
                OutlinedButton(
                    onClick = onRefillShovel,
                    modifier = Modifier.weight(1f).testTag("cheat_refill_shovel")
                ) {
                    Text("Refill Shovel")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            CheatToggleRow(
                title = "God Mode (Immortality)",
                subtitle = "Lock Health at 100% and prevent fatal aging",
                checked = wallet.godModeUnlocked,
                onCheckedChange = onToggleGodMode
            )
            CheatToggleRow(
                title = "Free Time Machine",
                subtitle = "Rewind up to 5 years without spending Tokens",
                checked = wallet.timeMachineFreeUnlocked,
                onCheckedChange = onToggleFreeTimeMachine
            )
            CheatToggleRow(
                title = "Unlock All Careers",
                subtitle = "Bypass education and stat gates for any role",
                checked = wallet.allCareersUnlocked,
                onCheckedChange = onToggleAllCareers
            )
        }
    }
}

@Composable
private fun CheatToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
