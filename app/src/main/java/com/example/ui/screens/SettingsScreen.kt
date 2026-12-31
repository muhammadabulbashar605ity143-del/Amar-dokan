package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AppLang
import com.example.data.Shop
import com.example.data.ShopMember
import com.example.data.ThemeMode
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.TrialStatusBanner
import com.example.ui.i18n.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@Composable
fun SettingsScreen(
    shop: Shop,
    userEmail: String?,
    userDisplayName: String?,
    members: List<ShopMember>,
    lang: AppLang,
    themeMode: ThemeMode,
    previewAsSalesman: Boolean,
    isBusy: Boolean,
    isAdmin: Boolean = false,
    pendingPaymentsCount: Int = 0,
    strings: AppStrings,
    onLanguageChange: (AppLang) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onUpdateShopProfile: (
        shopName: String,
        shopPhone: String?,
        shopAddress: String?,
        shopPhotoUri: String?,
        onDone: () -> Unit,
    ) -> Unit,
    onTogglePreviewAsSalesman: (Boolean) -> Unit,
    onAddSalesman: (username: String, fullName: String, email: String?, notes: String?) -> Unit,
    onToggleSalesmanActive: (ShopMember, Boolean) -> Unit,
    onDeleteSalesman: (ShopMember) -> Unit,
    onShowGuide: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onUpdateMarketRole: (String) -> Unit = {},
    isBuyerMode: Boolean = false,
    onSignOut: () -> Unit,
) {
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAddSalesmanDialog by remember { mutableStateOf(false) }
    var pendingDeleteMember by remember { mutableStateOf<ShopMember?>(null) }

    var langExpanded by remember { mutableStateOf(false) }
    var themeExpanded by remember { mutableStateOf(false) }
    var marketRoleExpanded by remember { mutableStateOf(false) }
    var teamExpanded by remember { mutableStateOf(false) }
    var accountExpanded by remember { mutableStateOf(false) }

    val currentLangLabel = if (lang == AppLang.BN) "বাংলা" else "English"
    val currentThemeLabel = when (themeMode) {
        ThemeMode.SYSTEM -> strings.themeSystem
        ThemeMode.LIGHT -> strings.themeLight
        ThemeMode.DARK -> strings.themeDark
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!isBuyerMode) {
            item(key = "trial") {
                TrialStatusBanner(shop = shop, strings = strings, onClick = onOpenSubscription)
            }
        }

        // Admin Panel Entry (Strictly visible to app admin only)
        if (isAdmin) {
            item(key = "admin_panel_entry") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenAdminPanel)
                        .testTag("settings_admin_panel_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.adminPanelTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Text(
                                text = strings.adminPanelSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                            )
                        }
                        if (pendingPaymentsCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                            ) {
                                Text(
                                    text = pendingPaymentsCount.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
        }

        // 1. Shop Profile Hero Card
        item(key = "shop_profile_card") {
            ShopProfileHeroCard(
                shop = shop,
                userDisplayName = userDisplayName,
                userEmail = userEmail,
                strings = strings,
                onEditClick = { showEditProfileDialog = true },
            )
        }

        // Mobile & Accessories Marketplace Role Dropdown (Seller / Buyer)
        if (shop.isMobileShop()) {
            item(key = "market_role_dropdown") {
                val roleLabel = when (shop.marketRole) {
                    "seller" -> strings.marketRoleSellerTitle
                    "buyer" -> strings.marketRoleBuyerTitle
                    else -> strings.marketRoleChoosePrompt
                }
                SettingsDropdownCard(
                    icon = Icons.Rounded.Storefront,
                    title = strings.marketRoleSettingTitle,
                    subtitle = roleLabel,
                    expanded = marketRoleExpanded,
                    onToggle = { marketRoleExpanded = !marketRoleExpanded },
                    headerTestTag = "settings_market_role_dropdown",
                ) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        SegmentedButton(
                            selected = shop.marketRole == "seller",
                            onClick = { onUpdateMarketRole("seller") },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            label = { Text(strings.marketRoleSellerTitle, maxLines = 1) },
                            modifier = Modifier.testTag("settings_role_seller"),
                        )
                        SegmentedButton(
                            selected = shop.marketRole == "buyer",
                            onClick = { onUpdateMarketRole("buyer") },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            label = { Text(strings.marketRoleBuyerTitle, maxLines = 1) },
                            modifier = Modifier.testTag("settings_role_buyer"),
                        )
                    }
                }
            }
        }

        // 2. Language Dropdown Card
        item(key = "lang_dropdown") {
            SettingsDropdownCard(
                icon = Icons.Rounded.Language,
                title = strings.languageLabel,
                subtitle = currentLangLabel,
                expanded = langExpanded,
                onToggle = { langExpanded = !langExpanded },
                headerTestTag = "settings_lang_dropdown",
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    SegmentedButton(
                        selected = lang == AppLang.BN,
                        onClick = { onLanguageChange(AppLang.BN) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        label = { Text("বাংলা", maxLines = 1) },
                        modifier = Modifier.testTag("settings_lang_bn"),
                    )
                    SegmentedButton(
                        selected = lang == AppLang.EN,
                        onClick = { onLanguageChange(AppLang.EN) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        label = { Text("English", maxLines = 1) },
                        modifier = Modifier.testTag("settings_lang_en"),
                    )
                }
            }
        }

        // 3. Theme Dropdown Card
        item(key = "theme_dropdown") {
            SettingsDropdownCard(
                icon = Icons.Rounded.Palette,
                title = strings.themeLabel,
                subtitle = currentThemeLabel,
                expanded = themeExpanded,
                onToggle = { themeExpanded = !themeExpanded },
                headerTestTag = "settings_theme_dropdown",
            ) {
                val themes = listOf(
                    ThemeMode.SYSTEM to strings.themeSystem,
                    ThemeMode.LIGHT to strings.themeLight,
                    ThemeMode.DARK to strings.themeDark,
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    themes.forEachIndexed { idx, (mode, label) ->
                        SegmentedButton(
                            selected = themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(idx, themes.size),
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }
        }

        // 4. Subscription (bKash) Action Card
        if (!isBuyerMode) {
            item(key = "subscription_row_card") {
                SettingsActionRowCard(
                    icon = Icons.Rounded.Payment,
                    title = strings.subscriptionTitle,
                    subtitle = strings.subscriptionRowSubtitle,
                    onClick = onOpenSubscription,
                    testTag = "settings_subscription_row",
                )
            }
        }

        // 5. Team & Security Dropdown Card
        if (!isBuyerMode) {
        item(key = "team_security_dropdown") {
            val teamCountSubtitle = if (lang == AppLang.BN) {
                "${members.size} জন সেলসম্যান"
            } else {
                "${members.size} salesmen"
            }
            SettingsDropdownCard(
                icon = Icons.Rounded.Shield,
                title = strings.roleSecurityTitle,
                subtitle = teamCountSubtitle,
                expanded = teamExpanded,
                onToggle = { teamExpanded = !teamExpanded },
                headerTestTag = "settings_team_dropdown",
            ) {
                // Preview Salesman View Switch Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTogglePreviewAsSalesman(!previewAsSalesman) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SettingsIconBadge(icon = Icons.Rounded.Visibility)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.previewAsSalesman,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.previewAsSalesmanSub,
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

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )

                // Add Salesman button row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = teamCountSubtitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = { showAddSalesmanDialog = true },
                        modifier = Modifier.testTag("add_salesman_button"),
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.addSalesman, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (members.isEmpty()) {
                    Text(
                        text = strings.noSalesmenYet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                } else {
                    members.forEachIndexed { idx, member ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = member.displayName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = member.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val info = buildList {
                                    add("@${member.username}")
                                    if (!member.email.isNullOrBlank()) add(member.email)
                                    add(if (member.active) strings.activeLabel else strings.disabledLabel)
                                }.joinToString(" • ")
                                Text(
                                    text = info,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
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
                        if (idx < members.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            )
                        }
                    }
                }

                // Subtle Security Note Panel
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = strings.roleSecurityNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = strings.emailAuthNotice,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }
        }
        }

        // 6. Quick Guide Action Card
        if (!isBuyerMode) {
            item(key = "guide_row_card") {
                SettingsActionRowCard(
                    icon = Icons.Rounded.HelpOutline,
                    title = strings.showGuide,
                    subtitle = null,
                    onClick = onShowGuide,
                    testTag = "settings_guide_row",
                )
            }
        }

        // 7. Account / Sign Out Dropdown Card
        item(key = "account_dropdown") {
            SettingsDropdownCard(
                icon = Icons.Rounded.Logout,
                title = strings.accountSectionTitle,
                subtitle = userEmail?.takeIf { it.isNotBlank() } ?: userDisplayName,
                expanded = accountExpanded,
                onToggle = { accountExpanded = !accountExpanded },
                headerTestTag = "settings_account_dropdown",
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onSignOut)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("settings_sign_out_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.errorContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Logout,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = strings.signOut,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                    )
                }
            }
        }

        item(key = "footer_note") {
            Text(
                text = strings.phaseNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }

    if (showEditProfileDialog) {
        EditShopProfileDialog(
            shop = shop,
            isBusy = isBusy,
            strings = strings,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, phone, address, photoUri ->
                onUpdateShopProfile(name, phone, address, photoUri) {
                    showEditProfileDialog = false
                }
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
private fun ShopProfileHeroCard(
    shop: Shop,
    userDisplayName: String?,
    userEmail: String?,
    strings: AppStrings,
    onEditClick: () -> Unit,
) {
    val hasPhoto = !shop.shopPhotoUri.isNullOrBlank() && remember(shop.shopPhotoUri) {
        File(shop.shopPhotoUri).exists()
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shop_profile_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Circular Shop Avatar with Camera badge
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clickable(onClick = onEditClick)
                        .testTag("shop_profile_photo_btn"),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (hasPhoto && shop.shopPhotoUri != null) {
                            AsyncImage(
                                model = File(shop.shopPhotoUri),
                                contentDescription = shop.shopName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = Icons.Rounded.Storefront,
                                    contentDescription = shop.shopName,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .size(26.dp)
                            .align(Alignment.BottomEnd),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = strings.editShopProfile,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = shop.shopName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = shop.businessCategoryName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Clean Info Rows
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfileInfoLine(
                    icon = Icons.Rounded.Phone,
                    text = shop.shopPhone?.takeIf { it.isNotBlank() } ?: strings.addPhonePrompt,
                    isPlaceholder = shop.shopPhone.isNullOrBlank(),
                    onClick = if (shop.shopPhone.isNullOrBlank()) onEditClick else null,
                )
                ProfileInfoLine(
                    icon = Icons.Rounded.LocationOn,
                    text = shop.shopAddress?.takeIf { it.isNotBlank() } ?: strings.addAddressPrompt,
                    isPlaceholder = shop.shopAddress.isNullOrBlank(),
                    onClick = if (shop.shopAddress.isNullOrBlank()) onEditClick else null,
                )
                val ownerLine = listOfNotNull(
                    userDisplayName?.takeIf { it.isNotBlank() },
                    userEmail?.takeIf { it.isNotBlank() },
                ).joinToString(" • ")
                if (ownerLine.isNotEmpty()) {
                    ProfileInfoLine(
                        icon = Icons.Rounded.Email,
                        text = ownerLine,
                        isPlaceholder = false,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = strings.offlineReadyLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onEditClick,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("edit_shop_profile_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.editShopProfile,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun ProfileInfoLine(
    icon: ImageVector,
    text: String,
    isPlaceholder: Boolean,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick) else it }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isPlaceholder) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f) else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isPlaceholder) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SettingsDropdownCard(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    expanded: Boolean,
    onToggle: () -> Unit,
    headerTestTag: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (expanded) 1.2.dp else 1.dp,
            color = if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
        ),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag(headerTestTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SettingsIconBadge(icon = icon)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    )
                    content()
                }
            }
        }
    }
}

@Composable
private fun SettingsActionRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsIconBadge(icon = icon)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsRowHeader(
    icon: ImageVector,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SettingsIconBadge(icon = icon)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SettingsIconBadge(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun EditShopProfileDialog(
    shop: Shop,
    isBusy: Boolean,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (shopName: String, phone: String?, address: String?, photoUri: String?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember(shop.id) { mutableStateOf(shop.shopName) }
    var phone by remember(shop.id) { mutableStateOf(shop.shopPhone.orEmpty()) }
    var address by remember(shop.id) { mutableStateOf(shop.shopAddress.orEmpty()) }
    var photoPath by remember(shop.id) { mutableStateOf(shop.shopPhotoUri) }
    var isCopyingPhoto by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isCopyingPhoto = true
                val savedPath = copyShopPhotoToInternalStorage(context, uri)
                if (savedPath != null) {
                    photoPath = savedPath
                }
                isCopyingPhoto = false
            }
        }
    }

    val photoExists = !photoPath.isNullOrBlank() && remember(photoPath) { File(photoPath!!).exists() }

    AlertDialog(
        onDismissRequest = { if (!isBusy && !isCopyingPhoto) onDismiss() },
        title = {
            Text(
                text = strings.editShopProfile,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Shop Photo Picker Section
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isCopyingPhoto) {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("dialog_pick_shop_photo"),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            if (photoExists && photoPath != null) {
                                AsyncImage(
                                    model = File(photoPath!!),
                                    contentDescription = strings.shopProfileTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.Rounded.Storefront,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp),
                                    )
                                }
                            }
                        }
                        if (isCopyingPhoto) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isCopyingPhoto,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (photoExists) strings.changePhotoLabel else strings.shopPhotoAddLabel,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        if (photoExists) {
                            TextButton(
                                onClick = { photoPath = null },
                                enabled = !isCopyingPhoto,
                            ) {
                                Text(
                                    text = strings.removePhotoLabel,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                    Text(
                        text = strings.photoLocalNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = null
                    },
                    label = { Text(strings.shopNameLabel) },
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_shop_name_input"),
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 30) phone = it },
                    label = { Text(strings.shopPhoneLabel) },
                    placeholder = { Text(strings.shopPhoneHint) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_shop_phone_input"),
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { if (it.length <= 300) address = it },
                    label = { Text(strings.shopAddressLabel) },
                    placeholder = { Text(strings.shopAddressHint) },
                    minLines = 2,
                    maxLines = 3,
                    leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_shop_address_input"),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && !isCopyingPhoto,
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        nameError = strings.errNameRequired
                    } else {
                        onSave(
                            trimmedName,
                            phone.trim().ifEmpty { null },
                            address.trim().ifEmpty { null },
                            photoPath?.trim()?.ifEmpty { null },
                        )
                    }
                },
                modifier = Modifier.testTag("profile_save_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isBusy && !isCopyingPhoto,
                onClick = onDismiss,
            ) { Text(strings.cancel) }
        },
    )
}

private suspend fun copyShopPhotoToInternalStorage(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "shop_photos").apply { mkdirs() }
            val dest = File(dir, "shop_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            dest.absolutePath
        }.getOrNull()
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
