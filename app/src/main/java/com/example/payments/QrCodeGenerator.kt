package com.example.payments

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class QrPaymentPayload(
    val provider: EthiProvider,
    val recipient: String,
    val amountEtb: Double?,
    val note: String
)

object QrCodeGenerator {

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun decode(value: String): String =
        URLDecoder.decode(value, StandardCharsets.UTF_8.name())

    fun buildPayloadUri(
        provider: EthiProvider,
        recipient: String,
        amountEtb: Double?,
        note: String
    ): String {
        val params = buildList {
            add("provider=${encode(provider.id)}")
            add("recipient=${encode(recipient.trim())}")
            if (amountEtb != null && amountEtb > 0.0) {
                add("amount=${encode(String.format(java.util.Locale.US, "%.2f", amountEtb))}")
            }
            if (note.isNotBlank()) {
                add("note=${encode(note.trim())}")
            }
            add("mode=demo")
        }
        return "ethipay://pay?${params.joinToString("&")}"
    }

    fun parsePayloadUri(raw: String): Result<QrPaymentPayload> {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("ethipay://pay", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Unsupported QR format. Expected ethipay://pay?..."))
        }
        val query = runCatching { URI(trimmed).rawQuery }.getOrNull().orEmpty()
        val params = query.split("&")
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else decode(pair.substring(0, idx)) to decode(pair.substring(idx + 1))
            }
            .toMap()

        val providerId = params["provider"] ?: EthiProvider.TELEBIRR.id
        val recipient = params["recipient"].orEmpty().trim()
        if (recipient.isEmpty()) {
            return Result.failure(IllegalArgumentException("QR payload is missing recipient."))
        }
        val amount = params["amount"]?.toDoubleOrNull()
        val note = params["note"].orEmpty()
        return Result.success(
            QrPaymentPayload(
                provider = EthiProvider.fromId(providerId),
                recipient = recipient,
                amountEtb = amount,
                note = note
            )
        )
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        if (content.isBlank()) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            val dark = Color.parseColor("#0B1220")
            val light = Color.WHITE
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix[x, y]) dark else light
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        }.getOrNull()
    }
}
