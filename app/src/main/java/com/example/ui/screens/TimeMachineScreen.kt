package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Toll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.engine.SimulationEngine
import com.example.domain.model.LifeState
import com.example.domain.model.TimeSnapshotSummary
import com.example.domain.model.WalletState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeMachineScreen(
    life: LifeState,
    wallet: WalletState,
    snapshots: List<TimeSnapshotSummary>,
    onRewind: (Int) -> Unit,
    onBack: () -> Unit
) {
    val pastSnapshots = snapshots.filter { it.ageMonths < life.ageMonths }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Time Machine") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("5-Year Rewind Window", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Rewind up to 5 years (60 months) per jump. Older checkpoints appear after rewinding. Current age: ${life.formattedAge()}.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = if (wallet.timeMachineFreeUnlocked) "Dev Mode Active: Free Rewinds" else "Cost: 1 Token per jump (${wallet.tokens} Tokens available)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (pastSnapshots.isEmpty()) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = "Advance at least one time step to create a rewind checkpoint.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(pastSnapshots, key = { it.ageMonths }) { snap ->
                        val monthsAgo = life.ageMonths - snap.ageMonths
                        val canAfford = wallet.timeMachineFreeUnlocked || wallet.tokens >= 1
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(14.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${snap.ageLabel} (${monthsAgo}m ago)", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${snap.careerTitle} · Net Worth ${SimulationEngine.formatMoney(snap.netWorth, life.country.currencySymbol)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "Health ${snap.health}% · Happiness ${snap.happiness}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Button(
                                    onClick = {
                                        onRewind(snap.ageMonths)
                                        onBack()
                                    },
                                    enabled = canAfford,
                                    modifier = Modifier.testTag("rewind_to_${snap.ageMonths}")
                                ) {
                                    if (!wallet.timeMachineFreeUnlocked) {
                                        Icon(Icons.Filled.Toll, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("1")
                                    } else {
                                        Text("Jump")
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
