package com.example.data

import com.example.database.AccountDao
import com.example.database.AccountEntity
import com.example.database.ScheduleDao
import com.example.database.ScheduleEntity
import com.example.database.TransactionDao
import com.example.database.TransactionEntity
import com.example.payments.EthiProvider
import com.example.payments.PaymentRequest
import com.example.payments.ScheduleFrequency
import com.example.payments.SimulatedPaymentManager
import com.example.payments.SmsImportParser
import com.example.security.SecurePreferences
import com.example.security.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID

class EthipayRepository(
    private val accountDao: AccountDao,
    private val transactionDao: TransactionDao,
    private val scheduleDao: ScheduleDao,
    private val preferences: SecurePreferences,
    private val paymentManager: SimulatedPaymentManager = SimulatedPaymentManager()
) {
    val accountsFlow: Flow<List<AccountEntity>> = accountDao.observeAll()
    val transactionsFlow: Flow<List<TransactionEntity>> = transactionDao.observeAll()
    val schedulesFlow: Flow<List<ScheduleEntity>> = scheduleDao.observeAll()
    val settingsFlow: Flow<UserSettings> = preferences.settingsFlow

    suspend fun ensureStarterDemoAccounts() {
        val settings = preferences.settingsFlow.first()
        if (!settings.demoSeeded && accountDao.count() == 0) {
            seedStarterAccounts()
            preferences.markDemoSeeded()
        }
    }

    suspend fun restoreStarterAccounts() {
        seedStarterAccounts()
        preferences.markDemoSeeded()
    }

    private suspend fun seedStarterAccounts() {
        accountDao.insert(
            AccountEntity(
                providerId = EthiProvider.TELEBIRR.id,
                label = "Telebirr Demo Wallet",
                accountIdentifier = "0911 234 567",
                balanceEtb = 4_250.00,
                isPrimary = true
            )
        )
        accountDao.insert(
            AccountEntity(
                providerId = EthiProvider.CBE.id,
                label = "CBE Demo Savings",
                accountIdentifier = "1000 4829 1104",
                balanceEtb = 12_800.00,
                isPrimary = false
            )
        )
    }

    suspend fun simulatePayment(request: PaymentRequest): Result<TransactionEntity> {
        return paymentManager.simulatePayment(request).onSuccess { tx ->
            transactionDao.insert(tx)
        }
    }

    suspend fun importSmsText(rawSms: String): Result<TransactionEntity> {
        return SmsImportParser.parse(rawSms).mapCatching { parsed ->
            val entity = SmsImportParser.toTransactionEntity(parsed, rawSms)
            transactionDao.insert(entity)
            entity
        }
    }

    suspend fun addOrUpdateAccount(
        existingId: Long = 0,
        provider: EthiProvider,
        label: String,
        identifier: String,
        balanceEtb: Double,
        isPrimary: Boolean
    ) {
        val entity = AccountEntity(
            id = existingId,
            providerId = provider.id,
            label = label.trim().ifEmpty { "${provider.displayName} Demo" },
            accountIdentifier = identifier.trim(),
            balanceEtb = balanceEtb.coerceAtLeast(0.0),
            isPrimary = isPrimary,
            updatedAt = System.currentTimeMillis()
        )
        if (existingId == 0L) {
            accountDao.insert(entity)
        } else {
            accountDao.update(entity)
        }
    }

    suspend fun deleteAccount(id: Long) = accountDao.deleteById(id)

    suspend fun createSchedule(
        provider: EthiProvider,
        recipient: String,
        amountEtb: Double,
        frequency: ScheduleFrequency,
        description: String
    ): ScheduleEntity {
        val shortId = UUID.randomUUID().toString().substring(0, 6).uppercase()
        val schedule = ScheduleEntity(
            id = "SCH-${System.currentTimeMillis().toString().takeLast(5)}-$shortId",
            providerId = provider.id,
            recipient = recipient.trim(),
            amountEtb = amountEtb,
            frequency = frequency.id,
            description = description.trim().ifEmpty { "Scheduled reminder" },
            isActive = true
        )
        scheduleDao.insert(schedule)
        return schedule
    }

    suspend fun toggleSchedule(id: String, active: Boolean) = scheduleDao.setActive(id, active)

    suspend fun deleteSchedule(id: String) = scheduleDao.deleteById(id)

    suspend fun setBiometricLock(enabled: Boolean) = preferences.setBiometricLock(enabled)

    suspend fun setLanguageCode(code: String) = preferences.setLanguageCode(code)

    suspend fun clearAllLocalData() {
        accountDao.deleteAll()
        transactionDao.deleteAll()
        scheduleDao.deleteAll()
    }
}
