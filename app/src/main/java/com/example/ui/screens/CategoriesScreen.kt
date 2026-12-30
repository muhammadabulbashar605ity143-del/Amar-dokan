package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLang
import com.example.data.BusinessCategoryCatalog
import com.example.data.BusinessCategoryTemplate
import com.example.data.BusinessUnit
import com.example.data.Shop
import com.example.data.ShopCategory
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.categoryIcon
import com.example.ui.i18n.AppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoriesScreen(
    shop: Shop,
    categories: List<ShopCategory>,
    businesses: List<BusinessUnit>,
    isOwnerView: Boolean,
    strings: AppStrings,
    lang: AppLang,
    onAddTemplateCategory: (BusinessCategoryTemplate) -> Unit,
    onAddCustomCategory: (nameBn: String, nameEn: String, units: List<String>, subs: List<String>) -> Unit,
    onDeleteCategory: (ShopCategory) -> Unit,
    onAddBusiness: (name: String, categoryKey: String) -> Unit,
    onDeleteBusiness: (BusinessUnit) -> Unit,
) {
    val canEdit = isOwnerView && !shop.isExpired()
    var search by remember { mutableStateOf("") }
    var showCustomCatDialog by remember { mutableStateOf(false) }
    var showBusinessDialog by remember { mutableStateOf(false) }
    var pendingDeleteCat by remember { mutableStateOf<ShopCategory?>(null) }
    var pendingDeleteBiz by remember { mutableStateOf<BusinessUnit?>(null) }

    val existingTemplateKeys = remember(categories) {
        categories.map { it.baseCategoryKey }.toSet()
    }

    val filteredTemplates = remember(search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) BusinessCategoryCatalog.categories
        else BusinessCategoryCatalog.categories.filter {
            it.nameBn.lowercase().contains(q) ||
                it.nameEn.lowercase().contains(q) ||
                it.key.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Action buttons row (Owner)
        if (canEdit) {
            item(key = "cat_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { showCustomCatDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("add_custom_category_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.addCustomCategory, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { showBusinessDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("add_business_button"),
                    ) {
                        Icon(Icons.Rounded.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.addBusiness, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Active Categories
        item(key = "active_cat_header") {
            Text(
                text = "${strings.activeCategoriesTitle} (${categories.size})",
                style = MaterialTheme.typography.titleMedium,
            )
        }

        items(categories, key = { it.id }) { cat ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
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
                                imageVector = categoryIcon(cat.iconKey),
                                contentDescription = cat.displayName(lang),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.displayName(lang), style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = cat.defaultUnits.take(5).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (canEdit && categories.size > 1) {
                            IconButton(onClick = { pendingDeleteCat = cat }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = strings.delete,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    if (cat.subCategories.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            cat.subCategories.forEach { sub ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Extra Businesses inside the same shop
        item(key = "biz_header") {
            Spacer(Modifier.height(6.dp))
            Text(strings.extraBusinessesTitle, style = MaterialTheme.typography.titleMedium)
        }

        if (businesses.isEmpty()) {
            item(key = "biz_empty") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = strings.noExtraBusiness,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        } else {
            items(businesses, key = { it.id }) { biz ->
                val tmpl = BusinessCategoryCatalog.findByKey(biz.categoryKey)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(biz.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = tmpl.name(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (canEdit) {
                            IconButton(onClick = { pendingDeleteBiz = biz }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = strings.delete,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Browse All 32 Templates
        item(key = "templates_header") {
            Spacer(Modifier.height(6.dp))
            Text(strings.browseTemplatesTitle, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(strings.searchCategoryHint) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        items(filteredTemplates, key = { "tmpl_${it.key}" }) { tmpl ->
            val added = tmpl.key in existingTemplateKeys
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = categoryIcon(tmpl.iconKey),
                        contentDescription = tmpl.name(lang),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tmpl.name(lang), style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = tmpl.units(lang).take(4).joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (added) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = strings.alreadyAdded,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                strings.alreadyAdded,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    } else if (canEdit) {
                        TextButton(onClick = { onAddTemplateCategory(tmpl) }) {
                            Text(strings.addToShop)
                        }
                    }
                }
            }
        }
    }

    if (showCustomCatDialog) {
        CustomCategoryDialog(
            strings = strings,
            onDismiss = { showCustomCatDialog = false },
            onSave = { bn, en, units, subs ->
                onAddCustomCategory(bn, en, units, subs)
                showCustomCatDialog = false
            },
        )
    }

    if (showBusinessDialog) {
        AddBusinessDialog(
            strings = strings,
            lang = lang,
            onDismiss = { showBusinessDialog = false },
            onSave = { name, key ->
                onAddBusiness(name, key)
                showBusinessDialog = false
            },
        )
    }

    val delCat = pendingDeleteCat
    if (delCat != null) {
        ConfirmDeleteDialog(
            title = strings.delete,
            body = delCat.displayName(lang),
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                onDeleteCategory(delCat)
                pendingDeleteCat = null
            },
            onDismiss = { pendingDeleteCat = null },
        )
    }

    val delBiz = pendingDeleteBiz
    if (delBiz != null) {
        ConfirmDeleteDialog(
            title = strings.delete,
            body = delBiz.name,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                onDeleteBusiness(delBiz)
                pendingDeleteBiz = null
            },
            onDismiss = { pendingDeleteBiz = null },
        )
    }
}

@Composable
private fun CustomCategoryDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (bn: String, en: String, units: List<String>, subs: List<String>) -> Unit,
) {
    var nameBn by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var unitsText by remember { mutableStateOf("") }
    var subsText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addCustomCategory) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nameBn,
                    onValueChange = { nameBn = it; error = null },
                    label = { Text(strings.customCatNameBnLabel) },
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = nameEn,
                    onValueChange = { nameEn = it },
                    label = { Text(strings.customCatNameEnLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = unitsText,
                    onValueChange = { unitsText = it },
                    label = { Text(strings.customCatUnitsLabel) },
                    placeholder = { Text("পিস, কেজি, বক্স") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = subsText,
                    onValueChange = { subsText = it },
                    label = { Text(strings.customCatSubsLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nameBn.trim().isEmpty()) {
                        error = strings.errNameRequired
                    } else {
                        val units = unitsText.split(",", "،").map { it.trim() }.filter { it.isNotEmpty() }
                        val subs = subsText.split(",", "،").map { it.trim() }.filter { it.isNotEmpty() }
                        onSave(nameBn.trim(), nameEn.trim(), units, subs)
                    }
                }
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}

@Composable
private fun AddBusinessDialog(
    strings: AppStrings,
    lang: AppLang,
    onDismiss: () -> Unit,
    onSave: (name: String, categoryKey: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var selectedKey by remember { mutableStateOf("grocery") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addBusiness) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text(strings.businessNameLabel) },
                    placeholder = { Text(BusinessCategoryCatalog.findByKey(selectedKey).name(lang)) },
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BusinessCategoryCatalog.categories.take(10).forEach { cat ->
                        androidx.compose.material3.FilterChip(
                            selected = selectedKey == cat.key,
                            onClick = { selectedKey = cat.key },
                            label = { Text(cat.name(lang)) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) error = strings.errNameRequired
                    else onSave(name.trim(), selectedKey)
                }
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}
