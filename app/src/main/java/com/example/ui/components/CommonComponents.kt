package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.MainTab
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Red Top Header Bar matching mockup
        Surface(
            color = Color(0xFFDC2626),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                IconButton(
                    onClick = onTokenClick,
                    modifier = Modifier.testTag("top_tokens_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Toll,
                        contentDescription = "Tokens",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Text(
                    text = "LifeLoop",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (life != null && timeMachineEnabled) {
                        IconButton(
                            onClick = onTimeMachineClick,
                            modifier = Modifier.testTag("time_machine_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = "Time Machine",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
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
                                contentDescription = "Dev Mode",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    if (life == null || (!timeMachineEnabled && !cheatUnlocked)) {
                        Spacer(modifier = Modifier.width(48.dp))
                    }
                }
            }
        }

        // Character Profile & Bank Balance Banner matching mockup
        if (life != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onAvatarClick)
                            .testTag("top_avatar_button")
                    ) {
                        AvatarView(
                            avatar = life.avatar,
                            ageYears = life.ageYears,
                            happiness = life.stats.happiness,
                            size = 50.dp,
                            borderColor = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = life.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = life.currentCareer?.title ?: life.education.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.widthIn(max = 148.dp)
                    ) {
                        AutoSizeText(
                            text = SimulationEngine.formatMoney(life.money, life.country.currencySymbol),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.End
                        )
                        Text(
                            text = "Bank Balance",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
fun AutoSizeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    minFontSize: TextUnit = 9.sp,
    stepFactor: Float = 0.9f
) {
    val baseSize = if (style.fontSize.isSpecified) style.fontSize else 14.sp
    var scaledSize by remember(text, baseSize) { mutableStateOf(baseSize) }
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = style.copy(fontSize = scaledSize),
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        onTextLayout = { result ->
            if (result.didOverflowWidth && scaledSize.value > minFontSize.value) {
                val next = (scaledSize.value * stepFactor).coerceAtLeast(minFontSize.value)
                if (next < scaledSize.value) {
                    scaledSize = next.sp
                }
            }
        }
    )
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
    val trackColor = if (MaterialTheme.colorScheme.surface == ObsidianSurface) {
        Color(0xFF2D3748)
    } else {
        Color(0xFFCBD5E1)
    }
    Column(modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
            Text(text = "$value%", style = MaterialTheme.typography.labelSmall, color = accentColor, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animated)
                    .clip(RoundedCornerShape(5.dp))
                    .background(accentColor)
            )
        }
    }
}

@Composable
fun MockupBottomContainer(
    life: LifeState,
    activeTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    onAgeUp: () -> Unit,
    canAgeUp: Boolean,
    onClickStats: () -> Unit,
    onSolidHeightMeasured: (Int) -> Unit = {}
) {
    val overhangTop = 20.dp
    val navyBarHeight = 64.dp
    val ageButtonSize = 84.dp

    // Transparent outer Box owns the full bounds including the top overhang so
    // the +AGE button is never clipped and its entire circular hit area is tappable.
    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        // Solid bottom dock (navy bar + merged stats footer) offset down inside layout bounds
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = overhangTop)
                .onSizeChanged { size -> onSolidHeightMeasured(size.height) }
        ) {
            // 1. Navy Navigation Bar matching mockup
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(navyBarHeight)
                    .background(Color(0xFF1B324C))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp)
                ) {
                    MockupNavItem(
                        icon = Icons.Filled.Work,
                        label = "Occupation",
                        selected = activeTab == MainTab.CAREER,
                        onClick = { onTabSelected(MainTab.CAREER) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mockup_tab_occupation")
                    )

                    MockupNavItem(
                        icon = Icons.Filled.AccountBalanceWallet,
                        label = "Assets",
                        selected = activeTab == MainTab.ASSETS,
                        onClick = { onTabSelected(MainTab.ASSETS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mockup_tab_assets")
                    )

                    // Space reserved for the protruding center +AGE circle
                    Spacer(modifier = Modifier.width(ageButtonSize + 6.dp))

                    MockupNavItem(
                        icon = Icons.Filled.Favorite,
                        label = "Relations",
                        selected = activeTab == MainTab.SOCIAL,
                        onClick = { onTabSelected(MainTab.SOCIAL) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mockup_tab_relationships")
                    )

                    MockupNavItem(
                        icon = Icons.Filled.MoreHoriz,
                        label = "Activities",
                        selected = activeTab == MainTab.ACTIVITIES,
                        onClick = { onTabSelected(MainTab.ACTIVITIES) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mockup_tab_activities")
                    )
                }
            }

            // 2. Merged Stats Section directly below bottom bar with high-contrast text & tracks
            Surface(
                onClick = onClickStats,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stats_footer_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp)
                ) {
                    Text(
                        text = "Tap stats for details.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    MockupStatBar("😃", "Happiness", life.stats.happiness, Color(0xFFEAB308))
                    MockupStatBar("❤️", "Health", life.stats.health, Color(0xFF22A04E))
                    MockupStatBar("🧠", "Smarts", life.stats.smarts, Color(0xFF3B82F6))
                    MockupStatBar("💪", "Willpower", life.stats.strength, Color(0xFF8B37A6))
                    MockupStatBar("🎯", "Discipline", life.stats.discipline, Color(0xFF1F7D85))
                }
            }
        }

        // Central Floating Green +AGE Button rendered as an unclipped sibling on top
        val ageBrush = if (canAgeUp) {
            Brush.verticalGradient(listOf(Color(0xFF34A853), Color(0xFF1E8449)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFF64748B), Color(0xFF475569)))
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(10f)
                .size(ageButtonSize)
                .shadow(elevation = 10.dp, shape = CircleShape, clip = false)
                .clip(CircleShape)
                .background(Color.White)
                .border(width = 1.5.dp, color = Color(0xFF0F2940), shape = CircleShape)
                .padding(3.dp)
                .clip(CircleShape)
                .background(ageBrush)
                .clickable(enabled = canAgeUp, onClick = onAgeUp)
                .testTag("mockup_age_fab")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .border(
                        width = 1.5.dp,
                        color = Color.White.copy(alpha = 0.72f),
                        shape = CircleShape
                    )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Age Up",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = "AGE",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun MockupNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeColor = if (selected) Color(0xFF38BDF8) else Color(0xFF2B435E)
    val labelColor = if (selected) Color(0xFFE0F2FE) else Color.White.copy(alpha = 0.92f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(badgeColor)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = labelColor,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = (-0.2).sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MockupStatBar(
    emoji: String,
    label: String,
    value: Int,
    accentColor: Color
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (value.coerceIn(0, 100) / 100f),
        animationSpec = tween(durationMillis = 320),
        label = "mockup_stat_$label"
    )
    val trackColor = if (MaterialTheme.colorScheme.surface == ObsidianSurface) {
        Color(0xFF2D3748)
    } else {
        Color(0xFFE2E8F0)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
    ) {
        Text(
            text = emoji,
            fontSize = 14.sp,
            modifier = Modifier.width(22.dp),
            textAlign = TextAlign.Center
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(80.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedProgress)
                    .clip(RoundedCornerShape(6.dp))
                    .background(accentColor)
            )
        }
        Text(
            text = "$value%",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(34.dp),
            textAlign = TextAlign.End
        )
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
            Icon(Icons.Filled.Toll, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        },
        title = { Text("Chrono Token Shop") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "You have $tokens Chrono Tokens. Earn more by reaching major life milestones or discovering rare beach items.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Token Uses:", style = MaterialTheme.typography.titleSmall)
                        Text("• Refill Beach Shovel instantly (1 Token)", style = MaterialTheme.typography.bodySmall)
                        Text("• Rewind Time Machine up to 5 years (1 Token)", style = MaterialTheme.typography.bodySmall)
                        Text("• Unlock Sandbox Toggles in Dev Mode", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.testTag("close_token_shop")) {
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
                imageVector = Icons.Filled.Terminal,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Dev Mode Access") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter key to unlock LifeLoop Dev Mode.",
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
    onToggleAllCareers: (Boolean) -> Unit,
    onToggleBypassEvents: (Boolean) -> Unit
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
                Text("Dev Mode", style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                text = "Developer toggles apply immediately and mark the active timeline as a Dev Run.",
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
                title = "Bypass All Events",
                subtitle = "Skip decision popups, random illnesses, and tragedies while keeping the feed updating",
                checked = wallet.bypassEventsEnabled,
                onCheckedChange = onToggleBypassEvents,
                testTag = "dev_bypass_events_switch"
            )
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
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
fun StatTrajectoryChart(history: List<LifeStatPoint>) {
    if (history.isEmpty()) return
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(140.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxNetWorth = history.maxOfOrNull { it.netWorth }?.coerceAtLeast(1.0) ?: 1.0
                val pts = history.mapIndexed { idx, pt ->
                    val x = if (history.size > 1) idx.toFloat() / (history.size - 1) * size.width else 0f
                    val y = size.height - (pt.netWorth / maxNetWorth * size.height).toFloat().coerceIn(0f, size.height)
                    Offset(x, y)
                }
                if (pts.size >= 2) {
                    val path = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        for (i in 0 until pts.size - 1) {
                            val p1 = pts[i]
                            val p2 = pts[i + 1]
                            val cx = (p1.x + p2.x) / 2f
                            cubicTo(cx, p1.y, cx, p2.y, p2.x, p2.y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = EmeraldPrimary,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}
