package com.example.util

import android.content.Intent

data class UpiIntentResult(
    val status: UpiTxStatus,
    val txnId: String,
    val txnRef: String,
    val approvalRefNo: String,
    val responseCode: String,
    val rawMessage: String,
)

enum class UpiTxStatus {
    SUCCESS,
    SUBMITTED_PENDING,
    FAILURE,
    CANCELLED,
}

object UpiResponseParser {
    fun parse(intent: Intent?): UpiIntentResult {
        if (intent == null) {
            return UpiIntentResult(
                status = UpiTxStatus.CANCELLED,
                txnId = "",
                txnRef = "",
                approvalRefNo = "",
                responseCode = "",
                rawMessage = "Payment cancelled.",
            )
        }

        val rawResponse = intent.getStringExtra("response")
            ?: intent.getStringExtra("Status")
            ?: ""

        if (rawResponse.isBlank()) {
            return UpiIntentResult(
                status = UpiTxStatus.CANCELLED,
                txnId = "",
                txnRef = "",
                approvalRefNo = "",
                responseCode = "",
                rawMessage = "Payment was cancelled or no response received from UPI app.",
            )
        }

        val map = mutableMapOf<String, String>()
        rawResponse.split("&").forEach { pair ->
            val idx = pair.indexOf("=")
            if (idx > 0 && idx < pair.length - 1) {
                map[pair.substring(0, idx).trim().lowercase()] = pair.substring(idx + 1).trim()
            } else if (!pair.contains("=") && pair.isNotBlank()) {
                map["status"] = pair.trim()
            }
        }

        val statusRaw = (map["status"] ?: intent.getStringExtra("Status").orEmpty()).uppercase()
        val txnId = map["txnid"].orEmpty()
        val txnRef = map["txnref"].orEmpty()
        val approvalRef = map["approvalrefno"].orEmpty()
        val responseCode = map["responsecode"].orEmpty()

        val parsedStatus = when {
            statusRaw == "SUCCESS" && (responseCode.isBlank() || responseCode == "00" || responseCode == "0") ->
                UpiTxStatus.SUCCESS
            statusRaw == "SUBMITTED" || statusRaw == "PENDING" ->
                UpiTxStatus.SUBMITTED_PENDING
            statusRaw.contains("CANCEL") ->
                UpiTxStatus.CANCELLED
            else ->
                UpiTxStatus.FAILURE
        }

        return UpiIntentResult(
            status = parsedStatus,
            txnId = txnId,
            txnRef = txnRef,
            approvalRefNo = approvalRef,
            responseCode = responseCode,
            rawMessage = when (parsedStatus) {
                UpiTxStatus.SUCCESS -> "Payment confirmed by UPI app."
                UpiTxStatus.SUBMITTED_PENDING -> "Payment submitted and pending bank confirmation."
                UpiTxStatus.CANCELLED -> "Payment cancelled."
                UpiTxStatus.FAILURE -> "Payment failed or declined by UPI app."
            },
        )
    }

    fun bestReferenceId(result: UpiIntentResult): String {
        return result.approvalRefNo.ifBlank {
            result.txnId.ifBlank {
                result.txnRef
            }
        }
    }
}
