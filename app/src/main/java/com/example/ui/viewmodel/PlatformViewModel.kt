package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminNotice
import com.example.data.PaymentRequest
import com.example.data.PlatformRepository
import com.example.data.Shop
import com.example.data.ShopRepository
import com.example.data.SubscriptionConfig
import com.example.data.SubscriptionPlan
import com.example.data.isAppAdmin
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlatformViewModel(
    private val platformRepository: PlatformRepository,
    private val shopRepository: ShopRepository,
    private val currentUserId: String,
    private val currentUser: FirebaseUser,
) : ViewModel() {

    val isAdmin: Boolean = isAppAdmin(currentUser.email)

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    // Track whether the startup Notice Board has been shown during this session
    private val _noticeBoardDismissed = MutableStateFlow(false)
    val noticeBoardDismissed: StateFlow<Boolean> = _noticeBoardDismissed.asStateFlow()

    private var metaSyncedForShopId: String? = null

    fun markNoticeBoardDismissed() {
        _noticeBoardDismissed.value = true
    }

    fun syncOwnerMetaIfNeeded(shop: Shop) {
        if (metaSyncedForShopId == shop.id) return
        val emailMissing = shop.ownerEmail.isNullOrBlank() && !currentUser.email.isNullOrBlank()
        val nameMissing = shop.ownerName.isNullOrBlank() && !currentUser.displayName.isNullOrBlank()
        if (!emailMissing && !nameMissing) {
            metaSyncedForShopId = shop.id
            return
        }
        metaSyncedForShopId = shop.id
        viewModelScope.launch {
            shopRepository.syncShopOwnerMeta(shop.id, currentUser.email, currentUser.displayName)
        }
    }

    val subscriptionConfig: StateFlow<SubscriptionConfig> =
        platformRepository.observeSubscriptionConfig(currentUserId)
            .catch { emit(SubscriptionConfig()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SubscriptionConfig())

    val myPaymentRequests: StateFlow<List<PaymentRequest>> =
        platformRepository.observeMyPaymentRequests(currentUserId)
            .catchWithLog("my_payment_requests")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userNotices: StateFlow<List<AdminNotice>> =
        platformRepository.observeUserNotices(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Admin-only live streams (never queried by non-admin users)
    val allShops: StateFlow<List<Shop>> =
        (if (isAdmin) platformRepository.observeAllShops(currentUserId) else flowOf(emptyList()))
            .catchWithLog("admin_shops")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allPaymentRequests: StateFlow<List<PaymentRequest>> =
        (if (isAdmin) platformRepository.observeAllPaymentRequests(currentUserId) else flowOf(emptyList()))
            .catchWithLog("admin_payment_requests")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allNotices: StateFlow<List<AdminNotice>> =
        (if (isAdmin) platformRepository.observeAllNotices(currentUserId) else flowOf(emptyList()))
            .catchWithLog("admin_notices")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun submitPaymentRequest(
        shop: Shop,
        plan: SubscriptionPlan,
        bkashSenderNumber: String,
        trxId: String,
        note: String?,
        successMsg: String,
        errorFallback: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = platformRepository.submitPaymentRequest(
                shop = shop,
                userEmail = currentUser.email,
                plan = plan,
                bkashSenderNumber = bkashSenderNumber,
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

    fun approvePaymentRequest(
        request: PaymentRequest,
        adminNote: String?,
        successMsg: String,
        errorFallback: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val targetShop = allShops.value.firstOrNull { it.id == request.shopId }
            val res = platformRepository.approvePaymentRequestAtomic(request, targetShop, adminNote)
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.tryEmit(successMsg)
                onDone()
            }.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: errorFallback)
            }
        }
    }

    fun rejectPaymentRequest(
        requestId: String,
        adminNote: String?,
        successMsg: String,
        errorFallback: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = platformRepository.rejectPaymentRequest(requestId, adminNote)
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.tryEmit(successMsg)
                onDone()
            }.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: errorFallback)
            }
        }
    }

    fun updateShopStatus(
        shop: Shop,
        newStatus: String,
        addDays: Int = 0,
        adminNote: String? = null,
        successMsg: String,
        errorFallback: String,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = platformRepository.adminUpdateShopStatus(shop, newStatus, addDays, adminNote)
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.tryEmit(successMsg)
            }.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: errorFallback)
            }
        }
    }

    fun saveSubscriptionConfig(
        bkashNumber: String,
        bkashType: String,
        monthlyPrice: Int,
        halfYearlyPrice: Int,
        yearlyPrice: Int,
        instructions: String?,
        successMsg: String,
        errorFallback: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = platformRepository.saveSubscriptionConfig(
                bkashNumber = bkashNumber,
                bkashType = bkashType,
                monthlyPriceTaka = monthlyPrice,
                halfYearlyPriceTaka = halfYearlyPrice,
                yearlyPriceTaka = yearlyPrice,
                instructions = instructions,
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

    fun createNotice(
        title: String,
        message: String,
        priority: String,
        targetType: String,
        targetShop: Shop?,
        successMsg: String,
        errorFallback: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = platformRepository.createNotice(title, message, priority, targetType, targetShop)
            _isBusy.value = false
            res.onSuccess {
                _toastMessage.tryEmit(successMsg)
                onDone()
            }.onFailure {
                _toastMessage.tryEmit(it.localizedMessage ?: errorFallback)
            }
        }
    }

    fun toggleNoticeActive(noticeId: String, active: Boolean, errorFallback: String) {
        viewModelScope.launch {
            platformRepository.toggleNoticeActive(noticeId, active)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: errorFallback) }
        }
    }

    fun deleteNotice(noticeId: String, successMsg: String, errorFallback: String) {
        viewModelScope.launch {
            platformRepository.deleteNotice(noticeId)
                .onSuccess { _toastMessage.tryEmit(successMsg) }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: errorFallback) }
        }
    }

    private fun <T> kotlinx.coroutines.flow.Flow<List<T>>.catchWithLog(
        label: String,
    ): kotlinx.coroutines.flow.Flow<List<T>> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing $label", firestoreError ?: error)
        emit(emptyList())
    }

    private companion object {
        const val TAG = "PlatformViewModel"
    }
}
