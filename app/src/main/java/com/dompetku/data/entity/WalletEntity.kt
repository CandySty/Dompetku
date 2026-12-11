package com.dompetku.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey val id: String,
    val name: String,
    val initialBalance: Long,
    val createdAt: Long,
    val updatedAt: Long
)
