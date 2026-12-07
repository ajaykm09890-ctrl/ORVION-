package com.example.data

import android.content.Context
import com.example.R
import com.example.data.model.AppRegion
import com.example.data.model.BannedUserRecord
import com.example.data.model.CatalogCategory
import com.example.data.model.CatalogItem
import com.example.data.model.CatalogItemRecord
import com.example.data.model.CloudGameSession
import com.example.data.model.CodePaymentRequest
import com.example.data.model.DownloadedItem
import com.example.data.model.ItemReview
import com.example.data.model.PurchasedItem
import com.example.data.model.RedeemCodeRecord
import com.example.data.model.RegionCatalog
import com.example.data.model.SearchHistoryEntry
import com.example.data.model.SupportedCurrencyRecord
import com.example.data.model.UserWalletProfile
import com.example.data.model.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

class ManonithRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun validateSameUser(userId: String): String {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user operation." }
        return uid
    }

    private fun requireAdminEmail(): String {
        val email = auth.currentUser?.email?.trim()?.lowercase() ?: ""
        require(email.equals(CatalogData.ADMIN_EMAIL, ignoreCase = true)) {
            "Only ${CatalogData.ADMIN_EMAIL} can perform ORVION administrator controls."
        }
        return email
    }

    private fun <T> Flow<T>.handleFirestoreStreamErrors(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    fun observeWalletProfile(userId: String): Flow<UserWalletProfile?> = flow {
        val uid = validateSameUser(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserWalletProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .handleFirestoreStreamErrors(uid, OperationType.GET, path)
        )
    }

    fun observeSupportedCurrencies(userId: String): Flow<List<SupportedCurrencyRecord>> = flow {
        val uid = validateSameUser(userId)
        val path = "supported_currencies"
        emitAll(
            db.collection("supported_currencies")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SupportedCurrencyRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.countryName }
                }
                .handleFirestoreStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeCatalogRecords(userId: String): Flow<List<CatalogItemRecord>> = flow {
        val uid = validateSameUser(userId)
        val path = "catalog_items"
        emitAll(
            db.collection("catalog_items")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CatalogItemRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleFirestoreStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAdminRedeemCodes(userId: String): Flow<List<RedeemCodeRecord>> = flow {
        val uid = validateSameUser(userId)
        val path = "redeem_codes"
        emitAll(
            db.collection("redeem_codes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RedeemCodeRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleFirestoreStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMyIssuedRedeemCodes(userId: String, userEmail: String): Flow<List<RedeemCodeRecord>> = flow {
        val uid = validateSameUser(userId)
        val cleanEmail = userEmail.trim().lowercase()
        val path = "redeem_codes"
        if (cleanEmail.isEmpty()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("redeem_codes")
                .whereEqualTo("targetEmail", cleanEmail)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RedeemCodeRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleFirestoreStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMyPaymentRequests(userId: String): Flow<List<CodePaymentRequest>> = flow {
        val uid = validateSameUser(userId)
        val path = "code_payment_requests"
        emitAll(
            db.collection("code_payment_requests")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CodePaymentRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleFirestoreStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAllPaymentRequests(userId: String): Flow<List<CodePaymentRequest>> = flow {
        val uid = validateSameUser(userId)
        val path = "code_payment_requests"
        emitAll(
            db.collection("code_payment_requests")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CodePaymentRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleFirestoreStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeItemReviews(userId: String, itemId: String): Flow<List<ItemReview>> = flow {
        val uid = validateSameUser(userId)
        val path = "catalog_items/$itemId/reviews"
        emitAll(
            db.collection("catalog_items").document(itemId).collection("reviews")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ItemReview::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .handleFirestoreStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePurchases(userId: String): Flow<List<PurchasedItem>> = flow {
        val uid = validateSameUser(userId)
        val path = "users/$uid/purchases"
        emitAll(
            db.collection("users").document(uid).collection("purchases")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PurchasedItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .handleFirestoreStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeDownloads(userId: String): Flow<List<DownloadedItem>> = flow {
        val uid = validateSameUser(userId)
        val path = "users/$uid/downloads"
        emitAll(
            db.collection("users").document(uid).collection("downloads")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DownloadedItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleFirestoreStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeCloudSessions(userId: String): Flow<List<CloudGameSession>> = flow {
        val uid = validateSameUser(userId)
        val path = "users/$uid/cloud_sessions"
        emitAll(
            db.collection("users").document(uid).collection("cloud_sessions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudGameSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleFirestoreStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val uid = validateSameUser(userId)
        val path = "users/$uid/wallet_transactions"
        emitAll(
            db.collection("users").document(uid).collection("wallet_transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WalletTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleFirestoreStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSearchHistory(userId: String): Flow<List<SearchHistoryEntry>> = flow {
        val uid = validateSameUser(userId)
        val path = "users/$uid/search_history"
        emitAll(
            db.collection("users").document(uid).collection("search_history")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SearchHistoryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleFirestoreStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMyBanStatus(userEmail: String): Flow<BannedUserRecord?> = flow {
        val uid = requireUserId()
        val cleanEmail = userEmail.trim().lowercase()
        if (!cleanEmail.contains("@") || cleanEmail == CatalogData.ADMIN_EMAIL.lowercase()) {
            emit(null)
            return@flow
        }
        val path = "banned_emails/$cleanEmail"
        emitAll(
            db.collection("banned_emails").document(cleanEmail)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        BannedUserRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .handleFirestoreStreamErrors(uid, OperationType.GET, path)
        )
    }

    fun observeAllBannedEmails(userId: String): Flow<List<BannedUserRecord>> = flow {
        validateSameUser(userId)
        requireAdminEmail()
        val path = "banned_emails"
        emitAll(
            db.collection("banned_emails")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BannedUserRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .handleFirestoreStreamErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeAllRegisteredUsers(userId: String): Flow<List<UserWalletProfile>> = flow {
        validateSameUser(userId)
        requireAdminEmail()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserWalletProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.userEmail.isNotBlank() }
                        .sortedBy { it.userEmail.lowercase() }
                }
                .handleFirestoreStreamErrors(userId, OperationType.LIST, path)
        )
    }

    private val secureRandom = SecureRandom()

    private fun emailLockDocId(email: String): String {
        val clean = email.trim().lowercase()
        val digest = MessageDigest.getInstance("SHA-256").digest(clean.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }.take(40)
        return "elock_$hex"
    }

    private fun inventCodeToken(regionCode: String): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = buildString {
            repeat(8) {
                append(alphabet[secureRandom.nextInt(alphabet.length)])
            }
        }
        return "ORV-${regionCode.uppercase()}-$suffix"
    }

    suspend fun ensureUserProfile(userId: String, displayName: String, userEmail: String): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = validateSameUser(userId)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "ORVION Player" }.take(60)
            val safeEmail = userEmail.trim().lowercase().take(120)

            val existingLock = if (safeEmail.contains("@")) {
                val lockRef = db.collection("email_currency_locks").document(emailLockDocId(safeEmail))
                val lockSnap = lockRef.get().await()
                if (lockSnap.exists() && lockSnap.getBoolean("locked") == true) lockSnap else null
            } else null

            val lockedRegion = existingLock?.getString("regionCode")
            val lockedCurrency = existingLock?.getString("currencyCode")

            if (!snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "userEmail" to safeEmail,
                    "regionCode" to (lockedRegion ?: "IN"),
                    "currencyCode" to (lockedCurrency ?: "INR"),
                    "currencyLocked" to (existingLock != null),
                    "walletBalanceRupees" to 0L,
                    "redeemCount" to 0L,
                    "totalRedeemedRupees" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val hasLockedField = snapshot.contains("currencyLocked")
                val isCurrentlyLocked = snapshot.getBoolean("currencyLocked") ?: false
                if (!hasLockedField || (!isCurrentlyLocked && existingLock != null) || !snapshot.contains("userEmail")) {
                    docRef.update(
                        mapOf(
                            "displayName" to (snapshot.getString("displayName") ?: safeName),
                            "userEmail" to safeEmail,
                            "regionCode" to (lockedRegion ?: snapshot.getString("regionCode") ?: "IN"),
                            "currencyCode" to (lockedCurrency ?: snapshot.getString("currencyCode") ?: "INR"),
                            "currencyLocked" to (existingLock != null || isCurrentlyLocked),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun selectAndLockUserCurrency(
        userId: String,
        userEmail: String,
        region: AppRegion
    ): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = validateSameUser(userId)
            val cleanEmail = userEmail.trim().lowercase().take(120)
            require(cleanEmail.contains("@")) { "Verified Google email required to lock currency" }
            require(region.code != "ALL") { "Select a specific country currency" }

            val lockId = emailLockDocId(cleanEmail)
            val lockRef = db.collection("email_currency_locks").document(lockId)
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path

            val lockSnap = lockRef.get().await()
            if (lockSnap.exists() && lockSnap.getBoolean("locked") == true) {
                val lockedCurr = lockSnap.getString("currencyCode") ?: region.currencyCode
                throw IllegalStateException(
                    "Email $cleanEmail is locked to $lockedCurr for life. Delete your email wallet (clears all money) to choose another currency."
                )
            }
            val userSnap = userRef.get().await()
            if (userSnap.getBoolean("currencyLocked") == true) {
                val lockedCurr = userSnap.getString("currencyCode") ?: region.currencyCode
                throw IllegalStateException(
                    "Currency $lockedCurr is already locked for this email. Delete wallet (all money wiped) to switch."
                )
            }

            val batch = db.batch()
            batch.set(
                lockRef,
                mapOf(
                    "emailKey" to lockId,
                    "userId" to uid,
                    "userEmail" to cleanEmail,
                    "regionCode" to region.code,
                    "currencyCode" to region.currencyCode,
                    "locked" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "userEmail" to cleanEmail,
                    "regionCode" to region.code,
                    "currencyCode" to region.currencyCode,
                    "currencyLocked" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminIssueWarning(
        adminUserId: String,
        adminEmail: String,
        targetEmail: String,
        reason: String
    ): Result<Unit> {
        val cleanTarget = targetEmail.trim().lowercase().take(120)
        var docPath = "banned_emails/$cleanTarget"
        return try {
            val uid = validateSameUser(adminUserId)
            require(adminEmail.equals(CatalogData.ADMIN_EMAIL, ignoreCase = true)) {
                "Only ${CatalogData.ADMIN_EMAIL} can warn or ban users."
            }
            require(cleanTarget.contains("@") && cleanTarget.contains(".") && !cleanTarget.contains("/")) {
                "Enter a valid user email address"
            }
            require(!cleanTarget.equals(CatalogData.ADMIN_EMAIL, ignoreCase = true)) {
                "Administrator email ${CatalogData.ADMIN_EMAIL} cannot be warned or banned"
            }
            val cleanReason = reason.trim().ifBlank { "First warning issued by ORVION administrator" }.take(240)
            val docRef = db.collection("banned_emails").document(cleanTarget)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                val prevWarnings = (existing.getLong("warningCount") ?: 0L).coerceAtLeast(0L)
                val prevTempBans = (existing.getLong("tempBanCount") ?: 0L).coerceAtLeast(0L)
                docRef.update(
                    mapOf(
                        "reason" to cleanReason,
                        "banStage" to "WARNING",
                        "active" to false,
                        "warningCount" to (prevWarnings + 1L),
                        "tempBanCount" to prevTempBans,
                        "tempBanUntilMillis" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "bannedEmail" to cleanTarget,
                        "reason" to cleanReason,
                        "banStage" to "WARNING",
                        "active" to false,
                        "warningCount" to 1L,
                        "tempBanCount" to 0L,
                        "tempBanUntilMillis" to 0L,
                        "bannedByEmail" to CatalogData.ADMIN_EMAIL,
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminIssueTemporaryBan(
        adminUserId: String,
        adminEmail: String,
        targetEmail: String,
        reason: String,
        durationHours: Long
    ): Result<Unit> {
        val cleanTarget = targetEmail.trim().lowercase().take(120)
        var docPath = "banned_emails/$cleanTarget"
        return try {
            validateSameUser(adminUserId)
            require(adminEmail.equals(CatalogData.ADMIN_EMAIL, ignoreCase = true)) {
                "Only ${CatalogData.ADMIN_EMAIL} can issue a temporary ban."
            }
            require(!cleanTarget.equals(CatalogData.ADMIN_EMAIL, ignoreCase = true)) {
                "Administrator email ${CatalogData.ADMIN_EMAIL} cannot be banned"
            }
            val safeHours = durationHours.coerceIn(1L, 720L)
            val docRef = db.collection("banned_emails").document(cleanTarget)
            docPath = docRef.path
            val existing = docRef.get().await()
            require(existing.exists() && (existing.getLong("warningCount") ?: 0L) >= 1L) {
                "Send a warning first! Temporary ban is only allowed after warning $cleanTarget."
            }
            val prevTempBans = (existing.getLong("tempBanCount") ?: 0L).coerceAtLeast(0L)
            val prevWarnings = (existing.getLong("warningCount") ?: 1L).coerceAtLeast(1L)
            val cleanReason = reason.trim().ifBlank {
                "Temporary $safeHours-hour ban after warning"
            }.take(240)
            val untilMillis = System.currentTimeMillis() + (safeHours * 3_600_000L)
            docRef.update(
                mapOf(
                    "reason" to cleanReason,
                    "banStage" to "TEMPORARY",
                    "active" to true,
                    "warningCount" to prevWarnings,
                    "tempBanCount" to (prevTempBans + 1L),
                    "tempBanUntilMillis" to untilMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminIssueLifelongBan(
        adminUserId: String,
        adminEmail: String,
        targetEmail: String,
        reason: String
    ): Result<Unit> {
        val cleanTarget = targetEmail.trim().lowercase().take(120)
        var docPath = "banned_emails/$cleanTarget"
        return try {
            validateSameUser(adminUserId)
            require(adminEmail.equals(CatalogData.ADMIN_EMAIL, ignoreCase = true)) {
                "Only ${CatalogData.ADMIN_EMAIL} can issue a lifelong ban."
            }
            require(!cleanTarget.equals(CatalogData.ADMIN_EMAIL, ignoreCase = true)) {
                "Administrator email ${CatalogData.ADMIN_EMAIL} cannot be banned"
            }
            val docRef = db.collection("banned_emails").document(cleanTarget)
            docPath = docRef.path
            val existing = docRef.get().await()
            require(existing.exists() && (existing.getLong("tempBanCount") ?: 0L) >= 1L) {
                "Issue a temporary ban first! Lifelong ban is applied only after a temporary ban."
            }
            val prevWarnings = (existing.getLong("warningCount") ?: 1L).coerceAtLeast(1L)
            val prevTempBans = (existing.getLong("tempBanCount") ?: 1L).coerceAtLeast(1L)
            val cleanReason = reason.trim().ifBlank {
                "Lifelong email ban after repeat violation"
            }.take(240)
            docRef.update(
                mapOf(
                    "reason" to cleanReason,
                    "banStage" to "LIFELONG",
                    "active" to true,
                    "warningCount" to prevWarnings,
                    "tempBanCount" to prevTempBans,
                    "tempBanUntilMillis" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminLiftBan(
        adminUserId: String,
        targetEmail: String
    ): Result<Unit> {
        val cleanTarget = targetEmail.trim().lowercase().take(120)
        var docPath = "banned_emails/$cleanTarget"
        return try {
            validateSameUser(adminUserId)
            requireAdminEmail()
            require(cleanTarget.contains("@") && cleanTarget.contains(".") && !cleanTarget.contains("/")) {
                "Enter a valid user email address to unban"
            }
            val docRef = db.collection("banned_emails").document(cleanTarget)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                val prevWarnings = (existing.getLong("warningCount") ?: 1L).coerceAtLeast(1L)
                val prevTempBans = (existing.getLong("tempBanCount") ?: 0L).coerceAtLeast(0L)
                docRef.update(
                    mapOf(
                        "banStage" to "CLEARED",
                        "active" to false,
                        "warningCount" to prevWarnings,
                        "tempBanCount" to prevTempBans,
                        "tempBanUntilMillis" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminRemoveBanRecord(
        adminUserId: String,
        targetEmail: String
    ): Result<Unit> {
        val cleanTarget = targetEmail.trim().lowercase().take(120)
        var docPath = "banned_emails/$cleanTarget"
        return try {
            validateSameUser(adminUserId)
            requireAdminEmail()
            val docRef = db.collection("banned_emails").document(cleanTarget)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAndResetEmailWallet(
        userId: String,
        userEmail: String,
        prevRegion: AppRegion
    ): Result<Long> {
        val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        var docPath = "users/$userId"
        return try {
            val uid = validateSameUser(userId)
            val cleanEmail = userEmail.trim().lowercase().take(120)
            val userRef = db.collection("users").document(uid)
            val lockRef = if (cleanEmail.contains("@")) {
                db.collection("email_currency_locks").document(emailLockDocId(cleanEmail))
            } else null

            docPath = userRef.path
            val userSnap = userRef.get().await()
            val wipedRupees = userSnap.getLong("walletBalanceRupees") ?: 0L
            val prevCurrency = userSnap.getString("currencyCode") ?: prevRegion.currencyCode
            val nativeWiped = RegionCatalog.fromBaseRupees(wipedRupees, prevRegion)
            val lockExists = lockRef?.get()?.await()?.exists() == true

            val batch = db.batch()
            if (lockExists && lockRef != null) {
                batch.delete(lockRef)
            }
            batch.update(
                userRef,
                mapOf(
                    "walletBalanceRupees" to 0L,
                    "currencyLocked" to false,
                    "regionCode" to "IN",
                    "currencyCode" to "INR",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (wipedRupees > 0L) {
                val txRef = userRef.collection("wallet_transactions").document(txId)
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "txType" to "WALLET_RESET",
                        "title" to "Deleted Email Wallet (All $prevCurrency Money Wiped)".take(100),
                        "codeOrMethod" to "Account Reset • $cleanEmail".take(60),
                        "amountRupees" to wipedRupees.coerceIn(1L, 5000000L),
                        "currencyCode" to prevCurrency,
                        "nativeAmount" to nativeWiped,
                        "redeemNumber" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(wipedRupees)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addRegionalMoneyToWallet(
        userId: String,
        userEmail: String,
        region: AppRegion,
        nativeAmount: Double,
        sourceLabel: String
    ): Result<Long> {
        val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        var docPath = "users/$userId"
        return try {
            val uid = validateSameUser(userId)
            val baseRupees = RegionCatalog.toBaseRupees(nativeAmount, region)
            require(baseRupees in 1L..500000L) {
                "Deposit amount out of supported range for ${region.currencyCode}"
            }
            val userRef = db.collection("users").document(uid)
            val txRef = userRef.collection("wallet_transactions").document(txId)
            docPath = userRef.path

            val formattedNative = RegionCatalog.formatNativeAmount(nativeAmount, region)
            val cleanSource = sourceLabel.trim().ifBlank { "${region.countryName} Top-Up" }.take(60)

            db.runTransaction { transaction ->
                val snap = transaction.get(userRef)
                val currentBalance = snap.getLong("walletBalanceRupees") ?: 0L
                transaction.update(
                    userRef,
                    mapOf(
                        "walletBalanceRupees" to (currentBalance + baseRupees),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "txType" to "TOP_UP",
                        "title" to "Added $formattedNative (${region.currencyCode})".take(100),
                        "codeOrMethod" to "$cleanSource • ${userEmail.ifBlank { region.countryName }}".take(60),
                        "amountRupees" to baseRupees,
                        "currencyCode" to region.currencyCode,
                        "nativeAmount" to nativeAmount,
                        "redeemNumber" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(baseRupees)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminAddSupportedCurrency(
        userId: String,
        regionCode: String,
        countryName: String,
        flag: String,
        currencyCode: String,
        symbol: String,
        inrPerUnit: Double,
        decimals: Int
    ): Result<Unit> {
        val cleanRegionCode = regionCode.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "").take(12)
        var docPath = "supported_currencies/$cleanRegionCode"
        return try {
            val uid = validateSameUser(userId)
            requireAdminEmail()
            require(cleanRegionCode.length in 2..12 && cleanRegionCode != "ALL") {
                "Enter a valid 2-12 letter country code"
            }
            val cleanCountry = countryName.trim().take(60)
            require(cleanCountry.length >= 2) { "Enter a valid country name" }
            val cleanCurrency = currencyCode.trim().uppercase().replace(Regex("[^A-Z]"), "").take(6)
            require(cleanCurrency.length in 3..6) { "Enter a 3-letter currency code (e.g. NGN, CHF)" }
            val cleanSymbol = symbol.trim().ifBlank { "$cleanCurrency " }.take(8)
            val cleanFlag = flag.trim().ifBlank { "\uD83C\uDFF3\uFE0F" }.take(16)
            require(inrPerUnit > 0.0 && inrPerUnit <= 10000.0) { "Exchange rate must be between 0.001 and 10000 INR" }

            val docRef = db.collection("supported_currencies").document(cleanRegionCode)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "countryName" to cleanCountry,
                        "flag" to cleanFlag,
                        "currencyCode" to cleanCurrency,
                        "symbol" to cleanSymbol,
                        "inrPerUnit" to inrPerUnit,
                        "decimals" to decimals.coerceIn(0, 2).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "regionCode" to cleanRegionCode,
                        "countryName" to cleanCountry,
                        "flag" to cleanFlag,
                        "currencyCode" to cleanCurrency,
                        "symbol" to cleanSymbol,
                        "inrPerUnit" to inrPerUnit,
                        "decimals" to decimals.coerceIn(0, 2).toLong(),
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitCodePaymentRequest(
        userId: String,
        userEmail: String,
        region: AppRegion,
        nativeAmount: Double,
        paymentMethod: String,
        paymentReference: String,
        reservationNote: String
    ): Result<String> {
        val requestId = "pay_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        var docPath = "code_payment_requests/$requestId"
        return try {
            val uid = validateSameUser(userId)
            val cleanEmail = userEmail.trim().lowercase().take(120)
            require(cleanEmail.contains("@")) { "Verified Google email required to request a code" }
            require(region.code != "ALL") { "Select a specific country first" }
            val amountRupees = RegionCatalog.toBaseRupees(nativeAmount, region)
            require(amountRupees in 1L..5000000L) { "Enter a valid payment amount in ${region.currencyCode}" }
            val cleanRef = paymentReference.trim().ifBlank { "PAY-${UUID.randomUUID().toString().take(8).uppercase()}" }.take(80)
            val cleanMethod = paymentMethod.trim().ifBlank { "Card / Digital Pay" }.take(60)
            val cleanNote = reservationNote.trim().take(120)

            val docRef = db.collection("code_payment_requests").document(requestId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "requestId" to requestId,
                    "userId" to uid,
                    "userEmail" to cleanEmail,
                    "regionCode" to region.code,
                    "currencyCode" to region.currencyCode,
                    "nativeAmount" to nativeAmount,
                    "amountRupees" to amountRupees,
                    "paymentMethod" to cleanMethod,
                    "paymentReference" to cleanRef,
                    "reservationNote" to cleanNote,
                    "status" to "PAID_PENDING_CODE",
                    "issuedCode" to "",
                    "sentByEmail" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(requestId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun autoIssueCodeForPaymentRequest(
        adminUserId: String,
        adminEmail: String,
        request: CodePaymentRequest,
        availableRegions: List<AppRegion>
    ): Result<String> {
        var docPath = "code_payment_requests/${request.requestId}"
        return try {
            val uid = validateSameUser(adminUserId)
            require(adminEmail.equals(CatalogData.ADMIN_EMAIL, ignoreCase = true)) {
                "Only ${CatalogData.ADMIN_EMAIL} can send invitation/redeem codes."
            }
            require(request.status == "PAID_PENDING_CODE") {
                "Code already issued or request closed."
            }
            val countryRegion = RegionCatalog.findByRegionCode(request.regionCode, availableRegions)
            val suffix = UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
            val generatedCode = "ORV-${countryRegion.code}-$suffix"
            val codeRef = db.collection("redeem_codes").document(generatedCode)
            val reqRef = db.collection("code_payment_requests").document(request.requestId)
            docPath = reqRef.path

            val label = if (request.reservationNote.isNotBlank()) {
                "Auto Invite: ${request.reservationNote}".take(80)
            } else {
                "${countryRegion.countryName} Paid Invitation (${countryRegion.currencyCode})".take(80)
            }

            val batch = db.batch()
            batch.set(
                codeRef,
                mapOf(
                    "code" to generatedCode,
                    "amountRupees" to request.amountRupees.coerceIn(1L, 5000000L),
                    "nativeAmount" to request.nativeAmount,
                    "regionCode" to countryRegion.code,
                    "currencyCode" to countryRegion.currencyCode,
                    "targetEmail" to request.userEmail.trim().lowercase(),
                    "codeType" to "INVITATION",
                    "requestId" to request.requestId,
                    "claimedByEmail" to "",
                    "label" to label,
                    "active" to true,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                reqRef,
                mapOf(
                    "status" to "CODE_SENT",
                    "issuedCode" to generatedCode,
                    "sentByEmail" to CatalogData.ADMIN_EMAIL,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(generatedCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun purchaseAndDownloadItem(userId: String, item: CatalogItem, region: AppRegion): Result<Unit> {
        val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        var docPath = "users/$userId/purchases/${item.id}"
        return try {
            val uid = validateSameUser(userId)
            require(item.priceRupees > 0) { "Free items do not require purchase" }
            val ruleCategory = if (item.category.ruleValue == "CLOUD") "GAME" else item.category.ruleValue
            val userRef = db.collection("users").document(uid)
            val purchaseRef = userRef.collection("purchases").document(item.id)
            val downloadRef = userRef.collection("downloads").document(item.id)
            val txRef = userRef.collection("wallet_transactions").document(txId)
            docPath = purchaseRef.path

            val price = item.priceRupees.toLong()
            val nativePaid = RegionCatalog.fromBaseRupees(price, region)
            db.runTransaction { transaction ->
                val userSnap = transaction.get(userRef)
                val purchaseSnap = transaction.get(purchaseRef)
                val downloadSnap = transaction.get(downloadRef)
                val currentBalance = userSnap.getLong("walletBalanceRupees") ?: 0L

                if (!purchaseSnap.exists() && !downloadSnap.exists()) {
                    if (currentBalance < price) {
                        val needed = RegionCatalog.formatBaseAmount(price, region)
                        throw IllegalStateException("Insufficient wallet balance. Need $needed to buy ${item.title}.")
                    }
                    transaction.update(
                        userRef,
                        mapOf(
                            "walletBalanceRupees" to (currentBalance - price),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.set(
                        purchaseRef,
                        mapOf(
                            "userId" to uid,
                            "itemId" to item.id,
                            "title" to item.title.take(100),
                            "category" to ruleCategory,
                            "pricePaidRupees" to price,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "txType" to "PURCHASE",
                            "title" to "Bought ${item.title}".take(100),
                            "codeOrMethod" to "${item.category.label} • ${region.currencyCode}".take(60),
                            "amountRupees" to price,
                            "currencyCode" to region.currencyCode,
                            "nativeAmount" to nativePaid,
                            "redeemNumber" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else if (!purchaseSnap.exists()) {
                    // Already downloaded previously — grant permanent free entitlement without charging
                    transaction.set(
                        purchaseRef,
                        mapOf(
                            "userId" to uid,
                            "itemId" to item.id,
                            "title" to item.title.take(100),
                            "category" to ruleCategory,
                            "pricePaidRupees" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (downloadSnap.exists()) {
                    transaction.update(
                        downloadRef,
                        mapOf(
                            "title" to item.title.take(100),
                            "subtitle" to item.subtitle.take(120),
                            "sizeMb" to item.sizeMb.toLong().coerceIn(1L, 50000L),
                            "installedVersion" to item.latestVersion.take(24),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    transaction.set(
                        downloadRef,
                        mapOf(
                            "userId" to uid,
                            "itemId" to item.id,
                            "title" to item.title.take(100),
                            "category" to ruleCategory,
                            "sizeMb" to item.sizeMb.toLong().coerceIn(1L, 50000L),
                            "subtitle" to item.subtitle.take(120),
                            "installedVersion" to item.initialInstallVersion.take(24),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveDownload(userId: String, item: CatalogItem): Result<Unit> {
        var docPath = "users/$userId/downloads/${item.id}"
        return try {
            val uid = validateSameUser(userId)
            require(item.id.isNotBlank()) { "Item ID must not be blank" }
            val ruleCategory = if (item.category.ruleValue == "CLOUD") "GAME" else item.category.ruleValue
            val userRef = db.collection("users").document(uid)
            val downloadRef = userRef.collection("downloads").document(item.id)
            val purchaseRef = userRef.collection("purchases").document(item.id)
            docPath = downloadRef.path
            db.runTransaction { transaction ->
                val existingDownload = transaction.get(downloadRef)
                val existingPurchase = transaction.get(purchaseRef)
                if (!existingPurchase.exists()) {
                    // Record permanent free entitlement once downloaded so future price additions never charge this email
                    transaction.set(
                        purchaseRef,
                        mapOf(
                            "userId" to uid,
                            "itemId" to item.id,
                            "title" to item.title.take(100),
                            "category" to ruleCategory,
                            "pricePaidRupees" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (existingDownload.exists()) {
                    transaction.update(
                        downloadRef,
                        mapOf(
                            "title" to item.title.take(100),
                            "subtitle" to item.subtitle.take(120),
                            "sizeMb" to item.sizeMb.toLong().coerceIn(1L, 50000L),
                            "installedVersion" to item.latestVersion.take(24),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    transaction.set(
                        downloadRef,
                        mapOf(
                            "userId" to uid,
                            "itemId" to item.id,
                            "title" to item.title.take(100),
                            "category" to ruleCategory,
                            "sizeMb" to item.sizeMb.toLong().coerceIn(1L, 50000L),
                            "subtitle" to item.subtitle.take(120),
                            "installedVersion" to item.initialInstallVersion.take(24),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateInstalledVersion(userId: String, item: CatalogItem): Result<Unit> {
        var docPath = "users/$userId/downloads/${item.id}"
        return try {
            val uid = validateSameUser(userId)
            val docRef = db.collection("users").document(uid)
                .collection("downloads").document(item.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "installedVersion" to item.latestVersion.take(24),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeDownload(userId: String, itemId: String): Result<Unit> {
        var docPath = "users/$userId/downloads/$itemId"
        return try {
            val uid = validateSameUser(userId)
            require(itemId.isNotBlank()) { "Item ID must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("downloads").document(itemId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitReview(
        userId: String,
        itemId: String,
        reviewerName: String,
        rating: Int,
        comment: String
    ): Result<Unit> {
        var docPath = "catalog_items/$itemId/reviews/$userId"
        return try {
            val uid = validateSameUser(userId)
            val cleanComment = comment.trim().take(500)
            require(cleanComment.isNotEmpty()) { "Please write a short review comment" }
            val safeRating = rating.coerceIn(1, 5).toLong()
            val safeName = reviewerName.trim().ifBlank { "ORVION User" }.take(60)
            val docRef = db.collection("catalog_items").document(itemId)
                .collection("reviews").document(uid)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "reviewerName" to safeName,
                        "rating" to safeRating,
                        "comment" to cleanComment,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "itemId" to itemId,
                        "reviewerName" to safeName,
                        "rating" to safeRating,
                        "comment" to cleanComment,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishCatalogItem(
        userId: String,
        title: String,
        subtitle: String,
        category: CatalogCategory,
        nativePrice: Double,
        region: AppRegion,
        sizeMb: Long,
        latestVersion: String,
        description: String,
        cloudSupported: Boolean
    ): Result<Unit> {
        val cleanSlug = title.trim().lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifBlank { "item" }
        val itemId = "${category.ruleValue.lowercase()}_${cleanSlug}_${UUID.randomUUID().toString().take(6)}"
        var docPath = "catalog_items/$itemId"
        return try {
            val uid = validateSameUser(userId)
            requireAdminEmail()
            val basePriceRupees = RegionCatalog.toBaseRupees(nativePrice, region).coerceIn(0L, 5000000L)
            val docRef = db.collection("catalog_items").document(itemId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "itemId" to itemId,
                    "title" to title.trim().take(100),
                    "subtitle" to subtitle.trim().take(120),
                    "category" to category.ruleValue,
                    "priceRupees" to basePriceRupees,
                    "sizeMb" to sizeMb.coerceIn(1L, 50000L),
                    "latestVersion" to latestVersion.trim().ifBlank { "1.0.0" }.take(24),
                    "description" to description.trim().take(600),
                    "cloudSupported" to (cloudSupported || category == CatalogCategory.CLOUD),
                    "cloudCostPerHourRupees" to 10L,
                    "currencyCode" to region.currencyCode,
                    "nativePrice" to nativePrice.coerceIn(0.0, 5000000.0),
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun bumpCatalogItemVersion(
        userId: String,
        item: CatalogItem,
        newVersion: String
    ): Result<Unit> {
        var docPath = "catalog_items/${item.id}"
        return try {
            val uid = validateSameUser(userId)
            requireAdminEmail()
            val docRef = db.collection("catalog_items").document(item.id)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "latestVersion" to newVersion.trim().take(24),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "itemId" to item.id,
                        "title" to item.title.take(100),
                        "subtitle" to item.subtitle.take(120),
                        "category" to item.category.ruleValue,
                        "priceRupees" to item.priceRupees.toLong().coerceIn(0L, 5000000L),
                        "sizeMb" to item.sizeMb.toLong().coerceIn(1L, 50000L),
                        "latestVersion" to newVersion.trim().take(24),
                        "description" to item.description.take(600),
                        "cloudSupported" to item.cloudSupported,
                        "cloudCostPerHourRupees" to item.cloudCostPerHourRupees.toLong().coerceIn(0L, 500L),
                        "currencyCode" to item.nativeCurrencyCode.ifBlank { "INR" },
                        "nativePrice" to item.nativePrice.coerceIn(0.0, 5000000.0),
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateCatalogItem(
        userId: String,
        itemId: String,
        category: CatalogCategory,
        title: String,
        subtitle: String,
        nativePrice: Double,
        region: AppRegion,
        sizeMb: Long,
        latestVersion: String,
        description: String,
        cloudSupported: Boolean
    ): Result<Unit> {
        var docPath = "catalog_items/$itemId"
        return try {
            val uid = validateSameUser(userId)
            requireAdminEmail()
            val basePriceRupees = RegionCatalog.toBaseRupees(nativePrice, region).coerceIn(0L, 5000000L)
            val docRef = db.collection("catalog_items").document(itemId)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "title" to title.trim().take(100),
                        "subtitle" to subtitle.trim().take(120),
                        "priceRupees" to basePriceRupees,
                        "sizeMb" to sizeMb.coerceIn(1L, 50000L),
                        "latestVersion" to latestVersion.trim().ifBlank { "1.0.0" }.take(24),
                        "description" to description.trim().take(600),
                        "cloudSupported" to cloudSupported,
                        "cloudCostPerHourRupees" to 10L,
                        "currencyCode" to region.currencyCode,
                        "nativePrice" to nativePrice.coerceIn(0.0, 5000000.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "itemId" to itemId,
                        "title" to title.trim().take(100),
                        "subtitle" to subtitle.trim().take(120),
                        "category" to category.ruleValue,
                        "priceRupees" to basePriceRupees,
                        "sizeMb" to sizeMb.coerceIn(1L, 50000L),
                        "latestVersion" to latestVersion.trim().ifBlank { "1.0.0" }.take(24),
                        "description" to description.trim().take(600),
                        "cloudSupported" to (cloudSupported || category == CatalogCategory.CLOUD),
                        "cloudCostPerHourRupees" to 10L,
                        "currencyCode" to region.currencyCode,
                        "nativePrice" to nativePrice.coerceIn(0.0, 5000000.0),
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteCatalogItem(
        userId: String,
        itemId: String
    ): Result<Unit> {
        var docPath = "catalog_items/$itemId"
        return try {
            validateSameUser(userId)
            requireAdminEmail()
            val docRef = db.collection("catalog_items").document(itemId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun atomicInventBatchCodes(
        userId: String,
        countryRegion: AppRegion,
        targetEmails: List<String>,
        nativeAmount: Double,
        codeType: String,
        label: String
    ): Result<List<String>> {
        var docPath = "redeem_codes"
        return try {
            val uid = validateSameUser(userId)
            requireAdminEmail()
            val cleanEmails = targetEmails
                .map { it.trim().lowercase().take(120) }
                .filter { it.contains("@") && it.length >= 5 }
                .distinct()
            require(cleanEmails.isNotEmpty()) { "Enter at least one valid recipient email" }
            require(countryRegion.code != "ALL") { "Codes must be locked to a single country" }
            require(nativeAmount > 0.0 && nativeAmount <= 5000000.0) {
                "Amount must be greater than 0 ${countryRegion.currencyCode}"
            }
            val safeType = if (codeType == "INVITATION") "INVITATION" else "REDEEM"
            val amountRupees = RegionCatalog.toBaseRupees(nativeAmount, countryRegion)
            val cleanLabel = label.trim().ifBlank {
                if (safeType == "INVITATION") "Atomic Reservation Invite" else "Atomic Redeem Code"
            }.take(80)

            val inventedCodes = mutableListOf<String>()
            val batch = db.batch()
            for (email in cleanEmails.take(50)) {
                val invented = inventCodeToken(countryRegion.code)
                inventedCodes.add(invented)
                val docRef = db.collection("redeem_codes").document(invented)
                docPath = docRef.path
                batch.set(
                    docRef,
                    mapOf(
                        "code" to invented,
                        "amountRupees" to amountRupees,
                        "nativeAmount" to nativeAmount,
                        "regionCode" to countryRegion.code,
                        "currencyCode" to countryRegion.currencyCode,
                        "targetEmail" to email,
                        "codeType" to safeType,
                        "requestId" to "",
                        "claimedByEmail" to "",
                        "label" to cleanLabel,
                        "active" to true,
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(inventedCodes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createRedeemCode(
        userId: String,
        code: String,
        countryRegion: AppRegion,
        targetEmail: String,
        nativeAmount: Double,
        codeType: String,
        label: String
    ): Result<Unit> {
        val cleanCode = code.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "")
        var docPath = "redeem_codes/$cleanCode"
        return try {
            val uid = validateSameUser(userId)
            requireAdminEmail()
            val cleanEmail = targetEmail.trim().lowercase().take(120)
            require(cleanCode.isNotBlank()) { "Code must contain letters or digits" }
            require(cleanEmail.contains("@") && cleanEmail.length >= 5) {
                "Enter the exact user email allowed to use this code"
            }
            require(countryRegion.code != "ALL") {
                "Redeem code must be locked to a single country and its currency"
            }
            require(nativeAmount > 0.0 && nativeAmount <= 5000000.0) {
                "Amount must be greater than 0 ${countryRegion.currencyCode}"
            }
            val safeType = if (codeType == "INVITATION") "INVITATION" else "REDEEM"
            val amountRupees = RegionCatalog.toBaseRupees(nativeAmount, countryRegion)
            val docRef = db.collection("redeem_codes").document(cleanCode)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                throw IllegalStateException("Code $cleanCode already exists")
            }
            docRef.set(
                mapOf(
                    "code" to cleanCode,
                    "amountRupees" to amountRupees,
                    "nativeAmount" to nativeAmount,
                    "regionCode" to countryRegion.code,
                    "currencyCode" to countryRegion.currencyCode,
                    "targetEmail" to cleanEmail,
                    "codeType" to safeType,
                    "requestId" to "",
                    "claimedByEmail" to "",
                    "label" to label.trim().ifBlank {
                        if (safeType == "INVITATION") "Reservation Invitation Code" else "ORVION Registration Code"
                    }.take(80),
                    "active" to true,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleRedeemCodeActive(userId: String, codeId: String, active: Boolean): Result<Unit> {
        var docPath = "redeem_codes/$codeId"
        return try {
            validateSameUser(userId)
            requireAdminEmail()
            val docRef = db.collection("redeem_codes").document(codeId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun redeemMoneyToWallet(
        userId: String,
        userEmail: String,
        userActiveRegion: AppRegion,
        code: String,
        availableRegions: List<AppRegion>
    ): Result<Triple<Double, String, Long>> {
        val cleanCode = code.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "")
        val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        var docPath = "redeem_codes/$cleanCode"
        return try {
            val uid = validateSameUser(userId)
            val cleanUserEmail = userEmail.trim().lowercase()
            require(cleanUserEmail.contains("@")) { "Verified Google email required to redeem codes" }
            require(cleanCode.isNotBlank()) { "Enter a valid registration or invitation code" }

            val codeRef = db.collection("redeem_codes").document(cleanCode)
            val codeSnap = codeRef.get().await()
            if (!codeSnap.exists()) {
                throw IllegalStateException("No code found for your email ($cleanCode). Pay to request a code from ${CatalogData.ADMIN_EMAIL}.")
            }

            val isActive = codeSnap.getBoolean("active") ?: false
            if (!isActive) {
                throw IllegalStateException("Code $cleanCode has already been redeemed or deactivated.")
            }

            val targetEmail = (codeSnap.getString("targetEmail") ?: "").trim().lowercase()
            if (targetEmail != cleanUserEmail) {
                throw IllegalStateException("This code is restricted to $targetEmail only.")
            }

            val codeCountryCode = (codeSnap.getString("regionCode") ?: "").trim().uppercase()
            val codeCurrency = (codeSnap.getString("currencyCode") ?: "INR").trim().uppercase()
            val codeCountry = RegionCatalog.findByRegionCode(codeCountryCode, availableRegions)
            if (!codeCountryCode.equals(userActiveRegion.code, ignoreCase = true) ||
                !codeCurrency.equals(userActiveRegion.currencyCode, ignoreCase = true)
            ) {
                throw IllegalStateException(
                    "Code $cleanCode is locked to ${codeCountry.flag} ${codeCountry.countryName} ($codeCurrency). Switch your country to ${codeCountry.countryName} first."
                )
            }

            val resolvedAmount = codeSnap.getLong("amountRupees") ?: 0L
            val codeNativeAmount = codeSnap.getDouble("nativeAmount") ?: resolvedAmount.toDouble()
            require(resolvedAmount > 0L) { "Invalid redeem code amount" }

            val formattedNative = RegionCatalog.formatNativeAmount(codeNativeAmount, codeCountry)
            val userRef = db.collection("users").document(uid)
            val claimRef = userRef.collection("redeemed_codes").document(cleanCode)
            val txRef = userRef.collection("wallet_transactions").document(txId)
            docPath = userRef.path

            val nextRedeemCount = db.runTransaction { transaction ->
                val claimSnap = transaction.get(claimRef)
                val liveCodeSnap = transaction.get(codeRef)
                val snap = transaction.get(userRef)

                if (claimSnap.exists() || liveCodeSnap.getBoolean("active") != true) {
                    throw IllegalStateException("Code $cleanCode has already been claimed.")
                }

                val currentBalance = snap.getLong("walletBalanceRupees") ?: 0L
                val currentCount = snap.getLong("redeemCount") ?: 0L
                val currentTotal = snap.getLong("totalRedeemedRupees") ?: 0L
                val updatedCount = currentCount + 1L

                transaction.update(
                    userRef,
                    mapOf(
                        "walletBalanceRupees" to (currentBalance + resolvedAmount),
                        "redeemCount" to updatedCount,
                        "totalRedeemedRupees" to (currentTotal + resolvedAmount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.update(
                    codeRef,
                    mapOf(
                        "active" to false,
                        "claimedByEmail" to cleanUserEmail,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.set(
                    claimRef,
                    mapOf(
                        "userId" to uid,
                        "code" to cleanCode,
                        "amountRupees" to resolvedAmount,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "txType" to "REDEEM_IN",
                        "title" to "Redeemed $formattedNative ($codeCurrency)".take(100),
                        "codeOrMethod" to "$cleanCode • $cleanUserEmail".take(60),
                        "amountRupees" to resolvedAmount,
                        "currencyCode" to codeCurrency,
                        "nativeAmount" to codeNativeAmount,
                        "redeemNumber" to updatedCount,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                updatedCount
            }.await()

            Result.success(Triple(codeNativeAmount, codeCurrency, nextRedeemCount))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun redeemFromWallet(
        userId: String,
        methodLabel: String,
        region: AppRegion,
        nativeAmount: Double
    ): Result<Long> {
        val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        var docPath = "users/$userId"
        return try {
            val uid = validateSameUser(userId)
            val cleanMethod = methodLabel.trim().ifBlank { "Instant Payout" }.take(60)
            val amountRupees = RegionCatalog.toBaseRupees(nativeAmount, region)
            require(amountRupees in 10L..500000L) {
                "Payout redeem must be at least ${RegionCatalog.formatBaseAmount(10L, region)}"
            }
            val formattedNative = RegionCatalog.formatNativeAmount(nativeAmount, region)
            val userRef = db.collection("users").document(uid)
            val txRef = userRef.collection("wallet_transactions").document(txId)
            docPath = userRef.path

            val nextRedeemCount = db.runTransaction { transaction ->
                val snap = transaction.get(userRef)
                val currentBalance = snap.getLong("walletBalanceRupees") ?: 0L
                if (currentBalance < amountRupees) {
                    throw IllegalStateException("Insufficient wallet balance to redeem $formattedNative.")
                }
                val currentCount = snap.getLong("redeemCount") ?: 0L
                val currentTotal = snap.getLong("totalRedeemedRupees") ?: 0L
                val updatedCount = currentCount + 1L

                transaction.update(
                    userRef,
                    mapOf(
                        "walletBalanceRupees" to (currentBalance - amountRupees),
                        "redeemCount" to updatedCount,
                        "totalRedeemedRupees" to (currentTotal + amountRupees),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val txPayload = mapOf(
                    "userId" to uid,
                    "txType" to "REDEEM_OUT",
                    "title" to "Redeemed $formattedNative via $cleanMethod".take(100),
                    "codeOrMethod" to "$cleanMethod • ${region.currencyCode}".take(60),
                    "amountRupees" to amountRupees,
                    "currencyCode" to region.currencyCode,
                    "nativeAmount" to nativeAmount,
                    "redeemNumber" to updatedCount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                transaction.set(txRef, txPayload)
                updatedCount
            }.await()

            Result.success(nextRedeemCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun startCloudSession(userId: String, game: CatalogItem, region: AppRegion): Result<CloudGameSession> {
        val sessionId = "sess_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        var docPath = "users/$userId/cloud_sessions/$sessionId"
        return try {
            val uid = validateSameUser(userId)
            val userRef = db.collection("users").document(uid)
            val sessionRef = userRef.collection("cloud_sessions").document(sessionId)
            val txRef = userRef.collection("wallet_transactions").document(txId)
            docPath = sessionRef.path

            val expiresAtMillis = System.currentTimeMillis() + 60L * 60L * 1000L
            val cloudNativeCost = RegionCatalog.fromBaseRupees(10L, region)
            db.runTransaction { transaction ->
                val userSnap = transaction.get(userRef)
                val currentBalance = userSnap.getLong("walletBalanceRupees") ?: 0L
                if (currentBalance < 10L) {
                    val needed = RegionCatalog.formatBaseAmount(10L, region)
                    throw IllegalStateException("Insufficient wallet balance. Need $needed for 1 hour of Cloud Play.")
                }

                transaction.update(
                    userRef,
                    mapOf(
                        "walletBalanceRupees" to (currentBalance - 10L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val sessionPayload = mapOf(
                    "userId" to uid,
                    "gameId" to game.id,
                    "gameTitle" to game.title.take(100),
                    "costRupees" to 10L,
                    "durationMinutes" to 60L,
                    "highScore" to 0L,
                    "status" to "ACTIVE",
                    "expiresAtMillis" to expiresAtMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                transaction.set(sessionRef, sessionPayload)

                val txPayload = mapOf(
                    "userId" to uid,
                    "txType" to "CLOUD_PLAY",
                    "title" to "1 Hr Cloud Pass: ${game.title}".take(100),
                    "codeOrMethod" to "${game.title} • ${region.currencyCode}".take(60),
                    "amountRupees" to 10L,
                    "currencyCode" to region.currencyCode,
                    "nativeAmount" to cloudNativeCost,
                    "redeemNumber" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                transaction.set(txRef, txPayload)
            }.await()

            Result.success(
                CloudGameSession(
                    id = sessionId,
                    userId = uid,
                    gameId = game.id,
                    gameTitle = game.title.take(100),
                    costRupees = 10L,
                    durationMinutes = 60L,
                    highScore = 0L,
                    status = "ACTIVE",
                    expiresAtMillis = expiresAtMillis,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCloudSessionScore(
        userId: String,
        sessionId: String,
        highScore: Long
    ): Result<Unit> {
        var docPath = "users/$userId/cloud_sessions/$sessionId"
        return try {
            val uid = validateSameUser(userId)
            require(sessionId.isNotBlank()) { "Session ID must not be blank" }
            val sessionRef = db.collection("users").document(uid)
                .collection("cloud_sessions").document(sessionId)
            docPath = sessionRef.path
            sessionRef.update(
                mapOf(
                    "highScore" to highScore.coerceIn(0L, 10000000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun endCloudSession(
        userId: String,
        sessionId: String,
        highScore: Long
    ): Result<Unit> {
        var docPath = "users/$userId/cloud_sessions/$sessionId"
        return try {
            val uid = validateSameUser(userId)
            require(sessionId.isNotBlank()) { "Session ID must not be blank" }
            val sessionRef = db.collection("users").document(uid)
                .collection("cloud_sessions").document(sessionId)
            docPath = sessionRef.path
            sessionRef.update(
                mapOf(
                    "status" to "ENDED",
                    "highScore" to highScore.coerceIn(0L, 10000000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addSearchHistory(
        userId: String,
        queryText: String,
        categoryFilter: String
    ): Result<Unit> {
        val cleanQuery = queryText.trim().take(100)
        if (cleanQuery.isEmpty()) return Result.success(Unit)
        val historyId = "q_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        var docPath = "users/$userId/search_history/$historyId"
        return try {
            val uid = validateSameUser(userId)
            val safeFilter = if (categoryFilter in listOf("ALL", "EBOOK", "APP", "GAME", "CLOUD")) {
                categoryFilter
            } else {
                "ALL"
            }
            val docRef = db.collection("users").document(uid)
                .collection("search_history").document(historyId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "queryText" to cleanQuery,
                    "categoryFilter" to safeFilter,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSearchHistoryItem(userId: String, historyId: String): Result<Unit> {
        var docPath = "users/$userId/search_history/$historyId"
        return try {
            val uid = validateSameUser(userId)
            require(historyId.isNotBlank()) { "History ID must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("search_history").document(historyId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAllSearchHistory(userId: String): Result<Int> {
        var docPath = "users/$userId/search_history"
        return try {
            val uid = validateSameUser(userId)
            val colRef = db.collection("users").document(uid).collection("search_history")
            docPath = colRef.path
            val snapshot = colRef.get().await()
            if (snapshot.isEmpty) return Result.success(0)
            val chunks = snapshot.documents.chunked(400)
            for (chunk in chunks) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(snapshot.size())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
