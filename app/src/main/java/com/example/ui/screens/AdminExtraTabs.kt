package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Upload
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AnnouncementEntity
import com.example.data.AnnouncementPriority
import com.example.data.AppConfigEntity
import com.example.data.AppNotificationEntity
import com.example.data.BannerPreset
import com.example.data.DEFAULT_SUPPORT_WHATSAPP
import com.example.data.MatchParticipantEntity
import com.example.data.NotificationTarget
import com.example.data.PaymentGatewayProvider
import com.example.data.TournamentMatchEntity
import com.example.ui.components.CoinValueBadge
import com.example.ui.components.DashboardBannerImage
import com.example.ui.components.EsportsCard
import com.example.ui.components.StatusPill
import com.example.ui.components.announcementPriorityColor
import com.example.ui.theme.BooyahFlame
import com.example.ui.theme.BooyahFlameBright
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceHigh
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.NeonBorderGlow
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.BannerStorageUtil
import com.example.util.FormatUtil
import com.example.util.RazorpayHelper
import com.example.util.WhatsAppUtil

@Composable
private fun settingsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = TacticalCyan,
    unfocusedBorderColor = CarbonBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = TacticalCyan,
    unfocusedLabelColor = TextSecondary,
    focusedContainerColor = CarbonSurfaceHigh,
    unfocusedContainerColor = CarbonSurfaceHigh,
)

fun LazyListScope.adminSettingsSection(
    appConfig: AppConfigEntity,
    totalUsers: Int,
    totalMatches: Int,
    appDownloadUrl: String = "",
    onSaveAppDownloadUrl: (String) -> Unit = {},
    onSaveSettings: (
        upiId: String,
        payeeName: String,
        bannerPreset: BannerPreset,
        customBannerPath: String,
        bannerHeadline: String,
        bannerEnabled: Boolean,
        referralRewardCoins: Int,
        minDepositAmount: Int,
        minWithdrawalAmount: Int,
        supportContact: String,
        maintenanceMode: Boolean,
        gatewayProvider: PaymentGatewayProvider,
        gatewayEnabled: Boolean,
        gatewayKeyId: String,
        gatewayBackendUrl: String,
    ) -> Unit,
    onMessage: (String) -> Unit,
) {
    item(key = "admin_settings_form") {
        AdminSettingsCard(
            appConfig = appConfig,
            totalUsers = totalUsers,
            totalMatches = totalMatches,
            appDownloadUrl = appDownloadUrl,
            onSaveAppDownloadUrl = onSaveAppDownloadUrl,
            onSaveSettings = onSaveSettings,
            onMessage = onMessage,
        )
    }
}

@Composable
private fun AdminSettingsCard(
    appConfig: AppConfigEntity,
    totalUsers: Int,
    totalMatches: Int,
    appDownloadUrl: String = "",
    onSaveAppDownloadUrl: (String) -> Unit = {},
    onSaveSettings: (
        upiId: String,
        payeeName: String,
        bannerPreset: BannerPreset,
        customBannerPath: String,
        bannerHeadline: String,
        bannerEnabled: Boolean,
        referralRewardCoins: Int,
        minDepositAmount: Int,
        minWithdrawalAmount: Int,
        supportContact: String,
        maintenanceMode: Boolean,
        gatewayProvider: PaymentGatewayProvider,
        gatewayEnabled: Boolean,
        gatewayKeyId: String,
        gatewayBackendUrl: String,
    ) -> Unit,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var downloadLinkInput by remember(appDownloadUrl) { mutableStateOf(appDownloadUrl) }
    var upiInput by remember(appConfig.depositUpiId) { mutableStateOf(appConfig.depositUpiId) }
    var payeeInput by remember(appConfig.depositPayeeName) { mutableStateOf(appConfig.depositPayeeName) }
    var bannerPreset by remember(appConfig.bannerPreset) { mutableStateOf(BannerPreset.fromName(appConfig.bannerPreset)) }
    var customBannerPath by remember(appConfig.customBannerPath) { mutableStateOf(appConfig.customBannerPath) }
    var bannerHeadline by remember(appConfig.bannerHeadline) { mutableStateOf(appConfig.bannerHeadline) }
    var bannerEnabled by remember(appConfig.bannerEnabled) { mutableStateOf(appConfig.bannerEnabled) }
    var referralCoinsText by remember(appConfig.referralRewardCoins) { mutableStateOf(appConfig.referralRewardCoins.toString()) }
    var minDepositText by remember(appConfig.minDepositAmount) { mutableStateOf(appConfig.minDepositAmount.toString()) }
    var minWithdrawText by remember(appConfig.minWithdrawalAmount) { mutableStateOf(appConfig.minWithdrawalAmount.toString()) }
    var supportContact by remember(appConfig.supportContact) {
        mutableStateOf(appConfig.supportContact.ifBlank { DEFAULT_SUPPORT_WHATSAPP })
    }
    var maintenanceMode by remember(appConfig.maintenanceMode) { mutableStateOf(appConfig.maintenanceMode) }
    var gatewayProvider by remember(appConfig.gatewayProvider) { mutableStateOf(PaymentGatewayProvider.fromName(appConfig.gatewayProvider)) }
    var gatewayEnabled by remember(appConfig.gatewayEnabled) { mutableStateOf(appConfig.gatewayEnabled) }
    var gatewayKeyId by remember(appConfig.gatewayKeyId) { mutableStateOf(appConfig.gatewayKeyId) }
    var gatewayBackendUrl by remember(appConfig.gatewayBackendUrl) { mutableStateOf(appConfig.gatewayBackendUrl) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            BannerStorageUtil.copyPickedBannerToInternalStorage(context, uri)
                .onSuccess { savedPath ->
                    customBannerPath = savedPath
                    bannerPreset = BannerPreset.CUSTOM
                    onMessage("Banner image selected! Tap SAVE ALL SETTINGS to publish.")
                }
                .onFailure { err ->
                    onMessage(err.message ?: "Could not load selected banner.")
                }
        }
    }

    val previewConfig = appConfig.copy(
        bannerPreset = bannerPreset.name,
        customBannerPath = customBannerPath,
        bannerHeadline = bannerHeadline,
        bannerEnabled = bannerEnabled,
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Overview Row
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CoinValueBadge(totalUsers, "Total Users", TacticalCyan, Modifier.weight(1f))
            CoinValueBadge(totalMatches, "Total Matches", BooyahFlame, Modifier.weight(1f))
        }

        // Dashboard Banner Customization Card
        EsportsCard(borderColor = BooyahFlame.copy(alpha = 0.5f)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = BooyahFlame, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("MAIN DASHBOARD BANNER", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                    }
                    Switch(
                        checked = bannerEnabled,
                        onCheckedChange = { bannerEnabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = BooyahFlame),
                    )
                }

                // Live preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7.5f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, CarbonBorder, RoundedCornerShape(14.dp)),
                ) {
                    DashboardBannerImage(appConfig = previewConfig, modifier = Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(ObsidianBg.copy(alpha = 0.85f), Color.Transparent))),
                    )
                    Text(
                        text = bannerHeadline.ifBlank { "DROP IN. FRAG.\nCLAIM BOOYAH." },
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(14.dp),
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BannerPreset.entries) { preset ->
                        val active = preset == bannerPreset
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { bannerPreset = preset },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) BooyahFlame else CarbonSurfaceHigh,
                            border = BorderStroke(1.dp, if (active) BooyahFlame else CarbonBorder),
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_pick_banner_button"),
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("UPLOAD CUSTOM BANNER FROM GALLERY", style = MaterialTheme.typography.labelMedium, color = ChampionGold)
                }

                OutlinedTextField(
                    value = bannerHeadline,
                    onValueChange = { bannerHeadline = it },
                    label = { Text("Banner Headline Text") },
                    colors = settingsFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Deposit UPI Settings Card
        EsportsCard(borderColor = TacticalCyan.copy(alpha = 0.5f)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("DEPOSIT UPI SETTINGS", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                }
                Text(
                    "Changes apply immediately to the fixed-amount QR code on the Deposit screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                OutlinedTextField(
                    value = upiInput,
                    onValueChange = { upiInput = it },
                    label = { Text("Deposit UPI ID") },
                    placeholder = { Text("saksham4112@fam") },
                    singleLine = true,
                    colors = settingsFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_upi_id_input"),
                )
                OutlinedTextField(
                    value = payeeInput,
                    onValueChange = { payeeInput = it },
                    label = { Text("Payee Display Name") },
                    singleLine = true,
                    colors = settingsFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Payment Gateway & Auto-QR Setup Card (Configure after eKYC)
        val previewGatewayConfig = appConfig.copy(
            gatewayProvider = gatewayProvider.name,
            gatewayEnabled = gatewayEnabled,
            gatewayKeyId = gatewayKeyId,
            gatewayBackendUrl = gatewayBackendUrl,
        )
        val gatewayStatusText = when {
            !gatewayEnabled -> "PENDING eKYC"
            RazorpayHelper.isBackendDynamicQrConfigured(previewGatewayConfig) -> "BACKEND READY"
            gatewayProvider == PaymentGatewayProvider.RAZORPAY && RazorpayHelper.isConfigured(previewGatewayConfig) ->
                if (RazorpayHelper.isTestMode(previewGatewayConfig)) "TEST MODE" else "LIVE KEY SET"
            else -> "SETUP INCOMPLETE"
        }
        val gatewayStatusColor = when (gatewayStatusText) {
            "BACKEND READY", "LIVE KEY SET" -> EmeraldWin
            "TEST MODE" -> TacticalCyan
            else -> ChampionGold
        }

        EsportsCard(borderColor = NeonBorderGlow.copy(alpha = 0.7f)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = BooyahFlameBright, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "PAYMENT GATEWAY & AUTO-QR",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                    }
                    StatusPill(text = gatewayStatusText, color = gatewayStatusColor)
                }

                Text(
                    text = "Complete your merchant eKYC later, then paste your publishable Key ID and HTTPS backend URL here to turn on automatic coin credit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (gatewayEnabled) EmeraldWin.copy(alpha = 0.12f) else CarbonSurfaceHigh,
                    border = BorderStroke(1.dp, if (gatewayEnabled) EmeraldWin.copy(alpha = 0.55f) else CarbonBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Auto-Credit Gateway", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                            Text("Uses this gateway on the Wallet Deposit screen.", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(
                            checked = gatewayEnabled,
                            onCheckedChange = { gatewayEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = EmeraldWin),
                            modifier = Modifier.testTag("admin_gateway_enable_switch"),
                        )
                    }
                }

                Text("SELECT GATEWAY PROVIDER", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PaymentGatewayProvider.entries) { provider ->
                        val active = provider == gatewayProvider
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { gatewayProvider = provider }
                                .testTag("admin_gateway_provider_${provider.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) BooyahFlame else CarbonSurfaceHigh,
                            border = BorderStroke(1.dp, if (active) BooyahFlameBright else CarbonBorder),
                        ) {
                            Text(
                                text = provider.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (active) TextPrimary else TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = gatewayKeyId,
                    onValueChange = { gatewayKeyId = it },
                    label = { Text("${gatewayProvider.label} Public Key ID / Merchant ID") },
                    placeholder = {
                        Text(
                            if (gatewayProvider == PaymentGatewayProvider.RAZORPAY) "rzp_live_... or rzp_test_..." else "Your publishable Merchant / App ID",
                        )
                    },
                    singleLine = true,
                    colors = settingsFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_gateway_key_input"),
                )

                OutlinedTextField(
                    value = gatewayBackendUrl,
                    onValueChange = { gatewayBackendUrl = it },
                    label = { Text("Dynamic QR Backend URL (HTTPS, optional)") },
                    placeholder = { Text("https://api.yourserver.com") },
                    singleLine = true,
                    colors = settingsFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_gateway_backend_url_input"),
                )

                // Security Reminder Box
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ChampionGold.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "eKYC SETUP CHECKLIST (KEEP SECRET KEY ON SERVER)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChampionGold,
                        )
                        Text(
                            text = "1. Complete KYC on ${gatewayProvider.label} to unlock Dynamic QR & Checkout.\n" +
                                "2. Never paste your Secret Key in this app — keep it strictly on your HTTPS backend server.\n" +
                                "3. Save your public Key ID above (activates Razorpay Checkout immediately) and add your HTTPS backend URL when ready for cross-device Dynamic QR webhooks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
        }

        // App Economy & Controls Card
        EsportsCard(borderColor = CarbonBorder) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("APP ECONOMY & CONTROLS", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = referralCoinsText,
                        onValueChange = { referralCoinsText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Referral Coin") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = settingsFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = minDepositText,
                        onValueChange = { minDepositText = it.filter(Char::isDigit).take(5) },
                        label = { Text("Min Deposit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = settingsFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = minWithdrawText,
                        onValueChange = { minWithdrawText = it.filter(Char::isDigit).take(5) },
                        label = { Text("Min Withdraw") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = settingsFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    )
                }

                OutlinedTextField(
                    value = supportContact,
                    onValueChange = { supportContact = it.take(30) },
                    label = { Text("Support WhatsApp Number") },
                    placeholder = { Text("7054435177") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = settingsFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_support_whatsapp_input"),
                )
                OutlinedButton(
                    onClick = {
                        WhatsAppUtil.openWhatsAppChat(
                            context = context,
                            rawNumber = supportContact,
                            fallbackNumber = DEFAULT_SUPPORT_WHATSAPP,
                            message = "Test message from Booyah Arena Admin Panel",
                            onError = onMessage,
                        )
                    },
                    border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_test_whatsapp_button"),
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, tint = EmeraldWin, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("TEST WHATSAPP SUPPORT REDIRECT", style = MaterialTheme.typography.labelMedium, color = EmeraldWin)
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarbonSurfaceHigh,
                    border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "APP DOWNLOAD / UPDATE APK LINK",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TacticalCyan,
                        )
                        Text(
                            text = "Paste your hosted APK link (Google Drive / MediaFire / GitHub). All players immediately see a Download Updated App button in Profile & Share.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        OutlinedTextField(
                            value = downloadLinkInput,
                            onValueChange = { downloadLinkInput = it.take(500) },
                            label = { Text("APK Download URL (https://...)") },
                            singleLine = true,
                            colors = settingsFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_app_download_url_input"),
                        )
                        Button(
                            onClick = { onSaveAppDownloadUrl(downloadLinkInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_save_download_url_button"),
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PUBLISH APP DOWNLOAD LINK", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (maintenanceMode) CrimsonAlert.copy(alpha = 0.14f) else CarbonSurfaceHigh,
                    border = BorderStroke(1.dp, if (maintenanceMode) CrimsonAlert.copy(alpha = 0.6f) else CarbonBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Maintenance Mode", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                            Text("Shows maintenance banner on player dashboard.", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(
                            checked = maintenanceMode,
                            onCheckedChange = { maintenanceMode = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = CrimsonAlert),
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                onSaveSettings(
                    upiInput,
                    payeeInput,
                    bannerPreset,
                    customBannerPath,
                    bannerHeadline,
                    bannerEnabled,
                    referralCoinsText.toIntOrNull() ?: 1,
                    minDepositText.toIntOrNull() ?: 10,
                    minWithdrawText.toIntOrNull() ?: 10,
                    supportContact,
                    maintenanceMode,
                    gatewayProvider,
                    gatewayEnabled,
                    gatewayKeyId,
                    gatewayBackendUrl,
                )
            },
            colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("admin_save_all_settings_button"),
        ) {
            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("SAVE ALL SETTINGS", style = MaterialTheme.typography.labelLarge)
        }
    }
}

fun LazyListScope.adminAnnouncementsSection(
    announcements: List<AnnouncementEntity>,
    onCreate: (title: String, message: String, priority: AnnouncementPriority, onDone: () -> Unit) -> Unit,
    onToggle: (AnnouncementEntity) -> Unit,
    onDelete: (Long) -> Unit,
) {
    item(key = "ann_composer") {
        var title by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        var priority by remember { mutableStateOf(AnnouncementPriority.IMPORTANT) }

        EsportsCard(borderColor = BooyahFlame.copy(alpha = 0.5f)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Campaign, contentDescription = null, tint = BooyahFlame, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("POST DASHBOARD ANNOUNCEMENT", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                }
                Text(
                    "Active announcements appear immediately on the main player dashboard.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AnnouncementPriority.entries) { p ->
                        val active = p == priority
                        val color = announcementPriorityColor(p)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { priority = p },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) color else CarbonSurfaceHigh,
                            border = BorderStroke(1.dp, if (active) color else CarbonBorder),
                        ) {
                            Text(
                                text = p.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) ObsidianBg else color,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Announcement Title") },
                    singleLine = true,
                    colors = settingsFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_ann_title_input"),
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Announcement Message") },
                    minLines = 2,
                    colors = settingsFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_ann_message_input"),
                )
                Button(
                    onClick = {
                        onCreate(title, message, priority) {
                            title = ""
                            message = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BooyahFlame, contentColor = TextPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_post_ann_button"),
                ) {
                    Text("PUBLISH ANNOUNCEMENT", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    item(key = "ann_list_header") {
        Text("ALL ANNOUNCEMENTS (${announcements.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
    }

    if (announcements.isEmpty()) {
        item(key = "ann_empty") {
            Text("No announcements posted yet.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    } else {
        items(announcements, key = { "admin_ann_${it.id}" }) { ann ->
            val p = AnnouncementPriority.fromName(ann.priority)
            val color = announcementPriorityColor(p)
            EsportsCard(borderColor = if (ann.isActive) color.copy(alpha = 0.5f) else CarbonBorder) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(text = p.label, color = color)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = ann.isActive,
                                onCheckedChange = { onToggle(ann) },
                                colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = EmeraldWin),
                            )
                            IconButton(onClick = { onDelete(ann.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete announcement", tint = CrimsonAlert)
                            }
                        }
                    }
                    Text(ann.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                    Text(ann.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text(
                        text = if (ann.isActive) "VISIBLE ON DASHBOARD" else "HIDDEN",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ann.isActive) EmeraldWin else TextSecondary,
                    )
                }
            }
        }
    }
}

fun LazyListScope.adminNotificationsSection(
    matches: List<TournamentMatchEntity>,
    participantsByMatch: Map<Long, List<MatchParticipantEntity>>,
    sentNotifications: List<AppNotificationEntity>,
    onSend: (
        title: String,
        message: String,
        target: NotificationTarget,
        targetMatch: TournamentMatchEntity?,
        roomId: String,
        roomPassword: String,
        onDone: () -> Unit,
    ) -> Unit,
    onDelete: (Long) -> Unit,
) {
    item(key = "notif_composer") {
        var target by remember { mutableStateOf(NotificationTarget.ALL_USERS) }
        var selectedMatch by remember(matches) { mutableStateOf(matches.firstOrNull()) }
        var title by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        var roomId by remember { mutableStateOf("") }
        var roomPassword by remember { mutableStateOf("") }

        EsportsCard(borderColor = TacticalCyan.copy(alpha = 0.5f)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("SEND MOBILE NOTIFICATION", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                }
                Text(
                    text = "Delivers as a real mobile notification on players' phone status bar (and saves in their bell inbox).",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )

                // 2 Target Options: All Users OR Match Registered Players
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NotificationTarget.entries.forEach { t ->
                        val active = t == target
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { target = t },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) (if (t == NotificationTarget.ALL_USERS) BooyahFlame else EmeraldWin) else CarbonSurfaceHigh,
                            border = BorderStroke(1.dp, if (active) Color.Transparent else CarbonBorder),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (t == NotificationTarget.ALL_USERS) "ALL USERS" else "MATCH PLAYERS",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (active && t == NotificationTarget.MATCH_PLAYERS) ObsidianBg else TextPrimary,
                                )
                            }
                        }
                    }
                }

                if (target == NotificationTarget.MATCH_PLAYERS) {
                    if (matches.isEmpty()) {
                        Text(
                            text = "No matches created yet. Schedule a match first to notify registered players.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampionGold,
                        )
                    } else {
                        Text("SELECT REGISTERED MATCH", style = MaterialTheme.typography.labelSmall, color = EmeraldWin)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(matches, key = { it.id }) { m ->
                                val active = selectedMatch?.id == m.id
                                val joinedCount = participantsByMatch[m.id]?.size ?: 0
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            selectedMatch = m
                                            if (roomId.isBlank() && m.roomId.isNotBlank()) roomId = m.roomId
                                            if (roomPassword.isBlank() && m.roomPassword.isNotBlank()) roomPassword = m.roomPassword
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) EmeraldWin.copy(alpha = 0.22f) else CarbonSurfaceHigh,
                                    border = BorderStroke(1.dp, if (active) EmeraldWin else CarbonBorder),
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                        Text(m.title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                        Text("$joinedCount Players Joined", style = MaterialTheme.typography.labelSmall, color = EmeraldWin)
                                    }
                                }
                            }
                        }

                        selectedMatch?.let { m ->
                            OutlinedButton(
                                onClick = {
                                    title = "Room ID & Password: ${m.title}"
                                    message = "Custom room is ready! Join fast before match starts."
                                    roomId = m.roomId
                                    roomPassword = m.roomPassword
                                },
                                border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("AUTO-FILL ROOM ID & PASS", style = MaterialTheme.typography.labelMedium, color = ChampionGold)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = roomId,
                                onValueChange = { roomId = it },
                                label = { Text("Room ID") },
                                singleLine = true,
                                colors = settingsFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = roomPassword,
                                onValueChange = { roomPassword = it },
                                label = { Text("Password") },
                                singleLine = true,
                                colors = settingsFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Notification Title") },
                    singleLine = true,
                    colors = settingsFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_notif_title_input"),
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Notification Message") },
                    minLines = 2,
                    colors = settingsFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_notif_message_input"),
                )

                Button(
                    onClick = {
                        onSend(
                            title,
                            message,
                            target,
                            if (target == NotificationTarget.MATCH_PLAYERS) selectedMatch else null,
                            roomId,
                            roomPassword,
                        ) {
                            title = ""
                            message = ""
                            roomId = ""
                            roomPassword = ""
                        }
                    },
                    enabled = target == NotificationTarget.ALL_USERS || selectedMatch != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (target == NotificationTarget.ALL_USERS) BooyahFlame else EmeraldWin,
                        contentColor = if (target == NotificationTarget.ALL_USERS) TextPrimary else ObsidianBg,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_send_notif_button"),
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (target == NotificationTarget.ALL_USERS) "SEND TO ALL USERS" else "SEND TO MATCH PLAYERS",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }

    item(key = "notif_history_header") {
        HorizontalDivider(color = CarbonBorder)
        Spacer(Modifier.height(6.dp))
        Text("SENT NOTIFICATIONS (${sentNotifications.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
    }

    if (sentNotifications.isEmpty()) {
        item(key = "notif_empty") {
            Text("No notifications sent yet.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    } else {
        items(sentNotifications, key = { "sn_${it.id}" }) { n ->
            val isMatch = n.targetType == NotificationTarget.MATCH_PLAYERS.name
            EsportsCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(
                            text = if (isMatch) "MATCH: ${n.targetMatchTitle}".uppercase() else "ALL USERS",
                            color = if (isMatch) EmeraldWin else BooyahFlame,
                        )
                        IconButton(onClick = { onDelete(n.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete notification", tint = CrimsonAlert)
                        }
                    }
                    Text(n.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                    Text(n.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    if (n.roomId.isNotBlank() || n.roomPassword.isNotBlank()) {
                        Text(
                            text = "Room ID: ${n.roomId.ifBlank { "-" }}  •  Pass: ${n.roomPassword.ifBlank { "-" }}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChampionGold,
                        )
                    }
                    Text(FormatUtil.formatDateTime(n.createdAt), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }
    }
}
