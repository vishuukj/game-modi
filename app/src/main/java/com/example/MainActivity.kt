package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GameMode
import com.example.ui.AppScreen
import com.example.ui.GameViewModel
import com.example.ui.components.StadiumViewport
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.CharacterSelectScreen
import com.example.ui.screens.LoadingScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.ModeSelectScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ObsidianBg

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        setContent {
            MyApplicationTheme {
                PoliticalBattleRoyaleApp(viewModel)
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (viewModel.onKeyDown(keyCode)) return true
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (viewModel.onKeyUp(keyCode)) return true
        return super.onKeyUp(keyCode, event)
    }
}

@Composable
private fun PoliticalBattleRoyaleApp(vm: GameViewModel) {
    val screen by vm.screen.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val history by vm.matchHistory.collectAsStateWithLifecycle()
    val survivalBoard by vm.survivalLeaderboard.collectAsStateWithLifecycle()
    val selectedMode by vm.selectedMode.collectAsStateWithLifecycle()
    val p1CharId by vm.p1CharId.collectAsStateWithLifecycle()
    val p1SkinId by vm.p1SkinId.collectAsStateWithLifecycle()
    val p2CharId by vm.p2CharId.collectAsStateWithLifecycle()
    val difficulty by vm.difficulty.collectAsStateWithLifecycle()
    val hud by vm.hud.collectAsStateWithLifecycle()
    val paused by vm.paused.collectAsStateWithLifecycle()
    val practiceDrawerOpen by vm.practiceDrawerOpen.collectAsStateWithLifecycle()
    val lastStats by vm.lastStats.collectAsStateWithLifecycle()
    val newAchievements by vm.newAchievements.collectAsStateWithLifecycle()
    val roomState by vm.roomState.collectAsStateWithLifecycle()

    val orbitShowcase = screen == AppScreen.MAIN_MENU || screen == AppScreen.CHARACTER_SELECT

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        // Persistent live 3D OpenGL ES 2.0 Stadium viewport beneath all UI screens
        if (screen != AppScreen.SPLASH) {
            StadiumViewport(
                renderer = vm.renderer,
                orbitEnabled = orbitShowcase,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Crossfade(targetState = screen, label = "screen_transition") { current ->
            when (current) {
                AppScreen.SPLASH -> SplashScreen(onFinish = { vm.navigateTo(AppScreen.MAIN_MENU) })
                AppScreen.MAIN_MENU -> MainMenuScreen(
                    profile = profile,
                    onQuickFight = { vm.launchMatch() },
                    onNavigate = { vm.navigateTo(it) },
                )
                AppScreen.MODE_SELECT -> ModeSelectScreen(
                    onSelectMode = { vm.selectMode(it) },
                    onBack = { vm.navigateBack() },
                )
                AppScreen.CHARACTER_SELECT -> CharacterSelectScreen(
                    mode = selectedMode,
                    profile = profile,
                    p1CharId = p1CharId,
                    p1SkinId = p1SkinId,
                    p2CharId = p2CharId,
                    difficulty = difficulty,
                    onSelectP1 = { vm.selectP1Character(it) },
                    onSelectSkin = { vm.selectP1Skin(it) },
                    onUnlockSkin = { c, s, cost -> vm.unlockSkin(c, s, cost) },
                    onSelectP2 = { vm.selectP2Character(it) },
                    onSelectDifficulty = { vm.setDifficulty(it) },
                    onStartFight = { vm.launchMatch() },
                    onBack = { vm.navigateBack() },
                )
                AppScreen.LOBBY -> LobbyScreen(
                    room = roomState,
                    onCreateRoom = { vm.createRoom(it) },
                    onJoinRoom = { vm.joinRoomCode(it) },
                    onToggleReady = { vm.toggleRoomReady() },
                    onUpdateServerUrl = { vm.updateServerUrl(it) },
                    onLaunchLocal2P = {
                        vm.selectMode(GameMode.LOCAL_2P)
                        vm.launchMatch()
                    },
                    onLaunchVsAi = {
                        vm.selectMode(GameMode.VS_AI)
                        vm.launchMatch()
                    },
                    onBack = { vm.navigateBack() },
                )
                AppScreen.LOADING -> LoadingScreen(
                    mode = selectedMode,
                    p1CharId = p1CharId,
                    p2CharId = p2CharId,
                )
                AppScreen.BATTLE -> BattleScreen(
                    hud = hud,
                    paused = paused,
                    showFps = settings.showFps,
                    showHitboxes = settings.showHitboxes,
                    practiceDrawerOpen = practiceDrawerOpen,
                    practiceUnlimitedHp = vm.engine.practiceUnlimitedHp,
                    practiceDummyMode = vm.engine.practiceDummyMode,
                    onMoveP1 = { mx, mz -> vm.setP1Move(mx, mz) },
                    onBlockP1 = { vm.setP1Block(it) },
                    onP1Action = { lp, hp, lk, hk, sp, gr, jm, dg ->
                        vm.triggerP1Action(lp, hp, lk, hk, sp, gr, jm, dg)
                    },
                    onMoveP2 = { mx, mz -> vm.setP2Move(mx, mz) },
                    onP2Action = { lp, lk, sp -> vm.triggerP2Action(lightPunch = lp, lightKick = lk, special = sp) },
                    onTogglePause = { vm.togglePause() },
                    onTogglePracticeDrawer = { vm.togglePracticeDrawer() },
                    onSetUnlimitedHp = { vm.setPracticeUnlimitedHp(it) },
                    onSetDummyMode = { vm.setPracticeDummyMode(it) },
                    onSetShowHitboxes = { vm.setShowHitboxes(it) },
                    onResetPractice = { vm.resetPracticePositions() },
                    onRestart = { vm.rematch() },
                    onOpenSettings = { vm.navigateTo(AppScreen.SETTINGS) },
                    onExitToMenu = { vm.navigateTo(AppScreen.MAIN_MENU) },
                )
                AppScreen.RESULTS -> lastStats?.let { stats ->
                    ResultsScreen(
                        stats = stats,
                        newAchievements = newAchievements,
                        onRematch = { vm.rematch() },
                        onChangeFighter = { vm.navigateTo(AppScreen.CHARACTER_SELECT) },
                        onMainMenu = { vm.navigateTo(AppScreen.MAIN_MENU) },
                    )
                }
                AppScreen.SETTINGS -> SettingsScreen(
                    settings = settings,
                    onUpdate = { vm.updateSettings(it) },
                    onBack = { vm.navigateBack() },
                )
                AppScreen.PROFILE -> ProfileScreen(
                    profile = profile,
                    history = history,
                    survivalBoard = survivalBoard,
                    onSaveName = { vm.updateDisplayName(it) },
                    onBack = { vm.navigateBack() },
                )
            }
        }
    }
}
