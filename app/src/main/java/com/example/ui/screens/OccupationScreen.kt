package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HomeWork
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
import com.example.domain.model.EnrollmentFunding
import com.example.domain.model.LifeState
import com.example.domain.model.WalletState
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.components.AutoSizeText
import com.example.ui.components.HigherEdCampusDialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OccupationScreen(
    life: LifeState,
    wallet: WalletState,
    allCareersUnlocked: Boolean,
    onApplyJob: (CareerInfo) -> Unit,
    onQuitJob: () -> Unit,
    onEnrollHigherEd: (campusId: String, major: String, gradSchool: Boolean, funding: EnrollmentFunding) -> Unit,
    onStudyHarder: () -> Unit,
    onDropOut: () -> Unit,
    onLeaveOrphanage: () -> Unit,
    onPayOffLoan: () -> Unit
) {
    var showCollegeDialog by remember { mutableStateOf(false) }
    var showDropOutConfirm by remember { mutableStateOf(false) }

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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                    val isPreCollegeActive = life.education == EducationLevel.ELEMENTARY ||
                        life.education == EducationLevel.MIDDLE_SCHOOL ||
                        (life.education == EducationLevel.HIGH_SCHOOL && life.ageYears < 18 && life.droppedOutFromStage == null)
                    val isHigherEdActive = life.enrolledProgramLevel != null
                    val canDropOut = life.isAlive && life.pendingSchoolStage == null && (
                        isHigherEdActive ||
                            (life.education == EducationLevel.HIGH_SCHOOL && life.ageYears >= 16 && life.droppedOutFromStage == null)
                        )
                    val canApplyCollege = life.ageYears >= 18 && life.isAlive && !isHigherEdActive &&
                        life.pendingSchoolStage == null && life.education.rank < EducationLevel.GRAD_SCHOOL.rank

                    Text("Education: ${life.education.label}", style = MaterialTheme.typography.titleMedium)
                    if (life.currentSchoolName != null) {
                        Text(
                            text = if (isHigherEdActive) {
                                "Enrolled: ${life.currentSchoolName} (${life.enrolledMajor ?: "General"}, ${life.enrolledMonthsRemaining} mo left)"
                            } else {
                                "Campus: ${life.currentSchoolName}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (isPreCollegeActive || isHigherEdActive) {
                        Text(
                            text = "Current GPA: ${life.gpa}/100",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (life.completedDegrees.isNotEmpty()) {
                        Text(
                            text = "Degrees: ${life.completedDegrees.joinToString(" · ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (life.universityMajor != null) {
                        Text(
                            text = "Major: ${life.universityMajor}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (life.inOrphanage) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Icon(Icons.Filled.HomeWork, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (life.orphanageOptionalCare) "Orphanage Optional Care (cap age 22)" else "Orphanage Mandatory Care (cap age 16)",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Text(
                                        text = "Pre-college school is assigned automatically. College uses Scholarship, Self-Pay, or Student Loan.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (life.orphanageOptionalCare && life.ageYears >= 16) {
                                    TextButton(
                                        onClick = onLeaveOrphanage,
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("leave_orphanage_button")
                                    ) {
                                        Text("Leave")
                                    }
                                }
                            }
                        }
                    }

                    if (life.studentLoanBalance > 0.0) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    AutoSizeText(
                                        text = "Student Loan: ${SimulationEngine.formatMoney(life.studentLoanBalance, life.country.currencySymbol)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = "4% APR · 10% net salary auto-pay after graduation",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = onPayOffLoan,
                                    enabled = life.isAlive && life.money > 0.0,
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("pay_student_loan_button")
                                ) {
                                    Text("Pay")
                                }
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (canApplyCollege) {
                            val isGrad = life.education == EducationLevel.UNIVERSITY
                            OutlinedButton(
                                onClick = { showCollegeDialog = true },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("enroll_university_button")
                            ) {
                                Icon(Icons.Filled.School, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isGrad) "Apply to Grad School" else "Apply to University")
                            }
                        }
                        if (life.isAlive && (isPreCollegeActive || isHigherEdActive)) {
                            OutlinedButton(
                                onClick = onStudyHarder,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("study_harder_button")
                            ) {
                                Text("Study Harder")
                            }
                        }
                        if (canDropOut) {
                            TextButton(
                                onClick = { showDropOutConfirm = true },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("drop_out_button")
                            ) {
                                Text("Drop Out", color = MaterialTheme.colorScheme.error)
                            }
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
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(max = 128.dp)) {
                        AutoSizeText(
                            text = SimulationEngine.formatMoney(localizedSalary, life.country.currencySymbol),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.End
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

    if (showCollegeDialog) {
        val isGrad = life.education == EducationLevel.UNIVERSITY
        HigherEdCampusDialog(
            life = life,
            activeKeepsakes = wallet.activeKeepsakes.toSet(),
            isGrad = isGrad,
            onDismiss = { showCollegeDialog = false },
            onEnroll = { campusId, major, funding ->
                showCollegeDialog = false
                onEnrollHigherEd(campusId, major, isGrad, funding)
            }
        )
    }

    if (showDropOutConfirm) {
        AlertDialog(
            onDismissRequest = { showDropOutConfirm = false },
            title = { Text("Confirm Drop Out") },
            text = {
                Text(
                    if (life.enrolledProgramLevel != null) {
                        "Are you sure you want to withdraw from ${life.currentSchoolName ?: life.enrolledProgramLevel.label}? Any student loan balance stays active."
                    } else {
                        "Are you sure you want to drop out of High School?"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDropOutConfirm = false
                        onDropOut()
                    },
                    modifier = Modifier.testTag("confirm_drop_out_button")
                ) {
                    Text("Drop Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDropOutConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
