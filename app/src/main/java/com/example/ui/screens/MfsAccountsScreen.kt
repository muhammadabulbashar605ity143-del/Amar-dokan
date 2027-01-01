package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.MfsCustomer
import com.example.data.MfsEntry
import com.example.data.MfsMetrics
import com.example.data.Shop
import com.example.data.formatDhakaDateTime
import com.example.data.formatNumberForLang
import com.example.data.formatTaka
import com.example.data.normalizePhoneDigits
import com.example.data.paisaToPlainTakaInput
import com.example.data.parseTakaToPaisa
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.i18n.AppStrings
import com.example.ui.print.HtmlPrintHelper

@Composable
fun MfsAccountsScreen(
    shop: Shop,
    customers: List<MfsCustomer>,
    entries: List<MfsEntry>,
    metrics: MfsMetrics,
    isOwnerView: Boolean,
    isBusy: Boolean,
    strings: AppStrings,
    lang: AppLang,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onAddEntry: (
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
        onDone: () -> Unit,
    ) -> Unit,
    onCollectDue: (
        customer: MfsCustomer,
        collectPaisa: Long,
        note: String?,
        onDone: () -> Unit,
    ) -> Unit,
    onAddCustomer: (
        name: String,
        phone: String?,
        previousDuePaisa: Long,
        note: String?,
        onDone: () -> Unit,
    ) -> Unit,
    onDeleteEntry: (MfsEntry) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val canEdit = isOwnerView && !shop.isExpired()
    var innerTab by remember { mutableIntStateOf(0) } // 0 = Transactions, 1 = Due Customers
    var serviceFilter by remember { mutableStateOf("all") }
    var customerSearch by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var ledgerCustomer by remember { mutableStateOf<MfsCustomer?>(null) }
    var prefillCustomer by remember { mutableStateOf<MfsCustomer?>(null) }
    var collectTarget by remember { mutableStateOf<MfsCustomer?>(null) }
    var pendingDeleteEntry by remember { mutableStateOf<MfsEntry?>(null) }

    val filteredEntries = remember(entries, serviceFilter) {
        if (serviceFilter == "all") entries
        else entries.filter { it.service == serviceFilter }
    }

    val filteredCustomers = remember(customers, customerSearch) {
        val q = customerSearch.trim().lowercase()
        customers.filter { c ->
            q.isEmpty() ||
                c.name.lowercase().contains(q) ||
                (c.phone?.contains(q) == true)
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
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("mfs_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.cancel,
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = strings.mfsFolderTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${shop.shopName} • ${strings.mfsFolderSubtitle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
                        prefillCustomer = null
                        showAddDialog = true
                    },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(strings.mfsAddEntry) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_mfs_entry"),
                )
            }
        },
    ) { innerPadding ->
        if (!isOwnerView) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                EmptyStatePanel(
                    icon = Icons.Rounded.Lock,
                    title = strings.hiddenForSalesman,
                    subtitle = strings.mfsOwnerOnlyNote,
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
            // Summary KPIs
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MfsKpiCard(
                        label = strings.mfsKpiTotalDue,
                        value = formatTaka(metrics.totalDuePaisa, lang, showDecimals = false),
                        container = MaterialTheme.colorScheme.primary,
                        content = MaterialTheme.colorScheme.onPrimary,
                        border = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    MfsKpiCard(
                        label = strings.mfsKpiDueCustomers,
                        value = formatNumberForLang(metrics.dueCustomerCount, lang),
                        container = MaterialTheme.colorScheme.surface,
                        content = MaterialTheme.colorScheme.primary,
                        border = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MfsKpiCard(
                        label = strings.mfsKpiVolume,
                        value = formatTaka(metrics.totalVolumePaisa, lang, showDecimals = false),
                        container = MaterialTheme.colorScheme.surface,
                        content = MaterialTheme.colorScheme.onSurface,
                        border = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.weight(1f),
                    )
                    MfsKpiCard(
                        label = strings.mfsKpiCommission,
                        value = formatTaka(metrics.totalCommissionPaisa, lang, showDecimals = false),
                        container = MaterialTheme.colorScheme.surfaceContainerLow,
                        content = MaterialTheme.colorScheme.primary,
                        border = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Inner Red & White Tab Bar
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
                            text = "${strings.mfsTransactionsTab} (${formatNumberForLang(entries.size, lang)})",
                            fontWeight = if (innerTab == 0) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    },
                    modifier = Modifier.testTag("mfs_tab_transactions"),
                )
                Tab(
                    selected = innerTab == 1,
                    onClick = { innerTab = 1 },
                    text = {
                        Text(
                            text = "${strings.mfsDueCustomersTab} (${formatNumberForLang(metrics.dueCustomerCount, lang)})",
                            fontWeight = if (innerTab == 1) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    },
                    modifier = Modifier.testTag("mfs_tab_customers"),
                )
            }

            if (innerTab == 0) {
                // Service Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val filters = listOf(
                        "all" to strings.filterAll,
                        "bkash" to strings.mfsServiceBkash,
                        "nagad" to strings.mfsServiceNagad,
                        "rocket" to strings.mfsServiceRocket,
                        "recharge" to strings.mfsServiceRecharge,
                        "electricity_bill" to strings.mfsServiceElectricityBill,
                        "collection" to strings.mfsServiceCollection,
                        "memo" to strings.mfsServiceLabel("memo"),
                        "opening" to strings.mfsServiceLabel("opening"),
                    )
                    filters.forEach { (key, label) ->
                        FilterChip(
                            selected = serviceFilter == key,
                            onClick = { serviceFilter = key },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            label = { Text(label) },
                            modifier = Modifier.testTag("mfs_filter_$key"),
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (filteredEntries.isEmpty()) {
                        item(key = "mfs_empty_entries") {
                            EmptyStatePanel(
                                icon = Icons.Rounded.AccountBalanceWallet,
                                title = strings.mfsFolderTitle,
                                subtitle = strings.mfsEmptyEntries,
                                actionLabel = if (canEdit) strings.mfsAddEntry else null,
                                onAction = if (canEdit) {
                                    {
                                        prefillCustomer = null
                                        showAddDialog = true
                                    }
                                } else null,
                            )
                        }
                    } else {
                        items(filteredEntries, key = { it.id }) { entry ->
                            MfsEntryCard(
                                entry = entry,
                                canEdit = canEdit,
                                strings = strings,
                                lang = lang,
                                onDelete = { pendingDeleteEntry = entry },
                            )
                        }
                    }
                }
            } else {
                // Due Customers Search & Add Customer with Previous Due
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = customerSearch,
                        onValueChange = { customerSearch = it },
                        placeholder = { Text(strings.mfsSearchCustomerHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (customerSearch.isNotEmpty()) {
                                IconButton(onClick = { customerSearch = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mfs_customer_search"),
                    )
                    if (canEdit) {
                        Button(
                            onClick = { showAddCustomerDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                            modifier = Modifier.testTag("mfs_add_customer_button"),
                        ) {
                            Text(strings.addCustomerBtn, maxLines = 1)
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (filteredCustomers.isEmpty()) {
                        item(key = "mfs_empty_customers") {
                            EmptyStatePanel(
                                icon = Icons.Rounded.Person,
                                title = strings.mfsDueCustomersTab,
                                subtitle = strings.mfsEmptyCustomers,
                                actionLabel = if (canEdit) strings.addCustomerBtn else null,
                                onAction = if (canEdit) { { showAddCustomerDialog = true } } else null,
                            )
                        }
                    } else {
                        items(filteredCustomers, key = { it.id }) { customer ->
                            MfsCustomerCard(
                                customer = customer,
                                canEdit = canEdit,
                                strings = strings,
                                lang = lang,
                                onOpenLedger = { ledgerCustomer = customer },
                                onCollect = { collectTarget = customer },
                                onNewTx = {
                                    prefillCustomer = customer
                                    showAddDialog = true
                                },
                                onSmsReminder = {
                                    val msg = strings.dueReminderText(
                                        shopName = shop.shopName,
                                        customerName = customer.name,
                                        dueFormatted = formatTaka(customer.totalDuePaisa, lang, showDecimals = false),
                                    )
                                    launchSmsReminder(context, customer.phone.orEmpty(), msg)
                                },
                                onWhatsAppReminder = {
                                    val msg = strings.dueReminderText(
                                        shopName = shop.shopName,
                                        customerName = customer.name,
                                        dueFormatted = formatTaka(customer.totalDuePaisa, lang, showDecimals = false),
                                    )
                                    launchWhatsAppReminder(context, customer.phone.orEmpty(), msg)
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddMfsEntryDialog(
            customers = customers,
            prefillCustomer = prefillCustomer,
            isBusy = isBusy,
            strings = strings,
            lang = lang,
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, service, type, amount, comm, paid, due, trxId, note ->
                onAddEntry(name, phone, service, type, amount, comm, paid, due, trxId, note) {
                    showAddDialog = false
                }
            },
        )
    }

    val dueCust = collectTarget
    if (dueCust != null) {
        CollectDueDialog(
            customer = dueCust,
            isBusy = isBusy,
            strings = strings,
            lang = lang,
            onDismiss = { collectTarget = null },
            onConfirm = { collectPaisa, note ->
                onCollectDue(dueCust, collectPaisa, note) {
                    collectTarget = null
                }
            },
        )
    }

    val delEntry = pendingDeleteEntry
    if (delEntry != null) {
        ConfirmDeleteDialog(
            title = strings.delete,
            body = "${strings.mfsServiceLabel(delEntry.service)} • ${delEntry.customerName} (${formatTaka(delEntry.amountPaisa, lang, showDecimals = false)})\n${strings.mfsDeleteEntryConfirm}",
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                onDeleteEntry(delEntry)
                pendingDeleteEntry = null
            },
            onDismiss = { pendingDeleteEntry = null },
        )
    }

    if (showAddCustomerDialog) {
        AddCustomerWithPrevDueDialog(
            isBusy = isBusy,
            strings = strings,
            onDismiss = { showAddCustomerDialog = false },
            onSave = { name, phone, prevDuePaisa, note ->
                onAddCustomer(name, phone, prevDuePaisa, note) {
                    showAddCustomerDialog = false
                }
            },
        )
    }

    val ledCust = ledgerCustomer
    if (ledCust != null) {
        val custEntries = remember(entries, ledCust) {
            entries.filter {
                it.customerId == ledCust.id ||
                    it.customerName.trim().equals(ledCust.name.trim(), ignoreCase = true)
            }.sortedBy { it.createdAt?.toDate()?.time ?: 0L }
        }
        CustomerLedgerDialog(
            customer = ledCust,
            entries = custEntries,
            strings = strings,
            lang = lang,
            onPrint = {
                HtmlPrintHelper.printCustomerLedger(context, shop, ledCust, custEntries, lang)
            },
            onDismiss = { ledgerCustomer = null },
        )
    }
}

@Composable
private fun MfsKpiCard(
    label: String,
    value: String,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    border: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = container,
        border = BorderStroke(1.dp, border),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = content.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = content,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MfsEntryCard(
    entry: MfsEntry,
    canEdit: Boolean,
    strings: AppStrings,
    lang: AppLang,
    onDelete: () -> Unit,
) {
    val isCollection = entry.entryType == "due_payment"
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (entry.duePaisa > 0L) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCollection) MaterialTheme.colorScheme.surfaceContainerHigh
                            else MaterialTheme.colorScheme.primaryContainer
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when (entry.service) {
                            "recharge" -> Icons.Rounded.PhoneAndroid
                            "electricity_bill" -> Icons.Rounded.Bolt
                            "collection" -> Icons.Rounded.Payments
                            else -> Icons.Rounded.AccountBalanceWallet
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = entry.customerName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = strings.mfsServiceLabel(entry.service),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    val meta = buildList {
                        add(strings.mfsEntryTypeLabel(entry.entryType))
                        if (!entry.customerPhone.isNullOrBlank()) add(entry.customerPhone)
                        if (!entry.trxId.isNullOrBlank()) add("Trx: ${entry.trxId}")
                    }
                    Text(
                        text = meta.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatTaka(entry.amountPaisa, lang, showDecimals = false),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (entry.commissionPaisa > 0L) {
                        Text(
                            text = "+${formatTaka(entry.commissionPaisa, lang, showDecimals = false)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (!isCollection && entry.duePaisa > 0L) {
                        Text(
                            text = "${strings.mfsPayDue}: ${formatTaka(entry.duePaisa, lang, showDecimals = false)}  •  ${strings.mfsPayCash}: ${formatTaka(entry.paidPaisa, lang, showDecimals = false)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = buildString {
                            append(formatDhakaDateTime(entry.createdAt, lang))
                            if (!entry.note.isNullOrBlank()) append(" • ${entry.note}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (canEdit) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.delete,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MfsCustomerCard(
    customer: MfsCustomer,
    canEdit: Boolean,
    strings: AppStrings,
    lang: AppLang,
    onOpenLedger: () -> Unit,
    onCollect: () -> Unit,
    onNewTx: () -> Unit,
    onSmsReminder: () -> Unit,
    onWhatsAppReminder: () -> Unit,
) {
    val hasDue = customer.totalDuePaisa > 0L
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (hasDue) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customer.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val sub = buildList {
                        if (!customer.phone.isNullOrBlank()) add(customer.phone)
                        add("${strings.mfsTransactionsTab}: ${formatNumberForLang(customer.transactionCount, lang)}")
                    }
                    Text(
                        text = sub.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (hasDue) strings.mfsPayDue else strings.mfsServiceCollection,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasDue) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatTaka(customer.totalDuePaisa, lang, showDecimals = false),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (hasDue) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenLedger,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("customer_ledger_${customer.id}"),
                ) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = strings.ledgerBtn, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.ledgerBtn, maxLines = 1)
                }
                if (canEdit && hasDue) {
                    Button(
                        onClick = onCollect,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.mfsCollectDueButton, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onSmsReminder,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Rounded.Sms, contentDescription = strings.mfsSmsReminder, modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(
                        onClick = onWhatsAppReminder,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = strings.mfsWhatsAppReminder, modifier = Modifier.size(16.dp))
                    }
                } else if (canEdit) {
                    OutlinedButton(
                        onClick = onNewTx,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.mfsAddEntry, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddCustomerWithPrevDueDialog(
    isBusy: Boolean,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String?, previousDuePaisa: Long, note: String?) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var prevDueText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(strings.addCustomerDialogTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text(strings.mfsCustomerNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("add_cust_name_input"),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(strings.mfsCustomerPhoneLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = prevDueText,
                    onValueChange = { prevDueText = it; error = null },
                    label = { Text(strings.previousDueLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("add_cust_prev_due_input"),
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
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isEmpty()) { error = strings.errNameRequired; return@Button }
                    val prevDue = if (prevDueText.isBlank()) 0L else (parseTakaToPaisa(prevDueText) ?: -1L)
                    if (prevDue < 0L) { error = strings.errPriceInvalid; return@Button }
                    onSave(cleanName, phone.trim().takeIf { it.isNotEmpty() }, prevDue, note.trim().takeIf { it.isNotEmpty() })
                },
                modifier = Modifier.testTag("add_cust_save_button"),
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

@Composable
private fun CustomerLedgerDialog(
    customer: MfsCustomer,
    entries: List<MfsEntry>,
    strings: AppStrings,
    lang: AppLang,
    onPrint: () -> Unit,
    onDismiss: () -> Unit,
) {
    val rowsWithBalance = remember(entries) {
        var bal = 0L
        entries.map { e ->
            val delta = if (e.entryType == "due_payment") -e.amountPaisa else e.duePaisa
            bal = (bal + delta).coerceAtLeast(0L)
            e to bal
        }.reversed()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(customer.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${strings.mfsKpiTotalDue}: ${formatTaka(customer.totalDuePaisa, lang, false)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        text = {
            if (rowsWithBalance.isEmpty()) {
                Text(strings.noLedgerEntries, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(
                    modifier = Modifier.height(320.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(rowsWithBalance, key = { it.first.id }) { (e, bal) ->
                        val isPay = e.entryType == "due_payment"
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${strings.mfsServiceLabel(e.service)} • ${strings.mfsEntryTypeLabel(e.entryType)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        formatDhakaDateTime(e.createdAt, lang) + (e.note?.let { " • $it" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (isPay) "-${formatTaka(e.amountPaisa, lang, false)}"
                                        else if (e.duePaisa > 0L) "+${formatTaka(e.duePaisa, lang, false)}"
                                        else formatTaka(e.amountPaisa, lang, false),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPay) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        "${strings.runningBalanceLabel}: ${formatTaka(bal, lang, false)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onPrint,
                modifier = Modifier.testTag("ledger_print_button"),
            ) {
                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.printLedgerBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddMfsEntryDialog(
    customers: List<MfsCustomer>,
    prefillCustomer: MfsCustomer?,
    isBusy: Boolean,
    strings: AppStrings,
    lang: AppLang,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        phone: String?,
        service: String,
        entryType: String,
        amountPaisa: Long,
        commPaisa: Long,
        paidPaisa: Long,
        duePaisa: Long,
        trxId: String?,
        note: String?,
    ) -> Unit,
) {
    var service by remember { mutableStateOf("bkash") }
    var entryType by remember { mutableStateOf("cash_in") }
    var name by remember { mutableStateOf(prefillCustomer?.name.orEmpty()) }
    var phone by remember { mutableStateOf(prefillCustomer?.phone.orEmpty()) }
    var amountText by remember { mutableStateOf("") }
    var commText by remember { mutableStateOf("") }
    var payMode by remember { mutableStateOf("cash") } // cash, due, partial
    var paidNowText by remember { mutableStateOf("") }
    var trxId by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var billProvider by remember { mutableStateOf("") }
    var meterNo by remember { mutableStateOf("") }
    var billMonth by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(strings.mfsAddEntry, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Service selector
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("bkash", "nagad", "rocket", "recharge", "electricity_bill").forEach { svc ->
                        FilterChip(
                            selected = service == svc,
                            onClick = {
                                service = svc
                                when (svc) {
                                    "recharge" -> entryType = "recharge"
                                    "electricity_bill" -> entryType = "bill_pay"
                                    else -> if (entryType == "recharge" || entryType == "bill_pay") entryType = "cash_in"
                                }
                            },
                            leadingIcon = if (svc == "electricity_bill") {
                                { Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            label = { Text(strings.mfsServiceLabel(svc)) },
                            modifier = Modifier.testTag("mfs_service_$svc"),
                        )
                    }
                }

                // Entry type selector (or electricity bill quick fields)
                if (service == "electricity_bill") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        strings.mfsElectricityProviders.forEach { provider ->
                            FilterChip(
                                selected = billProvider == provider,
                                onClick = { billProvider = if (billProvider == provider) "" else provider },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                                label = { Text(provider, style = MaterialTheme.typography.labelMedium) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = meterNo,
                        onValueChange = { meterNo = it.take(60) },
                        label = { Text(strings.mfsMeterNoLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("mfs_meter_no_input"),
                    )
                    OutlinedTextField(
                        value = billMonth,
                        onValueChange = { billMonth = it.take(40) },
                        label = { Text(strings.mfsBillMonthLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("mfs_bill_month_input"),
                    )
                } else if (service != "recharge") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("cash_in", "cash_out", "send_money", "bill_pay").forEach { type ->
                            FilterChip(
                                selected = entryType == type,
                                onClick = { entryType = type },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                                label = { Text(strings.mfsEntryTypeLabel(type)) },
                            )
                        }
                    }
                }

                // Existing customer quick chips
                if (customers.isNotEmpty() && name.isBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        customers.take(8).forEach { cust ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    name = cust.name
                                    phone = cust.phone.orEmpty()
                                },
                                label = { Text(cust.name, maxLines = 1) },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text(strings.mfsCustomerNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("mfs_customer_name_input"),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(strings.mfsCustomerPhoneLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("mfs_customer_phone_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it; error = null },
                        label = { Text(strings.mfsAmountLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.2f).testTag("mfs_amount_input"),
                    )
                    OutlinedTextField(
                        value = commText,
                        onValueChange = { commText = it },
                        label = { Text(strings.mfsCommissionLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    )
                }

                // Payment Mode: Cash / Due / Partial
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "cash" to strings.mfsPayCash,
                        "due" to strings.mfsPayDue,
                        "partial" to strings.mfsPayPartial,
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = payMode == mode,
                            onClick = { payMode = mode; error = null },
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
                        onValueChange = { paidNowText = it; error = null },
                        label = { Text(strings.mfsPaidNowLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                OutlinedTextField(
                    value = trxId,
                    onValueChange = { trxId = it },
                    label = { Text(strings.mfsTrxIdLabel) },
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
                    Text(
                        text = error ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                onClick = {
                    val cleanName = name.trim()
                    val amt = parseTakaToPaisa(amountText)
                    val comm = if (commText.isBlank()) 0L else (parseTakaToPaisa(commText) ?: -1L)
                    if (cleanName.isEmpty()) {
                        error = strings.errNameRequired
                        return@Button
                    }
                    if (amt == null || amt <= 0L) {
                        error = strings.errPriceInvalid
                        return@Button
                    }
                    if (comm < 0L) {
                        error = strings.errPriceInvalid
                        return@Button
                    }
                    val (paid, due) = when (payMode) {
                        "cash" -> amt to 0L
                        "due" -> 0L to amt
                        else -> {
                            val p = parseTakaToPaisa(paidNowText)
                            if (p == null || p < 0L) {
                                error = strings.errPriceInvalid
                                return@Button
                            }
                            if (p > amt) {
                                error = strings.mfsErrPaidExceeds
                                return@Button
                            }
                            p to (amt - p)
                        }
                    }
                    val combinedNote = buildList {
                        if (service == "electricity_bill") {
                            if (billProvider.isNotBlank()) add(billProvider.trim())
                            if (meterNo.isNotBlank()) add("${if (lang == AppLang.BN) "মিটার" else "Meter"}: ${meterNo.trim()}")
                            if (billMonth.isNotBlank()) add("${if (lang == AppLang.BN) "মাস" else "Month"}: ${billMonth.trim()}")
                        }
                        if (note.isNotBlank()) add(note.trim())
                    }.joinToString(" • ").take(300).takeIf { it.isNotEmpty() }

                    onSave(
                        cleanName,
                        phone.trim().takeIf { it.isNotEmpty() },
                        service,
                        entryType,
                        amt,
                        comm,
                        paid,
                        due,
                        trxId.trim().takeIf { it.isNotEmpty() },
                        combinedNote,
                    )
                },
                modifier = Modifier.testTag("mfs_save_entry_button"),
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}

@Composable
private fun CollectDueDialog(
    customer: MfsCustomer,
    isBusy: Boolean,
    strings: AppStrings,
    lang: AppLang,
    onDismiss: () -> Unit,
    onConfirm: (collectPaisa: Long, note: String?) -> Unit,
) {
    var amountText by remember { mutableStateOf(paisaToPlainTakaInput(customer.totalDuePaisa)) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(strings.mfsCollectDueTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${customer.name} • ${strings.mfsKpiTotalDue}: ${formatTaka(customer.totalDuePaisa, lang, showDecimals = false)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = { Text(strings.mfsPaidNowLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("mfs_collect_amount_input"),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(strings.mfsNoteLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val p = parseTakaToPaisa(amountText)
                    if (p == null || p <= 0L) {
                        error = strings.errPriceInvalid
                    } else if (p > customer.totalDuePaisa) {
                        error = strings.mfsErrPaidExceeds
                    } else {
                        onConfirm(p, note.trim().takeIf { it.isNotEmpty() })
                    }
                },
                modifier = Modifier.testTag("mfs_collect_confirm_button"),
            ) {
                Text(strings.mfsCollectDueButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}

private fun launchSmsReminder(context: Context, phone: String, message: String) {
    val digits = normalizePhoneDigits(phone)
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("smsto:$digits")
        putExtra("sms_body", message)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        runCatching { context.startActivity(Intent.createChooser(fallback, null)) }
    }
}

private fun launchWhatsAppReminder(context: Context, phone: String, message: String) {
    val digits = normalizePhoneDigits(phone)
    val formatted = when {
        digits.startsWith("880") -> digits
        digits.startsWith("01") -> "88$digits"
        else -> digits
    }
    try {
        val uri = if (formatted.length >= 10) {
            Uri.parse("https://wa.me/$formatted?text=${Uri.encode(message)}")
        } else {
            null
        }
        if (uri != null) {
            val viewIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage("com.whatsapp")
            }
            context.startActivity(viewIntent)
            return
        }
    } catch (_: Exception) {
        // Fallback to standard share chooser below
    }
    val share = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
    }
    runCatching { context.startActivity(Intent.createChooser(share, null)) }
}
