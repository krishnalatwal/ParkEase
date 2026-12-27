package com.krishnalatwal.parkease.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity): Long

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun byEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun byId(id: Long): UserEntity?

    @Update
    suspend fun update(user: UserEntity)
}

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles WHERE userId = :userId ORDER BY id")
    fun observeForUser(userId: Long): Flow<List<VehicleEntity>>

    @Insert
    suspend fun insert(vehicle: VehicleEntity): Long

    @Query("DELETE FROM vehicles WHERE id = :id AND userId = :userId")
    suspend fun delete(id: Long, userId: Long)
}

@Dao
interface LotDao {
    @Query("SELECT * FROM parking_lots ORDER BY rating DESC")
    fun observeLots(): Flow<List<ParkingLotEntity>>

    @Query("SELECT * FROM parking_lots WHERE id = :id LIMIT 1")
    suspend fun lotById(id: Long): ParkingLotEntity?

    @Query("SELECT * FROM slots WHERE lotId = :lotId ORDER BY label")
    fun observeSlots(lotId: Long): Flow<List<SlotEntity>>

    @Query("SELECT COUNT(*) FROM parking_lots")
    suspend fun lotCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLots(lots: List<ParkingLotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlots(slots: List<SlotEntity>)

    @Query("DELETE FROM parking_lots")
    suspend fun deleteAllLots()

    @Query("DELETE FROM slots")
    suspend fun deleteAllSlots()
}

@Dao
interface BookingDao {
    @Query("SELECT * FROM bookings WHERE userId = :userId ORDER BY startMillis DESC")
    fun observeForUser(userId: Long): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE id = :id LIMIT 1")
    suspend fun byId(id: Long): BookingEntity?

    /** All bookings that could block a slot in a window (any user — slots are shared). */
    @Query(
        "SELECT * FROM bookings WHERE slotId = :slotId " +
            "AND status IN ('HELD','BOOKED','ACTIVE') " +
            "AND startMillis < :endMillis AND :startMillis < endMillis"
    )
    suspend fun overlapping(slotId: Long, startMillis: Long, endMillis: Long): List<BookingEntity>

    @Query(
        "SELECT * FROM bookings WHERE lotId = :lotId " +
            "AND status IN ('HELD','BOOKED','ACTIVE') " +
            "AND startMillis < :endMillis AND :startMillis < endMillis"
    )
    fun observeOverlappingInLot(
        lotId: Long,
        startMillis: Long,
        endMillis: Long
    ): Flow<List<BookingEntity>>

    @Insert
    suspend fun insert(booking: BookingEntity): Long

    @Update
    suspend fun update(booking: BookingEntity)

    @Query("DELETE FROM bookings WHERE userId = :userId")
    suspend fun deleteForUser(userId: Long)
}

@Dao
interface FavouriteDao {
    @Query("SELECT * FROM favourites ORDER BY createdMillis DESC")
    fun observeAll(): Flow<List<FavouriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favourite: FavouriteEntity)

    @Query("DELETE FROM favourites WHERE lotId = :lotId")
    suspend fun delete(lotId: Long)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdMillis DESC")
    fun observeForUser(userId: Long): Flow<List<NotificationEntity>>

    @Insert
    suspend fun insert(notification: NotificationEntity): Long

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllRead(userId: Long)
}
