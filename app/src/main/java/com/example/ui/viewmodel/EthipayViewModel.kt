package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.EthipayRepository
import com.example.database.AccountEntity
import com.example.database.AppDatabase
import com.example.database.ScheduleEntity
import com.example.database.TransactionEntity
import com.example.localization.AppLanguage
import com.example.payments.EthiProvider
import com.example.payments.PaymentRequest
import com.example.payments.QrPaymentPayload
import com.example.payments.ScheduleFrequency
import com.example.security.SecurePreferences
import com.example.security.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EthipayUiState(
    val accounts: List<AccountEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val schedules: List<ScheduleEntity> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val isLocked: Boolean = false,
    val activeReceipt: TransactionEntity? = null,
    val qrPrefill: QrPaymentPayload? = null,
    val feedbackMessage: String? = null
) {
    val totalSimulatedPaidEtb: Double
        get() = transactions
            .filter { it.status == TransactionEntity.STATUS_SIMULATED }
            .sumOf { it.amountEtb }

    val totalAccountsBalanceEtb: Double
        get() = accounts.sumOf { it.balanceEtb }

    val activeScheduleCount: Int
        get() = schedules.count { it.isActive }

    val appLanguage: AppLanguage
        get() = AppLanguage.fromCode(settings.languageCode)
}

class EthipayViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val preferences = SecurePreferences(application)
    private val repository = EthipayRepository(
        accountDao = database.accountDao(),
        transactionDao = database.transactionDao(),
        scheduleDao = database.scheduleDao(),
        preferences = preferences
    )

    private val isLockedState = MutableStateFlow(false)
    private val activeReceiptState = MutableStateFlow<TransactionEntity?>(null)
    private val qrPrefillState = MutableStateFlow<QrPaymentPayload?>(null)
    private val feedbackState = MutableStateFlow<String?>(null)

    private val transientFlow = combine(
        isLockedState,
        activeReceiptState,
        qrPrefillState,
        feedbackState
    ) { locked, receipt, prefill, feedback ->
        TransientState(locked, receipt, prefill, feedback)
    }

    val uiState: StateFlow<EthipayUiState> = combine(
        repository.accountsFlow,
        repository.transactionsFlow,
        repository.schedulesFlow,
        repository.settingsFlow,
        transientFlow
    ) { accounts, transactions, schedules, settings, transient ->
        EthipayUiState(
            accounts = accounts,
            transactions = transactions,
            schedules = schedules,
            settings = settings,
            isLocked = transient.isLocked,
            activeReceipt = transient.activeReceipt,
            qrPrefill = transient.qrPrefill,
            feedbackMessage = transient.feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EthipayUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureStarterDemoAccounts()
            val initialSettings = repository.settingsFlow.first()
            if (initialSettings.biometricLockEnabled) {
                isLockedState.value = true
            }
        }
    }

    fun unlockApp() {
        isLockedState.value = false
    }

    fun lockAppIfEnabled() {
        if (uiState.value.settings.biometricLockEnabled) {
            isLockedState.value = true
        }
    }

    fun simulatePayment(
        provider: EthiProvider,
        recipient: String,
        amountEtb: Double,
        description: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.simulatePayment(
                PaymentRequest(
                    provider = provider,
                    recipient = recipient,
                    amountEtb = amountEtb,
                    description = description
                )
            ).onSuccess { tx ->
                activeReceiptState.value = tx
                onComplete()
            }.onFailure { err ->
                feedbackState.value = err.message ?: "Unable to simulate payment."
            }
        }
    }

    fun importSms(rawSms: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.importSmsText(rawSms)
                .onSuccess { tx ->
                    feedbackState.value = "Imported ${tx.amountEtb} ETB as UNVERIFIED_IMPORT"
                    onSuccess()
                }
                .onFailure { err ->
                    feedbackState.value = err.message ?: "Could not parse SMS."
                }
        }
    }

    fun saveAccount(
        existingId: Long = 0,
        provider: EthiProvider,
        label: String,
        identifier: String,
        balanceEtb: Double,
        isPrimary: Boolean
    ) {
        viewModelScope.launch {
            repository.addOrUpdateAccount(
                existingId = existingId,
                provider = provider,
                label = label,
                identifier = identifier,
                balanceEtb = balanceEtb,
                isPrimary = isPrimary
            )
            feedbackState.value = "Account saved locally"
        }
    }

    fun deleteAccount(id: Long) {
        viewModelScope.launch {
            repository.deleteAccount(id)
        }
    }

    fun createSchedule(
        provider: EthiProvider,
        recipient: String,
        amountEtb: Double,
        frequency: ScheduleFrequency,
        description: String
    ) {
        viewModelScope.launch {
            repository.createSchedule(provider, recipient, amountEtb, frequency, description)
            feedbackState.value = "Payment reminder saved"
        }
    }

    fun toggleSchedule(id: String, active: Boolean) {
        viewModelScope.launch {
            repository.toggleSchedule(id, active)
        }
    }

    fun deleteSchedule(id: String) {
        viewModelScope.launch {
            repository.deleteSchedule(id)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setLanguageCode(language.code)
        }
    }

    fun toggleLanguage() {
        val next = if (uiState.value.appLanguage == AppLanguage.EN) AppLanguage.AM else AppLanguage.EN
        setLanguage(next)
    }

    fun setBiometricLock(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBiometricLock(enabled)
        }
    }

    fun restoreStarterAccounts() {
        viewModelScope.launch {
            repository.restoreStarterAccounts()
            feedbackState.value = "Starter demo accounts restored"
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            repository.clearAllLocalData()
            feedbackState.value = "All local records cleared"
        }
    }

    fun openReceipt(transaction: TransactionEntity) {
        activeReceiptState.value = transaction
    }

    fun dismissReceipt() {
        activeReceiptState.value = null
    }

    fun setQrPrefill(payload: QrPaymentPayload) {
        qrPrefillState.value = payload
    }

    fun consumeQrPrefill() {
        qrPrefillState.value = null
    }

    fun showMessage(message: String) {
        feedbackState.value = message
    }

    fun clearMessage() {
        feedbackState.value = null
    }

    private data class TransientState(
        val isLocked: Boolean,
        val activeReceipt: TransactionEntity?,
        val qrPrefill: QrPaymentPayload?,
        val feedback: String?
    )
}
