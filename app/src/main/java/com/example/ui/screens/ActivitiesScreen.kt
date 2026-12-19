package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.engine.SimulationEngine
import com.example.domain.model.ActivityAction
import com.example.domain.model.LifeState
import com.example.domain.model.WalletState

@Composable
fun ActivitiesScreen(
    life: LifeState,
    wallet: WalletState,
    onLaunchBeachGame: () -> Unit,
    onLaunchWorkoutGame: () -> Unit,
    onPerformAction: (ActivityAction) -> Unit,
    onOpenTokenShop: () -> Unit
) {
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
}
