package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FirestoreBooyahRepository
import com.example.data.signOutGoogle
import com.example.ui.BooyahViewModel
import com.example.ui.MainTab
import com.example.ui.components.BooyahTopBar
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.NotificationsDialog
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReferralScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.BooyahArenaTheme
import com.example.ui.theme.BooyahFlame
import com.example.ui.theme.BooyahFlameBright
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceHigh
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.MobileNotificationHelper
import com.example.util.RazorpayHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private data class NavItemSpec(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val NAV_ITEMS = listOf(
    NavItemSpec(MainTab.LEADERBOARD, R.string.nav_leaderboard, Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_leaderboard"),
    NavItemSpec(MainTab.MATCHES, R.string.nav_matches, Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports, "nav_matches"),
    NavItemSpec(MainTab.WALLET, R.string.nav_wallet, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_wallet"),
    NavItemSpec(MainTab.PROFILE, R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
    NavItemSpec(MainTab.REFERRAL, R.string.nav_referral, Icons.Rounded.CardGiftcard, Icons.Outlined.CardGiftcard, "nav_referral"),
)

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {

    private var activeViewModel: BooyahViewModel? = null
    private var pendingOpenAdminUsers by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MobileNotificationHelper.ensureChannels(applicationContext)
        if (intent?.getBooleanExtra(MobileNotificationHelper.EXTRA_OPEN_ADMIN_USERS, false) == true) {
            pendingOpenAdminUsers = true
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            BooyahArenaTheme {
                AppNavigation(
                    onBindViewModel = { vm -> activeViewModel = vm },
                    onStartRazorpayPayment = ::launchRazorpayCheckout,
                    openAdminUsersRequested = pendingOpenAdminUsers,
                    onOpenAdminUsersConsumed = { pendingOpenAdminUsers = false },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(MobileNotificationHelper.EXTRA_OPEN_ADMIN_USERS, false)) {
            pendingOpenAdminUsers = true
        }
    }

    private fun launchRazorpayCheckout(amountInr: Int): Boolean {
        val vm = activeViewModel ?: return false
        val user = vm.currentUser.value ?: return false
        if (!vm.prepareRazorpayDeposit(amountInr)) return false
        val result = RazorpayHelper.openCheckout(
            activity = this,
            user = user,
            amountInr = amountInr,
            appConfig = vm.appConfig.value,
        )
        return result.fold(
            onSuccess = { true },
            onFailure = { error ->
                vm.onRazorpayPaymentError(error.message ?: "Could not open Razorpay Checkout.")
                false
            },
        )
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        activeViewModel?.onRazorpayPaymentSuccess(
            paymentId = razorpayPaymentId,
            orderId = paymentData?.orderId,
        )
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        val message = RazorpayHelper.parseErrorMessage(code, response)
        activeViewModel?.onRazorpayPaymentError(message)
    }
}

@Composable
private fun AppNavigation(
    onBindViewModel: (BooyahViewModel?) -> Unit,
    onStartRazorpayPayment: (Int) -> Boolean,
    openAdminUsersRequested: Boolean,
    onOpenAdminUsersConsumed: () -> Unit,
) {
    val auth = remember { Firebase.auth }
    val firebaseUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val currentUser = firebaseUser

    if (currentUser == null) {
        LaunchedEffect(Unit) { onBindViewModel(null) }
        AuthScreen(onAuthSuccess = { })
    } else {
        val uid = currentUser.uid
        key(uid) {
            val vm: BooyahViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        BooyahViewModel(
                            repository = FirestoreBooyahRepository(db),
                            currentUserId = uid,
                            appContext = app.applicationContext,
                        )
                    }
                },
            )
            DisposableEffect(vm) {
                onBindViewModel(vm)
                onDispose { onBindViewModel(null) }
            }
            BooyahArenaApp(
                viewModel = vm,
                onStartRazorpayPayment = onStartRazorpayPayment,
                openAdminUsersRequested = openAdminUsersRequested,
                onOpenAdminUsersConsumed = onOpenAdminUsersConsumed,
            )
        }
    }
}

@Composable
private fun BooyahArenaApp(
    viewModel: BooyahViewModel,
    onStartRazorpayPayment: (Int) -> Boolean,
    openAdminUsersRequested: Boolean,
    onOpenAdminUsersConsumed: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val isProfileReady by viewModel.isProfileReady.collectAsStateWithLifecycle()
    val profileSyncError by viewModel.profileSyncError.collectAsStateWithLifecycle()
    val cloudSyncError by viewModel.cloudSyncError.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val showAdminPanel by viewModel.showAdminPanel.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val matches by viewModel.matches.collectAsStateWithLifecycle()
    val participantsByMatch by viewModel.participantsByMatch.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboard.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val allDeposits by viewModel.allDeposits.collectAsStateWithLifecycle()
    val allWithdrawals by viewModel.allWithdrawals.collectAsStateWithLifecycle()
    val allAnnouncements by viewModel.allAnnouncements.collectAsStateWithLifecycle()
    val activeAnnouncements by viewModel.activeAnnouncements.collectAsStateWithLifecycle()
    val allNotifications by viewModel.allNotifications.collectAsStateWithLifecycle()
    val allPromoCodes by viewModel.allPromoCodes.collectAsStateWithLifecycle()
    val pendingYoutubeClaims by viewModel.pendingYoutubeClaims.collectAsStateWithLifecycle()
    val userNotifications by viewModel.userNotifications.collectAsStateWithLifecycle()
    val readNotificationIds by viewModel.readNotificationIds.collectAsStateWithLifecycle()
    val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val userTransactions by viewModel.userTransactions.collectAsStateWithLifecycle()
    val userDeposits by viewModel.userDeposits.collectAsStateWithLifecycle()
    val userWithdrawals by viewModel.userWithdrawals.collectAsStateWithLifecycle()
    val referredUsers by viewModel.referredUsers.collectAsStateWithLifecycle()
    val referralRecords by viewModel.referralRecords.collectAsStateWithLifecycle()
    val pendingCounts by viewModel.pendingCounts.collectAsStateWithLifecycle()
    val depositReceipt by viewModel.depositReceipt.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val unseenNewUserKeys by viewModel.unseenNewUserKeys.collectAsStateWithLifecycle()
    val adminInitialTab by viewModel.adminInitialTab.collectAsStateWithLifecycle()
    val appDownloadUrl by viewModel.appDownloadUrl.collectAsStateWithLifecycle()

    var showNotificationsDialog by remember { mutableStateOf(false) }
    var askedNotifPermission by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.showInfo("Mobile notifications ON! You'll get live Room IDs & alerts.")
        } else {
            viewModel.showInfo("Turn on notifications in Profile anytime for live alerts.")
        }
    }

    LaunchedEffect(currentUser?.id) {
        if (currentUser != null && !askedNotifPermission) {
            askedNotifPermission = true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !MobileNotificationHelper.hasNotificationPermission(context)
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(openAdminUsersRequested, currentUser?.isAdmin) {
        if (openAdminUsersRequested && currentUser?.isAdmin == true) {
            viewModel.openAdminPanel(initialTab = 1)
            onOpenAdminUsersConsumed()
        }
    }

    LaunchedEffect(feedback?.id) {
        feedback?.let { msg ->
            snackbarHostState.showSnackbar(msg.text)
            viewModel.clearFeedback()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        val user = currentUser
        if (!isProfileReady) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(color = BooyahFlame, modifier = Modifier.size(36.dp))
                    Text("Syncing your profile...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        } else if (user == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "CLOUD SYNC FAILED",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrimsonAlert,
                    )
                    Text(
                        text = profileSyncError ?: cloudSyncError ?: "Could not load your profile from the cloud. Check your internet connection and retry.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = viewModel::retryProfileSync,
                        colors = ButtonDefaults.buttonColors(containerColor = BooyahFlame, contentColor = TextPrimary),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("retry_profile_sync_button"),
                    ) {
                        Text("RETRY SYNC")
                    }
                    OutlinedButton(
                        onClick = { signOutGoogle(credentialManager, scope) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sync_error_sign_out_button"),
                    ) {
                        Text("SIGN OUT", color = TextPrimary)
                    }
                }
            }
        } else if (showAdminPanel && user.isAdmin) {
            AdminPanelScreen(
                appConfig = appConfig,
                matches = matches,
                participantsByMatch = participantsByMatch,
                users = allUsers,
                deposits = allDeposits,
                withdrawals = allWithdrawals,
                announcements = allAnnouncements,
                sentNotifications = allNotifications,
                promoCodes = allPromoCodes,
                pendingYoutubeClaims = pendingYoutubeClaims,
                feedback = feedback,
                cloudSyncError = cloudSyncError,
                unseenNewUserKeys = unseenNewUserKeys,
                initialTab = adminInitialTab,
                appDownloadUrl = appDownloadUrl,
                onSaveAppDownloadUrl = viewModel::saveAppDownloadUrl,
                onMarkUsersSeen = viewModel::markAllNewUsersSeen,
                onRefreshUsers = viewModel::refreshAdminUsers,
                onClearFeedback = viewModel::clearFeedback,
                onBack = viewModel::closeAdminPanel,
                onCreateMatch = viewModel::createMatch,
                onUpdateMatch = viewModel::updateMatch,
                onDeleteMatch = viewModel::deleteMatch,
                onDistributeResults = viewModel::distributeResults,
                onAdjustCoins = viewModel::adjustCoins,
                onApproveDeposit = viewModel::approveDeposit,
                onRejectDeposit = viewModel::rejectDeposit,
                onApproveWithdrawal = viewModel::approveWithdrawal,
                onRejectWithdrawal = viewModel::rejectWithdrawal,
                onSaveSettings = viewModel::updateAppSettings,
                onCreateAnnouncement = viewModel::createAnnouncement,
                onToggleAnnouncement = viewModel::toggleAnnouncement,
                onDeleteAnnouncement = viewModel::deleteAnnouncement,
                onSendNotification = viewModel::sendNotification,
                onDeleteNotification = viewModel::deleteNotification,
                onSaveEngageSettings = viewModel::updateEngageSettings,
                onSaveYoutubeSettings = viewModel::updateYoutubeSettings,
                onApproveYoutubeClaim = viewModel::approveYoutubeClaim,
                onRejectYoutubeClaim = viewModel::rejectYoutubeClaim,
                onCreatePromoCode = viewModel::createPromoCode,
                onTogglePromoCode = viewModel::togglePromoCode,
                onDeletePromoCode = viewModel::deletePromoCode,
                onMessage = viewModel::showInfo,
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = ObsidianBg,
                    contentWindowInsets = WindowInsets.safeDrawing,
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
                    topBar = {
                        BooyahTopBar(
                            playerName = user.name,
                            totalCoins = user.totalBalance,
                            isAdmin = user.isAdmin,
                            unreadNotifications = unreadNotificationsCount,
                            onNotificationsClick = {
                                showNotificationsDialog = true
                            },
                            onWalletClick = { viewModel.selectTab(MainTab.WALLET) },
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                                    .background(Color(0xFF140926))
                                    .border(
                                        width = 1.6.dp,
                                        brush = Brush.horizontalGradient(
                                            listOf(BooyahFlame, NeonMagenta, BooyahFlameBright, BooyahFlame),
                                        ),
                                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                                    ),
                            ) {
                                NavigationBar(
                                    containerColor = Color.Transparent,
                                    contentColor = TextPrimary,
                                    tonalElevation = 0.dp,
                                ) {
                                    NAV_ITEMS.forEach { item ->
                                        val selected = item.tab == selectedTab
                                        val label = stringResource(item.labelRes)
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(item.tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = label,
                                                    modifier = Modifier.size(23.dp),
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = TextPrimary,
                                                selectedTextColor = BooyahFlameBright,
                                                indicatorColor = BooyahFlame,
                                                unselectedIconColor = TextSecondary,
                                                unselectedTextColor = TextSecondary,
                                            ),
                                            modifier = Modifier.testTag(item.testTag),
                                        )
                                    }
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = CarbonSurface,
                                contentColor = TextPrimary,
                            ) {
                                NAV_ITEMS.forEach { item ->
                                    val selected = item.tab == selectedTab
                                    val label = stringResource(item.labelRes)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(item.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = label,
                                            )
                                        },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = TextPrimary,
                                            selectedTextColor = BooyahFlameBright,
                                            indicatorColor = BooyahFlame,
                                            unselectedIconColor = TextSecondary,
                                            unselectedTextColor = TextSecondary,
                                        ),
                                        modifier = Modifier.testTag(item.testTag),
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .weight(1f),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 720.dp),
                            ) {
                                when (selectedTab) {
                                    MainTab.LEADERBOARD -> LeaderboardScreen(
                                        leaderboard = leaderboard,
                                        currentUserId = user.id,
                                    )
                                    MainTab.MATCHES -> MatchesScreen(
                                        currentUser = user,
                                        appConfig = appConfig,
                                        activeAnnouncements = activeAnnouncements,
                                        matches = matches,
                                        participantsByMatch = participantsByMatch,
                                        onSubmitYoutubeClaim = viewModel::submitYoutubeClaim,
                                        onMessage = viewModel::showInfo,
                                        onJoinMatch = viewModel::joinMatch,
                                        onOpenWallet = { viewModel.selectTab(MainTab.WALLET) },
                                        onOpenLeaderboard = { viewModel.selectTab(MainTab.LEADERBOARD) },
                                        onOpenAdminPanel = { viewModel.openAdminPanel(0) },
                                    )
                                    MainTab.WALLET -> WalletScreen(
                                        currentUser = user,
                                        appConfig = appConfig,
                                        transactions = userTransactions,
                                        deposits = userDeposits,
                                        withdrawals = userWithdrawals,
                                        depositReceipt = depositReceipt,
                                        onDismissDepositReceipt = viewModel::dismissDepositReceipt,
                                        onPayWithRazorpay = onStartRazorpayPayment,
                                        onInstantDepositConfirmed = viewModel::completeInstantUpiDeposit,
                                        onSubmitDeposit = viewModel::submitDeposit,
                                        onSubmitWithdrawal = viewModel::submitWithdrawal,
                                        onRedeemPromoCode = viewModel::redeemPromoCode,
                                        onMessage = viewModel::showInfo,
                                    )
                                    MainTab.PROFILE -> ProfileScreen(
                                        currentUser = user,
                                        supportContact = appConfig.supportContact,
                                        appDownloadUrl = appDownloadUrl,
                                        pendingDepositsCount = pendingCounts.first,
                                        pendingWithdrawalsCount = pendingCounts.second,
                                        onUpdateProfile = viewModel::updateProfile,
                                        onOpenAdminPanel = { viewModel.openAdminPanel(0) },
                                        onSignOut = {
                                            viewModel.closeAdminPanel()
                                            signOutGoogle(credentialManager, scope)
                                        },
                                    )
                                    MainTab.REFERRAL -> ReferralScreen(
                                        currentUser = user,
                                        referredUsers = referredUsers,
                                        referralRecords = referralRecords,
                                        referralRewardCoins = appConfig.referralRewardCoins,
                                        appDownloadUrl = appDownloadUrl,
                                        onCodeCopied = { viewModel.showInfo("Referral code copied: ${user.referralCode}") },
                                        onApplyReferralCode = viewModel::applyReferralCode,
                                        onClaimReferralBonus = viewModel::claimReferralBonus,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (showNotificationsDialog) {
                NotificationsDialog(
                    notifications = userNotifications,
                    readIds = readNotificationIds,
                    onDismiss = {
                        viewModel.markAllNotificationsRead()
                        showNotificationsDialog = false
                    },
                )
            }
        }
    }
}
