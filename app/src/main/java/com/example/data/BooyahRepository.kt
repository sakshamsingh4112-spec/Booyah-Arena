package com.example.data

import com.example.util.SecurityUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BooyahRepository(
    private val dao: BooyahDao,
    private val sessionStore: SessionStore,
) {
    val activeUserId: Flow<Long?> = sessionStore.activeUserIdFlow
    val appConfig: Flow<AppConfigEntity> = dao.observeConfig().map {
        it ?: AppConfigEntity(id = 1, depositUpiId = DEFAULT_UPI_ID, depositPayeeName = DEFAULT_PAYEE_NAME)
    }
    val allMatches: Flow<List<TournamentMatchEntity>> = dao.observeAllMatches()
    val allParticipants: Flow<List<MatchParticipantEntity>> = dao.observeAllParticipants()
    val allUsers: Flow<List<UserEntity>> = dao.observeAllUsers()
    val leaderboard: Flow<List<UserEntity>> = dao.observeLeaderboard()
    val allDeposits: Flow<List<DepositRequestEntity>> = dao.observeAllDeposits()
    val allWithdrawals: Flow<List<WithdrawalRequestEntity>> = dao.observeAllWithdrawals()
    val allAnnouncements: Flow<List<AnnouncementEntity>> = dao.observeAllAnnouncements()
    val activeAnnouncements: Flow<List<AnnouncementEntity>> = dao.observeActiveAnnouncements()
    val allNotifications: Flow<List<AppNotificationEntity>> = dao.observeAllNotifications()
    val allPromoCodes: Flow<List<PromoCodeEntity>> = dao.observeAllPromoCodes()
    val pendingYoutubeClaims: Flow<List<UserEntity>> = dao.observePendingYoutubeClaims()

    fun observeUser(userId: Long): Flow<UserEntity?> = dao.observeUserById(userId)
    fun observeTransactions(userId: Long): Flow<List<WalletTransactionEntity>> = dao.observeTransactionsForUser(userId)
    fun observeDepositsForUser(userId: Long): Flow<List<DepositRequestEntity>> = dao.observeDepositsForUser(userId)
    fun observeWithdrawalsForUser(userId: Long): Flow<List<WithdrawalRequestEntity>> = dao.observeWithdrawalsForUser(userId)
    fun observeReferredUsers(referralCode: String): Flow<List<UserEntity>> = dao.observeReferredUsers(referralCode)
    fun observeNotificationsForUser(userId: Long): Flow<List<AppNotificationEntity>> = dao.observeNotificationsForUser(userId)
    fun observeReadNotificationIds(userId: Long): Flow<List<Long>> = dao.observeReadNotificationIds(userId)

    suspend fun signUp(
        name: String,
        freeFireUid: String,
        email: String,
        phone: String,
        password: String,
        referralCodeInput: String,
    ): Result<UserEntity> {
        val cleanName = name.trim()
        val cleanUid = freeFireUid.trim()
        val cleanEmail = email.trim().lowercase()
        val cleanPhone = phone.trim()
        val cleanRefInput = referralCodeInput.trim().uppercase()

        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Enter a valid player name / IGN."))
        if (cleanUid.length < 5 || !cleanUid.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Enter a valid numeric Free Fire UID (5+ digits)."))
        }
        if (!SecurityUtil.isValidEmail(cleanEmail)) return Result.failure(IllegalArgumentException("Enter a valid email address."))
        if (password.length < 6) return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))

        if (dao.getUserByEmail(cleanEmail) != null) {
            return Result.failure(IllegalArgumentException("An account with this email already exists."))
        }

        val referrer = if (cleanRefInput.isNotBlank()) {
            dao.getUserByReferralCode(cleanRefInput)
                ?: return Result.failure(IllegalArgumentException("Referral code not found. Leave blank or enter a valid code."))
        } else {
            null
        }

        var generatedCode = SecurityUtil.generateReferralCode()
        while (dao.getUserByReferralCode(generatedCode) != null) {
            generatedCode = SecurityUtil.generateReferralCode()
        }

        val salt = SecurityUtil.generateSalt()
        val hash = SecurityUtil.hashPassword(password, salt)
        val isAdminAccount = cleanEmail.equals(ADMIN_EMAIL, ignoreCase = true)

        val user = UserEntity(
            name = cleanName,
            freeFireUid = cleanUid,
            email = cleanEmail,
            phone = cleanPhone,
            passwordHash = hash,
            passwordSalt = salt,
            referralCode = generatedCode,
            referredByCode = referrer?.referralCode,
            isAdmin = isAdminAccount,
        )

        val config = dao.getConfig() ?: AppConfigEntity()
        val id = dao.registerUserWithReferral(
            newUser = user,
            referrerId = referrer?.id,
            rewardCoins = config.referralRewardCoins.coerceAtLeast(0),
        )
        sessionStore.setActiveUserId(id)
        return Result.success(user.copy(id = id))
    }

    suspend fun login(email: String, password: String): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase()
        if (!SecurityUtil.isValidEmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        val user = dao.getUserByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("No account found with this email."))
        if (!SecurityUtil.verifyPassword(password, user.passwordSalt, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("Incorrect password."))
        }
        sessionStore.setActiveUserId(user.id)
        return Result.success(user)
    }

    suspend fun signOut() {
        sessionStore.clearSession()
    }

    suspend fun updateProfile(userId: Long, name: String, freeFireUid: String, phone: String): Result<Unit> {
        val user = dao.getUserById(userId) ?: return Result.failure(IllegalArgumentException("User not found."))
        val cleanName = name.trim()
        val cleanUid = freeFireUid.trim()
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Enter a valid IGN."))
        if (cleanUid.length < 5 || !cleanUid.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Free Fire UID must be numeric (5+ digits)."))
        }
        dao.updateUser(user.copy(name = cleanName, freeFireUid = cleanUid, phone = phone.trim()))
        return Result.success(Unit)
    }

    suspend fun joinMatch(matchId: Long, userId: Long): Result<Int> {
        return when (val res = dao.joinMatchAtomically(matchId, userId)) {
            is JoinMatchResult.Success -> Result.success(res.slotNumber)
            is JoinMatchResult.Error -> Result.failure(IllegalStateException(res.message))
        }
    }

    suspend fun creditInstantUpiDeposit(
        userId: Long,
        amount: Int,
        referenceId: String,
    ): Result<String> {
        val config = dao.getConfig() ?: AppConfigEntity()
        if (amount < config.minDepositAmount) {
            return Result.failure(IllegalArgumentException("Minimum deposit is ₹${config.minDepositAmount}."))
        }
        val storedRef = referenceId.trim().ifBlank { "UPI${System.currentTimeMillis()}" }
        return when (
            val res = dao.creditInstantDepositAtomically(
                userId = userId,
                amount = amount,
                upiIdUsed = config.depositUpiId,
                referenceId = storedRef,
            )
        ) {
            is SimpleTxResult.Success -> Result.success(storedRef)
            is SimpleTxResult.Error -> Result.failure(IllegalStateException(res.message))
        }
    }

    suspend fun creditRazorpayDeposit(
        userId: Long,
        amount: Int,
        paymentId: String,
        orderId: String?,
    ): Result<String> {
        val cleanPaymentId = paymentId.trim()
        if (cleanPaymentId.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing Razorpay payment ID."))
        }
        val config = dao.getConfig() ?: AppConfigEntity()
        if (amount < config.minDepositAmount) {
            return Result.failure(IllegalArgumentException("Minimum deposit is ₹${config.minDepositAmount}."))
        }
        return when (
            val res = dao.creditRazorpayDepositAtomically(
                userId = userId,
                amount = amount,
                paymentId = cleanPaymentId,
                orderId = orderId,
            )
        ) {
            is SimpleTxResult.Success -> Result.success(cleanPaymentId)
            is SimpleTxResult.Error -> Result.failure(IllegalStateException(res.message))
        }
    }

    suspend fun submitDepositRequest(userId: Long, amount: Int, utrNumber: String): Result<Unit> {
        val config = dao.getConfig() ?: AppConfigEntity()
        if (amount < config.minDepositAmount) {
            return Result.failure(IllegalArgumentException("Minimum deposit is ₹${config.minDepositAmount} (${config.minDepositAmount} coins)."))
        }
        val cleanUtr = utrNumber.trim().filter { it.isLetterOrDigit() }
        if (cleanUtr.length < 8) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI UTR / Reference ID (8+ characters)."))
        }
        val user = dao.getUserById(userId) ?: return Result.failure(IllegalArgumentException("User not found."))
        dao.insertDeposit(
            DepositRequestEntity(
                userId = user.id,
                userName = user.name,
                userEmail = user.email,
                amount = amount,
                upiIdUsed = config.depositUpiId,
                utrNumber = cleanUtr,
            ),
        )
        return Result.success(Unit)
    }

    suspend fun submitWithdrawalRequest(userId: Long, amount: Int, upiId: String): Result<Unit> {
        val cleanUpi = upiId.trim()
        if (!SecurityUtil.isValidUpiId(cleanUpi)) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g., name@upi)."))
        }
        val config = dao.getConfig() ?: AppConfigEntity()
        return when (val res = dao.createWithdrawalAtomically(userId, amount, cleanUpi, config.minWithdrawalAmount)) {
            is SimpleTxResult.Success -> Result.success(Unit)
            is SimpleTxResult.Error -> Result.failure(IllegalStateException(res.message))
        }
    }

    // -------- Admin Actions --------
    suspend fun createMatch(
        title: String,
        mode: TournamentMode,
        mapName: String,
        maxSlots: Int,
        scheduledAtMillis: Long,
        roomId: String,
        roomPassword: String,
    ): Result<Unit> {
        val cleanTitle = title.trim()
        if (cleanTitle.length < 3) return Result.failure(IllegalArgumentException("Enter a match title (3+ chars)."))
        if (maxSlots < 2 || maxSlots > 100) return Result.failure(IllegalArgumentException("Slots must be between 2 and 100."))

        dao.insertMatch(
            TournamentMatchEntity(
                title = cleanTitle,
                mode = mode.name,
                mapName = mapName.trim().ifBlank { "Bermuda" },
                entryFee = mode.defaultEntryFee,
                prizeSummary = mode.prizeSummary,
                perKillReward = mode.perKillReward,
                firstPrize = mode.firstPrize,
                secondPrize = mode.secondPrize,
                thirdPrize = mode.thirdPrize,
                mostKillReward = mode.mostKillReward,
                winReward = mode.winReward,
                maxSlots = maxSlots,
                scheduledAtMillis = scheduledAtMillis,
                roomId = roomId.trim(),
                roomPassword = roomPassword.trim(),
                status = MatchStatus.UPCOMING.name,
            ),
        )
        return Result.success(Unit)
    }

    suspend fun updateMatchDetails(
        match: TournamentMatchEntity,
        roomId: String,
        roomPassword: String,
        status: MatchStatus,
    ): Result<Unit> {
        dao.updateMatch(
            match.copy(
                roomId = roomId.trim(),
                roomPassword = roomPassword.trim(),
                status = status.name,
            ),
        )
        return Result.success(Unit)
    }

    suspend fun deleteMatch(matchId: Long) {
        dao.deleteMatchById(matchId)
    }

    suspend fun distributeResults(matchId: Long, results: List<ParticipantPayoutInput>): Result<Unit> {
        return when (val res = dao.distributeMatchResultsAtomically(matchId, results)) {
            is SimpleTxResult.Success -> Result.success(Unit)
            is SimpleTxResult.Error -> Result.failure(IllegalStateException(res.message))
        }
    }

    suspend fun adjustUserCoins(
        userId: Long,
        amount: Int,
        isAdd: Boolean,
        bucket: CoinBucket,
        reason: String,
    ): Result<Unit> {
        return when (val res = dao.adjustUserCoinsAtomically(userId, amount, isAdd, bucket, reason.trim())) {
            is SimpleTxResult.Success -> Result.success(Unit)
            is SimpleTxResult.Error -> Result.failure(IllegalStateException(res.message))
        }
    }

    suspend fun approveDeposit(requestId: Long, note: String = "Verified"): Result<Unit> {
        return if (dao.approveDepositAtomically(requestId, note.trim().ifBlank { "Verified" })) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Deposit request already processed or missing."))
        }
    }

    suspend fun rejectDeposit(requestId: Long, note: String = "Invalid UTR"): Result<Unit> {
        return if (dao.rejectDepositAtomically(requestId, note.trim().ifBlank { "Invalid UTR" })) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Deposit request already processed or missing."))
        }
    }

    suspend fun approveWithdrawal(requestId: Long, note: String = "Paid via UPI"): Result<Unit> {
        val req = dao.getWithdrawalById(requestId)
            ?: return Result.failure(IllegalStateException("Withdrawal request not found."))
        if (req.status != PaymentStatus.PENDING.name) {
            return Result.failure(IllegalStateException("Withdrawal already processed."))
        }
        dao.updateWithdrawal(
            req.copy(
                status = PaymentStatus.APPROVED.name,
                adminNote = note.trim().ifBlank { "Paid via UPI" },
                resolvedAt = System.currentTimeMillis(),
            ),
        )
        return Result.success(Unit)
    }

    suspend fun rejectWithdrawal(requestId: Long, note: String = "Rejected & refunded"): Result<Unit> {
        return if (dao.rejectWithdrawalAtomically(requestId, note.trim().ifBlank { "Rejected & refunded" })) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Withdrawal request already processed."))
        }
    }

    suspend fun updateAppSettings(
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
    ): Result<Unit> {
        val cleanUpi = upiId.trim()
        val cleanKeyId = gatewayKeyId.trim()
        val cleanBackendUrl = gatewayBackendUrl.trim().trimEnd('/')

        if (!SecurityUtil.isValidUpiId(cleanUpi)) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g., saksham4112@fam)."))
        }
        if (minDepositAmount < 1) return Result.failure(IllegalArgumentException("Min deposit must be at least ₹1."))
        if (minWithdrawalAmount < 1) return Result.failure(IllegalArgumentException("Min withdrawal must be at least ₹1."))
        if (referralRewardCoins < 0) return Result.failure(IllegalArgumentException("Referral reward cannot be negative."))

        if (cleanBackendUrl.isNotBlank() && !cleanBackendUrl.startsWith("https://")) {
            return Result.failure(IllegalArgumentException("Backend Server URL must start with https:// for security."))
        }
        if (gatewayEnabled && gatewayProvider == PaymentGatewayProvider.RAZORPAY && cleanKeyId.isNotBlank()) {
            if (!cleanKeyId.startsWith("rzp_test_") && !cleanKeyId.startsWith("rzp_live_")) {
                return Result.failure(
                    IllegalArgumentException("Enter a publishable Razorpay Key ID (starts with rzp_test_ or rzp_live_). Never paste your Key Secret."),
                )
            }
        }

        val existing = dao.getConfig() ?: AppConfigEntity()
        dao.upsertConfig(
            existing.copy(
                id = 1,
                depositUpiId = cleanUpi,
                depositPayeeName = payeeName.trim().ifBlank { DEFAULT_PAYEE_NAME },
                bannerPreset = bannerPreset.name,
                customBannerPath = customBannerPath.trim(),
                bannerHeadline = bannerHeadline.trim().ifBlank { "DROP IN. FRAG.\nCLAIM BOOYAH." },
                bannerEnabled = bannerEnabled,
                referralRewardCoins = referralRewardCoins,
                minDepositAmount = minDepositAmount,
                minWithdrawalAmount = minWithdrawalAmount,
                supportContact = supportContact.trim(),
                maintenanceMode = maintenanceMode,
                gatewayProvider = gatewayProvider.name,
                gatewayEnabled = gatewayEnabled,
                gatewayKeyId = cleanKeyId,
                gatewayBackendUrl = cleanBackendUrl,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        return Result.success(Unit)
    }

    // -------- Announcements --------
    suspend fun createAnnouncement(title: String, message: String, priority: AnnouncementPriority): Result<Unit> {
        val cleanTitle = title.trim()
        val cleanMsg = message.trim()
        if (cleanTitle.length < 3) return Result.failure(IllegalArgumentException("Enter an announcement title."))
        if (cleanMsg.length < 3) return Result.failure(IllegalArgumentException("Enter announcement details."))
        dao.insertAnnouncement(
            AnnouncementEntity(
                title = cleanTitle,
                message = cleanMsg,
                priority = priority.name,
                isActive = true,
            ),
        )
        return Result.success(Unit)
    }

    suspend fun toggleAnnouncement(announcement: AnnouncementEntity) {
        dao.updateAnnouncement(announcement.copy(isActive = !announcement.isActive))
    }

    suspend fun deleteAnnouncement(id: Long) {
        dao.deleteAnnouncementById(id)
    }

    // -------- Notifications --------
    suspend fun sendNotification(
        title: String,
        message: String,
        target: NotificationTarget,
        targetMatch: TournamentMatchEntity?,
        roomId: String,
        roomPassword: String,
    ): Result<Unit> {
        val cleanTitle = title.trim()
        val cleanMsg = message.trim()
        if (cleanTitle.length < 2) return Result.failure(IllegalArgumentException("Enter a notification title."))
        if (cleanMsg.length < 2) return Result.failure(IllegalArgumentException("Enter a notification message."))
        if (target == NotificationTarget.MATCH_PLAYERS && targetMatch == null) {
            return Result.failure(IllegalArgumentException("Select a match to notify its registered players."))
        }
        dao.insertNotification(
            AppNotificationEntity(
                title = cleanTitle,
                message = cleanMsg,
                targetType = target.name,
                targetMatchId = if (target == NotificationTarget.MATCH_PLAYERS) targetMatch?.id else null,
                targetMatchTitle = if (target == NotificationTarget.MATCH_PLAYERS) targetMatch?.title.orEmpty() else "",
                roomId = roomId.trim(),
                roomPassword = roomPassword.trim(),
            ),
        )
        return Result.success(Unit)
    }

    suspend fun deleteNotification(id: Long) {
        dao.deleteNotificationById(id)
    }

    suspend fun markAllNotificationsRead(userId: Long, notificationIds: List<Long>) {
        if (notificationIds.isEmpty()) return
        dao.markNotificationsRead(notificationIds.map { NotificationReadEntity(notificationId = it, userId = userId) })
    }

    // -------- Player Engagement (Daily Bonus, Flash Offer & Gift Codes) --------
    fun currentLocalEpochDay(): Long {
        val cal = java.util.Calendar.getInstance()
        val offsetMillis = cal.timeZone.getOffset(cal.timeInMillis)
        return (cal.timeInMillis + offsetMillis) / 86_400_000L
    }

    suspend fun claimDailyBonus(userId: Long): Result<Pair<Int, Int>> {
        return when (val res = dao.claimDailyBonusAtomically(userId, currentLocalEpochDay())) {
            is DailyBonusResult.Success -> Result.success(res.reward to res.streak)
            is DailyBonusResult.Error -> Result.failure(IllegalStateException(res.message))
        }
    }

    suspend fun redeemPromoCode(userId: Long, rawCode: String): Result<Pair<String, Int>> {
        return when (val res = dao.redeemPromoCodeAtomically(userId, rawCode)) {
            is PromoRedeemResult.Success -> Result.success(res.code to res.reward)
            is PromoRedeemResult.Error -> Result.failure(IllegalStateException(res.message))
        }
    }

    suspend fun updateEngageSettings(
        flashOfferEnabled: Boolean,
        flashOfferText: String,
    ): Result<Unit> {
        val cleanFlash = flashOfferText.trim()
        if (flashOfferEnabled && cleanFlash.length < 3) {
            return Result.failure(IllegalArgumentException("Enter a short flash offer headline before turning it ON."))
        }
        val existing = dao.getConfig() ?: AppConfigEntity()
        dao.upsertConfig(
            existing.copy(
                dailyBonusEnabled = false,
                flashOfferEnabled = flashOfferEnabled,
                flashOfferText = cleanFlash,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        return Result.success(Unit)
    }

    suspend fun createPromoCode(
        rawCode: String,
        rewardCoins: Int,
        maxUses: Int,
    ): Result<Unit> {
        val cleanCode = rawCode.trim().uppercase().filter { it.isLetterOrDigit() }
        if (cleanCode.length < 3 || cleanCode.length > 20) {
            return Result.failure(IllegalArgumentException("Gift code must be 3–20 letters or numbers."))
        }
        if (rewardCoins < 1 || rewardCoins > 1000) {
            return Result.failure(IllegalArgumentException("Reward must be between 1 and 1000 coins."))
        }
        if (maxUses < 1 || maxUses > 10_000) {
            return Result.failure(IllegalArgumentException("Max claims must be at least 1."))
        }
        if (dao.getPromoByCode(cleanCode) != null) {
            return Result.failure(IllegalArgumentException("Gift code \"$cleanCode\" already exists."))
        }
        dao.insertPromoCode(
            PromoCodeEntity(
                code = cleanCode,
                rewardCoins = rewardCoins,
                maxUses = maxUses,
                isActive = true,
            ),
        )
        return Result.success(Unit)
    }

    suspend fun togglePromoCode(promo: PromoCodeEntity) {
        dao.updatePromoCode(promo.copy(isActive = !promo.isActive))
    }

    suspend fun deletePromoCode(id: Long) {
        dao.deletePromoCodeById(id)
    }

    // -------- YouTube Subscribe Reward (Verified by Admin) --------
    suspend fun updateYoutubeSettings(
        enabled: Boolean,
        channelName: String,
        channelUrl: String,
        rewardCoins: Int,
    ): Result<Unit> {
        val cleanUrl = channelUrl.trim()
        if (cleanUrl.isNotBlank() && !cleanUrl.startsWith("https://")) {
            return Result.failure(IllegalArgumentException("YouTube channel URL must start with https://"))
        }
        if (rewardCoins < 1 || rewardCoins > 50) {
            return Result.failure(IllegalArgumentException("YouTube reward must be between 1 and 50 coins."))
        }
        val existing = dao.getConfig() ?: AppConfigEntity()
        dao.upsertConfig(
            existing.copy(
                youtubeRewardEnabled = enabled,
                youtubeChannelName = channelName.trim().ifBlank { "Booyah Arena Official" },
                youtubeChannelUrl = cleanUrl,
                youtubeRewardCoins = rewardCoins,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        return Result.success(Unit)
    }

    suspend fun submitYoutubeClaim(userId: Long, handle: String): Result<Unit> {
        return when (val res = dao.submitYoutubeClaimAtomically(userId, handle)) {
            is SimpleTxResult.Success -> Result.success(Unit)
            is SimpleTxResult.Error -> Result.failure(IllegalStateException(res.message))
        }
    }

    suspend fun approveYoutubeClaim(userId: Long): Result<Unit> {
        return when (val res = dao.approveYoutubeClaimAtomically(userId)) {
            is SimpleTxResult.Success -> Result.success(Unit)
            is SimpleTxResult.Error -> Result.failure(IllegalStateException(res.message))
        }
    }

    suspend fun rejectYoutubeClaim(userId: Long): Result<Unit> {
        return when (val res = dao.rejectYoutubeClaimAtomically(userId)) {
            is SimpleTxResult.Success -> Result.success(Unit)
            is SimpleTxResult.Error -> Result.failure(IllegalStateException(res.message))
        }
    }
}
