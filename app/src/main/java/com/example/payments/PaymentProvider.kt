package com.example.payments

import androidx.compose.ui.graphics.Color
import com.example.database.TransactionEntity
import java.util.UUID

enum class EthiProvider(
    val id: String,
    val displayName: String,
    val amharicName: String,
    val shortCode: String,
    val accentColor: Color
) {
    TELEBIRR(
        id = "telebirr",
        displayName = "Telebirr",
        amharicName = "ቴሌብር",
        shortCode = "TB",
        accentColor = Color(0xFF22C55E)
    ),
    CBE(
        id = "cbe",
        displayName = "CBE",
        amharicName = "ንግድ ባንክ",
        shortCode = "CBE",
        accentColor = Color(0xFFA855F7)
    ),
    AWASH(
        id = "awash",
        displayName = "Awash Bank",
        amharicName = "አዋሽ ባንክ",
        shortCode = "AWB",
        accentColor = Color(0xFF0EA5E9)
    ),
    DASHEN(
        id = "dashen",
        displayName = "Dashen Bank",
        amharicName = "ዳሽን ባንክ",
        shortCode = "DSH",
        accentColor = Color(0xFF3B82F6)
    ),
    ABYSSINIA(
        id = "abyssinia",
        displayName = "Bank of Abyssinia",
        amharicName = "አቢሲኒያ ባንክ",
        shortCode = "BOA",
        accentColor = Color(0xFFF59E0B)
    );

    companion object {
        fun fromId(id: String): EthiProvider {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.displayName.equals(id, ignoreCase = true) }
                ?: TELEBIRR
        }
    }
}

enum class ScheduleFrequency(val id: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly");

    companion object {
        fun fromId(id: String): ScheduleFrequency =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MONTHLY
    }
}

data class PaymentRequest(
    val provider: EthiProvider,
    val recipient: String,
    val amountEtb: Double,
    val description: String
)

interface PaymentProviderContract {
    suspend fun simulatePayment(request: PaymentRequest): Result<TransactionEntity>
}

class SimulatedPaymentManager : PaymentProviderContract {
    companion object {
        const val MAX_DEMO_LIMIT_ETB = 100_000.0
    }

    override suspend fun simulatePayment(request: PaymentRequest): Result<TransactionEntity> {
        val cleanRecipient = request.recipient.trim()
        if (cleanRecipient.isEmpty()) {
            return Result.failure(IllegalArgumentException("Recipient required"))
        }
        if (!request.amountEtb.isFinite() || request.amountEtb <= 0.0) {
            return Result.failure(IllegalArgumentException("Invalid amount"))
        }
        if (request.amountEtb > MAX_DEMO_LIMIT_ETB) {
            return Result.failure(IllegalArgumentException("Demo limit exceeded"))
        }

        val shortHash = UUID.randomUUID().toString().substring(0, 6).uppercase()
        val tx = TransactionEntity(
            id = "DEMO-${System.currentTimeMillis().toString().takeLast(6)}-$shortHash",
            providerId = request.provider.id,
            recipient = cleanRecipient,
            amountEtb = request.amountEtb,
            description = request.description.trim().ifEmpty { "Payment" },
            status = TransactionEntity.STATUS_SIMULATED,
            sourceType = TransactionEntity.SOURCE_SIMULATED,
            createdAt = System.currentTimeMillis()
        )
        return Result.success(tx)
    }
}
