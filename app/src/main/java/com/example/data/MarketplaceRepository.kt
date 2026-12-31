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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing marketplace.")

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

    fun observeActivePosts(userId: String): Flow<List<MarketplacePost>> = flow {
        val path = "marketplace_posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MarketplacePost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logErrors(userId, path, OperationType.LIST)
        )
    }

    fun observeMyPosts(sellerId: String): Flow<List<MarketplacePost>> = flow {
        val path = "marketplace_posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("sellerId", sellerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MarketplacePost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logErrors(sellerId, path, OperationType.LIST)
        )
    }

    fun observeSellerOrders(sellerId: String): Flow<List<MarketplaceOrder>> = flow {
        val path = "marketplace_orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("sellerId", sellerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MarketplaceOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<MarketplaceOrder> {
                                when (it.status) {
                                    "pending" -> 0
                                    "confirmed" -> 1
                                    "delivered" -> 2
                                    else -> 3
                                }
                            }.thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        )
                }
                .logErrors(sellerId, path, OperationType.LIST)
        )
    }

    fun observeBuyerOrders(buyerId: String): Flow<List<MarketplaceOrder>> = flow {
        val path = "marketplace_orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("buyerId", buyerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MarketplaceOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logErrors(buyerId, path, OperationType.LIST)
        )
    }

    suspend fun savePost(
        existing: MarketplacePost?,
        shop: Shop,
        title: String,
        description: String?,
        categoryTag: String,
        condition: String,
        brand: String?,
        pricePaisa: Long,
        stockQty: Int,
        sellerPhone: String?,
        sellerAddress: String?,
        photoBase64: String?,
        active: Boolean,
    ): Result<Unit> {
        val cleanTitle = title.trim().take(160)
        if (cleanTitle.isEmpty() || pricePaisa < 100L || stockQty < 0) {
            return Result.failure(IllegalArgumentException("Valid title, price and stock required"))
        }
        val cleanTag = if (categoryTag in MARKET_CATEGORY_TAGS) categoryTag else "other"
        val cleanCond = if (condition == "used") "used" else "new"
        val cleanPhoto = photoBase64?.takeIf { it.isNotBlank() && it.length <= 260_000 }
        val ref = if (existing != null && existing.id.isNotBlank()) {
            db.collection("marketplace_posts").document(existing.id)
        } else {
            db.collection("marketplace_posts").document()
        }
        return try {
            val uid = requireUserId()
            if (existing == null) {
                val payload = mapOf(
                    "sellerId" to uid,
                    "sellerShopId" to shop.id,
                    "sellerShopName" to shop.shopName.trim().take(120).ifEmpty { "Mobile Shop" },
                    "sellerPhone" to sellerPhone?.trim()?.takeIf { it.isNotEmpty() }?.take(30),
                    "sellerAddress" to sellerAddress?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                    "title" to cleanTitle,
                    "description" to description?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
                    "categoryTag" to cleanTag,
                    "condition" to cleanCond,
                    "brand" to brand?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                    "pricePaisa" to pricePaisa.coerceIn(100L, 100_000_000_000L),
                    "stockQty" to stockQty.coerceIn(0, 100_000),
                    "photoBase64" to cleanPhoto,
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val updates = hashMapOf<String, Any?>(
                    "sellerShopName" to shop.shopName.trim().take(120).ifEmpty { "Mobile Shop" },
                    "sellerPhone" to sellerPhone?.trim()?.takeIf { it.isNotEmpty() }?.take(30),
                    "sellerAddress" to sellerAddress?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                    "title" to cleanTitle,
                    "description" to description?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
                    "categoryTag" to cleanTag,
                    "condition" to cleanCond,
                    "brand" to brand?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                    "pricePaisa" to pricePaisa.coerceIn(100L, 100_000_000_000L),
                    "stockQty" to stockQty.coerceIn(0, 100_000),
                    "photoBase64" to cleanPhoto,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existing == null) OperationType.CREATE else OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun togglePostActive(postId: String, active: Boolean): Result<Unit> {
        val ref = db.collection("marketplace_posts").document(postId)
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

    suspend fun deletePost(postId: String): Result<Unit> {
        val ref = db.collection("marketplace_posts").document(postId)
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

    suspend fun placeOrder(
        post: MarketplacePost,
        buyerName: String,
        buyerPhone: String,
        buyerAddress: String,
        buyerEmail: String?,
        quantity: Int,
        paymentMethod: String,
        trxId: String?,
        note: String?,
    ): Result<Unit> {
        val cleanName = buyerName.trim().take(120)
        val cleanPhone = normalizePhoneDigits(buyerPhone).ifEmpty { buyerPhone.trim() }.take(30)
        val cleanAddress = buyerAddress.trim().take(300)
        val qty = quantity.coerceIn(1, 1000)
        if (cleanName.isEmpty() || cleanPhone.length < 6 || cleanAddress.length < 3) {
            return Result.failure(IllegalArgumentException("Valid name, phone and address required"))
        }
        val cleanPay = if (paymentMethod == "bkash") "bkash" else "cod"
        val unitPrice = post.pricePaisa
        val total = unitPrice * qty.toLong()
        val ref = db.collection("marketplace_orders").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "postId" to post.id,
                "postTitle" to post.title.take(160),
                "postCategoryTag" to (post.categoryTag.takeIf { it in MARKET_CATEGORY_TAGS } ?: "other"),
                "sellerId" to post.sellerId,
                "sellerShopId" to post.sellerShopId,
                "sellerShopName" to post.sellerShopName.take(120),
                "sellerPhone" to post.sellerPhone?.takeIf { it.isNotBlank() }?.take(30),
                "buyerId" to uid,
                "buyerName" to cleanName,
                "buyerPhone" to cleanPhone,
                "buyerAddress" to cleanAddress,
                "buyerEmail" to buyerEmail?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                "quantity" to qty,
                "unitPricePaisa" to unitPrice,
                "totalPaisa" to total,
                "paymentMethod" to cleanPay,
                "trxId" to trxId?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.take(80),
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

    suspend fun updateOrderStatusBySeller(
        orderId: String,
        newStatus: String,
        sellerNote: String?,
    ): Result<Unit> {
        val cleanStatus = if (newStatus in listOf("pending", "confirmed", "delivered", "cancelled")) {
            newStatus
        } else {
            return Result.failure(IllegalArgumentException("Invalid status"))
        }
        val ref = db.collection("marketplace_orders").document(orderId)
        return try {
            requireUserId()
            val updates = hashMapOf<String, Any?>(
                "status" to cleanStatus,
                "sellerNote" to sellerNote?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrderByBuyer(orderId: String): Result<Unit> {
        val ref = db.collection("marketplace_orders").document(orderId)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "status" to "cancelled",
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
}
