package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "key_value_config")
data class KeyValueConfig(
    @PrimaryKey val key: String,
    val value: String
)
