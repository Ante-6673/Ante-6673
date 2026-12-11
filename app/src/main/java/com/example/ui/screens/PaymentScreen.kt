package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.localization.LocalEthipayStrings
import com.example.payments.EthiProvider
import com.example.payments.SimulatedPaymentManager
import com.example.ui.components.DemoDisclaimerBanner
import com.example.ui.components.ProviderPickerGrid
import com.example.ui.components.formatEtb
import com.example.ui.theme.AmberDemo
import com.example.ui.viewmodel.EthipayUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentScreen(
    uiState: EthipayUiState,
    onSimulatePayment: (EthiProvider, String, Double, String) -> Unit,
    onConsumePrefill: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalEthipayStrings.current
    var selectedProvider by remember { mutableStateOf(EthiProvider.TELEBIRR) }
    var recipient by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var pendingReviewAmount by remember { mutableStateOf<Double?>(null) }

    LaunchedEffect(uiState.qrPrefill) {
        val prefill = uiState.qrPrefill
        if (prefill != null) {
            selectedProvider = prefill.provider
            recipient = prefill.recipient
            if (prefill.amountEtb != null) {
                amountText = prefill.amountEtb.toString()
            }
            if (prefill.note.isNotBlank()) {
                description = prefill.note
            }
            onConsumePrefill()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = strings.sendPaymentTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = strings.selectProvider,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ProviderPickerGrid(
                        selected = selectedProvider,
                        onSelect = { selectedProvider = it }
                    )

                    if (uiState.accounts.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            uiState.accounts.take(3).forEach { acct ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            selectedProvider = EthiProvider.fromId(acct.providerId)
                                            recipient = acct.accountIdentifier
                                        }
                                ) {
                                    Text(
                                        text = "${acct.label} (${acct.accountIdentifier})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = recipient,
                        onValueChange = {
                            recipient = it
                            validationError = null
                        },
                        label = { Text(strings.recipientLabel) },
                        placeholder = { Text(strings.recipientHint) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_recipient_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                                amountText = input
                                validationError = null
                            }
                        },
                        label = { Text(strings.amountLabel) },
                        placeholder = { Text(strings.amountHint) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_amount_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    // Quick ETB amount presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("100", "500", "1000", "5000").forEach { preset ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        amountText = preset
                                        validationError = null
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = "$preset ETB",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(strings.descriptionLabel) },
                        placeholder = { Text(strings.descriptionHint) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_description_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    if (validationError != null) {
                        Text(
                            text = validationError!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            val parsed = amountText.toDoubleOrNull()
                            when {
                                recipient.isBlank() || amountText.isBlank() -> {
                                    validationError = "Enter recipient details and amount."
                                }
                                parsed == null || !parsed.isFinite() || parsed <= 0.0 -> {
                                    validationError = "Enter a valid positive amount."
                                }
                                parsed > SimulatedPaymentManager.MAX_DEMO_LIMIT_ETB -> {
                                    validationError = "Maximum demonstration payment is 100,000 ETB."
                                }
                                else -> {
                                    pendingReviewAmount = parsed
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("review_payment_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(strings.reviewPayment)
                    }

                    DemoDisclaimerBanner(text = strings.paymentDisclaimer)
                }
            }
        }
    }

    val reviewAmount = pendingReviewAmount
    if (reviewAmount != null) {
        AlertDialog(
            onDismissRequest = { pendingReviewAmount = null },
            title = {
                Text(
                    text = strings.reviewPaymentTitle,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReviewLine("Provider", strings.providerName(selectedProvider))
                    ReviewLine("Recipient", recipient.trim())
                    ReviewLine("Amount", formatEtb(reviewAmount))
                    ReviewLine("Description", description.trim().ifEmpty { "Payment" })
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.reviewPaymentWarning,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberDemo
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalRecipient = recipient.trim()
                        val finalDesc = description.trim().ifEmpty { "Payment" }
                        pendingReviewAmount = null
                        recipient = ""
                        amountText = ""
                        description = ""
                        onSimulatePayment(selectedProvider, finalRecipient, reviewAmount, finalDesc)
                    },
                    modifier = Modifier.testTag("confirm_simulate_payment_button")
                ) {
                    Text(strings.simulatePayment)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingReviewAmount = null },
                    modifier = Modifier.testTag("cancel_review_payment_button")
                ) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun ReviewLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
