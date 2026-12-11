package com.dompetku.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "app_settings",
    indices = [Index(value = ["key"], unique = true)]
)
data class AppSettingsEntity(
    @PrimaryKey val id: String,
    val key: String,
    val value: String
)
