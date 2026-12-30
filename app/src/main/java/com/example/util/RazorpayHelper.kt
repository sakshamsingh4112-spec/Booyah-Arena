package com.example.util

import android.app.Activity
import com.example.BuildConfig
import com.example.data.AppConfigEntity
import com.example.data.PaymentGatewayProvider
import com.example.data.UserEntity
import com.razorpay.Checkout
import org.json.JSONObject

object RazorpayHelper {

    private const val PLACEHOLDER_KEY = "YOUR_RAZORPAY_KEY_ID"

    private fun isValidPublicKey(raw: String): Boolean {
        val key = raw.trim()
        return key.isNotBlank() &&
            !key.equals(PLACEHOLDER_KEY, ignoreCase = true) &&
            (key.startsWith("rzp_test_") || key.startsWith("rzp_live_"))
    }

    /**
     * Resolves the publishable Razorpay Key ID:
     * 1) Admin-configured public Key ID saved after eKYC (when enabled)
     * 2) BuildConfig.RAZORPAY_KEY_ID injected from AI Studio Secrets
     */
    fun resolveKeyId(appConfig: AppConfigEntity? = null): String {
        val adminKey = appConfig?.takeIf {
            it.gatewayEnabled &&
                PaymentGatewayProvider.fromName(it.gatewayProvider) == PaymentGatewayProvider.RAZORPAY
        }?.gatewayKeyId?.trim().orEmpty()
        if (isValidPublicKey(adminKey)) return adminKey

        val buildKey = BuildConfig.RAZORPAY_KEY_ID.trim()
        if (isValidPublicKey(buildKey)) return buildKey

        return ""
    }

    fun isConfigured(appConfig: AppConfigEntity? = null): Boolean =
        resolveKeyId(appConfig).isNotBlank()

    fun isTestMode(appConfig: AppConfigEntity? = null): Boolean =
        resolveKeyId(appConfig).startsWith("rzp_test_")

    fun isBackendDynamicQrConfigured(appConfig: AppConfigEntity): Boolean =
        appConfig.gatewayEnabled && appConfig.gatewayBackendUrl.trim().startsWith("https://")

    fun openCheckout(
        activity: Activity,
        user: UserEntity,
        amountInr: Int,
        appConfig: AppConfigEntity? = null,
    ): Result<Unit> {
        val key = resolveKeyId(appConfig)
        if (key.isBlank()) {
            return Result.failure(
                IllegalStateException(
                    "Razorpay Key ID is not configured yet. After eKYC, add your public Key ID in Admin Panel → Settings (or RAZORPAY_KEY_ID in Secrets).",
                ),
            )
        }
        if (amountInr <= 0) {
            return Result.failure(IllegalArgumentException("Enter a valid deposit amount."))
        }
        return runCatching {
            val amountInPaise = amountInr.toLong() * 100L
            val checkout = Checkout()
            checkout.setKeyID(key)

            val options = JSONObject().apply {
                put("name", "Booyah Arena")
                put("description", "Add $amountInr Coins to Wallet")
                put("currency", "INR")
                put("amount", amountInPaise)
                put("theme", JSONObject().put("color", "#9E38FF"))
                put(
                    "retry",
                    JSONObject().apply {
                        put("enabled", true)
                        put("max_count", 3)
                    },
                )
                put(
                    "prefill",
                    JSONObject().apply {
                        if (user.name.isNotBlank()) put("name", user.name)
                        if (user.email.isNotBlank()) put("email", user.email)
                        val digits = user.phone.filter { it.isDigit() }
                        if (digits.length >= 10) {
                            put("contact", digits.takeLast(10))
                        }
                    },
                )
                put(
                    "notes",
                    JSONObject().apply {
                        put("user_id", user.id.toString())
                        put("free_fire_uid", user.freeFireUid)
                        put("coins_to_credit", amountInr.toString())
                    },
                )
            }

            checkout.open(activity, options)
        }
    }

    fun parseErrorMessage(code: Int, rawResponse: String?): String {
        if (code == Checkout.PAYMENT_CANCELED) {
            return "Payment cancelled. No coins were deducted or added."
        }
        if (!rawResponse.isNullOrBlank()) {
            try {
                val root = JSONObject(rawResponse)
                val err = root.optJSONObject("error")
                val desc = err?.optString("description")?.takeIf { it.isNotBlank() }
                    ?: err?.optString("reason")?.takeIf { it.isNotBlank() }
                if (desc != null) return desc
            } catch (_: Exception) {
                // Non-JSON message returned by SDK
            }
            if (rawResponse.length <= 160 && !rawResponse.trimStart().startsWith("{")) {
                return rawResponse.trim()
            }
        }
        return "Razorpay payment failed (code $code). Please try again."
    }
}
