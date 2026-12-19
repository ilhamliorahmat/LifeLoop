package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.SimulationCatalog
import com.example.domain.engine.SimulationEngine
import com.example.domain.model.*

internal data class OwnedAssetGroup(
    val key: String,
    val name: String,
    val category: AssetCategory,
    val items: List<AssetItem>
) {
    val count: Int get() = items.size
    val totalValue: Double get() = items.sumOf { it.value }
}

internal fun groupOwnedAssets(assets: List<AssetItem>): List<OwnedAssetGroup> {
    if (assets.isEmpty()) return emptyList()
    return assets
        .groupBy { "${it.category.name}|${it.name}" }
        .map { (key, list) ->
            val first = list.first()
            OwnedAssetGroup(
                key = key,
                name = first.name,
                category = first.category,
                items = list.sortedByDescending { it.value }
            )
        }
        .sortedByDescending { it.totalValue }
}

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
    var assetsSubTab by remember { mutableIntStateOf(0) } // 0 = Buy Assets, 1 = Owned Assets
    var selectedGroupKey by remember { mutableStateOf<String?>(null) }
    var showMajorPicker by remember { mutableStateOf(false) }

    LaunchedEffect(initialSection) {
        sectionTab = initialSection
    }

    val ownedGroups = remember(life.assets) { groupOwnedAssets(life.assets) }
    val activeDialogGroup = remember(ownedGroups, selectedGroupKey) {
        selectedGroupKey?.let { key -> ownedGroups.firstOrNull { it.key == key } }
    }

    LaunchedEffect(activeDialogGroup) {
        if (selectedGroupKey != null && activeDialogGroup == null) {
            selectedGroupKey = null
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = sectionTab) {
            Tab(selected = sectionTab == 0, onClick = { sectionTab = 0 }, text = { Text("Career & Edu") })
            Tab(selected = sectionTab == 1, onClick = { sectionTab = 1 }, text = { Text("Assets & Market") })
        }

        if (sectionTab == 0) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 30.dp),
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
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text("Performance: ${job.performance}% · Tenure: ${job.monthsInRole} mo", style = MaterialTheme.typography.labelSmall)
                                OutlinedButton(onClick = onQuitJob, modifier = Modifier.testTag("quit_job_button")) {
                                    Text("Resign Position")
                                }
                            } else {
                                Text("Currently Unemployed", style = MaterialTheme.typography.titleMedium)
                                Text("Choose an open role below to start earning.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                item {
                    Text("Job Market", style = MaterialTheme.typography.titleMedium)
                }

                items(SimulationCatalog.careerTemplates, key = { it.id }) { role ->
                    val qualified = allCareersUnlocked ||
                        (life.education.rank >= role.minEducation.rank &&
                            life.stats.smarts >= role.minSmarts &&
                            life.stats.charisma >= role.minCharisma)
                    val localizedSalary = SimulationEngine.localSalaryFromUsd(role.salaryAnnual, life.country)
                    Surface(
                        onClick = { if (life.isAlive && life.ageYears >= 16) onApplyJob(role) },
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (qualified) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().testTag("apply_career_${role.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(role.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${role.field} · Requires ${role.minEducation.label}, Smarts ${role.minSmarts}+, Charisma ${role.minCharisma}+",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    SimulationEngine.formatMoney(localizedSalary, life.country.currencySymbol),
                                    style = MaterialTheme.typography.titleSmall,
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
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                // Compact Net Worth Summary
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(14.dp)) {
                        Text("Net Worth Summary", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            SimulationEngine.formatMoney(life.netWorth, life.country.currencySymbol),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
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

                // Clear separation between buying new assets and inspecting owned asset groups
                TabRow(selectedTabIndex = assetsSubTab) {
                    Tab(
                        selected = assetsSubTab == 0,
                        onClick = { assetsSubTab = 0 },
                        text = { Text("Buy Assets") },
                        modifier = Modifier.testTag("assets_tab_buy")
                    )
                    Tab(
                        selected = assetsSubTab == 1,
                        onClick = { assetsSubTab = 1 },
                        text = { Text("Owned (${life.assets.size})") },
                        modifier = Modifier.testTag("assets_tab_owned")
                    )
                }

                if (assetsSubTab == 0) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 30.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(SimulationCatalog.marketAssets, key = { it.id }) { item ->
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
                                        enabled = canAfford,
                                        modifier = Modifier.testTag("buy_asset_${item.id}")
                                    ) {
                                        Text(SimulationEngine.formatMoney(localizedPrice, life.country.currencySymbol))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (ownedGroups.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize().padding(24.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Inventory2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text("No assets owned yet", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Switch to Buy Assets to acquire vehicles, property, or investments.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 30.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(ownedGroups, key = { it.key }) { group ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedGroupKey = group.key }
                                        .testTag("owned_asset_group_${group.name.lowercase().replace(" ", "_")}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 64.dp)
                                            .padding(horizontal = 14.dp, vertical = 12.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = group.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Surface(
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = "x${group.count}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${group.category.label} · Total ${SimulationEngine.formatMoney(group.totalValue, life.country.currencySymbol)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Filled.ChevronRight,
                                            contentDescription = "Inspect ${group.name}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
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

    if (activeDialogGroup != null) {
        AlertDialog(
            onDismissRequest = { selectedGroupKey = null },
            title = {
                Column {
                    Text("${activeDialogGroup.name} (x${activeDialogGroup.count})")
                    Text(
                        text = "Total: ${SimulationEngine.formatMoney(activeDialogGroup.totalValue, life.country.currencySymbol)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    activeDialogGroup.items.forEachIndexed { idx, owned ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "#${idx + 1} · ${SimulationEngine.formatMoney(owned.value, life.country.currencySymbol)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Condition ${owned.condition}% · Est. ${(owned.annualYieldRate * 100).toInt()}%/yr",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = { onSellAsset(owned.id) },
                                    modifier = Modifier.testTag("sell_asset_${owned.id}")
                                ) {
                                    Text("Sell")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { selectedGroupKey = null },
                    modifier = Modifier.testTag("close_asset_group_dialog")
                ) {
                    Text("Close")
                }
            }
        )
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
