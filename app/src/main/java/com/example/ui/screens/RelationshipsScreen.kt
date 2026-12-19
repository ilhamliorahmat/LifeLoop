package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.engine.SimulationEngine
import com.example.domain.model.LifeState
import com.example.domain.model.RelationRole
import com.example.domain.model.RelationshipPerson
import com.example.ui.components.StatProgressRow
import com.example.ui.theme.EmeraldPrimary

@Composable
fun RelationshipsScreen(
    life: LifeState,
    onInteract: (String, String) -> Unit,
    onMeetNew: (String) -> Unit
) {
    var selectedPerson by remember { mutableStateOf<RelationshipPerson?>(null) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (life.isAlive) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onMeetNew("friend") },
                        modifier = Modifier.weight(1f).testTag("meet_friend_button")
                    ) {
                        Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Friend")
                    }
                    if (life.ageYears >= 16) {
                        OutlinedButton(
                            onClick = { onMeetNew("romance") },
                            modifier = Modifier.weight(1f).testTag("meet_romance_button")
                        ) {
                            Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Date")
                        }
                    }
                    OutlinedButton(
                        onClick = { onMeetNew("pet") },
                        modifier = Modifier.weight(1f).testTag("adopt_pet_button")
                    ) {
                        Icon(Icons.Filled.Pets, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pet")
                    }
                }
            }
        }

        if (life.relationships.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "No active connections yet. Use the buttons above to meet someone new.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(life.relationships, key = { it.id }) { person ->
                Surface(
                    onClick = { if (life.isAlive && person.isAlive) selectedPerson = person },
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(person.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${person.role.label} · Age ${person.ageMonths / 12}${if (!person.isAlive) " (Deceased)" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (person.isAlive) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                                )
                            }
                            if (person.isAlive && life.isAlive) {
                                Text("Interact", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        if (person.isAlive) {
                            StatProgressRow("Closeness", person.closeness, EmeraldPrimary)
                        }
                    }
                }
            }
        }
    }

    selectedPerson?.let { person ->
        AlertDialog(
            onDismissRequest = { selectedPerson = null },
            title = { Text("${person.name} (${person.role.label})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onInteract(person.id, "spend_time")
                            selectedPerson = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Spend Quality Time") }

                    OutlinedButton(
                        onClick = {
                            onInteract(person.id, "gift")
                            selectedPerson = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val giftLabel = SimulationEngine.formatMoney(
                            SimulationEngine.localCostFromUsd(250.0, life.country),
                            life.country.currencySymbol
                        )
                        Text("Give Gift ($giftLabel)")
                    }

                    if (person.role == RelationRole.PARTNER) {
                        Button(
                            onClick = {
                                onInteract(person.id, "propose")
                                selectedPerson = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Propose Marriage") }
                    }
                    if (person.role == RelationRole.PARTNER || person.role == RelationRole.SPOUSE) {
                        Button(
                            onClick = {
                                onInteract(person.id, "have_child")
                                selectedPerson = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Have / Adopt a Child") }
                    }
                    if (person.role == RelationRole.PARTNER || person.role == RelationRole.SPOUSE || person.role == RelationRole.FRIEND) {
                        TextButton(
                            onClick = {
                                onInteract(person.id, "break_up")
                                selectedPerson = null
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("End Relationship") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedPerson = null }) { Text("Close") }
            }
        )
    }
}
