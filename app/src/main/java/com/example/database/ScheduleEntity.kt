package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey val id: String,
    val providerId: String,
    val recipient: String,
    val amountEtb: Double,
    val frequency: String,
    val description: String,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
