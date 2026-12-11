package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val providerId: String,
    val label: String,
    val accountIdentifier: String,
    val balanceEtb: Double,
    val isPrimary: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)
