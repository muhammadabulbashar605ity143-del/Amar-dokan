package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminNotice
import com.example.data.AppLang
import com.example.data.PaymentRequest
import com.example.data.Shop
import com.example.data.SubscriptionConfig
import com.example.data.formatDhakaDateOnly
import com.example.data.formatDhakaDateTime
import com.example.data.formatNumberForLang
import com.example.data.formatTaka
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalDokanStatusColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminPanelScreen(
    allShops: List<Shop>,
    allPayments: List<PaymentRequest>,
    allNotices: List<AdminNotice>,
    config: SubscriptionConfig,
    isBusy: Boolean,
    strings: AppStrings,
    lang: AppLang,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onUpdateShopStatus: (shop: Shop, status: String, addDays: Int, note: String?) -> Unit,
    onApprovePayment: (PaymentRequest, String?) -> Unit,
    onRejectPayment: (String, String?) -> Unit,
    onSaveConfig: (
        bkashNumber: String,
        bkashType: String,
        monthly: Int,
        halfYearly: Int,
        yearly: Int,
        instructions: String?,
        onDone: () -> Unit,
    ) -> Unit,
    onCreateNotice: (
        title: String,
        message: String,
        priority: String,
        targetType: String,
        targetShop: Shop?,
        onDone: () -> Unit,
    ) -> Unit,
    onToggleNoticeActive: (String, Boolean) -> Unit,
    onDeleteNotice: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val statusColors = LocalDokanStatusColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var shopSearch by remember { mutableStateOf("") }

    var noticeTargetShop by remember { mutableStateOf<Shop?>(null) }
    var showCreateNoticeDialog by remember { mutableStateOf(false) }
    var showBkashConfigDialog by remember { mutableStateOf(false) }
    var rejectingPayment by remember { mutableStateOf<PaymentRequest?>(null) }

    val pendingCount = remember(allPayments) { allPayments.count { it.status == "pending" } }
    val filteredShops = remember(allShops, shopSearch) {
        val q = shopSearch.trim().lowercase()
        if (q.isEmpty()) allShops
        else allShops.filter {
            it.shopName.lowercase().contains(q) ||
                (it.ownerEmail?.lowercase()?.contains(q) == true) ||
                (it.ownerName?.lowercase()?.contains(q) == true) ||
                (it.shopPhone?.lowercase()?.contains(q) == true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.cancel)
                    }
                },
                title = {
                    Text(
                        text = strings.adminPanelTitle,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    IconButton(
                        onClick = { showBkashConfigDialog = true },
                        modifier = Modifier.testTag("admin_bkash_config_btn"),
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = strings.adminBkashSettingsBtn)
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("${strings.adminTabUsers} (${formatNumberForLang(allShops.size, lang)})", maxLines = 1) },
                    modifier = Modifier.testTag("admin_tab_users"),
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        val badge = if (pendingCount > 0) " (${formatNumberForLang(pendingCount, lang)})" else ""
                        Text("${strings.adminTabPayments}$badge", maxLines = 1)
                    },
                    modifier = Modifier.testTag("admin_tab_payments"),
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(strings.adminTabNotices, maxLines = 1) },
                    modifier = Modifier.testTag("admin_tab_notices"),
                )
            }

            when (selectedTab) {
                // Tab 0: User / Shop Management
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "user_search") {
                            OutlinedTextField(
                                value = shopSearch,
                                onValueChange = { shopSearch = it },
                                placeholder = { Text(strings.adminSearchUsersHint) },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (filteredShops.isEmpty()) {
                            item(key = "empty_users") {
                                Text(
                                    text = strings.adminEmptyUsers,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        } else {
                            items(filteredShops, key = { it.id }) { shop ->
                                val (statusText, statusBg, statusFg) = when {
                                    shop.isBlocked() -> Triple(strings.statusBlocked, statusColors.outOfStockContainer, statusColors.outOfStock)
                                    shop.subscriptionStatus == "active" && !shop.isExpired() -> Triple(strings.statusActive, statusColors.wellStockedContainer, statusColors.wellStocked)
                                    shop.isExpired() -> Triple(strings.statusExpired, statusColors.outOfStockContainer, statusColors.outOfStock)
                                    else -> Triple(strings.statusTrial, statusColors.lowStockContainer, statusColors.lowStock)
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = shop.shopName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                val meta = listOfNotNull(
                                                    shop.ownerName?.takeIf { it.isNotBlank() },
                                                    shop.ownerEmail?.takeIf { it.isNotBlank() },
                                                    shop.shopPhone?.takeIf { it.isNotBlank() },
                                                ).joinToString(" • ").ifEmpty { shop.businessCategoryName }
                                                Text(
                                                    text = meta,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${shop.businessCategoryName} • ${formatDhakaDateOnly(shop.effectiveExpiryTimestamp(), lang)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                            Surface(shape = RoundedCornerShape(999.dp), color = statusBg) {
                                                Text(
                                                    text = statusText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = statusFg,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            OutlinedButton(
                                                enabled = !isBusy,
                                                onClick = { onUpdateShopStatus(shop, "active", 30, null) },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            ) {
                                                Text(strings.adminExtend30Btn, style = MaterialTheme.typography.labelMedium)
                                            }
                                            OutlinedButton(
                                                enabled = !isBusy,
                                                onClick = { onUpdateShopStatus(shop, "active", 365, null) },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            ) {
                                                Text(strings.adminExtend365Btn, style = MaterialTheme.typography.labelMedium)
                                            }
                                            OutlinedButton(
                                                enabled = !isBusy,
                                                onClick = { onUpdateShopStatus(shop, "expired", 0, null) },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            ) {
                                                Text(strings.adminExpireBtn, style = MaterialTheme.typography.labelMedium)
                                            }
                                            OutlinedButton(
                                                enabled = !isBusy,
                                                onClick = {
                                                    if (shop.isBlocked()) {
                                                        onUpdateShopStatus(shop, "active", 0, null)
                                                    } else {
                                                        onUpdateShopStatus(shop, "blocked", 0, "Blocked by admin")
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (shop.isBlocked()) statusColors.wellStocked else MaterialTheme.colorScheme.error
                                                ),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = if (shop.isBlocked()) Icons.Rounded.Check else Icons.Rounded.Block,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                    tint = if (shop.isBlocked()) statusColors.wellStocked else MaterialTheme.colorScheme.error,
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (shop.isBlocked()) strings.adminUnblockBtn else strings.adminBlockBtn,
                                                    color = if (shop.isBlocked()) statusColors.wellStocked else MaterialTheme.colorScheme.error,
                                                    style = MaterialTheme.typography.labelMedium,
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    noticeTargetShop = shop
                                                    showCreateNoticeDialog = true
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            ) {
                                                Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.adminSendNoticeBtn, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Tab 1: bKash Payment Requests
                1 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "bkash_quick_card") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Rounded.Payment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Column {
                                            Text(
                                                text = "${config.bkashNumber} (${config.bkashType.uppercase()})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "1m: ৳${config.monthlyPriceTaka} • 6m: ৳${config.halfYearlyPriceTaka} • 1y: ৳${config.yearlyPriceTaka}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    TextButton(onClick = { showBkashConfigDialog = true }) {
                                        Text(strings.edit)
                                    }
                                }
                            }
                        }

                        if (allPayments.isEmpty()) {
                            item(key = "empty_payments") {
                                Text(
                                    text = strings.adminEmptyPayments,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        } else {
                            items(allPayments, key = { it.id }) { req ->
                                val (statusText, statusBg, statusFg) = when (req.status) {
                                    "approved" -> Triple(strings.statusApproved, statusColors.wellStockedContainer, statusColors.wellStocked)
                                    "rejected" -> Triple(strings.statusRejected, statusColors.outOfStockContainer, statusColors.outOfStock)
                                    else -> Triple(strings.statusPending, statusColors.lowStockContainer, statusColors.lowStock)
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = req.shopName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Surface(shape = RoundedCornerShape(999.dp), color = statusBg) {
                                                Text(
                                                    text = statusText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = statusFg,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${req.planLabel} • ${formatTaka(req.amountPaisa, lang, false)} (+${req.durationDays}d)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = "bKash: ${req.bkashSenderNumber} • TrxID: ${req.trxId}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        if (!req.userEmail.isNullOrBlank()) {
                                            Text(
                                                text = req.userEmail,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            text = formatDhakaDateTime(req.createdAt, lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (req.status == "pending") {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Button(
                                                    enabled = !isBusy,
                                                    onClick = { onApprovePayment(req, null) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(strings.adminApproveBtn)
                                                }
                                                OutlinedButton(
                                                    enabled = !isBusy,
                                                    onClick = { rejectingPayment = req },
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(strings.adminRejectBtn, color = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Tab 2: Admin Notices
                2 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "create_notice_btn") {
                            Button(
                                onClick = {
                                    noticeTargetShop = null
                                    showCreateNoticeDialog = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("admin_create_notice_btn"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.adminCreateNoticeBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (allNotices.isEmpty()) {
                            item(key = "empty_notices") {
                                Text(
                                    text = strings.adminEmptyNotices,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        } else {
                            items(allNotices, key = { it.id }) { notice ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = notice.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                val targetText = if (notice.targetType == "all") {
                                                    strings.noticeTargetAll
                                                } else {
                                                    notice.targetShopName ?: strings.noticeTargetShop
                                                }
                                                Text(
                                                    text = "$targetText • ${formatDhakaDateOnly(notice.createdAt, lang)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                            Switch(
                                                checked = notice.active,
                                                onCheckedChange = { onToggleNoticeActive(notice.id, it) },
                                            )
                                            IconButton(onClick = { onDeleteNotice(notice.id) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = strings.delete,
                                                    tint = MaterialTheme.colorScheme.error,
                                                )
                                            }
                                        }
                                        Text(
                                            text = notice.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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

    if (showCreateNoticeDialog) {
        CreateNoticeDialog(
            initialTargetShop = noticeTargetShop,
            isBusy = isBusy,
            strings = strings,
            onDismiss = { showCreateNoticeDialog = false },
            onSave = { title, message, priority, targetType, targetShop ->
                onCreateNotice(title, message, priority, targetType, targetShop) {
                    showCreateNoticeDialog = false
                }
            },
        )
    }

    if (showBkashConfigDialog) {
        BkashConfigDialog(
            config = config,
            isBusy = isBusy,
            strings = strings,
            onDismiss = { showBkashConfigDialog = false },
            onSave = { num, type, m, h, y, inst ->
                onSaveConfig(num, type, m, h, y, inst) {
                    showBkashConfigDialog = false
                }
            },
        )
    }

    val rej = rejectingPayment
    if (rej != null) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectingPayment = null },
            title = { Text(strings.adminRejectBtn) },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { if (it.length <= 300) reason = it },
                    label = { Text(strings.adminNoteLabel) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onRejectPayment(rej.id, reason.trim().ifEmpty { null })
                        rejectingPayment = null
                    },
                ) { Text(strings.adminRejectBtn) }
            },
            dismissButton = {
                TextButton(onClick = { rejectingPayment = null }) { Text(strings.cancel) }
            },
        )
    }
}

@Composable
private fun CreateNoticeDialog(
    initialTargetShop: Shop?,
    isBusy: Boolean,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (title: String, message: String, priority: String, targetType: String, targetShop: Shop?) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("info") }
    var targetType by remember { mutableStateOf(if (initialTargetShop != null) "shop" else "all") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.adminCreateNoticeBtn, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (error != null) {
                    Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (initialTargetShop != null) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = targetType == "shop",
                            onClick = { targetType = "shop" },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            label = { Text(initialTargetShop.shopName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                        SegmentedButton(
                            selected = targetType == "all",
                            onClick = { targetType = "all" },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            label = { Text(strings.noticeTargetAll, maxLines = 1) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "info" to strings.noticePriorityInfo,
                        "warning" to strings.noticePriorityWarning,
                        "urgent" to strings.noticePriorityUrgent,
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = priority == key,
                            onClick = { priority = key },
                            label = { Text(label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) { title = it; error = null } },
                    label = { Text(strings.noticeTitleLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { if (it.length <= 1000) { message = it; error = null } },
                    label = { Text(strings.noticeMessageLabel) },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    if (title.trim().isEmpty() || message.trim().isEmpty()) {
                        error = strings.errNameRequired
                    } else {
                        onSave(
                            title.trim(),
                            message.trim(),
                            priority,
                            if (targetType == "shop" && initialTargetShop != null) "shop" else "all",
                            initialTargetShop,
                        )
                    }
                },
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}

@Composable
private fun BkashConfigDialog(
    config: SubscriptionConfig,
    isBusy: Boolean,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (
        bkashNumber: String,
        bkashType: String,
        monthly: Int,
        halfYearly: Int,
        yearly: Int,
        instructions: String?,
    ) -> Unit,
) {
    var number by remember(config) { mutableStateOf(config.bkashNumber) }
    var type by remember(config) { mutableStateOf(config.bkashType) }
    var monthly by remember(config) { mutableStateOf(config.monthlyPriceTaka.toString()) }
    var halfYearly by remember(config) { mutableStateOf(config.halfYearlyPriceTaka.toString()) }
    var yearly by remember(config) { mutableStateOf(config.yearlyPriceTaka.toString()) }
    var instructions by remember(config) { mutableStateOf(config.instructions.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.adminBkashSettingsBtn, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = number,
                    onValueChange = { if (it.length <= 30) number = it },
                    label = { Text(strings.bkashNumberLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("personal" to "Personal", "merchant" to "Merchant", "agent" to "Agent").forEach { (k, label) ->
                        FilterChip(
                            selected = type == k,
                            onClick = { type = k },
                            label = { Text(label) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = monthly,
                        onValueChange = { monthly = it.filter { c -> c.isDigit() } },
                        label = { Text("1m (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = halfYearly,
                        onValueChange = { halfYearly = it.filter { c -> c.isDigit() } },
                        label = { Text("6m (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = yearly,
                        onValueChange = { yearly = it.filter { c -> c.isDigit() } },
                        label = { Text("1y (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { if (it.length <= 500) instructions = it },
                    label = { Text(strings.adminNoteLabel) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && number.trim().length >= 6,
                onClick = {
                    onSave(
                        number.trim(),
                        type,
                        monthly.toIntOrNull()?.coerceAtLeast(1) ?: 199,
                        halfYearly.toIntOrNull()?.coerceAtLeast(1) ?: 999,
                        yearly.toIntOrNull()?.coerceAtLeast(1) ?: 1799,
                        instructions.trim().ifEmpty { null },
                    )
                },
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}
