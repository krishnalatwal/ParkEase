package com.krishnalatwal.parkease.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        VehicleEntity::class,
        ParkingLotEntity::class,
        SlotEntity::class,
        BookingEntity::class,
        NotificationEntity::class,
        FavouriteEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ParkEaseDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun vehicleDao(): VehicleDao
    abstract fun lotDao(): LotDao
    abstract fun bookingDao(): BookingDao
    abstract fun notificationDao(): NotificationDao
    abstract fun favouriteDao(): FavouriteDao

    companion object {
        @Volatile private var instance: ParkEaseDatabase? = null

        fun get(context: Context): ParkEaseDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ParkEaseDatabase::class.java,
                    "parkease.db"
                ).build().also { instance = it }
            }
    }
}
