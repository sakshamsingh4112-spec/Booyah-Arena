package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        TournamentMatchEntity::class,
        MatchParticipantEntity::class,
        DepositRequestEntity::class,
        WithdrawalRequestEntity::class,
        WalletTransactionEntity::class,
        AppConfigEntity::class,
        AnnouncementEntity::class,
        AppNotificationEntity::class,
        NotificationReadEntity::class,
        PromoCodeEntity::class,
        PromoRedemptionEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class BooyahDatabase : RoomDatabase() {
    abstract fun booyahDao(): BooyahDao

    companion object {
        @Volatile
        private var INSTANCE: BooyahDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_config ADD COLUMN bannerPreset TEXT NOT NULL DEFAULT 'HERO_DEFAULT'")
                db.execSQL("ALTER TABLE app_config ADD COLUMN customBannerPath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE app_config ADD COLUMN bannerHeadline TEXT NOT NULL DEFAULT 'DROP IN. FRAG.\nCLAIM BOOYAH.'")
                db.execSQL("ALTER TABLE app_config ADD COLUMN bannerEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_config ADD COLUMN referralRewardCoins INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_config ADD COLUMN minDepositAmount INTEGER NOT NULL DEFAULT 10")
                db.execSQL("ALTER TABLE app_config ADD COLUMN minWithdrawalAmount INTEGER NOT NULL DEFAULT 10")
                db.execSQL("ALTER TABLE app_config ADD COLUMN supportContact TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE app_config ADD COLUMN maintenanceMode INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS announcements (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        message TEXT NOT NULL,
                        priority TEXT NOT NULL,
                        isActive INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS app_notifications (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        message TEXT NOT NULL,
                        targetType TEXT NOT NULL,
                        targetMatchId INTEGER,
                        targetMatchTitle TEXT NOT NULL,
                        roomId TEXT NOT NULL,
                        roomPassword TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS notification_reads (
                        notificationId INTEGER NOT NULL,
                        userId INTEGER NOT NULL,
                        readAt INTEGER NOT NULL,
                        PRIMARY KEY(notificationId, userId)
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_config ADD COLUMN gatewayProvider TEXT NOT NULL DEFAULT 'RAZORPAY'")
                db.execSQL("ALTER TABLE app_config ADD COLUMN gatewayEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_config ADD COLUMN gatewayKeyId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE app_config ADD COLUMN gatewayBackendUrl TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN lastDailyClaimDay INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE users ADD COLUMN dailyStreak INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_config ADD COLUMN dailyBonusEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_config ADD COLUMN dailyBonusCoins INTEGER NOT NULL DEFAULT 2")
                db.execSQL("ALTER TABLE app_config ADD COLUMN flashOfferEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_config ADD COLUMN flashOfferText TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS promo_codes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        code TEXT NOT NULL,
                        rewardCoins INTEGER NOT NULL,
                        maxUses INTEGER NOT NULL,
                        usedCount INTEGER NOT NULL,
                        isActive INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_promo_codes_code ON promo_codes (code)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS promo_redemptions (
                        promoId INTEGER NOT NULL,
                        userId INTEGER NOT NULL,
                        redeemedAt INTEGER NOT NULL,
                        PRIMARY KEY(promoId, userId)
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN youtubeSubStatus TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE users ADD COLUMN youtubeHandle TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN youtubeSubmittedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_config ADD COLUMN youtubeRewardEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_config ADD COLUMN youtubeChannelName TEXT NOT NULL DEFAULT 'Booyah Arena Official'")
                db.execSQL("ALTER TABLE app_config ADD COLUMN youtubeChannelUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE app_config ADD COLUMN youtubeRewardCoins INTEGER NOT NULL DEFAULT 2")
            }
        }

        fun getInstance(context: Context): BooyahDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): BooyahDatabase {
            return Room.databaseBuilder(
                context,
                BooyahDatabase::class.java,
                "booyah_arena.db",
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .addCallback(
                    object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.booyahDao()?.upsertConfig(
                                    AppConfigEntity(
                                        id = 1,
                                        depositUpiId = DEFAULT_UPI_ID,
                                        depositPayeeName = DEFAULT_PAYEE_NAME,
                                    ),
                                )
                            }
                        }
                    },
                )
                .build()
        }
    }
}

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "booyah_session")

class SessionStore(private val context: Context) {
    private val keyUserId = longPreferencesKey("active_user_id")

    val activeUserIdFlow: Flow<Long?> = context.sessionDataStore.data.map { prefs ->
        prefs[keyUserId]?.takeIf { it > 0L }
    }

    suspend fun setActiveUserId(userId: Long) {
        context.sessionDataStore.edit { prefs ->
            prefs[keyUserId] = userId
        }
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(keyUserId)
        }
    }
}
