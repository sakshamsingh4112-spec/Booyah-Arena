package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AppConfigEntity
import com.example.data.DepositRequestEntity
import com.example.data.PaymentStatus
import com.example.data.TransactionType
import com.example.data.UserEntity
import com.example.data.WalletTransactionEntity
import com.example.data.WithdrawalRequestEntity
import com.example.ui.DepositSuccessReceipt
import com.example.ui.components.CoinValueBadge
import com.example.ui.components.EsportsCard
import com.example.ui.components.StatusPill
import com.example.ui.components.paymentStatusColor
import com.example.ui.theme.BooyahFlame
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceHigh
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.FormatUtil
import com.example.util.RazorpayHelper
import com.example.util.UpiQrUtil
import com.example.util.UpiResponseParser
import com.example.util.UpiTxStatus

private val DEPOSIT_PRESETS = listOf(10, 20, 50, 100, 250, 500, 1000)

@Composable
fun WalletScreen(
    currentUser: UserEntity,
    appConfig: AppConfigEntity,
    transactions: List<WalletTransactionEntity>,
    deposits: List<DepositRequestEntity>,
    withdrawals: List<WithdrawalRequestEntity>,
    depositReceipt: DepositSuccessReceipt?,
    onDismissDepositReceipt: () -> Unit,
    onPayWithRazorpay: (amount: Int) -> Boolean,
    onInstantDepositConfirmed: (amount: Int, refId: String, onDone: (String) -> Unit) -> Unit,
    onSubmitDeposit: (amount: Int, utr: String, onDone: () -> Unit) -> Unit,
    onSubmitWithdrawal: (amount: Int, upiId: String, onDone: () -> Unit) -> Unit,
    onRedeemPromoCode: (code: String, onSuccess: () -> Unit) -> Unit,
    onMessage: (String) -> Unit,
) {
    var showDepositAmountSheet by remember { mutableStateOf(false) }
    var presetSeedAmount by remember { mutableIntStateOf(maxOf(100, appConfig.minDepositAmount)) }
    var activeQrAmount by remember { mutableStateOf<Int?>(null) }
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var historyTab by remember { mutableIntStateOf(0) } // 0 = All Tx, 1 = Deposits, 2 = Withdrawals
    val razorpayReady = remember(appConfig.gatewayEnabled, appConfig.gatewayProvider, appConfig.gatewayKeyId) {
        RazorpayHelper.isConfigured(appConfig)
    }
    val razorpayTestMode = remember(appConfig.gatewayEnabled, appConfig.gatewayProvider, appConfig.gatewayKeyId) {
        RazorpayHelper.isTestMode(appConfig)
    }
    val backendQrReady = remember(appConfig.gatewayEnabled, appConfig.gatewayBackendUrl) {
        RazorpayHelper.isBackendDynamicQrConfigured(appConfig)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Total Balance Hero Card
        item(key = "wallet_balance_card") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                BooyahFlame.copy(alpha = 0.24f),
                                CarbonSurfaceHigh,
                                CarbonSurface,
                            ),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(listOf(ChampionGold.copy(alpha = 0.65f), CarbonBorder)),
                        shape = RoundedCornerShape(20.dp),
                    )
                    .padding(20.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "TOTAL WALLET BALANCE",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.MonetizationOn,
                                    contentDescription = null,
                                    tint = ChampionGold,
                                    modifier = Modifier.size(30.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${FormatUtil.formatCoins(currentUser.totalBalance)} Coins",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = ChampionGold,
                                )
                            }
                            Text(
                                text = "1 Coin = ₹1 INR  •  Only Winning coins can be withdrawn",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = ChampionGold.copy(alpha = 0.35f),
                            modifier = Modifier.size(36.dp),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CoinValueBadge(
                            amount = currentUser.depositBalance,
                            label = "Deposit / Bonus",
                            accent = TacticalCyan,
                            modifier = Modifier.weight(1f),
                        )
                        CoinValueBadge(
                            amount = currentUser.winningBalance,
                            label = "Winning (Withdraw)",
                            accent = EmeraldWin,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                presetSeedAmount = maxOf(100, appConfig.minDepositAmount)
                                showDepositAmountSheet = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BooyahFlame,
                                contentColor = TextPrimary,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("wallet_deposit_button"),
                        ) {
                            Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("DEPOSIT", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { showWithdrawDialog = true },
                            border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("wallet_withdraw_button"),
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = EmeraldWin, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("WITHDRAW", style = MaterialTheme.typography.labelLarge, color = EmeraldWin)
                        }
                    }
                }
            }
        }

        // Quick Deposit Strip (Razorpay primary + UPI QR option)
        item(key = "quick_deposit") {
            EsportsCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = EmeraldWin, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "RAZORPAY INSTANT DEPOSIT",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                            )
                        }
                        StatusPill(
                            text = when {
                                backendQrReady -> "AUTO-QR LIVE"
                                !razorpayReady -> "KEY NEEDED"
                                razorpayTestMode -> "TEST MODE"
                                else -> "AUTO-CREDIT"
                            },
                            color = if (razorpayReady || backendQrReady) EmeraldWin else ChampionGold,
                        )
                    }
                    Text(
                        text = if (razorpayReady || backendQrReady) {
                            "UPI, GPay, PhonePe, Paytm, Cards & NetBanking • Exact ₹ paid = exact Coins added automatically"
                        } else {
                            "Admin can configure Gateway Key ID & Auto-QR after eKYC in Admin Panel → Settings, or players can use UPI QR below."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DEPOSIT_PRESETS) { amount ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        presetSeedAmount = amount
                                        showDepositAmountSheet = true
                                    }
                                    .testTag("quick_deposit_$amount"),
                                shape = RoundedCornerShape(10.dp),
                                color = CarbonSurfaceHigh,
                                border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.55f)),
                            ) {
                                Text(
                                    text = "₹$amount",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChampionGold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Gift / Promo Code Redemption Card
        item(key = "redeem_promo_card") {
            RedeemPromoCodeCard(
                onRedeem = { code, clear ->
                    onRedeemPromoCode(code) {
                        clear()
                        historyTab = 0
                    }
                },
            )
        }

        // History Tabs
        item(key = "history_tabs") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CarbonSurface,
                border = BorderStroke(1.dp, CarbonBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                ) {
                    HistoryTabButton("Activity", historyTab == 0, { historyTab = 0 }, Modifier.weight(1f))
                    HistoryTabButton("Deposits (${deposits.size})", historyTab == 1, { historyTab = 1 }, Modifier.weight(1f))
                    HistoryTabButton("Withdraw (${withdrawals.size})", historyTab == 2, { historyTab = 2 }, Modifier.weight(1f))
                }
            }
        }

        when (historyTab) {
            0 -> {
                if (transactions.isEmpty()) {
                    item(key = "empty_tx") {
                        EmptyHistoryCard("No wallet activity yet. Deposit coins or join a match to get started.")
                    }
                } else {
                    items(transactions, key = { "tx_${it.id}" }) { tx ->
                        TransactionRow(tx)
                    }
                }
            }
            1 -> {
                if (deposits.isEmpty()) {
                    item(key = "empty_dep") {
                        EmptyHistoryCard("No deposit requests yet. Tap Deposit to generate a fixed-amount UPI QR.")
                    }
                } else {
                    items(deposits, key = { "dep_${it.id}" }) { dep ->
                        DepositRequestRow(dep)
                    }
                }
            }
            2 -> {
                if (withdrawals.isEmpty()) {
                    item(key = "empty_wd") {
                        EmptyHistoryCard("No withdrawal requests yet. Win match coins to withdraw to your UPI.")
                    }
                } else {
                    items(withdrawals, key = { "wd_${it.id}" }) { wd ->
                        WithdrawalRequestRow(wd)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    // Step 1: Select deposit amount & choose Razorpay (primary) or UPI QR
    if (showDepositAmountSheet) {
        DepositAmountDialog(
            initialAmount = presetSeedAmount,
            minDeposit = appConfig.minDepositAmount,
            razorpayReady = razorpayReady,
            razorpayTestMode = razorpayTestMode,
            onDismiss = { showDepositAmountSheet = false },
            onPayWithRazorpay = { amount ->
                showDepositAmountSheet = false
                onPayWithRazorpay(amount)
            },
            onProceedToQr = { amount ->
                showDepositAmountSheet = false
                activeQrAmount = amount
            },
        )
    }

    // Step 2 (Backup): Fixed-Amount UPI QR + Instant UPI App Callback
    activeQrAmount?.let { amount ->
        UpiQrPaymentDialog(
            amount = amount,
            upiId = appConfig.depositUpiId,
            payeeName = appConfig.depositPayeeName,
            onDismiss = { activeQrAmount = null },
            onInstantSuccess = { refId ->
                onInstantDepositConfirmed(amount, refId) {
                    activeQrAmount = null
                    historyTab = 0
                }
            },
            onSubmitUtr = { utr ->
                onSubmitDeposit(amount, utr) {
                    activeQrAmount = null
                    historyTab = 1
                }
            },
            onMessage = onMessage,
        )
    }

    // Celebratory Instant Deposit Success Receipt (Razorpay & UPI Intent)
    depositReceipt?.let { receipt ->
        PaymentSuccessDialog(
            receipt = receipt,
            updatedBalance = currentUser.totalBalance,
            onDismiss = onDismissDepositReceipt,
        )
    }

    // Withdraw Dialog (Winning Balance ONLY)
    if (showWithdrawDialog) {
        WithdrawDialog(
            winningBalance = currentUser.winningBalance,
            minWithdraw = appConfig.minWithdrawalAmount,
            onDismiss = { showWithdrawDialog = false },
            onSubmit = { amount, upiId ->
                onSubmitWithdrawal(amount, upiId) {
                    showWithdrawDialog = false
                    historyTab = 2
                }
            },
        )
    }
}

@Composable
private fun RedeemPromoCodeCard(
    onRedeem: (code: String, onSuccess: () -> Unit) -> Unit,
) {
    var codeText by remember { mutableStateOf("") }
    EsportsCard(borderColor = BooyahFlame.copy(alpha = 0.55f)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "HAVE A GIFT / PROMO CODE?",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = codeText,
                    onValueChange = { codeText = it.filter { c -> c.isLetterOrDigit() }.uppercase().take(20) },
                    placeholder = { Text("Enter code e.g. BOOYAH10") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampionGold,
                        unfocusedBorderColor = CarbonBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = CarbonSurfaceHigh,
                        unfocusedContainerColor = CarbonSurfaceHigh,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wallet_promo_code_input"),
                )
                Button(
                    onClick = { onRedeem(codeText) { codeText = "" } },
                    enabled = codeText.length >= 3,
                    colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("wallet_redeem_promo_button"),
                ) {
                    Text("CLAIM", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold))
                }
            }
        }
    }
}

@Composable
private fun HistoryTabButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) BooyahFlame else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (selected) TextPrimary else TextSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptyHistoryCard(message: String) {
    EsportsCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(34.dp))
            Text(message, style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun TransactionRow(tx: WalletTransactionEntity) {
    val isPositive = tx.signedDelta >= 0
    val deltaColor = if (isPositive) EmeraldWin else CrimsonAlert
    val type = TransactionType.fromName(tx.type)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, CarbonBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(deltaColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPositive) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = deltaColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(type.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                Text(tx.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text(
                    "${tx.bucket}  •  ${FormatUtil.formatShortDate(tx.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary.copy(alpha = 0.7f),
                )
            }
            Text(
                text = if (isPositive) "+${tx.amount}" else "-${tx.amount}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = deltaColor,
            )
        }
    }
}

@Composable
private fun DepositRequestRow(req: DepositRequestEntity) {
    val status = PaymentStatus.fromName(req.status)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, CarbonBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Deposit ₹${req.amount} (${req.amount} Coins)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                val isRazorpay = req.upiIdUsed.equals("Razorpay", ignoreCase = true)
                val refLabel = if (isRazorpay) "Payment ID" else "UTR"
                Text("$refLabel: ${req.utrNumber}  •  Via: ${req.upiIdUsed}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text(FormatUtil.formatShortDate(req.createdAt), style = MaterialTheme.typography.labelSmall, color = TextSecondary.copy(alpha = 0.7f))
                if (req.adminNote.isNotBlank()) {
                    Text("Note: ${req.adminNote}", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                }
            }
            StatusPill(text = status.label, color = paymentStatusColor(status))
        }
    }
}

@Composable
private fun WithdrawalRequestRow(req: WithdrawalRequestEntity) {
    val status = PaymentStatus.fromName(req.status)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, CarbonBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Withdraw ₹${req.amount} (${req.amount} Coins)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                Text("To UPI: ${req.userUpiId}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text(FormatUtil.formatShortDate(req.createdAt), style = MaterialTheme.typography.labelSmall, color = TextSecondary.copy(alpha = 0.7f))
                if (req.adminNote.isNotBlank()) {
                    Text("Note: ${req.adminNote}", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                }
            }
            StatusPill(text = status.label, color = paymentStatusColor(status))
        }
    }
}

@Composable
private fun DepositAmountDialog(
    initialAmount: Int,
    minDeposit: Int,
    razorpayReady: Boolean,
    razorpayTestMode: Boolean,
    onDismiss: () -> Unit,
    onPayWithRazorpay: (Int) -> Unit,
    onProceedToQr: (Int) -> Unit,
) {
    var amountText by remember(initialAmount) { mutableStateOf(maxOf(initialAmount, minDeposit).toString()) }
    val parsedAmount = amountText.toIntOrNull() ?: 0

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CarbonSurface,
            border = BorderStroke(1.dp, CarbonBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Add Coins to Wallet", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }
                Text(
                    "1 ₹ = 1 Coin. Whatever amount you pay is automatically added as Coins right after payment succeeds.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DEPOSIT_PRESETS) { preset ->
                        val selected = parsedAmount == preset
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { amountText = preset.toString() },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) BooyahFlame else CarbonSurfaceHigh,
                            border = BorderStroke(1.dp, if (selected) BooyahFlame else CarbonBorder),
                        ) {
                            Text(
                                text = "₹$preset",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit).take(6) },
                    label = { Text("Enter Amount (Min ₹$minDeposit)") },
                    prefix = { Text("₹ ", color = ChampionGold) },
                    supportingText = {
                        Text(
                            text = if (parsedAmount >= minDeposit) "You will receive $parsedAmount Coins instantly" else "Minimum deposit ₹$minDeposit",
                            color = if (parsedAmount >= minDeposit) EmeraldWin else TextSecondary,
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BooyahFlame,
                        unfocusedBorderColor = CarbonBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = CarbonSurfaceHigh,
                        unfocusedContainerColor = CarbonSurfaceHigh,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deposit_amount_input"),
                )

                if (!razorpayReady) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ChampionGold.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = "After eKYC, add your publishable Razorpay Key ID in Admin Panel → Settings (or RAZORPAY_KEY_ID in AI Studio Secrets) to enable instant Razorpay Checkout.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampionGold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                        )
                    }
                } else if (razorpayTestMode) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TacticalCyan.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            text = "Razorpay Test Mode active — test payments will auto-credit coins safely without charging real money.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalCyan,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                        )
                    }
                }

                // Primary: Razorpay Checkout (Auto-Credit)
                Button(
                    onClick = { onPayWithRazorpay(parsedAmount) },
                    enabled = parsedAmount >= minDeposit && razorpayReady,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldWin,
                        contentColor = ObsidianBg,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("pay_with_razorpay_button"),
                ) {
                    Icon(Icons.Rounded.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("PAY ₹$parsedAmount WITH RAZORPAY", style = MaterialTheme.typography.labelLarge)
                }

                HorizontalDivider(color = CarbonBorder)

                // Secondary: Direct UPI QR
                OutlinedButton(
                    onClick = { onProceedToQr(parsedAmount) },
                    enabled = parsedAmount >= minDeposit,
                    border = BorderStroke(1.dp, BooyahFlame.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("proceed_to_qr_button"),
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = BooyahFlame, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("OR PAY ₹$parsedAmount VIA UPI QR", style = MaterialTheme.typography.labelLarge, color = BooyahFlame)
                }
            }
        }
    }
}

@Composable
private fun UpiQrPaymentDialog(
    amount: Int,
    upiId: String,
    payeeName: String,
    onDismiss: () -> Unit,
    onInstantSuccess: (referenceId: String) -> Unit,
    onSubmitUtr: (String) -> Unit,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var utrText by remember { mutableStateOf("") }
    var paymentStatusBanner by remember { mutableStateOf<Pair<String, Boolean>?>(null) } // message to isError
    var showCrossDeviceUtr by remember { mutableStateOf(false) }

    val upiUri = remember(upiId, payeeName, amount) {
        UpiQrUtil.buildUpiPayUri(upiId = upiId, payeeName = payeeName, amountInr = amount)
    }
    val qrBitmap = remember(upiUri) {
        UpiQrUtil.generateQrBitmap(content = upiUri, sizePx = 680)
    }

    val upiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { activityResult ->
        val parsed = UpiResponseParser.parse(activityResult.data)
        when (parsed.status) {
            UpiTxStatus.SUCCESS -> {
                val refId = UpiResponseParser.bestReferenceId(parsed)
                onInstantSuccess(refId)
            }
            UpiTxStatus.SUBMITTED_PENDING -> {
                paymentStatusBanner = Pair(
                    "Payment is pending bank confirmation. If money was deducted, enter your UTR below.",
                    false,
                )
                showCrossDeviceUtr = true
            }
            UpiTxStatus.CANCELLED -> {
                paymentStatusBanner = Pair(parsed.rawMessage, true)
            }
            UpiTxStatus.FAILURE -> {
                paymentStatusBanner = Pair(parsed.rawMessage, true)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = CarbonSurface,
            border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("SCAN & PAY ₹$amount", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("Instant auto-credit via UPI app • Fixed ₹$amount.00", style = MaterialTheme.typography.bodySmall, color = EmeraldWin)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                // Crisp White QR Card for fixed-amount scanning
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(2.dp, ChampionGold),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = stringResource(R.string.cd_upi_qr),
                                modifier = Modifier.size(210.dp),
                            )
                        } else {
                            Box(
                                modifier = Modifier.size(210.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("QR unavailable", color = Color.Black)
                            }
                        }
                        Text(
                            text = "₹$amount.00",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFF0A0B10),
                        )
                        Text(
                            text = payeeName,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF424242),
                        )
                    }
                }

                // UPI ID display & copy
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarbonSurfaceHigh,
                    border = BorderStroke(1.dp, CarbonBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("PAY TO UPI ID", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(upiId, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TacticalCyan)
                        }
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("UPI ID", upiId))
                                onMessage("UPI ID copied: $upiId")
                            },
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.cd_copy), tint = TacticalCyan)
                        }
                    }
                }

                paymentStatusBanner?.let { (msg, isError) ->
                    val bannerColor = if (isError) CrimsonAlert else ChampionGold
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = bannerColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = bannerColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                        )
                    }
                }

                // Primary Instant UPI App Launch (reads real UPI app SUCCESS callback -> zero admin approval!)
                Button(
                    onClick = {
                        paymentStatusBanner = null
                        try {
                            val payIntent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri))
                            val chooser = Intent.createChooser(payIntent, "Pay ₹$amount via UPI")
                            upiLauncher.launch(chooser)
                        } catch (_: ActivityNotFoundException) {
                            paymentStatusBanner = Pair(
                                "No UPI app found on this device. Scan the QR from another phone to pay.",
                                true,
                            )
                            showCrossDeviceUtr = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldWin,
                        contentColor = ObsidianBg,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("open_upi_app_button"),
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("PAY ₹$amount VIA UPI APP (INSTANT)", style = MaterialTheme.typography.labelLarge)
                }

                Text(
                    text = "Paying with the button above auto-credits coins the moment your UPI app confirms Success — no admin approval required.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )

                HorizontalDivider(color = CarbonBorder)

                TextButton(onClick = { showCrossDeviceUtr = !showCrossDeviceUtr }) {
                    Text(
                        text = if (showCrossDeviceUtr) "Hide cross-device UTR option" else "Scanned QR from another phone? Enter UTR",
                        color = TacticalCyan,
                    )
                }

                if (showCrossDeviceUtr) {
                    Text(
                        text = "Payments scanned on another phone cannot send an automatic callback to this device, so submit your 12-digit UTR below for verification.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                    )

                    OutlinedTextField(
                        value = utrText,
                        onValueChange = { utrText = it.filter { c -> c.isLetterOrDigit() }.take(24) },
                        label = { Text("UTR / Reference Number") },
                        placeholder = { Text("e.g. 436412345678") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TacticalCyan,
                            unfocusedBorderColor = CarbonBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = CarbonSurfaceHigh,
                            unfocusedContainerColor = CarbonSurfaceHigh,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deposit_utr_input"),
                    )

                    Button(
                        onClick = { onSubmitUtr(utrText) },
                        enabled = utrText.length >= 8,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TacticalCyan,
                            contentColor = ObsidianBg,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_deposit_utr_button"),
                    ) {
                        Text("SUBMIT UTR FOR VERIFICATION", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentSuccessDialog(
    receipt: DepositSuccessReceipt,
    updatedBalance: Int,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CarbonSurface,
            border = BorderStroke(1.5.dp, EmeraldWin.copy(alpha = 0.7f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(36.dp))
                        .background(EmeraldWin.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Payment Successful",
                        tint = EmeraldWin,
                        modifier = Modifier.size(46.dp),
                    )
                }
                Text(
                    text = "PAYMENT SUCCESSFUL!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = EmeraldWin,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "+${FormatUtil.formatCoins(receipt.amount)} Coins added instantly",
                    style = MaterialTheme.typography.titleLarge,
                    color = ChampionGold,
                    textAlign = TextAlign.Center,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarbonSurfaceHigh,
                    border = BorderStroke(1.dp, CarbonBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Paid Via", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(receipt.paidVia, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = TacticalCyan)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            val idLabel = if (receipt.paidVia.equals("Razorpay", ignoreCase = true)) "Payment ID" else "Ref / Txn ID"
                            Text(idLabel, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(receipt.referenceId, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("New Balance", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("${FormatUtil.formatCoins(updatedBalance)} Coins", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = ChampionGold)
                        }
                    }
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("deposit_success_done_button"),
                ) {
                    Text("DONE", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun WithdrawDialog(
    winningBalance: Int,
    minWithdraw: Int,
    onDismiss: () -> Unit,
    onSubmit: (amount: Int, upiId: String) -> Unit,
) {
    var amountText by remember { mutableStateOf("") }
    var upiText by remember { mutableStateOf("") }
    val parsedAmount = amountText.toIntOrNull() ?: 0
    val validAmount = parsedAmount in minWithdraw..winningBalance

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CarbonSurface,
            border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.45f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Withdraw Winnings", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldWin.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.4f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                    ) {
                        Text("WITHDRAWABLE WINNING COINS", style = MaterialTheme.typography.labelSmall, color = EmeraldWin)
                        Text(
                            text = "${FormatUtil.formatCoins(winningBalance)} Coins (= ₹$winningBalance)",
                            style = MaterialTheme.typography.titleLarge,
                            color = EmeraldWin,
                        )
                        Text(
                            text = "Note: Deposit & bonus coins cannot be withdrawn. Only coins earned from match winnings qualify.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit).take(6) },
                    label = { Text("Amount (Min ₹$minWithdraw, Max ₹$winningBalance)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldWin,
                        unfocusedBorderColor = CarbonBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = CarbonSurfaceHigh,
                        unfocusedContainerColor = CarbonSurfaceHigh,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdraw_amount_input"),
                )

                OutlinedTextField(
                    value = upiText,
                    onValueChange = { upiText = it },
                    label = { Text("Your UPI ID") },
                    placeholder = { Text("yourname@upi") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldWin,
                        unfocusedBorderColor = CarbonBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = CarbonSurfaceHigh,
                        unfocusedContainerColor = CarbonSurfaceHigh,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdraw_upi_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = TextSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onSubmit(parsedAmount, upiText) },
                        enabled = validAmount && upiText.contains("@"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldWin,
                            contentColor = ObsidianBg,
                        ),
                        modifier = Modifier.testTag("confirm_withdraw_button"),
                    ) {
                        Text("REQUEST WITHDRAWAL")
                    }
                }
            }
        }
    }
}
