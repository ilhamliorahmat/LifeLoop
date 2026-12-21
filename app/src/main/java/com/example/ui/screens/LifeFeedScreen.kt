package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.SimulationEngine
import com.example.domain.model.*
import com.example.ui.theme.*

internal data class AgeTimelineGroup(
    val ageMonths: Int,
    val headerLabel: String,
    val events: List<LifeEventEntry>
)

internal fun buildChronologicalAgeGroups(
    timeline: List<LifeEventEntry>,
    timeStepMode: TimeStepMode
): List<AgeTimelineGroup> {
    if (timeline.isEmpty()) return emptyList()
    // Engine stores newest events first; reverse to oldest-first chronological order.
    val chronological = timeline.asReversed()
    val groups = mutableListOf<AgeTimelineGroup>()
    var currentMonths = chronological.first().ageMonths
    var bucket = mutableListOf<LifeEventEntry>()

    for (entry in chronological) {
        if (entry.ageMonths != currentMonths) {
            groups.add(
                AgeTimelineGroup(
                    ageMonths = currentMonths,
                    headerLabel = LifeState.formatAgeLabel(currentMonths, timeStepMode),
                    events = bucket.toList()
                )
            )
            currentMonths = entry.ageMonths
            bucket = mutableListOf()
        }
        bucket.add(entry)
    }
    if (bucket.isNotEmpty()) {
        groups.add(
            AgeTimelineGroup(
                ageMonths = currentMonths,
                headerLabel = LifeState.formatAgeLabel(currentMonths, timeStepMode),
                events = bucket.toList()
            )
        )
    }
    return groups
}

@Composable
fun LifeFeedScreen(
    life: LifeState,
    godModeActive: Boolean,
    onAgeUp: () -> Unit,
    onResolveDecision: (String) -> Unit,
    onContinueGeneration: (RelationshipPerson?) -> Unit,
    onStartFreshLife: () -> Unit
) {
    val ageGroups = remember(life.timeline, life.timeStepMode) {
        buildChronologicalAgeGroups(life.timeline, life.timeStepMode)
    }
    val hasDecision = life.pendingDecision != null && life.isAlive
    val hasDeathCard = !life.isAlive
    val totalListItems = ageGroups.size + (if (hasDecision) 1 else 0) + (if (hasDeathCard) 1 else 0)

    val listState = rememberLazyListState()

    // Always scroll down so the player looks straight at the current/newest event.
    LaunchedEffect(life.ageMonths, life.timeline.size, life.pendingDecision?.id, life.isAlive) {
        if (totalListItems > 0) {
            listState.animateScrollToItem(totalListItems - 1)
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 30.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("life_feed_list")
    ) {
        itemsIndexed(
            items = ageGroups,
            key = { index, group -> "${group.ageMonths}_$index" }
        ) { index, group ->
            if (index > 0) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${group.headerLabel}:",
                    fontSize = 13.5.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                group.events.forEach { event ->
                    val isQuietPlaceholder = event.category == EventCategory.SYSTEM &&
                        (event.title == event.ageLabel || event.title == group.headerLabel)
                    val deltaColor = when (event.category) {
                        EventCategory.MILESTONE -> EmeraldPrimary
                        EventCategory.CAREER -> SkyAccent
                        EventCategory.FINANCE -> AmberGold
                        EventCategory.CRIME -> CrimsonAlert
                        EventCategory.HEALTH -> VioletAccent
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    val lineText = buildAnnotatedString {
                        if (!isQuietPlaceholder && event.title.isNotBlank()) {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)) {
                                append(event.title)
                                append(": ")
                            }
                        }
                        withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground)) {
                            append(event.description)
                        }
                        if (event.deltaSummary.isNotEmpty()) {
                            withStyle(SpanStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = deltaColor)) {
                                append(" (")
                                append(event.deltaSummary)
                                append(")")
                            }
                        }
                    }

                    Text(
                        text = lineText,
                        fontSize = 13.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }

        if (hasDecision) {
            item(key = "pending_decision_${life.pendingDecision?.id}") {
                val decision = life.pendingDecision ?: return@item
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = decision.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            if (life.pendingDecisionQueue.isNotEmpty()) {
                                val totalQueued = 1 + life.pendingDecisionQueue.size
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.testTag("decision_queue_badge")
                                ) {
                                    Text(
                                        text = "Event 1 of $totalQueued",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = decision.prompt,
                            fontSize = 13.sp,
                            lineHeight = 17.sp
                        )
                        decision.choices.forEach { choice ->
                            Button(
                                onClick = { onResolveDecision(choice.id) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("decision_choice_${choice.id}")
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(choice.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        choice.hint,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (choice.riskTag.isNotEmpty()) {
                                    Text(
                                        choice.riskTag,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (hasDeathCard) {
            item(key = "death_summary_card") {
                val livingChild = life.relationships.firstOrNull { it.role == RelationRole.CHILD && it.isAlive }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text("Rest in Peace, ${life.fullName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Lived ${life.ageYears} years in ${life.country.name}. Final Net Worth: ${SimulationEngine.formatMoney(life.netWorth, life.country.currencySymbol)}. Cause: ${life.deathCause ?: "Natural Causes"}.",
                            fontSize = 13.sp,
                            lineHeight = 17.sp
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
        }
    }
}
