package com.krishnalatwal.parkease.data

import com.krishnalatwal.parkease.domain.BookingRules
import com.krishnalatwal.parkease.domain.BookingStatus
import com.krishnalatwal.parkease.domain.Pricing
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.flow.Flow

sealed class BookingResult {
    data class Success(val booking: BookingEntity) : BookingResult()
    data class Failure(val message: String) : BookingResult()
}

/**
 * Single repository over Room. All booking invariants (no double-booking,
 * hold expiry, state transitions) are enforced here, not in the UI.
 *
 * Cloud phase: mirror writes to Supabase (see supabase/schema.sql) behind
 * this same interface; the UI does not change.
 */
class ParkEaseRepository(private val db: ParkEaseDatabase) {

    // ---------- Auth (local demo accounts) ----------

    suspend fun register(name: String, email: String, password: String): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase()
        if (name.isBlank()) return Result.failure(IllegalArgumentException("Enter your name"))
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Enter a valid email"))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters"))
        }
        if (db.userDao().byEmail(cleanEmail) != null) {
            return Result.failure(IllegalArgumentException("Account already exists. Please log in."))
        }
        val salt = newSalt()
        val user = UserEntity(
            name = name.trim(), email = cleanEmail,
            passwordHash = hash(salt, password), salt = salt
        )
        val id = db.userDao().insert(user)
        return Result.success(user.copy(id = id))
    }

    suspend fun login(email: String, password: String): Result<UserEntity> {
        val user = db.userDao().byEmail(email.trim().lowercase())
            ?: return Result.failure(IllegalArgumentException("No account for this email"))
        if (user.isGuest) return Result.failure(IllegalArgumentException("Guest account — register instead"))
        return if (hash(user.salt, password) == user.passwordHash) {
            Result.success(user)
        } else {
            Result.failure(IllegalArgumentException("Incorrect password"))
        }
    }

    suspend fun guestUser(): UserEntity {
        val email = "guest@parkease.local"
        db.userDao().byEmail(email)?.let { return it }
        val salt = newSalt()
        val user = UserEntity(
            name = "Guest", email = email,
            passwordHash = hash(salt, newSalt()), salt = salt, isGuest = true
        )
        return user.copy(id = db.userDao().insert(user))
    }

    suspend fun userById(id: Long): UserEntity? = db.userDao().byId(id)

    suspend fun updateName(user: UserEntity, name: String): UserEntity {
        val updated = user.copy(name = name.trim())
        db.userDao().update(updated)
        return updated
    }

    private fun newSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hash(salt: String, password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    // ---------- Catalogue ----------

    fun observeLots(): Flow<List<ParkingLotEntity>> = db.lotDao().observeLots()

    fun observeSlots(lotId: Long): Flow<List<SlotEntity>> = db.lotDao().observeSlots(lotId)

    fun observeOverlapping(lotId: Long, start: Long, end: Long): Flow<List<BookingEntity>> =
        db.bookingDao().observeOverlappingInLot(lotId, start, end)

    // ---------- Vehicles ----------

    fun observeVehicles(userId: Long): Flow<List<VehicleEntity>> =
        db.vehicleDao().observeForUser(userId)

    suspend fun addVehicle(userId: Long, plate: String, type: String, label: String): Result<Long> {
        val cleanPlate = plate.trim().uppercase().replace(" ", "")
        if (cleanPlate.length < 6) {
            return Result.failure(IllegalArgumentException("Enter a valid plate, e.g. DL8CAF1234"))
        }
        return Result.success(
            db.vehicleDao().insert(
                VehicleEntity(userId = userId, plate = cleanPlate, type = type, label = label.trim())
            )
        )
    }

    suspend fun deleteVehicle(id: Long, userId: Long) = db.vehicleDao().delete(id, userId)

    // ---------- Bookings ----------

    fun observeBookings(userId: Long): Flow<List<BookingEntity>> =
        db.bookingDao().observeForUser(userId)

    /**
     * Create a HELD booking. Fails if the slot is already blocked in the window
     * by a live (non-expired) booking — this is the double-booking guard.
     */
    suspend fun holdBooking(
        user: UserEntity,
        lot: ParkingLotEntity,
        slot: SlotEntity,
        vehiclePlate: String,
        startMillis: Long,
        endMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): BookingResult {
        if (!BookingRules.isWindowValid(startMillis, endMillis, nowMillis)) {
            return BookingResult.Failure("Choose a valid time (30 min – 72 hours, not in the past)")
        }
        if (vehiclePlate.isBlank()) return BookingResult.Failure("Add or select a vehicle")
        val clash = db.bookingDao().overlapping(slot.id, startMillis, endMillis).any { other ->
            val effective = BookingRules.effectiveStatus(
                BookingStatus.valueOf(other.status),
                other.startMillis, other.endMillis, other.createdMillis, nowMillis
            )
            BookingRules.blocksSlot(effective)
        }
        if (clash) return BookingResult.Failure("Slot ${slot.label} was just booked for that time. Pick another slot.")

        val fare = Pricing.fare(lot.pricePerHourPaise, startMillis, endMillis)
        val draft = BookingEntity(
            userId = user.id, lotId = lot.id, slotId = slot.id,
            slotLabel = slot.label, lotName = lot.name,
            vehiclePlate = vehiclePlate,
            startMillis = startMillis, endMillis = endMillis,
            amountPaise = fare.totalPaise,
            status = BookingStatus.HELD.name,
            createdMillis = nowMillis
        )
        val id = db.bookingDao().insert(draft)
        val withCode = draft.copy(id = id, code = BookingRules.ticketCode(id, nowMillis))
        db.bookingDao().update(withCode)
        return BookingResult.Success(withCode)
    }

    /** Demo payment succeeded: HELD -> BOOKED. */
    suspend fun confirmBooking(bookingId: Long): BookingResult {
        val booking = db.bookingDao().byId(bookingId)
            ?: return BookingResult.Failure("Booking not found")
        val effective = effective(booking)
        if (effective != BookingStatus.HELD) {
            return BookingResult.Failure("This hold has expired. Please book again.")
        }
        val confirmed = booking.copy(status = BookingStatus.BOOKED.name)
        db.bookingDao().update(confirmed)
        notify(
            booking.userId, "Booking confirmed",
            "${booking.lotName} · Slot ${booking.slotLabel} · ${booking.code}"
        )
        return BookingResult.Success(confirmed)
    }

    suspend fun cancelBooking(bookingId: Long): BookingResult {
        val booking = db.bookingDao().byId(bookingId)
            ?: return BookingResult.Failure("Booking not found")
        if (!BookingRules.canCancel(effective(booking))) {
            return BookingResult.Failure("This booking can no longer be cancelled")
        }
        val cancelled = booking.copy(status = BookingStatus.CANCELLED.name)
        db.bookingDao().update(cancelled)
        notify(booking.userId, "Booking cancelled", "${booking.lotName} · ${booking.code} (demo refund)")
        return BookingResult.Success(cancelled)
    }

    /** Extend by whole hours if the slot stays free; fare difference is demo-charged by UI first. */
    suspend fun extendBooking(bookingId: Long, extraHours: Int, extraPaise: Long): BookingResult {
        val booking = db.bookingDao().byId(bookingId)
            ?: return BookingResult.Failure("Booking not found")
        if (!BookingRules.canExtend(effective(booking))) {
            return BookingResult.Failure("Only upcoming or active bookings can be extended")
        }
        val newEnd = booking.endMillis + extraHours * 3_600_000L
        val clash = db.bookingDao().overlapping(booking.slotId, booking.endMillis, newEnd).any { other ->
            other.id != booking.id && BookingRules.blocksSlot(effective(other))
        }
        if (clash) return BookingResult.Failure("Slot is booked after your end time. Cannot extend.")
        val extended = booking.copy(
            endMillis = newEnd,
            amountPaise = booking.amountPaise + extraPaise
        )
        db.bookingDao().update(extended)
        notify(booking.userId, "Booking extended", "${booking.lotName} · ${booking.code} extended by ${extraHours}h")
        return BookingResult.Success(extended)
    }

    fun effective(booking: BookingEntity, nowMillis: Long = System.currentTimeMillis()): BookingStatus =
        BookingRules.effectiveStatus(
            BookingStatus.valueOf(booking.status),
            booking.startMillis, booking.endMillis, booking.createdMillis, nowMillis
        )

    // ---------- Favourites ----------

    fun observeFavourites(): Flow<List<FavouriteEntity>> = db.favouriteDao().observeAll()

    suspend fun toggleFavourite(lotId: Long, currentlyFavourite: Boolean) {
        if (currentlyFavourite) db.favouriteDao().delete(lotId)
        else db.favouriteDao().insert(FavouriteEntity(lotId))
    }

    // ---------- Notifications ----------

    fun observeNotifications(userId: Long): Flow<List<NotificationEntity>> =
        db.notificationDao().observeForUser(userId)

    suspend fun markNotificationsRead(userId: Long) = db.notificationDao().markAllRead(userId)

    private suspend fun notify(userId: Long, title: String, body: String) {
        db.notificationDao().insert(NotificationEntity(userId = userId, title = title, body = body))
    }

    suspend fun resetDemoData() = SeedData.resetDemoData(db)
}
