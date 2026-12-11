package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.localization.LocalEthipayStrings
import com.example.payments.EthiProvider
import com.example.payments.QrCodeGenerator
import com.example.payments.QrPaymentPayload
import com.example.ui.components.DemoDisclaimerBanner
import com.example.ui.components.ProviderPickerGrid

@Composable
fun QrScreen(
    onPrefillPayment: (QrPaymentPayload) -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalEthipayStrings.current
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) }

    var provider by remember { mutableStateOf(EthiProvider.TELEBIRR) }
    var recipient by remember { mutableStateOf("0911234567") }
    var amountText by remember { mutableStateOf("500") }
    var note by remember { mutableStateOf("Coffee & Lunch") }

    var rawPayloadInput by remember { mutableStateOf("") }
    var parseError by remember { mutableStateOf<String?>(null) }

    val qrUri = remember(provider, recipient, amountText, note) {
        QrCodeGenerator.buildPayloadUri(
            provider = provider,
            recipient = recipient.ifBlank { "0911000000" },
            amountEtb = amountText.toDoubleOrNull(),
            note = note
        )
    }

    val qrBitmap = remember(qrUri) {
        QrCodeGenerator.generateQrBitmap(qrUri, 520)?.asImageBitmap()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = strings.qrTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(14.dp))
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(strings.qrGenerateTab) },
                    modifier = Modifier.testTag("qr_tab_generate")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.qrParseTab) },
                    modifier = Modifier.testTag("qr_tab_parse")
                )
            }
        }

        if (selectedTab == 0) {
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
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (qrBitmap != null) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White,
                                shadowElevation = 4.dp
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(16.dp)
                                        .size(210.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        bitmap = qrBitmap,
                                        contentDescription = "Generated ETHIPAY payment QR code",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(210.dp)
                                    .background(Color.White, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.QrCode2,
                                    contentDescription = "QR placeholder",
                                    tint = Color.Black,
                                    modifier = Modifier.size(96.dp)
                                )
                            }
                        }

                        Text(
                            text = qrUri,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(qrUri))
                                    onFeedback("QR URI copied")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("copy_qr_uri_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Copy URI")
                            }
                            Button(
                                onClick = {
                                    rawPayloadInput = qrUri
                                    selectedTab = 1
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("test_generated_qr_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.QrCodeScanner,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(strings.qrParseTab)
                            }
                        }
                    }
                }
            }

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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProviderPickerGrid(selected = provider, onSelect = { provider = it })
                        OutlinedTextField(
                            value = recipient,
                            onValueChange = { recipient = it },
                            label = { Text(strings.recipientLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { input ->
                                if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                                    amountText = input
                                }
                            },
                            label = { Text(strings.amountLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text(strings.descriptionLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }
        } else {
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = rawPayloadInput,
                            onValueChange = {
                                rawPayloadInput = it
                                parseError = null
                            },
                            label = { Text("QR Payload URI") },
                            placeholder = { Text(strings.qrPayloadInputHint) },
                            minLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qr_payload_input"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        if (parseError != null) {
                            Text(
                                text = parseError!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    rawPayloadInput = qrUri
                                    parseError = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("load_sample_qr_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Load Sample")
                            }
                            Button(
                                onClick = {
                                    QrCodeGenerator.parsePayloadUri(rawPayloadInput)
                                        .onSuccess { payload -> onPrefillPayment(payload) }
                                        .onFailure { err -> parseError = err.message ?: "Invalid QR URI" }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("apply_qr_prefill_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(strings.qrApplyToPay)
                            }
                        }
                    }
                }
            }
        }

        item {
            DemoDisclaimerBanner(text = strings.qrDisclaimer)
        }
    }
}
