package com.example.game

enum class GameMode(val label: String, val badge: String, val description: String) {
    VS_AI("VS AI", "ARCADE", "Best-of-3 stadium bout against tactical AI"),
    LOCAL_2P("LOCAL 2P", "VERSUS", "Shared device or dual keyboard duel"),
    SURVIVAL("SURVIVAL", "ENDLESS", "Face rising champions & protect your HP"),
    PRACTICE("PRACTICE", "DOJO", "Unlimited HP, hitbox view & combo lab"),
    ONLINE("ONLINE", "LOBBY", "Socket.IO multiplayer (Offline Dev Mode)"),
}

enum class Difficulty(
    val label: String,
    val reactionSec: Float,
    val aggression: Float,
    val blockChance: Float,
    val dodgeChance: Float,
    val specialChance: Float,
) {
    EASY("EASY", 0.62f, 0.36f, 0.16f, 0.08f, 0.14f),
    MEDIUM("MEDIUM", 0.40f, 0.56f, 0.34f, 0.22f, 0.30f),
    HARD("HARD", 0.24f, 0.76f, 0.52f, 0.36f, 0.48f),
    EXPERT("EXPERT", 0.13f, 0.90f, 0.68f, 0.52f, 0.65f),
}

enum class GraphicsQuality(
    val label: String,
    val crowdCount: Int,
    val showSpotBeams: Boolean,
    val showContactShadows: Boolean,
    val renderScale: Float,
) {
    LOW("LOW", 120, false, true, 0.72f),
    MEDIUM("MEDIUM", 260, true, true, 0.88f),
    HIGH("HIGH", 440, true, true, 1.0f),
}

enum class PracticeDummyMode(val label: String) {
    STAND("STAND"),
    BLOCK("BLOCK"),
    EVADE("DODGE"),
    SPAR("SPAR"),
}

enum class AnimState {
    IDLE,
    WALK,
    RUN,
    TURN,
    JUMP,
    LIGHT_PUNCH,
    HEAVY_PUNCH,
    LIGHT_KICK,
    HEAVY_KICK,
    JUMP_ATTACK,
    GRAB_PUSH,
    SPECIAL_ATTACK,
    BLOCK,
    DODGE,
    HIT_STUN,
    KNOCKBACK,
    KNOCKOUT,
    VICTORY,
}

enum class AttackType(
    val label: String,
    val damage: Float,
    val staminaCost: Float,
    val specialGain: Float,
    val specialCost: Float,
    val range: Float,
    val startupSec: Float,
    val activeSec: Float,
    val recoverySec: Float,
    val knockback: Float,
    val hitStunSec: Float,
    val isHeavy: Boolean = false,
    val anim: AnimState,
) {
    LIGHT_PUNCH("Jab", 7f, 6f, 8f, 0f, 1.85f, 0.08f, 0.12f, 0.14f, 1.1f, 0.24f, false, AnimState.LIGHT_PUNCH),
    HEAVY_PUNCH("Cross", 13f, 12f, 12f, 0f, 2.05f, 0.15f, 0.16f, 0.26f, 2.6f, 0.36f, true, AnimState.HEAVY_PUNCH),
    LIGHT_KICK("Snap Kick", 9f, 8f, 9f, 0f, 2.15f, 0.11f, 0.14f, 0.19f, 1.6f, 0.28f, false, AnimState.LIGHT_KICK),
    HEAVY_KICK("Spin Kick", 15f, 14f, 14f, 0f, 2.35f, 0.18f, 0.18f, 0.30f, 3.2f, 0.42f, true, AnimState.HEAVY_KICK),
    JUMP_ATTACK("Air Strike", 12f, 10f, 11f, 0f, 2.25f, 0.10f, 0.22f, 0.20f, 2.4f, 0.34f, true, AnimState.JUMP_ATTACK),
    GRAB_PUSH("Shove", 8f, 11f, 10f, 0f, 1.65f, 0.12f, 0.14f, 0.24f, 4.4f, 0.40f, true, AnimState.GRAB_PUSH),
    SPECIAL_ENERGY("Energy Surge", 20f, 14f, 0f, 50f, 3.60f, 0.22f, 0.24f, 0.36f, 4.8f, 0.55f, true, AnimState.SPECIAL_ATTACK),
    SPECIAL_ULTIMATE("Ultimate Finisher", 29f, 18f, 0f, 100f, 4.30f, 0.28f, 0.30f, 0.42f, 6.2f, 0.72f, true, AnimState.SPECIAL_ATTACK),
}

enum class AIState {
    IDLE,
    PATROL,
    APPROACH,
    CHASE,
    ATTACK,
    BLOCK,
    DODGE,
    COUNTER,
    RECOVER,
    RETREAT,
}

enum class MatchPhase {
    INTRO,
    COUNTDOWN,
    FIGHTING,
    KO_SLOWMO,
    ROUND_END,
    MATCH_OVER,
}

enum class CameraMode {
    NORMAL,
    LOCK_ON,
    SPECIAL_CINEMATIC,
    KNOCKOUT,
    VICTORY,
}

data class FighterInput(
    val moveX: Float = 0f,
    val moveZ: Float = 0f,
    val lightPunch: Boolean = false,
    val heavyPunch: Boolean = false,
    val lightKick: Boolean = false,
    val heavyKick: Boolean = false,
    val special: Boolean = false,
    val grab: Boolean = false,
    val jump: Boolean = false,
    val dodge: Boolean = false,
    val block: Boolean = false,
)

data class FighterSnapshot(
    val id: String,
    val name: String,
    val title: String,
    val portraitRes: Int?,
    val accentColor: Long,
    val specialName: String,
    val health: Float,
    val maxHealth: Float,
    val stamina: Float,
    val maxStamina: Float,
    val special: Float,
    val roundsWon: Int,
    val comboCount: Int,
    val lastComboName: String,
    val isBlocking: Boolean,
    val isDodging: Boolean,
    val animState: AnimState,
    val aiState: AIState,
)

data class DamagePopup(
    val id: Long,
    val text: String,
    val isPlayer2Side: Boolean,
    val isCritical: Boolean,
    val colorHex: Long,
    val ageSec: Float,
)

data class MatchStats(
    val won: Boolean,
    val mode: GameMode,
    val playerCharId: String,
    val opponentCharId: String,
    val difficulty: Difficulty,
    val playerDamageDealt: Int,
    val opponentDamageDealt: Int,
    val maxCombo: Int,
    val landedHits: Int,
    val totalAttacks: Int,
    val blocksLanded: Int,
    val survivalWave: Int,
    val xpEarned: Int,
    val votesEarned: Int,
    val durationSec: Int,
) {
    val accuracyPercent: Int
        get() = if (totalAttacks > 0) ((landedHits * 100f) / totalAttacks).toInt().coerceIn(0, 100) else 0
}

data class HudSnapshot(
    val phase: MatchPhase,
    val mode: GameMode,
    val roundNumber: Int,
    val timerSec: Int,
    val announcement: String,
    val p1: FighterSnapshot,
    val p2: FighterSnapshot,
    val survivalWave: Int,
    val fps: Int,
    val popups: List<DamagePopup>,
    val screenFlash: Float,
    val finishedStats: MatchStats?,
)

enum class GameSoundEvent {
    PUNCH,
    HEAVY_IMPACT,
    KICK,
    BLOCK,
    DODGE,
    JUMP,
    SPECIAL,
    COUNTDOWN_TICK,
    FIGHT_BELL,
    CROWD_CHEER,
    KO,
    VICTORY,
    DEFEAT,
    MENU_TAP,
}
