package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.*
import com.example.ui.components.AvatarView
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AvatarStudioScreen(
    initialAvatar: AvatarConfig,
    ageYears: Int = 22,
    onBack: () -> Unit,
    onSave: (AvatarConfig) -> Unit
) {
    var config by remember(initialAvatar) { mutableStateOf(initialAvatar) }
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Face", "Hair", "Eyes", "Style")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Avatar Studio") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { config = AvatarConfig.random(Random.nextInt()) },
                        modifier = Modifier.testTag("avatar_randomize_button")
                    ) {
                        Icon(Icons.Filled.Casino, contentDescription = "Randomize Avatar")
                    }
                    IconButton(
                        onClick = { onSave(config) },
                        modifier = Modifier.testTag("avatar_save_button")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = "Save Avatar", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp)
            ) {
                AvatarView(
                    avatar = config,
                    ageYears = ageYears,
                    happiness = 85,
                    size = 136.dp,
                    borderColor = MaterialTheme.colorScheme.primary
                )
            }

            TabRow(selectedTabIndex = activeTab) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        text = { Text(label) }
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        Text("Skin Tone", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SkinTone.entries.forEach { tone ->
                                val selected = config.skinTone == tone
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color(tone.hex))
                                        .clickable { config = config.copy(skinTone = tone) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Filled.Check, contentDescription = tone.label, tint = Color.Black)
                                    }
                                }
                            }
                        }

                        Text("Face Shape", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FaceShape.entries.forEach { shape ->
                                FilterChip(
                                    selected = config.faceShape == shape,
                                    onClick = { config = config.copy(faceShape = shape) },
                                    label = { Text(shape.label) }
                                )
                            }
                        }

                        Text("Facial Hair", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FacialHair.entries.forEach { fh ->
                                FilterChip(
                                    selected = config.facialHair == fh,
                                    onClick = { config = config.copy(facialHair = fh) },
                                    label = { Text(fh.label) }
                                )
                            }
                        }
                    }

                    1 -> {
                        Text("Hairstyle", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HairStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = config.hairStyle == style,
                                    onClick = { config = config.copy(hairStyle = style) },
                                    label = { Text(style.label) }
                                )
                            }
                        }
                        Text("Hair Color", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HairColor.entries.forEach { hc ->
                                FilterChip(
                                    selected = config.hairColor == hc,
                                    onClick = { config = config.copy(hairColor = hc) },
                                    label = { Text(hc.label) }
                                )
                            }
                        }
                    }

                    2 -> {
                        Text("Eye Shape", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EyeStyle.entries.forEach { es ->
                                FilterChip(
                                    selected = config.eyeStyle == es,
                                    onClick = { config = config.copy(eyeStyle = es) },
                                    label = { Text(es.label) }
                                )
                            }
                        }
                        Text("Eye Color", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EyeColor.entries.forEach { ec ->
                                FilterChip(
                                    selected = config.eyeColor == ec,
                                    onClick = { config = config.copy(eyeColor = ec) },
                                    label = { Text(ec.label) }
                                )
                            }
                        }
                        Text("Eyewear", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Eyewear.entries.forEach { ew ->
                                FilterChip(
                                    selected = config.eyewear == ew,
                                    onClick = { config = config.copy(eyewear = ew) },
                                    label = { Text(ew.label) }
                                )
                            }
                        }
                    }

                    3 -> {
                        Text("Outfit", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutfitStyle.entries.forEach { o ->
                                FilterChip(
                                    selected = config.outfit == o,
                                    onClick = { config = config.copy(outfit = o) },
                                    label = { Text(o.label) }
                                )
                            }
                        }
                        Text("Accessories", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AccessoryStyle.entries.forEach { acc ->
                                FilterChip(
                                    selected = config.accessory == acc,
                                    onClick = { config = config.copy(accessory = acc) },
                                    label = { Text(acc.label) }
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Button(
                    onClick = { onSave(config) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .height(50.dp)
                        .testTag("apply_avatar_button")
                ) {
                    Text("Apply Avatar")
                }
            }
        }
    }
}
