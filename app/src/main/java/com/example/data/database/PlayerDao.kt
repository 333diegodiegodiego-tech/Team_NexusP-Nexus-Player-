package com.example.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerDao {
    @Query("SELECT * FROM locked_songs ORDER BY timestamp DESC")
    fun getAllLockedSongs(): Flow<List<LockedSong>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLockedSong(song: LockedSong): Long

    @Query("DELETE FROM locked_songs WHERE id = :id")
    suspend fun deleteLockedSongById(id: Int)

    @Query("SELECT * FROM locked_songs WHERE id = :id")
    suspend fun getLockedSongById(id: Int): LockedSong?

    @Query("SELECT * FROM key_value_config WHERE `key` = :key")
    fun getConfigFlow(key: String): Flow<KeyValueConfig?>

    @Query("SELECT value FROM key_value_config WHERE `key` = :key")
    suspend fun getConfigValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfig(config: KeyValueConfig)
}
