package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AnnouncementEntity
import com.example.data.AnnouncementPriority
import com.example.data.AppConfigEntity
import com.example.data.BannerPreset
import com.example.data.MatchStatus
import com.example.data.PaymentStatus
import com.example.ui.theme.BooyahFlame
import com.example.ui.theme.BooyahFlameBright
import com.example.ui.theme.BooyahFlameDark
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
import com.example.util.FormatUtil
import java.io.File

@Composable
fun BundledImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        modifier = modifier,
        contentScale = contentScale,
    )
}

@Composable
fun BooyahTopBar(
    playerName: String,
    totalCoins: Int,
    isAdmin: Boolean,
    unreadNotifications: Int,
    onNotificationsClick: () -> Unit,
    onWalletClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianBg)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Left: Circular neon-ring avatar + Player IGN + BOOYAH ARENA subtitle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(listOf(BooyahFlame, NeonMagenta, BooyahFlameBright, BooyahFlame)),
                    )
                    .padding(2.dp)
                    .clip(CircleShape),
            ) {
                BundledImage(
                    resId = R.drawable.img_player_avatar_1798611335172,
                    contentDescription = stringResource(R.string.cd_app_logo),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = playerName.ifBlank { "Player" },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isAdmin) "BOOYAH ARENA • ADMIN" else "BOOYAH ARENA",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                    color = BooyahFlameBright,
                    maxLines = 1,
                )
            }
        }

        // Right: Notifications bell + Solid vibrant Neon-Violet Wallet Pill (`[Wallet] 0.00 | +`)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                IconButton(
                    onClick = onNotificationsClick,
                    modifier = Modifier.testTag("topbar_notifications_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = "Notifications",
                        tint = if (unreadNotifications > 0) BooyahFlameBright else BooyahFlame,
                        modifier = Modifier.size(25.dp),
                    )
                }
                if (unreadNotifications > 0) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp, end = 6.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(NeonMagenta),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (unreadNotifications > 9) "9+" else unreadNotifications.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onWalletClick)
                    .testTag("topbar_wallet_pill"),
                shape = RoundedCornerShape(12.dp),
                color = BooyahFlame,
                border = BorderStroke(1.dp, BooyahFlameBright.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(listOf(BooyahFlame, Color(0xFFB34BFF))),
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = "Open Wallet",
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "${FormatUtil.formatCoins(totalCoins)}.00",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                    Spacer(Modifier.width(7.dp))
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(14.dp)
                            .background(TextPrimary.copy(alpha = 0.55f)),
                    )
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add Coins",
                        tint = TextPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun DashboardBannerImage(
    appConfig: AppConfigEntity,
    modifier: Modifier = Modifier,
) {
    val preset = BannerPreset.fromName(appConfig.bannerPreset)
    val customFile = appConfig.customBannerPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    if (preset == BannerPreset.CUSTOM && customFile != null) {
        AsyncImage(
            model = customFile,
            contentDescription = stringResource(R.string.cd_hero_banner),
            modifier = modifier,
            contentScale = ContentScale.Crop,
        )
    } else {
        val drawableRes = when (preset) {
            BannerPreset.AUTH_ARENA -> R.drawable.img_auth_banner
            BannerPreset.MODE_BR -> R.drawable.img_mode_br
            else -> R.drawable.img_banner_guide_purple_1798611334701
        }
        BundledImage(
            resId = drawableRes,
            contentDescription = stringResource(R.string.cd_hero_banner),
            modifier = modifier,
        )
    }
}

fun announcementPriorityColor(priority: AnnouncementPriority): Color = when (priority) {
    AnnouncementPriority.INFO -> BooyahFlameBright
    AnnouncementPriority.IMPORTANT -> NeonMagenta
    AnnouncementPriority.OFFER -> ChampionGold
    AnnouncementPriority.ALERT -> CrimsonAlert
}

@Composable
fun AnnouncementBannerCard(
    announcement: AnnouncementEntity,
    modifier: Modifier = Modifier,
) {
    val priority = AnnouncementPriority.fromName(announcement.priority)
    val accent = announcementPriorityColor(priority)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CarbonSurfaceHigh,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.7f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Campaign,
                contentDescription = "Announcement",
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = announcement.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = announcement.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            StatusPill(text = priority.label, color = accent)
        }
    }
}

@Composable
fun NeonTickerPill(
    text: String,
    badgeColor: Color = ChampionGold,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = CarbonSurface,
        border = BorderStroke(1.4.dp, NeonBorderGlow),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(BooyahFlame.copy(alpha = 0.14f), CarbonSurface, BooyahFlame.copy(alpha = 0.1f)),
                    ),
                )
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Campaign,
                contentDescription = null,
                tint = NeonMagenta,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "!",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ObsidianBg,
                )
            }
        }
    }
}

@Composable
fun SectionHeaderWithBadge(
    title: String,
    subtitle: String,
    badgeText: String? = null,
    badgeColor: Color = CrimsonAlert,
    badgeIcon: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                    ),
                    color = BooyahFlameBright,
                )
                if (badgeIcon != null) {
                    badgeIcon()
                } else if (!badgeText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = badgeColor,
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp,
                            ),
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        trailing?.invoke()
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

fun matchStatusColor(status: MatchStatus): Color = when (status) {
    MatchStatus.UPCOMING -> TacticalCyan
    MatchStatus.LIVE -> EmeraldWin
    MatchStatus.COMPLETED -> ChampionGold
    MatchStatus.CANCELLED -> CrimsonAlert
}

fun paymentStatusColor(status: PaymentStatus): Color = when (status) {
    PaymentStatus.PENDING -> ChampionGold
    PaymentStatus.APPROVED -> EmeraldWin
    PaymentStatus.REJECTED -> CrimsonAlert
}

@Composable
fun SlotProgressBar(
    joined: Int,
    maxSlots: Int,
    modifier: Modifier = Modifier,
) {
    val progress = if (maxSlots > 0) (joined.toFloat() / maxSlots.toFloat()).coerceIn(0f, 1f) else 0f
    val slotsLeft = (maxSlots - joined).coerceAtLeast(0)
    val fillBrush = if (slotsLeft == 0) {
        Brush.horizontalGradient(listOf(CrimsonAlert, CrimsonAlert))
    } else if (progress > 0.75f) {
        Brush.horizontalGradient(listOf(NeonMagenta, ChampionGold))
    } else {
        Brush.horizontalGradient(listOf(BooyahFlame, BooyahFlameBright, EmeraldWin))
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (joined == 0) "No players joined yet" else "$joined / $maxSlots Players Joined",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
            )
            Text(
                text = if (slotsLeft == 0) "FULL" else "$slotsLeft Slots Left",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = if (slotsLeft == 0) CrimsonAlert else BooyahFlameBright,
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(CarbonBorder),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (progress == 0f) 0f else progress.coerceAtLeast(0.04f))
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(fillBrush),
            )
        }
    }
}

@Composable
fun EsportsCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CarbonBorder,
    containerColor: Color = CarbonSurface,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp,
    ) {
        content()
    }
}

@Composable
fun CoinValueBadge(
    amount: Int,
    label: String,
    accent: Color = ChampionGold,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.1f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = FormatUtil.formatCoins(amount),
                style = MaterialTheme.typography.titleLarge,
                color = accent,
            )
        }
    }
}

@Composable
fun LaunchNoticeBanner(
    countdownText: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        BooyahFlame.copy(alpha = 0.3f),
                        NeonMagenta.copy(alpha = 0.16f),
                        CarbonSurfaceHigh,
                    ),
                ),
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(listOf(BooyahFlameBright, NeonMagenta)),
                shape = RoundedCornerShape(16.dp),
            )
            .padding(14.dp),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusPill(text = "SEASON 1", color = BooyahFlameBright)
                StatusPill(text = countdownText.uppercase(), color = ChampionGold)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.launch_notice_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.launch_notice_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}
