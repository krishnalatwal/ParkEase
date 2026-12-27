package com.krishnalatwal.parkease

import com.krishnalatwal.parkease.domain.BookingRules
import com.krishnalatwal.parkease.domain.BookingStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookingRulesTest {

    private val hour = 3_600_000L
    private val start = 10 * hour
    private val end = 12 * hour

    @Test
    fun `overlap is half-open so back-to-back bookings are allowed`() {
        assertTrue(BookingRules.overlaps(start, end, 11 * hour, 13 * hour))
        assertTrue(BookingRules.overlaps(start, end, 9 * hour, 11 * hour))
        assertFalse(BookingRules.overlaps(start, end, end, 14 * hour))
        assertFalse(BookingRules.overlaps(start, end, 8 * hour, start))
    }

    @Test
    fun `held booking expires after hold window`() {
        val created = 0L
        assertEquals(
            BookingStatus.HELD,
            BookingRules.effectiveStatus(BookingStatus.HELD, start, end, created, BookingRules.HOLD_MILLIS)
        )
        assertEquals(
            BookingStatus.CANCELLED,
            BookingRules.effectiveStatus(BookingStatus.HELD, start, end, created, BookingRules.HOLD_MILLIS + 1)
        )
    }

    @Test
    fun `booked becomes active then completed by time`() {
        assertEquals(
            BookingStatus.BOOKED,
            BookingRules.effectiveStatus(BookingStatus.BOOKED, start, end, 0, start - 1)
        )
        assertEquals(
            BookingStatus.ACTIVE,
            BookingRules.effectiveStatus(BookingStatus.BOOKED, start, end, 0, start)
        )
        assertEquals(
            BookingStatus.COMPLETED,
            BookingRules.effectiveStatus(BookingStatus.BOOKED, start, end, 0, end)
        )
    }

    @Test
    fun `cancelled and completed never change`() {
        assertEquals(
            BookingStatus.CANCELLED,
            BookingRules.effectiveStatus(BookingStatus.CANCELLED, start, end, 0, start)
        )
        assertEquals(
            BookingStatus.COMPLETED,
            BookingRules.effectiveStatus(BookingStatus.COMPLETED, start, end, 0, start - hour)
        )
    }

    @Test
    fun `only live statuses block a slot`() {
        assertTrue(BookingRules.blocksSlot(BookingStatus.HELD))
        assertTrue(BookingRules.blocksSlot(BookingStatus.BOOKED))
        assertTrue(BookingRules.blocksSlot(BookingStatus.ACTIVE))
        assertFalse(BookingRules.blocksSlot(BookingStatus.COMPLETED))
        assertFalse(BookingRules.blocksSlot(BookingStatus.CANCELLED))
    }

    @Test
    fun `window validation rejects past and too-short bookings`() {
        val now = 100 * hour
        assertTrue(BookingRules.isWindowValid(now + hour, now + 3 * hour, now))
        assertFalse(BookingRules.isWindowValid(now - hour, now + hour, now))
        assertFalse(BookingRules.isWindowValid(now + hour, now + hour + 10 * 60_000L, now))
        assertFalse(BookingRules.isWindowValid(now + 2 * hour, now + hour, now))
    }

    @Test
    fun `ticket code is stable and formatted`() {
        val code = BookingRules.ticketCode(42, 1_700_000_000_000L)
        assertEquals(code, BookingRules.ticketCode(42, 1_700_000_000_000L))
        assertTrue(code.startsWith("PE-"))
        assertEquals(9, code.length)
    }
}
