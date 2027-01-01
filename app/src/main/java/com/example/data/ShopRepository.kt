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
        marketRole: String? = null,
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val shopId = shopIdForOwner(uid)
        val cleanName = shopName.trim().take(120)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Shop name required"))
        val cleanRole = marketRole?.takeIf { it == "seller" || it == "buyer" }
        val shopRef = db.collection("shops").document(shopId)
        val userRef = db.collection("users").document(uid)
        return try {
            val trialEnd = Timestamp(Date(System.currentTimeMillis() + 14L * 86_400_000L))
            // Commit shop first so subsequent subcollection rules can verify isShopOwner(shopId)
            val currentUser = auth.currentUser
            val shopPayload = mapOf(
                "ownerId" to uid,
                "shopName" to cleanName,
                "businessCategoryId" to template.key,
                "businessCategoryName" to template.name(lang).take(120),
                "ownerEmail" to currentUser?.email?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                "ownerName" to currentUser?.displayName?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                "marketRole" to cleanRole,
                "staffUids" to emptyList<String>(),
                "trialEndsAt" to trialEnd,
                "subscriptionStatus" to "trial",
                "language" to lang.code,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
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

    suspend fun updateMarketRole(shopId: String, marketRole: String): Result<Unit> {
        val clean = if (marketRole == "seller" || marketRole == "buyer") marketRole else {
            return Result.failure(IllegalArgumentException("Invalid market role"))
        }
        return try {
            requireUserId()
            db.collection("shops").document(shopId).update(
                mapOf(
                    "marketRole" to clean,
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

    suspend fun updateShopProfile(
        shopId: String,
        shopName: String,
        shopPhone: String?,
        shopAddress: String?,
        shopPhotoUri: String?,
    ): Result<Unit> {
        val cleanName = shopName.trim().take(120)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Shop name required"))
        val cleanPhone = shopPhone?.trim()?.takeIf { it.isNotEmpty() }?.take(30)
        val cleanAddress = shopAddress?.trim()?.takeIf { it.isNotEmpty() }?.take(300)
        val cleanPhoto = shopPhotoUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500)
        return try {
            requireUserId()
            val payload = hashMapOf<String, Any?>(
                "shopName" to cleanName,
                "shopPhone" to cleanPhone,
                "shopAddress" to cleanAddress,
                "shopPhotoUri" to cleanPhoto,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("shops").document(shopId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shops/$shopId")
            Result.failure(e)
        }
    }

    suspend fun syncShopOwnerMeta(shopId: String, ownerEmail: String?, ownerName: String?): Result<Unit> {
        val cleanEmail = ownerEmail?.trim()?.takeIf { it.isNotEmpty() }?.take(200)
        val cleanName = ownerName?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
        if (cleanEmail == null && cleanName == null) return Result.success(Unit)
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (cleanEmail != null) payload["ownerEmail"] = cleanEmail
            if (cleanName != null) payload["ownerName"] = cleanName
            db.collection("shops").document(shopId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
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

    // --- bKash, Nagad, Rocket, Recharge & Customer Due Ledger (Owner-Only) ---
    fun observeMfsCustomers(shopId: String, ownerId: String): Flow<List<MfsCustomer>> = flow {
        val path = "shops/$shopId/mfs_customers"
        emitAll(
            db.collection("shops").document(shopId).collection("mfs_customers")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MfsCustomer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<MfsCustomer> { it.totalDuePaisa }.thenByDescending { it.updatedAt ?: Timestamp(0, 0) })
                }
                .logFirestoreErrors(ownerId, path, OperationType.LIST)
        )
    }

    fun observeMfsEntries(shopId: String, ownerId: String): Flow<List<MfsEntry>> = flow {
        val path = "shops/$shopId/mfs_entries"
        emitAll(
            db.collection("shops").document(shopId).collection("mfs_entries")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MfsEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .take(300)
                }
                .logFirestoreErrors(ownerId, path, OperationType.LIST)
        )
    }

    suspend fun addMfsEntryAtomic(
        shopId: String,
        existingCustomers: List<MfsCustomer>,
        customerName: String,
        customerPhone: String?,
        service: String,
        entryType: String,
        amountPaisa: Long,
        commissionPaisa: Long,
        paidPaisa: Long,
        duePaisa: Long,
        trxId: String?,
        note: String?,
        actorName: String,
    ): Result<Unit> {
        val cleanName = customerName.trim().take(120)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Customer name required"))
        val cleanPhone = customerPhone?.trim()?.takeIf { it.isNotEmpty() }?.take(30)
        val phoneDigits = cleanPhone?.let { normalizePhoneDigits(it) }.orEmpty()
        val safeAmount = amountPaisa.coerceAtLeast(0L)
        val safeComm = commissionPaisa.coerceAtLeast(0L)
        val safePaid = paidPaisa.coerceAtLeast(0L)
        val safeDue = duePaisa.coerceAtLeast(0L)

        val customersCol = db.collection("shops").document(shopId).collection("mfs_customers")
        val entriesCol = db.collection("shops").document(shopId).collection("mfs_entries")
        val entryRef = entriesCol.document()

        // Match existing customer by normalized phone digits or exact case-insensitive name
        val existingCustomer = existingCustomers.firstOrNull { cust ->
            val custDigits = cust.phone?.let { normalizePhoneDigits(it) }.orEmpty()
            (phoneDigits.length >= 6 && custDigits == phoneDigits) ||
                cust.name.trim().equals(cleanName, ignoreCase = true)
        }
        val shouldTrackCustomer = existingCustomer != null || safeDue > 0L || phoneDigits.length >= 6
        val customerId = when {
            existingCustomer != null -> existingCustomer.id
            shouldTrackCustomer && phoneDigits.length >= 6 -> "cust_$phoneDigits"
            shouldTrackCustomer -> customersCol.document().id
            else -> null
        }

        return try {
            val uid = requireUserId()
            val batch = db.batch()

            if (customerId != null) {
                val custRef = customersCol.document(customerId)
                if (existingCustomer != null) {
                    val updates = mutableMapOf<String, Any>(
                        "name" to cleanName,
                        "totalDuePaisa" to (existingCustomer.totalDuePaisa + safeDue).coerceAtLeast(0L),
                        "totalVolumePaisa" to (existingCustomer.totalVolumePaisa + safeAmount).coerceAtLeast(0L),
                        "transactionCount" to (existingCustomer.transactionCount + 1),
                        "lastTransactionAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    if (cleanPhone != null) updates["phone"] = cleanPhone
                    batch.update(custRef, updates)
                } else {
                    val custPayload = mapOf(
                        "ownerId" to uid,
                        "shopId" to shopId,
                        "name" to cleanName,
                        "phone" to cleanPhone,
                        "totalDuePaisa" to safeDue,
                        "totalVolumePaisa" to safeAmount,
                        "transactionCount" to 1,
                        "lastTransactionAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                    batch.set(custRef, custPayload)
                }
            }

            val entryPayload = mapOf(
                "ownerId" to uid,
                "shopId" to shopId,
                "customerId" to customerId,
                "customerName" to cleanName,
                "customerPhone" to cleanPhone,
                "service" to service,
                "entryType" to entryType,
                "amountPaisa" to safeAmount,
                "commissionPaisa" to safeComm,
                "paidPaisa" to safePaid,
                "duePaisa" to safeDue,
                "trxId" to trxId?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                "note" to note?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                "actorUid" to uid,
                "actorName" to actorName.take(120).ifEmpty { "Owner" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            batch.set(entryRef, entryPayload)

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, entryRef.path)
            Result.failure(e)
        }
    }

    suspend fun collectMfsDueAtomic(
        shopId: String,
        customer: MfsCustomer,
        collectPaisa: Long,
        note: String?,
        actorName: String,
    ): Result<Unit> {
        val safeCollect = collectPaisa.coerceAtLeast(1L)
        val newDue = (customer.totalDuePaisa - safeCollect).coerceAtLeast(0L)
        val custRef = db.collection("shops").document(shopId).collection("mfs_customers").document(customer.id)
        val entryRef = db.collection("shops").document(shopId).collection("mfs_entries").document()
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.update(
                custRef,
                mapOf(
                    "totalDuePaisa" to newDue,
                    "transactionCount" to (customer.transactionCount + 1),
                    "lastTransactionAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            val entryPayload = mapOf(
                "ownerId" to uid,
                "shopId" to shopId,
                "customerId" to customer.id,
                "customerName" to customer.name.take(120),
                "customerPhone" to customer.phone?.take(30),
                "service" to "collection",
                "entryType" to "due_payment",
                "amountPaisa" to safeCollect,
                "commissionPaisa" to 0L,
                "paidPaisa" to safeCollect,
                "duePaisa" to 0L,
                "note" to note?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                "actorUid" to uid,
                "actorName" to actorName.take(120).ifEmpty { "Owner" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            batch.set(entryRef, entryPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, entryRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteMfsEntryAtomic(
        shopId: String,
        entry: MfsEntry,
        linkedCustomer: MfsCustomer?,
    ): Result<Unit> {
        val entryRef = db.collection("shops").document(shopId).collection("mfs_entries").document(entry.id)
        return try {
            requireUserId()
            val batch = db.batch()
            batch.delete(entryRef)
            if (linkedCustomer != null) {
                val custRef = db.collection("shops").document(shopId).collection("mfs_customers").document(linkedCustomer.id)
                val updatedDue = if (entry.entryType == "due_payment") {
                    linkedCustomer.totalDuePaisa + entry.amountPaisa
                } else {
                    (linkedCustomer.totalDuePaisa - entry.duePaisa).coerceAtLeast(0L)
                }
                val updatedVol = if (entry.entryType == "due_payment") {
                    linkedCustomer.totalVolumePaisa
                } else {
                    (linkedCustomer.totalVolumePaisa - entry.amountPaisa).coerceAtLeast(0L)
                }
                val updatedCount = (linkedCustomer.transactionCount - 1).coerceAtLeast(0)
                batch.update(
                    custRef,
                    mapOf(
                        "totalDuePaisa" to updatedDue,
                        "totalVolumePaisa" to updatedVol,
                        "transactionCount" to updatedCount,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, entryRef.path)
            Result.failure(e)
        }
    }

    suspend fun addCustomerWithOpeningDueAtomic(
        shopId: String,
        existingCustomers: List<MfsCustomer>,
        name: String,
        phone: String?,
        previousDuePaisa: Long,
        note: String?,
        actorName: String,
    ): Result<Unit> {
        val cleanName = name.trim().take(120)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Customer name required"))
        val cleanPhone = phone?.trim()?.takeIf { it.isNotEmpty() }?.take(30)
        val phoneDigits = cleanPhone?.let { normalizePhoneDigits(it) }.orEmpty()
        val safePrevDue = previousDuePaisa.coerceAtLeast(0L)

        val customersCol = db.collection("shops").document(shopId).collection("mfs_customers")
        val entriesCol = db.collection("shops").document(shopId).collection("mfs_entries")

        val existing = existingCustomers.firstOrNull { cust ->
            val custDigits = cust.phone?.let { normalizePhoneDigits(it) }.orEmpty()
            (phoneDigits.length >= 6 && custDigits == phoneDigits) ||
                cust.name.trim().equals(cleanName, ignoreCase = true)
        }
        val customerId = when {
            existing != null -> existing.id
            phoneDigits.length >= 6 -> "cust_$phoneDigits"
            else -> customersCol.document().id
        }
        val custRef = customersCol.document(customerId)
        val entryRef = entriesCol.document()

        return try {
            val uid = requireUserId()
            val batch = db.batch()
            if (existing != null) {
                val updates = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "totalDuePaisa" to (existing.totalDuePaisa + safePrevDue).coerceAtLeast(0L),
                    "transactionCount" to (existing.transactionCount + if (safePrevDue > 0L) 1 else 0),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (cleanPhone != null) updates["phone"] = cleanPhone
                if (!note.isNullOrBlank()) updates["notes"] = note.trim().take(300)
                if (safePrevDue > 0L) updates["lastTransactionAt"] = FieldValue.serverTimestamp()
                batch.update(custRef, updates)
            } else {
                val payload = mapOf(
                    "ownerId" to uid,
                    "shopId" to shopId,
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "totalDuePaisa" to safePrevDue,
                    "totalVolumePaisa" to 0L,
                    "transactionCount" to if (safePrevDue > 0L) 1 else 0,
                    "lastTransactionAt" to if (safePrevDue > 0L) FieldValue.serverTimestamp() else null,
                    "notes" to note?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                batch.set(custRef, payload)
            }

            if (safePrevDue > 0L) {
                val entryPayload = mapOf(
                    "ownerId" to uid,
                    "shopId" to shopId,
                    "customerId" to customerId,
                    "customerName" to cleanName,
                    "customerPhone" to cleanPhone,
                    "service" to "opening",
                    "entryType" to "opening_due",
                    "amountPaisa" to safePrevDue,
                    "commissionPaisa" to 0L,
                    "paidPaisa" to 0L,
                    "duePaisa" to safePrevDue,
                    "note" to (note?.trim()?.takeIf { it.isNotEmpty() }?.take(300) ?: "পূর্বের বাকি"),
                    "actorUid" to uid,
                    "actorName" to actorName.take(120).ifEmpty { "Owner" },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                batch.set(entryRef, entryPayload)
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, custRef.path)
            Result.failure(e)
        }
    }

    // --- Income & Expense Ledger (Owner-Only) ---
    fun observeLedgerEntries(shopId: String, ownerId: String): Flow<List<LedgerEntry>> = flow {
        val path = "shops/$shopId/ledger_entries"
        emitAll(
            db.collection("shops").document(shopId).collection("ledger_entries")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LedgerEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .take(300)
                }
                .logFirestoreErrors(ownerId, path, OperationType.LIST)
        )
    }

    suspend fun addLedgerEntry(
        shopId: String,
        type: String,
        head: String,
        amountPaisa: Long,
        note: String?,
        actorName: String,
    ): Result<Unit> {
        val cleanHead = head.trim().take(100)
        if (cleanHead.isEmpty() || amountPaisa <= 0L) {
            return Result.failure(IllegalArgumentException("Valid head and positive amount required"))
        }
        val ref = db.collection("shops").document(shopId).collection("ledger_entries").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "ownerId" to uid,
                "shopId" to shopId,
                "type" to if (type == "income") "income" else "expense",
                "head" to cleanHead,
                "amountPaisa" to amountPaisa,
                "note" to note?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                "actorUid" to uid,
                "actorName" to actorName.take(120).ifEmpty { "Owner" },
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

    suspend fun deleteLedgerEntry(shopId: String, entryId: String): Result<Unit> {
        val ref = db.collection("shops").document(shopId).collection("ledger_entries").document(entryId)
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

    // --- Custom Ledger Folders (e.g., পারিবারিক খরচ — isolated from shop profit/loss) ---
    fun observeCustomFolders(shopId: String, ownerId: String): Flow<List<CustomFolder>> = flow {
        val path = "shops/$shopId/custom_folders"
        emitAll(
            db.collection("shops").document(shopId).collection("custom_folders")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CustomFolder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(ownerId, path, OperationType.LIST)
        )
    }

    fun observeCustomFolderEntries(shopId: String, ownerId: String): Flow<List<CustomFolderEntry>> = flow {
        val path = "shops/$shopId/custom_folder_entries"
        emitAll(
            db.collection("shops").document(shopId).collection("custom_folder_entries")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CustomFolderEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .take(500)
                }
                .logFirestoreErrors(ownerId, path, OperationType.LIST)
        )
    }

    suspend fun createCustomFolder(
        shopId: String,
        name: String,
        description: String?,
        iconKey: String,
    ): Result<String> {
        val cleanName = name.trim().take(100)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Folder name required"))
        val safeIcon = if (iconKey in CUSTOM_FOLDER_ICONS) iconKey else "wallet"
        val ref = db.collection("shops").document(shopId).collection("custom_folders").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "ownerId" to uid,
                "shopId" to shopId,
                "name" to cleanName,
                "description" to description?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                "iconKey" to safeIcon,
                "totalIncomePaisa" to 0L,
                "totalExpensePaisa" to 0L,
                "entryCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomFolder(
        shopId: String,
        folderId: String,
        folderEntries: List<CustomFolderEntry>,
    ): Result<Unit> {
        val shopRef = db.collection("shops").document(shopId)
        val folderRef = shopRef.collection("custom_folders").document(folderId)
        return try {
            requireUserId()
            val batch = db.batch()
            folderEntries.take(400).forEach { entry ->
                batch.delete(shopRef.collection("custom_folder_entries").document(entry.id))
            }
            batch.delete(folderRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, folderRef.path)
            Result.failure(e)
        }
    }

    suspend fun addCustomFolderEntryAtomic(
        shopId: String,
        folder: CustomFolder,
        type: String,
        head: String,
        amountPaisa: Long,
        note: String?,
        actorName: String,
    ): Result<Unit> {
        val cleanHead = head.trim().take(100)
        if (cleanHead.isEmpty() || amountPaisa <= 0L) {
            return Result.failure(IllegalArgumentException("Valid head and positive amount required"))
        }
        val cleanType = if (type == "income") "income" else "expense"
        val shopRef = db.collection("shops").document(shopId)
        val folderRef = shopRef.collection("custom_folders").document(folder.id)
        val entryRef = shopRef.collection("custom_folder_entries").document()
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val entryPayload = mapOf(
                "ownerId" to uid,
                "shopId" to shopId,
                "folderId" to folder.id,
                "type" to cleanType,
                "head" to cleanHead,
                "amountPaisa" to amountPaisa,
                "note" to note?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                "actorUid" to uid,
                "actorName" to actorName.take(120).ifEmpty { "Owner" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            batch.set(entryRef, entryPayload)
            val newIncome = if (cleanType == "income") folder.totalIncomePaisa + amountPaisa else folder.totalIncomePaisa
            val newExpense = if (cleanType == "expense") folder.totalExpensePaisa + amountPaisa else folder.totalExpensePaisa
            batch.update(
                folderRef,
                mapOf(
                    "totalIncomePaisa" to newIncome.coerceAtLeast(0L),
                    "totalExpensePaisa" to newExpense.coerceAtLeast(0L),
                    "entryCount" to (folder.entryCount + 1).coerceAtLeast(0),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, entryRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomFolderEntryAtomic(
        shopId: String,
        folder: CustomFolder,
        entry: CustomFolderEntry,
    ): Result<Unit> {
        val shopRef = db.collection("shops").document(shopId)
        val folderRef = shopRef.collection("custom_folders").document(folder.id)
        val entryRef = shopRef.collection("custom_folder_entries").document(entry.id)
        return try {
            requireUserId()
            val batch = db.batch()
            batch.delete(entryRef)
            val newIncome = if (entry.type == "income") (folder.totalIncomePaisa - entry.amountPaisa).coerceAtLeast(0L) else folder.totalIncomePaisa
            val newExpense = if (entry.type == "expense") (folder.totalExpensePaisa - entry.amountPaisa).coerceAtLeast(0L) else folder.totalExpensePaisa
            batch.update(
                folderRef,
                mapOf(
                    "totalIncomePaisa" to newIncome,
                    "totalExpensePaisa" to newExpense,
                    "entryCount" to (folder.entryCount - 1).coerceAtLeast(0),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, entryRef.path)
            Result.failure(e)
        }
    }

    // --- Sales Memos / Receipts (Owner-Only) ---
    fun observeMemos(shopId: String, ownerId: String): Flow<List<SalesMemo>> = flow {
        val path = "shops/$shopId/memos"
        emitAll(
            db.collection("shops").document(shopId).collection("memos")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SalesMemo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .take(300)
                }
                .logFirestoreErrors(ownerId, path, OperationType.LIST)
        )
    }

    suspend fun createMemoAtomic(
        shopId: String,
        existingProducts: List<ProductWithCost>,
        existingCustomers: List<MfsCustomer>,
        customerName: String,
        customerPhone: String?,
        items: List<MemoItem>,
        discountPaisa: Long,
        paidPaisa: Long,
        note: String?,
        actorName: String,
    ): Result<SalesMemo> {
        val cleanName = customerName.trim().take(120)
        if (cleanName.isEmpty() || items.isEmpty()) {
            return Result.failure(IllegalArgumentException("Customer name and at least one item required"))
        }
        val cleanPhone = customerPhone?.trim()?.takeIf { it.isNotEmpty() }?.take(30)
        val phoneDigits = cleanPhone?.let { normalizePhoneDigits(it) }.orEmpty()

        val subtotal = items.sumOf { it.lineTotalPaisa.coerceAtLeast(0L) }
        val safeDiscount = discountPaisa.coerceIn(0L, subtotal)
        val total = (subtotal - safeDiscount).coerceAtLeast(0L)
        val safePaid = paidPaisa.coerceIn(0L, total)
        val due = (total - safePaid).coerceAtLeast(0L)
        val totalCost = items.sumOf { (it.costPricePaisa * it.quantity).toLong().coerceAtLeast(0L) }
        val memoNumber = generateMemoNumber()

        val shopRef = db.collection("shops").document(shopId)
        val memoRef = shopRef.collection("memos").document()
        val customersCol = shopRef.collection("mfs_customers")
        val entriesCol = shopRef.collection("mfs_entries")

        val existingCust = existingCustomers.firstOrNull { cust ->
            val custDigits = cust.phone?.let { normalizePhoneDigits(it) }.orEmpty()
            (phoneDigits.length >= 6 && custDigits == phoneDigits) ||
                cust.name.trim().equals(cleanName, ignoreCase = true)
        }
        val previousDue = existingCust?.totalDuePaisa ?: 0L
        val shouldTrackCustomer = existingCust != null || due > 0L || phoneDigits.length >= 6
        val customerId = when {
            existingCust != null -> existingCust.id
            shouldTrackCustomer && phoneDigits.length >= 6 -> "cust_$phoneDigits"
            shouldTrackCustomer -> customersCol.document().id
            else -> null
        }

        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val productMap = existingProducts.associateBy { it.product.id }

            // Decrement inventory stock for linked products and write immutable sale logs
            val aggregatedByProduct = items
                .filter { it.productId.isNotBlank() }
                .groupBy { it.productId }
                .mapValues { entry -> entry.value.sumOf { it.quantity } }

            for ((prodId, soldQty) in aggregatedByProduct) {
                val pwc = productMap[prodId] ?: continue
                val p = pwc.product
                val newQty = (p.quantity - soldQty).coerceAtLeast(0.0)
                val (lowStock, outOfStock) = computeStockFlags(newQty, p.lowStockLimit)
                batch.update(
                    shopRef.collection("products").document(prodId),
                    mapOf(
                        "quantity" to newQty,
                        "lowStock" to lowStock,
                        "outOfStock" to outOfStock,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                val logRef = shopRef.collection("stock_logs").document()
                batch.set(
                    logRef,
                    mapOf(
                        "ownerId" to uid,
                        "shopId" to shopId,
                        "productId" to prodId,
                        "productName" to p.name.take(160),
                        "changeType" to "sale",
                        "deltaQty" to -(p.quantity - newQty),
                        "previousQty" to p.quantity,
                        "newQty" to newQty,
                        "note" to "মেমো #$memoNumber • $cleanName".take(300),
                        "actorUid" to uid,
                        "actorName" to actorName.take(120).ifEmpty { "Owner" },
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            // Update or create customer due ledger record
            if (customerId != null) {
                val custRef = customersCol.document(customerId)
                if (existingCust != null) {
                    val updates = mutableMapOf<String, Any>(
                        "name" to cleanName,
                        "totalDuePaisa" to (existingCust.totalDuePaisa + due).coerceAtLeast(0L),
                        "totalVolumePaisa" to (existingCust.totalVolumePaisa + total).coerceAtLeast(0L),
                        "transactionCount" to (existingCust.transactionCount + 1),
                        "lastTransactionAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    if (cleanPhone != null) updates["phone"] = cleanPhone
                    batch.update(custRef, updates)
                } else {
                    batch.set(
                        custRef,
                        mapOf(
                            "ownerId" to uid,
                            "shopId" to shopId,
                            "name" to cleanName,
                            "phone" to cleanPhone,
                            "totalDuePaisa" to due,
                            "totalVolumePaisa" to total,
                            "transactionCount" to 1,
                            "lastTransactionAt" to FieldValue.serverTimestamp(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ).filterValues { it != null }
                    )
                }

                // Append memo ledger entry to customer's chronological ledger
                batch.set(
                    entriesCol.document(),
                    mapOf(
                        "ownerId" to uid,
                        "shopId" to shopId,
                        "customerId" to customerId,
                        "customerName" to cleanName,
                        "customerPhone" to cleanPhone,
                        "service" to "memo",
                        "entryType" to "memo_sale",
                        "amountPaisa" to total,
                        "commissionPaisa" to 0L,
                        "paidPaisa" to safePaid,
                        "duePaisa" to due,
                        "trxId" to memoNumber,
                        "note" to (note?.trim()?.takeIf { it.isNotEmpty() }?.take(300) ?: "মেমো #$memoNumber"),
                        "actorUid" to uid,
                        "actorName" to actorName.take(120).ifEmpty { "Owner" },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                )
            }

            val itemsPayload = items.take(100).map { item ->
                mapOf(
                    "productId" to item.productId,
                    "name" to item.name.take(160),
                    "unit" to item.unit.take(40),
                    "quantity" to item.quantity.coerceAtLeast(0.01),
                    "unitPricePaisa" to item.unitPricePaisa.coerceAtLeast(0L),
                    "costPricePaisa" to item.costPricePaisa.coerceAtLeast(0L),
                    "lineTotalPaisa" to item.lineTotalPaisa.coerceAtLeast(0L),
                )
            }

            val memoPayload = mapOf(
                "ownerId" to uid,
                "shopId" to shopId,
                "memoNumber" to memoNumber,
                "customerId" to customerId,
                "customerName" to cleanName,
                "customerPhone" to cleanPhone,
                "items" to itemsPayload,
                "subtotalPaisa" to subtotal,
                "discountPaisa" to safeDiscount,
                "totalPaisa" to total,
                "previousDuePaisa" to previousDue,
                "paidPaisa" to safePaid,
                "duePaisa" to due,
                "totalCostPaisa" to totalCost,
                "note" to note?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                "actorUid" to uid,
                "actorName" to actorName.take(120).ifEmpty { "Owner" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            batch.set(memoRef, memoPayload)
            batch.commit().await()

            Result.success(
                SalesMemo(
                    id = memoRef.id,
                    ownerId = uid,
                    shopId = shopId,
                    memoNumber = memoNumber,
                    customerId = customerId,
                    customerName = cleanName,
                    customerPhone = cleanPhone,
                    items = items,
                    subtotalPaisa = subtotal,
                    discountPaisa = safeDiscount,
                    totalPaisa = total,
                    previousDuePaisa = previousDue,
                    paidPaisa = safePaid,
                    duePaisa = due,
                    totalCostPaisa = totalCost,
                    note = note?.trim()?.takeIf { it.isNotEmpty() },
                    actorUid = uid,
                    actorName = actorName,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now(),
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, memoRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemoAtomic(
        shopId: String,
        memo: SalesMemo,
        existingProducts: List<ProductWithCost>,
        existingCustomers: List<MfsCustomer>,
        existingEntries: List<MfsEntry>,
        actorName: String,
    ): Result<Unit> {
        val shopRef = db.collection("shops").document(shopId)
        val memoRef = shopRef.collection("memos").document(memo.id)
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.delete(memoRef)

            // Restore inventory stock
            val productMap = existingProducts.associateBy { it.product.id }
            val qtyByProd = memo.items
                .filter { it.productId.isNotBlank() }
                .groupBy { it.productId }
                .mapValues { e -> e.value.sumOf { it.quantity } }

            for ((prodId, restoreQty) in qtyByProd) {
                val p = productMap[prodId]?.product ?: continue
                val newQty = (p.quantity + restoreQty).coerceAtMost(10_000_000.0)
                val (lowStock, outOfStock) = computeStockFlags(newQty, p.lowStockLimit)
                batch.update(
                    shopRef.collection("products").document(prodId),
                    mapOf(
                        "quantity" to newQty,
                        "lowStock" to lowStock,
                        "outOfStock" to outOfStock,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    shopRef.collection("stock_logs").document(),
                    mapOf(
                        "ownerId" to uid,
                        "shopId" to shopId,
                        "productId" to prodId,
                        "productName" to p.name.take(160),
                        "changeType" to "sale_cancel",
                        "deltaQty" to restoreQty,
                        "previousQty" to p.quantity,
                        "newQty" to newQty,
                        "note" to "বাতিল মেমো #${memo.memoNumber}".take(300),
                        "actorUid" to uid,
                        "actorName" to actorName.take(120).ifEmpty { "Owner" },
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            // Reverse customer due and remove matching memo ledger entry
            val linkedCust = memo.customerId?.let { id -> existingCustomers.firstOrNull { it.id == id } }
            if (linkedCust != null) {
                batch.update(
                    shopRef.collection("mfs_customers").document(linkedCust.id),
                    mapOf(
                        "totalDuePaisa" to (linkedCust.totalDuePaisa - memo.duePaisa).coerceAtLeast(0L),
                        "totalVolumePaisa" to (linkedCust.totalVolumePaisa - memo.totalPaisa).coerceAtLeast(0L),
                        "transactionCount" to (linkedCust.transactionCount - 1).coerceAtLeast(0),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            val matchingEntry = existingEntries.firstOrNull {
                it.entryType == "memo_sale" && it.trxId == memo.memoNumber
            }
            if (matchingEntry != null) {
                batch.delete(shopRef.collection("mfs_entries").document(matchingEntry.id))
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, memoRef.path)
            Result.failure(e)
        }
    }

    // --- Purchases (Owner-Only, updates stock & weighted average cost) ---
    fun observePurchases(shopId: String, ownerId: String): Flow<List<PurchaseEntry>> = flow {
        val path = "shops/$shopId/purchases"
        emitAll(
            db.collection("shops").document(shopId).collection("purchases")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PurchaseEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .take(300)
                }
                .logFirestoreErrors(ownerId, path, OperationType.LIST)
        )
    }

    suspend fun addPurchaseAtomic(
        shopId: String,
        productWithCost: ProductWithCost,
        quantity: Double,
        unitCostPaisa: Long,
        supplierName: String?,
        paidPaisa: Long,
        note: String?,
        actorName: String,
    ): Result<Unit> {
        val p = productWithCost.product
        if (quantity <= 0.0) return Result.failure(IllegalArgumentException("Positive quantity required"))
        val safeUnitCost = unitCostPaisa.coerceAtLeast(0L)
        val totalCost = (quantity * safeUnitCost).toLong().coerceAtLeast(0L)
        val safePaid = paidPaisa.coerceIn(0L, totalCost)
        val due = (totalCost - safePaid).coerceAtLeast(0L)

        val oldQty = p.quantity.coerceAtLeast(0.0)
        val newQty = (oldQty + quantity).coerceAtMost(10_000_000.0)
        val oldAvgCost = productWithCost.cost?.weightedAvgCostPaisa ?: productWithCost.cost?.purchasePricePaisa ?: safeUnitCost
        val newAvgCost = if (newQty > 0.0) {
            (((oldQty * oldAvgCost) + (quantity * safeUnitCost)) / newQty).toLong().coerceAtLeast(0L)
        } else {
            safeUnitCost
        }
        val (lowStock, outOfStock) = computeStockFlags(newQty, p.lowStockLimit)

        val shopRef = db.collection("shops").document(shopId)
        val purchaseRef = shopRef.collection("purchases").document()
        return try {
            val uid = requireUserId()
            val batch = db.batch()

            batch.set(
                purchaseRef,
                mapOf(
                    "ownerId" to uid,
                    "shopId" to shopId,
                    "productId" to p.id,
                    "productName" to p.name.take(160),
                    "supplierName" to supplierName?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                    "unit" to p.unit.take(40),
                    "quantity" to quantity,
                    "unitCostPaisa" to safeUnitCost,
                    "totalCostPaisa" to totalCost,
                    "paidPaisa" to safePaid,
                    "duePaisa" to due,
                    "note" to note?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                    "actorUid" to uid,
                    "actorName" to actorName.take(120).ifEmpty { "Owner" },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
            )

            batch.update(
                shopRef.collection("products").document(p.id),
                mapOf(
                    "quantity" to newQty,
                    "lowStock" to lowStock,
                    "outOfStock" to outOfStock,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            if (productWithCost.cost != null) {
                batch.update(
                    shopRef.collection("product_costs").document(p.id),
                    mapOf(
                        "purchasePricePaisa" to safeUnitCost,
                        "weightedAvgCostPaisa" to newAvgCost,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                batch.set(
                    shopRef.collection("product_costs").document(p.id),
                    mapOf(
                        "ownerId" to uid,
                        "shopId" to shopId,
                        "productId" to p.id,
                        "purchasePricePaisa" to safeUnitCost,
                        "weightedAvgCostPaisa" to newAvgCost,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            batch.set(
                shopRef.collection("stock_logs").document(),
                mapOf(
                    "ownerId" to uid,
                    "shopId" to shopId,
                    "productId" to p.id,
                    "productName" to p.name.take(160),
                    "changeType" to "purchase",
                    "deltaQty" to quantity,
                    "previousQty" to oldQty,
                    "newQty" to newQty,
                    "note" to (note?.trim()?.takeIf { it.isNotEmpty() }?.take(300) ?: supplierName ?: "ক্রয় এন্ট্রি"),
                    "actorUid" to uid,
                    "actorName" to actorName.take(120).ifEmpty { "Owner" },
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, purchaseRef.path)
            Result.failure(e)
        }
    }

    suspend fun deletePurchaseAtomic(
        shopId: String,
        purchase: PurchaseEntry,
        product: Product?,
        actorName: String,
    ): Result<Unit> {
        val shopRef = db.collection("shops").document(shopId)
        val purchaseRef = shopRef.collection("purchases").document(purchase.id)
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.delete(purchaseRef)
            if (product != null) {
                val newQty = (product.quantity - purchase.quantity).coerceAtLeast(0.0)
                val (lowStock, outOfStock) = computeStockFlags(newQty, product.lowStockLimit)
                batch.update(
                    shopRef.collection("products").document(product.id),
                    mapOf(
                        "quantity" to newQty,
                        "lowStock" to lowStock,
                        "outOfStock" to outOfStock,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    shopRef.collection("stock_logs").document(),
                    mapOf(
                        "ownerId" to uid,
                        "shopId" to shopId,
                        "productId" to product.id,
                        "productName" to product.name.take(160),
                        "changeType" to "purchase_cancel",
                        "deltaQty" to -(product.quantity - newQty),
                        "previousQty" to product.quantity,
                        "newQty" to newQty,
                        "note" to "বাতিল ক্রয়: ${purchase.productName}".take(300),
                        "actorUid" to uid,
                        "actorName" to actorName.take(120).ifEmpty { "Owner" },
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, purchaseRef.path)
            Result.failure(e)
        }
    }
}

