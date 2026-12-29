package com.example.ui

import android.app.Application
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GameAudioManager
import com.example.data.AchievementDef
import com.example.data.AppDatabase
import com.example.data.GameRepository
import com.example.data.GameSettingsEntity
import com.example.data.MatchHistoryEntity
import com.example.data.PlayerProfileEntity
import com.example.engine3d.StadiumRenderer
import com.example.game.Difficulty
import com.example.game.FighterInput
import com.example.game.GameEngine
import com.example.game.GameMode
import com.example.game.GameSoundEvent
import com.example.game.GraphicsQuality
import com.example.game.HudSnapshot
import com.example.game.MatchStats
import com.example.game.PracticeDummyMode
import com.example.game.RosterConfig
import com.example.multiplayer.ConnectionStatus
import com.example.multiplayer.RoomCodeGenerator
import com.example.multiplayer.RoomState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
    SPLASH,
    MAIN_MENU,
    MODE_SELECT,
    CHARACTER_SELECT,
    LOBBY,
    LOADING,
    BATTLE,
    RESULTS,
    SETTINGS,
    PROFILE,
}

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val repo = GameRepository(db.gameDao())
    val audio = GameAudioManager(app)
    val engine = GameEngine()

    val profile: StateFlow<PlayerProfileEntity> = repo.profile.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerProfileEntity(),
    )
    val settings: StateFlow<GameSettingsEntity> = repo.settings.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), GameSettingsEntity(),
    )
    val matchHistory: StateFlow<List<MatchHistoryEntity>> = repo.history.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )
    val survivalLeaderboard: StateFlow<List<MatchHistoryEntity>> = repo.survivalLeaderboard.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )

    private val _screen = MutableStateFlow(AppScreen.SPLASH)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _selectedMode = MutableStateFlow(GameMode.VS_AI)
    val selectedMode: StateFlow<GameMode> = _selectedMode.asStateFlow()

    private val _p1CharId = MutableStateFlow("goldcrest")
    val p1CharId: StateFlow<String> = _p1CharId.asStateFlow()

    private val _p1SkinId = MutableStateFlow("classic")
    val p1SkinId: StateFlow<String> = _p1SkinId.asStateFlow()

    private val _p2CharId = MutableStateFlow("ironhart")
    val p2CharId: StateFlow<String> = _p2CharId.asStateFlow()

    private val _difficulty = MutableStateFlow(Difficulty.MEDIUM)
    val difficulty: StateFlow<Difficulty> = _difficulty.asStateFlow()

    private val _hud = MutableStateFlow(engine.snapshot(60))
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    private val _paused = MutableStateFlow(false)
    val paused: StateFlow<Boolean> = _paused.asStateFlow()

    private val _practiceDrawerOpen = MutableStateFlow(false)
    val practiceDrawerOpen: StateFlow<Boolean> = _practiceDrawerOpen.asStateFlow()

    private val _lastStats = MutableStateFlow<MatchStats?>(null)
    val lastStats: StateFlow<MatchStats?> = _lastStats.asStateFlow()

    private val _newAchievements = MutableStateFlow<List<AchievementDef>>(emptyList())
    val newAchievements: StateFlow<List<AchievementDef>> = _newAchievements.asStateFlow()

    private val _roomState = MutableStateFlow(RoomState())
    val roomState: StateFlow<RoomState> = _roomState.asStateFlow()

    private val _graphicsQuality = MutableStateFlow(GraphicsQuality.HIGH)
    val graphicsQuality: StateFlow<GraphicsQuality> = _graphicsQuality.asStateFlow()

    val renderer = StadiumRenderer(engine) { snap ->
        _hud.value = snap
    }

    // Track held keyboard keys for responsive desktop/tablet dual-player input
    private val heldKeys = HashSet<Int>()

    init {
        engine.onSound = { event -> audio.play(event) }
        engine.onHaptic = { heavy -> audio.vibrate(heavy) }
        engine.onMatchFinished = { stats ->
            viewModelScope.launch {
                val earned = repo.recordMatch(stats)
                _newAchievements.value = earned
                _lastStats.value = stats
                _screen.value = AppScreen.RESULTS
            }
        }
        viewModelScope.launch {
            repo.ensureDefaults()
            repo.settings.collect { s -> applySettingsToRuntime(s) }
        }
        viewModelScope.launch {
            repo.profile.collect { p ->
                if (_screen.value == AppScreen.SPLASH || _screen.value == AppScreen.MAIN_MENU) {
                    _p1CharId.value = p.selectedCharId
                    _p1SkinId.value = p.selectedSkinId
                    syncShowcaseModel()
                }
            }
        }
        audio.startMusicLoop()
    }

    private fun applySettingsToRuntime(s: GameSettingsEntity) {
        val gq = GraphicsQuality.entries.find { it.name == s.graphicsQuality } ?: GraphicsQuality.HIGH
        _graphicsQuality.value = gq
        renderer.graphicsQuality = gq
        val diff = Difficulty.entries.find { it.name == s.difficulty } ?: Difficulty.MEDIUM
        _difficulty.value = diff
        engine.difficulty = diff
        engine.camera.sensitivity = s.cameraSensitivity
        engine.lockOnCamera = s.lockOnCamera
        engine.showHitboxes = s.showHitboxes
        audio.sfxEnabled = s.sfxEnabled
        audio.musicEnabled = s.musicEnabled
        audio.sfxVolume = s.sfxVolume
        audio.musicVolume = s.musicVolume
        audio.hapticsEnabled = s.hapticsEnabled
    }

    fun navigateTo(target: AppScreen) {
        audio.play(GameSoundEvent.MENU_TAP)
        _paused.value = false
        engine.paused = false
        _practiceDrawerOpen.value = false
        if (target == AppScreen.MAIN_MENU || target == AppScreen.CHARACTER_SELECT || target == AppScreen.MODE_SELECT) {
            engine.showcaseMode = true
            syncShowcaseModel()
        }
        _screen.value = target
    }

    fun navigateBack() {
        when (_screen.value) {
            AppScreen.SPLASH -> Unit
            AppScreen.MAIN_MENU -> Unit
            AppScreen.BATTLE -> togglePause()
            AppScreen.MODE_SELECT, AppScreen.CHARACTER_SELECT, AppScreen.LOBBY,
            AppScreen.SETTINGS, AppScreen.PROFILE, AppScreen.RESULTS -> navigateTo(AppScreen.MAIN_MENU)
            AppScreen.LOADING -> navigateTo(AppScreen.CHARACTER_SELECT)
        }
    }

    fun selectMode(mode: GameMode) {
        audio.play(GameSoundEvent.MENU_TAP)
        _selectedMode.value = mode
        if (mode == GameMode.ONLINE) {
            navigateTo(AppScreen.LOBBY)
        } else {
            navigateTo(AppScreen.CHARACTER_SELECT)
        }
    }

    fun selectP1Character(charId: String) {
        audio.play(GameSoundEvent.MENU_TAP)
        val def = RosterConfig.byId(charId)
        _p1CharId.value = def.id
        _p1SkinId.value = def.skins.first().id
        syncShowcaseModel()
        viewModelScope.launch { repo.selectFighter(def.id, _p1SkinId.value) }
    }

    fun selectP1Skin(skinId: String) {
        audio.play(GameSoundEvent.MENU_TAP)
        _p1SkinId.value = skinId
        syncShowcaseModel()
        viewModelScope.launch { repo.selectFighter(_p1CharId.value, skinId) }
    }

    fun unlockSkin(charId: String, skinId: String, cost: Int) {
        viewModelScope.launch {
            if (repo.unlockSkin(charId, skinId, cost)) {
                _p1SkinId.value = skinId
                syncShowcaseModel()
                audio.play(GameSoundEvent.FIGHT_BELL)
            }
        }
    }

    fun selectP2Character(charId: String) {
        audio.play(GameSoundEvent.MENU_TAP)
        _p2CharId.value = charId
    }

    fun setDifficulty(diff: Difficulty) {
        audio.play(GameSoundEvent.MENU_TAP)
        _difficulty.value = diff
        viewModelScope.launch { repo.saveSettings(settings.value.copy(difficulty = diff.name)) }
    }

    private fun syncShowcaseModel() {
        val def = RosterConfig.byId(_p1CharId.value)
        val skin = def.skins.find { it.id == _p1SkinId.value } ?: def.skins.first()
        engine.setShowcaseCharacter(def, skin)
    }

    fun launchMatch() {
        audio.play(GameSoundEvent.FIGHT_BELL)
        _newAchievements.value = emptyList()
        _screen.value = AppScreen.LOADING
        viewModelScope.launch {
            delay(950L)
            val p1Def = RosterConfig.byId(_p1CharId.value)
            val p1Skin = p1Def.skins.find { it.id == _p1SkinId.value } ?: p1Def.skins.first()
            val p2Def = RosterConfig.byId(_p2CharId.value)
            val p2Skin = p2Def.skins.first()
            engine.startMatch(_selectedMode.value, p1Def, p1Skin, p2Def, p2Skin, _difficulty.value)
            _hud.value = engine.snapshot(60)
            _paused.value = false
            _screen.value = AppScreen.BATTLE
        }
    }

    fun rematch() {
        launchMatch()
    }

    fun togglePause() {
        if (_screen.value != AppScreen.BATTLE) return
        val next = !_paused.value
        _paused.value = next
        engine.paused = next
        audio.play(GameSoundEvent.MENU_TAP)
    }

    fun togglePracticeDrawer() {
        _practiceDrawerOpen.value = !_practiceDrawerOpen.value
    }

    fun setPracticeUnlimitedHp(enabled: Boolean) {
        engine.practiceUnlimitedHp = enabled
    }

    fun setPracticeDummyMode(mode: PracticeDummyMode) {
        engine.practiceDummyMode = mode
    }

    fun setShowHitboxes(enabled: Boolean) {
        engine.showHitboxes = enabled
        viewModelScope.launch { repo.saveSettings(settings.value.copy(showHitboxes = enabled)) }
    }

    fun resetPracticePositions() {
        engine.resetPracticePositions()
    }

    fun updateSettings(transform: (GameSettingsEntity) -> GameSettingsEntity) {
        val next = transform(settings.value)
        applySettingsToRuntime(next)
        viewModelScope.launch { repo.saveSettings(next) }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch { repo.updateDisplayName(name) }
    }

    // Online Lobby actions (honestly Offline Development Mode)
    fun createRoom(isPrivate: Boolean) {
        audio.play(GameSoundEvent.MENU_TAP)
        _roomState.value = _roomState.value.copy(
            roomCode = RoomCodeGenerator.generate(),
            isHost = true,
            isPrivate = isPrivate,
            playerReady = false,
            selectedCharId = _p1CharId.value,
            status = ConnectionStatus.OFFLINE_DEV_MODE,
            statusDetail = "Preview room created locally. Connect a Socket.IO server to enable real online play.",
        )
    }

    fun joinRoomCode(code: String) {
        audio.play(GameSoundEvent.MENU_TAP)
        val clean = code.trim().uppercase().take(6)
        _roomState.value = _roomState.value.copy(
            roomCode = clean,
            isHost = false,
            status = ConnectionStatus.UNREACHABLE,
            statusDetail = "Cannot reach Socket.IO server at ${_roomState.value.serverUrl}. Running in Offline Development Mode.",
        )
    }

    fun toggleRoomReady() {
        audio.play(GameSoundEvent.MENU_TAP)
        _roomState.value = _roomState.value.copy(playerReady = !_roomState.value.playerReady)
    }

    fun updateServerUrl(url: String) {
        _roomState.value = _roomState.value.copy(serverUrl = url.trim())
    }

    // Virtual touch control updates
    fun setP1Move(mx: Float, mz: Float) {
        engine.p1Input = engine.p1Input.copy(moveX = mx.coerceIn(-1f, 1f), moveZ = mz.coerceIn(-1f, 1f))
    }

    fun setP1Block(blocking: Boolean) {
        engine.p1Input = engine.p1Input.copy(block = blocking)
    }

    fun triggerP1Action(
        lightPunch: Boolean = false,
        heavyPunch: Boolean = false,
        lightKick: Boolean = false,
        heavyKick: Boolean = false,
        special: Boolean = false,
        grab: Boolean = false,
        jump: Boolean = false,
        dodge: Boolean = false,
    ) {
        val cur = engine.p1Input
        engine.p1Input = cur.copy(
            lightPunch = cur.lightPunch || lightPunch,
            heavyPunch = cur.heavyPunch || heavyPunch,
            lightKick = cur.lightKick || lightKick,
            heavyKick = cur.heavyKick || heavyKick,
            special = cur.special || special,
            grab = cur.grab || grab,
            jump = cur.jump || jump,
            dodge = cur.dodge || dodge,
        )
    }

    fun setP2Move(mx: Float, mz: Float) {
        engine.p2Input = engine.p2Input.copy(moveX = mx.coerceIn(-1f, 1f), moveZ = mz.coerceIn(-1f, 1f))
    }

    fun setP2Block(blocking: Boolean) {
        engine.p2Input = engine.p2Input.copy(block = blocking)
    }

    fun triggerP2Action(
        lightPunch: Boolean = false,
        heavyPunch: Boolean = false,
        lightKick: Boolean = false,
        heavyKick: Boolean = false,
        special: Boolean = false,
        jump: Boolean = false,
        dodge: Boolean = false,
    ) {
        val cur = engine.p2Input
        engine.p2Input = cur.copy(
            lightPunch = cur.lightPunch || lightPunch,
            heavyPunch = cur.heavyPunch || heavyPunch,
            lightKick = cur.lightKick || lightKick,
            heavyKick = cur.heavyKick || heavyKick,
            special = cur.special || special,
            jump = cur.jump || jump,
            dodge = cur.dodge || dodge,
        )
    }

    // Hardware keyboard support for desktop/Chromebook/tablet dual-player matches
    fun onKeyDown(keyCode: Int): Boolean {
        if (_screen.value != AppScreen.BATTLE) return false
        heldKeys.add(keyCode)
        syncHeldMovementFromKeys()
        when (keyCode) {
            KeyEvent.KEYCODE_J -> triggerP1Action(lightPunch = true)
            KeyEvent.KEYCODE_I -> triggerP1Action(heavyPunch = true)
            KeyEvent.KEYCODE_K -> triggerP1Action(lightKick = true)
            KeyEvent.KEYCODE_O -> triggerP1Action(heavyKick = true)
            KeyEvent.KEYCODE_L -> triggerP1Action(special = true)
            KeyEvent.KEYCODE_G -> triggerP1Action(grab = true)
            KeyEvent.KEYCODE_U -> setP1Block(true)
            KeyEvent.KEYCODE_SPACE -> triggerP1Action(jump = true)
            KeyEvent.KEYCODE_SHIFT_LEFT -> triggerP1Action(dodge = true)

            KeyEvent.KEYCODE_NUMPAD_1 -> triggerP2Action(lightPunch = true)
            KeyEvent.KEYCODE_NUMPAD_2 -> triggerP2Action(lightKick = true)
            KeyEvent.KEYCODE_NUMPAD_3 -> triggerP2Action(special = true)
            KeyEvent.KEYCODE_NUMPAD_4 -> setP2Block(true)
            KeyEvent.KEYCODE_NUMPAD_5 -> triggerP2Action(jump = true)
            KeyEvent.KEYCODE_NUMPAD_6 -> triggerP2Action(dodge = true)
            KeyEvent.KEYCODE_ESCAPE -> togglePause()
            else -> return false
        }
        return true
    }

    fun onKeyUp(keyCode: Int): Boolean {
        heldKeys.remove(keyCode)
        if (_screen.value != AppScreen.BATTLE) return false
        syncHeldMovementFromKeys()
        if (keyCode == KeyEvent.KEYCODE_U) setP1Block(false)
        if (keyCode == KeyEvent.KEYCODE_NUMPAD_4) setP2Block(false)
        return true
    }

    private fun syncHeldMovementFromKeys() {
        val p1x = (if (KeyEvent.KEYCODE_D in heldKeys) 1f else 0f) - (if (KeyEvent.KEYCODE_A in heldKeys) 1f else 0f)
        val p1z = (if (KeyEvent.KEYCODE_S in heldKeys) 1f else 0f) - (if (KeyEvent.KEYCODE_W in heldKeys) 1f else 0f)
        setP1Move(p1x, p1z)

        val p2x = (if (KeyEvent.KEYCODE_DPAD_RIGHT in heldKeys) 1f else 0f) - (if (KeyEvent.KEYCODE_DPAD_LEFT in heldKeys) 1f else 0f)
        val p2z = (if (KeyEvent.KEYCODE_DPAD_DOWN in heldKeys) 1f else 0f) - (if (KeyEvent.KEYCODE_DPAD_UP in heldKeys) 1f else 0f)
        setP2Move(p2x, p2z)
    }

    override fun onCleared() {
        super.onCleared()
        audio.stopMusic()
    }
}
