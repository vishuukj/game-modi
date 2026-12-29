package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PlayerProfileEntity
import com.example.game.GameMode
import com.example.game.RosterConfig
import com.example.ui.AppScreen
import com.example.ui.components.ArenaPrimaryButton
import com.example.ui.components.ArenaSecondaryButton
import com.example.ui.components.FighterAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.TopBarHeader
import com.example.ui.theme.ArenaCrimson
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SpecialViolet
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VictoryEmerald
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinish: () -> Unit) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_arena_hero_1798545739104)
    } else null

    val pulse by rememberInfiniteTransition(label = "splash_pulse").animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "alpha",
    )

    LaunchedEffect(Unit) {
        delay(2200L)
        onFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .clickable(onClick = onFinish)
            .testTag("splash_screen"),
    ) {
        AsyncImage(
            model = R.drawable.img_arena_hero_1798545739104,
            contentDescription = "Championship fighting stadium backdrop",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianBg.copy(alpha = 0.55f),
                            ObsidianBg.copy(alpha = 0.72f),
                            ObsidianBg.copy(alpha = 0.96f),
                        ),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                color = ChampionGold.copy(alpha = 0.16f),
                shape = CircleShape,
                border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.65f)),
            ) {
                Text(
                    text = "SATIRICAL 3D ARENA",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampionGold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "POLITICAL",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 46.sp),
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "BATTLE ROYALE",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
                color = ChampionGold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(36.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .width(200.dp)
                    .height(4.dp)
                    .clip(CircleShape),
                color = ElectricCyan,
                trackColor = SteelBorder,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "TAP TO ENTER STADIUM",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary,
                modifier = Modifier.alpha(pulse),
            )
        }
    }
}

@Composable
fun MainMenuScreen(
    profile: PlayerProfileEntity,
    onQuickFight: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
) {
    // Transparent center showcases the live rotating 3D stadium + selected fighter behind!
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ObsidianBg.copy(alpha = 0.76f),
                        Color.Transparent,
                        Color.Transparent,
                        ObsidianBg.copy(alpha = 0.90f),
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar with branding & player profile chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "POLITICAL BATTLE ROYALE",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "DRAG TO ROTATE 3D CHAMPION",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                    )
                }
                GlassCard(
                    modifier = Modifier
                        .clickable { onNavigate(AppScreen.PROFILE) }
                        .testTag("profile_chip"),
                    borderColor = ChampionGold.copy(alpha = 0.55f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(ChampionGold.copy(alpha = 0.2f))
                                .border(1.dp, ChampionGold, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${profile.level}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ChampionGold,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                            )
                            Text(
                                text = "${profile.votes} VOTES",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampionGold,
                            )
                        }
                    }
                }
            }

            // Bottom action dock keeping middle completely clear for 3D fighter showcase
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ArenaPrimaryButton(
                    text = "PLAY NOW — ENTER ARENA",
                    icon = Icons.Default.PlayArrow,
                    onClick = onQuickFight,
                    testTag = "play_now_button",
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ArenaSecondaryButton(
                        text = "MODES",
                        icon = Icons.Default.SportsMma,
                        onClick = { onNavigate(AppScreen.MODE_SELECT) },
                        borderColor = ElectricCyan.copy(alpha = 0.6f),
                        testTag = "modes_button",
                        modifier = Modifier.weight(1f),
                    )
                    ArenaSecondaryButton(
                        text = "FIGHTERS",
                        icon = Icons.Default.Person,
                        onClick = { onNavigate(AppScreen.CHARACTER_SELECT) },
                        borderColor = ChampionGold.copy(alpha = 0.6f),
                        testTag = "fighters_button",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ArenaSecondaryButton(
                        text = "ONLINE",
                        icon = Icons.Default.Public,
                        onClick = { onNavigate(AppScreen.LOBBY) },
                        borderColor = SpecialViolet.copy(alpha = 0.5f),
                        testTag = "online_button",
                        modifier = Modifier.weight(1f),
                    )
                    ArenaSecondaryButton(
                        text = "STATS",
                        icon = Icons.Default.EmojiEvents,
                        onClick = { onNavigate(AppScreen.PROFILE) },
                        testTag = "stats_button",
                        modifier = Modifier.weight(1f),
                    )
                    ArenaSecondaryButton(
                        text = "CONFIG",
                        icon = Icons.Default.Settings,
                        onClick = { onNavigate(AppScreen.SETTINGS) },
                        testTag = "settings_button",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
fun ModeSelectScreen(
    onSelectMode: (GameMode) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    data class ModeCardData(val mode: GameMode, val icon: ImageVector, val color: Color)
    val cards = listOf(
        ModeCardData(GameMode.VS_AI, Icons.Default.SportsMma, ChampionGold),
        ModeCardData(GameMode.LOCAL_2P, Icons.Default.Groups, ElectricCyan),
        ModeCardData(GameMode.SURVIVAL, Icons.Default.Whatshot, ArenaCrimson),
        ModeCardData(GameMode.PRACTICE, Icons.Default.FitnessCenter, VictoryEmerald),
        ModeCardData(GameMode.ONLINE, Icons.Default.Public, SpecialViolet),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.86f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        TopBarHeader(
            title = "GAME MODES",
            subtitle = "CHOOSE YOUR CHAMPIONSHIP FORMAT",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(cards) { card ->
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectMode(card.mode) }
                        .testTag("mode_card_${card.mode.name.lowercase()}"),
                    borderColor = card.color.copy(alpha = 0.55f),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(card.color.copy(alpha = 0.16f))
                                .border(1.5.dp, card.color, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = card.icon,
                                contentDescription = null,
                                tint = card.color,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = card.mode.label,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = TextPrimary,
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = card.color.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = card.mode.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = card.color,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = card.mode.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Launch ${card.mode.label}",
                            tint = card.color,
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
fun LoadingScreen(
    mode: GameMode,
    p1CharId: String,
    p2CharId: String,
) {
    val p1 = RosterConfig.byId(p1CharId)
    val p2 = RosterConfig.byId(p2CharId)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.94f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = mode.label,
                style = MaterialTheme.typography.labelLarge,
                color = ChampionGold,
            )
            Spacer(Modifier.height(22.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FighterAvatar(p1, size = 88.dp, borderColor = ElectricCyan)
                    Spacer(Modifier.height(8.dp))
                    Text(p1.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Text(
                    text = "VS",
                    style = MaterialTheme.typography.displayMedium,
                    color = ChampionGold,
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FighterAvatar(p2, size = 88.dp, borderColor = ArenaCrimson)
                    Spacer(Modifier.height(8.dp))
                    Text(p2.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
            }
            Spacer(Modifier.height(28.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .width(220.dp)
                    .height(4.dp)
                    .clip(CircleShape),
                color = ChampionGold,
                trackColor = SteelBorder,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "TIP: Chain Punch → Punch → Kick for a Debate Flurry combo!",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
