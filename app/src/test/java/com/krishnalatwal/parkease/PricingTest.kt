package com.krishnalatwal.parkease

import com.krishnalatwal.parkease.domain.Pricing
import org.junit.Assert.assertEquals
import org.junit.Test

class PricingTest {

    private val hour = 3_600_000L

    @Test
    fun `billable hours round up`() {
        assertEquals(1, Pricing.billableHours(0, 30 * 60_000L))
        assertEquals(1, Pricing.billableHours(0, hour))
        assertEquals(2, Pricing.billableHours(0, hour + 60_000L))
        assertEquals(3, Pricing.billableHours(0, 2 * hour + 30 * 60_000L))
    }

    @Test
    fun `fare includes 18 percent GST`() {
        // ₹60/hr for 2 hours = ₹120 base, GST ₹21.60, total ₹141.60
        val fare = Pricing.fare(6_000, 0, 2 * hour)
        assertEquals(2, fare.billableHours)
        assertEquals(12_000L, fare.basePaise)
        assertEquals(2_160L, fare.gstPaise)
        assertEquals(14_160L, fare.totalPaise)
    }

    @Test
    fun `extension fare is whole hours plus GST`() {
        val fare = Pricing.extensionFare(5_000, 1)
        assertEquals(5_000L, fare.basePaise)
        assertEquals(900L, fare.gstPaise)
        assertEquals(5_900L, fare.totalPaise)
    }

    @Test
    fun `formatInr drops paise when whole rupees`() {
        assertEquals("₹141.60", Pricing.formatInr(14_160))
        assertEquals("₹60", Pricing.formatInr(6_000))
        assertEquals("₹0.50", Pricing.formatInr(50))
    }
}
