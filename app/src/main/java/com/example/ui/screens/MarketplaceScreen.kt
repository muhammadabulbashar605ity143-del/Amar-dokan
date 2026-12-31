package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLang
import com.example.data.MARKET_CATEGORY_TAGS
import com.example.data.MarketplaceOrder
import com.example.data.MarketplacePost
import com.example.data.Shop
import com.example.data.formatDhakaDateTime
import com.example.data.formatNumberForLang
import com.example.data.formatTaka
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.i18n.AppStrings

@Composable
fun MarketplaceHostScreen(
    shop: Shop,
    activePosts: List<MarketplacePost>,
    myPosts: List<MarketplacePost>,
    sellerOrders: List<MarketplaceOrder>,
    buyerOrders: List<MarketplaceOrder>,
    currentUserId: String,
    defaultBuyerName: String,
    isBusy: Boolean,
    strings: AppStrings,
    lang: AppLang,
    onSelectMarketRole: (String) -> Unit,
    onOpenNewPost: () -> Unit,
    onEditPost: (MarketplacePost) -> Unit,
    onTogglePostActive: (MarketplacePost, Boolean) -> Unit,
    onDeletePost: (MarketplacePost) -> Unit,
    onPlaceOrder: (
        post: MarketplacePost,
        buyerName: String,
        buyerPhone: String,
        buyerAddress: String,
        quantity: Int,
        paymentMethod: String,
        trxId: String?,
        note: String?,
        onDone: () -> Unit,
    ) -> Unit,
    onUpdateOrderStatus: (orderId: String, newStatus: String) -> Unit,
    onCancelOrder: (orderId: String) -> Unit,
) {
    val role = shop.marketRole
    if (role != "seller" && role != "buyer") {
        // Role chooser for existing Mobile & Accessories shops
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = strings.marketRoleStepTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = strings.marketRoleChoosePrompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { onSelectMarketRole("seller") },
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("choose_role_seller_btn"),
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.marketRoleSellerTitle, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onSelectMarketRole("buyer") },
                        border = BorderStroke(1.4.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("choose_role_buyer_btn"),
                    ) {
                        Icon(Icons.Rounded.ShoppingBag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.marketRoleBuyerTitle,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        return
    }

    var selectedPostForOrder by remember { mutableStateOf<MarketplacePost?>(null) }
    var pendingDeletePost by remember { mutableStateOf<MarketplacePost?>(null) }

    if (role == "seller") {
        var sellerTab by remember { mutableIntStateOf(0) } // 0 = My Posts, 1 = Orders, 2 = Market
        val pendingCount = sellerOrders.count { it.status == "pending" }

        Column(modifier = Modifier.fillMaxSize()) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                SegmentedButton(
                    selected = sellerTab == 0,
                    onClick = { sellerTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 3),
                    label = { Text(strings.marketTabMyPosts, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
                SegmentedButton(
                    selected = sellerTab == 1,
                    onClick = { sellerTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 3),
                    label = {
                        val suffix = if (pendingCount > 0) " (${formatNumberForLang(pendingCount, lang)})" else ""
                        Text("${strings.marketTabOrders}$suffix", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                )
                SegmentedButton(
                    selected = sellerTab == 2,
                    onClick = { sellerTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(2, 3),
                    label = { Text(strings.tabMarketplace, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }

            when (sellerTab) {
                0 -> SellerPostsList(
                    posts = myPosts,
                    strings = strings,
                    lang = lang,
                    onEdit = onEditPost,
                    onToggleActive = onTogglePostActive,
                    onDelete = { pendingDeletePost = it },
                    onCreateClick = onOpenNewPost,
                )
                1 -> SellerOrdersList(
                    orders = sellerOrders,
                    strings = strings,
                    lang = lang,
                    onUpdateStatus = onUpdateOrderStatus,
                )
                else -> EcommerceProductGrid(
                    posts = activePosts,
                    currentUserId = currentUserId,
                    strings = strings,
                    lang = lang,
                    showHeroBanner = false,
                    onSelectPost = { selectedPostForOrder = it },
                )
            }
        }
    } else {
        var buyerTab by remember { mutableIntStateOf(0) } // 0 = Browse, 1 = My Orders
        val activeOrderCount = buyerOrders.count { it.status == "pending" || it.status == "confirmed" }

        Column(modifier = Modifier.fillMaxSize()) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                SegmentedButton(
                    selected = buyerTab == 0,
                    onClick = { buyerTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    label = { Text(strings.marketTabBrowse, maxLines = 1) },
                )
                SegmentedButton(
                    selected = buyerTab == 1,
                    onClick = { buyerTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    label = {
                        val suffix = if (activeOrderCount > 0) " (${formatNumberForLang(activeOrderCount, lang)})" else ""
                        Text("${strings.marketTabMyOrders}$suffix", maxLines = 1)
                    },
                )
            }

            if (buyerTab == 0) {
                BrowseMarketPostsList(
                    posts = activePosts,
                    currentUserId = currentUserId,
                    strings = strings,
                    lang = lang,
                    onSelectPost = { selectedPostForOrder = it },
                )
            } else {
                BuyerOrdersList(
                    orders = buyerOrders,
                    strings = strings,
                    lang = lang,
                    onCancelOrder = onCancelOrder,
                )
            }
        }
    }

    val targetPost = selectedPostForOrder
    if (targetPost != null) {
        PostDetailOrderDialog(
            post = targetPost,
            defaultBuyerName = defaultBuyerName,
            defaultBuyerPhone = shop.shopPhone ?: "",
            defaultBuyerAddress = shop.shopAddress ?: "",
            isBusy = isBusy,
            strings = strings,
            lang = lang,
            onDismiss = { selectedPostForOrder = null },
            onPlaceOrder = { name, phone, addr, qty, pay, trx, note ->
                onPlaceOrder(targetPost, name, phone, addr, qty, pay, trx, note) {
                    selectedPostForOrder = null
                }
            },
        )
    }

    val delPost = pendingDeletePost
    if (delPost != null) {
        ConfirmDeleteDialog(
            title = strings.delete,
            body = delPost.title,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                onDeletePost(delPost)
                pendingDeletePost = null
            },
            onDismiss = { pendingDeletePost = null },
        )
    }
}

@Composable
private fun SellerPostsList(
    posts: List<MarketplacePost>,
    strings: AppStrings,
    lang: AppLang,
    onEdit: (MarketplacePost) -> Unit,
    onToggleActive: (MarketplacePost, Boolean) -> Unit,
    onDelete: (MarketplacePost) -> Unit,
    onCreateClick: () -> Unit,
) {
    if (posts.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    modifier = Modifier.size(56.dp),
                )
                Text(
                    text = strings.emptyMyPosts,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = onCreateClick, modifier = Modifier.testTag("empty_publish_post_btn")) {
                    Text(strings.publishPostBtn)
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(posts, key = { it.id }) { post ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        PostPhotoBox(
                            photoBase64 = post.photoBase64,
                            categoryTag = post.categoryTag,
                            contentDescription = post.title,
                            modifier = Modifier.size(72.dp),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = post.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildList {
                                    add(strings.marketCategoryLabel(post.categoryTag))
                                    add(if (post.condition == "used") strings.postConditionUsed else strings.postConditionNew)
                                    post.brand?.takeIf { it.isNotBlank() }?.let { add(it) }
                                }.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatTaka(post.pricePaisa, lang, false),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "${strings.stockQtyPrefix}: ${formatNumberForLang(post.stockQty, lang)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Switch(
                                checked = post.active,
                                onCheckedChange = { onToggleActive(post, it) },
                            )
                            Text(
                                text = if (post.active) strings.postActiveLabel else strings.postHiddenLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (post.active) Color(0xFF15803D) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row {
                            IconButton(onClick = { onEdit(post) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = strings.editPostTitle, tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onDelete(post) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowseMarketPostsList(
    posts: List<MarketplacePost>,
    currentUserId: String,
    strings: AppStrings,
    lang: AppLang,
    onSelectPost: (MarketplacePost) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf<String?>(null) }

    val filtered = remember(posts, search, selectedTag) {
        val q = search.trim().lowercase()
        posts.filter { p ->
            val matchTag = selectedTag == null || p.categoryTag == selectedTag
            val matchSearch = q.isEmpty() ||
                p.title.lowercase().contains(q) ||
                (p.brand?.lowercase()?.contains(q) == true) ||
                p.sellerShopName.lowercase().contains(q)
            matchTag && matchSearch
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "market_search_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(strings.postSearchHint) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("market_search_input"),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = selectedTag == null,
                        onClick = { selectedTag = null },
                        label = { Text(strings.filterAll) },
                    )
                    MARKET_CATEGORY_TAGS.forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = tag },
                            label = { Text(strings.marketCategoryLabel(tag), maxLines = 1) },
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "market_empty") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp),
                        )
                        Text(strings.emptyMarketBrowse, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { post ->
                val isOwn = post.sellerId == currentUserId
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { if (!isOwn) onSelectPost(post) },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PostPhotoBox(
                            photoBase64 = post.photoBase64,
                            categoryTag = post.categoryTag,
                            contentDescription = post.title,
                            modifier = Modifier.size(86.dp),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = post.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildList {
                                    add(strings.marketCategoryLabel(post.categoryTag))
                                    add(if (post.condition == "used") strings.postConditionUsed else strings.postConditionNew)
                                    post.brand?.takeIf { it.isNotBlank() }?.let { add(it) }
                                }.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = post.sellerShopName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = formatTaka(post.pricePaisa, lang, false),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                if (!isOwn && post.stockQty > 0) {
                                    Button(
                                        onClick = { onSelectPost(post) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("market_buy_btn_${post.id}"),
                                    ) {
                                        Text(strings.buyNowBtn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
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

@Composable
private fun SellerOrdersList(
    orders: List<MarketplaceOrder>,
    strings: AppStrings,
    lang: AppLang,
    onUpdateStatus: (orderId: String, newStatus: String) -> Unit,
) {
    if (orders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(strings.emptyOrders, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(orders, key = { it.id }) { order ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = order.postTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(8.dp))
                        MarketOrderStatusPill(status = order.status, strings = strings)
                    }
                    Text(
                        text = "${formatNumberForLang(order.quantity, lang)} × ${formatTaka(order.unitPricePaisa, lang, false)} = ${formatTaka(order.totalPaisa, lang, false)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "${order.buyerName} • ${order.buyerPhone}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = order.buyerAddress,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val payLabel = if (order.paymentMethod == "bkash") {
                        "${strings.paymentBkash}${order.trxId?.let { " • TrxID: $it" } ?: ""}"
                    } else strings.paymentCod
                    Text(
                        text = "$payLabel • ${formatDhakaDateTime(order.createdAt, lang)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!order.note.isNullOrBlank()) {
                        Text(
                            text = order.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (order.status == "pending" || order.status == "confirmed") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (order.status == "pending") {
                                Button(
                                    onClick = { onUpdateStatus(order.id, "confirmed") },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(strings.orderConfirmBtn)
                                }
                            } else {
                                Button(
                                    onClick = { onUpdateStatus(order.id, "delivered") },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(strings.orderDeliverBtn)
                                }
                            }
                            OutlinedButton(
                                onClick = { onUpdateStatus(order.id, "cancelled") },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(strings.orderCancelBtn, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuyerOrdersList(
    orders: List<MarketplaceOrder>,
    strings: AppStrings,
    lang: AppLang,
    onCancelOrder: (orderId: String) -> Unit,
) {
    if (orders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(strings.emptyOrders, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(orders, key = { it.id }) { order ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = order.postTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(8.dp))
                        MarketOrderStatusPill(status = order.status, strings = strings)
                    }
                    Text(
                        text = "${formatNumberForLang(order.quantity, lang)} × ${formatTaka(order.unitPricePaisa, lang, false)} = ${formatTaka(order.totalPaisa, lang, false)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = order.sellerShopName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!order.sellerPhone.isNullOrBlank()) {
                            Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = order.sellerPhone,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = formatDhakaDateTime(order.createdAt, lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (order.status == "pending") {
                        OutlinedButton(
                            onClick = { onCancelOrder(order.id) },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        ) {
                            Text(strings.orderCancelBtn, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
