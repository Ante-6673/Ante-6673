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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.database.TransactionEntity
import com.example.localization.LocalEthipayStrings
import com.example.payments.EthiProvider
import com.example.payments.SmsImportParser
import com.example.ui.components.DemoDisclaimerBanner
import com.example.ui.components.ProviderAvatar
import com.example.ui.components.StatusPill
import com.example.ui.components.formatEtb
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberDemo
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.EthipayUiState

private enum class HistoryFilter {
    ALL,
    SIMULATED,
    IMPORTED
}

@Composable
fun HistoryScreen(
    uiState: EthipayUiState,
    onOpenReceipt: (TransactionEntity) -> Unit,
    onOpenSmsImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalEthipayStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }

    val filteredTransactions = remember(uiState.transactions, searchQuery, filter) {
        uiState.transactions.filter { tx ->
            val matchesFilter = when (filter) {
                HistoryFilter.ALL -> true
                HistoryFilter.SIMULATED -> tx.status == TransactionEntity.STATUS_SIMULATED
                HistoryFilter.IMPORTED -> tx.status == TransactionEntity.STATUS_UNVERIFIED_IMPORT
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                tx.recipient.contains(q, ignoreCase = true) ||
                tx.providerId.contains(q, ignoreCase = true) ||
                tx.id.contains(q, ignoreCase = true) ||
                tx.description.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.historyTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Button(
                    onClick = onOpenSmsImport,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("open_sms_import_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Sms,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(strings.importSms)
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchHistoryHint) },
                leadingIcon = {
                    Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input"),
                shape = RoundedCornerShape(14.dp)
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filter == HistoryFilter.ALL,
                    onClick = { filter = HistoryFilter.ALL },
                    label = { Text(strings.filterAll) },
                    modifier = Modifier.testTag("filter_all")
                )
                FilterChip(
                    selected = filter == HistoryFilter.SIMULATED,
                    onClick = { filter = HistoryFilter.SIMULATED },
                    label = { Text(strings.filterSimulated) },
                    modifier = Modifier.testTag("filter_simulated")
                )
                FilterChip(
                    selected = filter == HistoryFilter.IMPORTED,
                    onClick = { filter = HistoryFilter.IMPORTED },
                    label = { Text(strings.filterImported) },
                    modifier = Modifier.testTag("filter_imported")
                )
            }
        }

        if (filteredTransactions.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = strings.emptyHistory,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredTransactions, key = { it.id }) { tx ->
                TransactionHistoryCard(tx = tx, onClick = { onOpenReceipt(tx) })
            }
        }
    }
}

@Composable
private fun TransactionHistoryCard(
    tx: TransactionEntity,
    onClick: () -> Unit
) {
    val strings = LocalEthipayStrings.current
    val provider = EthiProvider.fromId(tx.providerId)
    val isSimulated = tx.status == TransactionEntity.STATUS_SIMULATED

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("tx_card_${tx.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProviderAvatar(provider = provider)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.providerName(provider)} — ${formatEtb(tx.amountEtb)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tx.recipient,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    text = if (isSimulated) "SIMULATED" else "UNVERIFIED",
                    containerColor = if (isSimulated) EmeraldContainer else AmberContainer,
                    contentColor = if (isSimulated) EmeraldSuccess else AmberDemo
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatTimestamp(tx.createdAt),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = tx.id,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmsImportDialog(
    onDismiss: () -> Unit,
    onParseAndSave: (String) -> Unit
) {
    val strings = LocalEthipayStrings.current
    var smsText by remember { mutableStateOf("") }
    val previewResult = remember(smsText) {
        if (smsText.isBlank()) null else SmsImportParser.parse(smsText)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.pasteSmsTitle,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.sampleSmsLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SmsImportParser.sampleMessages.forEach { (label, sample) ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { smsText = sample }
                                .testTag("sample_sms_$label")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = smsText,
                    onValueChange = { smsText = it },
                    placeholder = { Text(strings.pasteSmsHint) },
                    minLines = 4,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sms_paste_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                previewResult?.onSuccess { parsed ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "${strings.providerName(parsed.provider)} • ${formatEtb(parsed.amountEtb)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldSuccess
                            )
                            Text(
                                text = "${parsed.recipientOrSender} • Ref: ${parsed.referenceId}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }?.onFailure { err ->
                    if (smsText.length >= 10) {
                        Text(
                            text = err.message ?: "Unable to parse SMS",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                DemoDisclaimerBanner(text = strings.smsImportDisclaimer)
            }
        },
        confirmButton = {
            Button(
                onClick = { onParseAndSave(smsText) },
                enabled = previewResult?.isSuccess == true,
                modifier = Modifier.testTag("save_sms_import_button")
            ) {
                Text(strings.parseAndSaveSms)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
