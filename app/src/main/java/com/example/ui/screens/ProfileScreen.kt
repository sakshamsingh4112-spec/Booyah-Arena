package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DEFAULT_SUPPORT_WHATSAPP
import com.example.data.UserEntity
import com.example.util.MobileNotificationHelper
import com.example.util.WhatsAppUtil
import com.example.ui.components.BundledImage
import com.example.ui.components.CoinValueBadge
import com.example.ui.components.EsportsCard
import com.example.ui.components.StatusPill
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

@Composable
fun ProfileScreen(
    currentUser: UserEntity,
    supportContact: String,
    appDownloadUrl: String = "",
    pendingDepositsCount: Int,
    pendingWithdrawalsCount: Int,
    onUpdateProfile: (name: String, ffUid: String, phone: String, onDone: () -> Unit) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    var showEditDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Profile Header
        item(key = "profile_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                BooyahFlame.copy(alpha = 0.22f),
                                CarbonSurfaceHigh,
                                CarbonSurface,
                            ),
                        ),
                    )
                    .border(1.dp, CarbonBorder, RoundedCornerShape(20.dp))
                    .padding(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .border(
                                2.dp,
                                Brush.linearGradient(listOf(BooyahFlame, ChampionGold)),
                                CircleShape,
                            ),
                    ) {
                        BundledImage(
                            resId = R.drawable.img_player_avatar_1798611335172,
                            contentDescription = "Player avatar",
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(currentUser.name, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("FF UID: ${currentUser.freeFireUid}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = TacticalCyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(
                                text = if (currentUser.isAdmin) "ADMIN" else "PLAYER",
                                color = if (currentUser.isAdmin) TacticalCyan else ChampionGold,
                            )
                            StatusPill(text = currentUser.referralCode, color = BooyahFlame)
                        }
                    }
                }
            }
        }

        // Admin Panel Entry Card (ONLY visible for admin users)
        if (currentUser.isAdmin) {
            item(key = "admin_entry_card") {
                val totalPending = pendingDepositsCount + pendingWithdrawalsCount
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TacticalCyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.5.dp, TacticalCyan.copy(alpha = 0.6f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(26.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("ADMIN CONTROL PANEL", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                    Text("Matches, Users, Coins, Results & UPI Settings", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                            if (totalPending > 0) {
                                StatusPill(text = "$totalPending PENDING", color = ChampionGold)
                            }
                        }
                        Button(
                            onClick = onOpenAdminPanel,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TacticalCyan,
                                contentColor = ObsidianBg,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_admin_panel_button"),
                        ) {
                            Text("OPEN ADMIN PANEL", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Stats Grid
        item(key = "profile_stats") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CoinValueBadge(currentUser.totalEarnedCoins, "Total Earned", ChampionGold, Modifier.weight(1f))
                    CoinValueBadge(currentUser.winningBalance, "Winning Balance", EmeraldWin, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatSmallCard("Matches Joined", currentUser.matchesJoined.toString(), TacticalCyan, Modifier.weight(1f))
                    StatSmallCard("Total Wins", currentUser.totalWins.toString(), BooyahFlame, Modifier.weight(1f))
                    StatSmallCard("Total Kills", currentUser.totalKills.toString(), ChampionGold, Modifier.weight(1f))
                }
            }
        }

        // Account Info Card
        item(key = "account_details") {
            EsportsCard {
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
                        Text("ACCOUNT DETAILS", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                        TextButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.testTag("edit_profile_button"),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = BooyahFlame, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit", color = BooyahFlame)
                        }
                    }
                    HorizontalDivider(color = CarbonBorder)
                    InfoRow(Icons.Rounded.Badge, "In-Game Name", currentUser.name)
                    InfoRow(Icons.Rounded.SportsEsports, "Free Fire UID", currentUser.freeFireUid)
                    InfoRow(Icons.Rounded.Email, "Email", currentUser.email)
                    InfoRow(Icons.Rounded.Phone, "Phone", currentUser.phone.ifBlank { "Not added" })
                    val waNumber = supportContact.ifBlank { DEFAULT_SUPPORT_WHATSAPP }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                WhatsAppUtil.openWhatsAppChat(
                                    context = context,
                                    rawNumber = waNumber,
                                    fallbackNumber = DEFAULT_SUPPORT_WHATSAPP,
                                    message = "Hi Booyah Arena Support, I need help. (IGN: ${currentUser.name}, UID: ${currentUser.freeFireUid})",
                                    onError = {},
                                )
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = "WhatsApp Support", tint = EmeraldWin, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("WhatsApp Support (Tap to chat)", style = MaterialTheme.typography.labelSmall, color = EmeraldWin)
                            Text(waNumber, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }
                    val notifEnabled = MobileNotificationHelper.hasNotificationPermission(context)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { MobileNotificationHelper.openNotificationSettings(context) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            contentDescription = "Mobile Notifications",
                            tint = if (notifEnabled) EmeraldWin else BooyahFlame,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (notifEnabled) "Mobile Notifications" else "Mobile Notifications (Tap to turn ON)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (notifEnabled) EmeraldWin else BooyahFlame,
                            )
                            Text(
                                text = if (notifEnabled) "ON — Alerts & Room IDs enabled" else "OFF — Enable for Room IDs & new user alerts",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                            )
                        }
                    }
                }
            }
        }

        // Download / Share Latest App Card (shown when Admin publishes an APK link)
        val validDownloadUrl = appDownloadUrl.trim().takeIf {
            it.startsWith("https://") || it.startsWith("http://")
        }
        if (validDownloadUrl != null) {
            item(key = "download_app_card") {
                EsportsCard(borderColor = TacticalCyan.copy(alpha = 0.55f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(20.dp))
                            Text(
                                text = "DOWNLOAD / UPDATE APP",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TacticalCyan,
                            )
                        }
                        Text(
                            text = "Get the latest Booyah Arena APK or share it directly with your squad.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(validDownloadUrl))
                                        context.startActivity(intent)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan, contentColor = ObsidianBg),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("download_app_button"),
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("DOWNLOAD APK", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            }
                            OutlinedButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Download Booyah Arena Free Fire Tournament App: $validDownloadUrl",
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Booyah Arena APK"))
                                },
                                border = BorderStroke(1.dp, BooyahFlame.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("share_app_link_button"),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share APK Link", tint = BooyahFlame, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Sign Out Button
        item(key = "sign_out_btn") {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("SIGN OUT", style = MaterialTheme.typography.labelLarge, color = CrimsonAlert)
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showEditDialog) {
        EditProfileDialog(
            currentUser = currentUser,
            onDismiss = { showEditDialog = false },
            onSave = { name, uid, phone ->
                onUpdateProfile(name, uid, phone) {
                    showEditDialog = false
                }
            },
        )
    }
}

@Composable
private fun StatSmallCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, CarbonBorder),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        }
    }
}

@Composable
private fun EditProfileDialog(
    currentUser: UserEntity,
    onDismiss: () -> Unit,
    onSave: (name: String, uid: String, phone: String) -> Unit,
) {
    var name by remember { mutableStateOf(currentUser.name) }
    var uid by remember { mutableStateOf(currentUser.freeFireUid) }
    var phone by remember { mutableStateOf(currentUser.phone) }

    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = BooyahFlame,
        unfocusedBorderColor = CarbonBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedContainerColor = CarbonSurfaceHigh,
        unfocusedContainerColor = CarbonSurfaceHigh,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        title = { Text("Edit Profile", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("In-Game Name (IGN)") },
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = uid,
                    onValueChange = { uid = it.filter(Char::isDigit) },
                    label = { Text("Free Fire UID") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' } },
                    label = { Text("Phone Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, uid, phone) },
                colors = ButtonDefaults.buttonColors(containerColor = BooyahFlame, contentColor = TextPrimary),
            ) {
                Text("SAVE")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}
