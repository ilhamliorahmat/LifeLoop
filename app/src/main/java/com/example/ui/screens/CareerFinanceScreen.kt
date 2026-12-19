package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.engine.SimulationCatalog
import com.example.domain.engine.SimulationEngine
import com.example.domain.model.*

@Composable
fun CareerFinanceScreen(
    life: LifeState,
    allCareersUnlocked: Boolean,
    initialSection: Int = 0,
    onApplyJob: (CareerInfo) -> Unit,
    onQuitJob: () -> Unit,
    onEnrollUniversity: (String, Boolean) -> Unit,
    onBuyAsset: (AssetItem) -> Unit,
    onSellAsset: (String) -> Unit
) {
    var sectionTab by remember { mutableIntStateOf(initialSection) }
    var showMajorPicker by remember { mutableStateOf(false) }

    LaunchedEffect(initialSection) {
        sectionTab = initialSection
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = sectionTab) {
            Tab(selected = sectionTab == 0, onClick = { sectionTab = 0 }, text = { Text("Career & Edu") })
            Tab(selected = sectionTab == 1, onClick = { sectionTab = 1 }, text = { Text("Assets & Market") })
        }

        if (sectionTab == 0) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(16.dp)) {
                            Text("Education: ${life.education.label}", style = MaterialTheme.typography.titleMedium)
                            if (life.universityMajor != null) {
                                Text("Major: ${life.universityMajor}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                            if (life.ageYears >= 18 && life.isAlive && life.education.rank < EducationLevel.GRAD_SCHOOL.rank) {
                                val isGrad = life.education == EducationLevel.UNIVERSITY
                                OutlinedButton(
                                    onClick = { showMajorPicker = true },
                                    modifier = Modifier.testTag("enroll_university_button")
                                ) {
                                    Icon(Icons.Filled.School, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isGrad) "Apply to Grad School" else "Apply to University")
                                }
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
                            val job = life.currentCareer
                            if (job != null) {
                                Text(job.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    "${job.field} (Tier ${job.tier}) · ${SimulationEngine.formatMoney(job.salaryAnnual, life.country.currencySymbol)}/yr",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text("Performance: ${job.performance}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedButton(
                                    onClick = onQuitJob,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.testTag("quit_job_button")
                                ) {
                                    Text("Resign Position")
                                }
                            } else {
                                Text("Currently Unemployed", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (life.ageYears < 18) "Full-time careers unlock at age 18." else "Browse open roles below to start climbing a career ladder.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (life.ageYears >= 18 && life.isAlive) {
                    item {
                        Text("Open Positions", style = MaterialTheme.typography.titleMedium)
                    }
                    items(SimulationCatalog.careerTemplates.filter { it.tier <= 2 || allCareersUnlocked }) { role ->
                        val qualified = allCareersUnlocked || (life.education.rank >= role.minEducation.rank && life.stats.smarts >= role.minSmarts && life.stats.charisma >= role.minCharisma)
                        val localizedSalary = SimulationEngine.localSalaryFromUsd(role.salaryAnnual, life.country)
                        Surface(
                            onClick = { onApplyJob(role) },
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(14.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(role.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${role.field} · Req: ${role.minEducation.label}, Smarts ${role.minSmarts}+",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        SimulationEngine.formatMoney(localizedSalary, life.country.currencySymbol),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        if (qualified) "Eligible" else "Locked",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (qualified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(16.dp)) {
                            Text("Net Worth Summary", style = MaterialTheme.typography.titleMedium)
                            Text(
                                SimulationEngine.formatMoney(life.netWorth, life.country.currencySymbol),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                SimulationEngine.formatQuickComparison(life.netWorth, life.country),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                "Liquid Cash: ${SimulationEngine.formatMoney(life.money, life.country.currencySymbol)} · Portfolio: ${SimulationEngine.formatMoney(life.totalAssetValue, life.country.currencySymbol)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (life.assets.isNotEmpty()) {
                    item { Text("Owned Assets", style = MaterialTheme.typography.titleMedium) }
                    items(life.assets, key = { it.id }) { owned ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(14.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(owned.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${owned.category.label} · ${SimulationEngine.formatMoney(owned.value, life.country.currencySymbol)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                TextButton(onClick = { onSellAsset(owned.id) }) {
                                    Text("Sell")
                                }
                            }
                        }
                    }
                }

                item { Text("Marketplace", style = MaterialTheme.typography.titleMedium) }
                items(SimulationCatalog.marketAssets) { item ->
                    val localizedPrice = SimulationEngine.localAssetValue(item, life.country)
                    val canAfford = life.isAlive && life.money >= localizedPrice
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
                                Text(item.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${item.category.label} · Est. ${(item.annualYieldRate * 100).toInt()}%/yr",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { onBuyAsset(item) },
                                enabled = canAfford
                            ) {
                                Text(SimulationEngine.formatMoney(localizedPrice, life.country.currencySymbol))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMajorPicker) {
        val isGrad = life.education == EducationLevel.UNIVERSITY
        AlertDialog(
            onDismissRequest = { showMajorPicker = false },
            title = { Text(if (isGrad) "Select Graduate Program" else "Select University Major") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SimulationCatalog.universityMajors.forEach { major ->
                        OutlinedButton(
                            onClick = {
                                showMajorPicker = false
                                onEnrollUniversity(major, isGrad)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(major)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMajorPicker = false }) { Text("Cancel") }
            }
        )
    }
}
