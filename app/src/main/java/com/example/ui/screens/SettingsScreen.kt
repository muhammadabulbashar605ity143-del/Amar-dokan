package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLang
import com.example.data.Shop
import com.example.data.ShopMember
import com.example.data.ThemeMode
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.TrialStatusBanner
import com.example.ui.i18n.AppStrings

@Composable
fun SettingsScreen(
    shop: Shop,
    userEmail: String?,
    userDisplayName: String?,
    members: List<ShopMember>,
    lang: AppLang,
    themeMode: ThemeMode,
    previewAsSalesman: Boolean,
    strings: AppStrings,
    onLanguageChange: (AppLang) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onRenameShop: (String) -> Unit,
    onTogglePreviewAsSalesman: (Boolean) -> Unit,
    onAddSalesman: (username: String, fullName: String, email: String?, notes: String?) -> Unit,
    onToggleSalesmanActive: (ShopMember, Boolean) -> Unit,
    onDeleteSalesman: (ShopMember) -> Unit,
    onShowGuide: () -> Unit,
    onSignOut: () -> Unit,
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var showAddSalesmanDialog by remember { mutableStateOf(false) }
    var pendingDeleteMember by remember { mutableStateOf<ShopMember?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "trial") {
            TrialStatusBanner(shop = shop, strings = strings)
        }

        // Shop Info Card
        item(key = "shop_info") {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.shopInfoTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { showRenameDialog = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = strings.editShopName, modifier = Modifier.size(20.dp))
                        }
                    }
                    Text(shop.shopName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(shop.businessCategoryName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Text(
                        text = listOfNotNull(userDisplayName, userEmail).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = strings.offlineReadyLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Language & Theme
        item(key = "appearance") {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings.appearanceTitle, style = MaterialTheme.typography.titleMedium)

                    Text(strings.languageLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = lang == AppLang.BN,
                            onClick = { onLanguageChange(AppLang.BN) },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            label = { Text("বাংলা") },
                            modifier = Modifier.testTag("settings_lang_bn"),
                        )
                        SegmentedButton(
                            selected = lang == AppLang.EN,
                            onClick = { onLanguageChange(AppLang.EN) },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            label = { Text("English") },
                            modifier = Modifier.testTag("settings_lang_en"),
                        )
                    }

                    Text(strings.themeLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val themes = listOf(
                        ThemeMode.SYSTEM to strings.themeSystem,
                        ThemeMode.LIGHT to strings.themeLight,
                        ThemeMode.DARK to strings.themeDark,
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        themes.forEachIndexed { idx, (mode, label) ->
                            SegmentedButton(
                                selected = themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, themes.size),
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }
        }

        // Salesman Accounts & RBAC Security
        item(key = "rbac_card") {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.roleSecurityTitle, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = strings.roleSecurityNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = strings.emailAuthNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp),
                        )
                    }

                    // Preview Salesman View Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.previewAsSalesman, style = MaterialTheme.typography.titleSmall)
                            Text(
                                strings.previewAsSalesmanSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = previewAsSalesman,
                            onCheckedChange = onTogglePreviewAsSalesman,
                            modifier = Modifier.testTag("preview_salesman_switch"),
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Button(
                        onClick = { showAddSalesmanDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("add_salesman_button"),
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.addSalesman)
                    }

                    if (members.isEmpty()) {
                        Text(
                            text = strings.noSalesmenYet,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        items(members, key = { it.id }) { member ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(member.displayName, style = MaterialTheme.typography.titleSmall)
                        val info = buildList {
                            add("@${member.username}")
                            if (!member.email.isNullOrBlank()) add(member.email)
                            add(if (member.active) strings.activeLabel else strings.disabledLabel)
                        }.joinToString(" • ")
                        Text(info, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = member.active,
                        onCheckedChange = { onToggleSalesmanActive(member, it) },
                    )
                    IconButton(onClick = { pendingDeleteMember = member }) {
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

        // Quick Guide & Sign Out
        item(key = "help_signout") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onShowGuide,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Icon(Icons.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.showGuide)
                }

                Button(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_sign_out_button"),
                ) {
                    Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signOut, fontWeight = FontWeight.SemiBold)
                }

                Text(
                    text = strings.phaseNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }

    if (showRenameDialog) {
        var name by remember { mutableStateOf(shop.shopName) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(strings.editShopName) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.shopNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.trim().isNotEmpty()) {
                            onRenameShop(name.trim())
                            showRenameDialog = false
                        }
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text(strings.cancel) }
            },
        )
    }

    if (showAddSalesmanDialog) {
        AddSalesmanDialog(
            strings = strings,
            onDismiss = { showAddSalesmanDialog = false },
            onSave = { user, full, email, notes ->
                onAddSalesman(user, full, email, notes)
                showAddSalesmanDialog = false
            },
        )
    }

    val delMember = pendingDeleteMember
    if (delMember != null) {
        ConfirmDeleteDialog(
            title = strings.delete,
            body = delMember.displayName,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                onDeleteSalesman(delMember)
                pendingDeleteMember = null
            },
            onDismiss = { pendingDeleteMember = null },
        )
    }
}

@Composable
private fun AddSalesmanDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (username: String, fullName: String, email: String?, notes: String?) -> Unit,
) {
    var username by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addSalesman) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (error != null) {
                    Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; error = null },
                    label = { Text(strings.salesmanNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it; error = null },
                    label = { Text(strings.salesmanUsernameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(strings.salesmanEmailLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.salesmanNotesLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        fullName.trim().isEmpty() -> error = strings.errNameRequired
                        username.trim().length < 2 -> error = strings.errUsernameInvalid
                        else -> onSave(
                            username.trim(),
                            fullName.trim(),
                            email.trim().ifEmpty { null },
                            notes.trim().ifEmpty { null },
                        )
                    }
                }
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}
