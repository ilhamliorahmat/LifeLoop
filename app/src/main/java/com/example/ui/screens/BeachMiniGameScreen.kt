package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.BeachDigSession
import com.example.domain.engine.BeachTileOutcome
import com.example.domain.engine.MiniGameEngine
import com.example.domain.engine.SimulationEngine
import com.example.domain.model.CountryProfile
import com.example.domain.model.WalletState
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeachMiniGameScreen(
    session: BeachDigSession?,
    wallet: WalletState,
    country: CountryProfile,
    onStartSession: () -> Unit,
    onDigTile: (Int) -> Unit,
    onRefillWithToken: () -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) {
        if (session == null) onStartSession()
    }

    var secondsRemaining by remember { mutableIntStateOf(0) }
    LaunchedEffect(wallet.shovelCooldownUntilEpochMs, wallet.shovelCharges) {
        while (wallet.shovelCharges == 0 && wallet.shovelCooldownUntilEpochMs > 0L) {
            val diff = ((wallet.shovelCooldownUntilEpochMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
            secondsRemaining = diff
            if (diff == 0) break
            delay(500)
        }
        if (wallet.shovelCharges > 0) secondsRemaining = 0
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Beach Treasure Dig") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = onStartSession, modifier = Modifier.testTag("beach_new_coast_button")) {
                        Text("New Coast")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // Shovel & Loot Header
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Shovel Charges: ${wallet.shovelCharges}/${wallet.maxShovelCharges}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (wallet.shovelCharges > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Tokens: ${wallet.tokens}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(
                        text = session?.lastMessage ?: "Preparing sand grid...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (session != null) {
                        Text(
                            text = "Session Haul: +${SimulationEngine.formatMoney(session.totalCashFound, country.currencySymbol)} · +${session.totalTokensFound} Tokens",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Shovel Depleted Choice: Wait vs Spend Tokens
            if (wallet.shovelCharges == 0) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                        Text("Shovel Out of Charges", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (secondsRemaining > 0) {
                                "Wait ${secondsRemaining}s for a free repair, or spend ${MiniGameEngine.SHOVEL_REFILL_TOKEN_COST} Token to keep digging right now."
                            } else {
                                "Your Shovel cooldown has finished!"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {},
                                enabled = false,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (secondsRemaining > 0) "Wait (${secondsRemaining}s)" else "Ready...")
                            }
                            Button(
                                onClick = onRefillWithToken,
                                enabled = wallet.tokens >= MiniGameEngine.SHOVEL_REFILL_TOKEN_COST,
                                modifier = Modifier.weight(1f).testTag("refill_shovel_token_button")
                            ) {
                                Icon(Icons.Filled.Toll, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Buy Shovel (1 Token)")
                            }
                        }
                    }
                }
            }

            if (session != null) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(session.tiles, key = { it.index }) { tile ->
                        val bgColor = when {
                            !tile.revealed -> MaterialTheme.colorScheme.surfaceContainerHigh
                            tile.outcome == BeachTileOutcome.CRAB_PINCH -> MaterialTheme.colorScheme.errorContainer
                            tile.outcome == BeachTileOutcome.CHRONO_TOKEN || tile.outcome == BeachTileOutcome.GOLD_RING -> MaterialTheme.colorScheme.secondaryContainer
                            tile.outcome == BeachTileOutcome.EMPTY_SAND -> MaterialTheme.colorScheme.surfaceContainer
                            else -> MaterialTheme.colorScheme.primaryContainer
                        }
                        Surface(
                            onClick = { if (!tile.revealed && wallet.shovelCharges > 0) onDigTile(tile.index) },
                            color = bgColor,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .aspectRatio(1f)
                                .testTag("beach_tile_${tile.index}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                if (!tile.revealed) {
                                    Icon(Icons.Filled.Waves, contentDescription = "Sand Tile", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = when (tile.outcome) {
                                                BeachTileOutcome.EMPTY_SAND -> "Sand"
                                                BeachTileOutcome.SEA_SHELL,
                                                BeachTileOutcome.BURIED_COINS,
                                                BeachTileOutcome.GOLD_RING -> "+${
                                                    SimulationEngine.formatMoney(
                                                        SimulationEngine.localFxFromUsd(tile.outcome.cashReward, country),
                                                        country.currencySymbol
                                                    )
                                                }"
                                                BeachTileOutcome.CHRONO_TOKEN -> "+1 TKN"
                                                BeachTileOutcome.CRAB_PINCH -> "Crab!"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
