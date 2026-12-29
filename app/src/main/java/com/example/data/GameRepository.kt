package com.example.data

import com.example.game.MatchStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class AchievementDef(
    val id: String,
    val title: String,
    val desc: String,
    val rewardVotes: Int,
)

object Achievements {
    val all = listOf(
        AchievementDef("first_win", "First Mandate", "Win your first stadium match.", 100),
        AchievementDef("combo_5", "Debate Dominator", "Land a 5-hit combo in combat.", 120),
        AchievementDef("combo_10", "Landslide Legend", "Land a 10-hit combo.", 250),
        AchievementDef("survival_3", "Term Survivor", "Clear Wave 3 in Survival Mode.", 150),
        AchievementDef("expert_win", "Supreme Champion", "Defeat an Expert AI opponent.", 300),
        AchievementDef("ten_wins", "Hall of Senate", "Reach 10 total victories.", 400),
    )
}

class GameRepository(private val dao: GameDao) {
    val profile: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }
    val settings: Flow<GameSettingsEntity> = dao.observeSettings().map { it ?: GameSettingsEntity() }
    val history: Flow<List<MatchHistoryEntity>> = dao.observeHistory()
    val survivalLeaderboard: Flow<List<MatchHistoryEntity>> = dao.observeSurvivalLeaderboard()

    suspend fun ensureDefaults() {
        if (dao.getProfileOnce() == null) dao.upsertProfile(PlayerProfileEntity())
        if (dao.getSettingsOnce() == null) dao.upsertSettings(GameSettingsEntity())
    }

    suspend fun saveSettings(settings: GameSettingsEntity) {
        dao.upsertSettings(settings)
    }

    suspend fun updateDisplayName(name: String) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(displayName = name.trim().ifEmpty { "Contender" }.take(18)))
    }

    suspend fun selectFighter(charId: String, skinId: String) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(selectedCharId = charId, selectedSkinId = skinId))
    }

    suspend fun unlockSkin(charId: String, skinId: String, cost: Int): Boolean {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val key = "$charId:$skinId"
        val unlocked = current.unlockedSkinsCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
        if (key in unlocked) return true
        if (current.votes < cost) return false
        unlocked.add(key)
        dao.upsertProfile(
            current.copy(
                votes = current.votes - cost,
                unlockedSkinsCsv = unlocked.joinToString(","),
                selectedCharId = charId,
                selectedSkinId = skinId,
            ),
        )
        return true
    }

    suspend fun recordMatch(stats: MatchStats): List<AchievementDef> {
        dao.insertMatch(
            MatchHistoryEntity(
                modeName = stats.mode.label,
                playerCharId = stats.playerCharId,
                opponentCharId = stats.opponentCharId,
                difficultyName = stats.difficulty.label,
                won = stats.won,
                damageDealt = stats.playerDamageDealt,
                maxCombo = stats.maxCombo,
                accuracyPercent = stats.accuracyPercent,
                survivalWave = stats.survivalWave,
                xpEarned = stats.xpEarned,
            ),
        )

        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val newXp = current.xp + stats.xpEarned
        val newLevel = (newXp / 300) + 1
        val newWins = current.wins + if (stats.won) 1 else 0
        val newLosses = current.losses + if (!stats.won) 1 else 0
        val bestWave = maxOf(current.bestSurvivalWave, stats.survivalWave)

        val earnedSet = current.achievementsCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
        val newlyEarned = mutableListOf<AchievementDef>()
        fun grant(id: String) {
            if (id !in earnedSet) {
                earnedSet.add(id)
                Achievements.all.find { it.id == id }?.let { newlyEarned.add(it) }
            }
        }
        if (stats.won) grant("first_win")
        if (stats.maxCombo >= 5) grant("combo_5")
        if (stats.maxCombo >= 10) grant("combo_10")
        if (stats.survivalWave >= 3) grant("survival_3")
        if (stats.won && stats.difficulty.name == "EXPERT") grant("expert_win")
        if (newWins >= 10) grant("ten_wins")

        val achVotes = newlyEarned.sumOf { it.rewardVotes }
        dao.upsertProfile(
            current.copy(
                xp = newXp,
                level = newLevel,
                votes = current.votes + stats.votesEarned + achVotes,
                wins = newWins,
                losses = newLosses,
                bestSurvivalWave = bestWave,
                achievementsCsv = earnedSet.joinToString(","),
            ),
        )
        return newlyEarned
    }
}
