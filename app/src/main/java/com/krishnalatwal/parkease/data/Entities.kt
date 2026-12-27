package com.krishnalatwal.parkease.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users", indices = [Index(value = ["email"], unique = true)])
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String,
    /** SHA-256(salt + password), hex. Local demo accounts only — see README security note. */
    val passwordHash: String,
    val salt: String,
    val isGuest: Boolean = false,
    val createdMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "vehicles", indices = [Index("userId")])
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val plate: String,
    val type: String, // Car / Bike / EV
    val label: String = ""
)

@Entity(tableName = "parking_lots")
data class ParkingLotEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val area: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val pricePerHourPaise: Long,
    val rating: Double,
    val amenities: String, // comma-separated, e.g. "CCTV,EV charging,Covered"
    val open24Hours: Boolean = true,
    val isDemoSeed: Boolean = true
)

@Entity(tableName = "slots", indices = [Index("lotId")])
data class SlotEntity(
    @PrimaryKey val id: Long,
    val lotId: Long,
    val label: String, // A1, A2, B1...
    val type: String // Standard / EV / Accessible
)

@Entity(
    tableName = "bookings",
    indices = [Index("userId"), Index("slotId"), Index("lotId")]
)
data class BookingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String = "",
    val userId: Long,
    val lotId: Long,
    val slotId: Long,
    val slotLabel: String,
    val lotName: String,
    val vehiclePlate: String,
    val startMillis: Long,
    val endMillis: Long,
    val amountPaise: Long,
    /** Stored status name (BookingStatus). Effective status is derived in BookingRules. */
    val status: String,
    val createdMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "favourites")
data class FavouriteEntity(
    @PrimaryKey val lotId: Long,
    val createdMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications", indices = [Index("userId")])
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val title: String,
    val body: String,
    val createdMillis: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)
