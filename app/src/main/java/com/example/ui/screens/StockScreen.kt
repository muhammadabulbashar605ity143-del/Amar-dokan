package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppLang
import com.example.data.Product
import com.example.data.ProductWithCost
import com.example.data.Shop
import com.example.data.StockFilter
import com.example.data.StockLog
import com.example.data.formatDhakaDateTime
import com.example.data.formatNumberForLang
import com.example.data.formatQty
import com.example.data.parseQty
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StockStatusBadge
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalDokanStatusColors
import com.example.ui.viewmodel.InventoryMetrics

@Composable
fun StockScreen(
    shop: Shop,
    products: List<ProductWithCost>,
    metrics: InventoryMetrics,
    stockLogs: List<StockLog>,
    isOwnerView: Boolean,
    strings: AppStrings,
    lang: AppLang,
    onQuickAdjust: (product: Product, changeType: String, newQty: Double, note: String?) -> Unit,
) {
    val canEdit = isOwnerView && !shop.isExpired()
    val statusColors = LocalDokanStatusColors.current

    var localFilter by remember { mutableStateOf(StockFilter.ALL) }
    var dialogProduct by remember { mutableStateOf<Product?>(null) }

    val filtered = remember(products, localFilter) {
        products.filter { pwc ->
            val p = pwc.product
            when (localFilter) {
                StockFilter.ALL -> true
                StockFilter.OUT -> p.outOfStock
                StockFilter.LOW -> p.lowStock
                StockFilter.WELL -> !p.outOfStock && !p.lowStock
            }
        }.sortedWith(
            compareByDescending<ProductWithCost> { it.product.outOfStock }
                .thenByDescending { it.product.lowStock }
                .thenBy { it.product.quantity }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Inventory Health Card with custom Canvas stacked bar
        item(key = "health_card") {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings.stockHealthTitle, style = MaterialTheme.typography.titleMedium)

                    val total = metrics.totalItems.coerceAtLeast(1).toFloat()
                    val wellColor = statusColors.wellStocked
                    val lowColor = statusColors.lowStock
                    val outColor = statusColors.outOfStock
                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                    ) {
                        drawRoundRect(
                            color = trackColor,
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        )
                        if (metrics.totalItems > 0) {
                            var x = 0f
                            val wellW = (metrics.wellStockedCount / total) * size.width
                            val lowW = (metrics.lowStockCount / total) * size.width
                            val outW = (metrics.outOfStockCount / total) * size.width
                            if (wellW > 0f) {
                                drawRect(wellColor, Offset(x, 0f), Size(wellW, size.height))
                                x += wellW
                            }
                            if (lowW > 0f) {
                                drawRect(lowColor, Offset(x, 0f), Size(lowW, size.height))
                                x += lowW
                            }
                            if (outW > 0f) {
                                drawRect(outColor, Offset(x, 0f), Size(outW, size.height))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        HealthLegendDot(statusColors.wellStocked, "${strings.filterWell}: ${formatNumberForLang(metrics.wellStockedCount, lang)}")
                        HealthLegendDot(statusColors.lowStock, "${strings.filterLow}: ${formatNumberForLang(metrics.lowStockCount, lang)}")
                        HealthLegendDot(statusColors.outOfStock, "${strings.filterOut}: ${formatNumberForLang(metrics.outOfStockCount, lang)}")
                    }
                }
            }
        }

        // Filter Chips
        item(key = "stock_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    StockFilter.ALL to strings.filterAll,
                    StockFilter.OUT to strings.filterOut,
                    StockFilter.LOW to strings.filterLow,
                    StockFilter.WELL to strings.filterWell,
                ).forEach { (f, label) ->
                    FilterChip(
                        selected = localFilter == f,
                        onClick = { localFilter = f },
                        label = { Text(label) },
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty_stock") {
                EmptyStatePanel(
                    icon = Icons.Rounded.Inventory2,
                    title = strings.emptyFilterTitle,
                    subtitle = strings.emptyProductsSubtitle,
                )
            }
        } else {
            items(filtered, key = { it.product.id }) { pwc ->
                val p = pwc.product
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                StockStatusBadge(lowStock = p.lowStock, outOfStock = p.outOfStock, strings = strings)
                                Text(
                                    text = "${formatQty(p.quantity, lang)} ${p.unit}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        if (canEdit) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val next = (p.quantity - 1.0).coerceAtLeast(0.0)
                                        onQuickAdjust(p, "adjust_out", next, null)
                                    },
                                    enabled = p.quantity > 0.0,
                                    modifier = Modifier.testTag("stock_minus_${p.id}"),
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = strings.reduceStock)
                                }
                                TextButton(
                                    onClick = { dialogProduct = p },
                                    modifier = Modifier.testTag("stock_modal_${p.id}"),
                                ) {
                                    Text(strings.adjustStock, style = MaterialTheme.typography.labelMedium)
                                }
                                IconButton(
                                    onClick = {
                                        onQuickAdjust(p, "restock", p.quantity + 1.0, null)
                                    },
                                    modifier = Modifier.testTag("stock_plus_${p.id}"),
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = strings.restock,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Audit History (Owner Only)
        item(key = "history_header") {
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (isOwnerView) Icons.Rounded.History else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(strings.recentLogsTitle, style = MaterialTheme.typography.titleMedium)
            }
        }

        if (!isOwnerView) {
            item(key = "owner_only_history") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = strings.ownerOnlyHistory,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else if (stockLogs.isEmpty()) {
            item(key = "no_logs") {
                Text(
                    text = strings.noLogsYet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        } else {
            items(stockLogs.take(25), key = { it.id }) { log ->
                val isPositive = log.deltaQty >= 0.0
                val deltaText = "${if (isPositive) "+" else ""}${formatQty(log.deltaQty, lang)}"
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.productName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            val subtitle = buildList {
                                add(strings.logTypeLabel(log.changeType))
                                if (!log.note.isNullOrBlank()) add(log.note)
                                add(formatDhakaDateTime(log.createdAt, lang))
                            }.joinToString(" • ")
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = deltaText,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isPositive) statusColors.wellStocked else statusColors.outOfStock,
                            )
                            Text(
                                text = "→ ${formatQty(log.newQty, lang)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    val targetProduct = dialogProduct
    if (targetProduct != null) {
        StockAdjustDialog(
            product = targetProduct,
            strings = strings,
            lang = lang,
            onDismiss = { dialogProduct = null },
            onConfirm = { changeType, newQty, note ->
                onQuickAdjust(targetProduct, changeType, newQty, note)
                dialogProduct = null
            },
        )
    }
}

@Composable
private fun HealthLegendDot(
    color: androidx.compose.ui.graphics.Color,
    text: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(modifier = Modifier.size(10.dp)) {
            drawCircle(color = color)
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun StockAdjustDialog(
    product: Product,
    strings: AppStrings,
    lang: AppLang,
    onDismiss: () -> Unit,
    onConfirm: (changeType: String, newQty: Double, note: String?) -> Unit,
) {
    var mode by remember { mutableStateOf("restock") }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val modes = listOf(
        "restock" to strings.restock,
        "adjust_out" to strings.reduceStock,
        "set_exact" to strings.setExactStock,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(strings.adjustStock, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${product.name} (${formatQty(product.quantity, lang)} ${product.unit})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { idx, (key, label) ->
                        SegmentedButton(
                            selected = mode == key,
                            onClick = { mode = key; error = null },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                            label = { Text(label.substringBefore(" "), maxLines = 1) },
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = { Text("${strings.adjustAmountLabel} (${product.unit})") },
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("stock_adjust_amount_input"),
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text(strings.adjustNoteLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = parseQty(amountText)
                    if (amount == null) {
                        error = strings.errQtyInvalid
                    } else {
                        val nextQty = when (mode) {
                            "restock" -> product.quantity + amount
                            "adjust_out" -> (product.quantity - amount).coerceAtLeast(0.0)
                            else -> amount
                        }
                        onConfirm(mode, nextQty, noteText.trim().ifEmpty { null })
                    }
                },
                modifier = Modifier.testTag("stock_adjust_confirm_button"),
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        },
    )
}
