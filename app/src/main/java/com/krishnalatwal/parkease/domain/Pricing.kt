package com.krishnalatwal.parkease.domain

import kotlin.math.ceil
import kotlin.math.roundToLong

/**
 * Fare calculation. All money is in paise (Long) to avoid float drift.
 * GST on parking services in India is 18%.
 */
object Pricing {
    const val GST_PERCENT = 18L
    const val MIN_DURATION_MINUTES = 30
    const val MAX_DURATION_HOURS = 72

    data class Fare(
        val billableHours: Int,
        val basePaise: Long,
        val gstPaise: Long,
        val totalPaise: Long
    )

    /** Billable hours round up: 61 minutes bills as 2 hours, 30 min minimum bills as 1. */
    fun billableHours(startMillis: Long, endMillis: Long): Int {
        require(endMillis > startMillis) { "End must be after start" }
        val minutes = (endMillis - startMillis) / 60_000.0
        return ceil(minutes / 60.0).toInt().coerceAtLeast(1)
    }

    fun fare(pricePerHourPaise: Long, startMillis: Long, endMillis: Long): Fare {
        require(pricePerHourPaise >= 0) { "Price cannot be negative" }
        val hours = billableHours(startMillis, endMillis)
        val base = pricePerHourPaise * hours
        val gst = (base * GST_PERCENT / 100.0).roundToLong()
        return Fare(hours, base, gst, base + gst)
    }

    /** Extra fare for extending a booking by [extraHours] whole hours. */
    fun extensionFare(pricePerHourPaise: Long, extraHours: Int): Fare {
        require(extraHours > 0) { "Extension must be positive" }
        val base = pricePerHourPaise * extraHours
        val gst = (base * GST_PERCENT / 100.0).roundToLong()
        return Fare(extraHours, base, gst, base + gst)
    }

    fun formatInr(paise: Long): String {
        val rupees = paise / 100
        val rem = (paise % 100).toInt()
        return if (rem == 0) "₹$rupees" else "₹$rupees.${rem.toString().padStart(2, '0')}"
    }
}
