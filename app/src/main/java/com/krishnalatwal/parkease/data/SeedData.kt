package com.krishnalatwal.parkease.data

/**
 * Demo seed catalogue, clearly labelled as demo data in the UI.
 * Realistic Delhi NCR lots so search/filter/distance/map all behave sensibly.
 * In the cloud phase these rows come from Supabase instead (see supabase/schema.sql).
 */
object SeedData {

    /** Connaught Place — reference point for "distance" until location permission is granted. */
    const val REF_LAT = 28.6315
    const val REF_LNG = 77.2167
    const val REF_LABEL = "Connaught Place"

    val lots: List<ParkingLotEntity> = listOf(
        lot(1, "CP Inner Circle Parking", "Connaught Place", "New Delhi", 28.6315, 77.2167, 60, 4.6, "Covered,CCTV,EV charging"),
        lot(2, "Palika Bazaar Basement", "Connaught Place", "New Delhi", 28.6295, 77.2185, 50, 4.2, "Covered,CCTV"),
        lot(3, "Karol Bagh Metro Parking", "Karol Bagh", "New Delhi", 28.6514, 77.1907, 40, 4.0, "CCTV,Metro nearby"),
        lot(4, "Hauz Khas Village Parking", "Hauz Khas", "New Delhi", 28.5535, 77.1944, 70, 4.4, "CCTV,Valet"),
        lot(5, "Cyber City Tower Parking", "DLF Cyber City", "Gurugram", 28.4950, 77.0890, 80, 4.7, "Covered,CCTV,EV charging,Valet"),
        lot(6, "Sector 18 Multi-Level", "Sector 18", "Noida", 28.5708, 77.3261, 45, 4.3, "Covered,CCTV,EV charging"),
        lot(7, "Lajpat Nagar Central Market", "Lajpat Nagar", "New Delhi", 28.5677, 77.2433, 35, 3.9, "CCTV"),
        lot(8, "IGI Airport P4 Parking", "Aerocity", "New Delhi", 28.5562, 77.1000, 100, 4.5, "Covered,CCTV,EV charging,Shuttle")
    )

    private fun lot(
        id: Long, name: String, area: String, city: String,
        lat: Double, lng: Double, rupeesPerHour: Long, rating: Double, amenities: String
    ) = ParkingLotEntity(
        id = id, name = name, area = area, city = city,
        latitude = lat, longitude = lng,
        pricePerHourPaise = rupeesPerHour * 100,
        rating = rating, amenities = amenities,
        open24Hours = true, isDemoSeed = true
    )

    /** 18 slots per lot: A1–A6, B1–B6, C1–C6. First row EV, last two accessible. */
    fun slotsFor(lotId: Long): List<SlotEntity> {
        val rows = listOf("A", "B", "C")
        val slots = mutableListOf<SlotEntity>()
        var index = 0
        for (row in rows) {
            for (n in 1..6) {
                index++
                val type = when {
                    row == "A" && n <= 2 -> "EV"
                    row == "C" && n >= 5 -> "Accessible"
                    else -> "Standard"
                }
                slots += SlotEntity(
                    id = lotId * 100 + index,
                    lotId = lotId,
                    label = "$row$n",
                    type = type
                )
            }
        }
        return slots
    }

    suspend fun seedIfEmpty(db: ParkEaseDatabase) {
        if (db.lotDao().lotCount() == 0) {
            db.lotDao().insertLots(lots)
            lots.forEach { db.lotDao().insertSlots(slotsFor(it.id)) }
        }
    }

    suspend fun resetDemoData(db: ParkEaseDatabase) {
        db.lotDao().deleteAllSlots()
        db.lotDao().deleteAllLots()
        seedIfEmpty(db)
    }
}
