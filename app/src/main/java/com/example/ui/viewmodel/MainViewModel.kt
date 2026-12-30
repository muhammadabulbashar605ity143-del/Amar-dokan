package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLang
import com.example.data.BusinessCategoryTemplate
import com.example.data.BusinessUnit
import com.example.data.Product
import com.example.data.ProductCost
import com.example.data.ProductWithCost
import com.example.data.Shop
import com.example.data.ShopCategory
import com.example.data.ShopMember
import com.example.data.ShopRepository
import com.example.data.StockFilter
import com.example.data.StockLog
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

data class InventoryMetrics(
    val totalItems: Int = 0,
    val wellStockedCount: Int = 0,
    val lowStockCount: Int = 0,
    val outOfStockCount: Int = 0,
    val totalCostValuePaisa: Long = 0L,
    val totalRetailValuePaisa: Long = 0L,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: ShopRepository,
    private val currentUserId: String,
    private val currentUser: FirebaseUser,
    initialLang: AppLang,
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId.asStateFlow()

    private val _stockFilter = MutableStateFlow(StockFilter.ALL)
    val stockFilter: StateFlow<StockFilter> = _stockFilter.asStateFlow()

    private val _previewAsSalesman = MutableStateFlow(false)
    val previewAsSalesman: StateFlow<Boolean> = _previewAsSalesman.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUser, initialLang)
        }
    }

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .unwrapFirestoreErrors("profile")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val activeShopIdFlow = userProfileState.map { state ->
        (state as? UiState.Success)?.data?.shopId?.takeIf { it.isNotBlank() }
    }

    val shopState: StateFlow<UiState<Shop?>> = activeShopIdFlow
        .flatMapLatest { shopId ->
            if (shopId == null) flowOf(UiState.Success<Shop?>(null))
            else repository.observeShop(shopId, currentUserId)
                .map<Shop?, UiState<Shop?>> { UiState.Success(it) }
                .unwrapFirestoreErrors("shop")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val categoriesState: StateFlow<UiState<List<ShopCategory>>> = activeShopIdFlow
        .flatMapLatest { shopId ->
            if (shopId == null) flowOf(UiState.Success(emptyList()))
            else repository.observeCategories(shopId, currentUserId)
                .map<List<ShopCategory>, UiState<List<ShopCategory>>> { UiState.Success(it) }
                .unwrapFirestoreErrors("categories")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val businessesState: StateFlow<UiState<List<BusinessUnit>>> = activeShopIdFlow
        .flatMapLatest { shopId ->
            if (shopId == null) flowOf(UiState.Success(emptyList()))
            else repository.observeBusinesses(shopId, currentUserId)
                .map<List<BusinessUnit>, UiState<List<BusinessUnit>>> { UiState.Success(it) }
                .unwrapFirestoreErrors("businesses")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val membersState: StateFlow<UiState<List<ShopMember>>> = activeShopIdFlow
        .flatMapLatest { shopId ->
            if (shopId == null) flowOf(UiState.Success(emptyList()))
            else repository.observeMembers(shopId, currentUserId)
                .map<List<ShopMember>, UiState<List<ShopMember>>> { UiState.Success(it) }
                .unwrapFirestoreErrors("members")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val rawProductsFlow = activeShopIdFlow
        .flatMapLatest { shopId ->
            if (shopId == null) flowOf(UiState.Success(emptyList()))
            else repository.observeProducts(shopId, currentUserId)
                .map<List<Product>, UiState<List<Product>>> { UiState.Success(it) }
                .unwrapFirestoreErrors("products")
        }

    private val rawCostsFlow = activeShopIdFlow
        .flatMapLatest { shopId ->
            if (shopId == null) flowOf(UiState.Success(emptyList()))
            else repository.observeProductCosts(shopId, currentUserId)
                .map<List<ProductCost>, UiState<List<ProductCost>>> { UiState.Success(it) }
                .unwrapFirestoreErrors("product_costs")
        }

    val productsWithCostState: StateFlow<UiState<List<ProductWithCost>>> =
        combine(rawProductsFlow, rawCostsFlow) { prodState, costState ->
            when {
                prodState is UiState.Error -> prodState
                prodState is UiState.Loading -> UiState.Loading
                prodState is UiState.Success -> {
                    val costMap = (costState as? UiState.Success)?.data?.associateBy { it.productId }
                        ?: emptyMap()
                    UiState.Success(
                        prodState.data.map { product ->
                            ProductWithCost(product = product, cost = costMap[product.id])
                        }
                    )
                }
                else -> UiState.Loading
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val filteredProducts: StateFlow<List<ProductWithCost>> = combine(
        productsWithCostState,
        _searchQuery,
        _selectedCategoryId,
        _stockFilter,
    ) { state, query, categoryId, filter ->
        val items = (state as? UiState.Success)?.data ?: return@combine emptyList()
        val q = query.trim().lowercase()
        items.filter { pwc ->
            val p = pwc.product
            val matchesQuery = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                (p.skuOrBarcode?.lowercase()?.contains(q) == true) ||
                (p.supplierName?.lowercase()?.contains(q) == true) ||
                (p.subCategory?.lowercase()?.contains(q) == true)
            val matchesCat = categoryId == null || p.categoryId == categoryId
            val matchesStock = when (filter) {
                StockFilter.ALL -> true
                StockFilter.OUT -> p.outOfStock
                StockFilter.LOW -> p.lowStock
                StockFilter.WELL -> !p.outOfStock && !p.lowStock
            }
            matchesQuery && matchesCat && matchesStock
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val inventoryMetrics: StateFlow<InventoryMetrics> = productsWithCostState.map { state ->
        val items = (state as? UiState.Success)?.data ?: return@map InventoryMetrics()
        var well = 0
        var low = 0
        var out = 0
        var costTotal = 0L
        var retailTotal = 0L
        for (item in items) {
            val p = item.product
            when {
                p.outOfStock -> out++
                p.lowStock -> low++
                else -> well++
            }
            val qty = p.quantity.coerceAtLeast(0.0)
            retailTotal += (p.sellingPricePaisa * qty).roundToLong()
            val unitCost = item.cost?.weightedAvgCostPaisa ?: item.cost?.purchasePricePaisa ?: 0L
            costTotal += (unitCost * qty).roundToLong()
        }
        InventoryMetrics(
            totalItems = items.size,
            wellStockedCount = well,
            lowStockCount = low,
            outOfStockCount = out,
            totalCostValuePaisa = costTotal,
            totalRetailValuePaisa = retailTotal,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), InventoryMetrics())

    val stockLogsState: StateFlow<UiState<List<StockLog>>> = activeShopIdFlow
        .flatMapLatest { shopId ->
            if (shopId == null) flowOf(UiState.Success(emptyList()))
            else repository.observeStockLogs(shopId, currentUserId)
                .map<List<StockLog>, UiState<List<StockLog>>> { UiState.Success(it) }
                .unwrapFirestoreErrors("stock_logs")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setCategoryFilter(categoryId: String?) {
        _selectedCategoryId.value = categoryId
    }

    fun setStockFilter(filter: StockFilter) {
        _stockFilter.value = filter
    }

    fun setPreviewAsSalesman(enabled: Boolean) {
        _previewAsSalesman.value = enabled
    }

    fun syncLanguagePreference(lang: AppLang) {
        viewModelScope.launch {
            repository.updatePreferredLanguage(currentUserId, lang)
        }
    }

    fun createShop(
        shopName: String,
        template: BusinessCategoryTemplate,
        lang: AppLang,
        errorFallback: String,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createShopWithInitialCategory(shopName, template, lang)
            _isBusy.value = false
            result.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: errorFallback)
            }
        }
    }

    fun renameShop(shopId: String, newName: String, successMsg: String, errorFallback: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.renameShop(shopId, newName)
            _isBusy.value = false
            res.onSuccess { _toastMessage.tryEmit(successMsg) }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: errorFallback) }
        }
    }

    fun saveProduct(
        shopId: String,
        existing: Product?,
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
        successMsg: String,
        errorFallback: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val actorName = currentUser.displayName ?: currentUser.email ?: "Owner"
            val res = repository.saveProductAtomic(
                shopId = shopId,
                existingProduct = existing,
                name = name,
                categoryId = categoryId,
                categoryKey = categoryKey,
                subCategory = subCategory,
                skuOrBarcode = skuOrBarcode,
                unit = unit,
                sellingPricePaisa = sellingPricePaisa,
                purchasePricePaisa = purchasePricePaisa,
                quantity = quantity,
                lowStockLimit = lowStockLimit,
                supplierName = supplierName,
                photoUri = photoUri,
                extraAttributes = extraAttributes,
                actorName = actorName,
            )
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.tryEmit(successMsg)
                onDone()
            }.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: errorFallback)
            }
        }
    }

    fun adjustStock(
        shopId: String,
        product: Product,
        changeType: String,
        newQty: Double,
        note: String?,
        successMsg: String,
        errorFallback: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val actorName = currentUser.displayName ?: currentUser.email ?: "Owner"
            val res = repository.adjustStockAtomic(shopId, product, changeType, newQty, note, actorName)
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.tryEmit(successMsg)
                onDone()
            }.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: errorFallback)
            }
        }
    }

    fun deleteProduct(shopId: String, productId: String, successMsg: String, errorFallback: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteProductAtomic(shopId, productId)
            _isBusy.value = false
            res.onSuccess { _toastMessage.tryEmit(successMsg) }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: errorFallback) }
        }
    }

    fun addCategoryFromTemplate(
        shopId: String,
        template: BusinessCategoryTemplate,
        lang: AppLang,
        successMsg: String,
        errorFallback: String,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addCategoryFromTemplate(shopId, template, lang)
            _isBusy.value = false
            res.onSuccess { _toastMessage.tryEmit(successMsg) }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: errorFallback) }
        }
    }

    fun addCustomCategory(
        shopId: String,
        nameBn: String,
        nameEn: String,
        units: List<String>,
        subCategories: List<String>,
        successMsg: String,
        errorFallback: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addCustomCategory(shopId, nameBn, nameEn, units, subCategories)
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.tryEmit(successMsg)
                onDone()
            }.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: errorFallback)
            }
        }
    }

    fun deleteCategory(shopId: String, categoryId: String, successMsg: String, errorFallback: String) {
        viewModelScope.launch {
            val res = repository.deleteCategory(shopId, categoryId)
            res.onSuccess {
                if (_selectedCategoryId.value == categoryId) _selectedCategoryId.value = null
                _toastMessage.tryEmit(successMsg)
            }.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: errorFallback)
            }
        }
    }

    fun addBusinessUnit(
        shopId: String,
        name: String,
        categoryKey: String,
        successMsg: String,
        errorFallback: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.addBusinessUnit(shopId, name, categoryKey)
            res.onSuccess {
                _toastMessage.tryEmit(successMsg)
                onDone()
            }.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: errorFallback)
            }
        }
    }

    fun deleteBusinessUnit(shopId: String, businessId: String, successMsg: String, errorFallback: String) {
        viewModelScope.launch {
            val res = repository.deleteBusinessUnit(shopId, businessId)
            res.onSuccess { _toastMessage.tryEmit(successMsg) }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: errorFallback) }
        }
    }

    fun addSalesman(
        shopId: String,
        username: String,
        displayName: String,
        email: String?,
        notes: String?,
        successMsg: String,
        errorFallback: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.addSalesmanMember(shopId, username, displayName, email, notes)
            res.onSuccess {
                _toastMessage.tryEmit(successMsg)
                onDone()
            }.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: errorFallback)
            }
        }
    }

    fun toggleSalesmanActive(shopId: String, memberId: String, active: Boolean, errorFallback: String) {
        viewModelScope.launch {
            val res = repository.toggleMemberActive(shopId, memberId, active)
            res.onFailure { _toastMessage.tryEmit(it.localizedMessage ?: errorFallback) }
        }
    }

    fun deleteSalesman(shopId: String, memberId: String, successMsg: String, errorFallback: String) {
        viewModelScope.launch {
            val res = repository.deleteMember(shopId, memberId)
            res.onSuccess { _toastMessage.tryEmit(successMsg) }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: errorFallback) }
        }
    }

    private fun <T> kotlinx.coroutines.flow.Flow<UiState<T>>.unwrapFirestoreErrors(
        label: String,
    ): kotlinx.coroutines.flow.Flow<UiState<T>> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Error observing $label", root)
        emit(UiState.Error(root.message ?: "Failed to load $label"))
    }

    private companion object {
        const val TAG = "MainViewModel"
    }
}
