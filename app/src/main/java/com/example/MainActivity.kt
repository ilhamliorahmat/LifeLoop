package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.domain.engine.SimulationCatalog
import com.example.domain.engine.SoundCue
import com.example.domain.model.AvatarConfig
import com.example.domain.model.LifeState
import com.example.domain.model.RelationshipPerson
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.LifeLoopTheme
import com.example.ui.viewmodel.GameViewModel
import kotlinx.coroutines.flow.collectLatest

enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    LIFE("Life", Icons.Filled.AutoStories, Icons.Outlined.AutoStories),
    CAREER("Occupation", Icons.Filled.Work, Icons.Outlined.WorkOutline),
    ASSETS("Assets", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    SOCIAL("Relations", Icons.Filled.Groups, Icons.Outlined.Groups),
    ACTIVITIES("Activities", Icons.Filled.Explore, Icons.Outlined.Explore),
    STATS("Stats", Icons.Filled.Insights, Icons.Outlined.Insights)
}

private object Routes {
    const val HOME_MENU = "home_menu"
    const val SETTINGS = "settings"
    const val MAIN = "main"
    const val CREATOR = "creator"
    const val AVATAR_STUDIO = "avatar_studio"
    const val BEACH = "beach"
    const val WORKOUT = "workout"
    const val TIME_MACHINE = "time_machine"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: GameViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val haptics = LocalHapticFeedback.current
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(Unit) {
                viewModel.soundEvents.collectLatest { cue ->
                    if (uiState.settings.hapticsEnabled) {
                        val type = when (cue) {
                            SoundCue.MILESTONE, SoundCue.CHEAT, SoundCue.WARNING, SoundCue.REWIND -> HapticFeedbackType.LongPress
                            else -> HapticFeedbackType.TextHandleMove
                        }
                        haptics.performHapticFeedback(type)
                    }
                }
            }

            LaunchedEffect(uiState.toastMessage) {
                val msg = uiState.toastMessage ?: return@LaunchedEffect
                snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                viewModel.clearToast()
            }

            LifeLoopTheme(darkTheme = uiState.settings.darkModeEnabled) {
                LifeLoopRoot(
                    viewModel = viewModel,
                    snackbarHostState = snackbarHostState
                )
            }
        }
    }
}

@Composable
private fun LifeLoopRoot(
    viewModel: GameViewModel,
    snackbarHostState: SnackbarHostState
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(MainTab.LIFE) }

    var creatorParentLegacy by remember { mutableStateOf<LifeState?>(null) }
    var creatorInheritedChild by remember { mutableStateOf<RelationshipPerson?>(null) }
    var creatorDraft by remember { mutableStateOf(CreatorDraft.initial()) }
    var avatarStudioInitial by remember { mutableStateOf(AvatarConfig()) }
    var avatarStudioCallback by remember { mutableStateOf<(AvatarConfig) -> Unit>({}) }

    if (uiState.isLoading) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            CircularProgressIndicator()
        }
        return
    }

    NavHost(navController = navController, startDestination = Routes.HOME_MENU) {
        composable(Routes.HOME_MENU) {
            HomeMenuScreen(
                activeLife = uiState.life,
                legacyCount = uiState.legacies.size,
                onContinueLife = {
                    if (uiState.life != null) {
                        navController.navigate(Routes.MAIN) {
                            launchSingleTop = true
                        }
                    }
                },
                onStartNewLife = {
                    creatorParentLegacy = null
                    creatorInheritedChild = null
                    creatorDraft = CreatorDraft.initial()
                    navController.navigate(Routes.CREATOR)
                },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onExitGame = { (context as? Activity)?.finish() }
            )
        }

        composable(Routes.SETTINGS) {
            BackHandler { navController.popBackStack() }
            SettingsScreen(
                settings = uiState.settings,
                snackbarHostState = snackbarHostState,
                onToggleSound = { viewModel.setSoundEnabled(it) },
                onToggleHaptics = { viewModel.setHapticsEnabled(it) },
                onToggleDarkMode = { viewModel.setDarkModeEnabled(it) },
                onToggleTimeMachine = { viewModel.setTimeMachineEnabled(it) },
                onVersionTap = { viewModel.onVersionTapped(inGame = false) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.CREATOR) {
            BackHandler { navController.popBackStack() }
            CharacterCreatorScreen(
                draft = creatorDraft,
                onDraftChange = { creatorDraft = it },
                parentLegacy = creatorParentLegacy,
                inheritedChild = creatorInheritedChild,
                canNavigateBack = navController.previousBackStackEntry != null,
                onBack = { navController.popBackStack() },
                onCustomizeAvatar = { current ->
                    avatarStudioInitial = current
                    avatarStudioCallback = { updated ->
                        creatorDraft = creatorDraft.copy(avatar = updated)
                    }
                    navController.navigate(Routes.AVATAR_STUDIO)
                },
                onStartLife = { first, last, gender, country, bg, mode, avatar, traits, raisedAsOrphan ->
                    val parentForRun = creatorParentLegacy
                    val childForRun = creatorInheritedChild
                    viewModel.startNewLife(
                        firstName = first,
                        lastName = last,
                        gender = gender,
                        country = country,
                        background = bg,
                        timeStepMode = mode,
                        avatar = avatar,
                        traits = traits,
                        parentLegacy = parentForRun,
                        inheritedChild = childForRun,
                        raisedAsOrphan = raisedAsOrphan,
                        onReady = {
                            creatorParentLegacy = null
                            creatorInheritedChild = null
                            activeTab = MainTab.LIFE
                            navController.navigate(Routes.MAIN) {
                                popUpTo(Routes.HOME_MENU) { inclusive = false }
                            }
                        }
                    )
                }
            )
        }

        composable(Routes.AVATAR_STUDIO) {
            BackHandler { navController.popBackStack() }
            AvatarStudioScreen(
                initialAvatar = avatarStudioInitial,
                ageYears = uiState.life?.ageYears ?: 22,
                onBack = { navController.popBackStack() },
                onSave = { updated ->
                    avatarStudioCallback(updated)
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.BEACH) {
            BackHandler { navController.popBackStack() }
            BeachMiniGameScreen(
                session = uiState.beachSession,
                wallet = uiState.wallet,
                country = uiState.life?.country ?: SimulationCatalog.countries.first(),
                onStartSession = { viewModel.startBeachSession() },
                onDigTile = { idx -> viewModel.digBeachTile(idx) },
                onRefillWithToken = { viewModel.refillShovelWithToken() },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.WORKOUT) {
            BackHandler { navController.popBackStack() }
            WorkoutMiniGameScreen(
                traits = uiState.life?.traits ?: emptyList(),
                onComplete = { h, s, l -> viewModel.completeWorkoutSession(h, s, l) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.TIME_MACHINE) {
            BackHandler { navController.popBackStack() }
            val currentLife = uiState.life
            if (currentLife != null) {
                TimeMachineScreen(
                    life = currentLife,
                    wallet = uiState.wallet,
                    snapshots = uiState.snapshots,
                    onRewind = { targetMonths -> viewModel.rewindToAge(targetMonths) },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(Routes.MAIN) {
            BackHandler {
                if (activeTab != MainTab.LIFE) {
                    activeTab = MainTab.LIFE
                } else {
                    navController.popBackStack(Routes.HOME_MENU, inclusive = false)
                }
            }
            val currentLife = uiState.life
            if (currentLife == null) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator()
                }
            } else {
                val density = LocalDensity.current
                var bottomDockHeightPx by remember { mutableIntStateOf(0) }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp
                    val bottomDockPadding = if (!useRail && bottomDockHeightPx > 0) {
                        with(density) { bottomDockHeightPx.toDp() }
                    } else {
                        0.dp
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        Scaffold(
                            snackbarHost = {
                                SnackbarHost(
                                    hostState = snackbarHostState,
                                    modifier = Modifier.padding(bottom = bottomDockPadding)
                                )
                            },
                            topBar = {
                                LifeLoopTopBar(
                                    life = currentLife,
                                    wallet = uiState.wallet,
                                    timeMachineEnabled = uiState.settings.timeMachineEnabled,
                                    cheatUnlocked = uiState.settings.cheatConsoleUnlocked,
                                    onAvatarClick = {
                                        avatarStudioInitial = currentLife.avatar
                                        avatarStudioCallback = { updated -> viewModel.updateAvatar(updated) }
                                        navController.navigate(Routes.AVATAR_STUDIO)
                                    },
                                    onTokenClick = { viewModel.openTokenShop() },
                                    onTimeMachineClick = { navController.navigate(Routes.TIME_MACHINE) },
                                    onCheatClick = { viewModel.openCheatMenuIfUnlocked() }
                                )
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        top = innerPadding.calculateTopPadding(),
                                        bottom = bottomDockPadding
                                    )
                            ) {
                                if (useRail) {
                                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                        MainTab.entries.forEach { tab ->
                                            val selected = activeTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { activeTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label) }
                                            )
                                        }
                                    }
                                }

                                Box(
                                    contentAlignment = Alignment.TopCenter,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                ) {
                                    Crossfade(
                                        targetState = activeTab,
                                        modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
                                        label = "main_tab_crossfade"
                                    ) { tab ->
                                        when (tab) {
                                            MainTab.LIFE -> LifeFeedScreen(
                                                life = currentLife,
                                                godModeActive = uiState.wallet.godModeUnlocked,
                                                onAgeUp = { viewModel.ageUp() },
                                                onResolveDecision = { choiceId -> viewModel.resolveDecision(choiceId) },
                                                onContinueGeneration = { child ->
                                                    creatorParentLegacy = currentLife
                                                    creatorInheritedChild = child
                                                    creatorDraft = CreatorDraft.initial(parentLegacy = currentLife, inheritedChild = child)
                                                    navController.navigate(Routes.CREATOR)
                                                },
                                                onStartFreshLife = {
                                                    creatorParentLegacy = null
                                                    creatorInheritedChild = null
                                                    creatorDraft = CreatorDraft.initial()
                                                    navController.navigate(Routes.CREATOR)
                                                }
                                            )
                                            MainTab.ACTIVITIES -> ActivitiesScreen(
                                                life = currentLife,
                                                wallet = uiState.wallet,
                                                onLaunchBeachGame = {
                                                    viewModel.startBeachSession()
                                                    navController.navigate(Routes.BEACH)
                                                },
                                                onLaunchWorkoutGame = { navController.navigate(Routes.WORKOUT) },
                                                onPerformAction = { action -> viewModel.performActivity(action) },
                                                onEmigrate = { dest -> viewModel.emigrate(dest) },
                                                onOpenTokenShop = { viewModel.openTokenShop() }
                                            )
                                            MainTab.CAREER -> OccupationScreen(
                                                life = currentLife,
                                                wallet = uiState.wallet,
                                                allCareersUnlocked = uiState.wallet.allCareersUnlocked,
                                                onApplyPosting = { posting -> viewModel.startJobApplication(posting) },
                                                onAnswerInterview = { idx -> viewModel.answerInterview(idx) },
                                                onNegotiateOffer = { viewModel.negotiateJobOffer() },
                                                onAcceptOffer = { viewModel.acceptJobOffer() },
                                                onDeclineOffer = { viewModel.declineJobOffer() },
                                                onSetWorkload = { load -> viewModel.setWorkload(load) },
                                                onWorkHarder = { viewModel.workHarder() },
                                                onAskRaise = { viewModel.askForRaise() },
                                                onAskPromotion = { viewModel.askForPromotion() },
                                                onNetwork = { viewModel.networkCoworkers() },
                                                onTakePto = { viewModel.takePto() },
                                                onRetire = { viewModel.retireFromCareer() },
                                                onQuitJob = { viewModel.quitJob() },
                                                onTakePartTime = { pt -> viewModel.takePartTimeJob(pt) },
                                                onQuitPartTime = { viewModel.quitPartTimeJob() },
                                                onDoFreelance = { gig -> viewModel.doFreelanceGig(gig) },
                                                onEnrollHigherEd = { campusId, major, grad, funding ->
                                                    viewModel.enrollHigherEducation(campusId, major, grad, funding)
                                                },
                                                onStudyHarder = { viewModel.studyHarder() },
                                                onDropOut = { viewModel.dropOutOfSchool() },
                                                onLeaveOrphanage = { viewModel.leaveOrphanageEarly() },
                                                onPayOffLoan = { viewModel.payOffStudentLoan() }
                                            )
                                            MainTab.ASSETS -> AssetsScreen(
                                                life = currentLife,
                                                wallet = uiState.wallet,
                                                onBuyAsset = { asset -> viewModel.buyAsset(asset) },
                                                onSellAsset = { assetId -> viewModel.sellAsset(assetId) },
                                                onActivateKeepsake = { id, replaceId -> viewModel.activateKeepsake(id, replaceId) },
                                                onDeactivateKeepsake = { id -> viewModel.deactivateKeepsake(id) },
                                                onRequestCustodial = { viewModel.requestCustodialApproval() },
                                                onBuyMarket = { id, cash -> viewModel.buyMarket(id, cash) },
                                                onSellMarket = { id, units -> viewModel.sellMarket(id, units) },
                                                onPlaceOrder = { id, type, px, qty, all -> viewModel.placeMarketOrder(id, type, px, qty, all) },
                                                onCancelOrder = { orderId -> viewModel.cancelMarketOrder(orderId) },
                                                onSetDca = { id, annual -> viewModel.setMarketDca(id, annual) },
                                                onRemoveDca = { planId -> viewModel.removeMarketDca(planId) },
                                                onToggleWatchlist = { id -> viewModel.toggleWatchlist(id) },
                                                onToggleDrip = { id -> viewModel.toggleDrip(id) },
                                                onHireAdvisor = { tier -> viewModel.hireAdvisor(tier) },
                                                onFireAdvisor = { viewModel.fireAdvisor() },
                                                onUpdateAdvisor = { strat, auto -> viewModel.updateAdvisorSettings(strat, auto) },
                                                onAskMarketOpinion = { id -> viewModel.askMarketOpinion(id) }
                                            )
                                            MainTab.SOCIAL -> RelationshipsScreen(
                                                life = currentLife,
                                                onInteract = { id, act -> viewModel.interactRelationship(id, act) },
                                                onMeetNew = { kind -> viewModel.meetSomeoneNew(kind) }
                                            )
                                            MainTab.STATS -> StatsLegacyScreen(
                                                life = currentLife,
                                                settings = uiState.settings,
                                                legacies = uiState.legacies,
                                                onToggleSound = { viewModel.setSoundEnabled(it) },
                                                onToggleHaptics = { viewModel.setHapticsEnabled(it) },
                                                onToggleDarkMode = { viewModel.setDarkModeEnabled(it) },
                                                onToggleTimeMachine = { viewModel.setTimeMachineEnabled(it) },
                                                onVersionTap = { viewModel.onVersionTapped(inGame = true) },
                                                onOpenCheatMenu = { viewModel.openCheatMenuIfUnlocked() },
                                                onStartFreshLife = {
                                                    creatorParentLegacy = null
                                                    creatorInheritedChild = null
                                                    creatorDraft = CreatorDraft.initial()
                                                    navController.navigate(Routes.CREATOR)
                                                },
                                                onReturnToMenu = {
                                                    viewModel.closeCheatMenu()
                                                    navController.popBackStack(Routes.HOME_MENU, inclusive = false)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!useRail) {
                            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                                MockupBottomContainer(
                                    life = currentLife,
                                    activeTab = activeTab,
                                    onTabSelected = { tab ->
                                        activeTab = if (activeTab == tab) MainTab.LIFE else tab
                                    },
                                    onAgeUp = { viewModel.ageUp() },
                                    canAgeUp = currentLife.isAlive && currentLife.pendingDecision == null && currentLife.pendingSchoolStage == null,
                                    onClickStats = {
                                        activeTab = if (activeTab == MainTab.STATS) MainTab.LIFE else MainTab.STATS
                                    },
                                    onSolidHeightMeasured = { heightPx ->
                                        bottomDockHeightPx = heightPx
                                    }
                                )
                            }
                        }
                    }
                }

                if (uiState.showCheatMenuSheet) {
                    CheatMenuModalSheet(
                        wallet = uiState.wallet,
                        country = currentLife.country,
                        onDismiss = { viewModel.closeCheatMenu() },
                        onAddMoney = { amount -> viewModel.cheatAddMoney(amount) },
                        onAddTokens = { amount -> viewModel.cheatAddTokens(amount) },
                        onMaxStats = { viewModel.cheatMaxStats() },
                        onRefillShovel = { viewModel.cheatRefillShovel() },
                        onToggleFreeTimeMachine = { viewModel.cheatToggleFlag(tmFree = it) },
                        onToggleGodMode = { viewModel.cheatToggleFlag(godMode = it) },
                        onToggleAllCareers = { viewModel.cheatToggleFlag(allCareers = it) },
                        onToggleBypassEvents = { viewModel.cheatToggleFlag(bypassEvents = it) }
                    )
                }

                if (currentLife.isAlive && currentLife.pendingSchoolStage != null) {
                    PreCollegeSchoolPickerDialog(
                        life = currentLife,
                        activeKeepsakes = uiState.wallet.activeKeepsakes.toSet(),
                        onSelectSchool = { schoolId -> viewModel.selectPreCollegeSchool(schoolId) }
                    )
                }
            }
        }
    }

    if (uiState.showTokenShopSheet) {
        TokenShopDialog(
            tokens = uiState.wallet.tokens,
            onDismiss = { viewModel.closeTokenShop() }
        )
    }

    if (uiState.showCheatKeyDialog) {
        CheatKeyDialog(
            errorText = uiState.cheatKeyError,
            onDismiss = { viewModel.dismissCheatKeyDialog() },
            onSubmit = { key -> viewModel.submitCheatKey(key) }
        )
    }
}
