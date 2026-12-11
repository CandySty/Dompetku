package com.dompetku.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recurring_transactions")
data class RecurringTransactionEntity(
    @PrimaryKey val id: String,
    val walletId: String,
    val categoryId: String,
    val type: TransactionType,
    val amount: Long,
    val description: String,
    val frequency: RecurringFrequency,
    val nextExecutionDate: Long,
    val isActive: Boolean
)
