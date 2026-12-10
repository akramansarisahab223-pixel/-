package com.example

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.SoundEngine
import com.example.data.GameDatabase
import com.example.data.GameMode
import com.example.data.GameRepository
import com.example.game.GameView
import com.example.ui.AchievementsScreen
import com.example.ui.AlienCodexScreen
import com.example.ui.AppScreen
import com.example.ui.LeaderboardScreen
import com.example.ui.MainMenuScreen
import com.example.ui.MissionSelectScreen
import com.example.ui.SettingsScreen
import com.example.ui.SkyRescueViewModel
import com.example.ui.SupplyStoreScreen
import com.example.ui.UpgradeHangarScreen
import com.example.ui.theme.SkyRescueTheme
import com.example.ui.theme.SpaceVoid

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureImmersiveFullscreen()
        setContent {
            SkyRescueTheme {
                SkyRescueApp()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            configureImmersiveFullscreen()
        }
    }

    private fun configureImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val params = window.attributes
            params.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            window.attributes = params
        }
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun SkyRescueApp() {
    val soundEngine = remember { SoundEngine() }
    DisposableEffect(Unit) {
        onDispose {
            soundEngine.release()
        }
    }

    val viewModel: SkyRescueViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dao = GameDatabase.getInstance(app).gameDao()
                SkyRescueViewModel(GameRepository(dao))
            }
        }
    )

    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val selectedMissionId by viewModel.selectedMissionId.collectAsStateWithLifecycle()
    val activeMode by viewModel.activeGameMode.collectAsStateWithLifecycle()
    val profile by viewModel.profileState.collectAsStateWithLifecycle()
    val recentRuns by viewModel.recentRunsState.collectAsStateWithLifecycle()
    val topScores by viewModel.topScoresState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val lastSpinReward by viewModel.lastSpinReward.collectAsStateWithLifecycle()

    val rootView = LocalView.current
    DisposableEffect(currentScreen) {
        rootView.keepScreenOn = (currentScreen == AppScreen.GAME)
        onDispose {
            rootView.keepScreenOn = false
        }
    }

    LaunchedEffect(profile.soundEnabled) {
        soundEngine.isEnabled = profile.soundEnabled
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = SpaceVoid,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { _ ->
        when (currentScreen) {
            AppScreen.MENU -> MainMenuScreen(
                profile = profile,
                selectedMissionId = selectedMissionId,
                lastSpinReward = lastSpinReward,
                onSelectMission = viewModel::selectMission,
                onPlayMission = viewModel::launchGame,
                onNavigate = viewModel::navigateTo,
                onClaimDailyReward = { viewModel.claimDailyReward(profile) },
                onSpinQuantumWheel = { viewModel.spinQuantumWheel(profile) },
                onClearSpinReward = viewModel::clearSpinReward,
                onCycleWeapon = { viewModel.cycleUnlockedWeapon(profile) }
            )

            AppScreen.MISSIONS -> MissionSelectScreen(
                profile = profile,
                onLaunchMission = { id ->
                    viewModel.launchGame(GameMode.MISSION, id)
                },
                onBack = { viewModel.navigateTo(AppScreen.MENU) }
            )

            AppScreen.UPGRADES -> UpgradeHangarScreen(
                profile = profile,
                onUpgrade = { type -> viewModel.upgradeSystem(profile, type) },
                onSelectSkin = { skin -> viewModel.selectOrUnlockSkin(profile, skin) },
                onSelectWeapon = { weapon -> viewModel.selectOrUnlockWeapon(profile, weapon) },
                onBack = { viewModel.navigateTo(AppScreen.MENU) }
            )

            AppScreen.STORE -> SupplyStoreScreen(
                profile = profile,
                recentRuns = recentRuns,
                onBuyCrate = { diamonds, coins ->
                    viewModel.buySupplyCrate(profile, diamonds, coins)
                },
                onBack = { viewModel.navigateTo(AppScreen.MENU) }
            )

            AppScreen.ACHIEVEMENTS -> AchievementsScreen(
                profile = profile,
                onBack = { viewModel.navigateTo(AppScreen.MENU) }
            )

            AppScreen.LEADERBOARD -> LeaderboardScreen(
                profile = profile,
                topScores = topScores,
                onBack = { viewModel.navigateTo(AppScreen.MENU) }
            )

            AppScreen.CODEX -> AlienCodexScreen(
                onBack = { viewModel.navigateTo(AppScreen.MENU) }
            )

            AppScreen.SETTINGS -> SettingsScreen(
                profile = profile,
                onSaveSettings = { sound, haptics, difficulty, callsign ->
                    soundEngine.isEnabled = sound
                    viewModel.saveSettings(profile, sound, haptics, difficulty, callsign)
                },
                onBack = { viewModel.navigateTo(AppScreen.MENU) }
            )

            AppScreen.GAME -> GameView(
                mode = activeMode,
                missionId = selectedMissionId,
                profile = profile,
                soundEngine = soundEngine,
                onCycleWeapon = { viewModel.cycleUnlockedWeapon(profile) },
                onRunCompleted = { payload ->
                    viewModel.recordFlightRun(profile, payload)
                },
                onExitToMenu = { viewModel.navigateTo(AppScreen.MENU) }
            )
        }
    }
}
