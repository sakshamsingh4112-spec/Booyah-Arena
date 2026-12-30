package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Whatshot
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
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AnnouncementEntity
import com.example.data.AppConfigEntity
import com.example.data.DEFAULT_SUPPORT_WHATSAPP
import com.example.data.MatchParticipantEntity
import com.example.data.MatchStatus
import com.example.data.TournamentMatchEntity
import com.example.data.TournamentMode
import com.example.data.UserEntity
import com.example.ui.components.AnnouncementBannerCard
import com.example.ui.components.BundledImage
import com.example.ui.components.DashboardBannerImage
import com.example.ui.components.EsportsCard
import com.example.ui.components.LaunchNoticeBanner
import com.example.ui.components.NeonTickerPill
import com.example.ui.components.SectionHeaderWithBadge
import com.example.ui.components.SlotProgressBar
import com.example.ui.components.StatusPill
import com.example.ui.components.matchStatusColor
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
import com.example.util.WhatsAppUtil

@DrawableRes
private fun modePosterDrawable(mode: TournamentMode): Int = when (mode) {
    TournamentMode.BR_FULL_MAP -> R.drawable.img_card_br_full_1798611333614
    TournamentMode.BR_SURVIVAL -> R.drawable.img_card_survival_1798611335201
    TournamentMode.CS_4V4 -> R.drawable.img_card_cs_clash_1798611335335
    TournamentMode.CS_1V1_HEADSHOT -> R.drawable.img_mode_br
    TournamentMode.BR_HIGH_ENTRY -> R.drawable.img_booyah_hero
}

private fun modeAccentColor(mode: TournamentMode): Color = when (mode) {
    TournamentMode.BR_FULL_MAP -> NeonMagenta
    TournamentMode.BR_SURVIVAL -> BooyahFlameBright
    TournamentMode.CS_4V4 -> TacticalCyan
    TournamentMode.CS_1V1_HEADSHOT -> CrimsonAlert
    TournamentMode.BR_HIGH_ENTRY -> ChampionGold
}

@Composable
fun MatchesScreen(
    currentUser: UserEntity,
    appConfig: AppConfigEntity,
    activeAnnouncements: List<AnnouncementEntity>,
    matches: List<TournamentMatchEntity>,
    participantsByMatch: Map<Long, List<MatchParticipantEntity>>,
    onSubmitYoutubeClaim: (handle: String, onDone: () -> Unit) -> Unit,
    onMessage: (String) -> Unit,
    onJoinMatch: (TournamentMatchEntity) -> Unit,
    onOpenWallet: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenAdminPanel: () -> Unit,
) {
    val context = LocalContext.current
    var selectedMode by remember { mutableStateOf<TournamentMode?>(null) }
    var matchToConfirmJoin by remember { mutableStateOf<TournamentMatchEntity?>(null) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var showYoutubeDialog by remember { mutableStateOf(false) }

    val showLaunchBanner = remember { FormatUtil.isBeforeTournamentLaunch() }
    val countdownText = remember { FormatUtil.launchCountdownText() }
    val bannerListState = rememberLazyListState()
    val bannerFling = rememberSnapFlingBehavior(lazyListState = bannerListState)

    val filteredMatches = remember(matches, selectedMode) {
        if (selectedMode == null) matches else matches.filter { it.modeEnum == selectedMode }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Neon Announcement / Official Rules Ticker Pill (Matches reference top pill)
        item(key = "ticker_pill") {
            val tickerTitle = activeAnnouncements.firstOrNull()?.title
                ?: "Booyah Arena — Official Rules & Guide"
            NeonTickerPill(
                text = tickerTitle,
                badgeColor = ChampionGold,
                onClick = { showRulesDialog = true },
                modifier = Modifier.testTag("dashboard_ticker_pill"),
            )
        }

        // Flash Offer / Live Hype Strip (Admin Controlled from Engage tab)
        if (appConfig.flashOfferEnabled && appConfig.flashOfferText.isNotBlank()) {
            item(key = "flash_offer_strip") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = 1.4.dp,
                        brush = Brush.horizontalGradient(listOf(NeonMagenta, ChampionGold, BooyahFlameBright)),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenWallet() },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(NeonMagenta.copy(alpha = 0.25f), BooyahFlame.copy(alpha = 0.22f), ChampionGold.copy(alpha = 0.16f)),
                                ),
                            )
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Flash Offer",
                            tint = ChampionGold,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = appConfig.flashOfferText,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        StatusPill(text = "HOT", color = NeonMagenta)
                    }
                }
            }
        }

        // YouTube Channel Subscribe & Get 2 Coins Card (Admin Controlled + Verified)
        if (appConfig.youtubeRewardEnabled && appConfig.youtubeRewardCoins > 0) {
            item(key = "youtube_subscribe_card") {
                YoutubeSubscribeCard(
                    channelName = appConfig.youtubeChannelName.ifBlank { "Booyah Arena Official" },
                    rewardCoins = appConfig.youtubeRewardCoins,
                    status = currentUser.youtubeSubStatus,
                    onClick = { showYoutubeDialog = true },
                )
            }
        }

        // 1 Jan 2027 Tournament Launch Notice (auto-hides on/after Jan 1, 2027)
        if (showLaunchBanner) {
            item(key = "launch_banner") {
                LaunchNoticeBanner(countdownText = countdownText)
            }
        }

        // Maintenance Mode Banner if enabled by Admin
        if (appConfig.maintenanceMode) {
            item(key = "maintenance_banner") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CrimsonAlert.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = "Maintenance Mode Active: Match registrations are temporarily paused by Admin.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = CrimsonAlert,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                    )
                }
            }
        }

        // Extra Active Admin Announcements if more than one
        if (activeAnnouncements.size > 1) {
            items(activeAnnouncements.drop(1), key = { "ann_${it.id}" }) { ann ->
                AnnouncementBannerCard(announcement = ann)
            }
        }

        // IMPORTANT — Updates and Alerts + Glowing Hero Banner Carousel
        if (appConfig.bannerEnabled) {
            item(key = "important_header") {
                SectionHeaderWithBadge(
                    title = "Important",
                    subtitle = "Updates and Alerts",
                    badgeIcon = {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(CrimsonAlert),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "!",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = TextPrimary,
                            )
                        }
                    },
                )
            }

            item(key = "hero_carousel") {
                LazyRow(
                    state = bannerListState,
                    flingBehavior = bannerFling,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Slide 1: Admin Customizable Guide / Hero Banner
                    item(key = "banner_main") {
                        Box(
                            modifier = Modifier
                                .width(328.dp)
                                .height(168.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(
                                    width = 1.6.dp,
                                    brush = Brush.linearGradient(listOf(BooyahFlameBright, NeonMagenta, BooyahFlame)),
                                    shape = RoundedCornerShape(18.dp),
                                )
                                .clickable { showRulesDialog = true },
                        ) {
                            DashboardBannerImage(
                                appConfig = appConfig,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                ObsidianBg.copy(alpha = 0.25f),
                                                Color(0xFF1A0736).copy(alpha = 0.72f),
                                                Color(0xFF110426).copy(alpha = 0.94f),
                                            ),
                                        ),
                                    ),
                            )
                            // Right-aligned crisp guide tiles matching reference layout
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 14.dp, top = 12.dp, bottom = 12.dp),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BannerMiniChip("HOW TO", "WITHDRAW", onOpenWallet)
                                    BannerMiniChip("ADD COINS", "RAZORPAY", onOpenWallet)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BannerMiniChip("OFFICIAL", "RULES", { showRulesDialog = true })
                                    BannerMiniChip("TOP", "RANKS", onOpenLeaderboard)
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = appConfig.bannerHeadline.ifBlank { "BOOYAH ARENA GUIDE" }.replace("\n", " "),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp,
                                    ),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // Slide 2: Live Arena Tournament Promo
                    item(key = "banner_arena") {
                        Box(
                            modifier = Modifier
                                .width(328.dp)
                                .height(168.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(
                                    width = 1.6.dp,
                                    brush = Brush.linearGradient(listOf(TacticalCyan, BooyahFlameBright)),
                                    shape = RoundedCornerShape(18.dp),
                                )
                                .clickable { onOpenWallet() },
                        ) {
                            BundledImage(
                                resId = R.drawable.img_booyah_hero,
                                contentDescription = stringResource(R.string.cd_hero_banner),
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF140529).copy(alpha = 0.92f), Color.Transparent),
                                        ),
                                    ),
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                StatusPill(text = "AUTO-CREDIT", color = EmeraldWin)
                                Text(
                                    text = "INSTANT COINS\nVIA RAZORPAY",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = TextPrimary,
                                )
                                Text(
                                    text = "1 ₹ = 1 Coin • Tap to add now",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ChampionGold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4 Rounded Neon-Purple Quick Action Tiles (Exact reference row!)
        item(key = "quick_actions_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.SupportAgent,
                    label = "Support",
                    onClick = {
                        WhatsAppUtil.openWhatsAppChat(
                            context = context,
                            rawNumber = appConfig.supportContact,
                            fallbackNumber = DEFAULT_SUPPORT_WHATSAPP,
                            message = "Hi Booyah Arena Support, I need help. (IGN: ${currentUser.name}, UID: ${currentUser.freeFireUid})",
                            onError = onMessage,
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_support"),
                )
                QuickActionTile(
                    icon = Icons.Rounded.Gavel,
                    label = "Rules",
                    onClick = { showRulesDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_rules"),
                )
                QuickActionTile(
                    icon = Icons.Rounded.EmojiEvents,
                    label = "Ranks",
                    onClick = onOpenLeaderboard,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_ranks"),
                )
                QuickActionTile(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    label = "My Wallet",
                    onClick = onOpenWallet,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_wallet"),
                )
            }
        }

        // EXCLUSIVE [LIVE] — Big Winnings For All (5 Mode Poster Cards with FairPlay : ON & PLAY ▶)
        item(key = "exclusive_header") {
            SectionHeaderWithBadge(
                title = "Exclusive",
                subtitle = "Big Winnings For All • 5 Modes",
                badgeText = "LIVE",
                badgeColor = CrimsonAlert,
                trailing = {
                    if (selectedMode != null) {
                        Text(
                            text = "Show All",
                            style = MaterialTheme.typography.labelLarge,
                            color = BooyahFlameBright,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedMode = null }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                },
            )
        }

        item(key = "exclusive_poster_cards") {
            val modeRows = remember { TournamentMode.entries.chunked(2) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                modeRows.forEach { rowModes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowModes.forEach { mode ->
                            ModePosterCard(
                                mode = mode,
                                matchCount = matches.count { it.modeEnum == mode },
                                selected = selectedMode == mode,
                                onClick = { selectedMode = if (selectedMode == mode) null else mode },
                                cardHeight = if (rowModes.size == 1) 152.dp else 186.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mode_filter_${mode.name.lowercase()}"),
                            )
                        }
                    }
                }
            }
        }

        // Mode rules banner when a specific mode is tapped
        if (selectedMode != null) {
            item(key = "selected_mode_rules") {
                val mode = selectedMode!!
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CarbonSurfaceHigh,
                    border = BorderStroke(1.2.dp, modeAccentColor(mode).copy(alpha = 0.7f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Whatshot,
                            contentDescription = null,
                            tint = modeAccentColor(mode),
                            modifier = Modifier.size(22.dp),
                        )
                        Column {
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                            )
                            Text(
                                text = mode.rulesText,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }
        }

        // MY CONTESTS [✓] — Your Tournaments Journey
        item(key = "my_contests_header") {
            SectionHeaderWithBadge(
                title = if (selectedMode == null) "My Contests" else selectedMode!!.shortName,
                subtitle = "Your Tournaments Journey",
                badgeIcon = {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(CrimsonAlert),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                },
            )
        }

        if (filteredMatches.isEmpty()) {
            item(key = "empty_matches") {
                EmptyMatchesCard(
                    selectedMode = selectedMode,
                    isAdmin = currentUser.isAdmin,
                    onOpenAdminPanel = onOpenAdminPanel,
                )
            }
        } else {
            items(filteredMatches, key = { it.id }) { match ->
                val participants = participantsByMatch[match.id].orEmpty()
                val isJoined = participants.any { it.userId == currentUser.id }
                MatchCard(
                    match = match,
                    participants = participants,
                    isJoined = isJoined,
                    onJoinClick = { matchToConfirmJoin = match },
                )
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }

    // Official Rules Dialog
    if (showRulesDialog) {
        AlertDialog(
            onDismissRequest = { showRulesDialog = false },
            containerColor = CarbonSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text("Official Rules & Modes", style = MaterialTheme.typography.titleLarge, color = BooyahFlameBright)
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (activeAnnouncements.isNotEmpty()) {
                        activeAnnouncements.forEach { ann ->
                            AnnouncementBannerCard(announcement = ann)
                        }
                    }
                    TournamentMode.entries.forEach { mode ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CarbonSurfaceHigh,
                            border = BorderStroke(1.dp, CarbonBorder),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(mode.displayName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                Text("Entry: ${mode.defaultEntryFee} Coins • ${mode.prizeSummary}", style = MaterialTheme.typography.labelSmall, color = ChampionGold)
                                Text(mode.rulesText, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                    Text(
                        "FairPlay Policy: No hacks, scripts, or teaming allowed. Room ID & Password unlock automatically for joined players before match start.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldWin,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showRulesDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = BooyahFlame, contentColor = TextPrimary),
                ) {
                    Text("GOT IT")
                }
            },
        )
    }

    // Confirm Join Dialog
    matchToConfirmJoin?.let { match ->
        val hasEnoughCoins = currentUser.totalBalance >= match.entryFee
        AlertDialog(
            onDismissRequest = { matchToConfirmJoin = null },
            containerColor = CarbonSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Confirm Match Entry", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(match.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("${match.modeEnum.displayName} • ${match.mapName}", style = MaterialTheme.typography.bodySmall, color = BooyahFlameBright)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CarbonSurfaceHigh,
                        border = BorderStroke(1.dp, CarbonBorder),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Entry Fee", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text("${match.entryFee} Coins", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = NeonMagenta)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Your Total Balance", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text("${currentUser.totalBalance} Coins", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = if (hasEnoughCoins) EmeraldWin else CrimsonAlert)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Slots Left", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text("${match.slotsLeft} / ${match.maxSlots}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = TacticalCyan)
                            }
                        }
                    }
                    if (!hasEnoughCoins) {
                        Text(
                            text = "You need ${match.entryFee - currentUser.totalBalance} more coins. Add coins in your Wallet to join.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonAlert,
                        )
                    } else {
                        Text(
                            text = "Entry coins will be deducted from your deposit balance first, then winning balance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            },
            confirmButton = {
                if (hasEnoughCoins) {
                    Button(
                        onClick = {
                            onJoinMatch(match)
                            matchToConfirmJoin = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BooyahFlame, contentColor = TextPrimary),
                        modifier = Modifier.testTag("confirm_join_match_button"),
                    ) {
                        Text("PAY ${match.entryFee} & JOIN")
                    }
                } else {
                    Button(
                        onClick = {
                            matchToConfirmJoin = null
                            onOpenWallet()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = ObsidianBg),
                    ) {
                        Text("GO TO WALLET")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { matchToConfirmJoin = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }

    // YouTube Subscribe & Claim Reward Dialog (Honest Verification)
    if (showYoutubeDialog) {
        var handleInput by remember(currentUser.youtubeHandle) { mutableStateOf(currentUser.youtubeHandle) }
        val status = currentUser.youtubeSubStatus
        val reward = appConfig.youtubeRewardCoins.coerceAtLeast(1)
        val cleanUrl = appConfig.youtubeChannelUrl.trim()

        AlertDialog(
            onDismissRequest = { showYoutubeDialog = false },
            containerColor = CarbonSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(26.dp))
                    Text("Subscribe & Get $reward Coins", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Channel: ${appConfig.youtubeChannelName.ifBlank { "Booyah Arena Official" }}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = BooyahFlameBright,
                    )

                    Button(
                        onClick = {
                            if (cleanUrl.startsWith("https://")) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)))
                                }.onFailure {
                                    onMessage("Could not open YouTube link on this device.")
                                }
                            } else {
                                onMessage("Channel link not added yet. Admin can set it in Admin Panel → Engage.")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = TextPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_youtube_channel_button"),
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("1. OPEN & SUBSCRIBE")
                    }

                    when (status) {
                        "APPROVED" -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldWin.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.6f)),
                            ) {
                                Text(
                                    text = "Verified! You already received +$reward coins for subscribing.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = EmeraldWin,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                )
                            }
                        }
                        "PENDING" -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ChampionGold.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.6f)),
                            ) {
                                Text(
                                    text = "Claim submitted for ${currentUser.youtubeHandle}. Admin will verify your subscription and credit +$reward coins!",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ChampionGold,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                )
                            }
                        }
                        else -> {
                            if (status == "REJECTED") {
                                Text(
                                    text = "Previous claim wasn't verified. Make sure you are subscribed and submit your exact @handle.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonAlert,
                                )
                            }
                            Text(
                                text = "2. Enter your YouTube @handle or channel name so admin can verify real subscribers and send $reward coins:",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            OutlinedTextField(
                                value = handleInput,
                                onValueChange = { handleInput = it.take(48) },
                                label = { Text("Your YouTube @handle") },
                                placeholder = { Text("@yourchannel") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BooyahFlameBright,
                                    unfocusedBorderColor = CarbonBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedContainerColor = CarbonSurfaceHigh,
                                    unfocusedContainerColor = CarbonSurfaceHigh,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("youtube_handle_input"),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (status != "APPROVED" && status != "PENDING") {
                    Button(
                        onClick = {
                            onSubmitYoutubeClaim(handleInput) {
                                showYoutubeDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                        modifier = Modifier.testTag("submit_youtube_claim_button"),
                    ) {
                        Text("SUBMIT FOR +$reward")
                    }
                } else {
                    Button(
                        onClick = { showYoutubeDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = BooyahFlame, contentColor = TextPrimary),
                    ) {
                        Text("DONE")
                    }
                }
            },
            dismissButton = {
                if (status != "APPROVED" && status != "PENDING") {
                    TextButton(onClick = { showYoutubeDialog = false }) {
                        Text("Cancel", color = TextSecondary)
                    }
                }
            },
        )
    }
}

@Composable
private fun YoutubeSubscribeCard(
    channelName: String,
    rewardCoins: Int,
    status: String,
    onClick: () -> Unit,
) {
    val badgeText = when (status) {
        "APPROVED" -> "CLAIMED"
        "PENDING" -> "PENDING"
        "REJECTED" -> "RETRY"
        else -> "+$rewardCoins COINS"
    }
    val badgeColor = when (status) {
        "APPROVED" -> EmeraldWin
        "PENDING" -> ChampionGold
        "REJECTED" -> CrimsonAlert
        else -> CrimsonAlert
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface,
        border = BorderStroke(
            width = 1.3.dp,
            brush = Brush.horizontalGradient(listOf(CrimsonAlert, NeonMagenta, BooyahFlameBright)),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("youtube_subscribe_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(CrimsonAlert.copy(alpha = 0.2f), Color(0xFF1D0733), CarbonSurface),
                    ),
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CrimsonAlert),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "YouTube Channel",
                    tint = TextPrimary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Subscribe & Get $rewardCoins Coins",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = TextPrimary,
                )
                Text(
                    text = when (status) {
                        "APPROVED" -> "$channelName • Verified & rewarded"
                        "PENDING" -> "$channelName • Verification pending"
                        else -> "$channelName • Tap to subscribe & claim"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            StatusPill(text = badgeText, color = badgeColor)
        }
    }
}

@Composable
private fun BannerMiniChip(
    topLabel: String,
    bottomLabel: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(6.dp),
        color = Color(0xFF1E0B38).copy(alpha = 0.92f),
        border = BorderStroke(1.dp, BooyahFlameBright.copy(alpha = 0.8f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = topLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.Bold),
                color = TextSecondary,
            )
            Text(
                text = bottomLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold),
                color = BooyahFlameBright,
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF280E4D), Color(0xFF150729))),
                )
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(BooyahFlame, BooyahFlameBright, BooyahFlameDark)),
                    shape = RoundedCornerShape(16.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = TextPrimary,
                modifier = Modifier.size(30.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ModePosterCard(
    mode: TournamentMode,
    matchCount: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardHeight: androidx.compose.ui.unit.Dp = 186.dp,
) {
    val accent = modeAccentColor(mode)
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
                .clip(RoundedCornerShape(16.dp))
                .border(
                    width = if (selected) 2.2.dp else 1.4.dp,
                    brush = Brush.linearGradient(
                        if (selected) listOf(NeonMagenta, BooyahFlameBright) else listOf(BooyahFlame, accent.copy(alpha = 0.7f)),
                    ),
                    shape = RoundedCornerShape(16.dp),
                )
                .clickable(onClick = onClick),
        ) {
            BundledImage(
                resId = modePosterDrawable(mode),
                contentDescription = mode.displayName,
                modifier = Modifier.fillMaxSize(),
            )
            // Dramatic purple-black bottom fade so labels stay razor crisp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Transparent,
                                0.5f to Color(0xFF15062B).copy(alpha = 0.25f),
                                1f to Color(0xFF0A0217).copy(alpha = 0.94f),
                            ),
                        ),
                    ),
            )

            // Bottom mode title + entry + white PLAY pill
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = mode.shortName.uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp,
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "₹${mode.defaultEntryFee} Entry",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChampionGold,
                            maxLines = 1,
                        )
                        if (matchCount > 0) {
                            Text(
                                text = "$matchCount Live",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldWin,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = TextPrimary,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "PLAY",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = ObsidianBg,
                            )
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = ObsidianBg,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }
            }
        }

        // Overlapping top-left "FairPlay : ON" badge matching the screenshot
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 6.dp, y = (-10).dp),
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFF1E37B8),
            border = BorderStroke(1.dp, Color(0xFF6B8BFF).copy(alpha = 0.7f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = EmeraldWin,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = "FairPlay : ON",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = TextPrimary,
                )
            }
        }
    }
}

@Composable
private fun EmptyMatchesCard(
    selectedMode: TournamentMode?,
    isAdmin: Boolean,
    onOpenAdminPanel: () -> Unit,
) {
    EsportsCard(
        borderColor = NeonBorderGlow.copy(alpha = 0.55f),
        containerColor = CarbonSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BundledImage(
                resId = R.drawable.img_empty_matches,
                contentDescription = stringResource(R.string.no_upcoming_matches_title),
                modifier = Modifier
                    .size(110.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.5.dp, BooyahFlame.copy(alpha = 0.7f), RoundedCornerShape(18.dp)),
            )
            Text(
                text = stringResource(R.string.no_upcoming_matches_title),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (selectedMode != null) {
                    "No ${selectedMode.displayName} matches scheduled yet. Try another mode or check back soon."
                } else {
                    stringResource(R.string.no_upcoming_matches_desc)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
            if (isAdmin) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onOpenAdminPanel,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BooyahFlame,
                        contentColor = TextPrimary,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("empty_state_add_match_button"),
                ) {
                    Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("SCHEDULE MATCH (ADMIN)", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun MatchCard(
    match: TournamentMatchEntity,
    participants: List<MatchParticipantEntity>,
    isJoined: Boolean,
    onJoinClick: () -> Unit,
) {
    val accent = modeAccentColor(match.modeEnum)
    val statusColor = matchStatusColor(match.statusEnum)
    var showJoinedPlayers by remember { mutableStateOf(false) }
    val canJoin = !isJoined &&
        match.slotsLeft > 0 &&
        (match.statusEnum == MatchStatus.UPCOMING || match.statusEnum == MatchStatus.LIVE)

    EsportsCard(
        borderColor = if (isJoined) EmeraldWin.copy(alpha = 0.65f) else NeonBorderGlow.copy(alpha = 0.55f),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
            ) {
                BundledImage(
                    resId = modePosterDrawable(match.modeEnum),
                    contentDescription = stringResource(R.string.cd_mode_banner),
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF1A0736).copy(alpha = 0.4f),
                                    CarbonSurface.copy(alpha = 0.96f),
                                ),
                            ),
                        ),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(text = match.modeEnum.shortName.uppercase(), color = accent)
                    StatusPill(text = match.statusEnum.label, color = statusColor)
                }
                Text(
                    text = match.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Map, contentDescription = null, tint = BooyahFlameBright, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(match.mapName, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = BooyahFlameBright, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(FormatUtil.formatShortDate(match.scheduledAtMillis), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = CarbonSurfaceHigh,
                        border = BorderStroke(1.dp, CarbonBorder),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("ENTRY FEE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${match.entryFee} Coins",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = NeonMagenta,
                                )
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1.7f),
                        shape = RoundedCornerShape(10.dp),
                        color = ChampionGold.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, ChampionGold.copy(alpha = 0.4f)),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("WINNING REWARD", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MilitaryTech, contentDescription = null, tint = ChampionGold, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = match.prizeSummary,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = ChampionGold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                SlotProgressBar(joined = match.joinedCount, maxSlots = match.maxSlots)

                if (isJoined && (match.roomId.isNotBlank() || match.roomPassword.isNotBlank())) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldWin.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.5f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = EmeraldWin, modifier = Modifier.size(18.dp))
                            Column {
                                Text("ROOM DETAILS UNLOCKED", style = MaterialTheme.typography.labelSmall, color = EmeraldWin)
                                Text(
                                    text = "ID: ${match.roomId.ifBlank { "Pending" }}  •  Pass: ${match.roomPassword.ifBlank { "Pending" }}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isJoined) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldWin.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.6f)),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldWin, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("JOINED", style = MaterialTheme.typography.labelLarge, color = EmeraldWin)
                            }
                        }
                    } else {
                        Button(
                            onClick = onJoinClick,
                            enabled = canJoin,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BooyahFlame,
                                contentColor = TextPrimary,
                                disabledContainerColor = CarbonSurfaceHigh,
                                disabledContentColor = TextSecondary,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("join_match_button_${match.id}"),
                        ) {
                            Text(
                                text = when {
                                    match.statusEnum == MatchStatus.COMPLETED -> "COMPLETED"
                                    match.statusEnum == MatchStatus.CANCELLED -> "CANCELLED"
                                    match.slotsLeft == 0 -> "SLOTS FULL"
                                    else -> "JOIN • ${match.entryFee} COINS"
                                },
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    if (participants.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showJoinedPlayers = !showJoinedPlayers },
                            border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("toggle_players_${match.id}"),
                        ) {
                            Icon(Icons.Rounded.Group, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${participants.size}", style = MaterialTheme.typography.labelLarge, color = TacticalCyan)
                            Icon(
                                imageVector = if (showJoinedPlayers) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Toggle joined players",
                                tint = TacticalCyan,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showJoinedPlayers && participants.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CarbonSurfaceHigh)
                            .border(1.dp, CarbonBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "JOINED PLAYERS (${participants.size} / ${match.maxSlots})",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalCyan,
                        )
                        HorizontalDivider(color = CarbonBorder)
                        participants.forEach { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(BooyahFlame.copy(alpha = 0.25f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("#${p.slotNumber}", style = MaterialTheme.typography.labelSmall, color = BooyahFlameBright)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(p.playerName, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary)
                                        Text("UID: ${p.freeFireUid}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                                if (p.isPaidOut) {
                                    Text(
                                        text = if (p.coinsAwarded > 0) "+${p.coinsAwarded} Coins" else "${p.kills} Kills",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ChampionGold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
