package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "locked_songs")
data class LockedSong(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val originalPath: String,
    val fileName: String,
    val title: String,
    val artist: String,
    val duration: Long,
    val vaultFileName: String,
    val timestamp: Long = System.currentTimeMillis()
)
