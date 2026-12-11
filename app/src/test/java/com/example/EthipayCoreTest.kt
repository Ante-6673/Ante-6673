package com.example

import com.example.database.TransactionEntity
import com.example.payments.EthiProvider
import com.example.payments.PaymentRequest
import com.example.payments.QrCodeGenerator
import com.example.payments.SimulatedPaymentManager
import com.example.payments.SmsImportParser
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EthipayCoreTest {

    @Test
    fun smsParser_extractsTelebirrDetailsAsUnverified() {
        val sample = SmsImportParser.sampleMessages.first().second
        val parsed = SmsImportParser.parse(sample).getOrThrow()
        assertEquals(EthiProvider.TELEBIRR, parsed.provider)
        assertEquals(1450.0, parsed.amountEtb, 0.01)
        assertEquals("BL94KD82P", parsed.referenceId)

        val entity = SmsImportParser.toTransactionEntity(parsed, sample)
        assertEquals(TransactionEntity.STATUS_UNVERIFIED_IMPORT, entity.status)
    }

    @Test
    fun smsParser_extractsCbeAndAwashSamples() {
        val cbe = SmsImportParser.sampleMessages[1].second
        val cbeParsed = SmsImportParser.parse(cbe).getOrThrow()
        assertEquals(EthiProvider.CBE, cbeParsed.provider)
        assertEquals(2500.0, cbeParsed.amountEtb, 0.01)

        val awash = SmsImportParser.sampleMessages[2].second
        val awashParsed = SmsImportParser.parse(awash).getOrThrow()
        assertEquals(EthiProvider.AWASH, awashParsed.provider)
        assertEquals(850.0, awashParsed.amountEtb, 0.01)
    }

    @Test
    fun simulatedPaymentManager_enforcesDemoLimits() = runTest {
        val manager = SimulatedPaymentManager()
        val ok = manager.simulatePayment(
            PaymentRequest(EthiProvider.DASHEN, "0911223344", 500.0, "Lunch")
        )
        assertTrue(ok.isSuccess)
        assertEquals(TransactionEntity.STATUS_SIMULATED, ok.getOrThrow().status)

        val tooHigh = manager.simulatePayment(
            PaymentRequest(EthiProvider.CBE, "10001234", 150_000.0, "Too high")
        )
        assertTrue(tooHigh.isFailure)
    }

    @Test
    fun qrCodeGenerator_buildsAndParsesUri() {
        val uri = QrCodeGenerator.buildPayloadUri(
            provider = EthiProvider.ABYSSINIA,
            recipient = "0922334455",
            amountEtb = 275.5,
            note = "Coffee"
        )
        val decoded = QrCodeGenerator.parsePayloadUri(uri).getOrThrow()
        assertEquals(EthiProvider.ABYSSINIA, decoded.provider)
        assertEquals("0922334455", decoded.recipient)
        assertEquals(275.5, decoded.amountEtb ?: 0.0, 0.01)
        assertEquals("Coffee", decoded.note)
    }
}
