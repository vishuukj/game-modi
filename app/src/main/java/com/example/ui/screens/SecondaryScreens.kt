package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AchievementDef
import com.example.data.Achievements
import com.example.data.GameSettingsEntity
import com.example.data.MatchHistoryEntity
import com.example.data.PlayerProfileEntity
import com.example.game.Difficulty
import com.example.game.GameMode
import com.example.game.GraphicsQuality
import com.example.game.MatchStats
import com.example.game.RosterConfig
import com.example.multiplayer.RoomState
import com.example.ui.components.ArenaPrimaryButton
import com.example.ui.components.ArenaSecondaryButton
import com.example.ui.components.FighterAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.TopBarHeader
import com.example.ui.theme.ArenaCrimson
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SpecialViolet
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VictoryEmerald

@Composable
fun ResultsScreen(
    stats: MatchStats,
    newAchievements: List<AchievementDef>,
    onRematch: () -> Unit,
    onChangeFighter: () -> Unit,
    onMainMenu: () -> Unit,
) {
    BackHandler(onBack = onMainMenu)

    val p1 = RosterConfig.byId(stats.playerCharId)
    val accent = if (stats.won) ChampionGold else ArenaCrimson

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.88f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(18.dp),
            borderColor = accent,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (stats.won) "VICTORY!" else "DEFEAT",
                    style = MaterialTheme.typography.displayLarge,
                    color = accent,
                )
                FighterAvatar(p1, size = 78.dp, borderColor = accent)
                Text(p1.name, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text(
                    text = "${stats.mode.label} • ${stats.difficulty.label}" +
                        if (stats.survivalWave > 0) " • WAVE ${stats.survivalWave}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )

                // Stat grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ResultMetric("DAMAGE", "${stats.playerDamageDealt}", ElectricCyan, Modifier.weight(1f))
                    ResultMetric("MAX COMBO", "${stats.maxCombo}x", ChampionGold, Modifier.weight(1f))
                    ResultMetric("ACCURACY", "${stats.accuracyPercent}%", VictoryEmerald, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ResultMetric("XP EARNED", "+${stats.xpEarned}", SpecialViolet, Modifier.weight(1f))
                    ResultMetric("VOTES", "+${stats.votesEarned}", ChampionGold, Modifier.weight(1f))
                    ResultMetric("BLOCKS", "${stats.blocksLanded}", ElectricCyan, Modifier.weight(1f))
                }

                if (newAchievements.isNotEmpty()) {
                    Surface(
                        color = ChampionGold.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ChampionGold),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("ACHIEVEMENTS UNLOCKED", style = MaterialTheme.typography.labelSmall, color = ChampionGold)
                            newAchievements.forEach { a ->
                                Text("• ${a.title} (+${a.rewardVotes} Votes)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                        }
                    }
                }

                ArenaPrimaryButton(
                    text = "REMATCH",
                    icon = Icons.Default.Refresh,
                    onClick = onRematch,
                    accent = accent,
                    testTag = "rematch_button",
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArenaSecondaryButton("FIGHTERS", onClick = onChangeFighter, testTag = "results_fighters_button", modifier = Modifier.weight(1f))
                    ArenaSecondaryButton("MAIN MENU", onClick = onMainMenu, testTag = "results_menu_button", modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ResultMetric(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        color = ElevatedCard,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, SteelBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
fun LobbyScreen(
    room: RoomState,
    onCreateRoom: (Boolean) -> Unit,
    onJoinRoom: (String) -> Unit,
    onToggleReady: () -> Unit,
    onUpdateServerUrl: (String) -> Unit,
    onLaunchLocal2P: () -> Unit,
    onLaunchVsAi: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var codeInput by remember { mutableStateOf(room.roomCode) }
    var serverInput by remember { mutableStateOf(room.serverUrl) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.90f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        TopBarHeader("ONLINE LOBBY", "SOCKET.IO MULTIPLAYER ARCHITECTURE", onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Honest Offline Development Mode Banner
            Surface(
                color = ArenaCrimson.copy(alpha = 0.16f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, ArenaCrimson),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.CloudOff, contentDescription = null, tint = ArenaCrimson)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(room.status.label, style = MaterialTheme.typography.labelLarge, color = ArenaCrimson)
                        Text(room.statusDetail, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                }
            }

            GlassCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("SOCKET.IO SERVER ENDPOINT", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    OutlinedTextField(
                        value = serverInput,
                        onValueChange = {
                            serverInput = it
                            onUpdateServerUrl(it)
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("server_url_input"),
                        label = { Text("Server WebSocket URL") },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ArenaSecondaryButton("CREATE PRIVATE", onClick = { onCreateRoom(true) }, borderColor = ChampionGold, testTag = "create_room_btn", modifier = Modifier.weight(1f))
                        ArenaSecondaryButton("PUBLIC QUEUE", onClick = { onCreateRoom(false) }, borderColor = ElectricCyan, testTag = "public_queue_btn", modifier = Modifier.weight(1f))
                    }
                    if (room.roomCode.isNotEmpty()) {
                        Surface(
                            color = ElevatedCard,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ChampionGold),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text("ROOM CODE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text(room.roomCode, style = MaterialTheme.typography.headlineLarge, color = ChampionGold)
                                }
                                ArenaSecondaryButton(
                                    text = if (room.playerReady) "READY ✓" else "MARK READY",
                                    onClick = onToggleReady,
                                    borderColor = if (room.playerReady) VictoryEmerald else SteelBorder,
                                    testTag = "lobby_ready_btn",
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { codeInput = it.uppercase().take(6) },
                            singleLine = true,
                            label = { Text("Join Code") },
                            modifier = Modifier.weight(1f).testTag("join_code_input"),
                        )
                        ArenaSecondaryButton("JOIN", onClick = { onJoinRoom(codeInput) }, testTag = "join_room_btn")
                    }
                }
            }

            Text("PLAY IMMEDIATELY OFFLINE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ArenaPrimaryButton("LOCAL 2P", Icons.Default.Groups, onLaunchLocal2P, ElectricCyan, "lobby_local2p_btn", modifier = Modifier.weight(1f))
                ArenaPrimaryButton("VS AI", Icons.Default.SportsMma, onLaunchVsAi, ChampionGold, "lobby_vsai_btn", modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: GameSettingsEntity,
    onUpdate: ((GameSettingsEntity) -> GameSettingsEntity) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.92f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        TopBarHeader("SETTINGS", "GRAPHICS, AUDIO & CONTROLS", onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("GRAPHICS QUALITY", style = MaterialTheme.typography.labelSmall, color = ChampionGold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GraphicsQuality.entries.forEach { gq ->
                            val active = settings.graphicsQuality == gq.name
                            Surface(
                                onClick = { onUpdate { it.copy(graphicsQuality = gq.name) } },
                                color = if (active) ChampionGold.copy(alpha = 0.22f) else ElevatedCard,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (active) ChampionGold else SteelBorder),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("gfx_${gq.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(gq.label, style = MaterialTheme.typography.labelLarge, color = if (active) ChampionGold else TextSecondary)
                                }
                            }
                        }
                    }
                    ToggleRow("Show FPS Counter", settings.showFps) { v -> onUpdate { it.copy(showFps = v) } }
                    ToggleRow("Hitbox Visualizer (Practice/Fight)", settings.showHitboxes) { v -> onUpdate { it.copy(showHitboxes = v) } }
                    ToggleRow("Lock-On Combat Camera", settings.lockOnCamera) { v -> onUpdate { it.copy(lockOnCamera = v) } }
                    Text("Camera Sensitivity (${String.format("%.1f", settings.cameraSensitivity)}x)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Slider(
                        value = settings.cameraSensitivity,
                        onValueChange = { v -> onUpdate { it.copy(cameraSensitivity = v) } },
                        valueRange = 0.5f..2.0f,
                    )
                }
            }

            GlassCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AUDIO & HAPTICS", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    ToggleRow("Sound Effects", settings.sfxEnabled) { v -> onUpdate { it.copy(sfxEnabled = v) } }
                    Slider(
                        value = settings.sfxVolume,
                        onValueChange = { v -> onUpdate { it.copy(sfxVolume = v) } },
                        valueRange = 0f..1f,
                    )
                    ToggleRow("Stadium Music Loop", settings.musicEnabled) { v -> onUpdate { it.copy(musicEnabled = v) } }
                    Slider(
                        value = settings.musicVolume,
                        onValueChange = { v -> onUpdate { it.copy(musicVolume = v) } },
                        valueRange = 0f..1f,
                    )
                    ToggleRow("Haptic Impact Feedback", settings.hapticsEnabled) { v -> onUpdate { it.copy(hapticsEnabled = v) } }
                }
            }

            GlassCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("DEFAULT AI DIFFICULTY", style = MaterialTheme.typography.labelSmall, color = ArenaCrimson)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Difficulty.entries.forEach { d ->
                            val active = settings.difficulty == d.name
                            Surface(
                                onClick = { onUpdate { it.copy(difficulty = d.name) } },
                                color = if (active) ArenaCrimson.copy(alpha = 0.22f) else ElevatedCard,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (active) ArenaCrimson else SteelBorder),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(d.label, style = MaterialTheme.typography.labelSmall, color = if (active) ArenaCrimson else TextSecondary)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("KEYBOARD CONTROLS (TABLET / DESKTOP)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("P1: WASD Move • J Jab • I Heavy • K Kick • O Spin • L Special • G Grab • U Block • Space Jump • Shift Dodge", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text("P2: Arrows Move • Num1 Punch • Num2 Kick • Num3 Special • Num4 Block • Num5 Jump • Num6 Dodge", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun ProfileScreen(
    profile: PlayerProfileEntity,
    history: List<MatchHistoryEntity>,
    survivalBoard: List<MatchHistoryEntity>,
    onSaveName: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var nameDraft by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    val earnedIds = profile.achievementsCsv.split(",").filter { it.isNotBlank() }.toSet()
    val xpInLevel = profile.xp % 300

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.92f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        TopBarHeader("PROFILE & RECORDS", "LEVEL ${profile.level} • ${profile.votes} VOTES", onBack)
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                GlassCard(borderColor = ChampionGold.copy(alpha = 0.5f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = nameDraft,
                                onValueChange = { nameDraft = it.take(18) },
                                label = { Text("Fighter Handle") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("profile_name_input"),
                            )
                            ArenaSecondaryButton("SAVE", onClick = { onSaveName(nameDraft) }, borderColor = ChampionGold, testTag = "save_name_btn")
                        }
                        LinearProgressIndicator(
                            progress = { xpInLevel / 300f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                            color = ChampionGold,
                            trackColor = SteelBorder,
                        )
                        Text("XP: $xpInLevel / 300 to Level ${profile.level + 1}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ResultMetric("WINS", "${profile.wins}", VictoryEmerald, Modifier.weight(1f))
                            ResultMetric("LOSSES", "${profile.losses}", ArenaCrimson, Modifier.weight(1f))
                            ResultMetric("BEST WAVE", "${profile.bestSurvivalWave}", ChampionGold, Modifier.weight(1f))
                        }
                    }
                }
            }

            item { Text("ACHIEVEMENTS (${earnedIds.size}/${Achievements.all.size})", style = MaterialTheme.typography.labelLarge, color = ChampionGold) }
            items(Achievements.all) { a ->
                val done = a.id in earnedIds
                Surface(
                    color = if (done) ChampionGold.copy(alpha = 0.14f) else ElevatedCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (done) ChampionGold else SteelBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = if (done) ChampionGold else TextSecondary)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(a.title, style = MaterialTheme.typography.titleMedium, color = if (done) ChampionGold else TextPrimary)
                            Text(a.desc, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Text(if (done) "DONE" else "+${a.rewardVotes}V", style = MaterialTheme.typography.labelSmall, color = if (done) VictoryEmerald else TextSecondary)
                    }
                }
            }

            if (survivalBoard.isNotEmpty()) {
                item { Text("SURVIVAL LEADERBOARD (LOCAL)", style = MaterialTheme.typography.labelLarge, color = ArenaCrimson) }
                items(survivalBoard) { row ->
                    Surface(color = ElevatedCard, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${RosterConfig.byId(row.playerCharId).name} — Wave ${row.survivalWave}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("${row.damageDealt} DMG", style = MaterialTheme.typography.labelLarge, color = ChampionGold)
                        }
                    }
                }
            }

            item { Text("RECENT MATCHES", style = MaterialTheme.typography.labelLarge, color = ElectricCyan) }
            if (history.isEmpty()) {
                item {
                    Text(
                        text = "No matches recorded yet. Enter the stadium to build your record!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    )
                }
            } else {
                items(history) { h ->
                    Surface(color = ElevatedCard, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("${RosterConfig.byId(h.playerCharId).name} vs ${RosterConfig.byId(h.opponentCharId).name}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("${h.modeName} • ${h.difficultyName} • Max Combo ${h.maxCombo}x", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            Text(if (h.won) "WIN" else "LOSS", style = MaterialTheme.typography.labelLarge, color = if (h.won) VictoryEmerald else ArenaCrimson)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
