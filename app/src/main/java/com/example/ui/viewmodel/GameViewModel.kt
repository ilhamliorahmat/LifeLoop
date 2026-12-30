package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffectsManager
import com.example.data.local.LifeLoopDatabase
import com.example.data.preferences.SettingsDataStore
import com.example.data.repository.GameRepository
import com.example.domain.engine.*
import com.example.domain.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.max

data class MainUiState(
    val isLoading: Boolean = true,
    val life: LifeState? = null,
    val wallet: WalletState = WalletState(),
    val settings: AppSettings = AppSettings(),
    val snapshots: List<TimeSnapshotSummary> = emptyList(),
    val legacies: List<LegacySummary> = emptyList(),
    val beachSession: BeachDigSession? = null,
    val toastMessage: String? = null,
    val showCheatKeyDialog: Boolean = false,
    val cheatKeyError: String? = null,
    val showCheatMenuSheet: Boolean = false,
    val showTokenShopSheet: Boolean = false,
    val versionTapCount: Int = 0
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val db = LifeLoopDatabase.getInstance(application)
    private val prefs = SettingsDataStore(application)
    private val repo = GameRepository(db.lifeLoopDao(), prefs)
    private val soundManager = SoundEffectsManager()

    private val _beachSession = MutableStateFlow<BeachDigSession?>(null)
    private val _toastMessage = MutableStateFlow<String?>(null)
    private val _showCheatKeyDialog = MutableStateFlow(false)
    private val _cheatKeyError = MutableStateFlow<String?>(null)
    private val _showCheatMenuSheet = MutableStateFlow(false)
    private val _showTokenShopSheet = MutableStateFlow(false)
    private val _versionTapCount = MutableStateFlow(0)
    private var lastVersionTapMs = 0L
    private var pendingCheatFromInGame = false

    private val _soundEvents = MutableSharedFlow<SoundCue>(extraBufferCapacity = 8)
    val soundEvents: SharedFlow<SoundCue> = _soundEvents.asSharedFlow()

    val uiState: StateFlow<MainUiState> = combine(
        repo.activeLifeFlow,
        repo.walletFlow,
        repo.settingsFlow,
        repo.timeSnapshotsFlow,
        repo.legaciesFlow,
        _beachSession,
        _toastMessage,
        _showCheatKeyDialog,
        _cheatKeyError,
        _showCheatMenuSheet,
        _showTokenShopSheet,
        _versionTapCount
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        MainUiState(
            isLoading = false,
            life = values[0] as LifeState?,
            wallet = values[1] as WalletState,
            settings = values[2] as AppSettings,
            snapshots = values[3] as List<TimeSnapshotSummary>,
            legacies = values[4] as List<LegacySummary>,
            beachSession = values[5] as BeachDigSession?,
            toastMessage = values[6] as String?,
            showCheatKeyDialog = values[7] as Boolean,
            cheatKeyError = values[8] as String?,
            showCheatMenuSheet = values[9] as Boolean,
            showTokenShopSheet = values[10] as Boolean,
            versionTapCount = values[11] as Int
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            while (true) {
                delay(1000)
                val wallet = uiState.value.wallet
                if (wallet.shovelCharges == 0 && wallet.shovelCooldownUntilEpochMs > 0L &&
                    System.currentTimeMillis() >= wallet.shovelCooldownUntilEpochMs
                ) {
                    repo.updateShovel(charges = wallet.maxShovelCharges, cooldownUntilMs = 0L)
                }
            }
        }
    }

    private fun emitCue(cue: SoundCue) {
        val enabled = uiState.value.settings.soundEnabled
        soundManager.play(cue, enabled)
        _soundEvents.tryEmit(cue)
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun startNewLife(
        firstName: String,
        lastName: String,
        gender: Gender,
        country: CountryProfile,
        background: BackgroundTier,
        timeStepMode: TimeStepMode,
        avatar: AvatarConfig,
        traits: List<LifeTrait>,
        parentLegacy: LifeState? = null,
        inheritedChild: RelationshipPerson? = null,
        raisedAsOrphan: Boolean = false,
        onReady: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val gen = if (parentLegacy != null) parentLegacy.generation + 1 else 1
            val newLife = SimulationEngine.createNewLife(
                firstName = firstName,
                lastName = lastName,
                gender = gender,
                country = country,
                background = background,
                timeStepMode = timeStepMode,
                avatar = avatar,
                traits = traits,
                generation = gen,
                parentLegacy = parentLegacy,
                inheritedChild = inheritedChild,
                raisedAsOrphan = raisedAsOrphan
            )
            repo.saveLifeState(newLife, recordSnapshot = true)
            emitCue(SoundCue.MILESTONE)
            onReady()
        }
    }

    fun updateAvatar(avatar: AvatarConfig) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            repo.saveLifeState(current.copy(avatar = avatar), recordSnapshot = false)
            emitCue(SoundCue.TAP)
        }
    }

    fun ageUp() {
        val current = uiState.value.life ?: return
        if (!current.isAlive) return
        viewModelScope.launch {
            val result = SimulationEngine.advanceStep(
                current,
                godMode = uiState.value.wallet.godModeUnlocked,
                bypassEvents = uiState.value.wallet.bypassEventsEnabled,
                activeKeepsakes = uiState.value.wallet.activeKeepsakes.toSet()
            )
            if (result.tokensEarned > 0) repo.addTokens(result.tokensEarned)
            repo.saveLifeState(result.state, recordSnapshot = true)
            emitCue(result.soundCue)
        }
    }

    fun resolveDecision(choiceId: String) {
        val current = uiState.value.life ?: return
        val wallet = uiState.value.wallet
        viewModelScope.launch {
            val result = SimulationEngine.resolveDecision(
                state = current,
                choiceId = choiceId,
                activeKeepsakes = wallet.activeKeepsakes.toSet(),
                knownKeepsakeIds = wallet.unlockedKeepsakes
            )
            if (result.tokensEarned > 0) repo.addTokens(result.tokensEarned)
            result.unlockedKeepsakeId?.let { keepsakeId ->
                val (newlyUnlocked, autoActivated) = repo.unlockKeepsake(keepsakeId, autoActivateIfSlotFree = true)
                val keepsakeName = MemoryKeepsakeCatalog.byId(keepsakeId)?.name ?: "Memory Keepsake"
                if (newlyUnlocked) {
                    _toastMessage.value = if (autoActivated) {
                        "Memory Earned: $keepsakeName (Auto-activated)"
                    } else {
                        "Memory Earned: $keepsakeName (Slots full: swap in Assets > Owned > Memories)"
                    }
                }
            }
            repo.saveLifeState(result.state, recordSnapshot = true)
            emitCue(result.soundCue)
        }
    }

    fun performActivity(action: ActivityAction) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = SimulationEngine.performActivity(
                state = current,
                action = action,
                activeKeepsakes = uiState.value.wallet.activeKeepsakes.toSet()
            )
            if (result.tokensEarned > 0) repo.addTokens(result.tokensEarned)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let {
                _toastMessage.value = "${it.title}: ${it.description}"
            }
        }
    }

    fun emigrate(destination: CountryProfile) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = SimulationEngine.emigrateToCountry(
                state = current,
                destination = destination,
                activeKeepsakes = uiState.value.wallet.activeKeepsakes.toSet()
            )
            repo.saveLifeState(result.state, recordSnapshot = true)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let {
                _toastMessage.value = "${it.title}: ${it.description}"
            }
        }
    }

    fun applyForCareer(template: CareerInfo) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = SimulationEngine.applyForCareer(current, template, uiState.value.wallet.allCareersUnlocked)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
        }
    }

    fun startJobApplication(posting: JobPosting) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = CareerEngine.startApplication(current, posting, uiState.value.wallet.allCareersUnlocked)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            if (result.state.pendingJobOffer == null) {
                result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
            }
        }
    }

    fun answerInterview(choiceIndex: Int) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = CareerEngine.answerInterview(current, choiceIndex, uiState.value.wallet.activeKeepsakes.toSet())
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            if (result.state.pendingJobOffer == null) {
                result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
            }
        }
    }

    fun negotiateJobOffer() {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = CareerEngine.negotiateOffer(current)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            if (result.state.pendingJobOffer == null || result.soundCue == SoundCue.TAP) {
                result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
            } else {
                _toastMessage.value = "Salary bumped +10%!"
            }
        }
    }

    fun acceptJobOffer() {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = CareerEngine.acceptOffer(current)
            repo.saveLifeState(result.state, recordSnapshot = true)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = "${it.title}: ${it.description}" }
        }
    }

    fun declineJobOffer() {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = CareerEngine.declineOffer(current)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
        }
    }

    fun setWorkload(workload: WorkLoad) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = CareerEngine.setWorkload(current, workload)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
        }
    }

    fun workHarder() {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = CareerEngine.workHarder(current, uiState.value.wallet.activeKeepsakes.toSet())
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
        }
    }

    fun askForRaise() {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = CareerEngine.askForRaise(current, uiState.value.wallet.activeKeepsakes.toSet())
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = "${it.title}: ${it.description}" }
        }
    }

    fun askForPromotion() {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = CareerEngine.askForPromotion(current, uiState.value.wallet.activeKeepsakes.toSet())
            repo.saveLifeState(result.state, recordSnapshot = true)
            if (result.tokensEarned > 0) repo.addTokens(result.tokensEarned)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = "${it.title}: ${it.description}" }
        }
    }

    fun networkCoworkers() {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = CareerEngine.networkWithCoworkers(current)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
        }
    }

    fun takePto() {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = CareerEngine.takePto(current)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
        }
    }

    fun takePartTimeJob(job: PartTimeJob) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = CareerEngine.takePartTimeJob(current, job)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = "${it.title}: ${it.description}" }
        }
    }

    fun quitPartTimeJob() {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = CareerEngine.quitPartTimeJob(current)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
        }
    }

    fun doFreelanceGig(gig: FreelanceGig) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = CareerEngine.doFreelanceGig(current, gig)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = "${it.title}: ${it.description}" }
        }
    }

    fun retireFromCareer() {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = CareerEngine.retire(current)
            repo.saveLifeState(result.state, recordSnapshot = true)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = "${it.title}: ${it.description}" }
        }
    }

    fun selectPreCollegeSchool(schoolId: String) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = SimulationEngine.selectPreCollegeSchool(
                state = current,
                schoolId = schoolId,
                activeKeepsakes = uiState.value.wallet.activeKeepsakes.toSet()
            )
            repo.saveLifeState(result.state, recordSnapshot = true)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = "${it.title}: ${it.description}" }
        }
    }

    fun enrollHigherEducation(
        campusId: String,
        major: String,
        gradSchool: Boolean = false,
        funding: EnrollmentFunding
    ) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = SimulationEngine.enrollHigherEducation(
                state = current,
                campusId = campusId,
                major = major,
                gradSchool = gradSchool,
                funding = funding,
                activeKeepsakes = uiState.value.wallet.activeKeepsakes.toSet()
            )
            repo.saveLifeState(result.state, recordSnapshot = true)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = "${it.title}: ${it.description}" }
        }
    }

    fun enrollUniversity(major: String, gradSchool: Boolean = false) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = SimulationEngine.enrollUniversity(
                state = current,
                major = major,
                gradSchool = gradSchool,
                activeKeepsakes = uiState.value.wallet.activeKeepsakes.toSet()
            )
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
        }
    }

    fun studyHarder() {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = SimulationEngine.studyHarder(
                state = current,
                activeKeepsakes = uiState.value.wallet.activeKeepsakes.toSet()
            )
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.deltaSummary.ifBlank { it.description } }
        }
    }

    fun dropOutOfSchool() {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = SimulationEngine.dropOutOfSchool(current)
            repo.saveLifeState(result.state, recordSnapshot = true)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
        }
    }

    fun leaveOrphanageEarly() {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = SimulationEngine.leaveOrphanageEarly(current)
            repo.saveLifeState(result.state, recordSnapshot = true)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
        }
    }

    fun payOffStudentLoan() {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = SimulationEngine.payOffStudentLoan(current)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
        }
    }

    fun quitJob() {
        val current = uiState.value.life ?: return
        if (current.currentCareer == null) return
        viewModelScope.launch {
            val result = CareerEngine.resignFullTime(current)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
        }
    }

    fun interactRelationship(personId: String, action: String) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = SimulationEngine.interactRelationship(
                state = current,
                personId = personId,
                action = action,
                activeKeepsakes = uiState.value.wallet.activeKeepsakes.toSet()
            )
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
        }
    }

    fun meetSomeoneNew(kind: String) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = SimulationEngine.meetSomeoneNew(current, kind)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
        }
    }

    fun buyAsset(template: AssetItem) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = SimulationEngine.buyAsset(current, template)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = "${it.title}: ${it.description}" }
        }
    }

    fun sellAsset(assetId: String) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = SimulationEngine.sellAsset(current, assetId)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
        }
    }

    fun requestCustodialApproval() {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = MarketEngine.requestCustodialApproval(current)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = "${it.title}: ${it.description}" }
        }
    }

    fun buyMarket(instrumentId: String, cashLocal: Double) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = MarketEngine.buyMarket(current, instrumentId, cashLocal, uiState.value.wallet.activeKeepsakes.toSet())
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
        }
    }

    fun sellMarket(instrumentId: String, units: Double) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = MarketEngine.sellMarket(current, instrumentId, units, uiState.value.wallet.activeKeepsakes.toSet())
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
        }
    }

    fun placeMarketOrder(
        instrumentId: String,
        type: MarketOrderType,
        targetPriceLocal: Double,
        amountOrUnits: Double,
        sellAll: Boolean
    ) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = MarketEngine.placeOrder(current, instrumentId, type, targetPriceLocal, amountOrUnits, sellAll)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
        }
    }

    fun cancelMarketOrder(orderId: String) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = MarketEngine.cancelOrder(current, orderId)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
        }
    }

    fun setMarketDca(instrumentId: String, annualAmountLocal: Double) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = MarketEngine.setDcaPlan(current, instrumentId, annualAmountLocal)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
        }
    }

    fun removeMarketDca(planId: String) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = MarketEngine.removeDcaPlan(current, planId)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
        }
    }

    fun toggleWatchlist(instrumentId: String) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val updated = MarketEngine.toggleWatchlist(current, instrumentId)
            repo.saveLifeState(updated, recordSnapshot = false)
            emitCue(SoundCue.TAP)
        }
    }

    fun toggleDrip(instrumentId: String) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val updated = MarketEngine.toggleDrip(current, instrumentId)
            repo.saveLifeState(updated, recordSnapshot = false)
            emitCue(SoundCue.TAP)
        }
    }

    fun hireAdvisor(tier: AdvisorTier) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = MarketEngine.hireAdvisor(current, tier)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = "${it.title}: ${it.description}" }
        }
    }

    fun fireAdvisor() {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = MarketEngine.fireAdvisor(current)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
        }
    }

    fun updateAdvisorSettings(strategy: AdvisorStrategy, autoRebalance: Boolean) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val updated = MarketEngine.updateAdvisorSettings(current, strategy, autoRebalance)
            repo.saveLifeState(updated, recordSnapshot = false)
            emitCue(SoundCue.TAP)
        }
    }

    fun askMarketOpinion(instrumentId: String) {
        val current = uiState.value.life ?: return
        viewModelScope.launch {
            val result = MarketEngine.askNpcOpinion(current, instrumentId)
            repo.saveLifeState(result.state, recordSnapshot = false)
            emitCue(result.soundCue)
            result.state.timeline.firstOrNull()?.let { _toastMessage.value = it.description }
        }
    }

    fun activateKeepsake(id: String, replaceId: String? = null) {
        val name = MemoryKeepsakeCatalog.byId(id)?.name ?: return
        viewModelScope.launch {
            val ok = repo.activateKeepsake(id, replaceId)
            if (ok) {
                emitCue(SoundCue.MILESTONE)
                val replacedName = replaceId?.let { MemoryKeepsakeCatalog.byId(it)?.name }
                _toastMessage.value = if (replacedName != null) {
                    "Deactivated $replacedName. Activated $name."
                } else {
                    "Activated $name."
                }
            } else {
                emitCue(SoundCue.WARNING)
                _toastMessage.value = "Deactivate one active memory first (max 3)."
            }
        }
    }

    fun deactivateKeepsake(id: String) {
        val name = MemoryKeepsakeCatalog.byId(id)?.name ?: return
        viewModelScope.launch {
            repo.deactivateKeepsake(id)
            emitCue(SoundCue.TAP)
            _toastMessage.value = "Deactivated $name."
        }
    }

    // --- Mini-Games ---

    fun startBeachSession() {
        val life = uiState.value.life ?: return
        val lucky = life.traits.contains(LifeTrait.LUCKY)
        _beachSession.value = MiniGameEngine.createBeachSession(lucky)
        emitCue(SoundCue.TAP)
    }

    fun digBeachTile(index: Int) {
        val life = uiState.value.life ?: return
        val session = _beachSession.value ?: return
        val wallet = uiState.value.wallet
        if (wallet.shovelCharges <= 0) {
            emitCue(SoundCue.WARNING)
            _toastMessage.value = "Shovel worn out. Wait for cooldown or refill with 1 Token."
            return
        }
        val (updatedSession, outcome) = MiniGameEngine.digTile(session, index, life.country)
        if (outcome == null) return
        _beachSession.value = updatedSession

        viewModelScope.launch {
            val remaining = wallet.shovelCharges - 1
            val cooldown = if (remaining == 0) System.currentTimeMillis() + MiniGameEngine.SHOVEL_COOLDOWN_MS else 0L
            repo.updateShovel(remaining, cooldown)

            if (outcome.tokenReward > 0) repo.addTokens(outcome.tokenReward)

            val arcadeBonusHappiness = if (
                outcome != BeachTileOutcome.EMPTY_SAND &&
                wallet.activeKeepsakes.contains(MemoryKeepsakeIds.FADED_ARCADE_TOKEN)
            ) 2 else 0
            val newStats = life.stats.copy(
                health = life.stats.health + outcome.healthDelta,
                happiness = life.stats.happiness + outcome.happinessDelta + arcadeBonusHappiness
            ).clamped()
            val localReward = if (outcome.cashReward > 0.0) SimulationEngine.localFxFromUsd(outcome.cashReward, life.country) else 0.0
            val newMoney = life.money + localReward
            val entry = if (outcome != BeachTileOutcome.EMPTY_SAND) {
                LifeEventEntry(
                    id = java.util.UUID.randomUUID().toString(),
                    ageMonths = life.ageMonths,
                    ageLabel = life.formattedAge(),
                    category = EventCategory.MINIGAME,
                    title = "Beach Dig: ${outcome.label}",
                    description = updatedSession.lastMessage
                )
            } else null

            val updatedLife = life.copy(
                money = newMoney,
                peakNetWorth = max(life.peakNetWorth, newMoney + life.totalAssetValue),
                stats = newStats,
                timeline = if (entry != null) (listOf(entry) + life.timeline).take(150) else life.timeline
            )
            repo.saveLifeState(updatedLife, recordSnapshot = false)
            emitCue(if (outcome == BeachTileOutcome.CRAB_PINCH) SoundCue.WARNING else SoundCue.DIG)
        }
    }

    fun refillShovelWithToken() {
        val wallet = uiState.value.wallet
        viewModelScope.launch {
            if (repo.spendToken(MiniGameEngine.SHOVEL_REFILL_TOKEN_COST)) {
                repo.updateShovel(wallet.maxShovelCharges, 0L)
                emitCue(SoundCue.MILESTONE)
                _toastMessage.value = "Shovel repaired and ready!"
            } else {
                emitCue(SoundCue.WARNING)
                _toastMessage.value = "Not enough Tokens. Earn more via milestones or wait for cooldown."
            }
        }
    }

    fun completeWorkoutSession(totalHealthGain: Int, totalStrengthGain: Int, totalLooksGain: Int) {
        val life = uiState.value.life ?: return
        val hasSweatband = uiState.value.wallet.activeKeepsakes.contains(MemoryKeepsakeIds.FRAYED_SWEATBAND)
        val finalHealthGain = totalHealthGain + if (hasSweatband) 2 else 0
        val finalStrengthGain = totalStrengthGain + if (hasSweatband) 2 else 0
        val finalLooksGain = totalLooksGain + if (hasSweatband) 2 else 0
        val finalAthleticsGain = if (hasSweatband) 4 else 3
        viewModelScope.launch {
            val newStats = life.stats.copy(
                health = life.stats.health + finalHealthGain,
                strength = life.stats.strength + finalStrengthGain,
                looks = life.stats.looks + finalLooksGain,
                happiness = life.stats.happiness + 5
            ).clamped()
            val newSkills = life.skills.copy(athletics = life.skills.athletics + finalAthleticsGain).clamped()
            val entry = LifeEventEntry(
                id = java.util.UUID.randomUUID().toString(),
                ageMonths = life.ageMonths,
                ageLabel = life.formattedAge(),
                category = EventCategory.MINIGAME,
                title = "Gym Workout Complete",
                description = "Pushed through a structured training set.",
                deltaSummary = "+$finalHealthGain Health, +$finalStrengthGain Strength, +$finalLooksGain Looks"
            )
            val gymCost = SimulationEngine.localActivityCost(ActivityAction.WORKOUT_MINIGAME, life.country)
            repo.saveLifeState(
                life.copy(
                    money = (life.money - gymCost).coerceAtLeast(0.0),
                    stats = newStats,
                    skills = newSkills,
                    timeline = (listOf(entry) + life.timeline).take(150)
                ),
                recordSnapshot = false
            )
            emitCue(SoundCue.MILESTONE)
        }
    }

    // --- Time Machine ---

    fun rewindToAge(targetAgeMonths: Int) {
        val life = uiState.value.life ?: return
        val wallet = uiState.value.wallet
        if (!uiState.value.settings.timeMachineEnabled) return
        if (targetAgeMonths < life.minRewindAgeMonths || targetAgeMonths >= life.ageMonths) return

        viewModelScope.launch {
            val cost = if (wallet.timeMachineFreeUnlocked) 0 else 1
            if (cost > 0 && !repo.spendToken(cost)) {
                emitCue(SoundCue.WARNING)
                _toastMessage.value = "Time Machine requires 1 Token."
                return@launch
            }
            val restored = repo.rewindToSnapshot(life.lifeId, targetAgeMonths)
            if (restored != null) {
                emitCue(SoundCue.REWIND)
                _toastMessage.value = "Rewound timeline back to ${restored.formattedAge()}."
            }
        }
    }

    // --- Settings, Token Shop & 5-Tap Master Key Cheat Menu ---

    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch { repo.updateSettings(soundEnabled = enabled) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { repo.updateSettings(hapticsEnabled = enabled) }
    fun setDarkModeEnabled(enabled: Boolean) = viewModelScope.launch { repo.updateSettings(darkModeEnabled = enabled) }
    fun setTimeMachineEnabled(enabled: Boolean) = viewModelScope.launch { repo.updateSettings(timeMachineEnabled = enabled) }

    fun openTokenShop() {
        emitCue(SoundCue.TAP)
        _showTokenShopSheet.value = true
    }

    fun closeTokenShop() {
        _showTokenShopSheet.value = false
    }

    fun onVersionTapped(inGame: Boolean = false) {
        val now = System.currentTimeMillis()
        if (now - lastVersionTapMs > 3000L) {
            _versionTapCount.value = 1
        } else {
            _versionTapCount.value += 1
        }
        lastVersionTapMs = now

        if (uiState.value.settings.cheatConsoleUnlocked && _versionTapCount.value >= 2) {
            _versionTapCount.value = 0
            if (inGame && uiState.value.life != null) {
                _showCheatMenuSheet.value = true
                emitCue(SoundCue.CHEAT)
            } else {
                _toastMessage.value = "Dev Mode unlocked. Open the Terminal icon in-game."
                emitCue(SoundCue.TAP)
            }
            return
        }

        if (_versionTapCount.value >= 5) {
            _versionTapCount.value = 0
            pendingCheatFromInGame = inGame
            _cheatKeyError.value = null
            _showCheatKeyDialog.value = true
            emitCue(SoundCue.TAP)
        }
    }

    fun dismissCheatKeyDialog() {
        _showCheatKeyDialog.value = false
        _cheatKeyError.value = null
        pendingCheatFromInGame = false
    }

    fun submitCheatKey(input: String) {
        if (CheatValidator.verifyMasterKey(input)) {
            _showCheatKeyDialog.value = false
            _cheatKeyError.value = null
            val openDrawerNow = pendingCheatFromInGame && uiState.value.life != null
            pendingCheatFromInGame = false
            viewModelScope.launch {
                repo.unlockCheatConsole()
                if (openDrawerNow) {
                    _showCheatMenuSheet.value = true
                } else {
                    _toastMessage.value = "Dev Mode unlocked. Available in-game."
                }
                emitCue(SoundCue.CHEAT)
            }
        } else {
            _cheatKeyError.value = "Invalid key."
            emitCue(SoundCue.WARNING)
        }
    }

    fun openCheatMenuIfUnlocked() {
        if (uiState.value.settings.cheatConsoleUnlocked && uiState.value.life != null) {
            _showCheatMenuSheet.value = true
        }
    }

    fun closeCheatMenu() {
        _showCheatMenuSheet.value = false
    }

    fun cheatAddMoney(usdAmount: Double) {
        val life = uiState.value.life ?: return
        viewModelScope.launch {
            val localizedAmount = SimulationEngine.localFxFromUsd(usdAmount, life.country)
            val newMoney = life.money + localizedAmount
            repo.saveLifeState(
                life.copy(
                    money = newMoney,
                    peakNetWorth = max(life.peakNetWorth, newMoney + life.totalAssetValue),
                    isCheatedRun = true
                ),
                recordSnapshot = false
            )
            emitCue(SoundCue.CHEAT)
            _toastMessage.value = "Injected ${SimulationEngine.formatMoney(localizedAmount, life.country.currencySymbol)}."
        }
    }

    fun cheatAddTokens(amount: Int) {
        viewModelScope.launch {
            repo.addTokens(amount)
            uiState.value.life?.let {
                repo.saveLifeState(it.copy(isCheatedRun = true), recordSnapshot = false)
            }
            emitCue(SoundCue.CHEAT)
            _toastMessage.value = "+$amount Tokens added."
        }
    }

    fun cheatMaxStats() {
        val life = uiState.value.life ?: return
        viewModelScope.launch {
            repo.saveLifeState(
                life.copy(
                    stats = RpgStats(100, 100, 100, 100, 100, 100, 100, 100),
                    skills = SkillSet(100, 100, 100, 100, 100, 100),
                    activeIllnesses = emptyList(),
                    isCheatedRun = true
                ),
                recordSnapshot = false
            )
            emitCue(SoundCue.CHEAT)
            _toastMessage.value = "All RPG stats & skills maximized."
        }
    }

    fun cheatRefillShovel() {
        viewModelScope.launch {
            repo.updateShovel(3, 0L)
            emitCue(SoundCue.CHEAT)
            _toastMessage.value = "Beach Shovel refilled."
        }
    }

    fun cheatToggleFlag(
        tmFree: Boolean? = null,
        godMode: Boolean? = null,
        allCareers: Boolean? = null,
        bypassEvents: Boolean? = null
    ) {
        viewModelScope.launch {
            repo.setCheatFlags(
                tmFree = tmFree,
                godMode = godMode,
                allCareers = allCareers,
                bypassEvents = bypassEvents
            )
            uiState.value.life?.let { life ->
                val updated = life.copy(
                    isCheatedRun = true,
                    pendingDecision = if (bypassEvents == true) null else life.pendingDecision,
                    pendingDecisionQueue = if (bypassEvents == true) emptyList() else life.pendingDecisionQueue
                )
                repo.saveLifeState(updated, recordSnapshot = false)
            }
            emitCue(SoundCue.CHEAT)
        }
    }
}
