package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.engine.SimulationCatalog
import com.example.domain.engine.SimulationEngine
import com.example.domain.model.CareerInfo
import com.example.domain.model.EducationLevel
import com.example.domain.model.LifeState

@Composable
fun OccupationScreen(
    life: LifeState,
    allCareersUnlocked: Boolean,
    onApplyJob: (CareerInfo) -> Unit,
    onQuitJob: () -> Unit,
    onEnrollUniversity: (String, Boolean) -> Unit
) {
    var showMajorPicker by remember { mutableStateOf(false) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 30.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("occupation_screen")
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
                        Text(
                            text = "Major: ${life.universityMajor}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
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
                        Text(
                            "Choose an open role below to start earning.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
