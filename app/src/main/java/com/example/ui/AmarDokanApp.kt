package com.example.ui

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Inventory2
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.example.data.Product
import com.example.data.ProductWithCost
import com.example.data.ShopRepository
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.ui.components.LanguageToggleButton
import com.example.ui.i18n.AppStrings
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProductFormScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StockAdjustDialog
import com.example.ui.screens.StockScreen
import com.example.ui.viewmodel.MainViewModel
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

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val shopState by viewModel.shopState.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
    val businessesState by viewModel.businessesState.collectAsStateWithLifecycle()
    val membersState by viewModel.membersState.collectAsStateWithLifecycle()
    val productsWithCostState by viewModel.productsWithCostState.collectAsStateWithLifecycle()
    val filteredProducts by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val metrics by viewModel.inventoryMetrics.collectAsStateWithLifecycle()
    val stockLogsState by viewModel.stockLogsState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val stockFilter by viewModel.stockFilter.collectAsStateWithLifecycle()
    val previewAsSalesman by viewModel.previewAsSalesman.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collect { msg ->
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
                    onCreateShop = { shopName, template ->
                        viewModel.createShop(shopName, template, lang, strings.errGenericSave)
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

    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val businesses = (businessesState as? UiState.Success)?.data.orEmpty()
    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val allProductsCount = (productsWithCostState as? UiState.Success)?.data?.size ?: 0
    val stockLogs = (stockLogsState as? UiState.Success)?.data.orEmpty()

    val isOwnerView = !previewAsSalesman
    val canEdit = isOwnerView && !shop.isExpired()

    var activeTab by remember { mutableStateOf(AppTab.PRODUCTS) }
    var showProductForm by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductWithCost?>(null) }
    var quickAdjustTarget by remember { mutableStateOf<Product?>(null) }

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

    val navItems = remember(strings) {
        listOf(
            NavItem(AppTab.PRODUCTS, strings.tabProducts, Icons.Rounded.Inventory2, Icons.Outlined.Inventory2),
            NavItem(AppTab.STOCK, strings.tabStock, Icons.Rounded.Warehouse, Icons.Outlined.Warehouse),
            NavItem(AppTab.CATEGORIES, strings.tabCategories, Icons.Rounded.Category, Icons.Outlined.Category),
            NavItem(AppTab.SETTINGS, strings.tabSettings, Icons.Rounded.Settings, Icons.Outlined.Settings),
        )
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
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = strings.appName,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp),
                            )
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
                                    text = when (activeTab) {
                                        AppTab.PRODUCTS -> strings.tabProducts
                                        AppTab.STOCK -> strings.tabStock
                                        AppTab.CATEGORIES -> strings.tabCategories
                                        AppTab.SETTINGS -> strings.tabSettings
                                    } + " • " + shop.businessCategoryName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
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
                    if (activeTab == AppTab.PRODUCTS && canEdit) {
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
                    }
                },
                snackbarHost = { SnackbarHost(snackbarHostState) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    when (activeTab) {
                        AppTab.PRODUCTS -> ProductsScreen(
                            shop = shop,
                            categories = categories,
                            allProductsCount = allProductsCount,
                            products = filteredProducts,
                            metrics = metrics,
                            searchQuery = searchQuery,
                            selectedCategoryId = selectedCategoryId,
                            stockFilter = stockFilter,
                            isOwnerView = isOwnerView,
                            isPreviewAsSalesman = previewAsSalesman,
                            showGuide = !guideDismissed,
                            strings = strings,
                            lang = lang,
                            onSearchChange = viewModel::setSearchQuery,
                            onCategoryFilterChange = viewModel::setCategoryFilter,
                            onStockFilterChange = viewModel::setStockFilter,
                            onDismissGuide = { onSetGuideDismissed(true) },
                            onExitSalesmanPreview = { viewModel.setPreviewAsSalesman(false) },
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

                        AppTab.STOCK -> StockScreen(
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

                        AppTab.CATEGORIES -> CategoriesScreen(
                            shop = shop,
                            categories = categories,
                            businesses = businesses,
                            isOwnerView = isOwnerView,
                            strings = strings,
                            lang = lang,
                            onAddTemplateCategory = { tmpl ->
                                viewModel.addCategoryFromTemplate(shop.id, tmpl, lang, strings.savedSuccess, strings.errGenericSave)
                            },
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

                        AppTab.SETTINGS -> SettingsScreen(
                            shop = shop,
                            userEmail = user.email,
                            userDisplayName = user.displayName,
                            members = members,
                            lang = lang,
                            themeMode = themeMode,
                            previewAsSalesman = previewAsSalesman,
                            strings = strings,
                            onLanguageChange = { next ->
                                onLanguageChange(next)
                                viewModel.syncLanguagePreference(next)
                            },
                            onThemeChange = onThemeChange,
                            onRenameShop = { newName ->
                                viewModel.renameShop(shop.id, newName, strings.savedSuccess, strings.errGenericSave)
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
                            onSignOut = doSignOut,
                        )
                    }
                }
            }
        }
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
}
