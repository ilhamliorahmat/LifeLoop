package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.domain.engine.SimulationEngine
import com.example.domain.model.AppSettings
import com.example.domain.model.LegacySummary
import com.example.domain.model.LifeState
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.components.AutoSizeText
import com.example.ui.components.AvatarView
import com.example.ui.components.StatProgressRow
import com.example.ui.components.StatTrajectoryChart
import com.example.ui.theme.*

@Composable
fun StatsLegacyScreen(
    life: LifeState,
    settings: AppSettings,
    legacies: List<LegacySummary>,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleTimeMachine: (Boolean) -> Unit,
    onVersionTap: () -> Unit,
    onOpenCheatMenu: () -> Unit,
    onStartFreshLife: () -> Unit,
    onReturnToMenu: () -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Life Trajectory", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            StatTrajectoryChart(history = life.statHistory)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Emerald: Health", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                Text("Gold: Happiness", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                Text("Sky: Smarts", style = MaterialTheme.typography.labelSmall, color = SkyAccent)
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                    Text("Deep RPG Attributes & Skills", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatProgressRow("Strength", life.stats.strength, CrimsonAlert, Modifier.weight(1f))
                        StatProgressRow("Charisma", life.stats.charisma, AmberGold, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatProgressRow("Karma", life.stats.karma, EmeraldPrimary, Modifier.weight(1f))
                        StatProgressRow("Discipline", life.stats.discipline, SkyAccent, Modifier.weight(1f))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatProgressRow("Coding", life.skills.coding, SkyAccent, Modifier.weight(1f))
                        StatProgressRow("Finance", life.skills.finance, EmeraldPrimary, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatProgressRow("Athletics", life.skills.athletics, CrimsonAlert, Modifier.weight(1f))
                        StatProgressRow("Arts", life.skills.arts, VioletAccent, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatProgressRow("Persuasion", life.skills.persuasion, AmberGold, Modifier.weight(1f))
                        StatProgressRow("Street Smarts", life.skills.streetSmarts, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(16.dp)) {
                    Text("Lifetime Summary", style = MaterialTheme.typography.titleMedium)
                    AutoSizeText(
                        text = "Peak Net Worth: ${SimulationEngine.formatMoney(life.peakNetWorth, life.country.currencySymbol)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text("Highest Role: ${life.highestCareerTitle}", style = MaterialTheme.typography.bodyMedium)
                    Text("Fame: ${life.fame}% · Followers: ${life.followers}", style = MaterialTheme.typography.bodyMedium)
                    Text("Achievements Unlocked: ${life.achievementsUnlocked.size} / 5", style = MaterialTheme.typography.bodyMedium)
                    if (life.isCheatedRun) {
                        Text("Run Flag: Sandbox / Cheat Modified", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onStartFreshLife,
                            modifier = Modifier.weight(1f).testTag("stats_new_life_button")
                        ) {
                            Text("New Life")
                        }
                        OutlinedButton(
                            onClick = onReturnToMenu,
                            modifier = Modifier.weight(1f).testTag("stats_main_menu_button")
                        ) {
                            Text("Main Menu")
                        }
                    }
                }
            }
        }

        // Settings & Hidden 5-Tap Version Trigger
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Preferences & Controls", style = MaterialTheme.typography.titleMedium)
                    }

                    SettingToggleRow("Sound Effects", settings.soundEnabled, onToggleSound)
                    SettingToggleRow("Haptic Feedback", settings.hapticsEnabled, onToggleHaptics)
                    SettingToggleRow("Dark Obsidian Mode", settings.darkModeEnabled, onToggleDarkMode)
                    SettingToggleRow("Time Machine (5-Yr Rewind)", settings.timeMachineEnabled, onToggleTimeMachine)

                    if (settings.cheatConsoleUnlocked) {
                        Button(
                            onClick = onOpenCheatMenu,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
                            modifier = Modifier.fillMaxWidth().testTag("open_cheat_menu_button")
                        ) {
                            Icon(Icons.Filled.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Dev Mode")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(onClick = onVersionTap)
                            .padding(vertical = 6.dp)
                            .testTag("version_number_row")
                    ) {
                        Text("Build Version", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (legacies.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = AmberGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Legacy Hall (${legacies.size})", style = MaterialTheme.typography.titleMedium)
                }
            }
            items(legacies, key = { it.lifeId }) { legacy ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    ) {
                        AvatarView(
                            avatar = legacy.avatar,
                            ageYears = legacy.ageYears,
                            happiness = 60,
                            size = 46.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${legacy.fullName} (Gen ${legacy.generation})", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${legacy.topCareer} · Lived ${legacy.ageYears} yrs (${legacy.timeStepMode.label})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AutoSizeText(
                            text = SimulationEngine.formatMoney(legacy.peakNetWorth, legacy.currencySymbol),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.widthIn(max = 128.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
