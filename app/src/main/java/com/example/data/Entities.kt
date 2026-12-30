package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

const val ADMIN_EMAIL = "sakshamsingh4112@gmail.com"
const val DEFAULT_UPI_ID = "saksham4112@fam"
const val DEFAULT_PAYEE_NAME = "Booyah Arena"
const val DEFAULT_SUPPORT_WHATSAPP = "7054435177"
const val REFERRAL_REWARD_COINS = 1

enum class TournamentMode(
    val displayName: String,
    val shortName: String,
    val defaultEntryFee: Int,
    val defaultMaxSlots: Int,
    val perKillReward: Int = 0,
    val firstPrize: Int = 0,
    val secondPrize: Int = 0,
    val thirdPrize: Int = 0,
    val mostKillReward: Int = 0,
    val winReward: Int = 0,
    val prizeSummary: String,
    val rulesText: String,
) {
    BR_FULL_MAP(
        displayName = "BR Full Map",
        shortName = "BR Full",
        defaultEntryFee = 10,
        defaultMaxSlots = 48,
        perKillReward = 7,
        prizeSummary = "7 Coins / Kill",
        rulesText = "Entry 10 coins. Earn 7 coins per confirmed kill.",
    ),
    BR_SURVIVAL(
        displayName = "BR Survival",
        shortName = "Survival",
        defaultEntryFee = 80,
        defaultMaxSlots = 48,
        firstPrize = 180,
        secondPrize = 150,
        thirdPrize = 120,
        mostKillReward = 145,
        prizeSummary = "1st: 180 | 2nd: 150 | 3rd: 120 | Most Kill: 145",
        rulesText = "Entry 80 coins. 1st: 180, 2nd: 150, 3rd: 120 coins & Most Kill: 145 coins.",
    ),
    CS_4V4(
        displayName = "CS 4v4",
        shortName = "CS 4v4",
        defaultEntryFee = 50,
        defaultMaxSlots = 8,
        winReward = 80,
        prizeSummary = "80 Coins / Winner",
        rulesText = "Entry 50 coins per player. Winning team earns 80 coins per player.",
    ),
    CS_1V1_HEADSHOT(
        displayName = "CS 1v1 Headshot",
        shortName = "CS 1v1 HS",
        defaultEntryFee = 80,
        defaultMaxSlots = 2,
        winReward = 125,
        prizeSummary = "125 Coins Winner",
        rulesText = "Entry 80 coins. Headshot only duel — winner takes 125 coins.",
    ),
    BR_HIGH_ENTRY(
        displayName = "High Entry BR Full Map",
        shortName = "High Entry",
        defaultEntryFee = 500,
        defaultMaxSlots = 48,
        perKillReward = 370,
        prizeSummary = "370 Coins / Kill",
        rulesText = "High stakes BR Full Map. Entry 500 coins, 370 coins per kill.",
    );

    companion object {
        fun fromName(name: String): TournamentMode =
            entries.firstOrNull { it.name == name } ?: BR_FULL_MAP
    }
}

enum class MatchStatus(val label: String) {
    UPCOMING("UPCOMING"),
    LIVE("LIVE"),
    COMPLETED("COMPLETED"),
    CANCELLED("CANCELLED");

    companion object {
        fun fromName(name: String): MatchStatus =
            entries.firstOrNull { it.name == name } ?: UPCOMING
    }
}

enum class PaymentStatus(val label: String) {
    PENDING("PENDING"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED");

    companion object {
        fun fromName(name: String): PaymentStatus =
            entries.firstOrNull { it.name == name } ?: PENDING
    }
}

enum class TransactionType(val label: String) {
    DEPOSIT("Deposit"),
    WITHDRAWAL("Withdrawal"),
    MATCH_ENTRY("Match Entry"),
    WINNING("Match Winning"),
    REFERRAL("Referral Bonus"),
    ADMIN_ADD("Admin Credit"),
    ADMIN_DEDUCT("Admin Deduction"),
    REFUND("Refund"),
    DAILY_BONUS("Daily Bonus"),
    PROMO_CODE("Gift Code"),
    YOUTUBE_BONUS("YouTube Bonus");

    companion object {
        fun fromName(name: String): TransactionType =
            entries.firstOrNull { it.name == name } ?: DEPOSIT
    }
}

enum class CoinBucket(val label: String) {
    DEPOSIT("Deposit"),
    WINNING("Winning"),
}

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["email"], unique = true),
        Index(value = ["referralCode"], unique = true),
    ],
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val freeFireUid: String,
    val email: String,
    val phone: String = "",
    val passwordHash: String,
    val passwordSalt: String,
    val referralCode: String,
    val referredByCode: String? = null,
    val isAdmin: Boolean = false,
    val depositBalance: Int = 0,
    val winningBalance: Int = 0,
    val totalEarnedCoins: Int = 0,
    val totalKills: Int = 0,
    val totalWins: Int = 0,
    val matchesJoined: Int = 0,
    val referralCount: Int = 0,
    val referralCoinsEarned: Int = 0,
    val lastDailyClaimDay: Long = 0L,
    val dailyStreak: Int = 0,
    val youtubeSubStatus: String = "NONE",
    val youtubeHandle: String = "",
    val youtubeSubmittedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val totalBalance: Int get() = depositBalance + winningBalance
}

@Entity(tableName = "matches")
data class TournamentMatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val mode: String,
    val mapName: String,
    val entryFee: Int,
    val prizeSummary: String,
    val perKillReward: Int = 0,
    val firstPrize: Int = 0,
    val secondPrize: Int = 0,
    val thirdPrize: Int = 0,
    val mostKillReward: Int = 0,
    val winReward: Int = 0,
    val maxSlots: Int,
    val joinedCount: Int = 0,
    val scheduledAtMillis: Long,
    val roomId: String = "",
    val roomPassword: String = "",
    val status: String = MatchStatus.UPCOMING.name,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val modeEnum: TournamentMode get() = TournamentMode.fromName(mode)
    val statusEnum: MatchStatus get() = MatchStatus.fromName(status)
    val slotsLeft: Int get() = (maxSlots - joinedCount).coerceAtLeast(0)
}

@Entity(
    tableName = "match_participants",
    indices = [
        Index(value = ["matchId", "userId"], unique = true),
        Index(value = ["matchId"]),
        Index(value = ["userId"]),
    ],
)
data class MatchParticipantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val matchId: Long,
    val userId: Long,
    val playerName: String,
    val freeFireUid: String,
    val slotNumber: Int,
    val kills: Int = 0,
    val placement: Int = 0,
    val coinsAwarded: Int = 0,
    val isMostKill: Boolean = false,
    val isPaidOut: Boolean = false,
    val joinedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "deposit_requests",
    indices = [Index(value = ["userId"])],
)
data class DepositRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: Long,
    val userName: String,
    val userEmail: String,
    val amount: Int,
    val upiIdUsed: String,
    val utrNumber: String,
    val status: String = PaymentStatus.PENDING.name,
    val adminNote: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null,
)

@Entity(
    tableName = "withdrawal_requests",
    indices = [Index(value = ["userId"])],
)
data class WithdrawalRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: Long,
    val userName: String,
    val userEmail: String,
    val amount: Int,
    val userUpiId: String,
    val status: String = PaymentStatus.PENDING.name,
    val adminNote: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null,
)

@Entity(
    tableName = "wallet_transactions",
    indices = [Index(value = ["userId"])],
)
data class WalletTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: Long,
    val type: String,
    val bucket: String,
    val amount: Int,
    val signedDelta: Int,
    val description: String,
    val createdAt: Long = System.currentTimeMillis(),
)

enum class AnnouncementPriority(val label: String) {
    INFO("INFO"),
    IMPORTANT("IMPORTANT"),
    OFFER("OFFER"),
    ALERT("ALERT");

    companion object {
        fun fromName(name: String): AnnouncementPriority =
            entries.firstOrNull { it.name == name } ?: INFO
    }
}

enum class BannerPreset(val label: String) {
    HERO_DEFAULT("Championship Fire"),
    AUTH_ARENA("Tournament Stage"),
    MODE_BR("Battle Royale Dusk"),
    CUSTOM("Custom Image");

    companion object {
        fun fromName(name: String): BannerPreset =
            entries.firstOrNull { it.name == name } ?: HERO_DEFAULT
    }
}

enum class NotificationTarget(val label: String) {
    ALL_USERS("All Users"),
    MATCH_PLAYERS("Match Players");

    companion object {
        fun fromName(name: String): NotificationTarget =
            entries.firstOrNull { it.name == name } ?: ALL_USERS
    }
}

enum class PaymentGatewayProvider(val label: String) {
    RAZORPAY("Razorpay"),
    CASHFREE("Cashfree"),
    PHONEPE_PG("PhonePe PG"),
    PAYTM_PG("Paytm PG");

    companion object {
        fun fromName(name: String): PaymentGatewayProvider =
            entries.firstOrNull { it.name == name } ?: RAZORPAY
    }
}

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey val id: Int = 1,
    val depositUpiId: String = DEFAULT_UPI_ID,
    val depositPayeeName: String = DEFAULT_PAYEE_NAME,
    val bannerPreset: String = BannerPreset.HERO_DEFAULT.name,
    val customBannerPath: String = "",
    val bannerHeadline: String = "DROP IN. FRAG.\nCLAIM BOOYAH.",
    val bannerEnabled: Boolean = true,
    val referralRewardCoins: Int = REFERRAL_REWARD_COINS,
    val minDepositAmount: Int = 10,
    val minWithdrawalAmount: Int = 10,
    val supportContact: String = DEFAULT_SUPPORT_WHATSAPP,
    val maintenanceMode: Boolean = false,
    val gatewayProvider: String = PaymentGatewayProvider.RAZORPAY.name,
    val gatewayEnabled: Boolean = false,
    val gatewayKeyId: String = "",
    val gatewayBackendUrl: String = "",
    val dailyBonusEnabled: Boolean = false,
    val dailyBonusCoins: Int = 2,
    val flashOfferEnabled: Boolean = false,
    val flashOfferText: String = "",
    val youtubeRewardEnabled: Boolean = true,
    val youtubeChannelName: String = "Booyah Arena Official",
    val youtubeChannelUrl: String = "",
    val youtubeRewardCoins: Int = 2,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "announcements")
data class AnnouncementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val message: String,
    val priority: String = AnnouncementPriority.INFO.name,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "app_notifications")
data class AppNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val message: String,
    val targetType: String = NotificationTarget.ALL_USERS.name,
    val targetMatchId: Long? = null,
    val targetMatchTitle: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "notification_reads",
    primaryKeys = ["notificationId", "userId"],
)
data class NotificationReadEntity(
    val notificationId: Long,
    val userId: Long,
    val readAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "promo_codes",
    indices = [Index(value = ["code"], unique = true)],
)
data class PromoCodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val code: String,
    val rewardCoins: Int,
    val maxUses: Int,
    val usedCount: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "promo_redemptions",
    primaryKeys = ["promoId", "userId"],
)
data class PromoRedemptionEntity(
    val promoId: Long,
    val userId: Long,
    val redeemedAt: Long = System.currentTimeMillis(),
)

data class ParticipantPayoutInput(
    val participantId: Long,
    val userId: Long,
    val placement: Int,
    val kills: Int,
    val isMostKill: Boolean,
    val coinsToAward: Int,
)
