package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLang
import com.example.data.MemoItem
import com.example.data.MfsCustomer
import com.example.data.ProductWithCost
import com.example.data.SalesMemo
import com.example.data.Shop
import com.example.data.formatDhakaDateTime
import com.example.data.formatNumberForLang
import com.example.data.formatQty
import com.example.data.formatTaka
import com.example.data.normalizePhoneDigits
import com.example.data.paisaToPlainTakaInput
import com.example.data.parseQty
import com.example.data.parseTakaToPaisa
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.i18n.AppStrings
import com.example.ui.print.HtmlPrintHelper
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

@Composable
fun MemoScreen(
    shop: Shop,
    products: List<ProductWithCost>,
    customers: List<MfsCustomer>,
    memos: List<SalesMemo>,
    isOwnerView: Boolean,
    isBusy: Boolean,
    strings: AppStrings,
    lang: AppLang,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onCreateMemo: (
        customerName: String,
        customerPhone: String?,
        items: List<MemoItem>,
        discountPaisa: Long,
        paidPaisa: Long,
        note: String?,
        onDone: (SalesMemo) -> Unit,
    ) -> Unit,
    onDeleteMemo: (SalesMemo) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val canEdit = isOwnerView && !shop.isExpired()

    var innerTab by remember { mutableIntStateOf(0) } // 0 = New Memo, 1 = History
    val cart = remember { mutableStateListOf<MemoItem>() }

    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var discountText by remember { mutableStateOf("") }
    var payMode by remember { mutableStateOf("cash") } // cash, due, partial
    var paidNowText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    var showScanner by remember { mutableStateOf(false) }
    var showAddItemDialog by remember { mutableStateOf(false) }
    var unknownBarcode by remember { mutableStateOf<String?>(null) }
    var pendingDeleteMemo by remember { mutableStateOf<SalesMemo?>(null) }

    val matchedCustomer = remember(customerName, customerPhone, customers) {
        val cleanName = customerName.trim()
        val phoneDigits = normalizePhoneDigits(customerPhone)
        if (cleanName.isEmpty() && phoneDigits.length < 6) null
        else customers.firstOrNull { cust ->
            val custDigits = cust.phone?.let { normalizePhoneDigits(it) }.orEmpty()
            (phoneDigits.length >= 6 && custDigits == phoneDigits) ||
                (cleanName.isNotEmpty() && cust.name.trim().equals(cleanName, ignoreCase = true))
        }
    }
    val previousDuePaisa = matchedCustomer?.totalDuePaisa ?: 0L

    val subtotalPaisa = cart.sumOf { it.lineTotalPaisa }
    val discountPaisa = (parseTakaToPaisa(discountText) ?: 0L).coerceIn(0L, subtotalPaisa)
    val netTotalPaisa = (subtotalPaisa - discountPaisa).coerceAtLeast(0L)
    val paidPaisa = when (payMode) {
        "cash" -> netTotalPaisa
        "due" -> 0L
        else -> (parseTakaToPaisa(paidNowText) ?: 0L).coerceIn(0L, netTotalPaisa)
    }
    val currentDuePaisa = (netTotalPaisa - paidPaisa).coerceAtLeast(0L)
    val grandTotalWithPrev = netTotalPaisa + previousDuePaisa
    val autoNewTotalDue = previousDuePaisa + currentDuePaisa

    fun addOrIncrementProduct(pwc: ProductWithCost) {
        val p = pwc.product
        val unitCost = pwc.cost?.weightedAvgCostPaisa ?: pwc.cost?.purchasePricePaisa ?: 0L
        val idx = cart.indexOfFirst { it.productId.isNotBlank() && it.productId == p.id }
        if (idx >= 0) {
            val old = cart[idx]
            val newQty = old.quantity + 1.0
            cart[idx] = old.copy(
                quantity = newQty,
                lineTotalPaisa = (old.unitPricePaisa * newQty).roundToLong(),
            )
        } else {
            cart.add(
                MemoItem(
                    productId = p.id,
                    name = p.name,
                    unit = p.unit,
                    quantity = 1.0,
                    unitPricePaisa = p.sellingPricePaisa,
                    costPricePaisa = unitCost,
                    lineTotalPaisa = p.sellingPricePaisa,
                )
            )
        }
        formError = null
        scope.launch { snackbarHostState.showSnackbar(strings.scanAddedToast(p.name)) }
    }

    fun submitMemo(shouldPrint: Boolean) {
        if (cart.isEmpty()) {
            formError = strings.memoEmptyCart
            return
        }
        val finalName = customerName.trim().ifEmpty { strings.memoWalkInDefault }
        val finalPhone = customerPhone.trim().takeIf { it.isNotEmpty() }
        if (payMode == "due" && customerName.trim().isEmpty()) {
            formError = strings.errNameRequired
            return
        }
        val paidToSend = when (payMode) {
            "cash" -> netTotalPaisa
            "due" -> 0L
            else -> {
                val p = parseTakaToPaisa(paidNowText)
                if (p == null || p < 0L) {
                    formError = strings.errPriceInvalid
                    return
                }
                if (p > netTotalPaisa) {
                    formError = strings.mfsErrPaidExceeds
                    return
                }
                p
            }
        }
        onCreateMemo(
            finalName,
            finalPhone,
            cart.toList(),
            discountPaisa,
            paidToSend,
            noteText.trim().takeIf { it.isNotEmpty() },
        ) { savedMemo ->
            if (shouldPrint) {
                HtmlPrintHelper.printMemoReceipt(context, shop, savedMemo, lang)
            }
            cart.clear()
            customerName = ""
            customerPhone = ""
            discountText = ""
            paidNowText = ""
            noteText = ""
            payMode = "cash"
            formError = null
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primary)
                    .statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("memo_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.cancel,
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = strings.folderMemoTitle,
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
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (!isOwnerView) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                EmptyStatePanel(
                    icon = Icons.Rounded.Lock,
                    title = strings.hiddenForSalesman,
                    subtitle = strings.ownerOnlyHistory,
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
        ) {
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
                    text = { Text(strings.memoNewTab, fontWeight = if (innerTab == 0) FontWeight.Bold else FontWeight.Medium) },
                    modifier = Modifier.testTag("memo_tab_new"),
                )
                Tab(
                    selected = innerTab == 1,
                    onClick = { innerTab = 1 },
                    text = {
                        Text(
                            "${strings.memoHistoryTab} (${formatNumberForLang(memos.size, lang)})",
                            fontWeight = if (innerTab == 1) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                    modifier = Modifier.testTag("memo_tab_history"),
                )
            }

            if (innerTab == 0) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Action buttons: Scan Barcode & Manual Add
                    item(key = "memo_actions") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { showScanner = true },
                                enabled = canEdit,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("memo_scan_button"),
                            ) {
                                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.memoScanBarcodeBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { showAddItemDialog = true },
                                enabled = canEdit,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("memo_manual_add_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.memoAddManualBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    // Customer Selector + Previous Due Badge
                    item(key = "memo_customer") {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (customers.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        customers.take(10).forEach { cust ->
                                            val isSelected = matchedCustomer?.id == cust.id
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    customerName = cust.name
                                                    customerPhone = cust.phone.orEmpty()
                                                    formError = null
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                                ),
                                                label = {
                                                    Text(
                                                        if (cust.totalDuePaisa > 0L)
                                                            "${cust.name} (${formatTaka(cust.totalDuePaisa, lang, false)})"
                                                        else cust.name,
                                                        maxLines = 1,
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = customerName,
                                        onValueChange = { customerName = it; formError = null },
                                        label = { Text(strings.memoCustomerOptionalHint, maxLines = 1) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1.2f).testTag("memo_customer_name"),
                                    )
                                    OutlinedTextField(
                                        value = customerPhone,
                                        onValueChange = { customerPhone = it },
                                        label = { Text(strings.mfsCustomerPhoneLabel, maxLines = 1) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (previousDuePaisa > 0L) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                strings.previousDueLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Text(
                                                formatTaka(previousDuePaisa, lang, false),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Cart Items
                    if (cart.isEmpty()) {
                        item(key = "memo_empty_cart") {
                            EmptyStatePanel(
                                icon = Icons.Rounded.ReceiptLong,
                                title = strings.folderMemoTitle,
                                subtitle = strings.memoEmptyCart,
                            )
                        }
                    } else {
                        itemsIndexed(cart, key = { index, item -> "${item.productId}_${item.name}_$index" }) { index, item ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${formatTaka(item.unitPricePaisa, lang, false)} / ${item.unit}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    // Quantity stepper (48dp touch targets)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                if (item.quantity <= 1.0) {
                                                    cart.removeAt(index)
                                                } else {
                                                    val nq = (item.quantity - 1.0).coerceAtLeast(1.0)
                                                    cart[index] = item.copy(
                                                        quantity = nq,
                                                        lineTotalPaisa = (item.unitPricePaisa * nq).roundToLong(),
                                                    )
                                                }
                                            },
                                        ) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "-", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        Text(
                                            text = formatQty(item.quantity, lang),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        IconButton(
                                            onClick = {
                                                val nq = item.quantity + 1.0
                                                cart[index] = item.copy(
                                                    quantity = nq,
                                                    lineTotalPaisa = (item.unitPricePaisa * nq).roundToLong(),
                                                )
                                            },
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "+", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = formatTaka(item.lineTotalPaisa, lang, false),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        IconButton(onClick = { cart.removeAt(index) }) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = strings.delete,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Totals & Payment Panel
                        item(key = "memo_totals") {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(strings.memoSubtotal, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(formatTaka(subtotalPaisa, lang, false), fontWeight = FontWeight.SemiBold)
                                    }
                                    OutlinedTextField(
                                        value = discountText,
                                        onValueChange = { discountText = it },
                                        label = { Text(strings.memoDiscountLabel) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    HorizontalDivider()
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(strings.memoNetTotal, fontWeight = FontWeight.Bold)
                                        Text(
                                            formatTaka(netTotalPaisa, lang, false),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    if (previousDuePaisa > 0L) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(strings.memoGrandTotalWithPrev, color = MaterialTheme.colorScheme.primary)
                                            Text(
                                                formatTaka(grandTotalWithPrev, lang, false),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }

                                    // Payment Mode
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(
                                            "cash" to strings.mfsPayCash,
                                            "due" to strings.mfsPayDue,
                                            "partial" to strings.mfsPayPartial,
                                        ).forEach { (mode, label) ->
                                            FilterChip(
                                                selected = payMode == mode,
                                                onClick = { payMode = mode; formError = null },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                                ),
                                                label = { Text(label) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }

                                    if (payMode == "partial") {
                                        OutlinedTextField(
                                            value = paidNowText,
                                            onValueChange = { paidNowText = it; formError = null },
                                            label = { Text(strings.mfsPaidNowLabel) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }

                                    if (currentDuePaisa > 0L || previousDuePaisa > 0L) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    strings.autoTotalDueLabel,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                Text(
                                                    formatTaka(autoNewTotalDue, lang, false),
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = noteText,
                                        onValueChange = { noteText = it },
                                        label = { Text(strings.mfsNoteLabel) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    if (formError != null) {
                                        Text(formError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { submitMemo(shouldPrint = false) },
                                            enabled = canEdit && !isBusy,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).height(50.dp).testTag("memo_save_only_button"),
                                        ) {
                                            Text(strings.memoSaveOnlyBtn, maxLines = 1)
                                        }
                                        Button(
                                            onClick = { submitMemo(shouldPrint = true) },
                                            enabled = canEdit && !isBusy,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                            modifier = Modifier.weight(1.4f).height(50.dp).testTag("memo_save_print_button"),
                                        ) {
                                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.memoSaveAndPrintBtn, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Memo History Tab
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (memos.isEmpty()) {
                        item(key = "memo_empty_hist") {
                            EmptyStatePanel(
                                icon = Icons.Rounded.ReceiptLong,
                                title = strings.memoHistoryTab,
                                subtitle = strings.memoEmptyHistory,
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
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${memo.customerName} • #${memo.memoNumber}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = formatDhakaDateTime(memo.createdAt, lang) + " • ${formatNumberForLang(memo.items.size, lang)} item(s)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            text = formatTaka(memo.totalPaisa, lang, false),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${strings.mfsPayCash}: ${formatTaka(memo.paidPaisa, lang, false)}  •  ${strings.mfsPayDue}: ${formatTaka(memo.duePaisa, lang, false)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (memo.duePaisa > 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Row {
                                            OutlinedButton(
                                                onClick = { HtmlPrintHelper.printMemoReceipt(context, shop, memo, lang) },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            ) {
                                                Icon(Icons.Rounded.Print, contentDescription = strings.memoPrintBtn, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.memoPrintBtn, maxLines = 1)
                                            }
                                            if (canEdit) {
                                                IconButton(onClick = { pendingDeleteMemo = memo }) {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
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
        }
    }

    if (showScanner) {
        BarcodeScannerDialog(
            strings = strings,
            onDismiss = { showScanner = false },
            onBarcodeScanned = { code ->
                val match = products.firstOrNull {
                    it.product.skuOrBarcode?.trim()?.equals(code, ignoreCase = true) == true
                }
                if (match != null) {
                    addOrIncrementProduct(match)
                } else {
                    showScanner = false
                    unknownBarcode = code
                }
            },
        )
    }

    if (showAddItemDialog) {
        AddMemoItemDialog(
            products = products,
            strings = strings,
            lang = lang,
            onDismiss = { showAddItemDialog = false },
            onAddExisting = { pwc ->
                addOrIncrementProduct(pwc)
                showAddItemDialog = false
            },
            onAddCustom = { item ->
                cart.add(item)
                formError = null
                showAddItemDialog = false
            },
        )
    }

    val unkCode = unknownBarcode
    if (unkCode != null) {
        AlertDialog(
            onDismissRequest = { unknownBarcode = null },
            title = { Text(strings.scanUnknownTitle(unkCode), fontWeight = FontWeight.Bold) },
            text = { Text(strings.scanUnknownSubtitle) },
            confirmButton = {
                Button(onClick = {
                    unknownBarcode = null
                    showAddItemDialog = true
                }) { Text(strings.scanAddManually) }
            },
            dismissButton = {
                TextButton(onClick = { unknownBarcode = null }) { Text(strings.cancel) }
            },
        )
    }

    val delMemo = pendingDeleteMemo
    if (delMemo != null) {
        ConfirmDeleteDialog(
            title = strings.delete,
            body = "#${delMemo.memoNumber} • ${delMemo.customerName}\n${strings.memoCancelConfirm}",
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                onDeleteMemo(delMemo)
                pendingDeleteMemo = null
            },
            onDismiss = { pendingDeleteMemo = null },
        )
    }
}

@Composable
private fun AddMemoItemDialog(
    products: List<ProductWithCost>,
    strings: AppStrings,
    lang: AppLang,
    onDismiss: () -> Unit,
    onAddExisting: (ProductWithCost) -> Unit,
    onAddCustom: (MemoItem) -> Unit,
) {
    var mode by remember { mutableIntStateOf(if (products.isNotEmpty()) 0 else 1) } // 0 = pick, 1 = custom
    var search by remember { mutableStateOf("") }
    var customName by remember { mutableStateOf("") }
    var customPrice by remember { mutableStateOf("") }
    var customQty by remember { mutableStateOf("1") }
    var customUnit by remember { mutableStateOf(if (lang == AppLang.BN) "পিস" else "pcs") }
    var err by remember { mutableStateOf<String?>(null) }

    val filtered = remember(products, search) {
        val q = search.trim().lowercase()
        products.filter {
            q.isEmpty() ||
                it.product.name.lowercase().contains(q) ||
                (it.product.skuOrBarcode?.lowercase()?.contains(q) == true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.memoAddManualBtn, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        label = { Text(strings.memoPickProductTab) },
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        label = { Text(strings.memoCustomItemTab) },
                        modifier = Modifier.weight(1f),
                    )
                }

                if (mode == 0) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text(strings.searchProductHint, maxLines = 1) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (search.isNotEmpty()) {
                                IconButton(onClick = { search = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filtered, key = { it.product.id }) { pwc ->
                            val p = pwc.product
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth().clickable { onAddExisting(pwc) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(p.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${formatQty(p.quantity, lang)} ${p.unit}" + (p.skuOrBarcode?.let { " • $it" } ?: ""),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        formatTaka(p.sellingPricePaisa, lang, false),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it; err = null },
                        label = { Text(strings.itemNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customPrice,
                            onValueChange = { customPrice = it; err = null },
                            label = { Text(strings.unitPriceLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.2f),
                        )
                        OutlinedTextField(
                            value = customQty,
                            onValueChange = { customQty = it; err = null },
                            label = { Text(strings.qtyShortLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.8f),
                        )
                    }
                    OutlinedTextField(
                        value = customUnit,
                        onValueChange = { customUnit = it },
                        label = { Text(strings.unitLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (err != null) {
                        Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            if (mode == 1) {
                Button(onClick = {
                    val name = customName.trim()
                    val price = parseTakaToPaisa(customPrice)
                    val qty = parseQty(customQty)
                    if (name.isEmpty()) { err = strings.errNameRequired; return@Button }
                    if (price == null || price < 0L) { err = strings.errPriceInvalid; return@Button }
                    if (qty == null || qty <= 0.0) { err = strings.errQtyInvalid; return@Button }
                    onAddCustom(
                        MemoItem(
                            productId = "",
                            name = name,
                            unit = customUnit.trim().ifEmpty { "পিস" },
                            quantity = qty,
                            unitPricePaisa = price,
                            costPricePaisa = 0L,
                            lineTotalPaisa = (price * qty).roundToLong(),
                        )
                    )
                }) { Text(strings.addToShop) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}
