package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppLang
import com.example.data.MARKET_CATEGORY_TAGS
import com.example.data.MarketplacePost
import com.example.data.Shop
import com.example.data.formatNumberForLang
import com.example.data.formatTaka
import com.example.data.normalizeDigitsToAscii
import com.example.data.paisaToPlainTakaInput
import com.example.data.parseTakaToPaisa
import com.example.ui.i18n.AppStrings
import kotlinx.coroutines.launch

@Composable
fun PublishPostDialog(
    existing: MarketplacePost?,
    shop: Shop,
    isBusy: Boolean,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String?,
        categoryTag: String,
        condition: String,
        brand: String?,
        pricePaisa: Long,
        stockQty: Int,
        sellerPhone: String?,
        sellerAddress: String?,
        photoBase64: String?,
        active: Boolean,
    ) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(existing?.title ?: "") }
    var brand by remember { mutableStateOf(existing?.brand ?: "") }
    var categoryTag by remember { mutableStateOf(existing?.categoryTag ?: "phone") }
    var condition by remember { mutableStateOf(existing?.condition ?: "new") }
    var priceInput by remember {
        mutableStateOf(existing?.let { paisaToPlainTakaInput(it.pricePaisa) } ?: "")
    }
    var stockInput by remember { mutableStateOf(existing?.stockQty?.toString() ?: "1") }
    var phone by remember { mutableStateOf(existing?.sellerPhone ?: shop.shopPhone ?: "") }
    var address by remember { mutableStateOf(existing?.sellerAddress ?: shop.shopAddress ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var photoBase64 by remember { mutableStateOf(existing?.photoBase64) }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var compressing by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            compressing = true
            scope.launch {
                val encoded = compressUriToBase64(context, uri)
                if (encoded != null) {
                    photoBase64 = encoded
                }
                compressing = false
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .heightIn(max = 760.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (existing == null) strings.publishPostTitle else strings.editPostTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                    }
                }
                HorizontalDivider()

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Photo Picker Row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PostPhotoBox(
                            photoBase64 = photoBase64,
                            categoryTag = categoryTag,
                            contentDescription = title,
                            modifier = Modifier
                                .size(78.dp)
                                .clickable {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !compressing,
                                modifier = Modifier.testTag("post_pick_photo_btn"),
                            ) {
                                if (compressing) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(if (photoBase64 == null) strings.postPickPhoto else strings.postChangePhoto)
                            }
                            if (photoBase64 != null) {
                                TextButton(onClick = { photoBase64 = null }) {
                                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            errorMsg = null
                        },
                        label = { Text(strings.postTitleLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("post_title_input"),
                    )

                    // Category chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MARKET_CATEGORY_TAGS.forEach { tag ->
                            FilterChip(
                                selected = categoryTag == tag,
                                onClick = { categoryTag = tag },
                                label = { Text(strings.marketCategoryLabel(tag), maxLines = 1) },
                            )
                        }
                    }

                    // Condition segmented toggle
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = condition == "new",
                            onClick = { condition = "new" },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            label = { Text(strings.postConditionNew) },
                        )
                        SegmentedButton(
                            selected = condition == "used",
                            onClick = { condition = "used" },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            label = { Text(strings.postConditionUsed) },
                        )
                    }

                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text(strings.postBrandLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = priceInput,
                            onValueChange = {
                                priceInput = it
                                errorMsg = null
                            },
                            label = { Text(strings.postPriceLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("post_price_input"),
                        )
                        OutlinedTextField(
                            value = stockInput,
                            onValueChange = {
                                stockInput = it
                                errorMsg = null
                            },
                            label = { Text(strings.postStockLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.8f).testTag("post_stock_input"),
                        )
                    }

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(strings.postPhoneLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(strings.postAddressLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(strings.postDescLabel) },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (active) strings.postActiveLabel else strings.postHiddenLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        Switch(checked = active, onCheckedChange = { active = it })
                    }

                    errorMsg?.let {
                        Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text(strings.cancel)
                    }
                    Button(
                        onClick = {
                            val paisa = parseTakaToPaisa(priceInput)
                            val qty = normalizeDigitsToAscii(stockInput).trim().toIntOrNull()
                            if (title.trim().isEmpty() || paisa == null || paisa < 100L || qty == null || qty < 0) {
                                errorMsg = strings.errPostFields
                            } else {
                                onSave(
                                    title,
                                    description,
                                    categoryTag,
                                    condition,
                                    brand,
                                    paisa,
                                    qty,
                                    phone,
                                    address,
                                    photoBase64,
                                    active,
                                )
                            }
                        },
                        enabled = !isBusy && !compressing,
                        modifier = Modifier.weight(1.3f).height(48.dp).testTag("post_submit_btn"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = if (existing == null) strings.postPublishAction else strings.postUpdateAction,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PostDetailOrderDialog(
    post: MarketplacePost,
    defaultBuyerName: String,
    defaultBuyerPhone: String,
    defaultBuyerAddress: String,
    isBusy: Boolean,
    strings: AppStrings,
    lang: AppLang,
    onDismiss: () -> Unit,
    onPlaceOrder: (
        buyerName: String,
        buyerPhone: String,
        buyerAddress: String,
        quantity: Int,
        paymentMethod: String,
        trxId: String?,
        note: String?,
    ) -> Unit,
) {
    var quantity by remember { mutableIntStateOf(1) }
    var paymentMethod by remember { mutableStateOf("cod") }
    var buyerName by remember { mutableStateOf(defaultBuyerName) }
    var buyerPhone by remember { mutableStateOf(defaultBuyerPhone) }
    var buyerAddress by remember { mutableStateOf(defaultBuyerAddress) }
    var trxId by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val maxQty = post.stockQty.coerceAtLeast(1)
    val totalPaisa = post.pricePaisa * quantity.toLong()

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .heightIn(max = 760.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.orderSheetTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                    }
                }
                HorizontalDivider()

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Product Header
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PostPhotoBox(
                            photoBase64 = post.photoBase64,
                            categoryTag = post.categoryTag,
                            contentDescription = post.title,
                            modifier = Modifier.size(88.dp),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = post.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = buildList {
                                    add(strings.marketCategoryLabel(post.categoryTag))
                                    add(if (post.condition == "used") strings.postConditionUsed else strings.postConditionNew)
                                    post.brand?.takeIf { it.isNotBlank() }?.let { add(it) }
                                }.joinToString(" • "),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = formatTaka(post.pricePaisa, lang, false),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    if (!post.description.isNullOrBlank()) {
                        Text(
                            text = post.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Seller Info Card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "${strings.sellerLabel}: ${post.sellerShopName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            if (!post.sellerPhone.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(text = post.sellerPhone, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (!post.sellerAddress.isNullOrBlank()) {
                                Text(
                                    text = post.sellerAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Quantity Stepper & Total
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = strings.orderQtyLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${strings.orderTotalLabel}: ${formatTaka(totalPaisa, lang, false)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (quantity > 1) quantity-- },
                                    enabled = quantity > 1,
                                    modifier = Modifier.testTag("order_qty_minus"),
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "-")
                                }
                                Text(
                                    text = formatNumberForLang(quantity, lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                )
                                IconButton(
                                    onClick = { if (quantity < maxQty) quantity++ },
                                    enabled = quantity < maxQty,
                                    modifier = Modifier.testTag("order_qty_plus"),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "+")
                                }
                            }
                        }
                    }

                    // Payment method
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = paymentMethod == "cod",
                            onClick = { paymentMethod = "cod" },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            label = { Text(strings.paymentCod, maxLines = 1) },
                        )
                        SegmentedButton(
                            selected = paymentMethod == "bkash",
                            onClick = { paymentMethod = "bkash" },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            label = { Text(strings.paymentBkash, maxLines = 1) },
                        )
                    }

                    if (paymentMethod == "bkash") {
                        OutlinedTextField(
                            value = trxId,
                            onValueChange = { trxId = it },
                            label = { Text(strings.orderTrxIdLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    OutlinedTextField(
                        value = buyerName,
                        onValueChange = {
                            buyerName = it
                            errorMsg = null
                        },
                        label = { Text(strings.buyerNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("order_buyer_name_input"),
                    )

                    OutlinedTextField(
                        value = buyerPhone,
                        onValueChange = {
                            buyerPhone = it
                            errorMsg = null
                        },
                        label = { Text(strings.buyerPhoneLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("order_buyer_phone_input"),
                    )

                    OutlinedTextField(
                        value = buyerAddress,
                        onValueChange = {
                            buyerAddress = it
                            errorMsg = null
                        },
                        label = { Text(strings.buyerAddressLabel) },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("order_buyer_address_input"),
                    )

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(strings.orderNoteLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    errorMsg?.let {
                        Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text(strings.cancel)
                    }
                    Button(
                        onClick = {
                            if (buyerName.trim().isEmpty() || buyerPhone.trim().length < 6 || buyerAddress.trim().length < 3) {
                                errorMsg = strings.errOrderFields
                            } else {
                                onPlaceOrder(
                                    buyerName,
                                    buyerPhone,
                                    buyerAddress,
                                    quantity,
                                    paymentMethod,
                                    trxId,
                                    note,
                                )
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1.4f).height(48.dp).testTag("order_confirm_submit_btn"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(strings.confirmOrderBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
