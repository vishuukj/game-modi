package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.FighterSnapshot
import com.example.game.GameMode
import com.example.game.HudSnapshot
import com.example.game.PracticeDummyMode
import com.example.game.RosterConfig
import com.example.ui.components.ArenaPrimaryButton
import com.example.ui.components.ArenaSecondaryButton
import com.example.ui.components.FighterAvatar
import com.example.ui.components.GlassCard
import com.example.ui.theme.ArenaCrimson
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SpecialViolet
import com.example.ui.theme.StaminaAmber
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VictoryEmerald
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Composable
fun BattleScreen(
    hud: HudSnapshot,
    paused: Boolean,
    showFps: Boolean,
    showHitboxes: Boolean,
    practiceDrawerOpen: Boolean,
    practiceUnlimitedHp: Boolean,
    practiceDummyMode: PracticeDummyMode,
    onMoveP1: (Float, Float) -> Unit,
    onBlockP1: (Boolean) -> Unit,
    onP1Action: (
        lightPunch: Boolean, heavyPunch: Boolean, lightKick: Boolean, heavyKick: Boolean,
        special: Boolean, grab: Boolean, jump: Boolean, dodge: Boolean,
    ) -> Unit,
    onMoveP2: (Float, Float) -> Unit,
    onP2Action: (lightPunch: Boolean, lightKick: Boolean, special: Boolean) -> Unit,
    onTogglePause: () -> Unit,
    onTogglePracticeDrawer: () -> Unit,
    onSetUnlimitedHp: (Boolean) -> Unit,
    onSetDummyMode: (PracticeDummyMode) -> Unit,
    onSetShowHitboxes: (Boolean) -> Unit,
    onResetPractice: () -> Unit,
    onRestart: () -> Unit,
    onOpenSettings: () -> Unit,
    onExitToMenu: () -> Unit,
) {
    BackHandler(onBack = onTogglePause)

    Box(modifier = Modifier.fillMaxSize()) {
        // Screen hit/special impact flash overlay
        if (hud.screenFlash > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = (hud.screenFlash * 0.28f).coerceAtMost(0.32f))),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // TOP HUD: P1 Bar | Timer & Round | P2 Bar
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FighterHudPanel(
                        snap = hud.p1,
                        isRightSide = false,
                        barColor = ElectricCyan,
                        modifier = Modifier.weight(1f),
                    )
                    // Center Timer / Wave / Round
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(66.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianBg.copy(alpha = 0.85f))
                                .border(1.5.dp, ChampionGold, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (hud.mode == GameMode.PRACTICE) "∞" else "${hud.timerSec}",
                                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
                                color = if (hud.timerSec <= 15 && hud.mode != GameMode.PRACTICE) ArenaCrimson else ChampionGold,
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (hud.mode == GameMode.SURVIVAL) "W${hud.survivalWave}" else "R${hud.roundNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                        )
                    }
                    FighterHudPanel(
                        snap = hud.p2,
                        isRightSide = true,
                        barColor = ArenaCrimson,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Utility micro-row: FPS / AI State / Practice Toggle / Pause
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (showFps) {
                            Surface(
                                color = ObsidianBg.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = "${hud.fps} FPS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VictoryEmerald,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        if (hud.mode == GameMode.PRACTICE) {
                            Surface(
                                onClick = onTogglePracticeDrawer,
                                color = ElectricCyan.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, ElectricCyan),
                                modifier = Modifier.testTag("practice_settings_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Default.Tune, contentDescription = "Practice options", tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("DOJO", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                }
                            }
                        } else if (hud.mode != GameMode.LOCAL_2P) {
                            Surface(
                                color = ObsidianBg.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = "AI: ${hud.p2.aiState.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier.testTag("pause_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianBg.copy(alpha = 0.78f))
                                .border(1.dp, SteelBorder, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = "Pause match", tint = TextPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            // CENTER: Round announcements, combo badge, and damage popups
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (hud.announcement.isNotEmpty()) {
                    Text(
                        text = hud.announcement,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
                        color = ChampionGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .background(ObsidianBg.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }

                // Combo Counter Badge (P1 Left / P2 Right)
                androidx.compose.animation.AnimatedVisibility(
                    visible = hud.p1.comboCount >= 2,
                    enter = scaleIn(),
                    exit = scaleOut(),
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    ComboBadge(hud.p1.comboCount, hud.p1.lastComboName, ElectricCyan)
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = hud.p2.comboCount >= 2,
                    enter = scaleIn(),
                    exit = scaleOut(),
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    ComboBadge(hud.p2.comboCount, hud.p2.lastComboName, ArenaCrimson)
                }

                // Floating Damage Popups
                hud.popups.forEachIndexed { i, pop ->
                    val yOff = (-pop.ageSec * 70f).roundToInt() - (i % 3) * 18
                    Text(
                        text = pop.text,
                        style = if (pop.isCritical) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                        color = Color(pop.colorHex),
                        modifier = Modifier
                            .align(if (pop.isPlayer2Side) Alignment.TopEnd else Alignment.TopStart)
                            .padding(horizontal = 26.dp, vertical = 18.dp)
                            .offset { IntOffset(0, yOff) }
                            .alpha((1f - pop.ageSec / 1.05f).coerceIn(0f, 1f)),
                    )
                }
            }

            // BOTTOM: Ergonomic Virtual Controls (Single Pad OR Dual Local 2P Touch Mode)
            if (hud.mode == GameMode.LOCAL_2P) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    // Compact P1 Controls
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("P1 (WASD/JKL)", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        VirtualJoystick(size = 86.dp, accent = ElectricCyan, onMove = onMoveP1)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ActionChipButton("P", ElectricCyan, 48.dp, "p1_punch") { onP1Action(true, false, false, false, false, false, false, false) }
                            ActionChipButton("K", ChampionGold, 48.dp, "p1_kick") { onP1Action(false, false, true, false, false, false, false, false) }
                            ActionChipButton("SP", SpecialViolet, 48.dp, "p1_special", enabled = hud.p1.special >= 50f) { onP1Action(false, false, false, false, true, false, false, false) }
                        }
                    }
                    // Compact P2 Controls
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("P2 (ARROWS/123)", style = MaterialTheme.typography.labelSmall, color = ArenaCrimson)
                        VirtualJoystick(size = 86.dp, accent = ArenaCrimson, onMove = onMoveP2)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ActionChipButton("P", ArenaCrimson, 48.dp, "p2_punch") { onP2Action(true, false, false) }
                            ActionChipButton("K", ChampionGold, 48.dp, "p2_kick") { onP2Action(false, true, false) }
                            ActionChipButton("SP", SpecialViolet, 48.dp, "p2_special", enabled = hud.p2.special >= 50f) { onP2Action(false, false, true) }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    // Left: Virtual Joystick + Dodge/Jump
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ActionChipButton("JMP", VictoryEmerald, 48.dp, "btn_jump") {
                                onP1Action(false, false, false, false, false, false, true, false)
                            }
                            ActionChipButton("DDG", StaminaAmber, 48.dp, "btn_dodge") {
                                onP1Action(false, false, false, false, false, false, false, true)
                            }
                        }
                        VirtualJoystick(size = 114.dp, accent = ElectricCyan, onMove = onMoveP1)
                    }

                    // Right: Fighting Action Pad
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ActionChipButton("GRAB", TextSecondary, 48.dp, "btn_grab") {
                                onP1Action(false, false, false, false, false, true, false, false)
                            }
                            HoldBlockButton(
                                accent = ElectricCyan,
                                onHoldChanged = onBlockP1,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ActionChipButton("HVY", ArenaCrimson, 52.dp, "btn_heavy_punch") {
                                onP1Action(false, true, false, false, false, false, false, false)
                            }
                            ActionChipButton("SPN", ChampionGold, 52.dp, "btn_heavy_kick") {
                                onP1Action(false, false, false, true, false, false, false, false)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ActionChipButton("JAB", ElectricCyan, 56.dp, "btn_punch") {
                                onP1Action(true, false, false, false, false, false, false, false)
                            }
                            ActionChipButton("KICK", ChampionGold, 56.dp, "btn_kick") {
                                onP1Action(false, false, true, false, false, false, false, false)
                            }
                            ActionChipButton(
                                label = if (hud.p1.special >= 100f) "ULT" else "SPC",
                                color = if (hud.p1.special >= 100f) ChampionGold else SpecialViolet,
                                size = 56.dp,
                                testTag = "btn_special",
                                enabled = hud.p1.special >= 50f,
                            ) {
                                onP1Action(false, false, false, false, true, false, false, false)
                            }
                        }
                    }
                }
            }
        }

        // Practice Dojo Settings Overlay
        if (practiceDrawerOpen && hud.mode == GameMode.PRACTICE && !paused) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(20.dp),
            ) {
                GlassCard(borderColor = ElectricCyan) {
                    Column(
                        modifier = Modifier
                            .width(290.dp)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("PRACTICE DOJO", style = MaterialTheme.typography.headlineSmall, color = ElectricCyan)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Unlimited Health", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Switch(checked = practiceUnlimitedHp, onCheckedChange = onSetUnlimitedHp)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Show Hitboxes", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Switch(checked = showHitboxes, onCheckedChange = onSetShowHitboxes)
                        }
                        Text("DUMMY BEHAVIOR", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            PracticeDummyMode.entries.forEach { pm ->
                                val active = practiceDummyMode == pm
                                Surface(
                                    onClick = { onSetDummyMode(pm) },
                                    color = if (active) ElectricCyan.copy(alpha = 0.25f) else ElevatedCard,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, if (active) ElectricCyan else SteelBorder),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(pm.label, style = MaterialTheme.typography.labelSmall, color = if (active) ElectricCyan else TextSecondary)
                                    }
                                }
                            }
                        }
                        Text(
                            text = "Combos: Jab→Jab→Kick (Flurry) • Jab→Kick→Heavy (Breaker) • Jump→Kick→Special",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ArenaSecondaryButton("RESET", Icons.Default.Refresh, onResetPractice, "practice_reset", modifier = Modifier.weight(1f))
                            ArenaPrimaryButton("DONE", onClick = onTogglePracticeDrawer, testTag = "practice_done", modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Pause Menu Overlay
        if (paused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center,
            ) {
                GlassCard(
                    modifier = Modifier.width(300.dp),
                    borderColor = ChampionGold.copy(alpha = 0.6f),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("PAUSED", style = MaterialTheme.typography.displayMedium, color = ChampionGold)
                        ArenaPrimaryButton("RESUME", onClick = onTogglePause, testTag = "resume_button", modifier = Modifier.fillMaxWidth())
                        ArenaSecondaryButton("RESTART MATCH", onClick = onRestart, testTag = "restart_button", modifier = Modifier.fillMaxWidth())
                        ArenaSecondaryButton("SETTINGS", onClick = onOpenSettings, testTag = "pause_settings_button", modifier = Modifier.fillMaxWidth())
                        ArenaSecondaryButton(
                            text = "EXIT TO MENU",
                            onClick = onExitToMenu,
                            borderColor = ArenaCrimson.copy(alpha = 0.6f),
                            testTag = "exit_menu_button",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FighterHudPanel(
    snap: FighterSnapshot,
    isRightSide: Boolean,
    barColor: Color,
    modifier: Modifier = Modifier,
) {
    val def = remember(snap.id) { RosterConfig.byId(snap.id) }
    val hpRatio = (snap.health / snap.maxHealth.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val stmRatio = (snap.stamina / snap.maxStamina).coerceIn(0f, 1f)
    val spRatio = (snap.special / 100f).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = if (isRightSide) Alignment.End else Alignment.Start,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (!isRightSide) FighterAvatar(def, size = 36.dp, borderColor = barColor)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = if (isRightSide) Alignment.End else Alignment.Start,
            ) {
                Text(
                    text = snap.name.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                // Round pips
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(2) { i ->
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (i < snap.roundsWon) ChampionGold else SteelBorder),
                        )
                    }
                }
            }
            if (isRightSide) FighterAvatar(def, size = 36.dp, borderColor = barColor)
        }
        Spacer(Modifier.height(4.dp))
        // Health bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(ObsidianBg.copy(alpha = 0.85f))
                .border(1.dp, SteelBorder, RoundedCornerShape(4.dp)),
            contentAlignment = if (isRightSide) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(hpRatio)
                    .height(12.dp)
                    .background(
                        if (hpRatio < 0.25f) ArenaCrimson else barColor,
                    ),
            )
        }
        Spacer(Modifier.height(2.dp))
        // Stamina bar
        Box(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .height(4.dp)
                .clip(CircleShape)
                .background(ObsidianBg.copy(alpha = 0.8f)),
            contentAlignment = if (isRightSide) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(stmRatio)
                    .height(4.dp)
                    .background(StaminaAmber),
            )
        }
        Spacer(Modifier.height(2.dp))
        // Special meter
        Box(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(4.dp)
                .clip(CircleShape)
                .background(ObsidianBg.copy(alpha = 0.8f)),
            contentAlignment = if (isRightSide) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(spRatio)
                    .height(4.dp)
                    .background(if (spRatio >= 1f) ChampionGold else SpecialViolet),
            )
        }
    }
}

@Composable
private fun ComboBadge(count: Int, name: String, accent: Color) {
    Surface(
        color = ObsidianBg.copy(alpha = 0.82f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, accent),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "$count HIT",
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
                color = ChampionGold,
            )
            if (name.isNotEmpty()) {
                Text(text = name, style = MaterialTheme.typography.labelSmall, color = accent)
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    size: Dp,
    accent: Color,
    onMove: (Float, Float) -> Unit,
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxPx = 92f

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(ObsidianBg.copy(alpha = 0.55f))
            .border(2.dp, accent.copy(alpha = 0.65f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val len = sqrt(raw.x * raw.x + raw.y * raw.y)
                        knobOffset = if (len > maxPx) raw * (maxPx / len) else raw
                        onMove(knobOffset.x / maxPx, knobOffset.y / maxPx)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(size * 0.42f)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(accent.copy(alpha = 0.9f), accent.copy(alpha = 0.35f))))
                .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape),
        )
    }
}

@Composable
private fun ActionChipButton(
    label: String,
    color: Color,
    size: Dp,
    testTag: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size.coerceAtLeast(48.dp))
            .clip(CircleShape)
            .background(if (enabled) ObsidianBg.copy(alpha = 0.72f) else ObsidianBg.copy(alpha = 0.35f))
            .border(2.dp, if (enabled) color else SteelBorder.copy(alpha = 0.5f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (enabled) color else TextSecondary.copy(alpha = 0.5f),
        )
    }
}

@Composable
private fun HoldBlockButton(
    accent: Color,
    onHoldChanged: (Boolean) -> Unit,
) {
    var held by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(width = 76.dp, height = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (held) accent.copy(alpha = 0.35f) else ObsidianBg.copy(alpha = 0.72f))
            .border(2.dp, accent, RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        held = true
                        onHoldChanged(true)
                        tryAwaitRelease()
                        held = false
                        onHoldChanged(false)
                    },
                )
            }
            .testTag("btn_block"),
        contentAlignment = Alignment.Center,
    ) {
        Text("BLOCK", style = MaterialTheme.typography.labelSmall, color = accent)
    }
}
