package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong

enum class AppLang(val code: String) {
    BN("bn"),
    EN("en"),
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class StockFilter {
    ALL,
    LOW,
    OUT,
    WELL,
}

enum class AppTab {
    PRODUCTS,
    STOCK,
    CATEGORIES,
    MARKET,
    SETTINGS,
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val role: String = "owner",
    val shopId: String? = null,
    val preferredLang: String = "bn",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

const val ADMIN_EMAIL = "muhammadabulbashar605ity143@gmail.com"

fun isAppAdmin(email: String?): Boolean =
    email?.trim()?.lowercase() == ADMIN_EMAIL

@Keep
@IgnoreExtraProperties
data class Shop(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopName: String = "",
    val businessCategoryId: String = "",
    val businessCategoryName: String = "",
    val shopPhone: String? = null,
    val shopAddress: String? = null,
    val shopPhotoUri: String? = null,
    val ownerEmail: String? = null,
    val ownerName: String? = null,
    val staffUids: List<String> = emptyList(),
    val trialEndsAt: Timestamp? = null,
    val subscriptionEndsAt: Timestamp? = null,
    val subscriptionStatus: String = "trial",
    val adminNote: String? = null,
    val marketRole: String? = null, // "seller" or "buyer" for mobile & accessories
    val language: String = "bn",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun effectiveExpiryTimestamp(): Timestamp? =
        if (subscriptionStatus == "active") subscriptionEndsAt ?: trialEndsAt else trialEndsAt

    fun remainingTrialDays(nowMs: Long = System.currentTimeMillis()): Int {
        val endMs = effectiveExpiryTimestamp()?.toDate()?.time ?: return 0
        val diff = endMs - nowMs
        if (diff <= 0L) return 0
        return ((diff + 86_400_000L - 1L) / 86_400_000L).toInt()
    }

    fun isBlocked(): Boolean = subscriptionStatus == "blocked"

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (subscriptionStatus == "blocked" || subscriptionStatus == "expired") return true
        if (subscriptionStatus == "active") {
            val endMs = subscriptionEndsAt?.toDate()?.time ?: return false
            return endMs <= nowMs
        }
        val endMs = trialEndsAt?.toDate()?.time ?: return false
        return endMs <= nowMs
    }

    fun isMobileShop(): Boolean = businessCategoryId == MOBILE_CATEGORY_KEY
}

const val MOBILE_CATEGORY_KEY = "mobile"

val MARKET_CATEGORY_TAGS = listOf(
    "phone", "charger", "earphone", "cover", "battery", "display", "powerbank", "accessory", "other"
)

@Keep
@IgnoreExtraProperties
data class MarketplacePost(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerShopId: String = "",
    val sellerShopName: String = "",
    val sellerPhone: String? = null,
    val sellerAddress: String? = null,
    val title: String = "",
    val description: String? = null,
    val categoryTag: String = "phone",
    val condition: String = "new", // new, used
    val brand: String? = null,
    val pricePaisa: Long = 0L,
    val stockQty: Int = 1,
    val photoBase64: String? = null,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MarketplaceOrder(
    @DocumentId val id: String = "",
    val postId: String = "",
    val postTitle: String = "",
    val postCategoryTag: String = "other",
    val sellerId: String = "",
    val sellerShopId: String = "",
    val sellerShopName: String = "",
    val sellerPhone: String? = null,
    val buyerId: String = "",
    val buyerName: String = "",
    val buyerPhone: String = "",
    val buyerAddress: String = "",
    val buyerEmail: String? = null,
    val quantity: Int = 1,
    val unitPricePaisa: Long = 0L,
    val totalPaisa: Long = 0L,
    val paymentMethod: String = "cod", // cod, bkash
    val trxId: String? = null,
    val note: String? = null,
    val status: String = "pending", // pending, confirmed, delivered, cancelled
    val sellerNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SubscriptionConfig(
    @DocumentId val id: String = "subscription",
    val bkashNumber: String = "01700000000",
    val bkashType: String = "personal", // personal, merchant, agent
    val monthlyPriceTaka: Int = 199,
    val halfYearlyPriceTaka: Int = 999,
    val yearlyPriceTaka: Int = 1799,
    val instructions: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun plans(lang: AppLang): List<SubscriptionPlan> {
        val bn = lang == AppLang.BN
        return listOf(
            SubscriptionPlan(
                id = "monthly",
                label = if (bn) "মাসিক (১ মাস)" else "Monthly (1 Month)",
                durationDays = 30,
                priceTaka = monthlyPriceTaka,
                badge = null,
            ),
            SubscriptionPlan(
                id = "half_yearly",
                label = if (bn) "ষাণ্মাসিক (৬ মাস)" else "Half-Yearly (6 Months)",
                durationDays = 180,
                priceTaka = halfYearlyPriceTaka,
                badge = if (bn) "জনপ্রিয়" else "Popular",
            ),
            SubscriptionPlan(
                id = "yearly",
                label = if (bn) "বার্ষিক (১২ মাস)" else "Yearly (12 Months)",
                durationDays = 365,
                priceTaka = yearlyPriceTaka,
                badge = if (bn) "সেরা সাশ্রয়" else "Best Value",
            ),
        )
    }
}

data class SubscriptionPlan(
    val id: String,
    val label: String,
    val durationDays: Int,
    val priceTaka: Int,
    val badge: String?,
)

@Keep
@IgnoreExtraProperties
data class PaymentRequest(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopId: String = "",
    val shopName: String = "",
    val userEmail: String? = null,
    val planId: String = "monthly",
    val planLabel: String = "",
    val durationDays: Int = 30,
    val amountPaisa: Long = 0L,
    val bkashSenderNumber: String = "",
    val trxId: String = "",
    val note: String? = null,
    val status: String = "pending", // pending, approved, rejected
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdminNotice(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val priority: String = "info", // info, warning, urgent
    val targetType: String = "all", // all, shop
    val targetShopId: String? = null,
    val targetShopName: String? = null,
    val targetOwnerId: String? = null,
    val active: Boolean = true,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ShopMember(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopId: String = "",
    val memberUid: String? = null,
    val username: String = "",
    val displayName: String = "",
    val email: String? = null,
    val role: String = "salesman",
    val active: Boolean = true,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BusinessUnit(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopId: String = "",
    val name: String = "",
    val categoryKey: String = "",
    val active: Boolean = true,
    val staffUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ShopCategory(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopId: String = "",
    val nameBn: String = "",
    val nameEn: String = "",
    val baseCategoryKey: String = "",
    val iconKey: String = "store",
    val defaultUnits: List<String> = emptyList(),
    val subCategories: List<String> = emptyList(),
    val customFields: List<String> = emptyList(),
    val active: Boolean = true,
    val staffUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun displayName(lang: AppLang): String = if (lang == AppLang.BN) nameBn else nameEn
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopId: String = "",
    val name: String = "",
    val categoryId: String = "",
    val categoryKey: String = "",
    val subCategory: String? = null,
    val skuOrBarcode: String? = null,
    val unit: String = "",
    val sellingPricePaisa: Long = 0L,
    val quantity: Double = 0.0,
    val lowStockLimit: Double = 5.0,
    val supplierName: String? = null,
    val photoUri: String? = null,
    val extraAttributes: Map<String, String> = emptyMap(),
    val lowStock: Boolean = false,
    val outOfStock: Boolean = false,
    val active: Boolean = true,
    val staffUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ProductCost(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopId: String = "",
    val productId: String = "",
    val purchasePricePaisa: Long = 0L,
    val weightedAvgCostPaisa: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StockLog(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopId: String = "",
    val productId: String = "",
    val productName: String = "",
    val changeType: String = "edit",
    val deltaQty: Double = 0.0,
    val previousQty: Double = 0.0,
    val newQty: Double = 0.0,
    val note: String? = null,
    val actorUid: String = "",
    val actorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class ProductWithCost(
    val product: Product,
    val cost: ProductCost?,
)

@Keep
@IgnoreExtraProperties
data class MfsCustomer(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopId: String = "",
    val name: String = "",
    val phone: String? = null,
    val totalDuePaisa: Long = 0L,
    val totalVolumePaisa: Long = 0L,
    val transactionCount: Int = 0,
    @ServerTimestamp val lastTransactionAt: Timestamp? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MfsEntry(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopId: String = "",
    val customerId: String? = null,
    val customerName: String = "",
    val customerPhone: String? = null,
    val service: String = "bkash", // bkash, nagad, rocket, recharge, electricity_bill, collection
    val entryType: String = "cash_in", // cash_in, cash_out, send_money, recharge, bill_pay, due_payment
    val amountPaisa: Long = 0L,
    val commissionPaisa: Long = 0L,
    val paidPaisa: Long = 0L,
    val duePaisa: Long = 0L,
    val trxId: String? = null,
    val note: String? = null,
    val actorUid: String = "",
    val actorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class MfsMetrics(
    val totalDuePaisa: Long = 0L,
    val dueCustomerCount: Int = 0,
    val totalVolumePaisa: Long = 0L,
    val totalCommissionPaisa: Long = 0L,
    val totalCollectedPaisa: Long = 0L,
)

@Keep
@IgnoreExtraProperties
data class LedgerEntry(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopId: String = "",
    val type: String = "expense", // income, expense
    val head: String = "",
    val amountPaisa: Long = 0L,
    val note: String? = null,
    val actorUid: String = "",
    val actorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

val CUSTOM_FOLDER_ICONS = listOf(
    "wallet", "home", "car", "savings", "medical", "education", "business", "bill"
)

@Keep
@IgnoreExtraProperties
data class CustomFolder(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopId: String = "",
    val name: String = "",
    val description: String? = null,
    val iconKey: String = "wallet",
    val totalIncomePaisa: Long = 0L,
    val totalExpensePaisa: Long = 0L,
    val entryCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CustomFolderEntry(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopId: String = "",
    val folderId: String = "",
    val type: String = "expense", // income, expense
    val head: String = "",
    val amountPaisa: Long = 0L,
    val note: String? = null,
    val actorUid: String = "",
    val actorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MemoItem(
    val productId: String = "",
    val name: String = "",
    val unit: String = "",
    val quantity: Double = 1.0,
    val unitPricePaisa: Long = 0L,
    val costPricePaisa: Long = 0L,
    val lineTotalPaisa: Long = 0L,
)

@Keep
@IgnoreExtraProperties
data class SalesMemo(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopId: String = "",
    val memoNumber: String = "",
    val customerId: String? = null,
    val customerName: String = "",
    val customerPhone: String? = null,
    val items: List<MemoItem> = emptyList(),
    val subtotalPaisa: Long = 0L,
    val discountPaisa: Long = 0L,
    val totalPaisa: Long = 0L,
    val previousDuePaisa: Long = 0L,
    val paidPaisa: Long = 0L,
    val duePaisa: Long = 0L,
    val totalCostPaisa: Long = 0L,
    val note: String? = null,
    val actorUid: String = "",
    val actorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PurchaseEntry(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopId: String = "",
    val productId: String = "",
    val productName: String = "",
    val supplierName: String? = null,
    val unit: String = "",
    val quantity: Double = 0.0,
    val unitCostPaisa: Long = 0L,
    val totalCostPaisa: Long = 0L,
    val paidPaisa: Long = 0L,
    val duePaisa: Long = 0L,
    val note: String? = null,
    val actorUid: String = "",
    val actorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class DailySummaryMetrics(
    val todaySalesPaisa: Long = 0L,
    val todayMemoCount: Int = 0,
    val todayCogsPaisa: Long = 0L,
    val todayPurchasePaisa: Long = 0L,
    val todayPurchaseCount: Int = 0,
    val todayIncomePaisa: Long = 0L,
    val todayExpensePaisa: Long = 0L,
    val todayProfitPaisa: Long = 0L,
    val totalIncomePaisa: Long = 0L,
    val totalExpensePaisa: Long = 0L,
    val totalSalesPaisa: Long = 0L,
    val totalPurchasePaisa: Long = 0L,
)

fun normalizePhoneDigits(phone: String): String =
    normalizeDigitsToAscii(phone).filter { it.isDigit() }

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

// --- Currency (Integer Paisa), Bangla Digits & Asia/Dhaka Timezone Helpers ---

private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
val DHAKA_TIME_ZONE: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

fun String.toBanglaDigits(): String = buildString(length) {
    for (ch in this@toBanglaDigits) {
        if (ch in '0'..'9') append(banglaDigits[ch - '0']) else append(ch)
    }
}

fun formatNumberForLang(value: Int, lang: AppLang): String {
    val raw = value.toString()
    return if (lang == AppLang.BN) raw.toBanglaDigits() else raw
}

fun formatQty(value: Double, lang: AppLang): String {
    val raw = if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
    return if (lang == AppLang.BN) raw.toBanglaDigits() else raw
}

fun formatTaka(paisa: Long, lang: AppLang, showDecimals: Boolean = true): String {
    val negative = paisa < 0L
    val absPaisa = if (negative) -paisa else paisa
    val takaWhole = absPaisa / 100L
    val remPaisa = absPaisa % 100L
    val wholeFormatted = formatIndianNumber(takaWhole)
    val raw = if (showDecimals || remPaisa != 0L) {
        "৳$wholeFormatted.${String.format(Locale.US, "%02d", remPaisa)}"
    } else {
        "৳$wholeFormatted"
    }
    val signed = if (negative) "-$raw" else raw
    return if (lang == AppLang.BN) signed.toBanglaDigits() else signed
}

private fun formatIndianNumber(num: Long): String {
    val s = num.toString()
    if (s.length <= 3) return s
    val last3 = s.takeLast(3)
    var rest = s.dropLast(3)
    val parts = mutableListOf<String>()
    while (rest.length > 2) {
        parts.add(0, rest.takeLast(2))
        rest = rest.dropLast(2)
    }
    if (rest.isNotEmpty()) parts.add(0, rest)
    return parts.joinToString(",") + "," + last3
}

fun normalizeDigitsToAscii(input: String): String = buildString(input.length) {
    for (ch in input) {
        val idx = banglaDigits.indexOf(ch)
        if (idx >= 0) append(('0'.code + idx).toChar()) else append(ch)
    }
}

fun parseTakaToPaisa(input: String): Long? {
    val cleaned = normalizeDigitsToAscii(input).trim().replace(",", "").replace("৳", "")
    if (cleaned.isEmpty()) return null
    return try {
        val bd = BigDecimal(cleaned).setScale(2, RoundingMode.HALF_UP)
        if (bd < BigDecimal.ZERO) return null
        bd.movePointRight(2).longValueExact()
    } catch (_: Exception) {
        null
    }
}

fun parseQty(input: String): Double? {
    val cleaned = normalizeDigitsToAscii(input).trim().replace(",", "")
    if (cleaned.isEmpty()) return null
    val d = cleaned.toDoubleOrNull() ?: return null
    return if (d >= 0.0 && d <= 10_000_000.0) d else null
}

fun paisaToPlainTakaInput(paisa: Long): String {
    if (paisa == 0L) return ""
    val whole = paisa / 100L
    val rem = paisa % 100L
    return if (rem == 0L) whole.toString() else "$whole.${String.format(Locale.US, "%02d", rem)}"
}

fun qtyToPlainInput(qty: Double): String {
    return if (qty % 1.0 == 0.0) qty.roundToLong().toString()
    else String.format(Locale.US, "%.2f", qty).trimEnd('0').trimEnd('.')
}

fun formatDhakaDateTime(ts: Timestamp?, lang: AppLang): String {
    val date: Date = ts?.toDate() ?: return if (lang == AppLang.BN) "এখনই" else "Just now"
    val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).apply {
        timeZone = DHAKA_TIME_ZONE
    }
    val raw = fmt.format(date)
    return if (lang == AppLang.BN) raw.toBanglaDigits() else raw
}

fun formatDhakaDateOnly(ts: Timestamp?, lang: AppLang): String {
    val date: Date = ts?.toDate() ?: Date()
    val fmt = SimpleDateFormat("dd MMM yyyy", Locale.US).apply {
        timeZone = DHAKA_TIME_ZONE
    }
    val raw = fmt.format(date)
    return if (lang == AppLang.BN) raw.toBanglaDigits() else raw
}

fun isSameDhakaDay(ts: Timestamp?, nowMs: Long = System.currentTimeMillis()): Boolean {
    val d = ts?.toDate() ?: return true
    val cal1 = Calendar.getInstance(DHAKA_TIME_ZONE).apply { time = d }
    val cal2 = Calendar.getInstance(DHAKA_TIME_ZONE).apply { timeInMillis = nowMs }
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
        cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}

fun currentDhakaYearMonth(nowMs: Long = System.currentTimeMillis()): Pair<Int, Int> {
    val cal = Calendar.getInstance(DHAKA_TIME_ZONE).apply { timeInMillis = nowMs }
    return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
}

fun isSameDhakaMonth(ts: Timestamp?, year: Int, monthZeroBased: Int): Boolean {
    val d = ts?.toDate() ?: run {
        val (cy, cm) = currentDhakaYearMonth()
        return cy == year && cm == monthZeroBased
    }
    val cal = Calendar.getInstance(DHAKA_TIME_ZONE).apply { time = d }
    return cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == monthZeroBased
}

private val bnMonths = arrayOf(
    "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
    "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর",
)

private val enMonths = arrayOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)

fun monthName(monthZeroBased: Int, lang: AppLang): String {
    val idx = monthZeroBased.coerceIn(0, 11)
    return if (lang == AppLang.BN) bnMonths[idx] else enMonths[idx]
}

fun formatDhakaMonthYear(year: Int, monthZeroBased: Int, lang: AppLang): String {
    val yr = if (lang == AppLang.BN) year.toString().toBanglaDigits() else year.toString()
    return "${monthName(monthZeroBased, lang)} $yr"
}

fun generateMemoNumber(): String {
    val fmt = SimpleDateFormat("yyMMdd", Locale.US).apply { timeZone = DHAKA_TIME_ZONE }
    val day = fmt.format(Date())
    val suffix = ((System.currentTimeMillis() % 9000L) + 1000L).toString()
    return "M-$day-$suffix"
}

fun computeStockFlags(quantity: Double, lowStockLimit: Double): Pair<Boolean, Boolean> {
    val outOfStock = quantity <= 0.0
    val lowStock = !outOfStock && quantity <= lowStockLimit
    return lowStock to outOfStock
}
