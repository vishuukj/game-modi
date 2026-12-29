package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PlayerProfileEntity
import com.example.game.Difficulty
import com.example.game.GameMode
import com.example.game.RosterConfig
import com.example.ui.components.ArenaPrimaryButton
import com.example.ui.components.FighterAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.StatBarRow
import com.example.ui.components.TopBarHeader
import com.example.ui.theme.ArenaCrimson
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VictoryEmerald

@Composable
fun CharacterSelectScreen(
    mode: GameMode,
    profile: PlayerProfileEntity,
    p1CharId: String,
    p1SkinId: String,
    p2CharId: String,
    difficulty: Difficulty,
    onSelectP1: (String) -> Unit,
    onSelectSkin: (String) -> Unit,
    onUnlockSkin: (String, String, Int) -> Unit,
    onSelectP2: (String) -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onStartFight: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val p1 = RosterConfig.byId(p1CharId)
    val unlockedSkins = profile.unlockedSkinsCsv.split(",").filter { it.isNotBlank() }.toSet()

    // Upper viewport left open so player sees their 3D fighter rotating live in the stadium!
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ObsidianBg.copy(alpha = 0.72f),
                        Color.Transparent,
                        ObsidianBg.copy(alpha = 0.88f),
                        ObsidianBg.copy(alpha = 0.96f),
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            TopBarHeader(
                title = "SELECT FIGHTER",
                subtitle = "${mode.label} • ${profile.votes} VOTES",
                onBack = onBack,
            )

            // Bottom roster & stats drawer
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                borderColor = Color(p1.accentColor).copy(alpha = 0.55f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Selected Fighter Header + Stats
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FighterAvatar(p1, size = 64.dp, borderColor = Color(p1.accentColor))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p1.name, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                            Text(p1.title, style = MaterialTheme.typography.labelSmall, color = Color(p1.accentColor))
                            Text(
                                text = "Ultimate: ${p1.specialName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            StatBarRow("POWER", p1.power, color = ArenaCrimson)
                            StatBarRow("SPEED", p1.speed, color = ElectricCyan)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            StatBarRow("DEFENSE", p1.defense, color = VictoryEmerald)
                            StatBarRow("SPECIAL", p1.special, color = ChampionGold)
                        }
                    }

                    // Skin switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("OUTFIT:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        p1.skins.forEach { skin ->
                            val key = "${p1.id}:${skin.id}"
                            val owned = skin.unlockVotes == 0 || key in unlockedSkins
                            val selected = p1SkinId == skin.id
                            Surface(
                                onClick = {
                                    if (owned) onSelectSkin(skin.id)
                                    else onUnlockSkin(p1.id, skin.id, skin.unlockVotes)
                                },
                                color = if (selected) Color(skin.tieColor).copy(alpha = 0.25f) else ElevatedCard,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) ChampionGold else SteelBorder,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("skin_${skin.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color(skin.suitColor))
                                            .border(1.dp, Color(skin.tieColor), CircleShape),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (owned) skin.name else "${skin.unlockVotes} V",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (owned) TextPrimary else ChampionGold,
                                    )
                                }
                            }
                        }
                    }

                    // Player 1 Roster Grid
                    Text("YOUR CHAMPION", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RosterConfig.characters) { ch ->
                            val locked = profile.level < ch.unlockLevel
                            val selected = p1CharId == ch.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable(enabled = !locked) { onSelectP1(ch.id) }
                                    .testTag("pick_p1_${ch.id}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    FighterAvatar(
                                        def = ch,
                                        size = 58.dp,
                                        borderColor = if (selected) ChampionGold else SteelBorder,
                                    )
                                    if (locked) {
                                        Box(
                                            modifier = Modifier
                                                .size(58.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(ObsidianBg.copy(alpha = 0.72f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Default.Lock, contentDescription = "Locked", tint = ChampionGold)
                                        }
                                    }
                                }
                                Text(
                                    text = ch.name.substringAfter(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) ChampionGold else TextSecondary,
                                )
                            }
                        }
                    }

                    // Opponent selector & Difficulty
                    if (mode != GameMode.SURVIVAL) {
                        Text(
                            text = if (mode == GameMode.LOCAL_2P) "PLAYER 2 FIGHTER" else "OPPONENT",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArenaCrimson,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(RosterConfig.characters) { ch ->
                                val selected = p2CharId == ch.id
                                FighterAvatar(
                                    def = ch,
                                    size = 48.dp,
                                    borderColor = if (selected) ArenaCrimson else SteelBorder,
                                    modifier = Modifier
                                        .clickable { onSelectP2(ch.id) }
                                        .testTag("pick_p2_${ch.id}"),
                                )
                            }
                        }
                    }

                    if (mode == GameMode.VS_AI || mode == GameMode.SURVIVAL) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Difficulty.entries.forEach { d ->
                                val active = difficulty == d
                                Surface(
                                    onClick = { onSelectDifficulty(d) },
                                    color = if (active) ChampionGold.copy(alpha = 0.22f) else ElevatedCard,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (active) ChampionGold else SteelBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("diff_${d.name.lowercase()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = d.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) ChampionGold else TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ArenaPrimaryButton(
                        text = "FIGHT!",
                        icon = Icons.Default.SportsMma,
                        onClick = onStartFight,
                        testTag = "start_fight_button",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
