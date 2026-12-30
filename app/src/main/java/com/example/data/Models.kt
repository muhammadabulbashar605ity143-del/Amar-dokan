package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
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

@Keep
@IgnoreExtraProperties
data class Shop(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopName: String = "",
    val businessCategoryId: String = "",
    val businessCategoryName: String = "",
    val staffUids: List<String> = emptyList(),
    val trialEndsAt: Timestamp? = null,
    val subscriptionStatus: String = "trial",
    val language: String = "bn",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun remainingTrialDays(nowMs: Long = System.currentTimeMillis()): Int {
        val endMs = trialEndsAt?.toDate()?.time ?: return 0
        val diff = endMs - nowMs
        if (diff <= 0L) return 0
        return ((diff + 86_400_000L - 1L) / 86_400_000L).toInt()
    }

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (subscriptionStatus == "active") return false
        if (subscriptionStatus == "expired") return true
        val endMs = trialEndsAt?.toDate()?.time ?: return false
        return endMs <= nowMs
    }
}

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

fun computeStockFlags(quantity: Double, lowStockLimit: Double): Pair<Boolean, Boolean> {
    val outOfStock = quantity <= 0.0
    val lowStock = !outOfStock && quantity <= lowStockLimit
    return lowStock to outOfStock
}
