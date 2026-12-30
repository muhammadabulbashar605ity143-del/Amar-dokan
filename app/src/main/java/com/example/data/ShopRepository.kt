package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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
import java.util.Date

class ShopRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun shopIdForOwner(uid: String): String = "shop_${uid.take(64)}"

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, path: String, op: OperationType): Flow<T> =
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

    // --- User Profile ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(userId, path, OperationType.GET)
        )
    }

    suspend fun ensureUserProfile(user: FirebaseUser, preferredLang: AppLang): Result<Unit> {
        val docPath = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Authenticated user mismatch" }
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() }?.take(120) ?: "দোকান মালিক"),
                    "email" to user.email?.take(200),
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "role" to "owner",
                    "preferredLang" to preferredLang.code,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredLanguage(userId: String, lang: AppLang): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredLang" to lang.code,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Shop ---
    fun observeShop(shopId: String, userId: String): Flow<Shop?> = flow {
        val path = "shops/$shopId"
        emitAll(
            db.collection("shops").document(shopId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(userId, path, OperationType.GET)
        )
    }

    suspend fun createShopWithInitialCategory(
        shopName: String,
        template: BusinessCategoryTemplate,
        lang: AppLang,
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val shopId = shopIdForOwner(uid)
        val cleanName = shopName.trim().take(120)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Shop name required"))
        val shopRef = db.collection("shops").document(shopId)
        val userRef = db.collection("users").document(uid)
        return try {
            val trialEnd = Timestamp(Date(System.currentTimeMillis() + 14L * 86_400_000L))
            // Commit shop first so subsequent subcollection rules can verify isShopOwner(shopId)
            val shopPayload = mapOf(
                "ownerId" to uid,
                "shopName" to cleanName,
                "businessCategoryId" to template.key,
                "businessCategoryName" to template.name(lang).take(120),
                "staffUids" to emptyList<String>(),
                "trialEndsAt" to trialEnd,
                "subscriptionStatus" to "trial",
                "language" to lang.code,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            shopRef.set(shopPayload).await()

            val catId = "cat_${template.key}"
            val catRef = shopRef.collection("categories").document(catId)
            val catPayload = mapOf(
                "ownerId" to uid,
                "shopId" to shopId,
                "nameBn" to template.nameBn.take(100),
                "nameEn" to template.nameEn.take(100),
                "baseCategoryKey" to template.key,
                "iconKey" to template.iconKey,
                "defaultUnits" to template.units(lang).take(25),
                "subCategories" to template.subCategories(lang).take(30),
                "customFields" to template.customFields.map { it.key }.take(15),
                "active" to true,
                "staffUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val batch = db.batch()
            batch.set(catRef, catPayload)
            batch.update(
                userRef,
                mapOf(
                    "shopId" to shopId,
                    "preferredLang" to lang.code,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(shopId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "shops/$shopId")
            Result.failure(e)
        }
    }

    suspend fun renameShop(shopId: String, newName: String): Result<Unit> {
        val clean = newName.trim().take(120)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Shop name required"))
        return try {
            requireUserId()
            db.collection("shops").document(shopId).update(
                mapOf(
                    "shopName" to clean,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shops/$shopId")
            Result.failure(e)
        }
    }

    // --- Categories ---
    fun observeCategories(shopId: String, ownerId: String): Flow<List<ShopCategory>> = flow {
        val path = "shops/$shopId/categories"
        emitAll(
            db.collection("shops").document(shopId).collection("categories")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(ownerId, path, OperationType.LIST)
        )
    }

    suspend fun addCategoryFromTemplate(
        shopId: String,
        template: BusinessCategoryTemplate,
        lang: AppLang,
    ): Result<Unit> {
        val catId = "cat_${template.key}"
        val path = "shops/$shopId/categories/$catId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "ownerId" to uid,
                "shopId" to shopId,
                "nameBn" to template.nameBn.take(100),
                "nameEn" to template.nameEn.take(100),
                "baseCategoryKey" to template.key,
                "iconKey" to template.iconKey,
                "defaultUnits" to template.units(lang).take(25),
                "subCategories" to template.subCategories(lang).take(30),
                "customFields" to template.customFields.map { it.key }.take(15),
                "active" to true,
                "staffUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("shops").document(shopId).collection("categories").document(catId)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addCustomCategory(
        shopId: String,
        nameBn: String,
        nameEn: String,
        units: List<String>,
        subCategories: List<String>,
    ): Result<Unit> {
        val cleanBn = nameBn.trim().take(100)
        val cleanEn = nameEn.trim().ifEmpty { cleanBn }.take(100)
        if (cleanBn.isEmpty()) return Result.failure(IllegalArgumentException("Category name required"))
        val ref = db.collection("shops").document(shopId).collection("categories").document()
        return try {
            val uid = requireUserId()
            val safeUnits = units.map { it.trim().take(40) }.filter { it.isNotEmpty() }.ifEmpty { listOf("পিস", "piece") }.take(25)
            val safeSubs = subCategories.map { it.trim().take(60) }.filter { it.isNotEmpty() }.take(30)
            val payload = mapOf(
                "ownerId" to uid,
                "shopId" to shopId,
                "nameBn" to cleanBn,
                "nameEn" to cleanEn,
                "baseCategoryKey" to "other",
                "iconKey" to "other",
                "defaultUnits" to safeUnits,
                "subCategories" to safeSubs,
                "customFields" to listOf(BusinessCategoryCatalog.FIELD_BRAND.key, BusinessCategoryCatalog.FIELD_SIZE.key),
                "active" to true,
                "staffUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(shopId: String, categoryId: String): Result<Unit> {
        val path = "shops/$shopId/categories/$categoryId"
        return try {
            requireUserId()
            db.collection("shops").document(shopId).collection("categories").document(categoryId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Extra Businesses ---
    fun observeBusinesses(shopId: String, ownerId: String): Flow<List<BusinessUnit>> = flow {
        val path = "shops/$shopId/businesses"
        emitAll(
            db.collection("shops").document(shopId).collection("businesses")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BusinessUnit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(ownerId, path, OperationType.LIST)
        )
    }

    suspend fun addBusinessUnit(shopId: String, name: String, categoryKey: String): Result<Unit> {
        val cleanName = name.trim().take(120)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Business name required"))
        val ref = db.collection("shops").document(shopId).collection("businesses").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "ownerId" to uid,
                "shopId" to shopId,
                "name" to cleanName,
                "categoryKey" to categoryKey.take(64),
                "active" to true,
                "staffUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteBusinessUnit(shopId: String, businessId: String): Result<Unit> {
        val path = "shops/$shopId/businesses/$businessId"
        return try {
            requireUserId()
            db.collection("shops").document(shopId).collection("businesses").document(businessId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Products & Owner-Only Costs ---
    fun observeProducts(shopId: String, ownerId: String): Flow<List<Product>> = flow {
        val path = "shops/$shopId/products"
        emitAll(
            db.collection("shops").document(shopId).collection("products")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(ownerId, path, OperationType.LIST)
        )
    }

    fun observeProductCosts(shopId: String, ownerId: String): Flow<List<ProductCost>> = flow {
        val path = "shops/$shopId/product_costs"
        emitAll(
            db.collection("shops").document(shopId).collection("product_costs")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProductCost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(ownerId, path, OperationType.LIST)
        )
    }

    fun observeStockLogs(shopId: String, ownerId: String): Flow<List<StockLog>> = flow {
        val path = "shops/$shopId/stock_logs"
        emitAll(
            db.collection("shops").document(shopId).collection("stock_logs")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StockLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .take(100)
                }
                .logFirestoreErrors(ownerId, path, OperationType.LIST)
        )
    }

    suspend fun saveProductAtomic(
        shopId: String,
        existingProduct: Product?,
        name: String,
        categoryId: String,
        categoryKey: String,
        subCategory: String?,
        skuOrBarcode: String?,
        unit: String,
        sellingPricePaisa: Long,
        purchasePricePaisa: Long,
        quantity: Double,
        lowStockLimit: Double,
        supplierName: String?,
        photoUri: String?,
        extraAttributes: Map<String, String>,
        actorName: String,
    ): Result<Unit> {
        val cleanName = name.trim().take(160)
        val cleanUnit = unit.trim().take(40)
        if (cleanName.isEmpty() || cleanUnit.isEmpty()) {
            return Result.failure(IllegalArgumentException("Name and unit are required"))
        }
        val productsCol = db.collection("shops").document(shopId).collection("products")
        val costsCol = db.collection("shops").document(shopId).collection("product_costs")
        val logsCol = db.collection("shops").document(shopId).collection("stock_logs")
        val productRef = if (existingProduct == null || existingProduct.id.isBlank()) {
            productsCol.document()
        } else {
            productsCol.document(existingProduct.id)
        }
        val productId = productRef.id
        val costRef = costsCol.document(productId)
        val logRef = logsCol.document()
        val (lowStock, outOfStock) = computeStockFlags(quantity, lowStockLimit)
        val cleanAttrs = extraAttributes
            .filterValues { it.isNotBlank() }
            .entries.take(12)
            .associate { it.key.take(40) to it.value.trim().take(120) }

        return try {
            val uid = requireUserId()
            val batch = db.batch()
            if (existingProduct == null) {
                val productPayload = mapOf(
                    "ownerId" to uid,
                    "shopId" to shopId,
                    "name" to cleanName,
                    "categoryId" to categoryId,
                    "categoryKey" to categoryKey,
                    "subCategory" to subCategory?.trim()?.takeIf { it.isNotEmpty() }?.take(100),
                    "skuOrBarcode" to skuOrBarcode?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                    "unit" to cleanUnit,
                    "sellingPricePaisa" to sellingPricePaisa.coerceAtLeast(0L),
                    "quantity" to quantity.coerceAtLeast(0.0),
                    "lowStockLimit" to lowStockLimit.coerceAtLeast(0.0),
                    "supplierName" to supplierName?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                    "photoUri" to photoUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
                    "extraAttributes" to cleanAttrs,
                    "lowStock" to lowStock,
                    "outOfStock" to outOfStock,
                    "active" to true,
                    "staffUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                batch.set(productRef, productPayload)

                val costPayload = mapOf(
                    "ownerId" to uid,
                    "shopId" to shopId,
                    "productId" to productId,
                    "purchasePricePaisa" to purchasePricePaisa.coerceAtLeast(0L),
                    "weightedAvgCostPaisa" to purchasePricePaisa.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                batch.set(costRef, costPayload)

                val logPayload = mapOf(
                    "ownerId" to uid,
                    "shopId" to shopId,
                    "productId" to productId,
                    "productName" to cleanName,
                    "changeType" to "initial",
                    "deltaQty" to quantity,
                    "previousQty" to 0.0,
                    "newQty" to quantity,
                    "note" to "Opening stock",
                    "actorUid" to uid,
                    "actorName" to actorName.take(120).ifEmpty { "Owner" },
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                batch.set(logRef, logPayload)
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "categoryId" to categoryId,
                    "categoryKey" to categoryKey,
                    "unit" to cleanUnit,
                    "sellingPricePaisa" to sellingPricePaisa.coerceAtLeast(0L),
                    "quantity" to quantity.coerceAtLeast(0.0),
                    "lowStockLimit" to lowStockLimit.coerceAtLeast(0.0),
                    "extraAttributes" to cleanAttrs,
                    "lowStock" to lowStock,
                    "outOfStock" to outOfStock,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                subCategory?.trim()?.takeIf { it.isNotEmpty() }?.let { updatePayload["subCategory"] = it.take(100) }
                skuOrBarcode?.trim()?.takeIf { it.isNotEmpty() }?.let { updatePayload["skuOrBarcode"] = it.take(120) }
                supplierName?.trim()?.takeIf { it.isNotEmpty() }?.let { updatePayload["supplierName"] = it.take(120) }
                if (photoUri != null) {
                    updatePayload["photoUri"] = photoUri.trim().take(500)
                }
                batch.update(productRef, updatePayload)

                val costUpdate = mapOf(
                    "purchasePricePaisa" to purchasePricePaisa.coerceAtLeast(0L),
                    "weightedAvgCostPaisa" to purchasePricePaisa.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                batch.update(costRef, costUpdate)

                val delta = quantity - existingProduct.quantity
                val logPayload = mapOf(
                    "ownerId" to uid,
                    "shopId" to shopId,
                    "productId" to productId,
                    "productName" to cleanName,
                    "changeType" to "edit",
                    "deltaQty" to delta,
                    "previousQty" to existingProduct.quantity,
                    "newQty" to quantity,
                    "note" to "Product edited",
                    "actorUid" to uid,
                    "actorName" to actorName.take(120).ifEmpty { "Owner" },
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                batch.set(logRef, logPayload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, productRef.path)
            Result.failure(e)
        }
    }

    suspend fun adjustStockAtomic(
        shopId: String,
        product: Product,
        changeType: String,
        newQty: Double,
        note: String?,
        actorName: String,
    ): Result<Unit> {
        val safeNewQty = newQty.coerceIn(0.0, 10_000_000.0)
        val delta = safeNewQty - product.quantity
        val (lowStock, outOfStock) = computeStockFlags(safeNewQty, product.lowStockLimit)
        val productRef = db.collection("shops").document(shopId).collection("products").document(product.id)
        val logRef = db.collection("shops").document(shopId).collection("stock_logs").document()
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.update(
                productRef,
                mapOf(
                    "quantity" to safeNewQty,
                    "lowStock" to lowStock,
                    "outOfStock" to outOfStock,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            val logPayload = mapOf(
                "ownerId" to uid,
                "shopId" to shopId,
                "productId" to product.id,
                "productName" to product.name.take(160),
                "changeType" to changeType,
                "deltaQty" to delta,
                "previousQty" to product.quantity,
                "newQty" to safeNewQty,
                "note" to note?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                "actorUid" to uid,
                "actorName" to actorName.take(120).ifEmpty { "Owner" },
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            batch.set(logRef, logPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, productRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteProductAtomic(shopId: String, productId: String): Result<Unit> {
        val productRef = db.collection("shops").document(shopId).collection("products").document(productId)
        val costRef = db.collection("shops").document(shopId).collection("product_costs").document(productId)
        return try {
            requireUserId()
            val batch = db.batch()
            batch.delete(productRef)
            batch.delete(costRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, productRef.path)
            Result.failure(e)
        }
    }

    // --- Salesman Members (Never signs owner out) ---
    fun observeMembers(shopId: String, ownerId: String): Flow<List<ShopMember>> = flow {
        val path = "shops/$shopId/members"
        emitAll(
            db.collection("shops").document(shopId).collection("members")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(ownerId, path, OperationType.LIST)
        )
    }

    suspend fun addSalesmanMember(
        shopId: String,
        username: String,
        displayName: String,
        email: String?,
        notes: String?,
    ): Result<Unit> {
        val cleanUser = username.trim().take(60)
        val cleanName = displayName.trim().take(120)
        if (cleanUser.length < 2 || cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Valid username and name required"))
        }
        val ref = db.collection("shops").document(shopId).collection("members").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "ownerId" to uid,
                "shopId" to shopId,
                "username" to cleanUser,
                "displayName" to cleanName,
                "email" to email?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                "role" to "salesman",
                "active" to true,
                "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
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

    suspend fun toggleMemberActive(shopId: String, memberId: String, active: Boolean): Result<Unit> {
        val path = "shops/$shopId/members/$memberId"
        return try {
            requireUserId()
            db.collection("shops").document(shopId).collection("members").document(memberId)
                .update(
                    mapOf(
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMember(shopId: String, memberId: String): Result<Unit> {
        val path = "shops/$shopId/members/$memberId"
        return try {
            requireUserId()
            db.collection("shops").document(shopId).collection("members").document(memberId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
