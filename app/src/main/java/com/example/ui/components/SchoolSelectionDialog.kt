package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.domain.engine.EducationSystem
import com.example.domain.engine.SimulationCatalog
import com.example.domain.engine.SimulationEngine
import com.example.domain.model.EnrollmentFunding
import com.example.domain.model.LifeState

@Composable
fun PreCollegeSchoolPickerDialog(
    life: LifeState,
    activeKeepsakes: Set<String>,
    onSelectSchool: (String) -> Unit
) {
    val stage = life.pendingSchoolStage ?: return
    val options = remember(stage) { EducationSystem.optionsForStage(stage) }
    val parentsPick = remember(life.parentsPickSchoolId, stage) {
        EducationSystem.optionById(life.parentsPickSchoolId) ?: options.first()
    }
    val hasScholarship = EducationSystem.hasMeritScholarship(life.stats.smarts, activeKeepsakes)

    AlertDialog(
        onDismissRequest = { /* Mandatory selection: no gap year during stage choice */ },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        icon = { Icon(Icons.Filled.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Choose ${stage.label}") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Parents' pick is auto-approved. Picking another school requires approval based on GPA (${life.gpa}), closeness, generosity, and scholarship.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (life.rejectedSchoolIds.isNotEmpty()) {
                    Text(
                        text = "Your parents declined a previous pick. Choose a different school for this year.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                options.forEach { school ->
                    val isRejected = life.rejectedSchoolIds.contains(school.id)
                    val breakdown = EducationSystem.computeApprovalBreakdown(life, school, parentsPick, hasScholarship)
                    val tuitionLocal = SimulationEngine.localCostFromUsd(school.tuitionUsd, life.country)
                    Surface(
                        color = when {
                            isRejected -> MaterialTheme.colorScheme.surfaceContainerLowest
                            breakdown.isParentsPick -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            when {
                                isRejected -> MaterialTheme.colorScheme.outlineVariant
                                breakdown.isParentsPick -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.outline
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isRejected) { onSelectSchool(school.id) }
                            .testTag("pick_school_${school.id}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .padding(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = school.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isRejected) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isRejected) {
                                    Icon(
                                        Icons.Filled.Block,
                                        contentDescription = "Declined",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else if (breakdown.isParentsPick) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = "Parents' pick",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${school.tier.label} · ${if (tuitionLocal <= 0.0) "Free" else "${SimulationEngine.formatMoney(tuitionLocal, life.country.currencySymbol)}/yr"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = school.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = when {
                                    isRejected -> "Declined by parents this year"
                                    breakdown.isParentsPick -> "Parents' Pick (Auto-Approved)"
                                    else -> "Approval: ${breakdown.chancePercent}% (GPA ${signed(breakdown.gpaBonus)}, Close ${signed(breakdown.closenessBonus)}, Gen ${signed(breakdown.generosityBonus)}${if (breakdown.scholarshipBonus > 0) ", Schol +${breakdown.scholarshipBonus}" else ""}${if (breakdown.tuitionGapPenalty < 0) ", Cost ${breakdown.tuitionGapPenalty}" else ""})"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isRejected -> MaterialTheme.colorScheme.error
                                    breakdown.isParentsPick -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.secondary
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Text(
                text = "Select a school to continue",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp, bottom = 4.dp)
            )
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HigherEdCampusDialog(
    life: LifeState,
    activeKeepsakes: Set<String>,
    isGrad: Boolean,
    onDismiss: () -> Unit,
    onEnroll: (campusId: String, major: String, funding: EnrollmentFunding) -> Unit
) {
    val stage = if (isGrad) com.example.domain.model.EducationLevel.GRAD_SCHOOL else com.example.domain.model.EducationLevel.UNIVERSITY
    val campuses = remember(stage) { EducationSystem.optionsForStage(stage) }
    val parentsPick = remember(life.ageYears, life.collegeParentsPickCampusId, isGrad) {
        SimulationEngine.ensureCollegeParentsPick(life, isGrad)
    }
    var selectedCampusId by remember { mutableStateOf(campuses.getOrNull(1)?.id ?: campuses.first().id) }
    var selectedMajor by remember { mutableStateOf(SimulationCatalog.universityMajors.first()) }

    val selectedCampus = campuses.firstOrNull { it.id == selectedCampusId } ?: campuses.first()
    val (netTuition, hasScholarship) = SimulationEngine.campusNetTuitionLocal(
        selectedCampus, life.country, life.stats.smarts, activeKeepsakes
    )
    val sym = life.country.currencySymbol
    val canSelfPay = life.money >= netTuition
    val hasLivingParents = life.livingParents.isNotEmpty()
    val rejectedThisYear = life.rejectedCollegeAgeYears == life.ageYears &&
        life.rejectedCollegeCampusIds.contains(selectedCampus.id)
    val approval = EducationSystem.computeApprovalBreakdown(life, selectedCampus, parentsPick, hasScholarship)

    val isSecondBachelors = !isGrad && life.education.rank >= com.example.domain.model.EducationLevel.UNIVERSITY.rank
    val displayYears = if (isSecondBachelors) 2 else (selectedCampus.durationMonths / 12)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = {
            Text(
                when {
                    isGrad -> "Apply to Graduate School"
                    isSecondBachelors -> "Apply for 2nd Bachelor's"
                    else -> "Apply to University"
                }
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    if (isSecondBachelors) "1. Choose Campus (2 yr Transfer)" else "1. Choose Campus ($displayYears yr)",
                    style = MaterialTheme.typography.labelLarge
                )
                campuses.forEach { campus ->
                    val (cTuition, cSchol) = SimulationEngine.campusNetTuitionLocal(campus, life.country, life.stats.smarts, activeKeepsakes)
                    val isPick = hasLivingParents && campus.id == parentsPick.id
                    val selected = campus.id == selectedCampus.id
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedCampusId = campus.id }
                            .testTag("college_campus_${campus.id}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .padding(10.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(campus.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                if (isPick) {
                                    Text("Parents' Pick", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Text(
                                text = "${campus.tier.label} · ${if (cSchol) "Free (Scholarship)" else SimulationEngine.formatMoney(cTuition, sym)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(campus.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Text("2. Choose Major", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SimulationCatalog.universityMajors.forEach { major ->
                        FilterChip(
                            selected = selectedMajor == major,
                            onClick = { selectedMajor = major },
                            label = { Text(major) },
                            modifier = Modifier.testTag("college_major_${major.lowercase().replace(" ", "_").replace("&", "and")}")
                        )
                    }
                }

                Text("3. Choose Funding", style = MaterialTheme.typography.labelLarge)
                if (hasScholarship) {
                    Button(
                        onClick = { onEnroll(selectedCampus.id, selectedMajor, EnrollmentFunding.SCHOLARSHIP) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("fund_scholarship")
                    ) {
                        Text("Merit Scholarship (Free, No Consent)")
                    }
                }

                Button(
                    onClick = { onEnroll(selectedCampus.id, selectedMajor, EnrollmentFunding.SELF_PAY) },
                    enabled = canSelfPay,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("fund_self_pay")
                ) {
                    Text(
                        if (canSelfPay) "Self-Pay ${SimulationEngine.formatMoney(netTuition, sym)} (No Consent)"
                        else "Self-Pay (Need ${SimulationEngine.formatMoney(netTuition, sym)})"
                    )
                }

                if (hasLivingParents && !hasScholarship) {
                    OutlinedButton(
                        onClick = { onEnroll(selectedCampus.id, selectedMajor, EnrollmentFunding.PARENTS) },
                        enabled = !rejectedThisYear,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("fund_parents")
                    ) {
                        Text(
                            when {
                                rejectedThisYear -> "Parents Declined This Campus"
                                approval.isParentsPick -> "Ask Parents (Auto-Approved)"
                                else -> "Ask Parents (${approval.chancePercent}% Approval)"
                            }
                        )
                    }
                    if (!approval.isParentsPick && !rejectedThisYear) {
                        Text(
                            text = "Factors: GPA ${signed(approval.gpaBonus)}, Close ${signed(approval.closenessBonus)}, Gen ${signed(approval.generosityBonus)}${if (approval.tuitionGapPenalty < 0) ", Cost ${approval.tuitionGapPenalty}" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!hasScholarship) {
                    OutlinedButton(
                        onClick = { onEnroll(selectedCampus.id, selectedMajor, EnrollmentFunding.STUDENT_LOAN) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("fund_student_loan")
                    ) {
                        Text("Student Loan ${SimulationEngine.formatMoney(netTuition, sym)} (4% APR)")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("close_college_dialog")) {
                Text("Cancel")
            }
        }
    )
}

private fun signed(value: Int): String = if (value >= 0) "+$value" else "$value"
