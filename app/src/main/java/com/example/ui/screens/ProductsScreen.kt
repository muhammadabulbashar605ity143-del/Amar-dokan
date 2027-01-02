package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AdminNotice
import com.example.data.AppLang
import com.example.data.CustomFolder
import com.example.data.DailySummaryMetrics
import com.example.data.MfsMetrics
import com.example.data.Product
import com.example.data.ProductWithCost
import com.example.data.Shop
import com.example.data.ShopCategory
import com.example.data.StockFilter
import com.example.data.formatNumberForLang
import com.example.data.formatQty
import com.example.data.formatTaka
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.HomeNoticeSummaryBanner
import com.example.ui.components.QuickStartGuideCard
import com.example.ui.components.SalesmanPreviewBanner
import com.example.ui.components.StockStatusBadge
import com.example.ui.components.TrialStatusBanner
import com.example.ui.components.categoryIcon
import androidx.compose.ui.graphics.luminance
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.HomeAmber
import com.example.ui.theme.HomeBlue
import com.example.ui.theme.HomeCanvasLight
import com.example.ui.theme.HomeCardBorderLight
import com.example.ui.theme.HomeCoral
import com.example.ui.theme.HomeEmerald
import com.example.ui.theme.HomePurple
import com.example.ui.theme.HomeTeal
import com.example.ui.theme.LocalDokanStatusColors
import com.example.ui.viewmodel.InventoryMetrics
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductsScreen(
    shop: Shop,
    categories: List<ShopCategory>,
    allProductsCount: Int,
    products: List<ProductWithCost>,
    metrics: InventoryMetrics,
    dailySummary: DailySummaryMetrics,
    mfsMetrics: MfsMetrics,
    searchQuery: String,
    selectedCategoryId: String?,
    stockFilter: StockFilter,
    isOwnerView: Boolean,
    isPreviewAsSalesman: Boolean,
    showGuide: Boolean,
    adminNotices: List<AdminNotice> = emptyList(),
    strings: AppStrings,
    lang: AppLang,
    onSearchChange: (String) -> Unit,
    onCategoryFilterChange: (String?) -> Unit,
    onStockFilterChange: (StockFilter) -> Unit,
    onDismissGuide: () -> Unit,
    onExitSalesmanPreview: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenNoticeBoard: () -> Unit,
    onOpenIncomeFolder: () -> Unit,
    onOpenExpenseFolder: () -> Unit,
    onOpenTodayPurchasesFolder: () -> Unit,
    onOpenTodaySalesFolder: () -> Unit,
    onOpenTotalPurchasesFolder: () -> Unit,
    onOpenTotalSalesFolder: () -> Unit,
    onOpenMemoFolder: () -> Unit,
    onOpenMfsFolder: () -> Unit,
    onOpenStockTab: () -> Unit = {},
    customFolders: List<CustomFolder> = emptyList(),
    onOpenCustomFolder: (CustomFolder) -> Unit = {},
    onCreateCustomFolder: () -> Unit = {},
    onAddProduct: () -> Unit,
    onEditProduct: (ProductWithCost) -> Unit,
    onDeleteProduct: (Product) -> Unit,
    onQuickAdjust: (Product) -> Unit,
) {
    val canEdit = isOwnerView && !shop.isExpired()
    var pendingDelete by remember { mutableStateOf<Product?>(null) }
    var showAllFolders by remember { mutableStateOf(false) }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val canvasColor = if (isDark) MaterialTheme.colorScheme.background else HomeCanvasLight

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasColor),
    ) {
        val useDataTable = maxWidth >= 640.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isPreviewAsSalesman) {
                item(key = "preview_banner") {
                    SalesmanPreviewBanner(strings = strings, onExit = onExitSalesmanPreview)
                }
            }

            // 0. Subscription / Trial Banner & Search Bar at the very top above all folders/cards
            item(key = "trial_banner") {
                TrialStatusBanner(shop = shop, strings = strings, onClick = onOpenSubscription)
            }

            item(key = "search_bar") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(strings.searchProductHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_search_input"),
                )
            }

            // 1. Exact Reference 2x2 Summary Metric Cards
            item(key = "ref_summary_grid") {
                HomeSummaryMetricsGrid(
                    dailySummary = dailySummary,
                    mfsMetrics = mfsMetrics,
                    isOwnerView = isOwnerView,
                    strings = strings,
                    lang = lang,
                    onOpenTodaySales = onOpenTodaySalesFolder,
                    onOpenTodayProfit = onOpenIncomeFolder,
                    onOpenDue = onOpenMfsFolder,
                    onOpenExpense = onOpenExpenseFolder,
                )
            }

            // 2. Exact Reference "দ্রুত কাজ" 3x2 Quick Actions Grid
            item(key = "ref_quick_actions") {
                HomeQuickActionsSection(
                    canEdit = canEdit,
                    strings = strings,
                    onToggleMoreFolders = { showAllFolders = !showAllFolders },
                    onNewSale = onOpenMemoFolder,
                    onAddProduct = onAddProduct,
                    onAddExpense = onOpenExpenseFolder,
                    onOpenDueBook = onOpenMfsFolder,
                    onOpenStock = onOpenStockTab,
                    onOpenCustomers = onOpenMfsFolder,
                )
            }

            // 3. Exact Reference "অ্যালার্ট" Section
            item(key = "ref_alerts_section") {
                HomeAlertsSection(
                    lowStockCount = metrics.lowStockCount + metrics.outOfStockCount,
                    dueCustomerCount = mfsMetrics.dueCustomerCount,
                    adminNotices = adminNotices,
                    strings = strings,
                    onViewLowStock = onOpenNoticeBoard,
                    onViewDueCustomers = onOpenMfsFolder,
                    onViewAdminNotices = onOpenNoticeBoard,
                )
            }

            // 3b. Featured Slim MFS & Electricity Bill Folder directly on Home Page
            item(key = "home_featured_mfs_folder") {
                HomeMfsSlimFolderCard(
                    mfsMetrics = mfsMetrics,
                    isOwnerView = isOwnerView,
                    strings = strings,
                    lang = lang,
                    onClick = onOpenMfsFolder,
                )
            }

            // 4. Collapsible Full 8-Folder & Monthly Reports Section (slim compact tiles)
            item(key = "more_folders_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isDark) MaterialTheme.colorScheme.outlineVariant else HomeCardBorderLight,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showAllFolders = !showAllFolders }
                            .testTag("home_more_folders_row"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                                Text(
                                    text = strings.homeMoreFoldersToggle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Icon(
                                imageVector = if (showAllFolders) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showAllFolders,
                        enter = expandVertically(),
                        exit = shrinkVertically(),
                    ) {
                        HomeQuickFoldersGrid(
                            dailySummary = dailySummary,
                            mfsMetrics = mfsMetrics,
                            isOwnerView = isOwnerView,
                            strings = strings,
                            lang = lang,
                            onOpenIncome = onOpenIncomeFolder,
                            onOpenExpense = onOpenExpenseFolder,
                            onOpenTodayPurchases = onOpenTodayPurchasesFolder,
                            onOpenTodaySales = onOpenTodaySalesFolder,
                            onOpenTotalPurchases = onOpenTotalPurchasesFolder,
                            onOpenTotalSales = onOpenTotalSalesFolder,
                            onOpenMemo = onOpenMemoFolder,
                            onOpenMfs = onOpenMfsFolder,
                        )
                    }
                }
            }

            // 4b. Custom Ledger Folders Quick Access (slim & compact, e.g. পারিবারিক খরচ)
            if (isOwnerView) {
                item(key = "home_custom_folders") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isDark) MaterialTheme.colorScheme.outlineVariant else HomeCardBorderLight,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.customFoldersTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = strings.customFolderOpenHomeHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (canEdit) {
                                    FilterChip(
                                        selected = false,
                                        onClick = onCreateCustomFolder,
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text(strings.createCustomFolderBtn, style = MaterialTheme.typography.labelMedium) },
                                        modifier = Modifier.testTag("home_create_custom_folder_chip"),
                                    )
                                }
                            }
                            if (customFolders.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    customFolders.forEach { folder ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { onOpenCustomFolder(folder) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = customFolderIcon(folder.iconKey),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                            },
                                            label = { Text(folder.name, style = MaterialTheme.typography.labelMedium) },
                                            modifier = Modifier.testTag("home_cf_chip_${folder.id}"),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showGuide && isOwnerView) {
                item(key = "guide_card") {
                    QuickStartGuideCard(strings = strings, onDismiss = onDismissGuide)
                }
            }

            // KPI Summary Cards
            item(key = "kpi_row") {
                InventoryKpiGrid(
                    metrics = metrics,
                    isOwnerView = isOwnerView,
                    strings = strings,
                    lang = lang,
                    onFilterClick = onStockFilterChange,
                )
            }

            // Stock Filters + Category Chips
            item(key = "filters") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val filters = listOf(
                            StockFilter.ALL to strings.filterAll,
                            StockFilter.LOW to strings.filterLow,
                            StockFilter.OUT to strings.filterOut,
                            StockFilter.WELL to strings.filterWell,
                        )
                        filters.forEach { (f, label) ->
                            FilterChip(
                                selected = stockFilter == f,
                                onClick = { onStockFilterChange(f) },
                                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                label = { Text(label) },
                                modifier = Modifier.testTag("stock_filter_${f.name.lowercase()}"),
                            )
                        }
                    }

                    if (categories.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = selectedCategoryId == null,
                                onClick = { onCategoryFilterChange(null) },
                                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                                label = { Text(strings.filterAll) },
                            )
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategoryId == cat.id,
                                    onClick = {
                                        onCategoryFilterChange(
                                            if (selectedCategoryId == cat.id) null else cat.id
                                        )
                                    },
                                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    label = { Text(cat.displayName(lang)) },
                                )
                            }
                        }
                    }
                }
            }

            if (products.isEmpty()) {
                item(key = "empty_state") {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Inventory2,
                        title = if (allProductsCount == 0) strings.emptyProductsTitle else strings.emptyFilterTitle,
                        subtitle = if (allProductsCount == 0) strings.emptyProductsSubtitle else strings.searchProductHint,
                        actionLabel = if (allProductsCount == 0 && canEdit) strings.addProduct else null,
                        onAction = if (allProductsCount == 0 && canEdit) onAddProduct else null,
                    )
                }
            } else if (useDataTable) {
                // Desktop / Tablet Data Table Layout
                item(key = "table_container") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            // Header Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(strings.colProduct, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(2.2f))
                                Text(strings.colCategory, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1.2f))
                                Text(strings.colStock, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1.1f))
                                if (isOwnerView) {
                                    Text(strings.colCost, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                }
                                Text(strings.colPrice, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                if (canEdit) {
                                    Text(strings.colActions, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(144.dp))
                                }
                            }
                            HorizontalDivider()
                            products.forEachIndexed { idx, pwc ->
                                val p = pwc.product
                                val cat = categoryMap[p.categoryId]
                                ProductTableRow(
                                    pwc = pwc,
                                    categoryName = cat?.displayName(lang) ?: p.categoryKey,
                                    isOwnerView = isOwnerView,
                                    canEdit = canEdit,
                                    strings = strings,
                                    lang = lang,
                                    onAdjust = { onQuickAdjust(p) },
                                    onEdit = { onEditProduct(pwc) },
                                    onDelete = { pendingDelete = p },
                                )
                                if (idx < products.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                }
                            }
                        }
                    }
                }
            } else {
                // Mobile / Compact Rich Cards
                items(products, key = { it.product.id }) { pwc ->
                    val p = pwc.product
                    val cat = categoryMap[p.categoryId]
                    ProductMobileCard(
                        pwc = pwc,
                        categoryName = cat?.displayName(lang) ?: p.categoryKey,
                        iconKey = cat?.iconKey ?: p.categoryKey,
                        isOwnerView = isOwnerView,
                        canEdit = canEdit,
                        strings = strings,
                        lang = lang,
                        onAdjust = { onQuickAdjust(p) },
                        onEdit = { onEditProduct(pwc) },
                        onDelete = { pendingDelete = p },
                    )
                }
            }
        }
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        ConfirmDeleteDialog(
            title = strings.deleteProductConfirmTitle,
            body = strings.deleteProductConfirmBody(toDelete.name),
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                onDeleteProduct(toDelete)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun HomeMfsSlimFolderCard(
    mfsMetrics: MfsMetrics,
    isOwnerView: Boolean,
    strings: AppStrings,
    lang: AppLang,
    onClick: () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val cardBg = if (isDark) Color(0xFF231618) else Color(0xFFFFF8F8)
    val cardBorder = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.36f else 0.24f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("home_featured_mfs_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = strings.mfsHomeCardTitle,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = strings.mfsHomeCardTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    MfsServiceMiniPill(strings.mfsServiceBkash, Color(0xFFE2136E), isDark)
                    MfsServiceMiniPill(strings.mfsServiceNagad, Color(0xFFEA580C), isDark)
                    MfsServiceMiniPill(strings.mfsServiceRocket, Color(0xFF8B5CF6), isDark)
                    MfsServiceMiniPill(strings.mfsServiceRecharge, HomeBlue, isDark)
                    MfsServiceMiniPill(strings.mfsBillShort, HomeAmber, isDark)
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (isOwnerView) formatTaka(mfsMetrics.totalDuePaisa, lang, false) else "—",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
                Text(
                    text = if (isOwnerView) {
                        "${strings.mfsKpiTotalDue} • ${formatNumberForLang(mfsMetrics.dueCustomerCount, lang)}"
                    } else {
                        strings.hiddenForSalesman
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = strings.mfsOpenFolder,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun MfsServiceMiniPill(label: String, color: Color, isDark: Boolean) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = if (isDark) 0.22f else 0.11f),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) color.copy(alpha = 0.95f) else color,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
        )
    }
}

@Composable
private fun HomeQuickFoldersGrid(
    dailySummary: DailySummaryMetrics,
    mfsMetrics: MfsMetrics,
    isOwnerView: Boolean,
    strings: AppStrings,
    lang: AppLang,
    onOpenIncome: () -> Unit,
    onOpenExpense: () -> Unit,
    onOpenTodayPurchases: () -> Unit,
    onOpenTodaySales: () -> Unit,
    onOpenTotalPurchases: () -> Unit,
    onOpenTotalSales: () -> Unit,
    onOpenMemo: () -> Unit,
    onOpenMfs: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(
            text = strings.foldersSectionTitle,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        // Row 1: Income and Expense
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeFolderCard(
                icon = Icons.Rounded.ArrowDownward,
                title = strings.folderIncomeTitle,
                primaryStat = if (isOwnerView) formatTaka(dailySummary.todayIncomePaisa, lang, false) else "—",
                subStat = if (isOwnerView) "${strings.totalShort}: ${formatTaka(dailySummary.totalIncomePaisa, lang, false)}" else strings.hiddenForSalesman,
                accentColor = HomeEmerald,
                onClick = onOpenIncome,
                modifier = Modifier.weight(1f).testTag("home_folder_income"),
            )
            HomeFolderCard(
                icon = Icons.Rounded.ArrowUpward,
                title = strings.folderExpenseTitle,
                primaryStat = if (isOwnerView) formatTaka(dailySummary.todayExpensePaisa, lang, false) else "—",
                subStat = if (isOwnerView) "${strings.totalShort}: ${formatTaka(dailySummary.totalExpensePaisa, lang, false)}" else strings.hiddenForSalesman,
                accentColor = HomeCoral,
                onClick = onOpenExpense,
                modifier = Modifier.weight(1f).testTag("home_folder_expense"),
            )
        }
        // Row 2: Today's Purchases and Today's Sales
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeFolderCard(
                icon = Icons.Rounded.ShoppingBag,
                title = strings.spTodayPurchases,
                primaryStat = if (isOwnerView) formatTaka(dailySummary.todayPurchasePaisa, lang, false) else "—",
                subStat = if (isOwnerView) "${strings.ieFilterToday}: ${formatNumberForLang(dailySummary.todayPurchaseCount, lang)}" else strings.hiddenForSalesman,
                accentColor = HomeBlue,
                onClick = onOpenTodayPurchases,
                modifier = Modifier.weight(1f).testTag("home_folder_today_purchases"),
            )
            HomeFolderCard(
                icon = Icons.Rounded.ReceiptLong,
                title = strings.spTodaySales,
                primaryStat = if (isOwnerView) formatTaka(dailySummary.todaySalesPaisa, lang, false) else "—",
                subStat = if (isOwnerView) "${strings.ieFilterToday}: ${formatNumberForLang(dailySummary.todayMemoCount, lang)}" else strings.hiddenForSalesman,
                accentColor = HomeTeal,
                onClick = onOpenTodaySales,
                modifier = Modifier.weight(1f).testTag("home_folder_today_sales"),
            )
        }
        // Row 3: Total Purchases and Total Sales
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeFolderCard(
                icon = Icons.Rounded.CalendarMonth,
                title = strings.folderTotalPurchasesTitle,
                primaryStat = if (isOwnerView) formatTaka(dailySummary.totalPurchasePaisa, lang, false) else "—",
                subStat = strings.spTapToPickMonth,
                accentColor = HomeAmber,
                onClick = onOpenTotalPurchases,
                modifier = Modifier.weight(1f).testTag("home_folder_total_purchases"),
            )
            HomeFolderCard(
                icon = Icons.Rounded.CalendarMonth,
                title = strings.folderTotalSalesTitle,
                primaryStat = if (isOwnerView) formatTaka(dailySummary.totalSalesPaisa, lang, false) else "—",
                subStat = strings.spTapToPickMonth,
                accentColor = HomePurple,
                onClick = onOpenTotalSales,
                modifier = Modifier.weight(1f).testTag("home_folder_total_sales"),
            )
        }
        // Row 4: Memo (Receipt) and bKash/Nagad/Bill
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeFolderCard(
                icon = Icons.Rounded.ReceiptLong,
                title = strings.folderMemoTitle,
                primaryStat = if (isOwnerView) formatTaka(dailySummary.todaySalesPaisa, lang, false) else "—",
                subStat = "${strings.ieFilterToday}: ${formatNumberForLang(dailySummary.todayMemoCount, lang)}",
                accentColor = HomeEmerald,
                onClick = onOpenMemo,
                modifier = Modifier.weight(1f).testTag("home_folder_memo"),
            )
            HomeFolderCard(
                icon = Icons.Rounded.Bolt,
                title = strings.folderMfsShortTitle,
                primaryStat = if (isOwnerView) formatTaka(mfsMetrics.totalDuePaisa, lang, false) else "—",
                subStat = if (isOwnerView) "${strings.mfsKpiDueCustomers}: ${formatNumberForLang(mfsMetrics.dueCustomerCount, lang)}" else strings.hiddenForSalesman,
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = onOpenMfs,
                modifier = Modifier.weight(1f).testTag("home_folder_mfs"),
            )
        }
    }
}

@Composable
private fun HomeFolderCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    primaryStat: String,
    subStat: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (isDark) 0.34f else 0.22f)),
        shadowElevation = 1.5.dp,
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accentColor.copy(alpha = if (isDark) 0.22f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(17.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = primaryStat,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subStat,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun InventoryKpiGrid(
    metrics: InventoryMetrics,
    isOwnerView: Boolean,
    strings: AppStrings,
    lang: AppLang,
    onFilterClick: (StockFilter) -> Unit,
) {
    val statusColors = LocalDokanStatusColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KpiMiniCard(
                label = strings.kpiTotalProducts,
                value = formatNumberForLang(metrics.totalItems, lang),
                accent = MaterialTheme.colorScheme.primary,
                container = MaterialTheme.colorScheme.surface,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.42f),
                onClick = { onFilterClick(StockFilter.ALL) },
                modifier = Modifier.weight(1f),
            )
            KpiMiniCard(
                label = strings.kpiLowStock,
                value = formatNumberForLang(metrics.lowStockCount, lang),
                accent = statusColors.lowStock,
                container = MaterialTheme.colorScheme.surface,
                borderColor = statusColors.lowStock.copy(alpha = 0.42f),
                onClick = { onFilterClick(StockFilter.LOW) },
                modifier = Modifier.weight(1f),
            )
            KpiMiniCard(
                label = strings.kpiOutOfStock,
                value = formatNumberForLang(metrics.outOfStockCount, lang),
                accent = statusColors.outOfStock,
                container = MaterialTheme.colorScheme.surface,
                borderColor = statusColors.outOfStock.copy(alpha = 0.42f),
                onClick = { onFilterClick(StockFilter.OUT) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isOwnerView) {
                KpiValueCard(
                    label = strings.kpiStockCostValue,
                    value = formatTaka(metrics.totalCostValuePaisa, lang, showDecimals = false),
                    accentValue = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
            KpiValueCard(
                label = strings.kpiStockSaleValue,
                value = formatTaka(metrics.totalRetailValuePaisa, lang, showDecimals = false),
                accentValue = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    container: androidx.compose.ui.graphics.Color,
    borderColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = container,
        border = BorderStroke(1.2.dp, borderColor),
        shadowElevation = 2.dp,
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = accent.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun KpiValueCard(
    label: String,
    value: String,
    accentValue: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)),
        shadowElevation = 2.dp,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accentValue,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductMobileCard(
    pwc: ProductWithCost,
    categoryName: String,
    iconKey: String,
    isOwnerView: Boolean,
    canEdit: Boolean,
    strings: AppStrings,
    lang: AppLang,
    onAdjust: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val p = pwc.product
    val costPaisa = pwc.cost?.purchasePricePaisa

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_card_${p.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Thumbnail or Category Icon
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!p.photoUri.isNullOrBlank() && File(p.photoUri).exists()) {
                        AsyncImage(
                            model = File(p.photoUri),
                            contentDescription = p.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = categoryIcon(iconKey),
                            contentDescription = p.name,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = p.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(6.dp))
                        StockStatusBadge(
                            lowStock = p.lowStock,
                            outOfStock = p.outOfStock,
                            strings = strings,
                        )
                    }

                    Spacer(Modifier.height(2.dp))
                    val metaParts = buildList {
                        add(categoryName)
                        if (!p.subCategory.isNullOrBlank()) add(p.subCategory)
                        if (!p.skuOrBarcode.isNullOrBlank()) add(p.skuOrBarcode)
                    }
                    Text(
                        text = metaParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (p.extraAttributes.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            p.extraAttributes.entries.take(3).forEach { (_, value) ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column {
                        Text(strings.colStock, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${formatQty(p.quantity, lang)} ${p.unit}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Column {
                        Text(strings.sellingPriceShort, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = formatTaka(p.sellingPricePaisa, lang, showDecimals = false),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (isOwnerView) {
                        Column {
                            Text(strings.purchasePriceShort, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = costPaisa?.let { formatTaka(it, lang, showDecimals = false) } ?: "—",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.align(Alignment.CenterVertically),
                        ) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = strings.hiddenForSalesman,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                strings.hiddenForSalesman,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (canEdit) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onAdjust, modifier = Modifier.testTag("adjust_product_${p.id}")) {
                            Icon(Icons.Rounded.Tune, contentDescription = strings.adjustStock, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_product_${p.id}")) {
                            Icon(Icons.Rounded.Edit, contentDescription = strings.edit, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_product_${p.id}")) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductTableRow(
    pwc: ProductWithCost,
    categoryName: String,
    isOwnerView: Boolean,
    canEdit: Boolean,
    strings: AppStrings,
    lang: AppLang,
    onAdjust: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val p = pwc.product
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(2.2f)) {
            Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!p.skuOrBarcode.isNullOrBlank()) {
                Text(p.skuOrBarcode, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            text = categoryName,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.2f),
        )
        Column(modifier = Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("${formatQty(p.quantity, lang)} ${p.unit}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            StockStatusBadge(lowStock = p.lowStock, outOfStock = p.outOfStock, strings = strings)
        }
        if (isOwnerView) {
            Text(
                text = pwc.cost?.let { formatTaka(it.purchasePricePaisa, lang, showDecimals = false) } ?: "—",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = formatTaka(p.sellingPricePaisa, lang, showDecimals = false),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        if (canEdit) {
            Row(modifier = Modifier.width(144.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onAdjust) {
                    Icon(Icons.Rounded.Tune, contentDescription = strings.adjustStock, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
