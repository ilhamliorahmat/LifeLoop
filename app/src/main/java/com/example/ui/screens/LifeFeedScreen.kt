package com.example.ui.screens

import androidx.compose.animation.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.SimulationEngine
import com.example.domain.model.*
import com.example.ui.components.StatProgressRow
import com.example.ui.theme.*

@Composable
fun LifeFeedScreen(
    life: LifeState,
    godModeActive: Boolean,
    onAgeUp: () -> Unit,
    onResolveDecision: (String) -> Unit,
    onContinueGeneration: (RelationshipPerson?) -> Unit,
    onStartFreshLife: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Core 4 RPG Stat Gauges + Status Tags
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = life.currentCareer?.title ?: life.education.label,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (godModeActive) {
                            BadgeLabel("GOD MODE", AmberGold)
                        }
                        if (life.prisonMonthsRemaining > 0) {
                            BadgeLabel("PRISON ${life.prisonMonthsRemaining}m", CrimsonAlert)
                        } else if (life.activeIllnesses.isNotEmpty()) {
                            BadgeLabel(life.activeIllnesses.first(), CrimsonAlert)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatProgressRow("Health", life.stats.health, EmeraldPrimary, Modifier.weight(1f))
                    StatProgressRow("Happiness", life.stats.happiness, AmberGold, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatProgressRow("Smarts", life.stats.smarts, SkyAccent, Modifier.weight(1f))
                    StatProgressRow("Looks", life.stats.looks, VioletAccent, Modifier.weight(1f))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Branching Decision Card when active
        AnimatedVisibility(
            visible = life.pendingDecision != null && life.isAlive,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            life.pendingDecision?.let { decision ->
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(decision.title, style = MaterialTheme.typography.titleMedium)
                        }
                        Text(decision.prompt, style = MaterialTheme.typography.bodyMedium)
                        decision.choices.forEach { choice ->
                            Button(
                                onClick = { onResolveDecision(choice.id) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("decision_choice_${choice.id}")
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(choice.label, style = MaterialTheme.typography.titleSmall)
                                    Text(choice.hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (choice.riskTag.isNotEmpty()) {
                                    Text(choice.riskTag, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Death / Inheritance Card
        if (!life.isAlive) {
            val livingChild = life.relationships.firstOrNull { it.role == RelationRole.CHILD && it.isAlive }
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text("Rest in Peace, ${life.fullName}", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Lived ${life.ageYears} years in ${life.country.name}. Final Net Worth: ${SimulationEngine.formatMoney(life.netWorth, life.country.currencySymbol)}. Cause: ${life.deathCause ?: "Natural Causes"}.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onContinueGeneration(livingChild) },
                            modifier = Modifier.weight(1f).testTag("continue_generation_button")
                        ) {
                            Text(if (livingChild != null) "Play as ${livingChild.name.substringBefore(" ")}" else "Start Gen ${life.generation + 1}")
                        }
                        OutlinedButton(
                            onClick = onStartFreshLife,
                            modifier = Modifier.weight(1f).testTag("new_gen1_button")
                        ) {
                            Text("Fresh Gen 1")
                        }
                    }
                }
            }
        }

        // Chronological Life Log
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 96.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(life.timeline, key = { it.id }) { event ->
                val accent = when (event.category) {
                    EventCategory.MILESTONE -> EmeraldPrimary
                    EventCategory.CAREER -> SkyAccent
                    EventCategory.FINANCE -> AmberGold
                    EventCategory.CRIME -> CrimsonAlert
                    EventCategory.HEALTH -> VioletAccent
                    else -> TextSecondary
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${event.ageLabel} · ${event.category.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                            if (event.deltaSummary.isNotEmpty()) {
                                Text(
                                    text = event.deltaSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(event.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = event.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Bottom Age Up Bar
        if (life.isAlive) {
            Button(
                onClick = onAgeUp,
                enabled = life.pendingDecision == null,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .height(54.dp)
                    .testTag("age_up_button")
            ) {
                Icon(Icons.Filled.AddCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (life.pendingDecision != null) "Resolve Event Above First" else "Advance ${life.timeStepMode.label}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun BadgeLabel(text: String, color: androidx.compose.ui.graphics.Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
