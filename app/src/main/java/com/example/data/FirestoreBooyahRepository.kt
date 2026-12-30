package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.util.SecurityUtil
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val TAG = "FirestoreRepo"

@OptIn(ExperimentalCoroutinesApi::class)
class FirestoreBooyahRepository(
    private val db: FirebaseFirestore,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    val ids = FirestoreIdRegistry()

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google first.")

    private fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun defaultConfigEntity(): AppConfigEntity = AppConfigEntity(
        id = 1,
        depositUpiId = DEFAULT_UPI_ID,
        depositPayeeName = DEFAULT_PAYEE_NAME,
        supportContact = DEFAULT_SUPPORT_WHATSAPP,
    )

    private fun defaultConfigMap(): Map<String, Any> = mapOf(
        "depositUpiId" to DEFAULT_UPI_ID,
        "depositPayeeName" to DEFAULT_PAYEE_NAME,
        "bannerPreset" to BannerPreset.HERO_DEFAULT.name,
        "customBannerPath" to "",
        "bannerHeadline" to "DROP IN. FRAG.\nCLAIM BOOYAH.",
        "bannerEnabled" to true,
        "referralRewardCoins" to REFERRAL_REWARD_COINS.toLong(),
        "minDepositAmount" to 10L,
        "minWithdrawalAmount" to 10L,
        "supportContact" to DEFAULT_SUPPORT_WHATSAPP,
        "maintenanceMode" to false,
        "gatewayProvider" to PaymentGatewayProvider.RAZORPAY.name,
        "gatewayEnabled" to false,
        "gatewayKeyId" to "",
        "gatewayBackendUrl" to "",
        "dailyBonusEnabled" to false,
        "dailyBonusCoins" to 2L,
        "flashOfferEnabled" to false,
        "flashOfferText" to "",
        "youtubeRewardEnabled" to true,
        "youtubeChannelName" to "Booyah Arena Official",
        "youtubeChannelUrl" to "",
        "youtubeRewardCoins" to 2L,
        "appDownloadUrl" to "",
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private val _appDownloadUrl = MutableStateFlow("")
    val appDownloadUrl: StateFlow<String> = _appDownloadUrl.asStateFlow()

    private val _cloudSyncError = MutableStateFlow<String?>(null)
    val cloudSyncError: StateFlow<String?> = _cloudSyncError.asStateFlow()

    fun clearCloudSyncError() {
        _cloudSyncError.value = null
    }

    private fun <T> Flow<T>.handleStreamError(op: OperationType, path: String, fallback: T): Flow<T> =
        catch { error ->
            val fsError = extractFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: error
            if (auth.currentUser != null) {
                handleFirestoreError(toLog, op, path)
                if (path == "users" || path.startsWith("users/")) {
                    _cloudSyncError.value = toLog.localizedMessage ?: "Cloud sync error on $path"
                }
            }
            emit(fallback)
        }

    // ---------- Initial User Sync on Google Sign-In ----------
    suspend fun ensureUserProfileExists(firebaseUser: FirebaseUser): Result<UserEntity> {
        val uid = firebaseUser.uid
        val docPath = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val email = firebaseUser.email?.trim()?.lowercase().orEmpty()
            val fallbackName = firebaseUser.displayName?.trim()?.takeIf { it.length >= 2 }
                ?: email.substringBefore("@").ifBlank { "Player" }

            if (!snap.exists()) {
                var code = SecurityUtil.generateReferralCode()
                // Best-effort check for unique referral code
                var tries = 0
                while (tries < 5) {
                    val codeSnap = db.collection("referral_codes").document(code).get().await()
                    if (!codeSnap.exists()) break
                    code = SecurityUtil.generateReferralCode()
                    tries++
                }

                val batch = db.batch()
                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "name" to fallbackName.take(80),
                        "freeFireUid" to "",
                        "email" to email.take(160),
                        "phone" to (firebaseUser.phoneNumber.orEmpty().take(30)),
                        "referralCode" to code,
                        "depositBalance" to 0L,
                        "winningBalance" to 0L,
                        "totalEarnedCoins" to 0L,
                        "totalKills" to 0L,
                        "totalWins" to 0L,
                        "matchesJoined" to 0L,
                        "referralCount" to 0L,
                        "referralCoinsEarned" to 0L,
                        "youtubeSubStatus" to "NONE",
                        "youtubeHandle" to "",
                        "youtubeSubmittedAt" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.set(
                    db.collection("leaderboard").document(uid),
                    mapOf(
                        "userId" to uid,
                        "name" to fallbackName.take(80),
                        "totalEarnedCoins" to 0L,
                        "totalWins" to 0L,
                        "totalKills" to 0L,
                        "matchesJoined" to 0L,
                        "publicEntry" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.set(
                    db.collection("referral_codes").document(code),
                    mapOf(
                        "ownerUid" to uid,
                        "ownerName" to fallbackName.take(80),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.commit().await()
            }

            // If verified admin signs in and /config/app doesn't exist yet, initialize it live
            if (email.equals(ADMIN_EMAIL, ignoreCase = true) && firebaseUser.isEmailVerified) {
                val cfgRef = db.collection("config").document("app")
                val cfgSnap = cfgRef.get().await()
                if (!cfgSnap.exists()) {
                    cfgRef.set(defaultConfigMap()).await()
                }
            }

            val latest = userRef.get().await()
                .toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Could not load player profile."))
            val entity = latest.toEntity(ids, verifiedAdminUid = if (firebaseUser.isEmailVerified) uid else null)
            Result.success(entity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // ---------- Real-Time Observation Flows ----------
    fun observeCurrentUser(uid: String): Flow<UserEntity?> {
        if (uid.isBlank()) return flowOf(null)
        val verifiedAdmin = if (isCurrentUserAdmin()) uid else null
        return db.collection("users").document(uid)
            .snapshots()
            .map { snap ->
                snap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.toEntity(ids, verifiedAdminUid = verifiedAdmin)
            }
            .handleStreamError(OperationType.GET, "users/$uid", null)
    }

    fun observeAppConfig(): Flow<AppConfigEntity> =
        db.collection("config").document("app")
            .snapshots()
            .map { snap ->
                val cfg = snap.toObject(FsAppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                _appDownloadUrl.value = cfg?.appDownloadUrl?.trim().orEmpty()
                cfg?.toEntity() ?: defaultConfigEntity()
            }
            .handleStreamError(OperationType.GET, "config/app", defaultConfigEntity())

    fun observeMatches(): Flow<List<TournamentMatchEntity>> =
        db.collection("matches")
            .whereEqualTo("visible", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity(ids) }
                    .sortedWith(compareBy<TournamentMatchEntity> { it.scheduledAtMillis }.thenByDescending { it.createdAt })
            }
            .handleStreamError(OperationType.LIST, "matches", emptyList())

    fun observeParticipantsForMatches(matches: List<TournamentMatchEntity>): Flow<Map<Long, List<MatchParticipantEntity>>> {
        if (matches.isEmpty()) return flowOf(emptyMap())
        val flows = matches.mapNotNull { match ->
            val docId = ids.toDocId(match.id) ?: return@mapNotNull null
            db.collection("matches").document(docId).collection("participants")
                .whereEqualTo("matchId", docId)
                .snapshots()
                .map { snap ->
                    match.id to snap.toObjects(FsParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity(ids) }
                        .sortedWith(compareBy<MatchParticipantEntity> { it.slotNumber }.thenBy { it.joinedAt })
                }
                .handleStreamError(OperationType.LIST, "matches/$docId/participants", match.id to emptyList())
        }
        if (flows.isEmpty()) return flowOf(emptyMap())
        return combine(flows) { array -> array.toMap() }
    }

    fun observeLeaderboard(): Flow<List<UserEntity>> =
        db.collection("leaderboard")
            .whereEqualTo("publicEntry", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsLeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.totalEarnedCoins > 0L }
                    .sortedWith(
                        compareByDescending<FsLeaderboardEntry> { it.totalEarnedCoins }
                            .thenByDescending { it.totalWins }
                            .thenByDescending { it.totalKills },
                    )
                    .map { it.toEntity(ids) }
            }
            .handleStreamError(OperationType.LIST, "leaderboard", emptyList())

    fun observeAllUsers(isAdmin: Boolean): Flow<List<UserEntity>> {
        if (!isAdmin) return flowOf(emptyList())
        val verifiedAdmin = auth.currentUser?.uid
        return db.collection("users")
            .snapshots()
            .map { snap ->
                _cloudSyncError.value = null
                snap.toObjects(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity(ids, verifiedAdminUid = verifiedAdmin) }
                    .sortedByDescending { it.createdAt }
            }
            .handleStreamError(OperationType.LIST, "users", emptyList())
    }

    suspend fun refreshAllUsersFromServer(): Result<Int> {
        val verifiedAdmin = auth.currentUser?.uid
        return try {
            requireUserId()
            val snap = db.collection("users").get(Source.SERVER).await()
            val count = snap.toObjects(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .map { it.toEntity(ids, verifiedAdminUid = verifiedAdmin) }
                .size
            _cloudSyncError.value = null
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users")
            _cloudSyncError.value = e.localizedMessage ?: "Could not reach Firestore server."
            Result.failure(e)
        }
    }

    fun observeAllDeposits(isAdmin: Boolean): Flow<List<DepositRequestEntity>> {
        if (!isAdmin) return flowOf(emptyList())
        return db.collection("deposit_requests")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsDepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity(ids) }
                    .sortedWith(
                        compareBy<DepositRequestEntity> { if (it.status == PaymentStatus.PENDING.name) 0 else 1 }
                            .thenByDescending { it.createdAt },
                    )
            }
            .handleStreamError(OperationType.LIST, "deposit_requests", emptyList())
    }

    fun observeDepositsForUser(uid: String): Flow<List<DepositRequestEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        return db.collection("deposit_requests")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsDepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity(ids) }
                    .sortedByDescending { it.createdAt }
            }
            .handleStreamError(OperationType.LIST, "deposit_requests", emptyList())
    }

    fun observeAllWithdrawals(isAdmin: Boolean): Flow<List<WithdrawalRequestEntity>> {
        if (!isAdmin) return flowOf(emptyList())
        return db.collection("withdrawal_requests")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsWithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity(ids) }
                    .sortedWith(
                        compareBy<WithdrawalRequestEntity> { if (it.status == PaymentStatus.PENDING.name) 0 else 1 }
                            .thenByDescending { it.createdAt },
                    )
            }
            .handleStreamError(OperationType.LIST, "withdrawal_requests", emptyList())
    }

    fun observeWithdrawalsForUser(uid: String): Flow<List<WithdrawalRequestEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        return db.collection("withdrawal_requests")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsWithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity(ids) }
                    .sortedByDescending { it.createdAt }
            }
            .handleStreamError(OperationType.LIST, "withdrawal_requests", emptyList())
    }

    fun observeTransactions(uid: String): Flow<List<WalletTransactionEntity>> {
        if (uid.isBlank()) return flowOf(emptyList())
        return db.collection("users").document(uid).collection("transactions")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity(ids) }
                    .sortedByDescending { it.createdAt }
            }
            .handleStreamError(OperationType.LIST, "users/$uid/transactions", emptyList())
    }

    fun observeReferralRecords(uid: String): Flow<List<FsReferralRecord>> {
        if (uid.isBlank()) return flowOf(emptyList())
        return db.collection("referrals")
            .whereEqualTo("referrerUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamError(OperationType.LIST, "referrals", emptyList())
    }

    fun observeReferredUsers(uid: String): Flow<List<UserEntity>> =
        observeReferralRecords(uid).map { list -> list.map { it.toEntity(ids) } }

    fun observeAllAnnouncements(isAdmin: Boolean): Flow<List<AnnouncementEntity>> {
        val query = if (isAdmin) {
            db.collection("announcements")
        } else {
            db.collection("announcements").whereEqualTo("active", true)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(FsAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity(ids) }
                    .sortedByDescending { it.createdAt }
            }
            .handleStreamError(OperationType.LIST, "announcements", emptyList())
    }

    fun observeActiveAnnouncements(): Flow<List<AnnouncementEntity>> =
        db.collection("announcements")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity(ids) }
                    .sortedByDescending { it.createdAt }
            }
            .handleStreamError(OperationType.LIST, "announcements", emptyList())

    fun observeNotifications(): Flow<List<AppNotificationEntity>> =
        db.collection("notifications")
            .whereEqualTo("visible", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(FsNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity(ids) }
                    .sortedByDescending { it.createdAt }
            }
            .handleStreamError(OperationType.LIST, "notifications", emptyList())

    fun observeReadNotificationIds(uid: String): Flow<Set<Long>> {
        if (uid.isBlank()) return flowOf(emptySet())
        return db.collection("users").document(uid).collection("read_notifications")
            .snapshots()
            .map { snap -> snap.documents.map { ids.toLong("notification", it.id) }.toSet() }
            .handleStreamError(OperationType.LIST, "users/$uid/read_notifications", emptySet())
    }

    fun observeAllPromoCodes(isAdmin: Boolean): Flow<List<PromoCodeEntity>> {
        if (!isAdmin) return flowOf(emptyList())
        return db.collection("promo_codes")
            .snapshots()
            .map { snap ->
                snap.toObjects(FsPromoCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toEntity(ids) }
                    .sortedByDescending { it.createdAt }
            }
            .handleStreamError(OperationType.LIST, "promo_codes", emptyList())
    }

    // ---------- Player Actions ----------
    suspend fun updateProfile(name: String, freeFireUid: String, phone: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val path = "users/$uid"
        return try {
            val cleanName = name.trim()
            val cleanUid = freeFireUid.trim()
            if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Enter a valid IGN."))
            if (cleanUid.isNotBlank() && (cleanUid.length < 5 || !cleanUid.all { it.isDigit() })) {
                return Result.failure(IllegalArgumentException("Enter a valid numeric Free Fire UID."))
            }
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "name" to cleanName.take(80),
                    "freeFireUid" to cleanUid.take(30),
                    "phone" to phone.trim().take(30),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                db.collection("leaderboard").document(uid),
                mapOf(
                    "name" to cleanName.take(80),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun applyReferralCode(rawCode: String): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val normalizedInput = rawCode.trim().uppercase().replace(" ", "")
        if (normalizedInput.length < 4) {
            return Result.failure(IllegalArgumentException("Enter a valid referral code (e.g., BA-7K3M9P)."))
        }
        val candidateCodes = buildList {
            add(normalizedInput)
            if (!normalizedInput.contains("-") && normalizedInput.startsWith("BA") && normalizedInput.length >= 6) {
                add("BA-" + normalizedInput.removePrefix("BA"))
            }
        }.filter { it.matches(Regex("^[A-Z0-9_\\-]+$")) && it.length in 4..20 }

        if (candidateCodes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Invalid referral code format."))
        }

        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val existingUser = userSnap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalArgumentException("Profile not loaded yet. Please wait a second and retry."))
            if (existingUser.referredByCode.isNotBlank()) {
                return Result.failure(IllegalArgumentException("You already applied referral code ${existingUser.referredByCode}."))
            }

            var matchedCode: String? = null
            var ownerUid: String? = null
            for (candidate in candidateCodes) {
                if (existingUser.referralCode.equals(candidate, ignoreCase = true)) {
                    return Result.failure(IllegalArgumentException("You cannot use your own referral code."))
                }
                val codeSnap = db.collection("referral_codes").document(candidate).get().await()
                val foundOwner = codeSnap.getString("ownerUid")
                if (!foundOwner.isNullOrBlank()) {
                    matchedCode = candidate
                    ownerUid = foundOwner
                    break
                }
            }

            val code = matchedCode
                ?: return Result.failure(IllegalArgumentException("Referral code not found. Check spelling and try again."))
            val finalOwnerUid = ownerUid
                ?: return Result.failure(IllegalArgumentException("Referral code owner not found."))
            if (finalOwnerUid == uid) {
                return Result.failure(IllegalArgumentException("You cannot refer yourself."))
            }

            val cfgSnap = db.collection("config").document("app").get().await()
            val reward = (cfgSnap.getLong("referralRewardCoins") ?: REFERRAL_REWARD_COINS.toLong()).coerceAtLeast(1L)

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "referredByCode" to code,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                db.collection("referrals").document(uid),
                mapOf(
                    "referrerUid" to finalOwnerUid,
                    "referredUid" to uid,
                    "referredName" to existingUser.name.ifBlank { "Player" }.take(80),
                    "referralCode" to code,
                    "rewardCoins" to reward,
                    "credited" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "referrals/$uid")
            Result.failure(e)
        }
    }

    suspend fun claimReferralBonus(referredUid: String): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        if (referredUid.isBlank()) return Result.failure(IllegalArgumentException("Invalid referral ID."))
        return try {
            val refDoc = db.collection("referrals").document(referredUid)
            val userRef = db.collection("users").document(uid)
            val txRef = userRef.collection("transactions").document()

            val reward = db.runTransaction { tx ->
                val refSnap = tx.get(refDoc)
                val userSnap = tx.get(userRef)
                val rec = refSnap.toObject(FsReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalArgumentException("Referral record not found.")
                if (rec.referrerUid != uid) throw IllegalStateException("This referral belongs to another player.")
                if (rec.credited) throw IllegalStateException("Referral bonus already claimed.")
                val user = userSnap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalArgumentException("Profile not found.")
                val bonus = rec.rewardCoins.coerceAtLeast(1L)

                tx.update(refDoc, mapOf("credited" to true))
                tx.update(
                    userRef,
                    mapOf(
                        "depositBalance" to (user.depositBalance + bonus),
                        "totalEarnedCoins" to (user.totalEarnedCoins + bonus),
                        "referralCount" to (user.referralCount + 1L),
                        "referralCoinsEarned" to (user.referralCoinsEarned + bonus),
                        "lastClaimedReferralUid" to referredUid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to TransactionType.REFERRAL.name,
                        "bucket" to CoinBucket.DEPOSIT.name,
                        "amount" to bonus,
                        "signedDelta" to bonus,
                        "description" to "Referral bonus for ${rec.referredName}",
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                bonus.toInt()
            }.await()
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "referrals/$referredUid")
            Result.failure(e)
        }
    }

    suspend fun joinMatch(matchLocalId: Long): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val matchDocId = ids.toDocId(matchLocalId)
            ?: return Result.failure(IllegalArgumentException("Match reference expired. Please reopen."))
        return try {
            val matchRef = db.collection("matches").document(matchDocId)
            val userRef = db.collection("users").document(uid)
            val partRef = matchRef.collection("participants").document(uid)
            val lbRef = db.collection("leaderboard").document(uid)
            val txRef = userRef.collection("transactions").document()

            val assignedSlot = db.runTransaction { tx ->
                val matchSnap = tx.get(matchRef)
                val userSnap = tx.get(userRef)
                val partSnap = tx.get(partRef)
                val lbSnap = tx.get(lbRef)

                val match = matchSnap.toObject(FsMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalArgumentException("Match not found.")
                val user = userSnap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalArgumentException("Profile not found.")

                if (partSnap.exists()) throw IllegalStateException("You have already joined this match.")
                if (match.status != MatchStatus.UPCOMING.name) {
                    throw IllegalStateException("Registration is closed for this match.")
                }
                if (match.joinedCount >= match.maxSlots) {
                    throw IllegalStateException("Match is full! No slots remaining.")
                }
                val fee = match.entryFee
                val total = user.depositBalance + user.winningBalance
                if (total < fee) {
                    throw IllegalStateException("Insufficient coins. Need $fee, you have $total.")
                }
                val depDeduct = minOf(user.depositBalance, fee)
                val winDeduct = fee - depDeduct
                val nextSlot = (match.joinedCount + 1L).toInt()

                tx.update(
                    userRef,
                    mapOf(
                        "depositBalance" to (user.depositBalance - depDeduct),
                        "winningBalance" to (user.winningBalance - winDeduct),
                        "matchesJoined" to (user.matchesJoined + 1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.update(
                    matchRef,
                    mapOf(
                        "joinedCount" to (match.joinedCount + 1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.set(
                    partRef,
                    mapOf(
                        "matchId" to matchDocId,
                        "userId" to uid,
                        "playerName" to user.name.ifBlank { "Player" }.take(80),
                        "freeFireUid" to user.freeFireUid.take(30),
                        "slotNumber" to nextSlot.toLong(),
                        "kills" to 0L,
                        "placement" to 0L,
                        "coinsAwarded" to 0L,
                        "mostKill" to false,
                        "paidOut" to false,
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                if (lbSnap.exists()) {
                    val prevJoined = lbSnap.getLong("matchesJoined") ?: 0L
                    tx.update(
                        lbRef,
                        mapOf(
                            "matchesJoined" to (prevJoined + 1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to TransactionType.MATCH_ENTRY.name,
                        "bucket" to if (winDeduct > 0 && depDeduct == 0L) CoinBucket.WINNING.name else CoinBucket.DEPOSIT.name,
                        "amount" to fee,
                        "signedDelta" to -fee,
                        "description" to "Joined ${match.title} (Slot #$nextSlot)",
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                nextSlot
            }.await()

            Result.success(assignedSlot)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "matches/$matchDocId/participants/$uid")
            Result.failure(e)
        }
    }

    suspend fun submitDepositRequest(amount: Int, utrNumber: String, notePrefix: String = ""): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val cleanUtr = utrNumber.trim()
        if (cleanUtr.length < 4) return Result.failure(IllegalArgumentException("Enter a valid UTR / Payment Reference ID."))
        return try {
            val cfgSnap = db.collection("config").document("app").get().await()
            val minDeposit = (cfgSnap.getLong("minDepositAmount") ?: 10L).toInt()
            val upiId = cfgSnap.getString("depositUpiId") ?: DEFAULT_UPI_ID
            if (amount < minDeposit) return Result.failure(IllegalArgumentException("Minimum deposit is ₹$minDeposit."))

            val userSnap = db.collection("users").document(uid).get().await()
            val user = userSnap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalArgumentException("Profile not found."))

            val reqRef = db.collection("deposit_requests").document()
            reqRef.set(
                mapOf(
                    "userId" to uid,
                    "userName" to user.name.ifBlank { "Player" }.take(80),
                    "userEmail" to user.email.take(160),
                    "amount" to amount.toLong(),
                    "upiIdUsed" to upiId.take(120),
                    "utrNumber" to cleanUtr.take(80),
                    "status" to PaymentStatus.PENDING.name,
                    "adminNote" to notePrefix.take(240),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(cleanUtr)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "deposit_requests")
            Result.failure(e)
        }
    }

    suspend fun submitWithdrawalRequest(amount: Int, upiId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val cleanUpi = upiId.trim()
        if (cleanUpi.length < 4 || !cleanUpi.contains("@")) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g., name@upi)."))
        }
        return try {
            val cfgSnap = db.collection("config").document("app").get().await()
            val minWithdraw = (cfgSnap.getLong("minWithdrawalAmount") ?: 10L).toInt()
            if (amount < minWithdraw) return Result.failure(IllegalArgumentException("Minimum withdrawal is $minWithdraw winning coins."))

            val userRef = db.collection("users").document(uid)
            val wdRef = db.collection("withdrawal_requests").document()
            val txRef = userRef.collection("transactions").document()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val user = userSnap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalArgumentException("Profile not found.")
                if (user.winningBalance < amount.toLong()) {
                    throw IllegalStateException("Only Winning Coins can be withdrawn. Available: ${user.winningBalance}")
                }
                tx.update(
                    userRef,
                    mapOf(
                        "winningBalance" to (user.winningBalance - amount.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.set(
                    wdRef,
                    mapOf(
                        "userId" to uid,
                        "userName" to user.name.ifBlank { "Player" }.take(80),
                        "userEmail" to user.email.take(160),
                        "amount" to amount.toLong(),
                        "userUpiId" to cleanUpi.take(120),
                        "status" to PaymentStatus.PENDING.name,
                        "adminNote" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to TransactionType.WITHDRAWAL.name,
                        "bucket" to CoinBucket.WINNING.name,
                        "amount" to amount.toLong(),
                        "signedDelta" to -amount.toLong(),
                        "description" to "Withdrawal requested to $cleanUpi",
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "withdrawal_requests")
            Result.failure(e)
        }
    }

    suspend fun redeemPromoCode(rawCode: String): Result<Pair<String, Int>> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val code = rawCode.trim().uppercase()
        if (code.length < 3 || !code.matches(Regex("^[A-Z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid gift code."))
        }
        return try {
            val promoRef = db.collection("promo_codes").document(code)
            val redemptionRef = db.collection("users").document(uid).collection("promo_redemptions").document(code)
            val userRef = db.collection("users").document(uid)
            val txRef = userRef.collection("transactions").document()

            val reward = db.runTransaction { tx ->
                val promoSnap = tx.get(promoRef)
                val redemptionSnap = tx.get(redemptionRef)
                val userSnap = tx.get(userRef)

                if (!promoSnap.exists()) throw IllegalArgumentException("Gift code not found.")
                val promo = promoSnap.toObject(FsPromoCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalArgumentException("Invalid gift code.")
                if (!promo.active) throw IllegalStateException("This gift code is currently paused.")
                if (promo.usedCount >= promo.maxUses) throw IllegalStateException("This gift code has reached its max uses.")
                if (redemptionSnap.exists()) throw IllegalStateException("You have already redeemed $code.")

                val user = userSnap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalArgumentException("Profile not found.")
                val rewardCoins = promo.rewardCoins

                tx.set(
                    redemptionRef,
                    mapOf(
                        "code" to code,
                        "rewardCoins" to rewardCoins,
                        "redeemedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.update(
                    promoRef,
                    mapOf(
                        "usedCount" to (promo.usedCount + 1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.update(
                    userRef,
                    mapOf(
                        "depositBalance" to (user.depositBalance + rewardCoins),
                        "totalEarnedCoins" to (user.totalEarnedCoins + rewardCoins),
                        "lastPromoCode" to code,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to TransactionType.PROMO_CODE.name,
                        "bucket" to CoinBucket.DEPOSIT.name,
                        "amount" to rewardCoins,
                        "signedDelta" to rewardCoins,
                        "description" to "Gift code $code redeemed",
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                rewardCoins.toInt()
            }.await()
            Result.success(code to reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "promo_codes/$code")
            Result.failure(e)
        }
    }

    suspend fun submitYoutubeClaim(handle: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val cleanHandle = handle.trim()
        if (cleanHandle.length < 2) return Result.failure(IllegalArgumentException("Enter your YouTube @handle or channel name."))
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "youtubeSubStatus" to "PENDING",
                    "youtubeHandle" to cleanHandle.take(80),
                    "youtubeSubmittedAt" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(notificationLocalIds: List<Long>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return try {
            val batch = db.batch()
            notificationLocalIds.take(400).forEach { localId ->
                val docId = ids.toDocId(localId) ?: return@forEach
                val ref = db.collection("users").document(uid).collection("read_notifications").document(docId)
                batch.set(ref, mapOf("readAt" to FieldValue.serverTimestamp()), SetOptions.merge())
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/read_notifications")
            Result.failure(e)
        }
    }

    // ---------- Admin Actions (ALL sync live to every connected phone immediately) ----------
    suspend fun createMatch(
        title: String,
        mode: TournamentMode,
        mapName: String,
        maxSlots: Int,
        scheduledAtMillis: Long,
        roomId: String,
        roomPassword: String,
    ): Result<Unit> {
        return try {
            requireUserId()
            val cleanTitle = title.trim()
            if (cleanTitle.length < 2) return Result.failure(IllegalArgumentException("Enter a valid match title."))
            val docRef = db.collection("matches").document()
            docRef.set(
                mapOf(
                    "title" to cleanTitle.take(120),
                    "mode" to mode.name,
                    "mapName" to mapName.trim().ifBlank { "Bermuda" }.take(60),
                    "entryFee" to mode.defaultEntryFee.toLong(),
                    "prizeSummary" to mode.prizeSummary.take(200),
                    "perKillReward" to mode.perKillReward.toLong(),
                    "firstPrize" to mode.firstPrize.toLong(),
                    "secondPrize" to mode.secondPrize.toLong(),
                    "thirdPrize" to mode.thirdPrize.toLong(),
                    "mostKillReward" to mode.mostKillReward.toLong(),
                    "winReward" to mode.winReward.toLong(),
                    "maxSlots" to maxSlots.coerceIn(2, 100).toLong(),
                    "joinedCount" to 0L,
                    "scheduledAtMillis" to scheduledAtMillis.coerceAtLeast(System.currentTimeMillis()),
                    "roomId" to roomId.trim().take(60),
                    "roomPassword" to roomPassword.trim().take(60),
                    "status" to MatchStatus.UPCOMING.name,
                    "visible" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "matches")
            Result.failure(e)
        }
    }

    suspend fun updateMatchDetails(
        match: TournamentMatchEntity,
        roomId: String,
        roomPassword: String,
        status: MatchStatus,
    ): Result<Unit> {
        val docId = ids.toDocId(match.id) ?: return Result.failure(IllegalArgumentException("Match ID not found."))
        return try {
            requireUserId()
            db.collection("matches").document(docId).update(
                mapOf(
                    "roomId" to roomId.trim().take(60),
                    "roomPassword" to roomPassword.trim().take(60),
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "matches/$docId")
            Result.failure(e)
        }
    }

    suspend fun deleteMatch(matchLocalId: Long): Result<Unit> {
        val docId = ids.toDocId(matchLocalId) ?: return Result.failure(IllegalArgumentException("Match ID not found."))
        return try {
            requireUserId()
            db.collection("matches").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "matches/$docId")
            Result.failure(e)
        }
    }

    suspend fun distributeResults(matchLocalId: Long, payouts: List<ParticipantPayoutInput>): Result<Unit> {
        val matchDocId = ids.toDocId(matchLocalId) ?: return Result.failure(IllegalArgumentException("Match ID not found."))
        return try {
            requireUserId()
            val matchRef = db.collection("matches").document(matchDocId)
            val batch = db.batch()
            payouts.forEach { input ->
                val userUid = ids.toDocId(input.userId) ?: return@forEach
                val partRef = matchRef.collection("participants").document(userUid)
                val userRef = db.collection("users").document(userUid)
                val lbRef = db.collection("leaderboard").document(userUid)

                val partSnap = partRef.get().await()
                val alreadyPaid = partSnap.getBoolean("paidOut") ?: false
                if (alreadyPaid) return@forEach

                val userSnap = userRef.get().await()
                val user = userSnap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: return@forEach
                val lbSnap = lbRef.get().await()
                val won = input.placement == 1 || input.coinsToAward > 0
                val coins = input.coinsToAward.coerceAtLeast(0).toLong()
                val kills = input.kills.coerceAtLeast(0).toLong()

                batch.update(
                    partRef,
                    mapOf(
                        "kills" to kills,
                        "placement" to input.placement.coerceAtLeast(0).toLong(),
                        "coinsAwarded" to coins,
                        "mostKill" to input.isMostKill,
                        "paidOut" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.update(
                    userRef,
                    mapOf(
                        "winningBalance" to (user.winningBalance + coins),
                        "totalEarnedCoins" to (user.totalEarnedCoins + coins),
                        "totalKills" to (user.totalKills + kills),
                        "totalWins" to (user.totalWins + if (won) 1L else 0L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                if (lbSnap.exists()) {
                    batch.update(
                        lbRef,
                        mapOf(
                            "totalEarnedCoins" to ((lbSnap.getLong("totalEarnedCoins") ?: 0L) + coins),
                            "totalKills" to ((lbSnap.getLong("totalKills") ?: 0L) + kills),
                            "totalWins" to ((lbSnap.getLong("totalWins") ?: 0L) + if (won) 1L else 0L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                if (coins > 0L) {
                    batch.set(
                        userRef.collection("transactions").document(),
                        mapOf(
                            "userId" to userUid,
                            "type" to TransactionType.WINNING.name,
                            "bucket" to CoinBucket.WINNING.name,
                            "amount" to coins,
                            "signedDelta" to coins,
                            "description" to "Match reward (#${input.placement}, ${input.kills} kills)",
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }
            batch.update(
                matchRef,
                mapOf(
                    "status" to MatchStatus.COMPLETED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "matches/$matchDocId")
            Result.failure(e)
        }
    }

    suspend fun adjustUserCoins(
        userLocalId: Long,
        amount: Int,
        isAdd: Boolean,
        bucket: CoinBucket,
        reason: String,
    ): Result<Unit> {
        val targetUid = ids.toDocId(userLocalId) ?: return Result.failure(IllegalArgumentException("User ID not found."))
        if (amount <= 0) return Result.failure(IllegalArgumentException("Enter a positive coin amount."))
        return try {
            requireUserId()
            val userRef = db.collection("users").document(targetUid)
            val lbRef = db.collection("leaderboard").document(targetUid)
            val txRef = userRef.collection("transactions").document()
            val delta = if (isAdd) amount.toLong() else -amount.toLong()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val lbSnap = tx.get(lbRef)
                val user = userSnap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalArgumentException("User not found.")

                val newDep = if (bucket == CoinBucket.DEPOSIT) (user.depositBalance + delta).coerceAtLeast(0L) else user.depositBalance
                val newWin = if (bucket == CoinBucket.WINNING) (user.winningBalance + delta).coerceAtLeast(0L) else user.winningBalance
                val newTotalEarned = if (isAdd) user.totalEarnedCoins + amount.toLong() else user.totalEarnedCoins

                tx.update(
                    userRef,
                    mapOf(
                        "depositBalance" to newDep,
                        "winningBalance" to newWin,
                        "totalEarnedCoins" to newTotalEarned,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                if (isAdd && lbSnap.exists()) {
                    tx.update(
                        lbRef,
                        mapOf(
                            "totalEarnedCoins" to ((lbSnap.getLong("totalEarnedCoins") ?: 0L) + amount.toLong()),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to targetUid,
                        "type" to if (isAdd) TransactionType.ADMIN_ADD.name else TransactionType.ADMIN_DEDUCT.name,
                        "bucket" to bucket.name,
                        "amount" to amount.toLong(),
                        "signedDelta" to delta,
                        "description" to reason.trim().ifBlank { if (isAdd) "Admin credit" else "Admin deduction" }.take(240),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun approveDeposit(requestLocalId: Long): Result<Unit> {
        val docId = ids.toDocId(requestLocalId) ?: return Result.failure(IllegalArgumentException("Deposit not found."))
        return try {
            requireUserId()
            val reqRef = db.collection("deposit_requests").document(docId)
            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                val req = reqSnap.toObject(FsDepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalArgumentException("Deposit request not found.")
                if (req.status != PaymentStatus.PENDING.name) throw IllegalStateException("Already processed.")

                val userRef = db.collection("users").document(req.userId)
                val userSnap = tx.get(userRef)
                val user = userSnap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalArgumentException("Player account not found.")

                tx.update(
                    reqRef,
                    mapOf(
                        "status" to PaymentStatus.APPROVED.name,
                        "resolvedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.update(
                    userRef,
                    mapOf(
                        "depositBalance" to (user.depositBalance + req.amount),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.set(
                    userRef.collection("transactions").document(),
                    mapOf(
                        "userId" to req.userId,
                        "type" to TransactionType.DEPOSIT.name,
                        "bucket" to CoinBucket.DEPOSIT.name,
                        "amount" to req.amount,
                        "signedDelta" to req.amount,
                        "description" to "Deposit approved (Ref: ${req.utrNumber})",
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "deposit_requests/$docId")
            Result.failure(e)
        }
    }

    suspend fun rejectDeposit(requestLocalId: Long): Result<Unit> {
        val docId = ids.toDocId(requestLocalId) ?: return Result.failure(IllegalArgumentException("Deposit not found."))
        return try {
            requireUserId()
            db.collection("deposit_requests").document(docId).update(
                mapOf(
                    "status" to PaymentStatus.REJECTED.name,
                    "resolvedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "deposit_requests/$docId")
            Result.failure(e)
        }
    }

    suspend fun approveWithdrawal(requestLocalId: Long): Result<Unit> {
        val docId = ids.toDocId(requestLocalId) ?: return Result.failure(IllegalArgumentException("Withdrawal not found."))
        return try {
            requireUserId()
            db.collection("withdrawal_requests").document(docId).update(
                mapOf(
                    "status" to PaymentStatus.APPROVED.name,
                    "resolvedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "withdrawal_requests/$docId")
            Result.failure(e)
        }
    }

    suspend fun rejectWithdrawal(requestLocalId: Long): Result<Unit> {
        val docId = ids.toDocId(requestLocalId) ?: return Result.failure(IllegalArgumentException("Withdrawal not found."))
        return try {
            requireUserId()
            val reqRef = db.collection("withdrawal_requests").document(docId)
            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                val req = reqSnap.toObject(FsWithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalArgumentException("Withdrawal not found.")
                if (req.status != PaymentStatus.PENDING.name) throw IllegalStateException("Already processed.")

                val userRef = db.collection("users").document(req.userId)
                val userSnap = tx.get(userRef)
                val user = userSnap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalArgumentException("Player not found.")

                tx.update(
                    reqRef,
                    mapOf(
                        "status" to PaymentStatus.REJECTED.name,
                        "resolvedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.update(
                    userRef,
                    mapOf(
                        "winningBalance" to (user.winningBalance + req.amount),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.set(
                    userRef.collection("transactions").document(),
                    mapOf(
                        "userId" to req.userId,
                        "type" to TransactionType.REFUND.name,
                        "bucket" to CoinBucket.WINNING.name,
                        "amount" to req.amount,
                        "signedDelta" to req.amount,
                        "description" to "Withdrawal rejected & refunded",
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "withdrawal_requests/$docId")
            Result.failure(e)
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
        gatewayProvider: PaymentGatewayProvider,
        gatewayEnabled: Boolean,
        gatewayKeyId: String,
        gatewayBackendUrl: String,
    ): Result<Unit> {
        return try {
            requireUserId()
            val ref = db.collection("config").document("app")
            val snap = ref.get().await()
            val payload = mapOf(
                "depositUpiId" to upiId.trim().ifBlank { DEFAULT_UPI_ID }.take(120),
                "depositPayeeName" to payeeName.trim().ifBlank { DEFAULT_PAYEE_NAME }.take(100),
                "bannerPreset" to bannerPreset.name,
                "customBannerPath" to customBannerPath.trim().take(500),
                "bannerHeadline" to bannerHeadline.trim().ifBlank { "DROP IN. FRAG.\nCLAIM BOOYAH." }.take(160),
                "bannerEnabled" to bannerEnabled,
                "referralRewardCoins" to referralRewardCoins.coerceIn(0, 1000).toLong(),
                "minDepositAmount" to minDepositAmount.coerceIn(1, 100000).toLong(),
                "minWithdrawalAmount" to minWithdrawalAmount.coerceIn(1, 100000).toLong(),
                "supportContact" to supportContact.trim().ifBlank { DEFAULT_SUPPORT_WHATSAPP }.take(40),
                "maintenanceMode" to maintenanceMode,
                "gatewayProvider" to gatewayProvider.name,
                "gatewayEnabled" to gatewayEnabled,
                "gatewayKeyId" to gatewayKeyId.trim().take(120),
                "gatewayBackendUrl" to gatewayBackendUrl.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (snap.exists()) {
                ref.update(payload).await()
            } else {
                ref.set(defaultConfigMap() + payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "config/app")
            Result.failure(e)
        }
    }

    suspend fun updateAppDownloadUrl(rawUrl: String): Result<String> {
        val clean = rawUrl.trim()
        if (clean.isNotBlank() && !clean.startsWith("https://") && !clean.startsWith("http://")) {
            return Result.failure(IllegalArgumentException("Enter a valid link starting with https:// (e.g. Google Drive or GitHub link)."))
        }
        if (clean.length > 500) {
            return Result.failure(IllegalArgumentException("Download link is too long (max 500 characters)."))
        }
        return try {
            requireUserId()
            val ref = db.collection("config").document("app")
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "appDownloadUrl" to clean,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                ref.set(defaultConfigMap() + mapOf("appDownloadUrl" to clean)).await()
            }
            _appDownloadUrl.value = clean
            Result.success(clean)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "config/app")
            Result.failure(e)
        }
    }

    suspend fun updateEngageSettings(flashOfferEnabled: Boolean, flashOfferText: String): Result<Unit> =
        try {
            requireUserId()
            val ref = db.collection("config").document("app")
            val payload = mapOf(
                "flashOfferEnabled" to flashOfferEnabled,
                "flashOfferText" to flashOfferText.trim().take(240),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (ref.get().await().exists()) ref.update(payload).await() else ref.set(defaultConfigMap() + payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "config/app")
            Result.failure(e)
        }

    suspend fun updateYoutubeSettings(
        enabled: Boolean,
        channelName: String,
        channelUrl: String,
        rewardCoins: Int,
    ): Result<Unit> =
        try {
            requireUserId()
            val ref = db.collection("config").document("app")
            val payload = mapOf(
                "youtubeRewardEnabled" to enabled,
                "youtubeChannelName" to channelName.trim().ifBlank { "Booyah Arena Official" }.take(100),
                "youtubeChannelUrl" to channelUrl.trim().take(300),
                "youtubeRewardCoins" to rewardCoins.coerceIn(0, 1000).toLong(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (ref.get().await().exists()) ref.update(payload).await() else ref.set(defaultConfigMap() + payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "config/app")
            Result.failure(e)
        }

    suspend fun approveYoutubeClaim(userLocalId: Long, rewardCoins: Int): Result<Unit> {
        val targetUid = ids.toDocId(userLocalId) ?: return Result.failure(IllegalArgumentException("User not found."))
        val reward = rewardCoins.coerceAtLeast(1).toLong()
        return try {
            requireUserId()
            val userRef = db.collection("users").document(targetUid)
            val lbRef = db.collection("leaderboard").document(targetUid)
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val lbSnap = tx.get(lbRef)
                val user = userSnap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalArgumentException("User not found.")
                if (user.youtubeSubStatus == "APPROVED") throw IllegalStateException("Already approved.")
                tx.update(
                    userRef,
                    mapOf(
                        "youtubeSubStatus" to "APPROVED",
                        "depositBalance" to (user.depositBalance + reward),
                        "totalEarnedCoins" to (user.totalEarnedCoins + reward),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                if (lbSnap.exists()) {
                    tx.update(
                        lbRef,
                        mapOf(
                            "totalEarnedCoins" to ((lbSnap.getLong("totalEarnedCoins") ?: 0L) + reward),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                tx.set(
                    userRef.collection("transactions").document(),
                    mapOf(
                        "userId" to targetUid,
                        "type" to TransactionType.YOUTUBE_BONUS.name,
                        "bucket" to CoinBucket.DEPOSIT.name,
                        "amount" to reward,
                        "signedDelta" to reward,
                        "description" to "YouTube subscribe bonus approved",
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun rejectYoutubeClaim(userLocalId: Long): Result<Unit> {
        val targetUid = ids.toDocId(userLocalId) ?: return Result.failure(IllegalArgumentException("User not found."))
        return try {
            requireUserId()
            db.collection("users").document(targetUid).update(
                mapOf(
                    "youtubeSubStatus" to "REJECTED",
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun createAnnouncement(title: String, message: String, priority: AnnouncementPriority): Result<Unit> =
        try {
            requireUserId()
            if (title.trim().length < 2 || message.trim().length < 2) {
                return Result.failure(IllegalArgumentException("Enter both title and message."))
            }
            db.collection("announcements").document().set(
                mapOf(
                    "title" to title.trim().take(120),
                    "message" to message.trim().take(600),
                    "priority" to priority.name,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "announcements")
            Result.failure(e)
        }

    suspend fun toggleAnnouncement(announcement: AnnouncementEntity): Result<Unit> {
        val docId = ids.toDocId(announcement.id) ?: return Result.failure(IllegalArgumentException("Announcement not found."))
        return try {
            requireUserId()
            db.collection("announcements").document(docId).update(
                mapOf(
                    "active" to !announcement.isActive,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "announcements/$docId")
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(localId: Long): Result<Unit> {
        val docId = ids.toDocId(localId) ?: return Result.failure(IllegalArgumentException("Announcement not found."))
        return try {
            requireUserId()
            db.collection("announcements").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "announcements/$docId")
            Result.failure(e)
        }
    }

    suspend fun sendNotification(
        title: String,
        message: String,
        target: NotificationTarget,
        targetMatch: TournamentMatchEntity?,
        roomId: String,
        roomPassword: String,
    ): Result<Unit> =
        try {
            requireUserId()
            if (title.trim().length < 2 || message.trim().length < 2) {
                return Result.failure(IllegalArgumentException("Enter both title and message."))
            }
            val targetMatchDocId = if (target == NotificationTarget.MATCH_PLAYERS && targetMatch != null) {
                ids.toDocId(targetMatch.id).orEmpty()
            } else {
                ""
            }
            db.collection("notifications").document().set(
                mapOf(
                    "title" to title.trim().take(120),
                    "message" to message.trim().take(600),
                    "targetType" to target.name,
                    "targetMatchId" to targetMatchDocId,
                    "targetMatchTitle" to (targetMatch?.title.orEmpty().take(120)),
                    "roomId" to roomId.trim().take(60),
                    "roomPassword" to roomPassword.trim().take(60),
                    "visible" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }

    suspend fun deleteNotification(localId: Long): Result<Unit> {
        val docId = ids.toDocId(localId) ?: return Result.failure(IllegalArgumentException("Notification not found."))
        return try {
            requireUserId()
            db.collection("notifications").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "notifications/$docId")
            Result.failure(e)
        }
    }

    suspend fun createPromoCode(code: String, rewardCoins: Int, maxUses: Int): Result<Unit> {
        val cleanCode = code.trim().uppercase()
        if (cleanCode.length < 3 || !cleanCode.matches(Regex("^[A-Z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("Code must be 3+ letters/numbers (no spaces)."))
        }
        return try {
            requireUserId()
            val ref = db.collection("promo_codes").document(cleanCode)
            if (ref.get().await().exists()) {
                return Result.failure(IllegalArgumentException("Gift code $cleanCode already exists."))
            }
            ref.set(
                mapOf(
                    "code" to cleanCode,
                    "rewardCoins" to rewardCoins.coerceIn(1, 1000).toLong(),
                    "maxUses" to maxUses.coerceIn(1, 100000).toLong(),
                    "usedCount" to 0L,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "promo_codes/$cleanCode")
            Result.failure(e)
        }
    }

    suspend fun togglePromoCode(promo: PromoCodeEntity): Result<Unit> {
        val docId = ids.toDocId(promo.id) ?: promo.code.uppercase()
        return try {
            requireUserId()
            db.collection("promo_codes").document(docId).update(
                mapOf(
                    "active" to !promo.isActive,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "promo_codes/$docId")
            Result.failure(e)
        }
    }

    suspend fun deletePromoCode(localId: Long): Result<Unit> {
        val docId = ids.toDocId(localId) ?: return Result.failure(IllegalArgumentException("Promo code not found."))
        return try {
            requireUserId()
            db.collection("promo_codes").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "promo_codes/$docId")
            Result.failure(e)
        }
    }
}
