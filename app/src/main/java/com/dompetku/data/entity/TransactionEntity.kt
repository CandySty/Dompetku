package com.dompetku.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["walletId"]),
        Index(value = ["destinationWalletId"]),
        Index(value = ["categoryId"]),
        Index(value = ["transactionDate"])
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val walletId: String,
    val destinationWalletId: String? = null,
    val type: TransactionType,
    val categoryId: String? = null,
    val amount: Long,
    val description: String,
    val transactionDate: Long,
    val createdAt: Long,
    val updatedAt: Long
)
