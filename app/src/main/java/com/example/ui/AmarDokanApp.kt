package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Warehouse
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.io.File
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOutGoogle
import com.example.data.AppLang
import com.example.data.AppTab
import com.example.data.MarketplacePost
import com.example.data.MarketplaceRepository
import com.example.data.PlatformRepository
import com.example.data.Product
import com.example.data.ProductWithCost
import com.example.data.ShopRepository
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.ui.components.BlockedAccountScreen
import com.example.ui.components.LanguageToggleButton
import com.example.ui.components.NoticeBoardDialog
import com.example.ui.i18n.AppStrings
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BuyerHomeScreen
import com.example.ui.screens.BuyerOrdersTabScreen
import com.example.ui.screens.BuyerShopsScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CreateCustomFolderDialog
import com.example.ui.screens.CustomFolderScreen
import com.example.ui.screens.IncomeExpenseScreen
import com.example.ui.screens.MarketplaceHostScreen
import com.example.ui.screens.MemoScreen
import com.example.ui.screens.MfsAccountsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProductFormScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.PublishPostDialog
import com.example.ui.screens.SalesPurchasesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StockAdjustDialog
import com.example.ui.screens.StockScreen
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MarketplaceViewModel
import com.example.ui.viewmodel.PlatformViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun AmarDokanApp(
    lang: AppLang,
    themeMode: ThemeMode,
    guideDismissed: Boolean,
    onLanguageChange: (AppLang) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onSetGuideDismissed: (Boolean) -> Unit,
) {
    val strings = remember(lang) { AppStrings(lang) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            strings = strings,
            onToggleLanguage = {
                onLanguageChange(if (lang == AppLang.BN) AppLang.EN else AppLang.BN)
            },
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            },
        )
    } else {
        key(user.uid) {
            AuthenticatedShopShell(
                user = user,
                lang = lang,
                themeMode = themeMode,
                guideDismissed = guideDismissed,
                strings = strings,
                onLanguageChange = onLanguageChange,
                onThemeChange = onThemeChange,
                onSetGuideDismissed = onSetGuideDismissed,
            )
        }
    }
}

private data class NavItem(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedShopShell(
    user: FirebaseUser,
    lang: AppLang,
    themeMode: ThemeMode,
    guideDismissed: Boolean,
    strings: AppStrings,
    onLanguageChange: (AppLang) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onSetGuideDismissed: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    repository = ShopRepository(db),
                    currentUserId = user.uid,
                    currentUser = user,
                    initialLang = lang,
                )
            }
        }
    )

    val platformViewModel: PlatformViewModel = viewModel(
        key = "platform_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PlatformViewModel(
                    platformRepository = PlatformRepository(db),
                    shopRepository = ShopRepository(db),
                    currentUserId = user.uid,
                    currentUser = user,
                )
            }
        }
    )

    val marketplaceViewModel: MarketplaceViewModel = viewModel(
        key = "market_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MarketplaceViewModel(
                    repository = MarketplaceRepository(db),
                    currentUserId = user.uid,
                    currentUser = user,
                )
            }
        }
    )

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val shopState by viewModel.shopState.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
    val businessesState by viewModel.businessesState.collectAsStateWithLifecycle()
    val membersState by viewModel.membersState.collectAsStateWithLifecycle()
    val productsWithCostState by viewModel.productsWithCostState.collectAsStateWithLifecycle()
    val filteredProducts by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val metrics by viewModel.inventoryMetrics.collectAsStateWithLifecycle()
    val stockLogsState by viewModel.stockLogsState.collectAsStateWithLifecycle()
    val mfsCustomersState by viewModel.mfsCustomersState.collectAsStateWithLifecycle()
    val mfsEntriesState by viewModel.mfsEntriesState.collectAsStateWithLifecycle()
    val mfsMetrics by viewModel.mfsMetrics.collectAsStateWithLifecycle()
    val ledgerEntriesState by viewModel.ledgerEntriesState.collectAsStateWithLifecycle()
    val customFoldersState by viewModel.customFoldersState.collectAsStateWithLifecycle()
    val customFolderEntriesState by viewModel.customFolderEntriesState.collectAsStateWithLifecycle()
    val memosState by viewModel.memosState.collectAsStateWithLifecycle()
    val purchasesState by viewModel.purchasesState.collectAsStateWithLifecycle()
    val dailySummary by viewModel.dailySummaryMetrics.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val stockFilter by viewModel.stockFilter.collectAsStateWithLifecycle()
    val previewAsSalesman by viewModel.previewAsSalesman.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val subscriptionConfig by platformViewModel.subscriptionConfig.collectAsStateWithLifecycle()
    val myPaymentRequests by platformViewModel.myPaymentRequests.collectAsStateWithLifecycle()
    val userNotices by platformViewModel.userNotices.collectAsStateWithLifecycle()
    val allShops by platformViewModel.allShops.collectAsStateWithLifecycle()
    val allPaymentRequests by platformViewModel.allPaymentRequests.collectAsStateWithLifecycle()
    val allNotices by platformViewModel.allNotices.collectAsStateWithLifecycle()
    val noticeBoardDismissed by platformViewModel.noticeBoardDismissed.collectAsStateWithLifecycle()
    val platformBusy by platformViewModel.isBusy.collectAsStateWithLifecycle()

    val marketActivePosts by marketplaceViewModel.activePosts.collectAsStateWithLifecycle()
    val marketMyPosts by marketplaceViewModel.myPosts.collectAsStateWithLifecycle()
    val marketSellerOrders by marketplaceViewModel.sellerOrders.collectAsStateWithLifecycle()
    val marketBuyerOrders by marketplaceViewModel.buyerOrders.collectAsStateWithLifecycle()
    val marketBusy by marketplaceViewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(platformViewModel) {
        platformViewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(marketplaceViewModel) {
        marketplaceViewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val doSignOut: () -> Unit = {
        signOutGoogle(credentialManager, scope)
    }

    // Loading / Error gate on profile & shop
    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(pState.message, color = MaterialTheme.colorScheme.error)
                    Button(onClick = doSignOut) { Text(strings.signOut) }
                }
            }
            return
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile?.shopId.isNullOrBlank()) {
                OnboardingScreen(
                    strings = strings,
                    lang = lang,
                    isBusy = isBusy,
                    onToggleLanguage = {
                        val next = if (lang == AppLang.BN) AppLang.EN else AppLang.BN
                        onLanguageChange(next)
                        viewModel.syncLanguagePreference(next)
                    },
                    onSignOut = doSignOut,
                    onCreateShop = { shopName, template, marketRole ->
                        viewModel.createShop(shopName, template, lang, strings.errGenericSave, marketRole)
                    },
                )
                return
            }
        }
    }

    val shop = (shopState as? UiState.Success)?.data
    if (shopState is UiState.Loading || shop == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LaunchedEffect(shop.id, shop.ownerEmail, shop.ownerName) {
        platformViewModel.syncOwnerMetaIfNeeded(shop)
    }

    if (shop.isBlocked() && !platformViewModel.isAdmin) {
        BlockedAccountScreen(
            shopName = shop.shopName,
            adminNote = shop.adminNote,
            strings = strings,
            onSignOut = doSignOut,
        )
        return
    }

    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val businesses = (businessesState as? UiState.Success)?.data.orEmpty()
    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val allProductsCount = (productsWithCostState as? UiState.Success)?.data?.size ?: 0
    val stockLogs = (stockLogsState as? UiState.Success)?.data.orEmpty()

    val isBuyerMode = shop.isMobileShop() && shop.marketRole == "buyer"
    val isOwnerView = !previewAsSalesman
    val canEdit = isOwnerView && !shop.isExpired()

    var activeTab by remember(shop.id) {
        mutableStateOf(AppTab.PRODUCTS)
    }
    LaunchedEffect(isBuyerMode) {
        if (isBuyerMode && activeTab == AppTab.STOCK) {
            activeTab = AppTab.PRODUCTS
        }
    }
    var showPublishPostDialog by remember { mutableStateOf(false) }
    var editingMarketPost by remember { mutableStateOf<MarketplacePost?>(null) }
    var showProductForm by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductWithCost?>(null) }
    var quickAdjustTarget by remember { mutableStateOf<Product?>(null) }
    var showMfsFolder by remember { mutableStateOf(false) }
    var showMemoFolder by remember { mutableStateOf(false) }
    var showSubscriptionScreen by remember { mutableStateOf(false) }
    var showAdminPanel by remember { mutableStateOf(false) }
    var showNoticeBoardManual by remember { mutableStateOf(false) }
    var incomeExpenseMode by remember { mutableStateOf<String?>(null) } // null, "income", "expense"
    var salesPurchasesMode by remember { mutableStateOf<String?>(null) } // null, "today_purchases", "today_sales", "total_purchases", "total_sales"
    var activeCustomFolderId by remember { mutableStateOf<String?>(null) }
    var showCreateCustomFolderDialog by remember { mutableStateOf(false) }

    val mfsCustomers = (mfsCustomersState as? UiState.Success)?.data.orEmpty()
    val mfsEntries = (mfsEntriesState as? UiState.Success)?.data.orEmpty()
    val ledgerEntries = (ledgerEntriesState as? UiState.Success)?.data.orEmpty()
    val customFolders = (customFoldersState as? UiState.Success)?.data.orEmpty()
    val customFolderEntries = (customFolderEntriesState as? UiState.Success)?.data.orEmpty()
    val memos = (memosState as? UiState.Success)?.data.orEmpty()
    val purchases = (purchasesState as? UiState.Success)?.data.orEmpty()
    val productsList = (productsWithCostState as? UiState.Success)?.data.orEmpty()
    val lowStockProducts = remember(productsList) {
        productsList
            .map { it.product }
            .filter { it.lowStock || it.outOfStock }
            .sortedWith(compareBy<Product>({ if (it.outOfStock) 0 else 1 }, { it.quantity }))
    }

    if (showSubscriptionScreen) {
        SubscriptionScreen(
            shop = shop,
            config = subscriptionConfig,
            myRequests = myPaymentRequests,
            isBusy = platformBusy,
            strings = strings,
            lang = lang,
            snackbarHostState = snackbarHostState,
            onBack = { showSubscriptionScreen = false },
            onSubmitPayment = { plan, sender, trxId, note, done ->
                platformViewModel.submitPaymentRequest(
                    shop = shop,
                    plan = plan,
                    bkashSenderNumber = sender,
                    trxId = trxId,
                    note = note,
                    successMsg = strings.paymentSubmittedToast,
                    errorFallback = strings.errGenericSave,
                    onDone = done,
                )
            },
        )
        return
    }

    if (showAdminPanel && platformViewModel.isAdmin) {
        AdminPanelScreen(
            allShops = allShops,
            allPayments = allPaymentRequests,
            allNotices = allNotices,
            config = subscriptionConfig,
            isBusy = platformBusy,
            strings = strings,
            lang = lang,
            snackbarHostState = snackbarHostState,
            onBack = { showAdminPanel = false },
            onUpdateShopStatus = { targetShop, status, addDays, note ->
                platformViewModel.updateShopStatus(
                    shop = targetShop,
                    newStatus = status,
                    addDays = addDays,
                    adminNote = note,
                    successMsg = strings.savedSuccess,
                    errorFallback = strings.errGenericSave,
                )
            },
            onApprovePayment = { req, note ->
                platformViewModel.approvePaymentRequest(
                    request = req,
                    adminNote = note,
                    successMsg = strings.savedSuccess,
                    errorFallback = strings.errGenericSave,
                )
            },
            onRejectPayment = { reqId, note ->
                platformViewModel.rejectPaymentRequest(
                    requestId = reqId,
                    adminNote = note,
                    successMsg = strings.savedSuccess,
                    errorFallback = strings.errGenericSave,
                )
            },
            onSaveConfig = { num, type, m, h, y, inst, done ->
                platformViewModel.saveSubscriptionConfig(
                    bkashNumber = num,
                    bkashType = type,
                    monthlyPrice = m,
                    halfYearlyPrice = h,
                    yearlyPrice = y,
                    instructions = inst,
                    successMsg = strings.savedSuccess,
                    errorFallback = strings.errGenericSave,
                    onDone = done,
                )
            },
            onCreateNotice = { title, message, priority, targetType, targetShop, done ->
                platformViewModel.createNotice(
                    title = title,
                    message = message,
                    priority = priority,
                    targetType = targetType,
                    targetShop = targetShop,
                    successMsg = strings.savedSuccess,
                    errorFallback = strings.errGenericSave,
                    onDone = done,
                )
            },
            onToggleNoticeActive = { id, active ->
                platformViewModel.toggleNoticeActive(id, active, strings.errGenericSave)
            },
            onDeleteNotice = { id ->
                platformViewModel.deleteNotice(id, strings.deletedSuccess, strings.errGenericSave)
            },
        )
        return
    }

    if (showMemoFolder) {
        MemoScreen(
            shop = shop,
            products = productsList,
            customers = mfsCustomers,
            memos = memos,
            isOwnerView = isOwnerView,
            isBusy = isBusy,
            strings = strings,
            lang = lang,
            snackbarHostState = snackbarHostState,
            onBack = { showMemoFolder = false },
            onCreateMemo = { custName, custPhone, items, discount, paid, note, done ->
                viewModel.createMemo(
                    shopId = shop.id,
                    customerName = custName,
                    customerPhone = custPhone,
                    items = items,
                    discountPaisa = discount,
                    paidPaisa = paid,
                    note = note,
                    successMsg = strings.savedSuccess,
                    errorFallback = strings.errGenericSave,
                    onDone = done,
                )
            },
            onDeleteMemo = { memo ->
                viewModel.deleteMemo(shop.id, memo, strings.deletedSuccess, strings.errGenericSave)
            },
        )
        return
    }

    val ieMode = incomeExpenseMode
    if (ieMode != null) {
        IncomeExpenseScreen(
            shop = shop,
            entries = ledgerEntries,
            summary = dailySummary,
            isOwnerView = isOwnerView,
            isBusy = isBusy,
            strings = strings,
            lang = lang,
            snackbarHostState = snackbarHostState,
            initialFilterMode = ieMode,
            defaultEntryType = if (ieMode == "income") "income" else "expense",
            customTitle = when (ieMode) {
                "income" -> strings.folderIncomeTitle
                "expense" -> strings.folderExpenseTitle
                else -> strings.folderIncomeExpenseTitle
            },
            onBack = { incomeExpenseMode = null },
            onAddEntry = { type, head, amt, note, done ->
                viewModel.addLedgerEntry(
                    shopId = shop.id,
                    type = type,
                    head = head,
                    amountPaisa = amt,
                    note = note,
                    successMsg = strings.savedSuccess,
                    errorFallback = strings.errGenericSave,
                    onDone = done,
                )
            },
            onDeleteEntry = { e ->
                viewModel.deleteLedgerEntry(shop.id, e.id, strings.deletedSuccess, strings.errGenericSave)
            },
        )
        return
    }

    val openCustomFolder = activeCustomFolderId?.let { id -> customFolders.firstOrNull { it.id == id } }
    if (openCustomFolder != null && !isBuyerMode) {
        val folderEntries = remember(customFolderEntries, openCustomFolder.id) {
            customFolderEntries.filter { it.folderId == openCustomFolder.id }
        }
        CustomFolderScreen(
            shop = shop,
            folder = openCustomFolder,
            entries = folderEntries,
            isOwnerView = isOwnerView,
            isBusy = isBusy,
            strings = strings,
            lang = lang,
            snackbarHostState = snackbarHostState,
            onBack = { activeCustomFolderId = null },
            onDeleteFolder = {
                viewModel.deleteCustomFolder(
                    shopId = shop.id,
                    folder = openCustomFolder,
                    successMsg = strings.deletedSuccess,
                    errorFallback = strings.errGenericSave,
                    onDone = { activeCustomFolderId = null },
                )
            },
            onAddEntry = { type, head, amt, note, done ->
                viewModel.addCustomFolderEntry(
                    shopId = shop.id,
                    folder = openCustomFolder,
                    type = type,
                    head = head,
                    amountPaisa = amt,
                    note = note,
                    successMsg = strings.savedSuccess,
                    errorFallback = strings.errGenericSave,
                    onDone = done,
                )
            },
            onDeleteEntry = { e ->
                viewModel.deleteCustomFolderEntry(
                    shopId = shop.id,
                    folder = openCustomFolder,
                    entry = e,
                    successMsg = strings.deletedSuccess,
                    errorFallback = strings.errGenericSave,
                )
            },
        )
        return
    }

    val spMode = salesPurchasesMode
    if (spMode != null) {
        SalesPurchasesScreen(
            shop = shop,
            products = productsList,
            memos = memos,
            purchases = purchases,
            summary = dailySummary,
            isOwnerView = isOwnerView,
            isBusy = isBusy,
            strings = strings,
            lang = lang,
            snackbarHostState = snackbarHostState,
            initialMonthlyMode = spMode == "total_purchases" || spMode == "total_sales",
            focusedTab = when (spMode) {
                "today_sales", "total_sales" -> 0
                "today_purchases", "total_purchases" -> 1
                else -> null
            },
            onBack = { salesPurchasesMode = null },
            onOpenMemoFolder = {
                salesPurchasesMode = null
                showMemoFolder = true
            },
            onAddPurchase = { pwc, qty, unitCost, supplier, paid, note, done ->
                viewModel.addPurchase(
                    shopId = shop.id,
                    productWithCost = pwc,
                    quantity = qty,
                    unitCostPaisa = unitCost,
                    supplierName = supplier,
                    paidPaisa = paid,
                    note = note,
                    successMsg = strings.savedSuccess,
                    errorFallback = strings.errGenericSave,
                    onDone = done,
                )
            },
            onDeletePurchase = { pur ->
                viewModel.deletePurchase(shop.id, pur, strings.deletedSuccess, strings.errGenericSave)
            },
        )
        return
    }

    if (showMfsFolder) {
        MfsAccountsScreen(
            shop = shop,
            customers = mfsCustomers,
            entries = mfsEntries,
            metrics = mfsMetrics,
            isOwnerView = isOwnerView,
            isBusy = isBusy,
            strings = strings,
            lang = lang,
            snackbarHostState = snackbarHostState,
            onBack = { showMfsFolder = false },
            onAddEntry = { name, phone, svc, type, amt, comm, paid, due, trxId, note, done ->
                viewModel.addMfsEntry(
                    shopId = shop.id,
                    customerName = name,
                    customerPhone = phone,
                    service = svc,
                    entryType = type,
                    amountPaisa = amt,
                    commissionPaisa = comm,
                    paidPaisa = paid,
                    duePaisa = due,
                    trxId = trxId,
                    note = note,
                    successMsg = strings.savedSuccess,
                    errorFallback = strings.errGenericSave,
                    onDone = done,
                )
            },
            onCollectDue = { cust, collectPaisa, note, done ->
                viewModel.collectMfsDue(
                    shopId = shop.id,
                    customer = cust,
                    collectPaisa = collectPaisa,
                    note = note,
                    successMsg = strings.savedSuccess,
                    errorFallback = strings.errGenericSave,
                    onDone = done,
                )
            },
            onAddCustomer = { name, phone, prevDue, note, done ->
                viewModel.addCustomerWithOpeningDue(
                    shopId = shop.id,
                    name = name,
                    phone = phone,
                    previousDuePaisa = prevDue,
                    note = note,
                    successMsg = strings.savedSuccess,
                    errorFallback = strings.errGenericSave,
                    onDone = done,
                )
            },
            onDeleteEntry = { entry ->
                viewModel.deleteMfsEntry(shop.id, entry, strings.deletedSuccess, strings.errGenericSave)
            },
        )
        return
    }

    if (showProductForm) {
        ProductFormScreen(
            strings = strings,
            lang = lang,
            categories = categories,
            editing = editingProduct,
            isBusy = isBusy,
            onDismiss = {
                showProductForm = false
                editingProduct = null
            },
            onSave = { name, cat, sub, sku, unit, sellP, buyP, qty, low, supplier, photo, extras ->
                viewModel.saveProduct(
                    shopId = shop.id,
                    existing = editingProduct?.product,
                    name = name,
                    categoryId = cat.id,
                    categoryKey = cat.baseCategoryKey,
                    subCategory = sub,
                    skuOrBarcode = sku,
                    unit = unit,
                    sellingPricePaisa = sellP,
                    purchasePricePaisa = buyP,
                    quantity = qty,
                    lowStockLimit = low,
                    supplierName = supplier,
                    photoUri = photo,
                    extraAttributes = extras,
                    successMsg = strings.savedSuccess,
                    errorFallback = strings.errGenericSave,
                    onDone = {
                        showProductForm = false
                        editingProduct = null
                    },
                )
            },
        )
        return
    }

    val shopLogoFile = remember(shop.shopPhotoUri) {
        shop.shopPhotoUri?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }

    val navItems = remember(strings, shop.businessCategoryId, shop.marketRole) {
        buildList {
            if (isBuyerMode) {
                add(NavItem(AppTab.PRODUCTS, strings.tabProducts, Icons.Rounded.Home, Icons.Outlined.Home))
                add(NavItem(AppTab.CATEGORIES, strings.buyerTabShops, Icons.Rounded.Storefront, Icons.Outlined.Storefront))
                add(NavItem(AppTab.MARKET, strings.buyerTabOrders, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong))
                add(NavItem(AppTab.SETTINGS, strings.tabSettings, Icons.Rounded.Settings, Icons.Outlined.Settings))
            } else {
                add(NavItem(AppTab.PRODUCTS, strings.tabProducts, Icons.Rounded.Home, Icons.Outlined.Home))
                add(NavItem(AppTab.STOCK, strings.tabStock, Icons.Rounded.Warehouse, Icons.Outlined.Warehouse))
                add(NavItem(AppTab.CATEGORIES, strings.tabCategories, Icons.Rounded.Category, Icons.Outlined.Category))
                if (shop.isMobileShop()) {
                    val isSeller = shop.marketRole == "seller"
                    add(
                        NavItem(
                            tab = AppTab.MARKET,
                            label = if (isSeller) strings.tabSalesBoard else strings.tabMarketplace,
                            selectedIcon = if (isSeller) Icons.Rounded.Campaign else Icons.Rounded.Storefront,
                            unselectedIcon = if (isSeller) Icons.Outlined.Campaign else Icons.Outlined.Storefront,
                        )
                    )
                }
                add(NavItem(AppTab.SETTINGS, strings.tabSettings, Icons.Rounded.Settings, Icons.Outlined.Settings))
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Tablet / Desktop Navigation Rail Sidebar
            if (isExpanded) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    header = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(top = 12.dp, bottom = 12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier.size(38.dp),
                            ) {
                                if (shopLogoFile != null) {
                                    AsyncImage(
                                        model = shopLogoFile,
                                        contentDescription = shop.shopName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Icon(
                                            imageVector = Icons.Rounded.Storefront,
                                            contentDescription = shop.shopName,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.navigationBars),
                ) {
                    navItems.forEach { item ->
                        NavigationRailItem(
                            selected = activeTab == item.tab,
                            onClick = { activeTab = item.tab },
                            colors = androidx.compose.material3.NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            icon = {
                                Icon(
                                    imageVector = if (activeTab == item.tab) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                )
                            },
                            label = {
                                Text(
                                    item.label,
                                    maxLines = 1,
                                    fontWeight = if (activeTab == item.tab) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            },
                            modifier = Modifier.testTag("nav_tab_${item.tab.name.lowercase()}"),
                        )
                    }
                }
            }

            Scaffold(
                topBar = {
                    TopAppBar(
                        colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            titleContentColor = MaterialTheme.colorScheme.onPrimary,
                            actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.96f),
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f)),
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    if (shopLogoFile != null) {
                                        AsyncImage(
                                            model = shopLogoFile,
                                            contentDescription = shop.shopName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                                        )
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MaterialTheme.colorScheme.onPrimary),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Storefront,
                                                contentDescription = shop.shopName,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                }
                                Column {
                                    Text(
                                        text = shop.shopName,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    Text(
                                        text = if (isBuyerMode) {
                                            when (activeTab) {
                                                AppTab.PRODUCTS, AppTab.STOCK -> strings.tabProducts
                                                AppTab.CATEGORIES -> strings.buyerTabShops
                                                AppTab.MARKET -> strings.buyerTabOrders
                                                AppTab.SETTINGS -> strings.tabSettings
                                            } + " • " + strings.marketplaceTitle
                                        } else {
                                            when (activeTab) {
                                                AppTab.PRODUCTS -> strings.tabProducts
                                                AppTab.STOCK -> strings.tabStock
                                                AppTab.CATEGORIES -> strings.tabCategories
                                                AppTab.MARKET -> if (shop.marketRole == "seller") strings.salesBoardTitle else strings.marketplaceTitle
                                                AppTab.SETTINGS -> strings.tabSettings
                                            } + " • " + shop.businessCategoryName
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        },
                        actions = {
                            LanguageToggleButton(
                                strings = strings,
                                onToggle = {
                                    val next = if (lang == AppLang.BN) AppLang.EN else AppLang.BN
                                    onLanguageChange(next)
                                    viewModel.syncLanguagePreference(next)
                                },
                                modifier = Modifier.padding(end = 8.dp),
                            )
                        },
                    )
                },
                bottomBar = {
                    if (!isExpanded) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            navItems.forEach { item ->
                                NavigationBarItem(
                                    selected = activeTab == item.tab,
                                    onClick = { activeTab = item.tab },
                                    colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = if (activeTab == item.tab) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label,
                                        )
                                    },
                                    label = { Text(item.label, maxLines = 1, fontWeight = if (activeTab == item.tab) FontWeight.SemiBold else FontWeight.Normal) },
                                    modifier = Modifier.testTag("nav_tab_${item.tab.name.lowercase()}"),
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (activeTab == AppTab.PRODUCTS && !isBuyerMode && canEdit && allProductsCount > 0) {
                        ExtendedFloatingActionButton(
                            onClick = {
                                editingProduct = null
                                showProductForm = true
                            },
                            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            text = { Text(strings.addProduct) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_product"),
                        )
                    } else if (activeTab == AppTab.MARKET && shop.isMobileShop() && shop.marketRole == "seller" && !shop.isExpired()) {
                        ExtendedFloatingActionButton(
                            onClick = {
                                editingMarketPost = null
                                showPublishPostDialog = true
                            },
                            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            text = { Text(strings.publishPostBtn) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_publish_post"),
                        )
                    }
                },
                snackbarHost = { SnackbarHost(snackbarHostState) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    when (activeTab) {
                        AppTab.PRODUCTS -> if (isBuyerMode) {
                            BuyerHomeScreen(
                                shop = shop,
                                activePosts = marketActivePosts,
                                currentUserId = user.uid,
                                defaultBuyerName = user.displayName ?: shop.shopName,
                                isBusy = marketBusy,
                                strings = strings,
                                lang = lang,
                                onPlaceOrder = { post, name, phone, addr, qty, pay, trx, note, done ->
                                    marketplaceViewModel.placeOrder(
                                        post = post,
                                        buyerName = name,
                                        buyerPhone = phone,
                                        buyerAddress = addr,
                                        quantity = qty,
                                        paymentMethod = pay,
                                        trxId = trx,
                                        note = note,
                                        successMsg = strings.orderPlacedToast,
                                        errorFallback = strings.errGenericSave,
                                        onDone = done,
                                    )
                                },
                            )
                        } else ProductsScreen(
                            shop = shop,
                            categories = categories,
                            allProductsCount = allProductsCount,
                            products = filteredProducts,
                            metrics = metrics,
                            dailySummary = dailySummary,
                            mfsMetrics = mfsMetrics,
                            searchQuery = searchQuery,
                            selectedCategoryId = selectedCategoryId,
                            stockFilter = stockFilter,
                            isOwnerView = isOwnerView,
                            isPreviewAsSalesman = previewAsSalesman,
                            showGuide = !guideDismissed,
                            adminNotices = userNotices,
                            strings = strings,
                            lang = lang,
                            onSearchChange = viewModel::setSearchQuery,
                            onCategoryFilterChange = viewModel::setCategoryFilter,
                            onStockFilterChange = viewModel::setStockFilter,
                            onDismissGuide = { onSetGuideDismissed(true) },
                            onExitSalesmanPreview = { viewModel.setPreviewAsSalesman(false) },
                            onOpenSubscription = { showSubscriptionScreen = true },
                            onOpenNoticeBoard = { showNoticeBoardManual = true },
                            onOpenIncomeFolder = { incomeExpenseMode = "income" },
                            onOpenExpenseFolder = { incomeExpenseMode = "expense" },
                            onOpenTodayPurchasesFolder = { salesPurchasesMode = "today_purchases" },
                            onOpenTodaySalesFolder = { salesPurchasesMode = "today_sales" },
                            onOpenTotalPurchasesFolder = { salesPurchasesMode = "total_purchases" },
                            onOpenTotalSalesFolder = { salesPurchasesMode = "total_sales" },
                            onOpenMemoFolder = { showMemoFolder = true },
                            onOpenMfsFolder = { showMfsFolder = true },
                            onOpenStockTab = { activeTab = AppTab.STOCK },
                            customFolders = customFolders,
                            onOpenCustomFolder = { f -> activeCustomFolderId = f.id },
                            onCreateCustomFolder = { showCreateCustomFolderDialog = true },
                            onAddProduct = {
                                editingProduct = null
                                showProductForm = true
                            },
                            onEditProduct = { pwc ->
                                editingProduct = pwc
                                showProductForm = true
                            },
                            onDeleteProduct = { prod ->
                                viewModel.deleteProduct(shop.id, prod.id, strings.deletedSuccess, strings.errGenericSave)
                            },
                            onQuickAdjust = { prod ->
                                quickAdjustTarget = prod
                            },
                        )

                        AppTab.STOCK -> if (isBuyerMode) {
                            BuyerHomeScreen(
                                shop = shop,
                                activePosts = marketActivePosts,
                                currentUserId = user.uid,
                                defaultBuyerName = user.displayName ?: shop.shopName,
                                isBusy = marketBusy,
                                strings = strings,
                                lang = lang,
                                onPlaceOrder = { post, name, phone, addr, qty, pay, trx, note, done ->
                                    marketplaceViewModel.placeOrder(
                                        post = post,
                                        buyerName = name,
                                        buyerPhone = phone,
                                        buyerAddress = addr,
                                        quantity = qty,
                                        paymentMethod = pay,
                                        trxId = trx,
                                        note = note,
                                        successMsg = strings.orderPlacedToast,
                                        errorFallback = strings.errGenericSave,
                                        onDone = done,
                                    )
                                },
                            )
                        } else StockScreen(
                            shop = shop,
                            products = (productsWithCostState as? UiState.Success)?.data.orEmpty(),
                            metrics = metrics,
                            stockLogs = stockLogs,
                            isOwnerView = isOwnerView,
                            strings = strings,
                            lang = lang,
                            onQuickAdjust = { prod, type, newQty, note ->
                                viewModel.adjustStock(
                                    shopId = shop.id,
                                    product = prod,
                                    changeType = type,
                                    newQty = newQty,
                                    note = note,
                                    successMsg = strings.savedSuccess,
                                    errorFallback = strings.errGenericSave,
                                )
                            },
                        )

                        AppTab.CATEGORIES -> if (isBuyerMode) {
                            BuyerShopsScreen(
                                buyerShop = shop,
                                activePosts = marketActivePosts,
                                currentUserId = user.uid,
                                defaultBuyerName = user.displayName ?: shop.shopName,
                                isBusy = marketBusy,
                                strings = strings,
                                lang = lang,
                                onPlaceOrder = { post, name, phone, addr, qty, pay, trx, note, done ->
                                    marketplaceViewModel.placeOrder(
                                        post = post,
                                        buyerName = name,
                                        buyerPhone = phone,
                                        buyerAddress = addr,
                                        quantity = qty,
                                        paymentMethod = pay,
                                        trxId = trx,
                                        note = note,
                                        successMsg = strings.orderPlacedToast,
                                        errorFallback = strings.errGenericSave,
                                        onDone = done,
                                    )
                                },
                            )
                        } else CategoriesScreen(
                            shop = shop,
                            categories = categories,
                            businesses = businesses,
                            customFolders = customFolders,
                            mfsMetrics = mfsMetrics,
                            isOwnerView = isOwnerView,
                            strings = strings,
                            lang = lang,
                            onOpenMfsFolder = { showMfsFolder = true },
                            onOpenCustomFolder = { f -> activeCustomFolderId = f.id },
                            onCreateCustomFolderClick = { showCreateCustomFolderDialog = true },
                            onAddCustomCategory = { bn, en, units, subs ->
                                viewModel.addCustomCategory(shop.id, bn, en, units, subs, strings.savedSuccess, strings.errGenericSave) {}
                            },
                            onDeleteCategory = { cat ->
                                viewModel.deleteCategory(shop.id, cat.id, strings.deletedSuccess, strings.errGenericSave)
                            },
                            onAddBusiness = { name, key ->
                                viewModel.addBusinessUnit(shop.id, name, key, strings.savedSuccess, strings.errGenericSave) {}
                            },
                            onDeleteBusiness = { biz ->
                                viewModel.deleteBusinessUnit(shop.id, biz.id, strings.deletedSuccess, strings.errGenericSave)
                            },
                        )

                        AppTab.MARKET -> if (isBuyerMode) {
                            BuyerOrdersTabScreen(
                                orders = marketBuyerOrders,
                                strings = strings,
                                lang = lang,
                                onCancelOrder = { orderId ->
                                    marketplaceViewModel.cancelOrder(orderId, strings.savedSuccess, strings.errGenericSave)
                                },
                            )
                        } else MarketplaceHostScreen(
                            shop = shop,
                            activePosts = marketActivePosts,
                            myPosts = marketMyPosts,
                            sellerOrders = marketSellerOrders,
                            buyerOrders = marketBuyerOrders,
                            currentUserId = user.uid,
                            defaultBuyerName = user.displayName ?: shop.shopName,
                            isBusy = marketBusy,
                            strings = strings,
                            lang = lang,
                            onSelectMarketRole = { role ->
                                viewModel.updateMarketRole(shop.id, role, strings.savedSuccess, strings.errGenericSave)
                            },
                            onOpenNewPost = {
                                editingMarketPost = null
                                showPublishPostDialog = true
                            },
                            onEditPost = { post ->
                                editingMarketPost = post
                                showPublishPostDialog = true
                            },
                            onTogglePostActive = { post, isActive ->
                                marketplaceViewModel.togglePostActive(post.id, isActive, strings.errGenericSave)
                            },
                            onDeletePost = { post ->
                                marketplaceViewModel.deletePost(post.id, strings.deletedSuccess, strings.errGenericSave)
                            },
                            onPlaceOrder = { post, name, phone, addr, qty, pay, trx, note, done ->
                                marketplaceViewModel.placeOrder(
                                    post = post,
                                    buyerName = name,
                                    buyerPhone = phone,
                                    buyerAddress = addr,
                                    quantity = qty,
                                    paymentMethod = pay,
                                    trxId = trx,
                                    note = note,
                                    successMsg = strings.orderPlacedToast,
                                    errorFallback = strings.errGenericSave,
                                    onDone = done,
                                )
                            },
                            onUpdateOrderStatus = { orderId, status ->
                                marketplaceViewModel.updateOrderStatus(
                                    orderId = orderId,
                                    newStatus = status,
                                    sellerNote = null,
                                    successMsg = strings.savedSuccess,
                                    errorFallback = strings.errGenericSave,
                                )
                            },
                            onCancelOrder = { orderId ->
                                marketplaceViewModel.cancelOrder(orderId, strings.savedSuccess, strings.errGenericSave)
                            },
                        )

                        AppTab.SETTINGS -> SettingsScreen(
                            shop = shop,
                            userEmail = user.email,
                            userDisplayName = user.displayName,
                            members = members,
                            lang = lang,
                            themeMode = themeMode,
                            previewAsSalesman = previewAsSalesman,
                            isBusy = isBusy,
                            isAdmin = platformViewModel.isAdmin,
                            pendingPaymentsCount = allPaymentRequests.count { it.status == "pending" },
                            strings = strings,
                            onLanguageChange = { next ->
                                onLanguageChange(next)
                                viewModel.syncLanguagePreference(next)
                            },
                            onThemeChange = onThemeChange,
                            onUpdateShopProfile = { newName, phone, address, photoUri, onDone ->
                                viewModel.updateShopProfile(
                                    shopId = shop.id,
                                    shopName = newName,
                                    shopPhone = phone,
                                    shopAddress = address,
                                    shopPhotoUri = photoUri,
                                    successMsg = strings.savedSuccess,
                                    errorFallback = strings.errGenericSave,
                                    onDone = onDone,
                                )
                            },
                            onTogglePreviewAsSalesman = viewModel::setPreviewAsSalesman,
                            onAddSalesman = { username, full, email, notes ->
                                viewModel.addSalesman(shop.id, username, full, email, notes, strings.savedSuccess, strings.errGenericSave) {}
                            },
                            onToggleSalesmanActive = { member, active ->
                                viewModel.toggleSalesmanActive(shop.id, member.id, active, strings.errGenericSave)
                            },
                            onDeleteSalesman = { member ->
                                viewModel.deleteSalesman(shop.id, member.id, strings.deletedSuccess, strings.errGenericSave)
                            },
                            onShowGuide = {
                                onSetGuideDismissed(false)
                                activeTab = AppTab.PRODUCTS
                            },
                            onOpenSubscription = { showSubscriptionScreen = true },
                            onOpenAdminPanel = { showAdminPanel = true },
                            onUpdateMarketRole = { role ->
                                viewModel.updateMarketRole(shop.id, role, strings.savedSuccess, strings.errGenericSave)
                            },
                            isBuyerMode = isBuyerMode,
                            onSignOut = doSignOut,
                        )
                    }
                }
            }
        }
    }

    val shouldAutoShowNotice =
        !isBuyerMode &&
            productsWithCostState is UiState.Success &&
            !noticeBoardDismissed &&
            (lowStockProducts.isNotEmpty() || userNotices.isNotEmpty())

    if (!isBuyerMode && (showNoticeBoardManual || shouldAutoShowNotice)) {
        NoticeBoardDialog(
            lowStockProducts = lowStockProducts,
            adminNotices = userNotices,
            strings = strings,
            lang = lang,
            onViewStock = {
                showNoticeBoardManual = false
                platformViewModel.markNoticeBoardDismissed()
                viewModel.setStockFilter(com.example.data.StockFilter.LOW)
                activeTab = AppTab.PRODUCTS
            },
            onDismiss = {
                showNoticeBoardManual = false
                platformViewModel.markNoticeBoardDismissed()
            },
        )
    }

    if (showPublishPostDialog) {
        PublishPostDialog(
            existing = editingMarketPost,
            shop = shop,
            isBusy = marketBusy,
            strings = strings,
            onDismiss = {
                showPublishPostDialog = false
                editingMarketPost = null
            },
            onSave = { title, desc, catTag, cond, brand, pricePaisa, stockQty, phone, addr, photoB64, isActive ->
                marketplaceViewModel.savePost(
                    existing = editingMarketPost,
                    shop = shop,
                    title = title,
                    description = desc,
                    categoryTag = catTag,
                    condition = cond,
                    brand = brand,
                    pricePaisa = pricePaisa,
                    stockQty = stockQty,
                    sellerPhone = phone,
                    sellerAddress = addr,
                    photoBase64 = photoB64,
                    active = isActive,
                    successMsg = strings.savedSuccess,
                    errorFallback = strings.errGenericSave,
                    onDone = {
                        showPublishPostDialog = false
                        editingMarketPost = null
                    },
                )
            },
        )
    }

    val adjustProd = quickAdjustTarget
    if (adjustProd != null) {
        StockAdjustDialog(
            product = adjustProd,
            strings = strings,
            lang = lang,
            onDismiss = { quickAdjustTarget = null },
            onConfirm = { type, newQty, note ->
                viewModel.adjustStock(
                    shopId = shop.id,
                    product = adjustProd,
                    changeType = type,
                    newQty = newQty,
                    note = note,
                    successMsg = strings.savedSuccess,
                    errorFallback = strings.errGenericSave,
                    onDone = { quickAdjustTarget = null },
                )
            },
        )
    }

    if (showCreateCustomFolderDialog && !isBuyerMode) {
        CreateCustomFolderDialog(
            strings = strings,
            onDismiss = { showCreateCustomFolderDialog = false },
            onCreate = { name, desc, iconKey ->
                viewModel.createCustomFolder(
                    shopId = shop.id,
                    name = name,
                    description = desc,
                    iconKey = iconKey,
                    successMsg = strings.savedSuccess,
                    errorFallback = strings.errGenericSave,
                    onDone = { folderId ->
                        showCreateCustomFolderDialog = false
                        activeCustomFolderId = folderId
                    },
                )
            },
        )
    }
}
