package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AnnouncementEntity
import com.example.data.AnnouncementPriority
import com.example.data.AppConfigEntity
import com.example.data.AppNotificationEntity
import com.example.data.BannerPreset
import com.example.data.CoinBucket
import com.example.data.DepositRequestEntity
import com.example.data.MatchParticipantEntity
import com.example.data.MatchStatus
import com.example.data.NotificationTarget
import com.example.data.ParticipantPayoutInput
import com.example.data.PaymentGatewayProvider
import com.example.data.PaymentStatus
import com.example.data.PromoCodeEntity
import com.example.data.TournamentMatchEntity
import com.example.data.TournamentMode
import com.example.data.UserEntity
import com.example.data.WithdrawalRequestEntity
import com.example.ui.FeedbackMessage
import com.example.ui.components.CoinValueBadge
import com.example.ui.components.EsportsCard
import com.example.ui.components.SlotProgressBar
import com.example.ui.components.StatusPill
import com.example.ui.components.matchStatusColor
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
import com.example.util.MobileNotificationHelper
import com.example.util.WhatsAppUtil

private data class AdminTabSpec(
    val title: String,
    val icon: ImageVector,
    val tag: String,
)

@Composable
fun AdminPanelScreen(
    appConfig: AppConfigEntity,
    matches: List<TournamentMatchEntity>,
    participantsByMatch: Map<Long, List<MatchParticipantEntity>>,
    users: List<UserEntity>,
    deposits: List<DepositRequestEntity>,
    withdrawals: List<WithdrawalRequestEntity>,
    announcements: List<AnnouncementEntity>,
    sentNotifications: List<AppNotificationEntity>,
    promoCodes: List<PromoCodeEntity>,
    pendingYoutubeClaims: List<UserEntity>,
    feedback: FeedbackMessage?,
    cloudSyncError: String? = null,
    unseenNewUserKeys: Set<String> = emptySet(),
    initialTab: Int = 0,
    appDownloadUrl: String = "",
    onSaveAppDownloadUrl: (String) -> Unit = {},
    onMarkUsersSeen: () -> Unit = {},
    onRefreshUsers: () -> Unit = {},
    onClearFeedback: () -> Unit,
    onBack: () -> Unit,
    onCreateMatch: (
        title: String,
        mode: TournamentMode,
        mapName: String,
        maxSlots: Int,
        scheduledAtMillis: Long,
        roomId: String,
        roomPassword: String,
        onDone: () -> Unit,
    ) -> Unit,
    onUpdateMatch: (TournamentMatchEntity, roomId: String, roomPassword: String, status: MatchStatus, onDone: () -> Unit) -> Unit,
    onDeleteMatch: (Long) -> Unit,
    onDistributeResults: (matchId: Long, payouts: List<ParticipantPayoutInput>, onDone: () -> Unit) -> Unit,
    onAdjustCoins: (userId: Long, amount: Int, isAdd: Boolean, bucket: CoinBucket, reason: String, onDone: () -> Unit) -> Unit,
    onApproveDeposit: (Long) -> Unit,
    onRejectDeposit: (Long) -> Unit,
    onApproveWithdrawal: (Long) -> Unit,
    onRejectWithdrawal: (Long) -> Unit,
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
    onCreateAnnouncement: (title: String, message: String, priority: AnnouncementPriority, onDone: () -> Unit) -> Unit,
    onToggleAnnouncement: (AnnouncementEntity) -> Unit,
    onDeleteAnnouncement: (Long) -> Unit,
    onSendNotification: (
        title: String,
        message: String,
        target: NotificationTarget,
        targetMatch: TournamentMatchEntity?,
        roomId: String,
        roomPassword: String,
        onDone: () -> Unit,
    ) -> Unit,
    onDeleteNotification: (Long) -> Unit,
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
    onMessage: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    // 7 Admin sections: 0=Matches, 1=Users, 2=Payments, 3=Settings, 4=Announcements, 5=Notifications, 6=Engage
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var matchesSubTab by remember { mutableIntStateOf(0) } // 0=Schedule & Manage, 1=Give Rewards
    var showCreateMatch by remember { mutableStateOf(false) }
    var matchToEdit by remember { mutableStateOf<TournamentMatchEntity?>(null) }
    var matchForResults by remember { mutableStateOf<TournamentMatchEntity?>(null) }
    var userToAdjust by remember { mutableStateOf<UserEntity?>(null) }
    var userSearch by remember { mutableStateOf("") }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback?.id) {
        feedback?.let { msg ->
            snackbarHostState.showSnackbar(msg.text)
            onClearFeedback()
        }
    }

    val pendingDeposits = deposits.count { it.status == PaymentStatus.PENDING.name }
    val pendingWithdrawals = withdrawals.count { it.status == PaymentStatus.PENDING.name }
    val newUsersCount = unseenNewUserKeys.size

    val tabs = remember(users.size, newUsersCount, pendingDeposits, pendingWithdrawals, pendingYoutubeClaims.size) {
        listOf(
            AdminTabSpec("Matches", Icons.Rounded.SportsEsports, "admin_tab_matches"),
            AdminTabSpec(
                if (newUsersCount > 0) "Users (${users.size}) • $newUsersCount NEW" else "Users (${users.size})",
                Icons.Rounded.People,
                "admin_tab_users",
            ),
            AdminTabSpec("Payments (${pendingDeposits + pendingWithdrawals})", Icons.Rounded.Payments, "admin_tab_payments"),
            AdminTabSpec("Settings", Icons.Rounded.Settings, "admin_tab_settings"),
            AdminTabSpec("Announce", Icons.Rounded.Campaign, "admin_tab_announcements"),
            AdminTabSpec("Notify", Icons.Rounded.NotificationsActive, "admin_tab_notifications"),
            AdminTabSpec(
                if (pendingYoutubeClaims.isNotEmpty()) "Engage (${pendingYoutubeClaims.size})" else "Engage",
                Icons.Rounded.AutoAwesome,
                "admin_tab_engage",
            ),
        )
    }

    val filteredUsers = remember(users, userSearch) {
        if (userSearch.isBlank()) users else users.filter {
            it.name.contains(userSearch, ignoreCase = true) ||
                it.email.contains(userSearch, ignoreCase = true) ||
                it.freeFireUid.contains(userSearch, ignoreCase = true) ||
                it.phone.contains(userSearch, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = CarbonSurfaceHigh,
                    contentColor = if (feedback?.isError == true) CrimsonAlert else EmeraldWin,
                    shape = RoundedCornerShape(12.dp),
                )
            }
        },
    ) { scaffoldPadding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(scaffoldPadding)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CarbonSurface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ADMIN PANEL", style = MaterialTheme.typography.titleLarge, color = TacticalCyan)
                        StatusPill("LIVE", EmeraldWin)
                    }
                    Text(
                        "${users.size} Users • ${matches.size} Matches • ${pendingDeposits + pendingWithdrawals} Pending",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
            }
            if (activeTab == 0) {
                Button(
                    onClick = { showCreateMatch = true },
                    colors = ButtonDefaults.buttonColors(containerColor = BooyahFlame, contentColor = TextPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .padding(end = 8.dp)
                        .testTag("admin_new_match_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("MATCH", style = MaterialTheme.typography.labelLarge)
                }
            } else if (activeTab == 1) {
                IconButton(
                    onClick = onRefreshUsers,
                    modifier = Modifier.testTag("admin_refresh_users_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh users from cloud",
                        tint = TacticalCyan,
                    )
                }
            }
        }

        // Scrollable 6-Tab Navigation Strip
        Surface(
            color = CarbonSurface,
            border = BorderStroke(1.dp, CarbonBorder),
        ) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(tabs) { index, tab ->
                    val selected = index == activeTab
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { activeTab = index }
                            .testTag(tab.tag),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) TacticalCyan else Color.Transparent,
                        border = BorderStroke(1.dp, if (selected) TacticalCyan else CarbonBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.title,
                                tint = if (selected) ObsidianBg else TextSecondary,
                                modifier = Modifier.size(17.dp),
                            )
                            Text(
                                text = tab.title,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) ObsidianBg else TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        if (newUsersCount > 0 && activeTab != 1) {
            val latestNewUser = users.firstOrNull { MobileNotificationHelper.userStableKey(it) in unseenNewUserKeys }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                color = EmeraldWin.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.7f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (newUsersCount == 1) "NEW USER JOINED!" else "$newUsersCount NEW USERS JOINED!",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldWin,
                        )
                        Text(
                            text = latestNewUser?.let { "${it.name} (${it.email})" } ?: "Tap View to see new players.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                        )
                    }
                    Button(
                        onClick = { activeTab = 1 },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_view_new_users_button"),
                    ) {
                        Text("VIEW", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (activeTab) {
                // 1. MATCHES (Schedule & Manage + Give Rewards)
                0 -> {
                    item(key = "matches_subtabs") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CarbonSurface,
                            border = BorderStroke(1.dp, CarbonBorder),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SubTabButton(
                                    label = "Add & Manage (${matches.size})",
                                    selected = matchesSubTab == 0,
                                    accent = BooyahFlame,
                                    onClick = { matchesSubTab = 0 },
                                    modifier = Modifier.weight(1f),
                                )
                                SubTabButton(
                                    label = "Give Rewards",
                                    selected = matchesSubTab == 1,
                                    accent = ChampionGold,
                                    onClick = { matchesSubTab = 1 },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    if (matches.isEmpty()) {
                        item(key = "admin_no_matches") {
                            EsportsCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text("No matches scheduled yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        "Tap + MATCH above to choose one of the 5 modes, pick exact date & time, and publish live.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                    Button(
                                        onClick = { showCreateMatch = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = BooyahFlame, contentColor = TextPrimary),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text("ADD FIRST MATCH")
                                    }
                                }
                            }
                        }
                    } else if (matchesSubTab == 0) {
                        items(matches, key = { "am_${it.id}" }) { match ->
                            val participants = participantsByMatch[match.id].orEmpty()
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(match.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                            Text("${match.modeEnum.displayName} • ${match.mapName} • Entry: ${match.entryFee}", style = MaterialTheme.typography.labelSmall, color = ChampionGold)
                                            Text(FormatUtil.formatDateTime(match.scheduledAtMillis), style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                                        }
                                        StatusPill(text = match.statusEnum.label, color = matchStatusColor(match.statusEnum))
                                    }
                                    SlotProgressBar(joined = match.joinedCount, maxSlots = match.maxSlots)
                                    Text(
                                        text = "Room: ${match.roomId.ifBlank { "Not set" }}  |  Pass: ${match.roomPassword.ifBlank { "Not set" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = { matchToEdit = match },
                                            border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.6f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp),
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("ROOM / STATUS", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                                        }
                                        Button(
                                            onClick = { matchForResults = match },
                                            colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = ObsidianBg),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("admin_results_button_${match.id}"),
                                        ) {
                                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("REWARDS (${participants.size})", style = MaterialTheme.typography.labelSmall)
                                        }
                                        IconButton(onClick = { onDeleteMatch(match.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete match", tint = CrimsonAlert)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Dedicated Give Rewards View
                        item(key = "rewards_hint") {
                            Text(
                                "Select a match below to record placements, kills, and distribute winning coins straight to players' withdrawable wallets.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        items(matches, key = { "rw_${it.id}" }) { match ->
                            val participants = participantsByMatch[match.id].orEmpty()
                            val paidCount = participants.count { it.isPaidOut }
                            EsportsCard(borderColor = ChampionGold.copy(alpha = 0.45f)) {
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
                                            Text(match.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                            Text("${match.modeEnum.displayName} • ${match.prizeSummary}", style = MaterialTheme.typography.labelSmall, color = ChampionGold)
                                            Text("${participants.size} joined • $paidCount rewarded", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                        StatusPill(text = match.statusEnum.label, color = matchStatusColor(match.statusEnum))
                                    }
                                    Button(
                                        onClick = { matchForResults = match },
                                        colors = ButtonDefaults.buttonColors(containerColor = ChampionGold, contentColor = ObsidianBg),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                    ) {
                                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (paidCount > 0) "EDIT / RE-SEND REWARDS" else "ENTER RESULTS & GIVE COINS",
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. USERS
                1 -> {
                    if (!cloudSyncError.isNullOrBlank()) {
                        item(key = "users_sync_error") {
                            EsportsCard(borderColor = CrimsonAlert.copy(alpha = 0.7f)) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "CLOUD SYNC ISSUE",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = CrimsonAlert,
                                    )
                                    Text(
                                        text = cloudSyncError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                    )
                                    OutlinedButton(
                                        onClick = onRefreshUsers,
                                        border = BorderStroke(1.dp, CrimsonAlert),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("admin_retry_users_sync_button"),
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("RETRY SERVER SYNC", color = CrimsonAlert)
                                    }
                                }
                            }
                        }
                    }
                    if (newUsersCount > 0) {
                        item(key = "users_new_banner") {
                            EsportsCard(borderColor = EmeraldWin.copy(alpha = 0.75f)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "$newUsersCount NEW PLAYER${if (newUsersCount == 1) "" else "S"} ARRIVED!",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = EmeraldWin,
                                        )
                                        Text(
                                            text = "Highlighted with a NEW badge below.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onMarkUsersSeen,
                                        border = BorderStroke(1.dp, EmeraldWin),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("admin_mark_users_seen_button"),
                                    ) {
                                        Text("MARK SEEN", color = EmeraldWin, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                    item(key = "users_summary") {
                        val totalCoinsInApp = users.sumOf { it.totalBalance }
                        val totalWinsInApp = users.sumOf { it.totalWins }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CoinValueBadge(users.size, "Total Users", TacticalCyan, Modifier.weight(1f))
                            CoinValueBadge(totalCoinsInApp, "Total Coins", ChampionGold, Modifier.weight(1f))
                            CoinValueBadge(totalWinsInApp, "Total Wins", EmeraldWin, Modifier.weight(1f))
                        }
                    }
                    item(key = "user_search") {
                        OutlinedTextField(
                            value = userSearch,
                            onValueChange = { userSearch = it },
                            label = { Text("Search users by IGN, Email, Phone, or FF UID") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
                            trailingIcon = {
                                if (userSearch.isNotBlank()) {
                                    IconButton(onClick = { userSearch = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TextSecondary)
                                    }
                                }
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TacticalCyan,
                                unfocusedBorderColor = CarbonBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedContainerColor = CarbonSurface,
                                unfocusedContainerColor = CarbonSurface,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (filteredUsers.isEmpty()) {
                        item(key = "users_empty") {
                            EsportsCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = if (users.isEmpty()) "No registered accounts yet" else "No matching users found",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = if (users.isEmpty()) {
                                            "Every player who signs in with Google on any phone will appear here instantly."
                                        } else {
                                            "Try clearing your search filter."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredUsers, key = { "au_${it.id}" }) { user ->
                            val isUnseenNew = MobileNotificationHelper.userStableKey(user) in unseenNewUserKeys
                            val isRecent24h = !user.isAdmin && (System.currentTimeMillis() - user.createdAt) in 0L..(24L * 60L * 60L * 1000L)
                            val showNewBadge = isUnseenNew || isRecent24h
                            EsportsCard(
                                borderColor = when {
                                    user.isAdmin -> TacticalCyan.copy(alpha = 0.5f)
                                    showNewBadge -> EmeraldWin.copy(alpha = 0.7f)
                                    else -> CarbonBorder
                                },
                            ) {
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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(
                                                user.name,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = TextPrimary,
                                            )
                                            StatusPill(
                                                text = if (user.isAdmin) "ADMIN" else "PLAYER",
                                                color = if (user.isAdmin) TacticalCyan else BooyahFlame,
                                            )
                                            if (showNewBadge) {
                                                StatusPill(
                                                    text = "NEW",
                                                    color = EmeraldWin,
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Ref: ${user.referralCode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ChampionGold,
                                        )
                                    }
                                    Text(
                                        "${user.email} • UID: ${user.freeFireUid}" +
                                            if (user.phone.isNotBlank()) " • ${user.phone}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                    Text(
                                        "Joined: ${FormatUtil.formatDateTime(user.createdAt)} • Matches: ${user.matchesJoined} • Kills: ${user.totalKills}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        CoinValueBadge(user.depositBalance, "Deposit", TacticalCyan, Modifier.weight(1f))
                                        CoinValueBadge(user.winningBalance, "Winning", EmeraldWin, Modifier.weight(1f))
                                        CoinValueBadge(user.totalBalance, "Total", ChampionGold, Modifier.weight(1f))
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                onAdjustCoins(user.id, 10, true, CoinBucket.DEPOSIT, "Admin quick +10 bonus") {}
                                            },
                                            border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.7f)),
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Text("+10", color = EmeraldWin, style = MaterialTheme.typography.labelMedium)
                                        }
                                        Button(
                                            onClick = { userToAdjust = user },
                                            colors = ButtonDefaults.buttonColors(containerColor = BooyahFlame, contentColor = TextPrimary),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("admin_adjust_coins_${user.id}"),
                                        ) {
                                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("ADD / DEDUCT", style = MaterialTheme.typography.labelMedium)
                                        }
                                        if (user.phone.filter(Char::isDigit).length >= 10) {
                                            OutlinedButton(
                                                onClick = {
                                                    WhatsAppUtil.openWhatsAppChat(
                                                        context = context,
                                                        rawNumber = user.phone,
                                                        fallbackNumber = user.phone,
                                                        message = "Hi ${user.name}, message from Booyah Arena Admin.",
                                                        onError = onMessage,
                                                    )
                                                },
                                                border = BorderStroke(1.dp, EmeraldWin.copy(alpha = 0.7f)),
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Icon(Icons.Rounded.Chat, contentDescription = "WhatsApp player", tint = EmeraldWin, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item(key = "users_storage_note") {
                        Text(
                            text = "LIVE CLOUD SYNC • Every player who signs in with Google on any phone appears here in real time.",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldWin,
                        )
                    }
                }

                // 3. PAYMENTS (Withdrawals & Deposits)
                2 -> {
                    item(key = "wd_header") {
                        Text("WITHDRAWAL REQUESTS ($pendingWithdrawals Pending)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldWin)
                    }
                    if (withdrawals.isEmpty()) {
                        item(key = "no_wds") { Text("No withdrawal requests yet.", style = MaterialTheme.typography.bodySmall, color = TextSecondary) }
                    } else {
                        items(withdrawals, key = { "aw_${it.id}" }) { wd ->
                            val status = PaymentStatus.fromName(wd.status)
                            EsportsCard {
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
                                            Text("${wd.userName} • ₹${wd.amount}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                            Text("Send to UPI: ${wd.userUpiId}", style = MaterialTheme.typography.labelSmall, color = EmeraldWin)
                                            Text(FormatUtil.formatDateTime(wd.createdAt), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                        StatusPill(status.label, paymentStatusColor(status))
                                    }
                                    if (status == PaymentStatus.PENDING) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onApproveWithdrawal(wd.id) },
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp),
                                            ) {
                                                Text("MARK PAID")
                                            }
                                            OutlinedButton(
                                                onClick = { onRejectWithdrawal(wd.id) },
                                                border = BorderStroke(1.dp, CrimsonAlert),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp),
                                            ) {
                                                Text("REJECT & REFUND", color = CrimsonAlert)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "dep_header") {
                        Spacer(Modifier.height(8.dp))
                        Text("DEPOSIT REQUESTS ($pendingDeposits Pending)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TacticalCyan)
                    }
                    if (deposits.isEmpty()) {
                        item(key = "no_deps") { Text("No deposit requests yet.", style = MaterialTheme.typography.bodySmall, color = TextSecondary) }
                    } else {
                        items(deposits, key = { "ad_${it.id}" }) { dep ->
                            val status = PaymentStatus.fromName(dep.status)
                            EsportsCard {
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
                                            Text("${dep.userName} • ₹${dep.amount}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                            val isRzp = dep.upiIdUsed.equals("Razorpay", ignoreCase = true)
                                            val refLabel = if (isRzp) "Payment ID" else "UTR"
                                            Text("$refLabel: ${dep.utrNumber} • Via: ${dep.upiIdUsed}", style = MaterialTheme.typography.labelSmall, color = ChampionGold)
                                            Text(FormatUtil.formatDateTime(dep.createdAt), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                        StatusPill(status.label, paymentStatusColor(status))
                                    }
                                    if (status == PaymentStatus.PENDING) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onApproveDeposit(dep.id) },
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldWin, contentColor = ObsidianBg),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp),
                                            ) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("APPROVE")
                                            }
                                            OutlinedButton(
                                                onClick = { onRejectDeposit(dep.id) },
                                                border = BorderStroke(1.dp, CrimsonAlert),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp),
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
                    }
                }

                // 4. SETTINGS (UPI, Banner, Referrals, Limits, Maintenance)
                3 -> adminSettingsSection(
                    appConfig = appConfig,
                    totalUsers = users.size,
                    totalMatches = matches.size,
                    appDownloadUrl = appDownloadUrl,
                    onSaveAppDownloadUrl = onSaveAppDownloadUrl,
                    onSaveSettings = onSaveSettings,
                    onMessage = onMessage,
                )

                // 5. ANNOUNCEMENTS
                4 -> adminAnnouncementsSection(
                    announcements = announcements,
                    onCreate = onCreateAnnouncement,
                    onToggle = onToggleAnnouncement,
                    onDelete = onDeleteAnnouncement,
                )

                // 6. NOTIFICATIONS (All Users OR Registered Match Players for Room ID/Pass)
                5 -> adminNotificationsSection(
                    matches = matches,
                    participantsByMatch = participantsByMatch,
                    sentNotifications = sentNotifications,
                    onSend = onSendNotification,
                    onDelete = onDeleteNotification,
                )

                // 7. ENGAGE (Daily Streak Bonus, Flash Offer Strip & Gift/Promo Codes)
                6 -> adminEngageSection(
                    appConfig = appConfig,
                    promoCodes = promoCodes,
                    pendingYoutubeClaims = pendingYoutubeClaims,
                    onSaveEngageSettings = onSaveEngageSettings,
                    onSaveYoutubeSettings = onSaveYoutubeSettings,
                    onApproveYoutubeClaim = onApproveYoutubeClaim,
                    onRejectYoutubeClaim = onRejectYoutubeClaim,
                    onCreatePromoCode = onCreatePromoCode,
                    onTogglePromoCode = onTogglePromoCode,
                    onDeletePromoCode = onDeletePromoCode,
                    onBroadcastQuickAlert = { title, msg ->
                        onSendNotification(title, msg, NotificationTarget.ALL_USERS, null, "", "") {}
                    },
                )
            }
        }
    }

    if (showCreateMatch) {
        CreateMatchDialog(
            onDismiss = { showCreateMatch = false },
            onCreate = { title, mode, mapName, slots, scheduled, roomId, roomPass ->
                onCreateMatch(title, mode, mapName, slots, scheduled, roomId, roomPass) {
                    showCreateMatch = false
                }
            },
        )
    }

    matchToEdit?.let { match ->
        EditMatchDialog(
            match = match,
            onDismiss = { matchToEdit = null },
            onSave = { roomId, roomPass, status ->
                onUpdateMatch(match, roomId, roomPass, status) {
                    matchToEdit = null
                }
            },
        )
    }

    matchForResults?.let { match ->
        MatchResultsDialog(
            match = match,
            participants = participantsByMatch[match.id].orEmpty(),
            onDismiss = { matchForResults = null },
            onSubmit = { payouts ->
                onDistributeResults(match.id, payouts) {
                    matchForResults = null
                }
            },
        )
    }

    userToAdjust?.let { user ->
        AdjustUserCoinsDialog(
            user = user,
            onDismiss = { userToAdjust = null },
            onConfirm = { amount, isAdd, bucket, reason ->
                onAdjustCoins(user.id, amount, isAdd, bucket, reason) {
                    userToAdjust = null
                }
            },
        )
    }
    }
}

@Composable
private fun SubTabButton(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeTextColor = if (accent == ChampionGold || accent == TacticalCyan || accent == EmeraldWin) ObsidianBg else TextPrimary
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) accent else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (selected) activeTextColor else TextSecondary,
            maxLines = 1,
        )
    }
}
