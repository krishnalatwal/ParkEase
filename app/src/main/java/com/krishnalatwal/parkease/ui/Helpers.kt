package com.krishnalatwal.parkease.ui

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object Format {
    private val dateTime = SimpleDateFormat("EEE, d MMM · h:mm a", Locale.ENGLISH)
    private val time = SimpleDateFormat("h:mm a", Locale.ENGLISH)
    private val date = SimpleDateFormat("EEE, d MMM yyyy", Locale.ENGLISH)

    fun dateTime(millis: Long): String = dateTime.format(Date(millis))
    fun time(millis: Long): String = time.format(Date(millis))
    fun date(millis: Long): String = date.format(Date(millis))

    fun countdown(millisLeft: Long): String {
        if (millisLeft <= 0) return "Ended"
        val totalMinutes = millisLeft / 60_000
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 -> "${hours}h ${minutes}m left"
            minutes > 0 -> "${minutes}m left"
            else -> "Less than a minute left"
        }
    }
}

object Geo {
    /** Haversine distance in km. */
    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val earthKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        return earthKm * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    fun label(km: Double): String =
        if (km < 1.0) "${(km * 1000).toInt()} m" else String.format(Locale.ENGLISH, "%.1f km", km)
}

/** Locally generated QR for the booking ticket — no network, no service. */
fun qrBitmap(content: String, sizePx: Int = 512): Bitmap {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565)
    for (x in 0 until sizePx) {
        for (y in 0 until sizePx) {
            bitmap.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
        }
    }
    return bitmap
}
