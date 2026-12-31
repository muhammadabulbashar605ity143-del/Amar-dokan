package com.example.data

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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

class PlatformRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logErrors(uid: String, path: String, op: OperationType): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: (error as? Exception)
            if (root != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(root, op, path)
            }
            throw error
        }

    // --- Subscription Config (bKash number & plans) ---
    fun observeSubscriptionConfig(userId: String): Flow<SubscriptionConfig> = flow {
        val path = "app_config/subscription"
        emitAll(
            db.collection("app_config").document("subscription")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) SubscriptionConfig()
                    else snap.toObject(SubscriptionConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: SubscriptionConfig()
                }
                .catch { emit(SubscriptionConfig()) }
        )
    }

    suspend fun saveSubscriptionConfig(
        bkashNumber: String,
        bkashType: String,
        monthlyPriceTaka: Int,
        halfYearlyPriceTaka: Int,
        yearlyPriceTaka: Int,
        instructions: String?,
    ): Result<Unit> {
        val cleanNum = normalizePhoneDigits(bkashNumber).ifEmpty { bkashNumber.trim() }.take(30)
        if (cleanNum.length < 6) {
            return Result.failure(IllegalArgumentException("Valid bKash number required"))
        }
        val cleanType = if (bkashType in listOf("personal", "merchant", "agent")) bkashType else "personal"
        val docRef = db.collection("app_config").document("subscription")
        return try {
            requireUserId()
            val payload = mapOf(
                "bkashNumber" to cleanNum,
                "bkashType" to cleanType,
                "monthlyPriceTaka" to monthlyPriceTaka.coerceIn(1, 1_000_000),
                "halfYearlyPriceTaka" to halfYearlyPriceTaka.coerceIn(1, 1_000_000),
                "yearlyPriceTaka" to yearlyPriceTaka.coerceIn(1, 1_000_000),
                "instructions" to instructions?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Payment Requests (User & Admin) ---
    fun observeMyPaymentRequests(ownerId: String): Flow<List<PaymentRequest>> = flow {
        val path = "payment_requests"
        emitAll(
            db.collection("payment_requests")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logErrors(ownerId, path, OperationType.LIST)
        )
    }

    fun observeAllPaymentRequests(adminUid: String): Flow<List<PaymentRequest>> = flow {
        val path = "payment_requests"
        emitAll(
            db.collection("payment_requests")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<PaymentRequest> {
                                when (it.status) {
                                    "pending" -> 0
                                    "approved" -> 1
                                    else -> 2
                                }
                            }.thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        )
                }
                .logErrors(adminUid, path, OperationType.LIST)
        )
    }

    suspend fun submitPaymentRequest(
        shop: Shop,
        userEmail: String?,
        plan: SubscriptionPlan,
        bkashSenderNumber: String,
        trxId: String,
        note: String?,
    ): Result<Unit> {
        val cleanSender = normalizePhoneDigits(bkashSenderNumber).ifEmpty { bkashSenderNumber.trim() }.take(30)
        val cleanTrx = trxId.trim().uppercase().take(80)
        if (cleanSender.length < 6 || cleanTrx.length < 4) {
            return Result.failure(IllegalArgumentException("Valid bKash number and TrxID required"))
        }
        val ref = db.collection("payment_requests").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "ownerId" to uid,
                "shopId" to shop.id,
                "shopName" to shop.shopName.take(120).ifEmpty { "My Shop" },
                "userEmail" to userEmail?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                "planId" to plan.id,
                "planLabel" to plan.label.take(80),
                "durationDays" to plan.durationDays.coerceIn(1, 400),
                "amountPaisa" to (plan.priceTaka.toLong() * 100L).coerceIn(100L, 100_000_000L),
                "bkashSenderNumber" to cleanSender,
                "trxId" to cleanTrx,
                "note" to note?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun approvePaymentRequestAtomic(
        request: PaymentRequest,
        targetShop: Shop?,
        adminNote: String?,
    ): Result<Unit> {
        val reqRef = db.collection("payment_requests").document(request.id)
        val shopRef = db.collection("shops").document(request.shopId)
        return try {
            requireUserId()
            val nowMs = System.currentTimeMillis()
            val baseMs = maxOf(
                nowMs,
                targetShop?.subscriptionEndsAt?.toDate()?.time ?: 0L,
                targetShop?.trialEndsAt?.toDate()?.time ?: 0L,
            )
            val newEndTs = Timestamp(Date(baseMs + request.durationDays.toLong() * 86_400_000L))
            val batch = db.batch()
            batch.update(
                reqRef,
                mapOf(
                    "status" to "approved",
                    "adminNote" to adminNote?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                shopRef,
                mapOf(
                    "subscriptionStatus" to "active",
                    "subscriptionEndsAt" to newEndTs,
                    "trialEndsAt" to newEndTs,
                    "adminNote" to null,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, reqRef.path)
            Result.failure(e)
        }
    }

    suspend fun rejectPaymentRequest(
        requestId: String,
        adminNote: String?,
    ): Result<Unit> {
        val reqRef = db.collection("payment_requests").document(requestId)
        return try {
            requireUserId()
            reqRef.update(
                mapOf(
                    "status" to "rejected",
                    "adminNote" to adminNote?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, reqRef.path)
            Result.failure(e)
        }
    }

    // --- Admin Control of All Shops ---
    fun observeAllShops(adminUid: String): Flow<List<Shop>> = flow {
        val path = "shops"
        emitAll(
            db.collection("shops")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logErrors(adminUid, path, OperationType.LIST)
        )
    }

    suspend fun adminUpdateShopStatus(
        shop: Shop,
        newStatus: String, // active, expired, blocked, trial
        addDays: Int = 0,
        adminNote: String? = null,
    ): Result<Unit> {
        val shopRef = db.collection("shops").document(shop.id)
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any?>(
                "subscriptionStatus" to newStatus,
                "adminNote" to adminNote?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (addDays > 0) {
                val nowMs = System.currentTimeMillis()
                val baseMs = maxOf(
                    nowMs,
                    shop.subscriptionEndsAt?.toDate()?.time ?: 0L,
                    shop.trialEndsAt?.toDate()?.time ?: 0L,
                )
                val newEndTs = Timestamp(Date(baseMs + addDays.toLong() * 86_400_000L))
                updates["trialEndsAt"] = newEndTs
                updates["subscriptionEndsAt"] = newEndTs
            }
            shopRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, shopRef.path)
            Result.failure(e)
        }
    }

    // --- Notices (Broadcast & Shop-Targeted) ---
    fun observeUserNotices(ownerId: String): Flow<List<AdminNotice>> = flow {
        val broadcastFlow = db.collection("notices")
            .whereEqualTo("active", true)
            .whereEqualTo("targetType", "all")
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminNotice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { emit(emptyList()) }

        val targetedFlow = db.collection("notices")
            .whereEqualTo("active", true)
            .whereEqualTo("targetOwnerId", ownerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminNotice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { emit(emptyList()) }

        emitAll(
            combine(broadcastFlow, targetedFlow) { allList, myList ->
                (allList + myList)
                    .distinctBy { it.id }
                    .sortedWith(
                        compareBy<AdminNotice> {
                            when (it.priority) {
                                "urgent" -> 0
                                "warning" -> 1
                                else -> 2
                            }
                        }.thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    )
            }
        )
    }

    fun observeAllNotices(adminUid: String): Flow<List<AdminNotice>> = flow {
        val path = "notices"
        emitAll(
            db.collection("notices")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminNotice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logErrors(adminUid, path, OperationType.LIST)
        )
    }

    suspend fun createNotice(
        title: String,
        message: String,
        priority: String,
        targetType: String,
        targetShop: Shop?,
    ): Result<Unit> {
        val cleanTitle = title.trim().take(120)
        val cleanMsg = message.trim().take(1000)
        if (cleanTitle.isEmpty() || cleanMsg.isEmpty()) {
            return Result.failure(IllegalArgumentException("Title and message required"))
        }
        val cleanPriority = if (priority in listOf("info", "warning", "urgent")) priority else "info"
        val isShopTarget = targetType == "shop" && targetShop != null
        val ref = db.collection("notices").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "title" to cleanTitle,
                "message" to cleanMsg,
                "priority" to cleanPriority,
                "targetType" to if (isShopTarget) "shop" else "all",
                "targetShopId" to if (isShopTarget) targetShop?.id else null,
                "targetShopName" to if (isShopTarget) targetShop?.shopName?.take(120) else null,
                "targetOwnerId" to if (isShopTarget) targetShop?.ownerId else null,
                "active" to true,
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun toggleNoticeActive(noticeId: String, active: Boolean): Result<Unit> {
        val ref = db.collection("notices").document(noticeId)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotice(noticeId: String): Result<Unit> {
        val ref = db.collection("notices").document(noticeId)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }
}
