package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val providerId: String,
    val recipient: String,
    val amountEtb: Double,
    val description: String,
    val status: String,
    val sourceType: String,
    val rawSnippet: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val STATUS_SIMULATED = "SUCCESS (SIMULATED)"
        const val STATUS_UNVERIFIED_IMPORT = "UNVERIFIED_IMPORT"
        const val SOURCE_SIMULATED = "SIMULATED_PAYMENT"
        const val SOURCE_SMS_IMPORT = "SMS_IMPORT"
    }
}
