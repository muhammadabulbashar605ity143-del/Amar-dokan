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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ui.i18n.AppStrings

data class MarketShopSummary(
    val shopId: String,
    val shopName: String,
    val phone: String?,
    val address: String?,
    val postCount: Int,
    val minPricePaisa: Long,
    val maxPricePaisa: Long,
    val samplePhotos: List<String?>,
    val posts: List<MarketplacePost>,
)

fun groupPostsIntoShops(posts: List<MarketplacePost>): List<MarketShopSummary> =
    posts.groupBy { it.sellerShopId }
        .map { (shopId, shopPosts) ->
            val first = shopPosts.first()
            MarketShopSummary(
                shopId = shopId,
                shopName = first.sellerShopName.ifBlank { "Mobile Shop" },
                phone = shopPosts.firstNotNullOfOrNull { it.sellerPhone?.takeIf(String::isNotBlank) },
                address = shopPosts.firstNotNullOfOrNull { it.sellerAddress?.takeIf(String::isNotBlank) },
                postCount = shopPosts.size,
                minPricePaisa = shopPosts.minOf { it.pricePaisa },
                maxPricePaisa = shopPosts.maxOf { it.pricePaisa },
                samplePhotos = shopPosts.take(3).map { it.photoBase64 },
                posts = shopPosts,
            )
        }
        .sortedByDescending { it.postCount }

/**
 * Pure E-Commerce Home Screen for Buyers:
 * Shows ALL shops' sell posts in a crisp 2-column storefront grid with photo, name, price & buy button.
 */
@Composable
fun BuyerHomeScreen(
    shop: Shop,
    activePosts: List<MarketplacePost>,
    currentUserId: String,
    defaultBuyerName: String,
    isBusy: Boolean,
    strings: AppStrings,
    lang: AppLang,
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
) {
    var selectedPost by remember { mutableStateOf<MarketplacePost?>(null) }

    EcommerceProductGrid(
        posts = activePosts,
        currentUserId = currentUserId,
        strings = strings,
        lang = lang,
        showHeroBanner = true,
        onSelectPost = { selectedPost = it },
    )

    val target = selectedPost
    if (target != null) {
        PostDetailOrderDialog(
            post = target,
            defaultBuyerName = defaultBuyerName,
            defaultBuyerPhone = shop.shopPhone ?: "",
            defaultBuyerAddress = shop.shopAddress ?: "",
            isBusy = isBusy,
            strings = strings,
            lang = lang,
            onDismiss = { selectedPost = null },
            onPlaceOrder = { name, phone, addr, qty, pay, trx, note ->
                onPlaceOrder(target, name, phone, addr, qty, pay, trx, note) {
                    selectedPost = null
                }
            },
        )
    }
}

/**
 * Pure E-Commerce Shops Directory Screen for Buyers:
 * Lists every shop with sell posts; tapping a shop opens its storefront showing all of that shop's posts.
 */
@Composable
fun BuyerShopsScreen(
    buyerShop: Shop,
    activePosts: List<MarketplacePost>,
    currentUserId: String,
    defaultBuyerName: String,
    isBusy: Boolean,
    strings: AppStrings,
    lang: AppLang,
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
) {
    val shops = remember(activePosts) { groupPostsIntoShops(activePosts) }
    var selectedShopId by remember { mutableStateOf<String?>(null) }
    var selectedPost by remember { mutableStateOf<MarketplacePost?>(null) }

    val selectedShop = remember(shops, selectedShopId) {
        shops.firstOrNull { it.shopId == selectedShopId }
    }

    if (selectedShop != null) {
        BackHandler { selectedShopId = null }
        Column(modifier = Modifier.fillMaxSize()) {
            // Shop Storefront Header
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = { selectedShopId = null },
                        modifier = Modifier.testTag("shop_storefront_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.cancel,
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = selectedShop.shopName,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = selectedShop.shopName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val info = buildList {
                            add(strings.buyerShopPostsCount(selectedShop.postCount))
                            selectedShop.phone?.let { add(it) }
                        }.joinToString(" • ")
                        Text(
                            text = info,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        selectedShop.address?.let { addr ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = addr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            EcommerceProductGrid(
                posts = selectedShop.posts,
                currentUserId = currentUserId,
                strings = strings,
                lang = lang,
                showHeroBanner = false,
                onSelectPost = { selectedPost = it },
            )
        }
    } else {
        var search by remember { mutableStateOf("") }
        val filteredShops = remember(shops, search) {
            val q = search.trim().lowercase()
            if (q.isEmpty()) shops
            else shops.filter {
                it.shopName.lowercase().contains(q) ||
                    (it.address?.lowercase()?.contains(q) == true)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "shops_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.buyerAllShopsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text(strings.buyerAllShopsTitle) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("buyer_shops_search_input"),
                    )
                }
            }

            if (filteredShops.isEmpty()) {
                item(key = "shops_empty") {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(52.dp),
                            )
                            Text(strings.buyerNoShopsYet, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(filteredShops, key = { it.shopId }) { summary ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { selectedShopId = summary.shopId }
                            .testTag("buyer_shop_card_${summary.shopId}"),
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
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Storefront,
                                        contentDescription = summary.shopName,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = summary.shopName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val priceRange = if (summary.minPricePaisa == summary.maxPricePaisa) {
                                        formatTaka(summary.minPricePaisa, lang, false)
                                    } else {
                                        "${formatTaka(summary.minPricePaisa, lang, false)} – ${formatTaka(summary.maxPricePaisa, lang, false)}"
                                    }
                                    Text(
                                        text = "${strings.buyerShopPostsCount(summary.postCount)} • $priceRange",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    if (!summary.address.isNullOrBlank()) {
                                        Text(
                                            text = summary.address,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = strings.buyerVisitShop,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }

                            // Mini preview strip of up to 3 product photos from this shop
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                summary.posts.take(3).forEach { post ->
                                    PostPhotoBox(
                                        photoBase64 = post.photoBase64,
                                        categoryTag = post.categoryTag,
                                        contentDescription = post.title,
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                ) {
                                    Text(
                                        text = strings.buyerVisitShop,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val target = selectedPost
    if (target != null) {
        PostDetailOrderDialog(
            post = target,
            defaultBuyerName = defaultBuyerName,
            defaultBuyerPhone = buyerShop.shopPhone ?: "",
            defaultBuyerAddress = buyerShop.shopAddress ?: "",
            isBusy = isBusy,
            strings = strings,
            lang = lang,
            onDismiss = { selectedPost = null },
            onPlaceOrder = { name, phone, addr, qty, pay, trx, note ->
                onPlaceOrder(target, name, phone, addr, qty, pay, trx, note) {
                    selectedPost = null
                }
            },
        )
    }
}

/**
 * Reusable 2-Column E-Commerce Product Grid (photo, condition badge, title, shop name, price, buy button).
 */
@Composable
fun EcommerceProductGrid(
    posts: List<MarketplacePost>,
    currentUserId: String,
    strings: AppStrings,
    lang: AppLang,
    showHeroBanner: Boolean,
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

    val rows = remember(filtered) { filtered.chunked(2) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (showHeroBanner) {
            item(key = "ecom_hero_banner") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBag,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.buyerHomeBannerTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Text(
                                text = strings.buyerHomeBannerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                            )
                        }
                    }
                }
            }
        }

        item(key = "ecom_search_filters") {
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
            item(key = "ecom_empty") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(52.dp),
                        )
                        Text(strings.emptyMarketBrowse, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(rows, key = { row -> row.joinToString("_") { it.id } }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { post ->
                        EcommerceProductCard(
                            post = post,
                            isOwn = post.sellerId == currentUserId,
                            strings = strings,
                            lang = lang,
                            onClick = { if (post.sellerId != currentUserId) onSelectPost(post) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun EcommerceProductCard(
    post: MarketplacePost,
    isOwn: Boolean,
    strings: AppStrings,
    lang: AppLang,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .height(276.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !isOwn, onClick = onClick)
            .testTag("ecom_post_card_${post.id}"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Product Photo with Condition Badge Overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp),
            ) {
                PostPhotoBox(
                    photoBase64 = post.photoBase64,
                    categoryTag = post.categoryTag,
                    contentDescription = post.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (post.condition == "used") Color(0xFFFEF3C7) else Color(0xFFDCFCE7),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Text(
                        text = if (post.condition == "used") strings.postConditionUsed else strings.postConditionNew,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (post.condition == "used") Color(0xFFB45309) else Color(0xFF15803D),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            // Product Details Block
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = post.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = post.sellerShopName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            maxLines = 1,
                        )
                        Text(
                            text = "${strings.stockQtyPrefix}: ${formatNumberForLang(post.stockQty, lang)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }

                    if (!isOwn && post.stockQty > 0) {
                        Button(
                            onClick = onClick,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .testTag("market_buy_btn_${post.id}"),
                        ) {
                            Text(
                                text = strings.buyNowBtn,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Standalone Orders Screen for Buyers (no accounting tabs!).
 */
@Composable
fun BuyerOrdersTabScreen(
    orders: List<MarketplaceOrder>,
    strings: AppStrings,
    lang: AppLang,
    onCancelOrder: (orderId: String) -> Unit,
) {
    if (orders.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(54.dp),
                )
                Text(strings.emptyOrders, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Storefront,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = order.sellerShopName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!order.sellerPhone.isNullOrBlank()) {
                            Icon(
                                Icons.Rounded.Phone,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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
