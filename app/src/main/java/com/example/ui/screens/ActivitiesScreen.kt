package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.SimulationCatalog
import com.example.domain.engine.SimulationEngine
import com.example.domain.model.ActivityAction
import com.example.domain.model.CountryProfile
import com.example.domain.model.LifeState
import com.example.domain.model.WalletState

@Composable
fun ActivitiesScreen(
    life: LifeState,
    wallet: WalletState,
    onLaunchBeachGame: () -> Unit,
    onLaunchWorkoutGame: () -> Unit,
    onPerformAction: (ActivityAction) -> Unit,
    onEmigrate: (CountryProfile) -> Unit,
    onOpenTokenShop: () -> Unit
) {
    var showEmigrateDialog by remember { mutableStateOf(false) }
    val standardActions = ActivityAction.entries.filter {
        it != ActivityAction.BEACH_MINIGAME && it != ActivityAction.WORKOUT_MINIGAME
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Interactive Mini-Games", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                    onClick = onLaunchBeachGame,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).testTag("launch_beach_minigame")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(Icons.Filled.BeachAccess, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Beach Dig", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Shovel: ${wallet.shovelCharges}/${wallet.maxShovelCharges}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Surface(
                    onClick = onLaunchWorkoutGame,
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f).testTag("launch_workout_minigame")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(Icons.Filled.FitnessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Text("Gym Workout", style = MaterialTheme.typography.titleSmall)
                        val gymCostText = SimulationEngine.formatMoney(
                            SimulationEngine.localActivityCost(ActivityAction.WORKOUT_MINIGAME, life.country),
                            life.country.currencySymbol
                        )
                        Text(
                            "Rep timing ($gymCostText)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        item {
            Surface(
                onClick = onOpenTokenShop,
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().testTag("activities_token_shop_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Icon(Icons.Filled.Toll, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Token Shop", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Purchase packs: Coming soon (${wallet.tokens} Tokens owned)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text("Coming soon", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        item {
            val canRelocateScreen = life.isAlive && life.ageYears >= 18 && life.prisonMonthsRemaining == 0
            Surface(
                onClick = { if (canRelocateScreen) showEmigrateDialog = true },
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("open_emigrate_dialog")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Icon(Icons.Filled.FlightTakeoff, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Emigrate / Move Country", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = when {
                                life.prisonMonthsRemaining > 0 -> "Unavailable while in prison"
                                life.ageYears < 18 -> "Unlocks at age 18"
                                else -> "Currently in ${life.country.name}. Requires 3x destination COL, fee, and resigning current job."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Life & RPG Actions", style = MaterialTheme.typography.titleMedium)
        }

        items(standardActions) { action ->
            val lockedByAge = (action == ActivityAction.SMALL_CRIME || action == ActivityAction.BIG_HEIST || action == ActivityAction.LOTTERY_TICKET) && life.ageYears < 16
            val lockedByPrison = life.prisonMonthsRemaining > 0 && action != ActivityAction.MEDITATE
            val enabled = life.isAlive && !lockedByAge && !lockedByPrison

            Surface(
                onClick = { if (enabled) onPerformAction(action) },
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("activity_${action.name.lowercase()}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(action.title, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = action.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = if (lockedByAge) "Unlocks at age 16" else if (lockedByPrison) "Unavailable in prison" else action.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val localizedCost = SimulationEngine.localActivityCost(action, life.country)
                    if (localizedCost > 0) {
                        Text(
                            text = SimulationEngine.formatMoney(localizedCost, life.country.currencySymbol),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    } else {
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showEmigrateDialog) {
        val destinations = SimulationCatalog.countries.filter { !it.code.equals(life.country.code, ignoreCase = true) }
        AlertDialog(
            onDismissRequest = { showEmigrateDialog = false },
            icon = { Icon(Icons.Filled.FlightTakeoff, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Move to Another Country") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Moving converts cash and assets to the new currency, charges a relocation fee, and requires resigning your current job.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    destinations.forEach { dest ->
                        val minNetWorthLocal = SimulationEngine.emigrationMinNetWorthInCurrent(life.country, dest)
                        val feeLocal = SimulationEngine.emigrationCostInCurrent(life.country, dest, wallet.activeKeepsakes.toSet())
                        val minNetWorthDest = SimulationEngine.emigrationMinNetWorthInDest(dest)
                        val meetsWealth = SimulationEngine.convertCurrency(life.netWorth, life.country, dest) >= minNetWorthDest
                        val meetsCash = life.money >= feeLocal
                        val canMove = life.isAlive && life.ageYears >= 18 && life.prisonMonthsRemaining == 0 && meetsWealth && meetsCash

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (canMove) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${dest.name} (${dest.currencySymbol})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Tax ${(dest.taxRate * 100).toInt()}% · Health ${dest.healthcareRating}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Min 3x COL: ${SimulationEngine.formatMoney(minNetWorthLocal, life.country.currencySymbol)} · Fee: ${SimulationEngine.formatMoney(feeLocal, life.country.currencySymbol)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (canMove) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        showEmigrateDialog = false
                                        onEmigrate(dest)
                                    },
                                    enabled = canMove,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("emigrate_to_${dest.code.lowercase()}")
                                ) {
                                    Text("Move")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showEmigrateDialog = false },
                    modifier = Modifier.testTag("close_emigrate_dialog")
                ) {
                    Text("Close")
                }
            }
        )
    }
}
