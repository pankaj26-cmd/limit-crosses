package com.limitcrosses.app.core.security

import android.graphics.Bitmap
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter

object QrCodeHelper {

    fun buildInviteQrContent(inviteCode: String): String {
        val clean = SecurityManager.normalizeInviteCode(inviteCode).uppercase()
        return "limitcrosses://invite?code=$clean"
    }

    /**
     * Extracts invite code whether scanned QR contains full deep link
     * ("limitcrosses://invite?code=LC-XXXX-XXXX") or raw code ("LC-XXXX-XXXX").
     */
    fun extractInviteCodeFromScan(rawScanned: String): String {
        val trimmed = rawScanned.trim()
        val codeParamMatch = Regex("""[?&]code=([^&\s]+)""", RegexOption.IGNORE_CASE).find(trimmed)
        val extracted = codeParamMatch?.groupValues?.getOrNull(1) ?: trimmed
        return SecurityManager.normalizeInviteCode(extracted).uppercase()
    }

    fun extractSyncCodeFromScan(rawScanned: String): String {
        val trimmed = rawScanned.trim()
        val lcrMatch = Regex("""LCR-[A-Za-z0-9_-]+""").find(trimmed)
        return lcrMatch?.value ?: trimmed
    }

    fun encodeQrMatrix(content: String, size: Int = 256): BitMatrix? {
        return try {
            QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
        } catch (_: Exception) {
            null
        }
    }

    fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        return try {
            val width = bitmap.width
            val height = bitmap.height
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            val source = RGBLuminanceSource(width, height, pixels)
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
            MultiFormatReader().decode(binaryBitmap).text
        } catch (_: Exception) {
            null
        }
    }

    fun extractCodeFromUriString(uriString: String): String? {
        return try {
            val uri = Uri.parse(uriString)
            uri.getQueryParameter("code")
        } catch (_: Exception) {
            null
        }
    }
}
