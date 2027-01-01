package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLang
import com.example.data.CUSTOM_FOLDER_ICONS
import com.example.data.CustomFolder
import com.example.data.CustomFolderEntry
import com.example.data.DailySummaryMetrics
import com.example.data.LedgerEntry
import com.example.data.Shop
import com.example.data.formatDhakaDateTime
import com.example.data.formatTaka
import com.example.data.isSameDhakaDay
import com.example.data.parseTakaToPaisa
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.i18n.AppStrings
import com.example.ui.print.HtmlPrintHelper
import com.example.ui.theme.LocalDokanStatusColors

fun customFolderIcon(iconKey: String): ImageVector = when (iconKey) {
    "home" -> Icons.Rounded.Home
    "car" -> Icons.Rounded.DirectionsCar
    "savings" -> Icons.Rounded.Savings
    "medical" -> Icons.Rounded.MedicalServices
    "education" -> Icons.Rounded.School
    "business" -> Icons.Rounded.Work
    "bill" -> Icons.Rounded.ReceiptLong
    else -> Icons.Rounded.AccountBalanceWallet
}

@Composable
fun CustomFolderCard(
    folder: CustomFolder,
    strings: AppStrings,
    lang: AppLang,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusColors = LocalDokanStatusColors.current
    val balance = folder.totalIncomePaisa - folder.totalExpensePaisa

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("custom_folder_card_${folder.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = customFolderIcon(folder.iconKey),
                        contentDescription = folder.name,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(strings.customFolderEntriesCount(folder.entryCount))
                            if (!folder.description.isNullOrBlank()) {
                                append(" • ")
                                append(folder.description)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusColors.wellStockedContainer.copy(alpha = 0.7f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Text(strings.customFolderTotalIncome, style = MaterialTheme.typography.labelSmall, color = statusColors.wellStocked, maxLines = 1)
                        Text(
                            formatTaka(folder.totalIncomePaisa, lang, false),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = statusColors.wellStocked,
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusColors.outOfStockContainer.copy(alpha = 0.7f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Text(strings.customFolderTotalExpense, style = MaterialTheme.typography.labelSmall, color = statusColors.outOfStock, maxLines = 1)
                        Text(
                            formatTaka(folder.totalExpensePaisa, lang, false),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = statusColors.outOfStock,
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Text(strings.customFolderBalance, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Text(
                            formatTaka(balance, lang, false),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (balance >= 0L) statusColors.wellStocked else statusColors.outOfStock,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateCustomFolderDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String?, iconKey: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf("home") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(strings.createCustomFolderDialogTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = strings.customFolderQuickPresetsLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    strings.customFolderPresetNames.forEach { preset ->
                        FilterChip(
                            selected = name == preset,
                            onClick = {
                                name = preset
                                error = null
                                selectedIcon = when {
                                    preset.contains("পারিবারিক") || preset.contains("Family") || preset.contains("বাড়ি") || preset.contains("Rent") -> "home"
                                    preset.contains("গাড়ি") || preset.contains("Vehicle") -> "car"
                                    preset.contains("সঞ্চয়") || preset.contains("Savings") -> "savings"
                                    preset.contains("শিক্ষা") || preset.contains("Education") -> "education"
                                    preset.contains("চিকিৎসা") || preset.contains("Medical") -> "medical"
                                    else -> "wallet"
                                }
                            },
                            label = { Text(preset, style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(100); error = null },
                    label = { Text(strings.customFolderNameLabel) },
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_folder_name_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(200) },
                    label = { Text(strings.customFolderDescLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = strings.customFolderIconLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CUSTOM_FOLDER_ICONS.forEach { key ->
                        val selected = selectedIcon == key
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedIcon = key },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = customFolderIcon(key),
                                    contentDescription = key,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = name.trim()
                    if (clean.isEmpty()) {
                        error = strings.errNameRequired
                    } else {
                        onCreate(clean, description.trim().ifEmpty { null }, selectedIcon)
                    }
                },
                modifier = Modifier.testTag("save_custom_folder_button"),
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomFolderScreen(
    shop: Shop,
    folder: CustomFolder,
    entries: List<CustomFolderEntry>,
    isOwnerView: Boolean,
    isBusy: Boolean,
    strings: AppStrings,
    lang: AppLang,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onDeleteFolder: () -> Unit,
    onAddEntry: (type: String, head: String, amountPaisa: Long, note: String?, onDone: () -> Unit) -> Unit,
    onDeleteEntry: (CustomFolderEntry) -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val statusColors = LocalDokanStatusColors.current
    val canEdit = isOwnerView && !shop.isExpired()

    var filterMode by remember { mutableStateOf("all") } // all, today, income, expense
    var showAddDialog by remember { mutableStateOf(false) }
    var pendingDeleteEntry by remember { mutableStateOf<CustomFolderEntry?>(null) }
    var showDeleteFolderConfirm by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val filteredEntries = remember(entries, filterMode) {
        when (filterMode) {
            "today" -> entries.filter { isSameDhakaDay(it.createdAt, now) }
            "income" -> entries.filter { it.type == "income" }
            "expense" -> entries.filter { it.type == "expense" }
            else -> entries
        }
    }

    val totalIncome = remember(entries) { entries.filter { it.type == "income" }.sumOf { it.amountPaisa } }
    val totalExpense = remember(entries) { entries.filter { it.type == "expense" }.sumOf { it.amountPaisa } }
    val balance = totalIncome - totalExpense

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(customFolderIcon(folder.iconKey), contentDescription = null, modifier = Modifier.size(22.dp))
                        Column {
                            Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                            Text(
                                text = strings.customFolderEntriesCount(entries.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("custom_folder_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.cancel)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val mappedEntries = filteredEntries.map { e ->
                                LedgerEntry(
                                    id = e.id,
                                    ownerId = e.ownerId,
                                    shopId = e.shopId,
                                    type = e.type,
                                    head = e.head,
                                    amountPaisa = e.amountPaisa,
                                    note = e.note,
                                    actorUid = e.actorUid,
                                    actorName = e.actorName,
                                    createdAt = e.createdAt,
                                    updatedAt = e.updatedAt,
                                )
                            }
                            val summary = DailySummaryMetrics(
                                todayIncomePaisa = totalIncome,
                                todayExpensePaisa = totalExpense,
                                todayProfitPaisa = balance,
                                totalIncomePaisa = totalIncome,
                                totalExpensePaisa = totalExpense,
                            )
                            HtmlPrintHelper.printIncomeExpenseReport(
                                context = context,
                                shop = shop,
                                entries = mappedEntries,
                                summary = summary,
                                lang = lang,
                                titleOverride = folder.name,
                            )
                        },
                        modifier = Modifier.testTag("custom_folder_print"),
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = strings.printReportBtn)
                    }
                    if (canEdit) {
                        IconButton(
                            onClick = { showDeleteFolderConfirm = true },
                            modifier = Modifier.testTag("custom_folder_delete_btn"),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete)
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (canEdit) {
                ExtendedFloatingActionButton(
                    onClick = { showAddDialog = true },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(strings.customFolderAddEntryBtn) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("custom_folder_add_entry_fab"),
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "cf_summary") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = statusColors.wellStockedContainer,
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(strings.customFolderTotalIncome, style = MaterialTheme.typography.labelSmall, color = statusColors.wellStocked)
                                Text(
                                    formatTaka(totalIncome, lang, false),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColors.wellStocked,
                                    maxLines = 1,
                                )
                            }
                        }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = statusColors.outOfStockContainer,
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(strings.customFolderTotalExpense, style = MaterialTheme.typography.labelSmall, color = statusColors.outOfStock)
                                Text(
                                    formatTaka(totalExpense, lang, false),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColors.outOfStock,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(strings.customFolderBalance, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = formatTaka(balance, lang, false),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (balance >= 0L) statusColors.wellStocked else statusColors.outOfStock,
                            )
                        }
                    }
                }
            }

            item(key = "cf_filters") {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "all" to strings.ieFilterAll,
                        "today" to strings.ieFilterToday,
                        "income" to strings.ieFilterIncome,
                        "expense" to strings.ieFilterExpense,
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = filterMode == key,
                            onClick = { filterMode = key },
                            label = { Text(label) },
                        )
                    }
                }
            }

            if (filteredEntries.isEmpty()) {
                item(key = "cf_empty") {
                    EmptyStatePanel(
                        icon = Icons.Rounded.FolderOpen,
                        title = strings.ieEmpty,
                        subtitle = folder.description ?: strings.customFolderOpenHomeHint,
                        actionLabel = if (canEdit) strings.customFolderAddEntryBtn else null,
                        onAction = if (canEdit) ({ showAddDialog = true }) else null,
                    )
                }
            } else {
                items(filteredEntries, key = { it.id }) { entry ->
                    val isIncome = entry.type == "income"
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isIncome) statusColors.wellStockedContainer else statusColors.outOfStockContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isIncome) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                    contentDescription = null,
                                    tint = if (isIncome) statusColors.wellStocked else statusColors.outOfStock,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.head, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = formatDhakaDateTime(entry.createdAt, lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (!entry.note.isNullOrBlank()) {
                                    Text(
                                        text = entry.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = (if (isIncome) "+" else "-") + formatTaka(entry.amountPaisa, lang, false),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isIncome) statusColors.wellStocked else statusColors.outOfStock,
                                )
                                if (canEdit) {
                                    IconButton(onClick = { pendingDeleteEntry = entry }) {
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
                }
            }
        }
    }

    if (showAddDialog) {
        AddCustomFolderEntryDialog(
            strings = strings,
            isBusy = isBusy,
            onDismiss = { showAddDialog = false },
            onSave = { type, head, amountPaisa, note ->
                onAddEntry(type, head, amountPaisa, note) {
                    showAddDialog = false
                }
            },
        )
    }

    val toDelete = pendingDeleteEntry
    if (toDelete != null) {
        ConfirmDeleteDialog(
            title = strings.delete,
            body = "${toDelete.head} (${formatTaka(toDelete.amountPaisa, lang, false)})",
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                onDeleteEntry(toDelete)
                pendingDeleteEntry = null
            },
            onDismiss = { pendingDeleteEntry = null },
        )
    }

    if (showDeleteFolderConfirm) {
        ConfirmDeleteDialog(
            title = strings.customFolderDeleteTitle,
            body = strings.customFolderDeleteBody(folder.name),
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                showDeleteFolderConfirm = false
                onDeleteFolder()
            },
            onDismiss = { showDeleteFolderConfirm = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCustomFolderEntryDialog(
    strings: AppStrings,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (type: String, head: String, amountPaisa: Long, note: String?) -> Unit,
) {
    var type by remember { mutableStateOf("expense") }
    var head by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val presets = if (type == "income") strings.customFolderIncomeHeads else strings.customFolderExpenseHeads

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.customFolderAddEntryBtn, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == "expense",
                        onClick = { type = "expense"; head = "" },
                        label = { Text(strings.ieFilterExpense) },
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = type == "income",
                        onClick = { type = "income"; head = "" },
                        label = { Text(strings.ieFilterIncome) },
                        modifier = Modifier.weight(1f),
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    presets.forEach { p ->
                        FilterChip(
                            selected = head == p,
                            onClick = { head = p; error = null },
                            label = { Text(p, style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }
                OutlinedTextField(
                    value = head,
                    onValueChange = { head = it.take(100); error = null },
                    label = { Text(strings.ieHeadLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("cf_entry_head_input"),
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = { Text(strings.mfsAmountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("cf_entry_amount_input"),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text(strings.mfsNoteLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val paisa = parseTakaToPaisa(amountText)
                    when {
                        head.trim().isEmpty() -> error = strings.errNameRequired
                        paisa == null || paisa <= 0L -> error = strings.errPriceInvalid
                        else -> onSave(type, head.trim(), paisa, note.trim().ifEmpty { null })
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("cf_entry_save_button"),
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}
