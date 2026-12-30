package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLang
import com.example.data.DailySummaryMetrics
import com.example.data.ProductWithCost
import com.example.data.PurchaseEntry
import com.example.data.SalesMemo
import com.example.data.Shop
import com.example.data.formatDhakaDateTime
import com.example.data.formatNumberForLang
import com.example.data.formatQty
import com.example.data.formatTaka
import com.example.data.paisaToPlainTakaInput
import com.example.data.parseQty
import com.example.data.parseTakaToPaisa
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.i18n.AppStrings
import com.example.ui.print.HtmlPrintHelper

@Composable
fun SalesPurchasesScreen(
    shop: Shop,
    products: List<ProductWithCost>,
    memos: List<SalesMemo>,
    purchases: List<PurchaseEntry>,
    summary: DailySummaryMetrics,
    isOwnerView: Boolean,
    isBusy: Boolean,
    strings: AppStrings,
    lang: AppLang,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onOpenMemoFolder: () -> Unit,
    onAddPurchase: (
        pwc: ProductWithCost,
        quantity: Double,
        unitCostPaisa: Long,
        supplierName: String?,
        paidPaisa: Long,
        note: String?,
        onDone: () -> Unit,
    ) -> Unit,
    onDeletePurchase: (PurchaseEntry) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val canEdit = isOwnerView && !shop.isExpired()
    var innerTab by remember { mutableIntStateOf(0) } // 0 = Sales (Memos), 1 = Purchases
    var showAddPurchase by remember { mutableStateOf(false) }
    var pendingDeletePurchase by remember { mutableStateOf<PurchaseEntry?>(null) }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primary)
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("sp_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.cancel,
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.folderSalesPurchasesTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = shop.shopName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                    )
                }
                if (isOwnerView) {
                    IconButton(
                        onClick = { HtmlPrintHelper.printSalesPurchaseReport(context, shop, memos, purchases, summary, lang) },
                        modifier = Modifier.testTag("sp_print_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Print,
                            contentDescription = strings.printReportBtn,
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (canEdit) {
                ExtendedFloatingActionButton(
                    onClick = {
                        if (innerTab == 0) onOpenMemoFolder()
                        else showAddPurchase = true
                    },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(if (innerTab == 0) strings.memoNewTab else strings.spAddPurchase) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_sp_action"),
                )
            }
        },
    ) { innerPadding ->
        if (!isOwnerView) {
            Box(Modifier.fillMaxSize().padding(innerPadding).padding(24.dp), contentAlignment = Alignment.Center) {
                EmptyStatePanel(Icons.Rounded.Lock, strings.hiddenForSalesman, strings.ownerOnlyHistory)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
        ) {
            // Summary Cards
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(strings.spTodaySales, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f))
                            Text(
                                formatTaka(summary.todaySalesPaisa, lang, false),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(strings.spTodayPurchases, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                formatTaka(summary.todayPurchasePaisa, lang, false),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(strings.ieTodayProfit, fontWeight = FontWeight.SemiBold)
                        Text(
                            formatTaka(summary.todayProfitPaisa, lang, false),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            TabRow(
                selectedTabIndex = innerTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[innerTab]),
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
            ) {
                Tab(
                    selected = innerTab == 0,
                    onClick = { innerTab = 0 },
                    text = {
                        Text(
                            "${strings.spSalesTab} (${formatNumberForLang(memos.size, lang)})",
                            fontWeight = if (innerTab == 0) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                )
                Tab(
                    selected = innerTab == 1,
                    onClick = { innerTab = 1 },
                    text = {
                        Text(
                            "${strings.spPurchasesTab} (${formatNumberForLang(purchases.size, lang)})",
                            fontWeight = if (innerTab == 1) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (innerTab == 0) {
                    if (memos.isEmpty()) {
                        item(key = "sp_empty_sales") {
                            EmptyStatePanel(
                                icon = Icons.Rounded.ReceiptLong,
                                title = strings.spSalesTab,
                                subtitle = strings.memoEmptyHistory,
                                actionLabel = if (canEdit) strings.memoNewTab else null,
                                onAction = if (canEdit) onOpenMemoFolder else null,
                            )
                        }
                    } else {
                        items(memos, key = { it.id }) { memo ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${memo.customerName} • #${memo.memoNumber}", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            formatDhakaDateTime(memo.createdAt, lang),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(formatTaka(memo.totalPaisa, lang, false), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        if (memo.duePaisa > 0L) {
                                            Text("${strings.mfsPayDue}: ${formatTaka(memo.duePaisa, lang, false)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { HtmlPrintHelper.printMemoReceipt(context, shop, memo, lang) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Rounded.Print, contentDescription = strings.memoPrintBtn, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (purchases.isEmpty()) {
                        item(key = "sp_empty_pur") {
                            EmptyStatePanel(
                                icon = Icons.Rounded.ShoppingBag,
                                title = strings.spPurchasesTab,
                                subtitle = strings.spEmptyPurchases,
                            )
                        }
                    } else {
                        items(purchases, key = { it.id }) { pur ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pur.productName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            buildString {
                                                append("${formatQty(pur.quantity, lang)} ${pur.unit}")
                                                if (!pur.supplierName.isNullOrBlank()) append(" • ${pur.supplierName}")
                                                append(" • ${formatDhakaDateTime(pur.createdAt, lang)}")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(formatTaka(pur.totalCostPaisa, lang, false), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        if (pur.duePaisa > 0L) {
                                            Text("${strings.spSupplierDue}: ${formatTaka(pur.duePaisa, lang, false)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    if (canEdit) {
                                        IconButton(onClick = { pendingDeletePurchase = pur }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddPurchase) {
        AddPurchaseDialog(
            products = products,
            isBusy = isBusy,
            strings = strings,
            lang = lang,
            onDismiss = { showAddPurchase = false },
            onSave = { pwc, qty, unitCost, supplier, paid, note ->
                onAddPurchase(pwc, qty, unitCost, supplier, paid, note) {
                    showAddPurchase = false
                }
            },
        )
    }

    val delPur = pendingDeletePurchase
    if (delPur != null) {
        ConfirmDeleteDialog(
            title = strings.delete,
            body = "${delPur.productName} (${formatQty(delPur.quantity, lang)} ${delPur.unit})\n${strings.spDeletePurchaseConfirm}",
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                onDeletePurchase(delPur)
                pendingDeletePurchase = null
            },
            onDismiss = { pendingDeletePurchase = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPurchaseDialog(
    products: List<ProductWithCost>,
    isBusy: Boolean,
    strings: AppStrings,
    lang: AppLang,
    onDismiss: () -> Unit,
    onSave: (ProductWithCost, Double, Long, String?, Long, String?) -> Unit,
) {
    var selected by remember { mutableStateOf(products.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }
    var qtyText by remember { mutableStateOf("10") }
    var unitCostText by remember {
        mutableStateOf(
            selected?.cost?.purchasePricePaisa?.let { paisaToPlainTakaInput(it) }.orEmpty()
        )
    }
    var supplier by remember { mutableStateOf(selected?.product?.supplierName.orEmpty()) }
    var paidText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(strings.spAddPurchase, fontWeight = FontWeight.Bold) },
        text = {
            if (products.isEmpty()) {
                Text(strings.spNoProductsForPurchase)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded },
                    ) {
                        OutlinedTextField(
                            value = selected?.product?.name.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.spSelectProduct) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            products.forEach { pwc ->
                                DropdownMenuItem(
                                    text = { Text("${pwc.product.name} (${formatQty(pwc.product.quantity, lang)} ${pwc.product.unit})") },
                                    onClick = {
                                        selected = pwc
                                        unitCostText = pwc.cost?.purchasePricePaisa?.let { paisaToPlainTakaInput(it) }.orEmpty()
                                        supplier = pwc.product.supplierName.orEmpty()
                                        expanded = false
                                    },
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = { qtyText = it; error = null },
                            label = { Text("${strings.qtyShortLabel} (${selected?.product?.unit.orEmpty()})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = unitCostText,
                            onValueChange = { unitCostText = it; error = null },
                            label = { Text(strings.spUnitCostLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.2f),
                        )
                    }

                    OutlinedTextField(
                        value = supplier,
                        onValueChange = { supplier = it },
                        label = { Text(strings.supplierLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = paidText,
                        onValueChange = { paidText = it; error = null },
                        label = { Text("${strings.mfsPaidNowLabel} (${strings.mfsPayCash})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(strings.mfsNoteLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (error != null) {
                        Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            if (products.isNotEmpty()) {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        val pwc = selected ?: return@Button
                        val qty = parseQty(qtyText)
                        val unitCost = parseTakaToPaisa(unitCostText)
                        if (qty == null || qty <= 0.0) { error = strings.errQtyInvalid; return@Button }
                        if (unitCost == null || unitCost < 0L) { error = strings.errPriceInvalid; return@Button }
                        val total = (qty * unitCost).toLong()
                        val paid = if (paidText.isBlank()) total else (parseTakaToPaisa(paidText) ?: -1L)
                        if (paid < 0L || paid > total) { error = strings.mfsErrPaidExceeds; return@Button }
                        onSave(
                            pwc,
                            qty,
                            unitCost,
                            supplier.trim().takeIf { it.isNotEmpty() },
                            paid,
                            note.trim().takeIf { it.isNotEmpty() },
                        )
                    },
                ) { Text(strings.save) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}
