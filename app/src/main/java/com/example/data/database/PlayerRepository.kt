package com.example.data.database

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlayerRepository(private val playerDao: PlayerDao) {

    val allLockedSongs: Flow<List<LockedSong>> = playerDao.getAllLockedSongs()

    suspend fun insertLockedSong(song: LockedSong): Long {
        return playerDao.insertLockedSong(song)
    }

    suspend fun deleteLockedSongById(id: Int) {
        playerDao.deleteLockedSongById(id)
    }

    suspend fun getLockedSongById(id: Int): LockedSong? {
        return playerDao.getLockedSongById(id)
    }

    fun getPinFlow(): Flow<String?> {
        return playerDao.getConfigFlow("vault_pin").map { it?.value }
    }

    suspend fun getPin(): String? {
        return playerDao.getConfigValue("vault_pin")
    }

    suspend fun savePin(pin: String) {
        playerDao.insertConfig(KeyValueConfig("vault_pin", pin))
    }

    fun getThemeModeFlow(): Flow<String> {
        return playerDao.getConfigFlow("theme_mode").map { it?.value ?: "auto" }
    }

    suspend fun saveThemeMode(mode: String) {
        playerDao.insertConfig(KeyValueConfig("theme_mode", mode))
    }
}
