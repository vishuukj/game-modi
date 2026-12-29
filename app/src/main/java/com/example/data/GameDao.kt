package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM game_settings WHERE id = 1")
    fun observeSettings(): Flow<GameSettingsEntity?>

    @Query("SELECT * FROM game_settings WHERE id = 1")
    suspend fun getSettingsOnce(): GameSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: GameSettingsEntity)

    @Query("SELECT * FROM match_history ORDER BY timestamp DESC LIMIT 25")
    fun observeHistory(): Flow<List<MatchHistoryEntity>>

    @Query("SELECT * FROM match_history WHERE survivalWave > 0 ORDER BY survivalWave DESC, damageDealt DESC LIMIT 10")
    fun observeSurvivalLeaderboard(): Flow<List<MatchHistoryEntity>>

    @Insert
    suspend fun insertMatch(entry: MatchHistoryEntity)
}
