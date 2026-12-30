package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AnnouncementEntity
import com.example.data.AnnouncementPriority
import com.example.data.AppConfigEntity
import com.example.data.AppNotificationEntity
import com.example.data.BannerPreset
import com.example.data.CoinBucket
import com.example.data.DEFAULT_PAYEE_NAME
import com.example.data.DEFAULT_SUPPORT_WHATSAPP
import com.example.data.DEFAULT_UPI_ID
import com.example.data.DepositRequestEntity
import com.example.data.FirestoreBooyahRepository
import com.example.data.FsReferralRecord
import com.example.data.MatchParticipantEntity
import com.example.data.MatchStatus
import com.example.data.NotificationTarget
import com.example.data.ParticipantPayoutInput
import com.example.data.PaymentGatewayProvider
import com.example.data.PromoCodeEntity
import com.example.data.TournamentMatchEntity
import com.example.data.TournamentMode
import com.example.data.UserEntity
import com.example.data.WalletTransactionEntity
import com.example.data.WithdrawalRequestEntity
import com.example.util.MobileNotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MainTab(val route: String) {
    LEADERBOARD("leaderboard"),
    MATCHES("matches"),
    WALLET("wallet"),
    PROFILE("profile"),
    REFERRAL("referral"),
}

data class FeedbackMessage(
    val text: String,
    val isError: Boolean = false,
    val id: Long = System.nanoTime(),
)

data class DepositSuccessReceipt(
    val amount: Int,
    val referenceId: String,
    val paidVia: String,
)

@OptIn(ExperimentalCoroutinesApi::class)
class BooyahViewModel(
    private val repository: FirestoreBooyahRepository,
    private val currentUserId: String,
    private val appContext: Context? = null,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(MainTab.MATCHES)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _showAdminPanel = MutableStateFlow(false)
    val showAdminPanel: StateFlow<Boolean> = _showAdminPanel.asStateFlow()

    private val _adminInitialTab = MutableStateFlow(0)
    val adminInitialTab: StateFlow<Int> = _adminInitialTab.asStateFlow()

    private val _unseenNewUserKeys = MutableStateFlow<Set<String>>(emptySet())
    val unseenNewUserKeys: StateFlow<Set<String>> = _unseenNewUserKeys.asStateFlow()

    private val _feedback = MutableStateFlow<FeedbackMessage?>(null)
    val feedback: StateFlow<FeedbackMessage?> = _feedback.asStateFlow()

    private val _isProfileReady = MutableStateFlow(false)
    val isProfileReady: StateFlow<Boolean> = _isProfileReady.asStateFlow()

    private val _profileSyncError = MutableStateFlow<String?>(null)
    val profileSyncError: StateFlow<String?> = _profileSyncError.asStateFlow()

    val cloudSyncError: StateFlow<String?> = repository.cloudSyncError
    val appDownloadUrl: StateFlow<String> = repository.appDownloadUrl

    private val _pendingRazorpayAmount = MutableStateFlow<Int?>(null)

    private val _depositReceipt = MutableStateFlow<DepositSuccessReceipt?>(null)
    val depositReceipt: StateFlow<DepositSuccessReceipt?> = _depositReceipt.asStateFlow()

    private val autoClaimAttempted = mutableSetOf<String>()

    val currentUser: StateFlow<UserEntity?> = repository.observeCurrentUser(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val referralRecords: StateFlow<List<FsReferralRecord>> = repository.observeReferralRecords(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        syncUserProfile()
        viewModelScope.launch {
            combine(referralRecords, currentUser) { records, user ->
                if (user == null) emptyList() else records
            }.collect { records ->
                records
                    .filter { !it.credited && it.referredUid.isNotBlank() && it.referredUid !in autoClaimAttempted }
                    .forEach { rec ->
                        autoClaimAttempted.add(rec.referredUid)
                        repository.claimReferralBonus(rec.referredUid)
                            .onSuccess { bonus ->
                                showSuccess("Referral bonus claimed! +$bonus coin added for ${rec.referredName}.")
                            }
                            .onFailure { err ->
                                showError(err.message ?: "Could not auto-claim referral bonus. Tap CLAIM to retry.")
                            }
                    }
            }
        }
    }

    private fun syncUserProfile() {
        viewModelScope.launch {
            _isProfileReady.value = false
            _profileSyncError.value = null
            val fbUser = Firebase.auth.currentUser
            if (fbUser != null && fbUser.uid == currentUserId) {
                repository.ensureUserProfileExists(fbUser)
                    .onFailure { err ->
                        val msg = err.message ?: "Could not sync player profile to cloud."
                        _profileSyncError.value = msg
                        showError(msg)
                    }
            }
            _isProfileReady.value = true
        }
    }

    fun retryProfileSync() {
        repository.clearCloudSyncError()
        syncUserProfile()
    }

    private val isAdminFlow = currentUser
        .map { it?.isAdmin == true }
        .distinctUntilChanged()

    val appConfig: StateFlow<AppConfigEntity> = repository.observeAppConfig()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            AppConfigEntity(
                id = 1,
                depositUpiId = DEFAULT_UPI_ID,
                depositPayeeName = DEFAULT_PAYEE_NAME,
                supportContact = DEFAULT_SUPPORT_WHATSAPP,
            ),
        )

    val matches: StateFlow<List<TournamentMatchEntity>> = repository.observeMatches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val participantsByMatch: StateFlow<Map<Long, List<MatchParticipantEntity>>> = matches
        .flatMapLatest { list -> repository.observeParticipantsForMatches(list) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val leaderboard: StateFlow<List<UserEntity>> = repository.observeLeaderboard()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsers: StateFlow<List<UserEntity>> = isAdminFlow
        .flatMapLatest { isAdmin -> repository.observeAllUsers(isAdmin) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDeposits: StateFlow<List<DepositRequestEntity>> = isAdminFlow
        .flatMapLatest { isAdmin -> repository.observeAllDeposits(isAdmin) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWithdrawals: StateFlow<List<WithdrawalRequestEntity>> = isAdminFlow
        .flatMapLatest { isAdmin -> repository.observeAllWithdrawals(isAdmin) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userTransactions: StateFlow<List<WalletTransactionEntity>> = repository.observeTransactions(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userDeposits: StateFlow<List<DepositRequestEntity>> = repository.observeDepositsForUser(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userWithdrawals: StateFlow<List<WithdrawalRequestEntity>> = repository.observeWithdrawalsForUser(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val referredUsers: StateFlow<List<UserEntity>> = repository.observeReferredUsers(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAnnouncements: StateFlow<List<AnnouncementEntity>> = isAdminFlow
        .flatMapLatest { isAdmin -> repository.observeAllAnnouncements(isAdmin) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeAnnouncements: StateFlow<List<AnnouncementEntity>> = repository.observeActiveAnnouncements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allNotifications: StateFlow<List<AppNotificationEntity>> = repository.observeNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userNotifications: StateFlow<List<AppNotificationEntity>> = combine(
        allNotifications,
        participantsByMatch,
        currentUser,
    ) { notifications, partMap, user ->
        if (user == null) return@combine emptyList()
        val joinedMatchIds = partMap.filterValues { list -> list.any { it.userId == user.id } }.keys
        notifications.filter { n ->
            n.targetType == NotificationTarget.ALL_USERS.name ||
                (n.targetMatchId != null && n.targetMatchId in joinedMatchIds)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPromoCodes: StateFlow<List<PromoCodeEntity>> = isAdminFlow
        .flatMapLatest { isAdmin -> repository.observeAllPromoCodes(isAdmin) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingYoutubeClaims: StateFlow<List<UserEntity>> = allUsers
        .map { users -> users.filter { it.youtubeSubStatus == "PENDING" }.sortedBy { it.youtubeSubmittedAt } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val readNotificationIds: StateFlow<Set<Long>> = repository.observeReadNotificationIds(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val unreadNotificationsCount: StateFlow<Int> = combine(userNotifications, readNotificationIds) { list, readIds ->
        list.count { it.id !in readIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val pendingCounts: StateFlow<Pair<Int, Int>> = combine(allDeposits, allWithdrawals) { deps, wds ->
        deps.count { it.status == "PENDING" } to wds.count { it.status == "PENDING" }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0 to 0)

    init {
        val ctx = appContext
        if (ctx != null) {
            MobileNotificationHelper.ensureChannels(ctx)
            _unseenNewUserKeys.value = MobileNotificationHelper.getUnseenNewUserKeys(ctx, currentUserId)

            viewModelScope.launch {
                combine(
                    repository.observeNotifications(),
                    participantsByMatch,
                    currentUser.filterNotNull(),
                ) { notifications, partMap, user ->
                    val joinedMatchIds = partMap.filterValues { list -> list.any { it.userId == user.id } }.keys
                    notifications.filter { n ->
                        n.targetType == NotificationTarget.ALL_USERS.name ||
                            (n.targetMatchId != null && n.targetMatchId in joinedMatchIds)
                    }
                }.collect { targeted ->
                    MobileNotificationHelper.processNotificationsForMobile(ctx, currentUserId, targeted)
                }
            }

            viewModelScope.launch {
                isAdminFlow
                    .flatMapLatest { isAdmin ->
                        if (isAdmin) repository.observeAllUsers(true) else emptyFlow()
                    }
                    .collect { users ->
                        val unseen = MobileNotificationHelper.processUsersForAdminAlert(ctx, currentUserId, users)
                        _unseenNewUserKeys.value = unseen
                    }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _showAdminPanel.value = false
        _selectedTab.value = tab
    }

    fun openAdminPanel(initialTab: Int = 0) {
        if (currentUser.value?.isAdmin == true) {
            _adminInitialTab.value = initialTab
            _showAdminPanel.value = true
        }
    }

    fun closeAdminPanel() {
        _showAdminPanel.value = false
    }

    fun markAllNewUsersSeen() {
        appContext?.let { MobileNotificationHelper.markAllUsersSeen(it, currentUserId) }
        _unseenNewUserKeys.value = emptySet()
    }

    fun saveAppDownloadUrl(url: String) {
        viewModelScope.launch {
            repository.updateAppDownloadUrl(url)
                .onSuccess { clean ->
                    if (clean.isBlank()) {
                        showSuccess("App download link cleared.")
                    } else {
                        showSuccess("App Download link is now LIVE on all players' phones!")
                    }
                }
                .onFailure { showError(it.message ?: "Could not save download link.") }
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun showInfo(msg: String) {
        _feedback.value = FeedbackMessage(msg, isError = false)
    }

    private fun showSuccess(msg: String) {
        _feedback.value = FeedbackMessage(msg, isError = false)
    }

    private fun showError(msg: String) {
        _feedback.value = FeedbackMessage(msg, isError = true)
    }

    fun updateProfile(name: String, freeFireUid: String, phone: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateProfile(name, freeFireUid, phone)
                .onSuccess {
                    showSuccess("Profile updated live!")
                    onDone()
                }
                .onFailure { showError(it.message ?: "Update failed.") }
        }
    }

    fun applyReferralCode(code: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.applyReferralCode(code)
                .onSuccess { appliedCode ->
                    showSuccess("Referral code $appliedCode applied! Your friend gets credit live.")
                    onSuccess()
                }
                .onFailure { showError(it.message ?: "Could not apply referral code.") }
        }
    }

    fun claimReferralBonus(referredUid: String) {
        viewModelScope.launch {
            repository.claimReferralBonus(referredUid)
                .onSuccess { bonus ->
                    showSuccess("+$bonus referral coin credited to your wallet!")
                }
                .onFailure { showError(it.message ?: "Could not claim referral bonus.") }
        }
    }

    fun refreshAdminUsers() {
        viewModelScope.launch {
            repository.refreshAllUsersFromServer()
                .onSuccess { count ->
                    showSuccess("Synced $count live player${if (count == 1) "" else "s"} from cloud!")
                }
                .onFailure { showError(it.message ?: "Could not refresh users from Firestore.") }
        }
    }

    fun joinMatch(match: TournamentMatchEntity) {
        viewModelScope.launch {
            repository.joinMatch(match.id)
                .onSuccess { slot ->
                    showSuccess("Joined ${match.title}! Slot #$slot confirmed live.")
                }
                .onFailure { showError(it.message ?: "Could not join match.") }
        }
    }

    fun completeInstantUpiDeposit(
        amount: Int,
        referenceId: String,
        onSuccess: (confirmedRef: String) -> Unit = {},
    ) {
        val upiPaidTo = appConfig.value.depositUpiId
        viewModelScope.launch {
            repository.submitDepositRequest(amount, referenceId, notePrefix = "Instant UPI QR")
                .onSuccess { confirmedRef ->
                    showSuccess("Deposit request of ₹$amount sent live for admin approval!")
                    _depositReceipt.value = DepositSuccessReceipt(
                        amount = amount,
                        referenceId = confirmedRef,
                        paidVia = upiPaidTo,
                    )
                    onSuccess(confirmedRef)
                }
                .onFailure { showError(it.message ?: "Could not submit deposit.") }
        }
    }

    fun prepareRazorpayDeposit(amount: Int): Boolean {
        val minDeposit = appConfig.value.minDepositAmount
        if (amount < minDeposit) {
            showError("Minimum deposit is ₹$minDeposit.")
            return false
        }
        _pendingRazorpayAmount.value = amount
        return true
    }

    fun clearPendingRazorpay() {
        _pendingRazorpayAmount.value = null
    }

    fun onRazorpayPaymentSuccess(paymentId: String?, orderId: String?) {
        val amount = _pendingRazorpayAmount.value
        clearPendingRazorpay()
        if (amount == null) {
            showError("Could not match payment. Payment ID: ${paymentId.orEmpty()}")
            return
        }
        val cleanPaymentId = paymentId?.trim().orEmpty()
        if (cleanPaymentId.isBlank()) {
            showError("Razorpay did not return a payment ID. Contact support.")
            return
        }
        viewModelScope.launch {
            val note = buildString {
                append("Razorpay")
                if (!orderId.isNullOrBlank()) append(" | Order: $orderId")
            }
            repository.submitDepositRequest(amount, cleanPaymentId, notePrefix = note)
                .onSuccess { confirmedId ->
                    showSuccess("Razorpay payment recorded! Admin notified live for credit.")
                    _depositReceipt.value = DepositSuccessReceipt(
                        amount = amount,
                        referenceId = confirmedId,
                        paidVia = "Razorpay",
                    )
                }
                .onFailure { showError(it.message ?: "Could not record Razorpay deposit.") }
        }
    }

    fun onRazorpayPaymentError(message: String) {
        clearPendingRazorpay()
        showError(message)
    }

    fun dismissDepositReceipt() {
        _depositReceipt.value = null
    }

    fun submitDeposit(amount: Int, utrNumber: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.submitDepositRequest(amount, utrNumber, notePrefix = "Manual UPI")
                .onSuccess {
                    showSuccess("Deposit request of ₹$amount sent live to Admin Panel!")
                    onSuccess()
                }
                .onFailure { showError(it.message ?: "Deposit submission failed.") }
        }
    }

    fun submitWithdrawal(amount: Int, upiId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.submitWithdrawalRequest(amount, upiId)
                .onSuccess {
                    showSuccess("Withdrawal of $amount winning coins requested live!")
                    onSuccess()
                }
                .onFailure { showError(it.message ?: "Withdrawal failed.") }
        }
    }

    // -------- Admin Actions (Instant Live Cloud Sync) --------
    fun createMatch(
        title: String,
        mode: TournamentMode,
        mapName: String,
        maxSlots: Int,
        scheduledAtMillis: Long,
        roomId: String,
        roomPassword: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.createMatch(title, mode, mapName, maxSlots, scheduledAtMillis, roomId, roomPassword)
                .onSuccess {
                    showSuccess("Match \"$title\" is LIVE on all devices!")
                    onDone()
                }
                .onFailure { showError(it.message ?: "Failed to create match.") }
        }
    }

    fun updateMatch(
        match: TournamentMatchEntity,
        roomId: String,
        roomPassword: String,
        status: MatchStatus,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.updateMatchDetails(match, roomId, roomPassword, status)
                .onSuccess {
                    showSuccess("Match updated live on all phones!")
                    onDone()
                }
                .onFailure { showError(it.message ?: "Failed to update match.") }
        }
    }

    fun deleteMatch(matchId: Long) {
        viewModelScope.launch {
            repository.deleteMatch(matchId)
                .onSuccess { showSuccess("Match removed live.") }
                .onFailure { showError(it.message ?: "Could not delete match.") }
        }
    }

    fun distributeResults(matchId: Long, payouts: List<ParticipantPayoutInput>, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.distributeResults(matchId, payouts)
                .onSuccess {
                    showSuccess("Results saved & winning coins credited live!")
                    onDone()
                }
                .onFailure { showError(it.message ?: "Failed to distribute rewards.") }
        }
    }

    fun adjustCoins(
        userId: Long,
        amount: Int,
        isAdd: Boolean,
        bucket: CoinBucket,
        reason: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.adjustUserCoins(userId, amount, isAdd, bucket, reason)
                .onSuccess {
                    val verb = if (isAdd) "Added" else "Deducted"
                    showSuccess("$verb $amount ${bucket.label} coins live!")
                    onDone()
                }
                .onFailure { showError(it.message ?: "Balance update failed.") }
        }
    }

    fun approveDeposit(requestId: Long) {
        viewModelScope.launch {
            repository.approveDeposit(requestId)
                .onSuccess { showSuccess("Deposit approved & coins credited live!") }
                .onFailure { showError(it.message ?: "Approval failed.") }
        }
    }

    fun rejectDeposit(requestId: Long) {
        viewModelScope.launch {
            repository.rejectDeposit(requestId)
                .onSuccess { showSuccess("Deposit rejected live.") }
                .onFailure { showError(it.message ?: "Rejection failed.") }
        }
    }

    fun approveWithdrawal(requestId: Long) {
        viewModelScope.launch {
            repository.approveWithdrawal(requestId)
                .onSuccess { showSuccess("Withdrawal marked as paid live!") }
                .onFailure { showError(it.message ?: "Approval failed.") }
        }
    }

    fun rejectWithdrawal(requestId: Long) {
        viewModelScope.launch {
            repository.rejectWithdrawal(requestId)
                .onSuccess { showSuccess("Withdrawal rejected & coins refunded live!") }
                .onFailure { showError(it.message ?: "Refund failed.") }
        }
    }

    fun updateAppSettings(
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
        gatewayProvider: PaymentGatewayProvider = PaymentGatewayProvider.RAZORPAY,
        gatewayEnabled: Boolean = false,
        gatewayKeyId: String = "",
        gatewayBackendUrl: String = "",
    ) {
        viewModelScope.launch {
            repository.updateAppSettings(
                upiId = upiId,
                payeeName = payeeName,
                bannerPreset = bannerPreset,
                customBannerPath = customBannerPath,
                bannerHeadline = bannerHeadline,
                bannerEnabled = bannerEnabled,
                referralRewardCoins = referralRewardCoins,
                minDepositAmount = minDepositAmount,
                minWithdrawalAmount = minWithdrawalAmount,
                supportContact = supportContact,
                maintenanceMode = maintenanceMode,
                gatewayProvider = gatewayProvider,
                gatewayEnabled = gatewayEnabled,
                gatewayKeyId = gatewayKeyId,
                gatewayBackendUrl = gatewayBackendUrl,
            )
                .onSuccess { showSuccess("Settings saved & LIVE on all devices!") }
                .onFailure { showError(it.message ?: "Failed to save settings.") }
        }
    }

    fun createAnnouncement(title: String, message: String, priority: AnnouncementPriority, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.createAnnouncement(title, message, priority)
                .onSuccess {
                    showSuccess("Announcement published live on all phones!")
                    onDone()
                }
                .onFailure { showError(it.message ?: "Failed to publish announcement.") }
        }
    }

    fun toggleAnnouncement(announcement: AnnouncementEntity) {
        viewModelScope.launch {
            repository.toggleAnnouncement(announcement)
                .onSuccess {
                    showSuccess(if (announcement.isActive) "Announcement hidden live." else "Announcement activated live.")
                }
                .onFailure { showError(it.message ?: "Could not update announcement.") }
        }
    }

    fun deleteAnnouncement(id: Long) {
        viewModelScope.launch {
            repository.deleteAnnouncement(id)
                .onSuccess { showSuccess("Announcement deleted live.") }
                .onFailure { showError(it.message ?: "Could not delete announcement.") }
        }
    }

    fun sendNotification(
        title: String,
        message: String,
        target: NotificationTarget,
        targetMatch: TournamentMatchEntity?,
        roomId: String,
        roomPassword: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.sendNotification(title, message, target, targetMatch, roomId, roomPassword)
                .onSuccess {
                    val label = if (target == NotificationTarget.ALL_USERS) "all users" else "${targetMatch?.title ?: "match"} players"
                    showSuccess("Live notification sent to $label!")
                    onDone()
                }
                .onFailure { showError(it.message ?: "Failed to send notification.") }
        }
    }

    fun deleteNotification(id: Long) {
        viewModelScope.launch {
            repository.deleteNotification(id)
                .onSuccess { showSuccess("Notification removed live.") }
                .onFailure { showError(it.message ?: "Could not remove notification.") }
        }
    }

    fun markAllNotificationsRead() {
        val ids = userNotifications.value.map { it.id }
        viewModelScope.launch {
            repository.markAllNotificationsRead(ids)
        }
    }

    fun redeemPromoCode(code: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.redeemPromoCode(code)
                .onSuccess { (cleanCode, reward) ->
                    showSuccess("Gift code $cleanCode redeemed! +$reward coins added live.")
                    onSuccess()
                }
                .onFailure { showError(it.message ?: "Could not redeem gift code.") }
        }
    }

    fun updateEngageSettings(
        flashOfferEnabled: Boolean,
        flashOfferText: String,
    ) {
        viewModelScope.launch {
            repository.updateEngageSettings(flashOfferEnabled, flashOfferText)
                .onSuccess { showSuccess("Flash offer updated LIVE on all devices!") }
                .onFailure { showError(it.message ?: "Failed to update settings.") }
        }
    }

    fun createPromoCode(code: String, rewardCoins: Int, maxUses: Int, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.createPromoCode(code, rewardCoins, maxUses)
                .onSuccess {
                    showSuccess("Gift code \"${code.trim().uppercase()}\" is LIVE!")
                    onDone()
                }
                .onFailure { showError(it.message ?: "Could not create gift code.") }
        }
    }

    fun togglePromoCode(promo: PromoCodeEntity) {
        viewModelScope.launch {
            repository.togglePromoCode(promo)
                .onSuccess {
                    showSuccess(if (promo.isActive) "Gift code paused live." else "Gift code activated live.")
                }
                .onFailure { showError(it.message ?: "Could not update gift code.") }
        }
    }

    fun deletePromoCode(id: Long) {
        viewModelScope.launch {
            repository.deletePromoCode(id)
                .onSuccess { showSuccess("Gift code deleted live.") }
                .onFailure { showError(it.message ?: "Could not delete gift code.") }
        }
    }

    fun updateYoutubeSettings(
        enabled: Boolean,
        channelName: String,
        channelUrl: String,
        rewardCoins: Int,
    ) {
        viewModelScope.launch {
            repository.updateYoutubeSettings(enabled, channelName, channelUrl, rewardCoins)
                .onSuccess { showSuccess("YouTube reward settings saved LIVE!") }
                .onFailure { showError(it.message ?: "Failed to save YouTube settings.") }
        }
    }

    fun submitYoutubeClaim(handle: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.submitYoutubeClaim(handle)
                .onSuccess {
                    showSuccess("Claim sent live to Admin Panel for verification!")
                    onDone()
                }
                .onFailure { showError(it.message ?: "Could not submit claim.") }
        }
    }

    fun approveYoutubeClaim(userId: Long, playerName: String) {
        val reward = appConfig.value.youtubeRewardCoins.coerceAtLeast(1)
        viewModelScope.launch {
            repository.approveYoutubeClaim(userId, reward)
                .onSuccess { showSuccess("Verified! +$reward coins credited live to $playerName.") }
                .onFailure { showError(it.message ?: "Approval failed.") }
        }
    }

    fun rejectYoutubeClaim(userId: Long, playerName: String) {
        viewModelScope.launch {
            repository.rejectYoutubeClaim(userId)
                .onSuccess { showSuccess("Claim rejected for $playerName.") }
                .onFailure { showError(it.message ?: "Rejection failed.") }
        }
    }
}
