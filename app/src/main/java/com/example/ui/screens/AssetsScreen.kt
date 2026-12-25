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
import com.example.ui.components.AutoSizeText
import com.example.domain.model.AdvisorStrategy
import com.example.domain.model.AdvisorTier
import com.example.domain.model.AssetCategory
import com.example.domain.model.AssetItem
import com.example.domain.model.LifeState
import com.example.domain.model.MarketInstrument
import com.example.domain.model.MarketOrderType
import com.example.domain.model.MemoryKeepsake
import com.example.domain.model.MemoryKeepsakeCatalog
import com.example.domain.model.WalletState
import com.example.ui.components.TickerDetailDialog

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
    onDeactivateKeepsake: (String) -> Unit,
    onRequestCustodial: () -> Unit = {},
    onBuyMarket: (String, Double) -> Unit = { _, _ -> },
    onSellMarket: (String, Double) -> Unit = { _, _ -> },
    onPlaceOrder: (String, MarketOrderType, Double, Double, Boolean) -> Unit = { _, _, _, _, _ -> },
    onCancelOrder: (String) -> Unit = {},
    onSetDca: (String, Double) -> Unit = { _, _ -> },
    onRemoveDca: (String) -> Unit = {},
    onToggleWatchlist: (String) -> Unit = {},
    onToggleDrip: (String) -> Unit = {},
    onHireAdvisor: (AdvisorTier) -> Unit = {},
    onFireAdvisor: () -> Unit = {},
    onUpdateAdvisor: (AdvisorStrategy, Boolean) -> Unit = { _, _ -> },
    onAskMarketOpinion: (String) -> Unit = {}
) {
    var assetsSubTab by remember { mutableIntStateOf(0) } // 0=Market, 1=Portfolio, 2=Property, 3=Memories
    var selectedGroupKey by remember { mutableStateOf<String?>(null) }
    var selectedInstrumentId by remember { mutableStateOf<String?>(null) }
    var pendingReplaceKeepsake by remember { mutableStateOf<MemoryKeepsake?>(null) }

    val physicalMarketCatalog = remember {
        SimulationCatalog.marketAssets.filterNot { it.category == AssetCategory.INVESTMENT }
    }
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
    val activeInstrument = remember(life.market.instruments, selectedInstrumentId) {
        selectedInstrumentId?.let { id -> life.market.instrumentById(id) }
    }

    LaunchedEffect(activeDialogGroup) {
        if (selectedGroupKey != null && activeDialogGroup == null) selectedGroupKey = null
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
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(12.dp)) {
                Text("Net Worth Summary", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AutoSizeText(
                    text = SimulationEngine.formatMoney(life.netWorth, life.country.currencySymbol),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                AutoSizeText(
                    text = SimulationEngine.formatQuickComparison(life.netWorth, life.country),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                AutoSizeText(
                    text = "Cash: ${SimulationEngine.formatMoney(life.money, life.country.currencySymbol)} · Market: ${SimulationEngine.formatMoney(life.marketPortfolioValueLocal, life.country.currencySymbol)} · Property: ${SimulationEngine.formatMoney(life.assets.sumOf { it.value }, life.country.currencySymbol)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        ScrollableTabRow(selectedTabIndex = assetsSubTab, edgePadding = 8.dp) {
            Tab(selected = assetsSubTab == 0, onClick = { assetsSubTab = 0 }, text = { Text("Market") }, modifier = Modifier.testTag("assets_tab_market"))
            Tab(selected = assetsSubTab == 1, onClick = { assetsSubTab = 1 }, text = { Text("Portfolio (${life.market.positions.size})") }, modifier = Modifier.testTag("assets_tab_portfolio"))
            Tab(selected = assetsSubTab == 2, onClick = { assetsSubTab = 2 }, text = { Text("Property (${life.assets.size})") }, modifier = Modifier.testTag("assets_tab_property"))
            Tab(selected = assetsSubTab == 3, onClick = { assetsSubTab = 3 }, text = { Text("Memories (${unlockedKeepsakes.size})") }, modifier = Modifier.testTag("assets_tab_memories"))
        }

        when (assetsSubTab) {
            0 -> MarketTabContent(
                life = life,
                onSelectInstrument = { selectedInstrumentId = it.id },
                onRequestCustodial = onRequestCustodial
            )
            1 -> PortfolioTabContent(
                life = life,
                onSelectInstrument = { selectedInstrumentId = it.id },
                onCancelOrder = onCancelOrder,
                onRemoveDca = onRemoveDca,
                onHireAdvisor = onHireAdvisor,
                onFireAdvisor = onFireAdvisor,
                onUpdateAdvisor = onUpdateAdvisor
            )
            2 -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 30.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "prop_buy_header") {
                    Text("Buy Vehicles & Real Estate", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(physicalMarketCatalog, key = { it.id }) { item ->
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
                                Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${item.category.label} · ${SimulationEngine.formatMoney(localizedPrice, life.country.currencySymbol)} · Est. ${(item.annualYieldRate * 100).toInt()}%/yr",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { onBuyAsset(item) },
                                enabled = canAfford,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("buy_asset_${item.id}")
                            ) {
                                Text("Buy")
                            }
                        }
                    }
                }
                item(key = "prop_owned_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                    ) {
                        Icon(Icons.Filled.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Text("Owned Property (${life.assets.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
                if (ownedGroups.isEmpty()) {
                    item(key = "prop_owned_empty") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "No physical assets owned yet. Acquire vehicles or real estate above.",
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
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 64.dp).padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(group.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                "x${group.count}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        "${group.category.label} · Total ${SimulationEngine.formatMoney(group.totalValue, life.country.currencySymbol)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Icon(Icons.Filled.ChevronRight, contentDescription = "Inspect ${group.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            3 -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 30.dp),
                modifier = Modifier.fillMaxSize().testTag("assets_memories_list")
            ) {
                item(key = "memories_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text("Memories", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Active ${wallet.activeKeepsakes.size}/${MemoryKeepsakeCatalog.MAX_ACTIVE_SLOTS} · ${unlockedKeepsakes.size}/${MemoryKeepsakeCatalog.all.size} Earned",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                item(key = "memories_hint") {
                    Text(
                        "Unsellable childhood and teenage keepsakes saved to your global Collectibles. Inherited with 0% tax. Max 3 active across all 14 memories.",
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
                                "No memories earned yet. Complete a childhood (Ages 0 to 12) or teenage (Ages 13 to 17) story to unlock a keepsake.",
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
                        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().testTag("memory_card_${keepsake.id}")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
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
                                    Text(keepsake.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("${keepsake.era.label} · ${keepsake.storyTitle} · 0% Tax · Unsellable", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (isActive) {
                                    OutlinedButton(onClick = { onDeactivateKeepsake(keepsake.id) }, modifier = Modifier.heightIn(min = 48.dp).testTag("memory_toggle_${keepsake.id}")) {
                                        Text("Active")
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            if (wallet.activeKeepsakes.size < MemoryKeepsakeCatalog.MAX_ACTIVE_SLOTS) onActivateKeepsake(keepsake.id, null)
                                            else pendingReplaceKeepsake = keepsake
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("memory_toggle_${keepsake.id}")
                                    ) { Text("Activate") }
                                }
                            }
                            Text(keepsake.effectSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                items(lockedKeepsakes, key = { "mem_locked_${it.id}" }) { keepsake ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("memory_locked_${keepsake.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = "Locked memory", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(keepsake.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                                Text("${keepsake.era.label} · From ${keepsake.storyTitle} (${keepsake.era.ageRangeLabel})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (activeInstrument != null) {
        TickerDetailDialog(
            life = life,
            instrument = activeInstrument,
            onDismiss = { selectedInstrumentId = null },
            onBuy = onBuyMarket,
            onSell = onSellMarket,
            onPlaceOrder = onPlaceOrder,
            onSetDca = onSetDca,
            onToggleWatchlist = onToggleWatchlist,
            onToggleDrip = onToggleDrip,
            onAskOpinion = onAskMarketOpinion,
            activeKeepsakes = wallet.activeKeepsakes.toSet()
        )
    }

    if (activeDialogGroup != null) {
        AlertDialog(
            onDismissRequest = { selectedGroupKey = null },
            title = {
                Column {
                    Text("${activeDialogGroup.name} (x${activeDialogGroup.count})")
                    Text(
                        "Total: ${SimulationEngine.formatMoney(activeDialogGroup.totalValue, life.country.currencySymbol)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState())
                ) {
                    activeDialogGroup.items.forEachIndexed { idx, owned ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("#${idx + 1} · ${SimulationEngine.formatMoney(owned.value, life.country.currencySymbol)}", style = MaterialTheme.typography.titleSmall)
                                    Text("Condition ${owned.condition}% · Est. ${(owned.annualYieldRate * 100).toInt()}%/yr", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { onSellAsset(owned.id) }, modifier = Modifier.heightIn(min = 48.dp).testTag("sell_asset_${owned.id}")) {
                                    Text("Sell")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedGroupKey = null }, modifier = Modifier.heightIn(min = 48.dp).testTag("close_asset_group_dialog")) {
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Choose which active memory to deactivate before activating ${toActivate.name}.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            Column(modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text("Deactivate ${currentActive.name}", style = MaterialTheme.typography.titleSmall)
                                Text(currentActive.effectSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingReplaceKeepsake = null }, modifier = Modifier.heightIn(min = 48.dp).testTag("cancel_replace_memory")) {
                    Text("Cancel")
                }
            }
        )
    }
}
