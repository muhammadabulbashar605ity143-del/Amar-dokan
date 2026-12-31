package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MarketplaceOrder
import com.example.data.MarketplacePost
import com.example.data.MarketplaceRepository
import com.example.data.Shop
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MarketplaceViewModel(
    private val repository: MarketplaceRepository,
    private val currentUserId: String,
    private val currentUser: FirebaseUser,
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    val activePosts: StateFlow<List<MarketplacePost>> =
        repository.observeActivePosts(currentUserId)
            .catch { err ->
                if (err is CancellationException && err.cause !is FirebaseFirestoreException) throw err
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myPosts: StateFlow<List<MarketplacePost>> =
        repository.observeMyPosts(currentUserId)
            .catch { err ->
                if (err is CancellationException && err.cause !is FirebaseFirestoreException) throw err
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sellerOrders: StateFlow<List<MarketplaceOrder>> =
        repository.observeSellerOrders(currentUserId)
            .catch { err ->
                if (err is CancellationException && err.cause !is FirebaseFirestoreException) throw err
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val buyerOrders: StateFlow<List<MarketplaceOrder>> =
        repository.observeBuyerOrders(currentUserId)
            .catch { err ->
                if (err is CancellationException && err.cause !is FirebaseFirestoreException) throw err
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun savePost(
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
        successMsg: String,
        errorFallback: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.savePost(
                existing = existing,
                shop = shop,
                title = title,
                description = description,
                categoryTag = categoryTag,
                condition = condition,
                brand = brand,
                pricePaisa = pricePaisa,
                stockQty = stockQty,
                sellerPhone = sellerPhone,
                sellerAddress = sellerAddress,
                photoBase64 = photoBase64,
                active = active,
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

    fun togglePostActive(postId: String, active: Boolean, errorFallback: String) {
        viewModelScope.launch {
            val res = repository.togglePostActive(postId, active)
            res.onFailure { _toastMessage.tryEmit(it.localizedMessage ?: errorFallback) }
        }
    }

    fun deletePost(postId: String, successMsg: String, errorFallback: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deletePost(postId)
            _isBusy.value = false
            res.onSuccess { _toastMessage.tryEmit(successMsg) }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: errorFallback) }
        }
    }

    fun placeOrder(
        post: MarketplacePost,
        buyerName: String,
        buyerPhone: String,
        buyerAddress: String,
        quantity: Int,
        paymentMethod: String,
        trxId: String?,
        note: String?,
        successMsg: String,
        errorFallback: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.placeOrder(
                post = post,
                buyerName = buyerName,
                buyerPhone = buyerPhone,
                buyerAddress = buyerAddress,
                buyerEmail = currentUser.email,
                quantity = quantity,
                paymentMethod = paymentMethod,
                trxId = trxId,
                note = note,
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

    fun updateOrderStatus(
        orderId: String,
        newStatus: String,
        sellerNote: String?,
        successMsg: String,
        errorFallback: String,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateOrderStatusBySeller(orderId, newStatus, sellerNote)
            _isBusy.value = false
            res.onSuccess { _toastMessage.tryEmit(successMsg) }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: errorFallback) }
        }
    }

    fun cancelOrder(orderId: String, successMsg: String, errorFallback: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.cancelOrderByBuyer(orderId)
            _isBusy.value = false
            res.onSuccess { _toastMessage.tryEmit(successMsg) }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: errorFallback) }
        }
    }
}
