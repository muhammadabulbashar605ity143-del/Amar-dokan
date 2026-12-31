package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

suspend fun compressUriToBase64(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return@withContext null

        val targetMax = 480
        var sampleSize = 1
        while (max(rawW / sampleSize, rawH / sampleSize) > targetMax * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null

        val scale = targetMax.toFloat() / max(decoded.width, decoded.height).toFloat()
        val resized = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).roundToInt().coerceAtLeast(1),
                (decoded.height * scale).roundToInt().coerceAtLeast(1),
                true,
            )
        } else {
            decoded
        }

        val qualities = listOf(65, 50, 38, 28)
        var bytes: ByteArray? = null
        for (q in qualities) {
            val out = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, q, out)
            val candidate = out.toByteArray()
            bytes = candidate
            if (candidate.size <= 110_000) break
        }
        if (resized !== decoded) resized.recycle()
        decoded.recycle()

        val finalBytes = bytes ?: return@withContext null
        val encoded = Base64.encodeToString(finalBytes, Base64.NO_WRAP)
        if (encoded.length <= 255_000) encoded else null
    } catch (_: Exception) {
        null
    }
}

fun decodeBase64ToImageBitmap(base64: String?): ImageBitmap? {
    if (base64.isNullOrBlank()) return null
    return try {
        val raw = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(raw, 0, raw.size)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

fun marketCategoryIcon(tag: String): ImageVector = when (tag) {
    "phone" -> Icons.Rounded.Smartphone
    "charger" -> Icons.Rounded.Cable
    "earphone" -> Icons.Rounded.Headphones
    "cover" -> Icons.Rounded.PhoneIphone
    "battery" -> Icons.Rounded.BatteryChargingFull
    "display" -> Icons.Rounded.Screenshot
    "powerbank" -> Icons.Rounded.Power
    "accessory" -> Icons.Rounded.PhoneAndroid
    else -> Icons.Rounded.DevicesOther
}

@Composable
fun PostPhotoBox(
    photoBase64: String?,
    categoryTag: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(photoBase64) { decodeBase64ToImageBitmap(photoBase64) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = marketCategoryIcon(categoryTag),
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
        }
    }
}

@Composable
fun MarketOrderStatusPill(status: String, strings: AppStrings) {
    val (bg, fg, label) = when (status) {
        "confirmed" -> Triple(Color(0xFFDBEAFE), Color(0xFF1D4ED8), strings.orderStatusConfirmed)
        "delivered" -> Triple(Color(0xFFDCFCE7), Color(0xFF15803D), strings.orderStatusDelivered)
        "cancelled" -> Triple(Color(0xFFFEE2E2), Color(0xFFB91C1C), strings.orderStatusCancelled)
        else -> Triple(Color(0xFFFEF3C7), Color(0xFFB45309), strings.orderStatusPending)
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
