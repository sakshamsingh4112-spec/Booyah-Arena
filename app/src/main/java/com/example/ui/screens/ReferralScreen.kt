package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FsReferralRecord
import com.example.data.REFERRAL_REWARD_COINS
import com.example.data.UserEntity
import com.example.ui.components.CoinValueBadge
import com.example.ui.components.EsportsCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.BooyahFlame
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceHigh
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.FormatUtil

@Composable
fun ReferralScreen(
    currentUser: UserEntity,
    referredUsers: List<UserEntity>,
    referralRecords: List<FsReferralRecord> = emptyList(),
    referralRewardCoins: Int = REFERRAL_REWARD_COINS,
    appDownloadUrl: String = "",
    onCodeCopied: () -> Unit,
    onApplyReferralCode: (code: String, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onClaimReferralBonus: (referredUid: String) -> Unit = {},
) {
    val context = LocalContext.current
    var friendCodeInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "ref_hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                BooyahFlame.copy(alpha = 0.28f),
                                ChampionGold.copy(alpha = 0.14f),
                                CarbonSurfaceHigh,
                            ),
                        ),
                    )
                    .border(1.dp, BooyahFlame.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                    .padding(20.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(text = "+$referralRewardCoins COIN PER REFERRAL", color = ChampionGold)
                    Text(
                        text = "INVITE SQUAD.\nEARN COINS.",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Share your personal Booyah Arena referral code. Every time a friend registers using your code, you immediately earn $referralRewardCoins coin in your wallet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        }

        // Referral Code Card
        item(key = "ref_code_card") {
            EsportsCard(borderColor = ChampionGold.copy(alpha = 0.45f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "YOUR REFERRAL CODE",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CarbonSurfaceHigh,
                        border = BorderStroke(1.5.dp, ChampionGold.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = currentUser.referralCode,
                            style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 3.sp),
                            color = ChampionGold,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Referral Code", currentUser.referralCode))
                                onCodeCopied()
                            },
                            border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_referral_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("COPY", style = MaterialTheme.typography.labelLarge, color = TacticalCyan)
                        }
                        Button(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    val shareBody = buildString {
                                        append("Join me on Booyah Arena Free Fire Tournaments! Use my referral code ${currentUser.referralCode} in the Referral tab.")
                                        if (appDownloadUrl.startsWith("https://") || appDownloadUrl.startsWith("http://")) {
                                            append("\nDownload App: $appDownloadUrl")
                                        }
                                    }
                                    putExtra(Intent.EXTRA_TEXT, shareBody)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Referral Code"))
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BooyahFlame,
                                contentColor = TextPrimary,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_referral_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("SHARE", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Apply a Friend's Referral Code
        item(key = "apply_ref_card") {
            val appliedCode = currentUser.referredByCode
            if (appliedCode.isNullOrBlank()) {
                EsportsCard(borderColor = TacticalCyan.copy(alpha = 0.45f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "HAVE A FRIEND'S REFERRAL CODE?",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = TacticalCyan,
                        )
                        Text(
                            text = "Enter your friend's code below (e.g. BA-7K3M9P). Your friend immediately receives +$referralRewardCoins coin in their wallet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        OutlinedTextField(
                            value = friendCodeInput,
                            onValueChange = { friendCodeInput = it.uppercase() },
                            label = { Text("Referral Code (e.g. BA-7K3M9P)") },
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
                                .testTag("apply_referral_input"),
                        )
                        Button(
                            onClick = {
                                onApplyReferralCode(friendCodeInput) {
                                    friendCodeInput = ""
                                }
                            },
                            enabled = friendCodeInput.trim().length >= 4,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TacticalCyan,
                                contentColor = ObsidianBg,
                                disabledContainerColor = CarbonSurfaceHigh,
                                disabledContentColor = TextSecondary,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("apply_referral_button"),
                        ) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("APPLY CODE", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            } else {
                EsportsCard(borderColor = EmeraldWin.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Referral applied",
                            tint = EmeraldWin,
                            modifier = Modifier.size(28.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Applied Referral Code: $appliedCode",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldWin,
                            )
                            Text(
                                text = "Your referral is linked live on cloud.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }
        }

        // Stats Row
        item(key = "ref_stats") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CoinValueBadge(
                    amount = currentUser.referralCount,
                    label = "Total Referrals",
                    accent = TacticalCyan,
                    modifier = Modifier.weight(1f),
                )
                CoinValueBadge(
                    amount = currentUser.referralCoinsEarned,
                    label = "Coins Earned",
                    accent = ChampionGold,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Referred Users List
        val displayCount = if (referralRecords.isNotEmpty()) referralRecords.size else referredUsers.size
        item(key = "ref_list_header") {
            Text(
                text = "REFERRED PLAYERS ($displayCount)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
        }

        if (referralRecords.isEmpty() && referredUsers.isEmpty()) {
            item(key = "ref_empty") {
                EsportsCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(40.dp),
                        )
                        Text(
                            text = "No referrals yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Share your code above. When your friend enters it in their Referral tab, you earn +$referralRewardCoins coin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else if (referralRecords.isNotEmpty()) {
            items(referralRecords, key = { "rec_${it.referredUid.ifBlank { it.id }}" }) { rec ->
                val reward = rec.rewardCoins.toInt().coerceAtLeast(1)
                val joinedMillis = rec.createdAt?.toDate()?.time ?: 0L
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CarbonSurface,
                    border = BorderStroke(1.dp, if (rec.credited) CarbonBorder else ChampionGold.copy(alpha = 0.5f)),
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
                                .clip(CircleShape)
                                .background((if (rec.credited) EmeraldWin else ChampionGold).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                tint = if (rec.credited) EmeraldWin else ChampionGold,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                rec.referredName.ifBlank { "Player" },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                            )
                            Text(
                                if (joinedMillis > 0L) "Joined ${FormatUtil.formatShortDate(joinedMillis)}" else "Code ${rec.referralCode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                        if (rec.credited) {
                            StatusPill(text = "+$reward CREDITED", color = EmeraldWin)
                        } else {
                            Button(
                                onClick = { onClaimReferralBonus(rec.referredUid) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChampionGold,
                                    contentColor = ObsidianBg,
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("claim_ref_${rec.referredUid}"),
                            ) {
                                Text("CLAIM +$reward", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        } else {
            items(referredUsers, key = { it.id }) { friend ->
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
                                .clip(CircleShape)
                                .background(EmeraldWin.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = EmeraldWin, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(friend.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                            Text("Joined ${FormatUtil.formatShortDate(friend.createdAt)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        StatusPill(text = "+$referralRewardCoins COIN", color = EmeraldWin)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
