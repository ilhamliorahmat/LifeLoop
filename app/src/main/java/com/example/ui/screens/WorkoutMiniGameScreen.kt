package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.MiniGameEngine
import com.example.domain.model.LifeTrait

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutMiniGameScreen(
    traits: List<LifeTrait>,
    onComplete: (healthGain: Int, strengthGain: Int, looksGain: Int) -> Unit,
    onBack: () -> Unit
) {
    val hasAthlete = traits.contains(LifeTrait.ATHLETE)
    var stamina by remember { mutableIntStateOf(100) }
    var repsDone by remember { mutableIntStateOf(0) }
    var totalHealth by remember { mutableIntStateOf(0) }
    var totalStrength by remember { mutableIntStateOf(0) }
    var totalLooks by remember { mutableIntStateOf(0) }
    var feedbackText by remember { mutableStateOf("Tap LIFT when the bar crosses the center green zone.") }
    var finished by remember { mutableStateOf(false) }

    val transition = rememberInfiniteTransition(label = "workout_bar")
    val cursor by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "workout_cursor"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gym Workout") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Stamina: $stamina%", style = MaterialTheme.typography.titleMedium)
                        Text("Reps: $repsDone / 5", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    LinearProgressIndicator(
                        progress = { stamina / 100f },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Text(feedbackText, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Session Gains: +$totalHealth Health · +$totalStrength Strength · +$totalLooks Looks",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Timing Meter
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                // Sweet Spot Center
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.18f)
                        .fillMaxHeight()
                        .align(Alignment.Center)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                )
                // Moving Cursor
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val xOffset = (maxWidth - 10.dp) * cursor
                    Box(
                        modifier = Modifier
                            .offset(x = xOffset)
                            .width(10.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(4.dp))
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (!finished) {
                Button(
                    onClick = {
                        val res = MiniGameEngine.evaluateWorkoutHit(cursor, hasAthlete)
                        repsDone += 1
                        stamina = (stamina - res.staminaCost).coerceAtLeast(0)
                        totalHealth += res.healthGain
                        totalStrength += res.strengthGain
                        totalLooks += res.looksGain
                        feedbackText = "${res.quality}: ${if (res.healthGain >= 0) "+" else ""}${res.healthGain} Health, +${res.strengthGain} Strength"
                        if (repsDone >= 5 || stamina <= 0) {
                            finished = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("workout_lift_button")
                ) {
                    Icon(Icons.Filled.FitnessCenter, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("LIFT REP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = {
                        onComplete(totalHealth, totalStrength, totalLooks)
                        onBack()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("workout_finish_button")
                ) {
                    Text("Bank Workout Gains", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
