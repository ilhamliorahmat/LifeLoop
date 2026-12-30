package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.domain.model.EnrollmentFunding
import com.example.domain.model.FreelanceGig
import com.example.domain.model.JobPosting
import com.example.domain.model.LifeState
import com.example.domain.model.PartTimeJob
import com.example.domain.model.WalletState
import com.example.domain.model.WorkLoad
import com.example.ui.components.CareerInterviewDialog
import com.example.ui.components.HigherEdCampusDialog

@Composable
fun OccupationScreen(
    life: LifeState,
    wallet: WalletState,
    allCareersUnlocked: Boolean,
    onApplyPosting: (JobPosting) -> Unit,
    onAnswerInterview: (Int) -> Unit,
    onNegotiateOffer: () -> Unit,
    onAcceptOffer: () -> Unit,
    onDeclineOffer: () -> Unit,
    onSetWorkload: (WorkLoad) -> Unit,
    onWorkHarder: () -> Unit,
    onAskRaise: () -> Unit,
    onAskPromotion: () -> Unit,
    onNetwork: () -> Unit,
    onTakePto: () -> Unit,
    onRetire: () -> Unit,
    onQuitJob: () -> Unit,
    onTakePartTime: (PartTimeJob) -> Unit,
    onQuitPartTime: () -> Unit,
    onDoFreelance: (FreelanceGig) -> Unit,
    onEnrollHigherEd: (campusId: String, major: String, gradSchool: Boolean, funding: EnrollmentFunding) -> Unit,
    onStudyHarder: () -> Unit,
    onDropOut: () -> Unit,
    onLeaveOrphanage: () -> Unit,
    onPayOffLoan: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(if (life.currentCareer != null) 1 else 0) }
    var showCollegeDialog by remember { mutableStateOf(false) }
    var selectedIsGrad by remember { mutableStateOf(false) }
    var showDropOutConfirm by remember { mutableStateOf(false) }

    val tabs = listOf("Education", "Career", "Job Market")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("occupation_screen")
    ) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label) },
                    modifier = Modifier.testTag("occupation_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> EducationTabContent(
                life = life,
                onOpenCollege = { isGrad ->
                    selectedIsGrad = isGrad
                    showCollegeDialog = true
                },
                onStudyHarder = onStudyHarder,
                onRequestDropOut = { showDropOutConfirm = true },
                onLeaveOrphanage = onLeaveOrphanage,
                onPayOffLoan = onPayOffLoan
            )
            1 -> CareerTabContent(
                life = life,
                onSetWorkload = onSetWorkload,
                onWorkHarder = onWorkHarder,
                onAskRaise = onAskRaise,
                onAskPromotion = onAskPromotion,
                onNetwork = onNetwork,
                onTakePto = onTakePto,
                onRetire = onRetire,
                onResign = onQuitJob,
                onQuitPartTime = onQuitPartTime,
                onJumpToMarket = { selectedTab = 2 }
            )
            else -> JobMarketTabContent(
                life = life,
                allCareersUnlocked = allCareersUnlocked,
                onApplyPosting = onApplyPosting,
                onTakePartTime = onTakePartTime,
                onDoFreelance = onDoFreelance
            )
        }
    }

    if (showCollegeDialog) {
        HigherEdCampusDialog(
            life = life,
            activeKeepsakes = wallet.activeKeepsakes.toSet(),
            isGrad = selectedIsGrad,
            onDismiss = { showCollegeDialog = false },
            onEnroll = { campusId, major, funding ->
                showCollegeDialog = false
                onEnrollHigherEd(campusId, major, selectedIsGrad, funding)
            }
        )
    }

    val pendingOffer = life.pendingJobOffer
    if (pendingOffer != null) {
        CareerInterviewDialog(
            offer = pendingOffer,
            currencySymbol = life.country.currencySymbol,
            onAnswerInterview = onAnswerInterview,
            onNegotiate = onNegotiateOffer,
            onAccept = onAcceptOffer,
            onDecline = onDeclineOffer
        )
    }

    if (showDropOutConfirm) {
        AlertDialog(
            onDismissRequest = { showDropOutConfirm = false },
            title = { Text("Drop Out?") },
            text = { Text("Leaving school early limits degree-gated careers, though you can return for college after turning 18.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDropOutConfirm = false
                        onDropOut()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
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
