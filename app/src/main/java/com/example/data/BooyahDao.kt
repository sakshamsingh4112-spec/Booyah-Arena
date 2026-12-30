package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BooyahDao {

    // -------- App Config --------
    @Query("SELECT * FROM app_config WHERE id = 1")
    fun observeConfig(): Flow<AppConfigEntity?>

    @Query("SELECT * FROM app_config WHERE id = 1")
    suspend fun getConfig(): AppConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: AppConfigEntity)

    // -------- Users --------
    @Query("SELECT * FROM users WHERE id = :userId")
    fun observeUserById(userId: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :userId")
    suspend fun getUserById(userId: Long): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE UPPER(referralCode) = UPPER(:code) LIMIT 1")
    suspend fun getUserByReferralCode(code: String): UserEntity?

    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE totalEarnedCoins > 0 ORDER BY totalEarnedCoins DESC, totalWins DESC, totalKills DESC")
    fun observeLeaderboard(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE youtubeSubStatus = 'PENDING' ORDER BY youtubeSubmittedAt ASC")
    fun observePendingYoutubeClaims(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE UPPER(referredByCode) = UPPER(:referralCode) ORDER BY createdAt DESC")
    fun observeReferredUsers(referralCode: String): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    // -------- Matches --------
    @Query("SELECT * FROM matches ORDER BY scheduledAtMillis ASC, createdAt DESC")
    fun observeAllMatches(): Flow<List<TournamentMatchEntity>>

    @Query("SELECT * FROM matches WHERE id = :matchId")
    suspend fun getMatchById(matchId: Long): TournamentMatchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(match: TournamentMatchEntity): Long

    @Update
    suspend fun updateMatch(match: TournamentMatchEntity)

    @Query("DELETE FROM matches WHERE id = :matchId")
    suspend fun deleteMatchById(matchId: Long)

    // -------- Participants --------
    @Query("SELECT * FROM match_participants ORDER BY slotNumber ASC, joinedAt ASC")
    fun observeAllParticipants(): Flow<List<MatchParticipantEntity>>

    @Query("SELECT * FROM match_participants WHERE matchId = :matchId ORDER BY slotNumber ASC")
    fun observeParticipantsForMatch(matchId: Long): Flow<List<MatchParticipantEntity>>

    @Query("SELECT * FROM match_participants WHERE matchId = :matchId ORDER BY slotNumber ASC")
    suspend fun getParticipantsForMatch(matchId: Long): List<MatchParticipantEntity>

    @Query("SELECT * FROM match_participants WHERE matchId = :matchId AND userId = :userId LIMIT 1")
    suspend fun getParticipant(matchId: Long, userId: Long): MatchParticipantEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertParticipant(participant: MatchParticipantEntity): Long

    @Update
    suspend fun updateParticipant(participant: MatchParticipantEntity)

    // -------- Deposits --------
    @Query("SELECT * FROM deposit_requests WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeDepositsForUser(userId: Long): Flow<List<DepositRequestEntity>>

    @Query("SELECT * FROM deposit_requests ORDER BY CASE WHEN status = 'PENDING' THEN 0 ELSE 1 END, createdAt DESC")
    fun observeAllDeposits(): Flow<List<DepositRequestEntity>>

    @Query("SELECT * FROM deposit_requests WHERE id = :requestId")
    suspend fun getDepositById(requestId: Long): DepositRequestEntity?

    @Query("SELECT * FROM deposit_requests WHERE UPPER(utrNumber) = UPPER(:utr) LIMIT 1")
    suspend fun getDepositByUtr(utr: String): DepositRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeposit(request: DepositRequestEntity): Long

    @Update
    suspend fun updateDeposit(request: DepositRequestEntity)

    // -------- Withdrawals --------
    @Query("SELECT * FROM withdrawal_requests WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeWithdrawalsForUser(userId: Long): Flow<List<WithdrawalRequestEntity>>

    @Query("SELECT * FROM withdrawal_requests ORDER BY CASE WHEN status = 'PENDING' THEN 0 ELSE 1 END, createdAt DESC")
    fun observeAllWithdrawals(): Flow<List<WithdrawalRequestEntity>>

    @Query("SELECT * FROM withdrawal_requests WHERE id = :requestId")
    suspend fun getWithdrawalById(requestId: Long): WithdrawalRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWithdrawal(request: WithdrawalRequestEntity): Long

    @Update
    suspend fun updateWithdrawal(request: WithdrawalRequestEntity)

    // -------- Transactions --------
    @Query("SELECT * FROM wallet_transactions WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeTransactionsForUser(userId: Long): Flow<List<WalletTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: WalletTransactionEntity): Long

    // -------- Announcements --------
    @Query("SELECT * FROM announcements ORDER BY createdAt DESC")
    fun observeAllAnnouncements(): Flow<List<AnnouncementEntity>>

    @Query("SELECT * FROM announcements WHERE isActive = 1 ORDER BY createdAt DESC")
    fun observeActiveAnnouncements(): Flow<List<AnnouncementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncement(announcement: AnnouncementEntity): Long

    @Update
    suspend fun updateAnnouncement(announcement: AnnouncementEntity)

    @Query("DELETE FROM announcements WHERE id = :id")
    suspend fun deleteAnnouncementById(id: Long)

    // -------- Notifications --------
    @Query("SELECT * FROM app_notifications ORDER BY createdAt DESC")
    fun observeAllNotifications(): Flow<List<AppNotificationEntity>>

    @Query(
        """
        SELECT * FROM app_notifications
        WHERE targetType = 'ALL_USERS'
           OR targetMatchId IN (SELECT matchId FROM match_participants WHERE userId = :userId)
        ORDER BY createdAt DESC
        """,
    )
    fun observeNotificationsForUser(userId: Long): Flow<List<AppNotificationEntity>>

    @Query("SELECT notificationId FROM notification_reads WHERE userId = :userId")
    fun observeReadNotificationIds(userId: Long): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: AppNotificationEntity): Long

    @Query("DELETE FROM app_notifications WHERE id = :id")
    suspend fun deleteNotificationById(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markNotificationRead(read: NotificationReadEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markNotificationsRead(reads: List<NotificationReadEntity>)

    // -------- Promo Codes --------
    @Query("SELECT * FROM promo_codes ORDER BY createdAt DESC")
    fun observeAllPromoCodes(): Flow<List<PromoCodeEntity>>

    @Query("SELECT * FROM promo_codes WHERE UPPER(code) = UPPER(:code) LIMIT 1")
    suspend fun getPromoByCode(code: String): PromoCodeEntity?

    @Query("SELECT * FROM promo_redemptions WHERE promoId = :promoId AND userId = :userId LIMIT 1")
    suspend fun getPromoRedemption(promoId: Long, userId: Long): PromoRedemptionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPromoCode(promo: PromoCodeEntity): Long

    @Update
    suspend fun updatePromoCode(promo: PromoCodeEntity)

    @Query("DELETE FROM promo_codes WHERE id = :id")
    suspend fun deletePromoCodeById(id: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPromoRedemption(redemption: PromoRedemptionEntity)

    // -------- Atomic Business Transactions --------
    @Transaction
    suspend fun registerUserWithReferral(
        newUser: UserEntity,
        referrerId: Long?,
        rewardCoins: Int,
    ): Long {
        val newUserId = insertUser(newUser)
        if (referrerId != null && rewardCoins > 0) {
            val referrer = getUserById(referrerId)
            if (referrer != null) {
                updateUser(
                    referrer.copy(
                        depositBalance = referrer.depositBalance + rewardCoins,
                        totalEarnedCoins = referrer.totalEarnedCoins + rewardCoins,
                        referralCount = referrer.referralCount + 1,
                        referralCoinsEarned = referrer.referralCoinsEarned + rewardCoins,
                    ),
                )
                insertTransaction(
                    WalletTransactionEntity(
                        userId = referrer.id,
                        type = TransactionType.REFERRAL.name,
                        bucket = CoinBucket.DEPOSIT.name,
                        amount = rewardCoins,
                        signedDelta = rewardCoins,
                        description = "Referral reward for ${newUser.name}",
                    ),
                )
            }
        }
        return newUserId
    }

    @Transaction
    suspend fun joinMatchAtomically(matchId: Long, userId: Long): JoinMatchResult {
        val match = getMatchById(matchId) ?: return JoinMatchResult.Error("Match not found.")
        if (match.statusEnum != MatchStatus.UPCOMING && match.statusEnum != MatchStatus.LIVE) {
            return JoinMatchResult.Error("Match is no longer open for joining.")
        }
        if (match.joinedCount >= match.maxSlots) {
            return JoinMatchResult.Error("All slots are full.")
        }
        if (getParticipant(matchId, userId) != null) {
            return JoinMatchResult.Error("You have already joined this match.")
        }
        val user = getUserById(userId) ?: return JoinMatchResult.Error("Account not found.")
        val fee = match.entryFee
        if (user.totalBalance < fee) {
            return JoinMatchResult.Error(
                "Insufficient coins. Need $fee coins, you have ${user.totalBalance} coins.",
            )
        }

        // Deduct from deposit balance first, then winning balance
        val fromDeposit = minOf(user.depositBalance, fee)
        val fromWinning = fee - fromDeposit
        val updatedUser = user.copy(
            depositBalance = user.depositBalance - fromDeposit,
            winningBalance = user.winningBalance - fromWinning,
            matchesJoined = user.matchesJoined + 1,
        )
        val newSlot = match.joinedCount + 1
        updateUser(updatedUser)
        updateMatch(match.copy(joinedCount = newSlot))
        insertParticipant(
            MatchParticipantEntity(
                matchId = match.id,
                userId = user.id,
                playerName = user.name,
                freeFireUid = user.freeFireUid,
                slotNumber = newSlot,
            ),
        )
        val bucketLabel = when {
            fromDeposit > 0 && fromWinning > 0 -> "Mixed"
            fromWinning > 0 -> CoinBucket.WINNING.name
            else -> CoinBucket.DEPOSIT.name
        }
        insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                type = TransactionType.MATCH_ENTRY.name,
                bucket = bucketLabel,
                amount = fee,
                signedDelta = -fee,
                description = "Joined ${match.title} (Slot #$newSlot)",
            ),
        )
        return JoinMatchResult.Success(newSlot)
    }

    @Transaction
    suspend fun creditInstantDepositAtomically(
        userId: Long,
        amount: Int,
        upiIdUsed: String,
        referenceId: String,
    ): SimpleTxResult {
        val cleanRef = referenceId.trim()
        if (amount < 1) return SimpleTxResult.Error("Invalid deposit amount.")
        if (cleanRef.isNotBlank() && getDepositByUtr(cleanRef) != null) {
            return SimpleTxResult.Error("This transaction reference ($cleanRef) was already credited.")
        }
        val user = getUserById(userId) ?: return SimpleTxResult.Error("Account not found.")
        val now = System.currentTimeMillis()
        val storedRef = cleanRef.ifBlank { "UPI$now" }
        insertDeposit(
            DepositRequestEntity(
                userId = user.id,
                userName = user.name,
                userEmail = user.email,
                amount = amount,
                upiIdUsed = upiIdUsed,
                utrNumber = storedRef,
                status = PaymentStatus.APPROVED.name,
                adminNote = "Auto-verified via UPI app callback",
                createdAt = now,
                resolvedAt = now,
            ),
        )
        updateUser(user.copy(depositBalance = user.depositBalance + amount))
        insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                type = TransactionType.DEPOSIT.name,
                bucket = CoinBucket.DEPOSIT.name,
                amount = amount,
                signedDelta = amount,
                description = "Instant UPI Deposit (Ref: $storedRef)",
                createdAt = now,
            ),
        )
        return SimpleTxResult.Success
    }

    @Transaction
    suspend fun creditRazorpayDepositAtomically(
        userId: Long,
        amount: Int,
        paymentId: String,
        orderId: String?,
        methodLabel: String = "Razorpay",
    ): SimpleTxResult {
        val cleanPaymentId = paymentId.trim()
        if (amount < 1) return SimpleTxResult.Error("Invalid deposit amount.")
        if (cleanPaymentId.isBlank()) {
            return SimpleTxResult.Error("Missing Razorpay payment ID.")
        }
        if (getDepositByUtr(cleanPaymentId) != null) {
            return SimpleTxResult.Error("This Razorpay payment ($cleanPaymentId) was already credited.")
        }
        val user = getUserById(userId) ?: return SimpleTxResult.Error("Account not found.")
        val now = System.currentTimeMillis()
        val noteSuffix = if (!orderId.isNullOrBlank()) " • Order: ${orderId.trim()}" else ""
        insertDeposit(
            DepositRequestEntity(
                userId = user.id,
                userName = user.name,
                userEmail = user.email,
                amount = amount,
                upiIdUsed = methodLabel,
                utrNumber = cleanPaymentId,
                status = PaymentStatus.APPROVED.name,
                adminNote = "Auto-credited via Razorpay$noteSuffix",
                createdAt = now,
                resolvedAt = now,
            ),
        )
        updateUser(user.copy(depositBalance = user.depositBalance + amount))
        insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                type = TransactionType.DEPOSIT.name,
                bucket = CoinBucket.DEPOSIT.name,
                amount = amount,
                signedDelta = amount,
                description = "Razorpay Deposit ($cleanPaymentId)",
                createdAt = now,
            ),
        )
        return SimpleTxResult.Success
    }

    @Transaction
    suspend fun approveDepositAtomically(requestId: Long, adminNote: String): Boolean {
        val req = getDepositById(requestId) ?: return false
        if (req.status != PaymentStatus.PENDING.name) return false
        val user = getUserById(req.userId) ?: return false
        updateDeposit(
            req.copy(
                status = PaymentStatus.APPROVED.name,
                adminNote = adminNote,
                resolvedAt = System.currentTimeMillis(),
            ),
        )
        updateUser(user.copy(depositBalance = user.depositBalance + req.amount))
        insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                type = TransactionType.DEPOSIT.name,
                bucket = CoinBucket.DEPOSIT.name,
                amount = req.amount,
                signedDelta = req.amount,
                description = "UPI Deposit approved (UTR: ${req.utrNumber})",
            ),
        )
        return true
    }

    @Transaction
    suspend fun rejectDepositAtomically(requestId: Long, adminNote: String): Boolean {
        val req = getDepositById(requestId) ?: return false
        if (req.status != PaymentStatus.PENDING.name) return false
        updateDeposit(
            req.copy(
                status = PaymentStatus.REJECTED.name,
                adminNote = adminNote,
                resolvedAt = System.currentTimeMillis(),
            ),
        )
        return true
    }

    @Transaction
    suspend fun createWithdrawalAtomically(
        userId: Long,
        amount: Int,
        upiId: String,
        minAmount: Int = 10,
    ): SimpleTxResult {
        val user = getUserById(userId) ?: return SimpleTxResult.Error("Account not found.")
        if (amount < minAmount) return SimpleTxResult.Error("Minimum withdrawal is $minAmount winning coins.")
        if (user.winningBalance < amount) {
            return SimpleTxResult.Error(
                "Only Winning Coins can be withdrawn. Available: ${user.winningBalance} coins.",
            )
        }
        updateUser(user.copy(winningBalance = user.winningBalance - amount))
        insertWithdrawal(
            WithdrawalRequestEntity(
                userId = user.id,
                userName = user.name,
                userEmail = user.email,
                amount = amount,
                userUpiId = upiId,
            ),
        )
        insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                type = TransactionType.WITHDRAWAL.name,
                bucket = CoinBucket.WINNING.name,
                amount = amount,
                signedDelta = -amount,
                description = "Withdrawal requested to $upiId",
            ),
        )
        return SimpleTxResult.Success
    }

    @Transaction
    suspend fun rejectWithdrawalAtomically(requestId: Long, adminNote: String): Boolean {
        val req = getWithdrawalById(requestId) ?: return false
        if (req.status != PaymentStatus.PENDING.name) return false
        val user = getUserById(req.userId) ?: return false
        updateWithdrawal(
            req.copy(
                status = PaymentStatus.REJECTED.name,
                adminNote = adminNote,
                resolvedAt = System.currentTimeMillis(),
            ),
        )
        updateUser(user.copy(winningBalance = user.winningBalance + req.amount))
        insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                type = TransactionType.REFUND.name,
                bucket = CoinBucket.WINNING.name,
                amount = req.amount,
                signedDelta = req.amount,
                description = "Withdrawal rejected & refunded ($adminNote)",
            ),
        )
        return true
    }

    @Transaction
    suspend fun adjustUserCoinsAtomically(
        userId: Long,
        amount: Int,
        isAdd: Boolean,
        bucket: CoinBucket,
        reason: String,
    ): SimpleTxResult {
        if (amount <= 0) return SimpleTxResult.Error("Amount must be greater than zero.")
        val user = getUserById(userId) ?: return SimpleTxResult.Error("User not found.")
        val newDeposit = when {
            bucket == CoinBucket.DEPOSIT && isAdd -> user.depositBalance + amount
            bucket == CoinBucket.DEPOSIT && !isAdd -> user.depositBalance - amount
            else -> user.depositBalance
        }
        val newWinning = when {
            bucket == CoinBucket.WINNING && isAdd -> user.winningBalance + amount
            bucket == CoinBucket.WINNING && !isAdd -> user.winningBalance - amount
            else -> user.winningBalance
        }
        if (newDeposit < 0 || newWinning < 0) {
            return SimpleTxResult.Error("Cannot deduct more than the user's ${bucket.label.lowercase()} balance.")
        }
        val earnedBump = if (bucket == CoinBucket.WINNING && isAdd) amount else 0
        updateUser(
            user.copy(
                depositBalance = newDeposit,
                winningBalance = newWinning,
                totalEarnedCoins = user.totalEarnedCoins + earnedBump,
            ),
        )
        insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                type = if (isAdd) TransactionType.ADMIN_ADD.name else TransactionType.ADMIN_DEDUCT.name,
                bucket = bucket.name,
                amount = amount,
                signedDelta = if (isAdd) amount else -amount,
                description = if (reason.isNotBlank()) reason else {
                    if (isAdd) "Admin added ${bucket.label} coins" else "Admin deducted ${bucket.label} coins"
                },
            ),
        )
        return SimpleTxResult.Success
    }

    @Transaction
    suspend fun distributeMatchResultsAtomically(
        matchId: Long,
        results: List<ParticipantPayoutInput>,
    ): SimpleTxResult {
        val match = getMatchById(matchId) ?: return SimpleTxResult.Error("Match not found.")
        val existingParticipants = getParticipantsForMatch(matchId).associateBy { it.id }

        for (input in results) {
            val participant = existingParticipants[input.participantId] ?: continue
            val deltaAward = input.coinsToAward - (if (participant.isPaidOut) participant.coinsAwarded else 0)
            val deltaKills = input.kills - participant.kills
            val wasWin = participant.isPaidOut && participant.placement == 1
            val isWinNow = input.placement == 1
            val deltaWins = (if (isWinNow) 1 else 0) - (if (wasWin) 1 else 0)

            updateParticipant(
                participant.copy(
                    placement = input.placement,
                    kills = input.kills,
                    isMostKill = input.isMostKill,
                    coinsAwarded = input.coinsToAward,
                    isPaidOut = true,
                ),
            )

            val user = getUserById(participant.userId) ?: continue
            val updatedWinning = (user.winningBalance + deltaAward).coerceAtLeast(0)
            val updatedEarned = (user.totalEarnedCoins + deltaAward).coerceAtLeast(0)
            val updatedKills = (user.totalKills + deltaKills).coerceAtLeast(0)
            val updatedWins = (user.totalWins + deltaWins).coerceAtLeast(0)

            updateUser(
                user.copy(
                    winningBalance = updatedWinning,
                    totalEarnedCoins = updatedEarned,
                    totalKills = updatedKills,
                    totalWins = updatedWins,
                ),
            )

            if (deltaAward > 0) {
                val placeLabel = if (input.placement > 0) "Rank #${input.placement}" else "Participant"
                val mkLabel = if (input.isMostKill) " • Most Kills" else ""
                insertTransaction(
                    WalletTransactionEntity(
                        userId = user.id,
                        type = TransactionType.WINNING.name,
                        bucket = CoinBucket.WINNING.name,
                        amount = deltaAward,
                        signedDelta = deltaAward,
                        description = "${match.title}: $placeLabel, ${input.kills} kills$mkLabel",
                    ),
                )
            }
        }

        updateMatch(match.copy(status = MatchStatus.COMPLETED.name))
        return SimpleTxResult.Success
    }

    @Transaction
    suspend fun claimDailyBonusAtomically(
        userId: Long,
        todayEpochDay: Long,
    ): DailyBonusResult {
        val config = getConfig() ?: AppConfigEntity()
        if (!config.dailyBonusEnabled || config.dailyBonusCoins <= 0) {
            return DailyBonusResult.Error("Daily bonus is currently paused by admin.")
        }
        val user = getUserById(userId) ?: return DailyBonusResult.Error("Account not found.")
        if (user.lastDailyClaimDay >= todayEpochDay) {
            return DailyBonusResult.Error("You already claimed today's bonus! Come back tomorrow.")
        }
        val newStreak = if (user.lastDailyClaimDay == todayEpochDay - 1L) user.dailyStreak + 1 else 1
        val reward = config.dailyBonusCoins
        updateUser(
            user.copy(
                depositBalance = user.depositBalance + reward,
                lastDailyClaimDay = todayEpochDay,
                dailyStreak = newStreak,
            ),
        )
        insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                type = TransactionType.DAILY_BONUS.name,
                bucket = CoinBucket.DEPOSIT.name,
                amount = reward,
                signedDelta = reward,
                description = "Daily check-in reward (Day $newStreak streak)",
            ),
        )
        return DailyBonusResult.Success(reward = reward, streak = newStreak)
    }

    @Transaction
    suspend fun redeemPromoCodeAtomically(
        userId: Long,
        rawCode: String,
    ): PromoRedeemResult {
        val cleanCode = rawCode.trim().uppercase()
        if (cleanCode.length < 3) return PromoRedeemResult.Error("Enter a valid gift code.")
        val promo = getPromoByCode(cleanCode)
            ?: return PromoRedeemResult.Error("Gift code \"$cleanCode\" not found.")
        if (!promo.isActive) {
            return PromoRedeemResult.Error("This gift code is currently paused or expired.")
        }
        if (promo.usedCount >= promo.maxUses) {
            return PromoRedeemResult.Error("All redemptions for \"$cleanCode\" have been claimed.")
        }
        if (getPromoRedemption(promo.id, userId) != null) {
            return PromoRedeemResult.Error("You have already redeemed \"$cleanCode\".")
        }
        val user = getUserById(userId) ?: return PromoRedeemResult.Error("Account not found.")
        updatePromoCode(promo.copy(usedCount = promo.usedCount + 1))
        insertPromoRedemption(PromoRedemptionEntity(promoId = promo.id, userId = userId))
        updateUser(user.copy(depositBalance = user.depositBalance + promo.rewardCoins))
        insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                type = TransactionType.PROMO_CODE.name,
                bucket = CoinBucket.DEPOSIT.name,
                amount = promo.rewardCoins,
                signedDelta = promo.rewardCoins,
                description = "Redeemed gift code $cleanCode",
            ),
        )
        return PromoRedeemResult.Success(code = cleanCode, reward = promo.rewardCoins)
    }

    @Transaction
    suspend fun submitYoutubeClaimAtomically(userId: Long, rawHandle: String): SimpleTxResult {
        val config = getConfig() ?: AppConfigEntity()
        if (!config.youtubeRewardEnabled || config.youtubeRewardCoins <= 0) {
            return SimpleTxResult.Error("YouTube subscribe reward is currently paused by admin.")
        }
        val cleanHandle = rawHandle.trim().take(48)
        if (cleanHandle.length < 2) {
            return SimpleTxResult.Error("Enter your YouTube @handle or channel name so admin can verify.")
        }
        val user = getUserById(userId) ?: return SimpleTxResult.Error("Account not found.")
        if (user.youtubeSubStatus == "APPROVED") {
            return SimpleTxResult.Error("You have already received your YouTube subscribe reward.")
        }
        if (user.youtubeSubStatus == "PENDING") {
            return SimpleTxResult.Error("Your subscription claim is already pending admin verification.")
        }
        updateUser(
            user.copy(
                youtubeSubStatus = "PENDING",
                youtubeHandle = cleanHandle,
                youtubeSubmittedAt = System.currentTimeMillis(),
            ),
        )
        return SimpleTxResult.Success
    }

    @Transaction
    suspend fun approveYoutubeClaimAtomically(userId: Long): SimpleTxResult {
        val user = getUserById(userId) ?: return SimpleTxResult.Error("User not found.")
        if (user.youtubeSubStatus == "APPROVED") {
            return SimpleTxResult.Error("Already approved and credited.")
        }
        if (user.youtubeSubStatus != "PENDING") {
            return SimpleTxResult.Error("No pending YouTube claim for this player.")
        }
        val config = getConfig() ?: AppConfigEntity()
        val reward = config.youtubeRewardCoins.coerceAtLeast(1)
        updateUser(
            user.copy(
                depositBalance = user.depositBalance + reward,
                youtubeSubStatus = "APPROVED",
            ),
        )
        insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                type = TransactionType.YOUTUBE_BONUS.name,
                bucket = CoinBucket.DEPOSIT.name,
                amount = reward,
                signedDelta = reward,
                description = "YouTube subscribe reward verified (${user.youtubeHandle})",
            ),
        )
        return SimpleTxResult.Success
    }

    @Transaction
    suspend fun rejectYoutubeClaimAtomically(userId: Long): SimpleTxResult {
        val user = getUserById(userId) ?: return SimpleTxResult.Error("User not found.")
        if (user.youtubeSubStatus != "PENDING") {
            return SimpleTxResult.Error("No pending YouTube claim for this player.")
        }
        updateUser(user.copy(youtubeSubStatus = "REJECTED"))
        return SimpleTxResult.Success
    }
}

sealed interface JoinMatchResult {
    data class Success(val slotNumber: Int) : JoinMatchResult
    data class Error(val message: String) : JoinMatchResult
}

sealed interface SimpleTxResult {
    data object Success : SimpleTxResult
    data class Error(val message: String) : SimpleTxResult
}

sealed interface DailyBonusResult {
    data class Success(val reward: Int, val streak: Int) : DailyBonusResult
    data class Error(val message: String) : DailyBonusResult
}

sealed interface PromoRedeemResult {
    data class Success(val code: String, val reward: Int) : PromoRedeemResult
    data class Error(val message: String) : PromoRedeemResult
}
