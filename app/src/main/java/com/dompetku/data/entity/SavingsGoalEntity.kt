package com.dompetku.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val targetAmount: Long,
    val savedAmount: Long,
    val targetDate: Long,
    val createdAt: Long
)
