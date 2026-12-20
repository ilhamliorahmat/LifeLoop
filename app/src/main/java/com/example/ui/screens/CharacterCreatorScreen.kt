package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.SimulationCatalog
import com.example.domain.engine.SimulationEngine
import com.example.domain.model.*
import com.example.ui.components.AvatarView
import kotlin.random.Random

data class CreatorDraft(
    val gender: Gender,
    val firstName: String,
    val lastName: String,
    val country: CountryProfile,
    val background: BackgroundTier,
    val timeStepMode: TimeStepMode,
    val avatar: AvatarConfig,
    val traits: List<LifeTrait>,
    val raisedAsOrphan: Boolean = false
) {
    companion object {
        fun initial(
            parentLegacy: LifeState? = null,
            inheritedChild: RelationshipPerson? = null,
            seed: Int = Random.nextInt()
        ): CreatorDraft {
            val r = Random(seed)
            val isNextGen = parentLegacy != null
            val initialGender = Gender.entries.random(r)
            return CreatorDraft(
                gender = initialGender,
                firstName = inheritedChild?.name?.substringBefore(" ")
                    ?: if (initialGender == Gender.FEMALE) SimulationCatalog.firstNamesFemale.random(r)
                    else SimulationCatalog.firstNamesMale.random(r),
                lastName = parentLegacy?.lastName ?: SimulationCatalog.lastNames.random(r),
                country = parentLegacy?.country ?: SimulationCatalog.countries.first(),
                background = if (isNextGen) BackgroundTier.AFFLUENT else BackgroundTier.MIDDLE_CLASS,
                timeStepMode = parentLegacy?.timeStepMode ?: TimeStepMode.ANNUM,
                avatar = if (parentLegacy != null) AvatarConfig.inheritFrom(parentLegacy.avatar, r.nextInt())
                else AvatarConfig.random(r.nextInt()),
                traits = LifeTrait.entries.shuffled(r).take(2)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CharacterCreatorScreen(
    draft: CreatorDraft,
    onDraftChange: (CreatorDraft) -> Unit,
    parentLegacy: LifeState? = null,
    inheritedChild: RelationshipPerson? = null,
    canNavigateBack: Boolean = false,
    onBack: () -> Unit = {},
    onCustomizeAvatar: (AvatarConfig) -> Unit = {},
    onStartLife: (
        firstName: String,
        lastName: String,
        gender: Gender,
        country: CountryProfile,
        background: BackgroundTier,
        timeStepMode: TimeStepMode,
        avatar: AvatarConfig,
        traits: List<LifeTrait>,
        raisedAsOrphan: Boolean
    ) -> Unit
) {
    val isNextGen = parentLegacy != null
    val gender = draft.gender
    val firstName = draft.firstName
    val lastName = draft.lastName
    val country = draft.country
    val background = draft.background
    val timeStepMode = draft.timeStepMode
    val avatar = draft.avatar
    val traits = draft.traits

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isNextGen) "Generation ${parentLegacy!!.generation + 1}" else "LifeLoop",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = if (isNextGen) "Continue Your Legacy" else "your life in your screen",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    if (canNavigateBack) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val g = Gender.entries.random()
                            onDraftChange(
                                draft.copy(
                                    gender = g,
                                    firstName = if (inheritedChild == null) {
                                        if (g == Gender.FEMALE) SimulationCatalog.firstNamesFemale.random()
                                        else SimulationCatalog.firstNamesMale.random()
                                    } else draft.firstName,
                                    lastName = if (inheritedChild == null) SimulationCatalog.lastNames.random() else draft.lastName,
                                    country = SimulationCatalog.countries.random(),
                                    avatar = AvatarConfig.random(Random.nextInt()),
                                    traits = LifeTrait.entries.shuffled().take(2)
                                )
                            )
                        },
                        modifier = Modifier.testTag("randomize_character_button")
                    ) {
                        Icon(Icons.Filled.Casino, contentDescription = "Randomize Character")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Avatar Hero Card
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    AvatarView(
                        avatar = avatar,
                        ageYears = inheritedChild?.ageMonths?.div(12) ?: 20,
                        happiness = 85,
                        size = 84.dp,
                        borderColor = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isNextGen) "Inheriting as ${inheritedChild?.name ?: firstName}" else "Custom Character",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${avatar.hairStyle.label} · ${avatar.outfit.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onCustomizeAvatar(avatar) },
                            modifier = Modifier.testTag("open_avatar_studio_button")
                        ) {
                            Icon(Icons.Filled.Face, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Avatar Studio")
                        }
                    }
                }
            }

            // Identity Inputs
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { onDraftChange(draft.copy(firstName = it)) },
                    label = { Text("First Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("first_name_input")
                )
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { onDraftChange(draft.copy(lastName = it)) },
                    label = { Text("Last Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("last_name_input")
                )
            }

            Text("Gender", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Gender.entries.forEach { g ->
                    FilterChip(
                        selected = gender == g,
                        onClick = { onDraftChange(draft.copy(gender = g)) },
                        label = { Text(g.label) }
                    )
                }
            }

            // Time Step Mode Selector (Configurable per life & per generation!)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Time Progression Mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Set the clock pace for this life. Locked once started, and changeable again on your next generation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TimeStepMode.entries.forEach { mode ->
                        val selected = timeStepMode == mode
                        Surface(
                            onClick = { onDraftChange(draft.copy(timeStepMode = mode)) },
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(12.dp),
                            border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("timestep_${mode.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                RadioButton(selected = selected, onClick = { onDraftChange(draft.copy(timeStepMode = mode)) })
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(mode.label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        mode.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Country Picker + Quick FX & Economy Comparison
            Text("Birth Country", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SimulationCatalog.countries.forEach { c ->
                    FilterChip(
                        selected = country.code == c.code,
                        onClick = { onDraftChange(draft.copy(country = c)) },
                        label = { Text("${c.name} (${c.currencySymbol})") }
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                val sampleEntryPay = SimulationEngine.formatMoney(
                    SimulationEngine.localSalaryFromUsd(28_000.0, country),
                    country.currencySymbol
                )
                val sampleCol = SimulationEngine.formatMoney(
                    SimulationEngine.annualCostOfLiving(country),
                    country.currencySymbol
                )
                val usdInLocal = SimulationEngine.formatMoney(
                    SimulationEngine.localFxFromUsd(1.0, country),
                    country.currencySymbol
                )
                val jpyPerUnit = SimulationEngine.toJpy(1.0, country)
                val jpyRateText = if (country.code == "JP") {
                    "Anchor 100% (1 USD = ¥162)"
                } else if (jpyPerUnit >= 1.0) {
                    "1 ${country.currencySymbol} = ¥${jpyPerUnit.toInt()} · 1 USD = $usdInLocal"
                } else {
                    val unitsPerJpy = (100.0 / country.fxPercent).toInt()
                    "¥1 = ${country.currencySymbol}$unitsPerJpy · 1 USD = $usdInLocal"
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        text = "${country.name} Economy (${country.currencySymbol})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = jpyRateText,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Pay ${country.salaryMult}x · Living ${country.colMult}x · Tax ${(country.taxRate * 100).toInt()}% · Health ${country.healthcareRating}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Entry Job ~$sampleEntryPay/yr · Living ~$sampleCol/yr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (!isNextGen) {
                Text("Family Background", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BackgroundTier.entries.forEach { tier ->
                        val localStart = SimulationEngine.formatMoney(
                            SimulationEngine.localFxFromUsd(tier.startingCash, country),
                            country.currencySymbol
                        )
                        FilterChip(
                            selected = background == tier,
                            onClick = { onDraftChange(draft.copy(background = tier)) },
                            label = { Text("${tier.label} ($localStart)") }
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (draft.raisedAsOrphan) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Raised as Orphan", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Start in mandatory orphanage care until age 16 (optional stay until 22). No parent school pick or backing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = draft.raisedAsOrphan,
                            onCheckedChange = { onDraftChange(draft.copy(raisedAsOrphan = it)) },
                            modifier = Modifier.testTag("raised_as_orphan_switch")
                        )
                    }
                }
            }

            // Traits
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Starting Traits (Pick 2)", style = MaterialTheme.typography.titleSmall)
                TextButton(
                    onClick = { onDraftChange(draft.copy(traits = LifeTrait.entries.shuffled().take(2))) }
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reroll")
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LifeTrait.entries.forEach { trait ->
                    val selected = traits.contains(trait)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val updated = if (selected && traits.size > 1) {
                                traits - trait
                            } else if (!selected) {
                                (traits + trait).takeLast(2)
                            } else traits
                            onDraftChange(draft.copy(traits = updated))
                        },
                        label = { Text(trait.label) }
                    )
                }
            }
            traits.forEach { t ->
                Text(
                    text = "${t.label}: ${t.summary}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = {
                    onStartLife(
                        firstName.trim(),
                        lastName.trim(),
                        gender,
                        country,
                        background,
                        timeStepMode,
                        avatar,
                        traits,
                        if (isNextGen) false else draft.raisedAsOrphan
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("start_life_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isNextGen) "Begin Generation ${parentLegacy!!.generation + 1}" else "Start New Life",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
