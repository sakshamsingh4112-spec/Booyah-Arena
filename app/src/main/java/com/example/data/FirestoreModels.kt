package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Thread-safe bi-directional ID mapper bridging Firestore String document IDs
 * with the Long IDs consumed by existing Compose UI screens.
 */
class FirestoreIdRegistry {
    private val nextId = AtomicLong(1L)
    private val docToLong = ConcurrentHashMap<String, Long>()
    private val longToDoc = ConcurrentHashMap<Long, String>()

    fun toLong(namespace: String, docId: String): Long {
        if (docId.isBlank()) return 0L
        val key = "$namespace:$docId"
        return docToLong.computeIfAbsent(key) {
            val id = nextId.getAndIncrement()
            longToDoc[id] = docId
            id
        }
    }

    fun toDocId(localId: Long): String? = longToDoc[localId]
}

@Keep
@IgnoreExtraProperties
data class FsAppConfig(
    @DocumentId val id: String = "",
    val depositUpiId: String = DEFAULT_UPI_ID,
    val depositPayeeName: String = DEFAULT_PAYEE_NAME,
    val bannerPreset: String = BannerPreset.HERO_DEFAULT.name,
    val customBannerPath: String = "",
    val bannerHeadline: String = "DROP IN. FRAG.\nCLAIM BOOYAH.",
    val bannerEnabled: Boolean = true,
    val referralRewardCoins: Long = REFERRAL_REWARD_COINS.toLong(),
    val minDepositAmount: Long = 10L,
    val minWithdrawalAmount: Long = 10L,
    val supportContact: String = DEFAULT_SUPPORT_WHATSAPP,
    val maintenanceMode: Boolean = false,
    val gatewayProvider: String = PaymentGatewayProvider.RAZORPAY.name,
    val gatewayEnabled: Boolean = false,
    val gatewayKeyId: String = "",
    val gatewayBackendUrl: String = "",
    val dailyBonusEnabled: Boolean = false,
    val dailyBonusCoins: Long = 2L,
    val flashOfferEnabled: Boolean = false,
    val flashOfferText: String = "",
    val youtubeRewardEnabled: Boolean = true,
    val youtubeChannelName: String = "Booyah Arena Official",
    val youtubeChannelUrl: String = "",
    val youtubeRewardCoins: Long = 2L,
    val appDownloadUrl: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(): AppConfigEntity = AppConfigEntity(
        id = 1,
        depositUpiId = depositUpiId.ifBlank { DEFAULT_UPI_ID },
        depositPayeeName = depositPayeeName.ifBlank { DEFAULT_PAYEE_NAME },
        bannerPreset = BannerPreset.fromName(bannerPreset).name,
        customBannerPath = customBannerPath,
        bannerHeadline = bannerHeadline,
        bannerEnabled = bannerEnabled,
        referralRewardCoins = referralRewardCoins.toInt().coerceAtLeast(0),
        minDepositAmount = minDepositAmount.toInt().coerceAtLeast(1),
        minWithdrawalAmount = minWithdrawalAmount.toInt().coerceAtLeast(1),
        supportContact = supportContact.ifBlank { DEFAULT_SUPPORT_WHATSAPP },
        maintenanceMode = maintenanceMode,
        gatewayProvider = PaymentGatewayProvider.fromName(gatewayProvider).name,
        gatewayEnabled = gatewayEnabled,
        gatewayKeyId = gatewayKeyId,
        gatewayBackendUrl = gatewayBackendUrl,
        dailyBonusEnabled = false,
        dailyBonusCoins = dailyBonusCoins.toInt().coerceAtLeast(0),
        flashOfferEnabled = flashOfferEnabled,
        flashOfferText = flashOfferText,
        youtubeRewardEnabled = youtubeRewardEnabled,
        youtubeChannelName = youtubeChannelName,
        youtubeChannelUrl = youtubeChannelUrl,
        youtubeRewardCoins = youtubeRewardCoins.toInt().coerceAtLeast(0),
        updatedAt = (updatedAt ?: Timestamp.now()).toDate().time,
    )
}

@Keep
@IgnoreExtraProperties
data class FsUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val freeFireUid: String = "",
    val email: String = "",
    val phone: String = "",
    val referralCode: String = "",
    val referredByCode: String = "",
    val lastPromoCode: String = "",
    val depositBalance: Long = 0L,
    val winningBalance: Long = 0L,
    val totalEarnedCoins: Long = 0L,
    val totalKills: Long = 0L,
    val totalWins: Long = 0L,
    val matchesJoined: Long = 0L,
    val referralCount: Long = 0L,
    val referralCoinsEarned: Long = 0L,
    val youtubeSubStatus: String = "NONE",
    val youtubeHandle: String = "",
    val youtubeSubmittedAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(ids: FirestoreIdRegistry, verifiedAdminUid: String?): UserEntity {
        val effectiveUid = userId.ifBlank { id }
        val isVerifiedAdmin = if (verifiedAdminUid != null && effectiveUid == verifiedAdminUid) {
            email.equals(ADMIN_EMAIL, ignoreCase = true)
        } else {
            email.equals(ADMIN_EMAIL, ignoreCase = true)
        }
        return UserEntity(
            id = ids.toLong("user", effectiveUid),
            name = name.ifBlank { "Player" },
            freeFireUid = freeFireUid,
            email = email,
            phone = phone,
            passwordHash = "",
            passwordSalt = "",
            referralCode = referralCode,
            referredByCode = referredByCode.ifBlank { null },
            isAdmin = isVerifiedAdmin,
            depositBalance = depositBalance.toInt(),
            winningBalance = winningBalance.toInt(),
            totalEarnedCoins = totalEarnedCoins.toInt(),
            totalKills = totalKills.toInt(),
            totalWins = totalWins.toInt(),
            matchesJoined = matchesJoined.toInt(),
            referralCount = referralCount.toInt(),
            referralCoinsEarned = referralCoinsEarned.toInt(),
            youtubeSubStatus = youtubeSubStatus,
            youtubeHandle = youtubeHandle,
            youtubeSubmittedAt = youtubeSubmittedAt,
            createdAt = (createdAt ?: Timestamp(0, 0)).toDate().time,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FsLeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val totalEarnedCoins: Long = 0L,
    val totalWins: Long = 0L,
    val totalKills: Long = 0L,
    val matchesJoined: Long = 0L,
    val publicEntry: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(ids: FirestoreIdRegistry): UserEntity {
        val effectiveUid = userId.ifBlank { id }
        return UserEntity(
            id = ids.toLong("user", effectiveUid),
            name = name.ifBlank { "Player" },
            freeFireUid = "",
            email = "",
            phone = "",
            passwordHash = "",
            passwordSalt = "",
            referralCode = "",
            totalEarnedCoins = totalEarnedCoins.toInt(),
            totalKills = totalKills.toInt(),
            totalWins = totalWins.toInt(),
            matchesJoined = matchesJoined.toInt(),
            createdAt = (updatedAt ?: Timestamp(0, 0)).toDate().time,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FsReferralRecord(
    @DocumentId val id: String = "",
    val referrerUid: String = "",
    val referredUid: String = "",
    val referredName: String = "",
    val referralCode: String = "",
    val rewardCoins: Long = 0L,
    val credited: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toEntity(ids: FirestoreIdRegistry): UserEntity = UserEntity(
        id = ids.toLong("user", referredUid.ifBlank { id }),
        name = referredName.ifBlank { "Player" },
        freeFireUid = "",
        email = "",
        passwordHash = "",
        passwordSalt = "",
        referralCode = referralCode,
        referralCoinsEarned = rewardCoins.toInt(),
        createdAt = (createdAt ?: Timestamp(0, 0)).toDate().time,
    )
}

@Keep
@IgnoreExtraProperties
data class FsMatch(
    @DocumentId val id: String = "",
    val title: String = "",
    val mode: String = TournamentMode.BR_FULL_MAP.name,
    val mapName: String = "Bermuda",
    val entryFee: Long = 10L,
    val prizeSummary: String = "",
    val perKillReward: Long = 0L,
    val firstPrize: Long = 0L,
    val secondPrize: Long = 0L,
    val thirdPrize: Long = 0L,
    val mostKillReward: Long = 0L,
    val winReward: Long = 0L,
    val maxSlots: Long = 48L,
    val joinedCount: Long = 0L,
    val scheduledAtMillis: Long = 0L,
    val roomId: String = "",
    val roomPassword: String = "",
    val status: String = MatchStatus.UPCOMING.name,
    val visible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(ids: FirestoreIdRegistry): TournamentMatchEntity = TournamentMatchEntity(
        id = ids.toLong("match", id),
        title = title,
        mode = TournamentMode.fromName(mode).name,
        mapName = mapName,
        entryFee = entryFee.toInt(),
        prizeSummary = prizeSummary,
        perKillReward = perKillReward.toInt(),
        firstPrize = firstPrize.toInt(),
        secondPrize = secondPrize.toInt(),
        thirdPrize = thirdPrize.toInt(),
        mostKillReward = mostKillReward.toInt(),
        winReward = winReward.toInt(),
        maxSlots = maxSlots.toInt(),
        joinedCount = joinedCount.toInt(),
        scheduledAtMillis = scheduledAtMillis,
        roomId = roomId,
        roomPassword = roomPassword,
        status = MatchStatus.fromName(status).name,
        createdAt = (createdAt ?: Timestamp(0, 0)).toDate().time,
    )
}

@Keep
@IgnoreExtraProperties
data class FsParticipant(
    @DocumentId val id: String = "",
    val matchId: String = "",
    val userId: String = "",
    val playerName: String = "",
    val freeFireUid: String = "",
    val slotNumber: Long = 1L,
    val kills: Long = 0L,
    val placement: Long = 0L,
    val coinsAwarded: Long = 0L,
    val mostKill: Boolean = false,
    val paidOut: Boolean = false,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(ids: FirestoreIdRegistry): MatchParticipantEntity = MatchParticipantEntity(
        id = ids.toLong("participant", "${matchId}_$userId"),
        matchId = ids.toLong("match", matchId),
        userId = ids.toLong("user", userId),
        playerName = playerName,
        freeFireUid = freeFireUid,
        slotNumber = slotNumber.toInt(),
        kills = kills.toInt(),
        placement = placement.toInt(),
        coinsAwarded = coinsAwarded.toInt(),
        isMostKill = mostKill,
        isPaidOut = paidOut,
        joinedAt = (joinedAt ?: Timestamp(0, 0)).toDate().time,
    )
}

@Keep
@IgnoreExtraProperties
data class FsDepositRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val amount: Long = 0L,
    val upiIdUsed: String = "",
    val utrNumber: String = "",
    val status: String = PaymentStatus.PENDING.name,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val resolvedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(ids: FirestoreIdRegistry): DepositRequestEntity = DepositRequestEntity(
        id = ids.toLong("deposit", id),
        userId = ids.toLong("user", userId),
        userName = userName,
        userEmail = userEmail,
        amount = amount.toInt(),
        upiIdUsed = upiIdUsed,
        utrNumber = utrNumber,
        status = PaymentStatus.fromName(status).name,
        adminNote = adminNote,
        createdAt = (createdAt ?: Timestamp(0, 0)).toDate().time,
        resolvedAt = resolvedAt?.toDate()?.time,
    )
}

@Keep
@IgnoreExtraProperties
data class FsWithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val amount: Long = 0L,
    val userUpiId: String = "",
    val status: String = PaymentStatus.PENDING.name,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val resolvedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(ids: FirestoreIdRegistry): WithdrawalRequestEntity = WithdrawalRequestEntity(
        id = ids.toLong("withdrawal", id),
        userId = ids.toLong("user", userId),
        userName = userName,
        userEmail = userEmail,
        amount = amount.toInt(),
        userUpiId = userUpiId,
        status = PaymentStatus.fromName(status).name,
        adminNote = adminNote,
        createdAt = (createdAt ?: Timestamp(0, 0)).toDate().time,
        resolvedAt = resolvedAt?.toDate()?.time,
    )
}

@Keep
@IgnoreExtraProperties
data class FsTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = TransactionType.DEPOSIT.name,
    val bucket: String = CoinBucket.DEPOSIT.name,
    val amount: Long = 0L,
    val signedDelta: Long = 0L,
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toEntity(ids: FirestoreIdRegistry): WalletTransactionEntity = WalletTransactionEntity(
        id = ids.toLong("tx", id),
        userId = ids.toLong("user", userId),
        type = TransactionType.fromName(type).name,
        bucket = bucket,
        amount = amount.toInt(),
        signedDelta = signedDelta.toInt(),
        description = description,
        createdAt = (createdAt ?: Timestamp(0, 0)).toDate().time,
    )
}

@Keep
@IgnoreExtraProperties
data class FsAnnouncement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val priority: String = AnnouncementPriority.INFO.name,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(ids: FirestoreIdRegistry): AnnouncementEntity = AnnouncementEntity(
        id = ids.toLong("announcement", id),
        title = title,
        message = message,
        priority = AnnouncementPriority.fromName(priority).name,
        isActive = active,
        createdAt = (createdAt ?: Timestamp(0, 0)).toDate().time,
    )
}

@Keep
@IgnoreExtraProperties
data class FsNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val targetType: String = NotificationTarget.ALL_USERS.name,
    val targetMatchId: String = "",
    val targetMatchTitle: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val visible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toEntity(ids: FirestoreIdRegistry): AppNotificationEntity = AppNotificationEntity(
        id = ids.toLong("notification", id),
        title = title,
        message = message,
        targetType = NotificationTarget.fromName(targetType).name,
        targetMatchId = if (targetMatchId.isBlank()) null else ids.toLong("match", targetMatchId),
        targetMatchTitle = targetMatchTitle,
        roomId = roomId,
        roomPassword = roomPassword,
        createdAt = (createdAt ?: Timestamp(0, 0)).toDate().time,
    )
}

@Keep
@IgnoreExtraProperties
data class FsPromoCode(
    @DocumentId val id: String = "",
    val code: String = "",
    val rewardCoins: Long = 10L,
    val maxUses: Long = 10L,
    val usedCount: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(ids: FirestoreIdRegistry): PromoCodeEntity = PromoCodeEntity(
        id = ids.toLong("promo", id),
        code = code,
        rewardCoins = rewardCoins.toInt(),
        maxUses = maxUses.toInt(),
        usedCount = usedCount.toInt(),
        isActive = active,
        createdAt = (createdAt ?: Timestamp(0, 0)).toDate().time,
    )
}
