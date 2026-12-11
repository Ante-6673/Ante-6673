package com.example.payments

import com.example.database.TransactionEntity
import java.util.UUID

data class ParsedSmsResult(
    val provider: EthiProvider,
    val amountEtb: Double,
    val recipientOrSender: String,
    val referenceId: String,
    val description: String
)

object SmsImportParser {

    val sampleMessages: List<Pair<String, String>> = listOf(
        "Telebirr" to "Dear Customer, you have transferred ETB 1,450.00 to Abebe Bikila (0911223344) on 11/12/2026. Transaction ID: BL94KD82P. Your current balance is ETB 3,800.00.",
        "CBE" to "Dear Customer, your CBE account 1000****4821 has been debited with ETB 2,500.00 for transfer to Selamawit Tadesse. Ref: FT26345X91M.",
        "Awash Bank" to "Awash Bank: You paid Birr 850.00 to Ethio Telecom Bill. Reference: AWB992817."
    )

    fun parse(rawSms: String): Result<ParsedSmsResult> {
        val text = rawSms.trim()
        if (text.length < 10) {
            return Result.failure(IllegalArgumentException("SMS text is too short to parse."))
        }

        val lower = text.lowercase()
        val provider = when {
            "telebirr" in lower -> EthiProvider.TELEBIRR
            "cbe" in lower || "commercial bank" in lower -> EthiProvider.CBE
            "awash" in lower -> EthiProvider.AWASH
            "dashen" in lower -> EthiProvider.DASHEN
            "abyssinia" in lower || "boa" in lower -> EthiProvider.ABYSSINIA
            else -> EthiProvider.TELEBIRR
        }

        val amountRegex = Regex(
            pattern = """(?:ETB|Birr|Br)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)|([0-9][0-9,]*(?:\.[0-9]{1,2})?)\s*(?:ETB|Birr|Br)""",
            option = RegexOption.IGNORE_CASE
        )
        val amountMatch = amountRegex.find(text)
        val rawNumber = amountMatch?.groupValues?.drop(1)?.firstOrNull { it.isNotBlank() }
            ?.replace(",", "")
        val amount = rawNumber?.toDoubleOrNull()
            ?: return Result.failure(IllegalArgumentException("Could not find an ETB / Birr amount in the pasted text."))

        if (amount <= 0.0) {
            return Result.failure(IllegalArgumentException("Parsed amount must be greater than zero."))
        }

        val refRegex = Regex(
            pattern = """(?:Ref(?:erence)?|Transaction\s*ID|Txn(?:\s*ID)?|FT)\s*[:#]?\s*([A-Z0-9-]{5,20})""",
            option = RegexOption.IGNORE_CASE
        )
        val refMatch = refRegex.find(text)
        val refId = refMatch?.groupValues?.getOrNull(1)?.uppercase()
            ?: "IMP-${UUID.randomUUID().toString().substring(0, 6).uppercase()}"

        val toRegex = Regex(
            pattern = """(?:to|for)\s+([A-Za-z][A-Za-z0-9\s.'-]{2,36}?)(?:\s*\(|\s+on|\s+Ref|\.|,|$)""",
            option = RegexOption.IGNORE_CASE
        )
        val recipient = toRegex.find(text)?.groupValues?.getOrNull(1)?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: "${provider.displayName} Import"

        return Result.success(
            ParsedSmsResult(
                provider = provider,
                amountEtb = amount,
                recipientOrSender = recipient,
                referenceId = refId,
                description = "Imported SMS ($refId)"
            )
        )
    }

    fun toTransactionEntity(parsed: ParsedSmsResult, rawSms: String): TransactionEntity {
        val uniqueSuffix = UUID.randomUUID().toString().substring(0, 4).uppercase()
        return TransactionEntity(
            id = "IMP-${parsed.referenceId}-$uniqueSuffix",
            providerId = parsed.provider.id,
            recipient = parsed.recipientOrSender,
            amountEtb = parsed.amountEtb,
            description = parsed.description,
            status = TransactionEntity.STATUS_UNVERIFIED_IMPORT,
            sourceType = TransactionEntity.SOURCE_SMS_IMPORT,
            rawSnippet = rawSms.trim().take(240),
            createdAt = System.currentTimeMillis()
        )
    }
}
