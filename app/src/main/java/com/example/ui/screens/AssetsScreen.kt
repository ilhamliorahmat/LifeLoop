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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.outlined.Lock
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
import com.example.domain.model.AssetCategory
import com.example.domain.model.AssetItem
import com.example.domain.model.LifeState
import com.example.domain.model.MemoryKeepsake
import com.example.domain.model.MemoryKeepsakeCatalog
import com.example.domain.model.WalletState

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
fun AssetsScreen(
    life: LifeState,
    wallet: WalletState,
    onBuyAsset: (AssetItem) -> Unit,
    onSellAsset: (String) -> Unit,
    onActivateKeepsake: (String, String?) -> Unit,
    onDeactivateKeepsake: (String) -> Unit
) {
    var assetsSubTab by remember { mutableIntStateOf(0) } // 0 = Buy Assets, 1 = Owned Assets
    var selectedGroupKey by remember { mutableStateOf<String?>(null) }
    var pendingReplaceKeepsake by remember { mutableStateOf<MemoryKeepsake?>(null) }

    val ownedGroups = remember(life.assets) { groupOwnedAssets(life.assets) }
    val unlockedKeepsakes = remember(wallet.unlockedKeepsakes) {
        MemoryKeepsakeCatalog.all.filter { wallet.unlockedKeepsakes.contains(it.id) }
    }
    val lockedKeepsakes = remember(wallet.unlockedKeepsakes) {
        MemoryKeepsakeCatalog.all.filterNot { wallet.unlockedKeepsakes.contains(it.id) }
    }
    val activeKeepsakeObjects = remember(wallet.activeKeepsakes) {
        wallet.activeKeepsakes.mapNotNull { MemoryKeepsakeCatalog.byId(it) }
    }
    val activeDialogGroup = remember(ownedGroups, selectedGroupKey) {
        selectedGroupKey?.let { key -> ownedGroups.firstOrNull { it.key == key } }
    }

    LaunchedEffect(activeDialogGroup) {
        if (selectedGroupKey != null && activeDialogGroup == null) {
            selectedGroupKey = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("assets_screen")
    ) {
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
                text = { Text("Owned (${life.assets.size + unlockedKeepsakes.size})") },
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
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 30.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "memories_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Memories",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Active ${wallet.activeKeepsakes.size}/${MemoryKeepsakeCatalog.MAX_ACTIVE_SLOTS} · ${unlockedKeepsakes.size}/${MemoryKeepsakeCatalog.all.size} Earned",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                item(key = "memories_hint") {
                    Text(
                        text = "Unsellable childhood and teenage keepsakes saved to your global Collectibles. Inherited with 0% tax. Max 3 active across all 14 memories.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (unlockedKeepsakes.isEmpty()) {
                    item(key = "memories_empty_banner") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No memories earned yet. Complete a childhood (Ages 0 to 12) or teenage (Ages 13 to 17) story to unlock a keepsake.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                items(unlockedKeepsakes, key = { "mem_unlocked_${it.id}" }) { keepsake ->
                    val isActive = wallet.activeKeepsakes.contains(keepsake.id)
                    Surface(
                        color = if (isActive) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_card_${keepsake.id}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = if (isActive) Icons.Filled.CheckCircle else Icons.Filled.AutoAwesome,
                                    contentDescription = if (isActive) "Active memory" else "Inactive memory",
                                    tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = keepsake.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${keepsake.era.label} · ${keepsake.storyTitle} · 0% Tax · Unsellable",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isActive) {
                                    OutlinedButton(
                                        onClick = { onDeactivateKeepsake(keepsake.id) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("memory_toggle_${keepsake.id}")
                                    ) {
                                        Text("Active")
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            if (wallet.activeKeepsakes.size < MemoryKeepsakeCatalog.MAX_ACTIVE_SLOTS) {
                                                onActivateKeepsake(keepsake.id, null)
                                            } else {
                                                pendingReplaceKeepsake = keepsake
                                            }
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("memory_toggle_${keepsake.id}")
                                    ) {
                                        Text("Activate")
                                    }
                                }
                            }
                            Text(
                                text = keepsake.effectSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                items(lockedKeepsakes, key = { "mem_locked_${it.id}" }) { keepsake ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_locked_${keepsake.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "Locked memory",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = keepsake.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${keepsake.era.label} · From ${keepsake.storyTitle} (${keepsake.era.ageRangeLabel})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item(key = "portfolio_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Portfolio Assets (${life.assets.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (ownedGroups.isEmpty()) {
                    item(key = "portfolio_empty") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No physical or financial assets owned yet. Switch to Buy Assets to acquire vehicles, property, or investments.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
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

    val toActivate = pendingReplaceKeepsake
    if (toActivate != null) {
        AlertDialog(
            onDismissRequest = { pendingReplaceKeepsake = null },
            title = { Text("Active Slots Full (3/3)") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Choose which active memory to deactivate before activating ${toActivate.name}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    activeKeepsakeObjects.forEach { currentActive ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onActivateKeepsake(toActivate.id, currentActive.id)
                                    pendingReplaceKeepsake = null
                                }
                                .testTag("replace_memory_${currentActive.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "Deactivate ${currentActive.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = currentActive.effectSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { pendingReplaceKeepsake = null },
                    modifier = Modifier.testTag("cancel_replace_memory")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
