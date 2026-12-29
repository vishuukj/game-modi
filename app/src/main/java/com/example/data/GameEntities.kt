package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "Contender",
    val xp: Int = 0,
    val level: Int = 1,
    val votes: Int = 150,
    val wins: Int = 0,
    val losses: Int = 0,
    val bestSurvivalWave: Int = 0,
    val selectedCharId: String = "goldcrest",
    val selectedSkinId: String = "classic",
    val unlockedSkinsCsv: String = "",
    val achievementsCsv: String = "",
)

@Entity(tableName = "match_history")
data class MatchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val modeName: String,
    val playerCharId: String,
    val opponentCharId: String,
    val difficultyName: String,
    val won: Boolean,
    val damageDealt: Int,
    val maxCombo: Int,
    val accuracyPercent: Int,
    val survivalWave: Int,
    val xpEarned: Int,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "game_settings")
data class GameSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val graphicsQuality: String = "HIGH",
    val difficulty: String = "MEDIUM",
    val sfxEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val sfxVolume: Float = 0.85f,
    val musicVolume: Float = 0.45f,
    val cameraSensitivity: Float = 1.0f,
    val lockOnCamera: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val showFps: Boolean = true,
    val showHitboxes: Boolean = false,
)
