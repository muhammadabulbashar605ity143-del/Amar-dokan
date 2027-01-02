package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdminNotice
import com.example.data.AppLang
import com.example.data.DailySummaryMetrics
import com.example.data.MfsMetrics
import com.example.data.formatTaka
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.HomeAlertPeachBg
import com.example.ui.theme.HomeAlertPeachBorder
import com.example.ui.theme.HomeAlertPeachIconBg
import com.example.ui.theme.HomeAlertPillBg
import com.example.ui.theme.HomeAlertPillText
import com.example.ui.theme.HomeAlertSlateBg
import com.example.ui.theme.HomeAlertSlateBorder
import com.example.ui.theme.HomeAlertWarnIconBg
import com.example.ui.theme.HomeAmber
import com.example.ui.theme.HomeBlue
import com.example.ui.theme.HomeCardBorderLight
import com.example.ui.theme.HomeCoral
import com.example.ui.theme.HomeEmerald
import com.example.ui.theme.HomePurple
import com.example.ui.theme.HomeTeal

private fun formatTakaSpaced(paisa: Long, lang: AppLang): String =
    formatTaka(paisa, lang, showDecimals = false).replace("৳", "৳ ")

/**
 * Top 2x2 summary metric cards grid matching the exact reference dashboard design:
 *  - আজকের বিক্রি (Emerald)   | আজকের লাভ (Teal)
 *  - বাকি হিসাব (Amber)      | মোট খরচ (Coral Red)
 */
@Composable
fun HomeSummaryMetricsGrid(
    dailySummary: DailySummaryMetrics,
    mfsMetrics: MfsMetrics,
    isOwnerView: Boolean,
    strings: AppStrings,
    lang: AppLang,
    onOpenTodaySales: () -> Unit,
    onOpenTodayProfit: () -> Unit,
    onOpenDue: () -> Unit,
    onOpenExpense: () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val borderColor = if (isDark) MaterialTheme.colorScheme.outlineVariant else HomeCardBorderLight

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DashboardMetricCard(
                icon = Icons.Outlined.ReceiptLong,
                label = strings.homeTodaySale,
                value = if (isOwnerView) formatTakaSpaced(dailySummary.todaySalesPaisa, lang) else "—",
                accentColor = HomeEmerald,
                borderColor = borderColor,
                onClick = onOpenTodaySales,
                modifier = Modifier.weight(1f).testTag("home_metric_today_sale"),
            )
            DashboardMetricCard(
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                label = strings.homeTodayProfit,
                value = if (isOwnerView) formatTakaSpaced(dailySummary.todayProfitPaisa, lang) else "—",
                accentColor = HomeTeal,
                borderColor = borderColor,
                onClick = onOpenTodayProfit,
                modifier = Modifier.weight(1f).testTag("home_metric_today_profit"),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DashboardMetricCard(
                icon = Icons.Outlined.ReceiptLong,
                label = strings.homeDueAccount,
                value = if (isOwnerView) formatTakaSpaced(mfsMetrics.totalDuePaisa, lang) else "—",
                accentColor = HomeAmber,
                borderColor = borderColor,
                onClick = onOpenDue,
                modifier = Modifier.weight(1f).testTag("home_metric_due"),
            )
            DashboardMetricCard(
                icon = Icons.Outlined.AccountBalanceWallet,
                label = strings.homeTotalExpense,
                value = if (isOwnerView) formatTakaSpaced(dailySummary.todayExpensePaisa, lang) else "—",
                accentColor = HomeCoral,
                borderColor = borderColor,
                onClick = onOpenExpense,
                modifier = Modifier.weight(1f).testTag("home_metric_expense"),
            )
        }
    }
}

@Composable
private fun DashboardMetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 1.5.dp,
        modifier = modifier
            .height(84.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * "দ্রুত কাজ" 3x2 Quick Action grid matching the exact reference dashboard design:
 *  - নতুন বিক্রি (solid green) | পণ্য যোগ করুন (blue) | খরচ এন্ট্রি (red)
 *  - বাকি খাতা (amber)        | স্টক (teal)          | কাস্টমার (purple)
 */
@Composable
fun HomeQuickActionsSection(
    canEdit: Boolean,
    strings: AppStrings,
    onToggleMoreFolders: () -> Unit,
    onNewSale: () -> Unit,
    onAddProduct: () -> Unit,
    onAddExpense: () -> Unit,
    onOpenDueBook: () -> Unit,
    onOpenStock: () -> Unit,
    onOpenCustomers: () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val borderColor = if (isDark) MaterialTheme.colorScheme.outlineVariant else HomeCardBorderLight

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = strings.homeQuickActionsTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            IconButton(
                onClick = onToggleMoreFolders,
                modifier = Modifier.testTag("home_toggle_more_folders"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = strings.homeMoreFoldersToggle,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickActionTile(
                icon = Icons.Rounded.AddShoppingCart,
                label = strings.homeActionNewSale,
                containerColor = HomeEmerald,
                contentColor = Color.White,
                borderColor = HomeEmerald,
                elevation = 3.dp,
                onClick = onNewSale,
                modifier = Modifier.weight(1f).testTag("home_action_new_sale"),
            )
            QuickActionTile(
                icon = Icons.Rounded.Inventory2,
                label = strings.homeActionAddProduct,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = HomeBlue,
                borderColor = borderColor,
                elevation = 1.5.dp,
                onClick = { if (canEdit) onAddProduct() },
                enabled = canEdit,
                modifier = Modifier.weight(1f).testTag("home_action_add_product"),
            )
            QuickActionTile(
                icon = Icons.Outlined.AccountBalanceWallet,
                label = strings.homeActionExpenseEntry,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = HomeCoral,
                borderColor = borderColor,
                elevation = 1.5.dp,
                onClick = onAddExpense,
                modifier = Modifier.weight(1f).testTag("home_action_expense"),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickActionTile(
                icon = Icons.Outlined.ReceiptLong,
                label = strings.homeActionDueBook,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = HomeAmber,
                borderColor = borderColor,
                elevation = 1.5.dp,
                onClick = onOpenDueBook,
                modifier = Modifier.weight(1f).testTag("home_action_due_book"),
            )
            QuickActionTile(
                icon = Icons.Outlined.Inventory2,
                label = strings.homeActionStock,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = HomeTeal,
                borderColor = borderColor,
                elevation = 1.5.dp,
                onClick = onOpenStock,
                modifier = Modifier.weight(1f).testTag("home_action_stock"),
            )
            QuickActionTile(
                icon = Icons.Rounded.Group,
                label = strings.homeActionCustomers,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = HomePurple,
                borderColor = borderColor,
                elevation = 1.5.dp,
                onClick = onOpenCustomers,
                modifier = Modifier.weight(1f).testTag("home_action_customers"),
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    elevation: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = elevation,
        modifier = modifier
            .height(80.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) contentColor else contentColor.copy(alpha = 0.45f),
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                fontWeight = if (containerColor == HomeEmerald) FontWeight.Bold else FontWeight.SemiBold,
                color = if (enabled) contentColor else contentColor.copy(alpha = 0.45f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * "অ্যালার্ট" stacked alert cards matching the exact reference dashboard design:
 *  - Soft peach card: কম স্টক অ্যালার্ট + "দেখুন" pill
 *  - Soft slate card: বাকি আদায়ের রিমাইন্ডার
 *  - Optional admin notice alert card when live notices exist
 */
@Composable
fun HomeAlertsSection(
    lowStockCount: Int,
    dueCustomerCount: Int,
    adminNotices: List<AdminNotice>,
    strings: AppStrings,
    onViewLowStock: () -> Unit,
    onViewDueCustomers: () -> Unit,
    onViewAdminNotices: () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = strings.homeAlertsTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )

        // Low Stock Alert Card (Soft Peach Tint)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isDark) Color(0xFF2B1D17) else HomeAlertPeachBg,
            border = BorderStroke(1.dp, if (isDark) Color(0xFF533324) else HomeAlertPeachBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onViewLowStock)
                .testTag("home_alert_low_stock"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF47251A) else HomeAlertPeachIconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = HomeCoral,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = strings.homeLowStockAlertTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = strings.homeLowStockAlertSub(lowStockCount),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isDark) Color(0xFF4A3714) else HomeAlertPillBg,
                ) {
                    Text(
                        text = strings.homeViewBtn,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDark) Color(0xFFFCD34D) else HomeAlertPillText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // Due Collection Reminder Card (Soft Slate Tint)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isDark) Color(0xFF1D222B) else HomeAlertSlateBg,
            border = BorderStroke(1.dp, if (isDark) Color(0xFF333D4D) else HomeAlertSlateBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onViewDueCustomers)
                .testTag("home_alert_due_reminder"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF3F3416) else HomeAlertWarnIconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = HomeAmber,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = strings.homeDueReminderTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = strings.homeDueReminderSub(dueCustomerCount),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Admin Notice Card (shown only when active notices exist)
        if (adminNotices.isNotEmpty()) {
            val latest = adminNotices.first()
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.45f else 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onViewAdminNotices)
                    .testTag("home_alert_admin_notice"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = latest.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = latest.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
