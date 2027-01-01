package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class BarcodeProductInfo(
    val barcode: String,
    val name: String,
    val brand: String? = null,
    val quantityText: String? = null,
    val genericOrModel: String? = null,
    val categoryHint: String? = null,
    val suggestedUnitKey: String? = null, // "kg", "gram", "litre", "ml", "piece", "box", "pack"
    val source: String = "",
)

sealed interface BarcodeLookupResult {
    data class Found(val info: BarcodeProductInfo) : BarcodeLookupResult
    data class NotFound(val barcode: String) : BarcodeLookupResult
    data class Error(val barcode: String, val message: String) : BarcodeLookupResult
}

object BarcodeLookupService {
    private const val CONNECT_TIMEOUT_MS = 7000
    private const val READ_TIMEOUT_MS = 7000
    private const val USER_AGENT = "AmarDokanAndroid/1.0 (https://amardokan.app)"

    suspend fun lookupBarcode(rawBarcode: String): BarcodeLookupResult = withContext(Dispatchers.IO) {
        val barcode = normalizeDigitsToAscii(rawBarcode).trim().filter { it.isLetterOrDigit() || it == '-' }
        if (barcode.length < 4) {
            return@withContext BarcodeLookupResult.NotFound(rawBarcode.trim())
        }
        val encoded = try {
            URLEncoder.encode(barcode, "UTF-8")
        } catch (_: Exception) {
            return@withContext BarcodeLookupResult.NotFound(barcode)
        }

        var hadNetworkSuccess = false

        // 1. Open Food Facts (great for grocery, drinks, snacks, packaged goods worldwide & BD)
        val off = fetchJson("https://world.openfoodfacts.org/api/v2/product/$encoded.json?fields=product_name,product_name_en,brands,quantity,generic_name,categories_tags_en")
        if (off.reachedServer) hadNetworkSuccess = true
        parseOpenFacts(off.body, barcode, "Open Food Facts")?.let {
            return@withContext BarcodeLookupResult.Found(it)
        }

        // 2. Open Beauty Facts (cosmetics, soaps, shampoos, personal care)
        val obf = fetchJson("https://world.openbeautyfacts.org/api/v2/product/$encoded.json?fields=product_name,product_name_en,brands,quantity,generic_name")
        if (obf.reachedServer) hadNetworkSuccess = true
        parseOpenFacts(obf.body, barcode, "Open Beauty Facts")?.let {
            return@withContext BarcodeLookupResult.Found(it)
        }

        // 3. UPCitemdb Trial API (electronics, general retail, household, hardware)
        val upc = fetchJson("https://api.upcitemdb.com/prod/trial/lookup?upc=$encoded")
        if (upc.reachedServer) hadNetworkSuccess = true
        parseUpcItemDb(upc.body, barcode)?.let {
            return@withContext BarcodeLookupResult.Found(it)
        }

        if (hadNetworkSuccess) {
            BarcodeLookupResult.NotFound(barcode)
        } else {
            BarcodeLookupResult.Error(barcode, "Network unavailable")
        }
    }

    private data class HttpFetchResult(val reachedServer: Boolean, val body: String?)

    private fun fetchJson(urlString: String): HttpFetchResult {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            if (code in 200..299) {
                val text = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
                HttpFetchResult(reachedServer = true, body = text)
            } else if (code == 404 || code == 400 || code == 429) {
                HttpFetchResult(reachedServer = true, body = null)
            } else {
                HttpFetchResult(reachedServer = false, body = null)
            }
        } catch (_: Exception) {
            HttpFetchResult(reachedServer = false, body = null)
        } finally {
            conn?.disconnect()
        }
    }

    private fun parseOpenFacts(jsonText: String?, barcode: String, source: String): BarcodeProductInfo? {
        if (jsonText.isNullOrBlank()) return null
        return try {
            val root = JSONObject(jsonText)
            if (root.optInt("status", 0) != 1) return null
            val prod = root.optJSONObject("product") ?: return null
            val rawName = prod.optString("product_name").ifBlank { prod.optString("product_name_en") }.trim()
            if (rawName.isBlank()) return null
            val brand = prod.optString("brands").split(",").firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
            val qty = prod.optString("quantity").trim().takeIf { it.isNotEmpty() }
            val generic = prod.optString("generic_name").trim().takeIf { it.isNotEmpty() }
            val categoryTags = prod.optJSONArray("categories_tags_en")
            val catHint = if (categoryTags != null && categoryTags.length() > 0) {
                categoryTags.optString(0).removePrefix("en:").replace('-', ' ').trim().takeIf { it.isNotEmpty() }
            } else null

            val displayName = buildString {
                append(rawName)
                if (!qty.isNullOrBlank() && !rawName.contains(qty, ignoreCase = true)) {
                    append(" ($qty)")
                }
            }.take(160)

            BarcodeProductInfo(
                barcode = barcode,
                name = displayName,
                brand = brand?.take(80),
                quantityText = qty?.take(40),
                genericOrModel = generic?.take(80),
                categoryHint = catHint?.take(80),
                suggestedUnitKey = inferUnitKey(qty),
                source = source,
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseUpcItemDb(jsonText: String?, barcode: String): BarcodeProductInfo? {
        if (jsonText.isNullOrBlank()) return null
        return try {
            val root = JSONObject(jsonText)
            val items = root.optJSONArray("items") ?: return null
            if (items.length() == 0) return null
            val item = items.optJSONObject(0) ?: return null
            val title = item.optString("title").trim()
            if (title.isBlank()) return null
            val brand = item.optString("brand").trim().takeIf { it.isNotEmpty() }
            val model = item.optString("model").trim().takeIf { it.isNotEmpty() }
            val size = item.optString("size").trim().takeIf { it.isNotEmpty() }
            val cat = item.optString("category").split(">").lastOrNull()?.trim()?.takeIf { it.isNotEmpty() }

            BarcodeProductInfo(
                barcode = barcode,
                name = title.take(160),
                brand = brand?.take(80),
                quantityText = size?.take(40),
                genericOrModel = model?.take(80),
                categoryHint = cat?.take(80),
                suggestedUnitKey = inferUnitKey(size ?: title),
                source = "UPCitemdb",
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun inferUnitKey(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val s = raw.lowercase()
        return when {
            Regex("\\b\\d+(\\.\\d+)?\\s*(kg|kilo|kilogram)s?\\b").containsMatchIn(s) -> "kg"
            Regex("\\b\\d+(\\.\\d+)?\\s*(g|gm|gram)s?\\b").containsMatchIn(s) -> "gram"
            Regex("\\b\\d+(\\.\\d+)?\\s*(ml|millilitre|milliliter)\\b").containsMatchIn(s) -> "ml"
            Regex("\\b\\d+(\\.\\d+)?\\s*(l|lt|ltr|litre|liter)s?\\b").containsMatchIn(s) -> "litre"
            Regex("\\b(pack|packet|pkt|pouch)\\b").containsMatchIn(s) -> "packet"
            Regex("\\b(box|carton)\\b").containsMatchIn(s) -> "box"
            Regex("\\b(bottle|btl)\\b").containsMatchIn(s) -> "bottle"
            Regex("\\b(pcs?|piece|count|ct)\\b").containsMatchIn(s) -> "piece"
            else -> null
        }
    }

    fun matchUnitFromCategory(suggestedUnitKey: String?, availableUnits: List<String>): String? {
        if (suggestedUnitKey == null || availableUnits.isEmpty()) return null
        val matchers: List<String> = when (suggestedUnitKey) {
            "kg" -> listOf("কেজি", "kg")
            "gram" -> listOf("গ্রাম", "gram")
            "litre" -> listOf("লিটার", "litre", "liter")
            "ml" -> listOf("বোতল", "লিটার", "bottle", "ml")
            "packet" -> listOf("প্যাকেট", "packet")
            "box" -> listOf("বক্স", "box")
            "bottle" -> listOf("বোতল", "bottle")
            "piece" -> listOf("পিস", "piece", "pcs")
            else -> emptyList()
        }
        return availableUnits.firstOrNull { u ->
            val low = u.lowercase()
            matchers.any { m -> low == m || low.contains(m) }
        }
    }
}
