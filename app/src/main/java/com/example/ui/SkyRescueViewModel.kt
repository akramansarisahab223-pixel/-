package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DifficultyMode
import com.example.data.FlightRun
import com.example.data.FlightRunPayload
import com.example.data.GameMode
import com.example.data.GameRepository
import com.example.data.HeroWeapon
import com.example.data.PilotProfile
import com.example.data.ShipSkin
import com.example.data.SpinReward
import com.example.data.UpgradeType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
    MENU,
    MISSIONS,
    UPGRADES,
    STORE,
    ACHIEVEMENTS,
    LEADERBOARD,
    CODEX,
    SETTINGS,
    GAME
}

class SkyRescueViewModel(
    private val repository: GameRepository
) : ViewModel() {

    private val _currentScreen = MutableStateFlow(AppScreen.MENU)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _selectedMissionId = MutableStateFlow(1)
    val selectedMissionId: StateFlow<Int> = _selectedMissionId.asStateFlow()

    private val _activeGameMode = MutableStateFlow(GameMode.MISSION)
    val activeGameMode: StateFlow<GameMode> = _activeGameMode.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _lastSpinReward = MutableStateFlow<SpinReward?>(null)
    val lastSpinReward: StateFlow<SpinReward?> = _lastSpinReward.asStateFlow()

    val profileState: StateFlow<PilotProfile> = repository.observePilotProfile()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = PilotProfile()
        )

    val recentRunsState: StateFlow<List<FlightRun>> = repository.observeRecentRuns()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val topScoresState: StateFlow<List<FlightRun>> = repository.observeTopScores()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    fun selectMission(missionId: Int) {
        _selectedMissionId.value = missionId.coerceIn(1, 10)
    }

    fun launchGame(mode: GameMode, missionId: Int = _selectedMissionId.value) {
        _activeGameMode.value = mode
        _selectedMissionId.value = missionId.coerceIn(1, 10)
        _currentScreen.value = AppScreen.GAME
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun clearSpinReward() {
        _lastSpinReward.value = null
    }

    fun spinQuantumWheel(profile: PilotProfile) {
        viewModelScope.launch {
            repository.spinQuantumWheel(profile)
                .onSuccess { reward ->
                    _lastSpinReward.value = reward
                    _statusBanner.value = "Quantum Spin: ${reward.label}!"
                }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun upgradeSystem(profile: PilotProfile, upgradeType: UpgradeType) {
        viewModelScope.launch {
            repository.upgradeSystem(profile, upgradeType)
                .onSuccess { _statusBanner.value = it }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun selectOrUnlockSkin(profile: PilotProfile, skin: ShipSkin) {
        viewModelScope.launch {
            repository.selectOrUnlockSkin(profile, skin)
                .onSuccess { _statusBanner.value = it }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun selectOrUnlockWeapon(profile: PilotProfile, weapon: HeroWeapon) {
        viewModelScope.launch {
            repository.selectOrUnlockWeapon(profile, weapon)
                .onSuccess { _statusBanner.value = it }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun cycleUnlockedWeapon(profile: PilotProfile): HeroWeapon {
        val unlocked = HeroWeapon.entries.filter { profile.unlockedWeapons.contains(it.name) }
            .ifEmpty { listOf(HeroWeapon.PLASMA_BLASTER) }
        val idx = unlocked.indexOf(profile.selectedWeapon)
        val next = unlocked[(idx + 1) % unlocked.size]
        selectOrUnlockWeapon(profile, next)
        return next
    }

    fun buySupplyCrate(profile: PilotProfile, diamondCost: Long, coinsGranted: Long) {
        viewModelScope.launch {
            repository.buySupplyCrate(profile, diamondCost, coinsGranted)
                .onSuccess { _statusBanner.value = it }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun claimDailyReward(profile: PilotProfile) {
        viewModelScope.launch {
            repository.claimDailyReward(profile)
                .onSuccess { _statusBanner.value = it }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun saveSettings(
        profile: PilotProfile,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean,
        difficulty: DifficultyMode,
        callsign: String? = null
    ) {
        viewModelScope.launch {
            repository.updateSettings(profile, soundEnabled, hapticsEnabled, difficulty, callsign)
                .onSuccess {
                    if (!callsign.isNullOrBlank()) {
                        _statusBanner.value = "Pilot callsign updated!"
                    }
                }
        }
    }

    fun recordFlightRun(profile: PilotProfile, payload: FlightRunPayload) {
        viewModelScope.launch {
            repository.recordFlightRun(profile, payload)
        }
    }
}
