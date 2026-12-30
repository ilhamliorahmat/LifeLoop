package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.CareerCatalog
import com.example.domain.engine.CareerEngine
import com.example.domain.engine.SimulationEngine
import com.example.domain.model.EducationLevel
import com.example.domain.model.FreelanceGig
import com.example.domain.model.HiringHeat
import com.example.domain.model.JobPosting
import com.example.domain.model.LifeState
import com.example.domain.model.PartTimeJob
import com.example.domain.model.WorkLoad
import com.example.ui.components.AutoSizeText

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EducationTabContent(
    life: LifeState,
    onOpenCollege: (isGrad: Boolean) -> Unit,
    onStudyHarder: () -> Unit,
    onRequestDropOut: () -> Unit,
    onLeaveOrphanage: () -> Unit,
    onPayOffLoan: () -> Unit
) {
    val sym = life.country.currencySymbol
    val isPreCollegeActive = life.education == EducationLevel.ELEMENTARY ||
        life.education == EducationLevel.MIDDLE_SCHOOL ||
        (life.education == EducationLevel.HIGH_SCHOOL && life.ageYears < 18 && life.droppedOutFromStage == null)
    val isHigherEdActive = life.enrolledProgramLevel != null
    val canDropOut = life.isAlive && life.pendingSchoolStage == null && (
        isHigherEdActive ||
            (life.education == EducationLevel.HIGH_SCHOOL && life.ageYears >= 16 && life.droppedOutFromStage == null)
        )
    val canApplyHigherEd = life.ageYears >= 18 && life.isAlive && !isHigherEdActive && life.pendingSchoolStage == null
    val hasBachelors = life.education.rank >= EducationLevel.UNIVERSITY.rank
    val earnedMajors = remember(life.completedDegrees, life.universityMajor) { CareerEngine.earnedMajors(life) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("education_tab")
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Highest Education", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(life.education.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (life.currentSchoolName != null) {
                        Text(
                            text = if (isHigherEdActive) {
                                "Enrolled: ${life.currentSchoolName} (${life.enrolledMajor ?: "General"}, ${life.enrolledMonthsRemaining} mo left)"
                            } else {
                                "Last Campus: ${life.currentSchoolName}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (isPreCollegeActive || isHigherEdActive) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Academic GPA", style = MaterialTheme.typography.labelMedium)
                                Text("${life.gpa}/100", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                            }
                            LinearProgressIndicator(
                                progress = { (life.gpa / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp)
                            )
                        }
                    }

                    if (earnedMajors.isNotEmpty()) {
                        Text("Unlocked Degree Majors (${earnedMajors.size})", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            earnedMajors.forEach { maj ->
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = maj,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (life.completedDegrees.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Earned Diplomas", style = MaterialTheme.typography.labelLarge)
                        life.completedDegrees.forEach { deg ->
                            Text("• $deg", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    if (isPreCollegeActive || isHigherEdActive) {
                        Button(
                            onClick = onStudyHarder,
                            enabled = life.isAlive,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("study_harder_button")
                        ) {
                            Text("Study Harder (+Smarts, +GPA)")
                        }
                    }

                    if (canApplyHigherEd) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onOpenCollege(false) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("apply_university_button")
                            ) {
                                Text(if (hasBachelors) "2nd Bachelor's (2 yr)" else "Apply University")
                            }
                            if (hasBachelors) {
                                OutlinedButton(
                                    onClick = { onOpenCollege(true) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("apply_grad_button")
                                ) {
                                    Text("Grad School (2 yr)")
                                }
                            }
                        }
                        if (hasBachelors) {
                            Text(
                                "Transfer credits shorten extra Bachelor's degrees to 2 years and keep your highest degree tier.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (canDropOut) {
                        OutlinedButton(
                            onClick = onRequestDropOut,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("drop_out_button")
                        ) {
                            Text(if (isHigherEdActive) "Drop Out of ${life.enrolledProgramLevel.label}" else "Drop Out of High School")
                        }
                    }
                }
            }
        }

        if (life.inOrphanage) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.HomeWork, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text(
                                text = if (life.orphanageOptionalCare) "Orphanage Optional Care (cap age 22)" else "Orphanage Mandatory Care (cap age 16)",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        if (life.orphanageOptionalCare) {
                            TextButton(
                                onClick = onLeaveOrphanage,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("leave_orphanage_button")
                            ) {
                                Text("Leave Orphanage Early")
                            }
                        }
                    }
                }
            }
        }

        if (life.studentLoanBalance > 0.0) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Student Loan Balance (4% APR)", style = MaterialTheme.typography.labelMedium)
                            AutoSizeText(
                                text = SimulationEngine.formatMoney(life.studentLoanBalance, sym),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onPayOffLoan,
                            enabled = life.money >= life.studentLoanBalance,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("pay_off_loan_button")
                        ) {
                            Text("Pay Off")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareerTabContent(
    life: LifeState,
    onSetWorkload: (WorkLoad) -> Unit,
    onWorkHarder: () -> Unit,
    onAskRaise: () -> Unit,
    onAskPromotion: () -> Unit,
    onNetwork: () -> Unit,
    onTakePto: () -> Unit,
    onRetire: () -> Unit,
    onResign: () -> Unit,
    onQuitPartTime: () -> Unit,
    onJumpToMarket: () -> Unit
) {
    val sym = life.country.currencySymbol
    val job = life.currentCareer
    val ladder = remember(job?.field) {
        if (job != null) CareerCatalog.ladderForField(job.field) else emptyList()
    }
    val yearsExp = remember(life.careerHistory, life.currentCareer, life.partTimeJob) {
        CareerEngine.totalYearsExperience(life)
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("career_tab")
    ) {
        if (job != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                        if (job.warningActive) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    Text(
                                        "On PIP warning. Raise performance above 55% or risk firing.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(job.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "${job.employerName.ifBlank { "Employer" }} · ${job.field} · Tier ${job.tier}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    job.workArrangement.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        AutoSizeText(
                            text = "${SimulationEngine.formatMoney(job.salaryAnnual, sym)}/yr",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(
                            "Tenure: ${job.monthsInRole} mo · Total Exp: $yearsExp yr · Raise cooldown: ${maxOf(0, 12 - job.monthsSinceRaise)} mo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Performance", style = MaterialTheme.typography.labelMedium)
                                Text("${job.performance}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            }
                            LinearProgressIndicator(
                                progress = { (job.performance / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Work Stress / Burnout", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    "${life.workStress}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (life.workStress >= 80) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (life.workStress / 100f).coerceIn(0f, 1f) },
                                color = if (life.workStress >= 80) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.fillMaxWidth().height(8.dp)
                            )
                        }

                        Text("Workload Pace", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            WorkLoad.entries.forEach { load ->
                                FilterChip(
                                    selected = job.workload == load,
                                    onClick = { onSetWorkload(load) },
                                    label = { Text(load.label) },
                                    modifier = Modifier.testTag("workload_chip_${load.name.lowercase()}")
                                )
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onWorkHarder, modifier = Modifier.heightIn(min = 48.dp).testTag("work_harder_button")) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Work Harder")
                            }
                            OutlinedButton(
                                onClick = onAskRaise,
                                enabled = job.monthsSinceRaise >= 12,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("ask_raise_button")
                            ) {
                                Text("Ask Raise")
                            }
                            OutlinedButton(onClick = onAskPromotion, modifier = Modifier.heightIn(min = 48.dp).testTag("ask_promo_button")) {
                                Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Promote")
                            }
                            OutlinedButton(onClick = onNetwork, modifier = Modifier.heightIn(min = 48.dp).testTag("network_button")) {
                                Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Network")
                            }
                            OutlinedButton(onClick = onTakePto, modifier = Modifier.heightIn(min = 48.dp).testTag("take_pto_button")) {
                                Icon(Icons.Filled.BeachAccess, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Take PTO")
                            }
                            if (life.ageYears >= 60 && !life.isRetired) {
                                Button(onClick = onRetire, modifier = Modifier.heightIn(min = 48.dp).testTag("retire_button")) {
                                    Text("Retire")
                                }
                            }
                            TextButton(
                                onClick = onResign,
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("resign_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Resign")
                            }
                        }
                    }
                }
            }

            if (ladder.isNotEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(16.dp)) {
                            Text("${job.field} Ladder", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            ladder.forEach { step ->
                                val isCurrent = step.id == job.id
                                val done = step.tier < job.tier
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "T${step.tier}: ${step.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            isCurrent -> MaterialTheme.colorScheme.primary
                                            done -> MaterialTheme.colorScheme.onSurfaceVariant
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = step.requiredMajor ?: step.minEducation.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (life.coworkers.isNotEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                            Text("Boss & Coworkers", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            life.coworkers.forEach { cw ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (cw.isBoss) "${cw.name} (Boss)" else cw.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (cw.isBoss) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                        Text(cw.roleTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = "${cw.closeness}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.WorkOutline, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (life.isRetired) "Retired" else "No Full-Time Job",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Highest role: ${life.highestCareerTitle} · Total Exp: $yearsExp yr",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (life.isRetired && life.retiredPensionAnnual > 0.0) {
                            AutoSizeText(
                                text = "Pension: ${SimulationEngine.formatMoney(life.retiredPensionAnnual, sym)}/yr",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Button(
                            onClick = onJumpToMarket,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("browse_job_market_button")
                        ) {
                            Text("Browse Rotating Job Market")
                        }
                        if (life.ageYears >= 60 && !life.isRetired && life.careerHistory.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onRetire,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("retire_unemployed_button")
                            ) {
                                Text("Claim Retirement Pension")
                            }
                        }
                    }
                }
            }
        }

        val pt = life.partTimeJob
        if (pt != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Part-Time: ${pt.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${pt.employerName} · ${pt.monthsWorked} mo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            AutoSizeText(
                                text = "${SimulationEngine.formatMoney(pt.annualPayLocal, sym)}/yr",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        TextButton(
                            onClick = onQuitPartTime,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("quit_part_time_button")
                        ) {
                            Text("Leave")
                        }
                    }
                }
            }
        }

        if (life.careerHistory.isNotEmpty()) {
            item {
                Text("Career History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            items(life.careerHistory.take(12), key = { it.id }) { hist ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(hist.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                "${hist.employerName} · ${hist.endReason} (${hist.startAgeMonths / 12}-${hist.endAgeMonths / 12})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AutoSizeText(
                            text = SimulationEngine.formatMoney(hist.peakSalaryAnnual, sym),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JobMarketTabContent(
    life: LifeState,
    allCareersUnlocked: Boolean,
    onApplyPosting: (JobPosting) -> Unit,
    onTakePartTime: (PartTimeJob) -> Unit,
    onDoFreelance: (FreelanceGig) -> Unit
) {
    val sym = life.country.currencySymbol
    var boardSection by remember { mutableIntStateOf(0) } // 0=Full-Time, 1=Part-Time, 2=Freelance
    var query by remember { mutableStateOf("") }
    var selectedField by remember { mutableStateOf("All") }
    var eligibleOnly by remember { mutableStateOf(false) }

    val heat = remember(life.market.regime) { CareerEngine.hiringHeat(life.market.regime) }
    val fullTimePostings = remember(life.lifeId, life.ageMonths, life.education, life.completedDegrees, life.universityMajor, life.stats, life.criminalRecordCount, life.market.regime, allCareersUnlocked) {
        CareerEngine.rotatingFullTimeListings(life, allCareersUnlocked)
    }
    val partTimePostings = remember(life.lifeId, life.ageMonths, life.country) {
        CareerEngine.rotatingPartTimeListings(life)
    }
    val earnedMajors = remember(life.completedDegrees, life.universityMajor) { CareerEngine.earnedMajors(life) }
    val gigsUsed = if (life.freelanceUsedThisYearAge == life.ageYears) life.freelanceCountThisYear else 0

    val filteredFullTime = remember(fullTimePostings, query, selectedField, eligibleOnly) {
        fullTimePostings.filter { p ->
            (selectedField == "All" || p.role.field == selectedField) &&
                (!eligibleOnly || p.isEligible) &&
                (query.isBlank() ||
                    p.role.title.contains(query, ignoreCase = true) ||
                    p.employerName.contains(query, ignoreCase = true) ||
                    p.role.field.contains(query, ignoreCase = true))
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("job_market_tab")
    ) {
        item {
            val heatColor = when (heat) {
                HiringHeat.HOT -> MaterialTheme.colorScheme.primaryContainer
                HiringHeat.NORMAL -> MaterialTheme.colorScheme.surfaceContainerHigh
                HiringHeat.TIGHT -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
            }
            Surface(
                color = heatColor,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(12.dp)) {
                    Text(
                        "Hiring Market: ${heat.label} (${life.market.regime.label})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Pay ${(heat.payMult * 100).toInt()}% of baseline · Listings rotate every age step.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                val sections = listOf("Full-Time", "Part-Time", "Freelance")
                sections.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = boardSection == idx,
                        onClick = { boardSection = idx },
                        label = { Text(label) },
                        modifier = Modifier.testTag("market_section_$idx")
                    )
                }
            }
        }

        if (boardSection == 0) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        placeholder = { Text("Search roles, employers, fields") },
                        modifier = Modifier.fillMaxWidth().testTag("job_search_input")
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = eligibleOnly,
                            onClick = { eligibleOnly = !eligibleOnly },
                            label = { Text("Eligible Only") },
                            modifier = Modifier.testTag("job_eligible_only_chip")
                        )
                        (listOf("All") + CareerCatalog.allFields).forEach { fld ->
                            FilterChip(
                                selected = selectedField == fld,
                                onClick = { selectedField = fld },
                                label = { Text(fld) }
                            )
                        }
                    }
                }
            }

            if (filteredFullTime.isEmpty()) {
                item {
                    Text(
                        "No open postings match your filters right now.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }

            items(filteredFullTime, key = { it.id }) { posting ->
                val isCurrent = life.currentCareer?.id == posting.role.id && life.currentCareer.employerName == posting.employerName
                Surface(
                    color = if (posting.isEligible) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = posting.isEligible && !isCurrent) { onApplyPosting(posting) }
                        .testTag("posting_card_${posting.role.id}")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(posting.role.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${posting.employerName} · ${posting.role.field} T${posting.role.tier}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            AutoSizeText(
                                text = "${SimulationEngine.formatMoney(posting.salaryLocal, sym)}/yr",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            BadgePill(posting.workArrangement.label)
                            if (posting.role.requiredMajor != null) {
                                BadgePill(
                                    text = if (posting.majorMatched) "Major Matched" else "Needs ${posting.role.requiredMajor}",
                                    positive = posting.majorMatched
                                )
                            }
                            if (posting.role.requiresCleanRecord) {
                                BadgePill(
                                    text = "Clean Record",
                                    positive = life.criminalRecordCount == 0
                                )
                            }
                            if (posting.role.minYearsExp > 0) {
                                BadgePill("${posting.role.minYearsExp} yr exp")
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when {
                                    isCurrent -> "Current Position"
                                    posting.isEligible -> "Eligible to interview"
                                    else -> posting.blockReason ?: "Requirements not met"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (posting.isEligible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onApplyPosting(posting) },
                                enabled = posting.isEligible && !isCurrent,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("apply_posting_${posting.role.id}")
                            ) {
                                Text(if (isCurrent) "Active" else "Interview")
                            }
                        }
                    }
                }
            }
        } else if (boardSection == 1) {
            item {
                Text(
                    "Age 14+. Stackable alongside school or one full-time job.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(partTimePostings, key = { it.id }) { pt ->
                val isCurrent = life.partTimeJob?.id == pt.id
                val eligible = life.ageYears >= pt.minAge && life.isAlive && life.prisonMonthsRemaining == 0
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                            Text(pt.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${pt.employerName} · Age ${pt.minAge}+ · +${pt.stressCost} stress/yr",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            AutoSizeText(
                                text = "${SimulationEngine.formatMoney(pt.annualPayLocal, sym)}/yr",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onTakePartTime(pt) },
                            enabled = eligible && !isCurrent,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("take_pt_${pt.id}")
                        ) {
                            Text(if (isCurrent) "Active" else "Take")
                        }
                    }
                }
            }
        } else {
            item {
                Text(
                    "Age 18+. Quick side gigs ($gigsUsed/3 completed this year).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(CareerCatalog.freelanceGigs, key = { it.id }) { gig ->
                val payoutLocal = SimulationEngine.localSalaryFromUsd(gig.payoutUsd, life.country)
                val majorOk = gig.requiredMajor == null || earnedMajors.contains(gig.requiredMajor)
                val statsOk = life.stats.smarts >= gig.minSmarts && life.stats.charisma >= gig.minCharisma
                val eligible = life.ageYears >= 18 && life.isAlive && life.prisonMonthsRemaining == 0 && gigsUsed < 3 && majorOk && statsOk
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                            Text(gig.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                buildString {
                                    append("${gig.field} · +${gig.stressCost} stress")
                                    if (gig.requiredMajor != null) append(" · Needs ${gig.requiredMajor}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (majorOk) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                            )
                            AutoSizeText(
                                text = "~${SimulationEngine.formatMoney(payoutLocal * (1.0 - life.country.taxRate), sym)} net",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onDoFreelance(gig) },
                            enabled = eligible,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("do_gig_${gig.id}")
                        ) {
                            Text("Do Gig")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgePill(text: String, positive: Boolean? = null) {
    val bg = when (positive) {
        true -> MaterialTheme.colorScheme.primaryContainer
        false -> MaterialTheme.colorScheme.errorContainer
        null -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fg = when (positive) {
        true -> MaterialTheme.colorScheme.onPrimaryContainer
        false -> MaterialTheme.colorScheme.onErrorContainer
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
