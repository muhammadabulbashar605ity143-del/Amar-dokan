package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AppLang
import com.example.data.BusinessCategoryCatalog
import com.example.data.ProductWithCost
import com.example.data.ShopCategory
import com.example.data.formatTaka
import com.example.data.paisaToPlainTakaInput
import com.example.data.parseQty
import com.example.data.parseTakaToPaisa
import com.example.data.qtyToPlainInput
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalDokanStatusColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductFormScreen(
    strings: AppStrings,
    lang: AppLang,
    categories: List<ShopCategory>,
    editing: ProductWithCost?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: ShopCategory,
        subCategory: String?,
        skuOrBarcode: String?,
        unit: String,
        sellingPricePaisa: Long,
        purchasePricePaisa: Long,
        quantity: Double,
        lowStockLimit: Double,
        supplierName: String?,
        photoUri: String?,
        extraAttributes: Map<String, String>,
    ) -> Unit,
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val statusColors = LocalDokanStatusColors.current

    val existingProduct = editing?.product
    val existingCost = editing?.cost

    val fallbackCategory = remember(categories, existingProduct) {
        categories.firstOrNull { it.id == existingProduct?.categoryId } ?: categories.firstOrNull()
    }

    var selectedCategory by remember(categories) { mutableStateOf(fallbackCategory) }
    var catMenuExpanded by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf(existingProduct?.name ?: "") }
    var subCategory by remember { mutableStateOf(existingProduct?.subCategory ?: "") }
    var sku by remember { mutableStateOf(existingProduct?.skuOrBarcode ?: "") }
    var unit by remember {
        mutableStateOf(
            existingProduct?.unit
                ?: fallbackCategory?.defaultUnits?.firstOrNull()
                ?: if (lang == AppLang.BN) "পিস" else "piece"
        )
    }
    var purchasePriceText by remember {
        mutableStateOf(existingCost?.let { paisaToPlainTakaInput(it.purchasePricePaisa) } ?: "")
    }
    var sellingPriceText by remember {
        mutableStateOf(existingProduct?.let { paisaToPlainTakaInput(it.sellingPricePaisa) } ?: "")
    }
    var qtyText by remember {
        mutableStateOf(existingProduct?.let { qtyToPlainInput(it.quantity) } ?: "0")
    }
    var lowStockText by remember {
        mutableStateOf(existingProduct?.let { qtyToPlainInput(it.lowStockLimit) } ?: "5")
    }
    var supplierName by remember { mutableStateOf(existingProduct?.supplierName ?: "") }
    var photoPath by remember { mutableStateOf(existingProduct?.photoUri) }

    val extraMap = remember {
        mutableStateMapOf<String, String>().apply {
            existingProduct?.extraAttributes?.forEach { (k, v) -> put(k, v) }
        }
    }

    var errorText by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = copyPhotoToPrivateStorage(context, uri)
                if (savedPath != null) photoPath = savedPath
            }
        }
    }

    val liveSellPaisa = parseTakaToPaisa(sellingPriceText)
    val liveBuyPaisa = parseTakaToPaisa(purchasePriceText)
    val liveMarginPaisa = if (liveSellPaisa != null && liveBuyPaisa != null) liveSellPaisa - liveBuyPaisa else null

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (editing == null) strings.addProduct else strings.editProduct)
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.cancel)
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(52.dp),
                    ) {
                        Text(strings.cancel)
                    }
                    Button(
                        onClick = {
                            val cat = selectedCategory
                            val sellP = parseTakaToPaisa(sellingPriceText)
                            val buyP = if (purchasePriceText.isBlank()) 0L else parseTakaToPaisa(purchasePriceText)
                            val qty = parseQty(qtyText)
                            val low = if (lowStockText.isBlank()) 5.0 else parseQty(lowStockText)

                            when {
                                name.trim().isEmpty() -> errorText = strings.errNameRequired
                                cat == null -> errorText = strings.errCategoryRequired
                                unit.trim().isEmpty() -> errorText = strings.errUnitRequired
                                sellP == null -> errorText = strings.errPriceInvalid
                                buyP == null -> errorText = strings.errPriceInvalid
                                qty == null || low == null -> errorText = strings.errQtyInvalid
                                else -> {
                                    errorText = null
                                    onSave(
                                        name.trim(),
                                        cat,
                                        subCategory.trim().ifEmpty { null },
                                        sku.trim().ifEmpty { null },
                                        unit.trim(),
                                        sellP,
                                        buyP,
                                        qty,
                                        low,
                                        supplierName.trim().ifEmpty { null },
                                        photoPath,
                                        extraMap.toMap(),
                                    )
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(52.dp)
                            .testTag("product_save_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(strings.save, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        },
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (errorText != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = errorText ?: "",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            // Photo Picker (Zero-permission Android Photo Picker)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (!photoPath.isNullOrBlank()) {
                        AsyncImage(
                            model = File(photoPath!!),
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = strings.pickPhotoLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("pick_product_photo_button"),
                        ) {
                            Text(if (photoPath == null) strings.pickPhotoLabel else strings.changePhotoLabel)
                        }
                        if (photoPath != null) {
                            IconButton(onClick = { photoPath = null }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = strings.removePhotoLabel,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                    Text(
                        text = strings.photoLocalNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Product Name
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(strings.productNameLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input"),
            )

            // Category Dropdown
            if (categories.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = catMenuExpanded,
                    onExpandedChange = { catMenuExpanded = it },
                ) {
                    OutlinedTextField(
                        value = selectedCategory?.displayName(lang) ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.categoryLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catMenuExpanded) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = catMenuExpanded,
                        onDismissRequest = { catMenuExpanded = false },
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.displayName(lang)) },
                                onClick = {
                                    selectedCategory = cat
                                    if (cat.defaultUnits.isNotEmpty() && unit !in cat.defaultUnits) {
                                        unit = cat.defaultUnits.first()
                                    }
                                    catMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            }

            // Tailored Sub-categories Chips
            val subOptions = selectedCategory?.subCategories.orEmpty()
            if (subOptions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.subCategoryLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        subOptions.forEach { sub ->
                            FilterChip(
                                selected = subCategory == sub,
                                onClick = { subCategory = if (subCategory == sub) "" else sub },
                                label = { Text(sub) },
                            )
                        }
                    }
                }
            }

            // SKU / Barcode + Quick Auto-generate
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = sku,
                    onValueChange = { sku = it },
                    label = { Text(strings.skuLabel) },
                    leadingIcon = { Icon(Icons.Rounded.QrCode2, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = {
                        val code = "AD-${(100000..999999).random()}"
                        sku = code
                    },
                    modifier = Modifier.testTag("generate_sku_button"),
                ) {
                    Text(strings.autoGenerateSku)
                }
            }

            // Tailored Unit Selection
            val unitOptions = selectedCategory?.defaultUnits.orEmpty()
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.unitLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (unitOptions.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        unitOptions.forEach { u ->
                            FilterChip(
                                selected = unit == u,
                                onClick = { unit = u },
                                label = { Text(u) },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Purchase Price (Owner-only) & Selling Price
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = purchasePriceText,
                    onValueChange = { purchasePriceText = it },
                    label = { Text(strings.purchasePriceShort + " (৳)") },
                    supportingText = { Text(strings.hiddenForSalesman, style = MaterialTheme.typography.bodySmall) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_cost_input"),
                )
                OutlinedTextField(
                    value = sellingPriceText,
                    onValueChange = { sellingPriceText = it },
                    label = { Text(strings.sellingPriceShort + " (৳) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_price_input"),
                )
            }

            // Live Unit Profit Margin Preview
            if (liveMarginPaisa != null) {
                val positive = liveMarginPaisa >= 0L
                Surface(
                    color = if (positive) statusColors.wellStockedContainer else statusColors.outOfStockContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.marginLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (positive) statusColors.wellStocked else statusColors.outOfStock,
                        )
                        Text(
                            text = formatTaka(liveMarginPaisa, lang),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (positive) statusColors.wellStocked else statusColors.outOfStock,
                        )
                    }
                }
            }

            // Quantity & Low Stock Limit
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text(strings.quantityLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_qty_input"),
                )
                OutlinedTextField(
                    value = lowStockText,
                    onValueChange = { lowStockText = it },
                    label = { Text(strings.lowStockLimitLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            // Supplier Name
            OutlinedTextField(
                value = supplierName,
                onValueChange = { supplierName = it },
                label = { Text(strings.supplierLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            // Tailored Category-Specific Extra Fields (e.g., Pharmacy Batch/Expiry, Clothing Size/Color, Mobile IMEI)
            val fieldKeys = selectedCategory?.customFields.orEmpty()
            val fieldSpecs = fieldKeys.mapNotNull { BusinessCategoryCatalog.allCustomFields[it] }
            if (fieldSpecs.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "${strings.specialFieldsLabel} • ${selectedCategory?.displayName(lang) ?: ""}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        fieldSpecs.forEach { spec ->
                            OutlinedTextField(
                                value = extraMap[spec.key] ?: "",
                                onValueChange = { extraMap[spec.key] = it },
                                label = { Text(spec.label(lang)) },
                                placeholder = { Text(spec.placeholder(lang)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

private suspend fun copyPhotoToPrivateStorage(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, "product_photos").apply { mkdirs() }
            val dest = File(dir, "prod_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }
