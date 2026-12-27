package com.krishnalatwal.parkease.domain

/**
 * Booking lifecycle:
 *
 *   HELD ──pay──▶ BOOKED ──start time──▶ ACTIVE ──end time──▶ COMPLETED
 *     │              │
 *     └──expire──────┴──cancel──▶ CANCELLED
 *
 * HELD reserves a slot for [HOLD_MINUTES] while the user pays (demo payment).
 * Availability is always derived from bookings, never stored on the slot,
 * so the slot grid can never disagree with the booking table.
 */
enum class BookingStatus { HELD, BOOKED, ACTIVE, COMPLETED, CANCELLED }

object BookingRules {
    const val HOLD_MINUTES = 10L
    const val HOLD_MILLIS = HOLD_MINUTES * 60_000L

    /** Statuses that block a slot for other bookings. */
    fun blocksSlot(status: BookingStatus): Boolean =
        status == BookingStatus.HELD || status == BookingStatus.BOOKED || status == BookingStatus.ACTIVE

    /** Half-open interval overlap: [aStart,aEnd) vs [bStart,bEnd). Back-to-back is allowed. */
    fun overlaps(aStart: Long, aEnd: Long, bStart: Long, bEnd: Long): Boolean =
        aStart < bEnd && bStart < aEnd

    /**
     * Effective status at [nowMillis], applying time-based transitions.
     * Stored status is only changed by explicit actions (pay/cancel/extend);
     * ACTIVE/COMPLETED/expired-HELD are derived here so they can never go stale.
     */
    fun effectiveStatus(
        stored: BookingStatus,
        startMillis: Long,
        endMillis: Long,
        createdMillis: Long,
        nowMillis: Long
    ): BookingStatus = when (stored) {
        BookingStatus.HELD ->
            if (nowMillis - createdMillis > HOLD_MILLIS) BookingStatus.CANCELLED else BookingStatus.HELD
        BookingStatus.BOOKED, BookingStatus.ACTIVE -> when {
            nowMillis >= endMillis -> BookingStatus.COMPLETED
            nowMillis >= startMillis -> BookingStatus.ACTIVE
            else -> BookingStatus.BOOKED
        }
        BookingStatus.COMPLETED, BookingStatus.CANCELLED -> stored
    }

    fun canCancel(effective: BookingStatus): Boolean =
        effective == BookingStatus.HELD || effective == BookingStatus.BOOKED

    fun canExtend(effective: BookingStatus): Boolean =
        effective == BookingStatus.BOOKED || effective == BookingStatus.ACTIVE

    /** A booking window is valid if it starts no earlier than 5 min ago and within limits. */
    fun isWindowValid(startMillis: Long, endMillis: Long, nowMillis: Long): Boolean {
        if (endMillis <= startMillis) return false
        if (startMillis < nowMillis - 5 * 60_000L) return false
        val durationMinutes = (endMillis - startMillis) / 60_000L
        return durationMinutes in Pricing.MIN_DURATION_MINUTES..(Pricing.MAX_DURATION_HOURS * 60L)
    }

    /** Human ticket code, e.g. PE-7K2QX9. Deterministic from booking id + created time. */
    fun ticketCode(bookingId: Long, createdMillis: Long): String {
        val alphabet = "ABCDEFGHJKMNPQRSTUVWXYZ23456789" // no I/L/O/0/1 lookalikes
        var seed = bookingId * 1_000_003L + createdMillis / 1000L
        val sb = StringBuilder("PE-")
        repeat(6) {
            seed = (seed * 31 + 17) and Long.MAX_VALUE
            sb.append(alphabet[(seed % alphabet.length).toInt()])
        }
        return sb.toString()
    }
}
