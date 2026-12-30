package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppConfigEntity
import com.example.data.NotificationTarget
import com.example.data.PromoCodeEntity
import com.example.data.TournamentMatchEntity
import com.example.data.UserEntity
import com.example.ui.components.EsportsCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.BooyahFlame
import com.example.ui.theme.BooyahFlameBright
import com.example.ui.theme.CarbonBorder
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

private val FLASH_TEMPLATES = listOf(
    "New Match Added — Limited Slots, Join Fast!",
    "Special Gift Code Drop! Check Wallet Now!",
    "Double Energy Sunday — Play & Win Big!",
    "Subscribe on YouTube & Claim Free Coins!",
)

@Composable
private fun engageFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = BooyahFlameBright,
    unfocusedBorderColor = CarbonBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = BooyahFlameBright,
    unfocusedLabelColor = TextSecondary,
    focusedContainerColor = CarbonSurfaceHigh,
    unfocusedContainerColor = CarbonSurfaceHigh,
)

fun LazyListScope.adminEngageSection(
    appConfig: AppConfigEntity,
    promoCodes: List<PromoCodeEntity>,
    pendingYoutubeClaims: List<UserEntity>,
    onSaveEngageSettings: (
        flashOfferEnabled: Boolean,
        flashOfferText: String,
    ) -> Unit,
    onSaveYoutubeSettings: (
        enabled: Boolean,
        channelName: String,
        channelUrl: String,
        rewardCoins: Int,
    ) -> Unit,
    onApproveYoutubeClaim: (userId: Long, playerName: String) -> Unit,
    onRejectYoutubeClaim: (userId: Long, playerName: String) -> Unit,
    onCreatePromoCode: (code: String, rewardCoins: Int, maxUses: Int, onDone: () -> Unit) -> Unit,
    onTogglePromoCode: (PromoCodeEntity) -> Unit,
    onDeletePromoCode: (Long) -> Unit,
    onBroadcastQuickAlert: (title: String, message: String) -> Unit,
) {
    // 0. YouTube Subscribe & Get 2 Coins Settings + Verification Queue
    item(key = "admin_youtube_settings") {
        AdminYoutubeSettingsCard(
            appConfig = appConfig,
            onSaveYoutubeSettings = onSaveYoutubeSettings,
        )
    }

    if (pendingYoutubeClaims.isNotEmpty()) {
        item(key = "admin_yt_claims_header") {
            Text(
                text = "PENDING YOUTUBE VERIFICATIONS (${pendingYoutubeClaims.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = ChampionGold,
            )
        }
        items(pendingYoutubeClaims, key = { "yt_claim_${it.id}" }) { claimUser ->
            EsportsCard(borderColor = ChampionGold.copy(alpha = 0.55f)) {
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = claimUser.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                            )
                            Text(
                                text = "YT: ${claimUser.youtubeHandle}  •  UID: ${claimUser.freeFireUid}",
                                style = MaterialTheme.typography.bodySmall,
                                color = BooyahFlameBright,
                            )
                        }
                        StatusPill(text = "+${appConfig.youtubeRewardCoins} COINS", color = ChampionGold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onApproveYoutubeClaim(claimUser.id, claimUser.name) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("approve_yt_${claimUser.id}"),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("APPROVE +${appConfig.youtubeRewardCoins}")
                        }
                        OutlinedButton(
                            onClick = { onRejectYoutubeClaim(claimUser.id, claimUser.name) },
                            border = BorderStroke(1.dp, CrimsonAlert),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("reject_yt_${claimUser.id}"),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("REJECT", color = CrimsonAlert)
                        }
                    }
                }
            }
        }
    }

    // 1. Flash Offer Strip & Daily Check-In Bonus Card
    item(key = "admin_engage_controls") {
        AdminEngageControlsCard(
            appConfig = appConfig,
            onSaveEngageSettings = onSaveEngageSettings,
            onBroadcastQuickAlert = onBroadcastQuickAlert,
        )
    }

    // 2. Gift / Promo Code Creator
    item(key = "admin_promo_creator") {
        AdminPromoCreatorCard(onCreatePromoCode = onCreatePromoCode)
    }

    // 3. Active & Paused Gift Codes List
    item(key = "admin_promo_header") {
        Text(
            text = "GIFT CODES (${promoCodes.size})",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = BooyahFlameBright,
        )
    }

    if (promoCodes.isEmpty()) {
        item(key = "admin_promo_empty") {
            EsportsCard {
                Text(
                    text = "No gift codes created yet. Drop a limited code like BOOYAH10 to bring players rushing back!",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    } else {
        items(promoCodes, key = { "promo_${it.id}" }) { promo ->
            val isFull = promo.usedCount >= promo.maxUses
            EsportsCard(borderColor = if (promo.isActive && !isFull) EmeraldWin.copy(alpha = 0.5f) else CarbonBorder) {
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = promo.code,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ChampionGold,
                            )
                            Text(
                                text = "+${promo.rewardCoins} Coins  •  ${promo.usedCount} / ${promo.maxUses} Claimed",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        StatusPill(
                            text = when {
                                isFull -> "EXHAUSTED"
                                promo.isActive -> "LIVE"
                                else -> "PAUSED"
                            },
                            color = when {
                                isFull -> CrimsonAlert
                                promo.isActive -> EmeraldWin
                                else -> ChampionGold
                            },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { onTogglePromoCode(promo) },
                            border = BorderStroke(1.dp, if (promo.isActive) ChampionGold else EmeraldWin),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text(
                                text = if (promo.isActive) "PAUSE" else "ACTIVATE",
                                color = if (promo.isActive) ChampionGold else EmeraldWin,
                            )
                        }
                        Button(
                            onClick = {
                                onBroadcastQuickAlert(
                                    "Gift Code Drop: ${promo.code}",
                                    "Hurry! First ${promo.maxUses} players can redeem ${promo.code} in Wallet for +${promo.rewardCoins} FREE coins!",
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BooyahFlame, contentColor = TextPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("NOTIFY")
                        }
                        IconButton(onClick = { onDeletePromoCode(promo.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete code", tint = CrimsonAlert)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminEngageControlsCard(
    appConfig: AppConfigEntity,
    onSaveEngageSettings: (
        flashOfferEnabled: Boolean,
        flashOfferText: String,
    ) -> Unit,
    onBroadcastQuickAlert: (title: String, message: String) -> Unit,
) {
    var flashEnabled by remember(appConfig.flashOfferEnabled) { mutableStateOf(appConfig.flashOfferEnabled) }
    var flashText by remember(appConfig.flashOfferText) { mutableStateOf(appConfig.flashOfferText) }

    EsportsCard(borderColor = NeonBorderGlow.copy(alpha = 0.7f)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("FLASH OFFER & HYPE ALERT", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
            }

            // Flash Offer Hype Strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (flashEnabled) NeonMagenta.copy(alpha = 0.12f) else CarbonSurfaceHigh,
                border = BorderStroke(1.dp, if (flashEnabled) NeonMagenta.copy(alpha = 0.55f) else CarbonBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Flash Hype Strip on Dashboard", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                        Text("Shows a glowing banner on Home screen.", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Switch(
                        checked = flashEnabled,
                        onCheckedChange = { flashEnabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = TextPrimary, checkedTrackColor = NeonMagenta),
                    )
                }
            }

            OutlinedTextField(
                value = flashText,
                onValueChange = { flashText = it.take(80) },
                label = { Text("Flash Offer Headline") },
                placeholder = { Text("e.g. Weekend Bonus Live! Join Now!") },
                singleLine = true,
                colors = engageFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_flash_offer_input"),
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FLASH_TEMPLATES) { template ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                flashText = template
                                flashEnabled = true
                            },
                        shape = RoundedCornerShape(50),
                        color = CarbonSurfaceHigh,
                        border = BorderStroke(1.dp, BooyahFlame.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = template,
                            style = MaterialTheme.typography.labelSmall,
                            color = BooyahFlameBright,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onSaveEngageSettings(flashEnabled, flashText)
                },
                colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_save_engage_settings_button"),
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("SAVE FLASH OFFER", style = MaterialTheme.typography.labelLarge)
            }

            // One-tap hype broadcast shortcut
            OutlinedButton(
                onClick = {
                    onBroadcastQuickAlert(
                        "New Tournament Slots Open!",
                        "Fresh Free Fire matches are open now. Grab your slot before rooms fill up!",
                    )
                },
                border = BorderStroke(1.dp, BooyahFlameBright.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = BooyahFlameBright, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("SEND HYPE ALERT TO ALL", color = BooyahFlameBright, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun AdminPromoCreatorCard(
    onCreatePromoCode: (code: String, rewardCoins: Int, maxUses: Int, onDone: () -> Unit) -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var rewardText by remember { mutableStateOf("10") }
    var maxUsesText by remember { mutableStateOf("20") }

    EsportsCard(borderColor = EmeraldWin.copy(alpha = 0.5f)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = EmeraldWin, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("CREATE GIFT / PROMO CODE", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
            }
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.filter { c -> c.isLetterOrDigit() }.uppercase().take(20) },
                label = { Text("Gift Code") },
                placeholder = { Text("e.g. BOOYAH10") },
                singleLine = true,
                colors = engageFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_promo_code_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = rewardText,
                    onValueChange = { rewardText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Reward Coins") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = engageFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = maxUsesText,
                    onValueChange = { maxUsesText = it.filter(Char::isDigit).take(5) },
                    label = { Text("Max Claims") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = engageFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
            }
            Button(
                onClick = {
                    val reward = rewardText.toIntOrNull() ?: 10
                    val maxUses = maxUsesText.toIntOrNull() ?: 20
                    onCreatePromoCode(code, reward, maxUses) {
                        code = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_create_promo_button"),
            ) {
                Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("DROP GIFT CODE LIVE", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun AdminYoutubeSettingsCard(
    appConfig: AppConfigEntity,
    onSaveYoutubeSettings: (
        enabled: Boolean,
        channelName: String,
        channelUrl: String,
        rewardCoins: Int,
    ) -> Unit,
) {
    var enabled by remember(appConfig.youtubeRewardEnabled) { mutableStateOf(appConfig.youtubeRewardEnabled) }
    var channelName by remember(appConfig.youtubeChannelName) { mutableStateOf(appConfig.youtubeChannelName) }
    var channelUrl by remember(appConfig.youtubeChannelUrl) { mutableStateOf(appConfig.youtubeChannelUrl) }
    var rewardText by remember(appConfig.youtubeRewardCoins) { mutableStateOf(appConfig.youtubeRewardCoins.toString()) }

    EsportsCard(borderColor = CrimsonAlert.copy(alpha = 0.6f)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("YOUTUBE SUBSCRIBE REWARD", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (enabled) CrimsonAlert.copy(alpha = 0.12f) else CarbonSurfaceHigh,
                border = BorderStroke(1.dp, if (enabled) CrimsonAlert.copy(alpha = 0.55f) else CarbonBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show on Dashboard", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                        Text("Players submit @handle after subscribing; you approve real subs.", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = TextPrimary, checkedTrackColor = CrimsonAlert),
                    )
                }
            }

            OutlinedTextField(
                value = channelName,
                onValueChange = { channelName = it.take(40) },
                label = { Text("Channel Name") },
                placeholder = { Text("e.g. Booyah Arena Official") },
                singleLine = true,
                colors = engageFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = channelUrl,
                onValueChange = { channelUrl = it.take(160) },
                label = { Text("YouTube Channel URL (https://)") },
                placeholder = { Text("https://youtube.com/@yourchannel") },
                singleLine = true,
                colors = engageFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_youtube_url_input"),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = rewardText,
                    onValueChange = { rewardText = it.filter(Char::isDigit).take(2) },
                    label = { Text("Reward Coins") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = engageFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
                listOf(1, 2, 5, 10).forEach { preset ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { rewardText = preset.toString() },
                        shape = RoundedCornerShape(10.dp),
                        color = if (rewardText == preset.toString()) CrimsonAlert else CarbonSurfaceHigh,
                        border = BorderStroke(1.dp, if (rewardText == preset.toString()) CrimsonAlert else CarbonBorder),
                    ) {
                        Text(
                            text = "$preset",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        )
                    }
                }
            }

            Text(
                text = "Note: YouTube does not let apps auto-check subscriptions without Google OAuth & YouTube Data API. Approve pending @handles below to reward genuine subscribers only.",
                style = MaterialTheme.typography.labelSmall,
                color = ChampionGold,
            )

            Button(
                onClick = {
                    onSaveYoutubeSettings(
                        enabled,
                        channelName,
                        channelUrl,
                        rewardText.toIntOrNull() ?: 2,
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = TextPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_save_youtube_button"),
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("SAVE YOUTUBE CHANNEL", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
