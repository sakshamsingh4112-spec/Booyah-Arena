package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri

object WhatsAppUtil {
    fun formatWhatsAppDigits(raw: String, fallback: String): String {
        val cleaned = raw.filter(Char::isDigit).ifBlank { fallback.filter(Char::isDigit) }
        return when {
            cleaned.length == 10 -> "91$cleaned"
            cleaned.startsWith("0") && cleaned.length == 11 -> "91${cleaned.drop(1)}"
            else -> cleaned
        }
    }

    fun openWhatsAppChat(
        context: Context,
        rawNumber: String,
        fallbackNumber: String,
        message: String,
        onError: (String) -> Unit,
    ) {
        val digits = formatWhatsAppDigits(rawNumber, fallbackNumber)
        if (digits.length < 10) {
            onError("Invalid WhatsApp support number. Update it in Admin Panel → Settings.")
            return
        }
        val encodedText = Uri.encode(message)
        val waUri = Uri.parse("https://wa.me/$digits?text=$encodedText")
        val intent = Intent(Intent.ACTION_VIEW, waUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            onError("Could not open WhatsApp. Message +$digits directly on WhatsApp.")
        }
    }
}
