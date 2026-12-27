package com.krishnalatwal.parkease.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krishnalatwal.parkease.ParkEaseApplication
import com.krishnalatwal.parkease.data.BookingEntity
import com.krishnalatwal.parkease.data.BookingResult
import com.krishnalatwal.parkease.data.FavouriteEntity
import com.krishnalatwal.parkease.data.NotificationEntity
import com.krishnalatwal.parkease.data.ParkingLotEntity
import com.krishnalatwal.parkease.data.SlotEntity
import com.krishnalatwal.parkease.data.UserEntity
import com.krishnalatwal.parkease.data.VehicleEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ParkEaseViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as ParkEaseApplication).repository
    private val prefs = application.getSharedPreferences("parkease_session", Context.MODE_PRIVATE)

    private val _user = MutableStateFlow<UserEntity?>(null)
    val user: StateFlow<UserEntity?> = _user

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    val lots: StateFlow<List<ParkingLotEntity>> = repo.observeLots()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val vehicles: StateFlow<List<VehicleEntity>> = _user
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeVehicles(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bookings: StateFlow<List<BookingEntity>> = _user
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeBookings(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = _user
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeNotifications(u.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favourites: StateFlow<List<FavouriteEntity>> = repo.observeFavourites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggleFavourite(lotId: Long, currentlyFavourite: Boolean) {
        viewModelScope.launch { repo.toggleFavourite(lotId, currentlyFavourite) }
    }

    init {
        val savedId = prefs.getLong(KEY_USER_ID, -1L)
        if (savedId > 0) {
            viewModelScope.launch { _user.value = repo.userById(savedId) }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            repo.login(email, password)
                .onSuccess { setUser(it) }
                .onFailure { _authError.value = it.message }
        }
    }

    fun register(name: String, email: String, password: String) {
        viewModelScope.launch {
            repo.register(name, email, password)
                .onSuccess { setUser(it) }
                .onFailure { _authError.value = it.message }
        }
    }

    fun continueAsGuest() {
        viewModelScope.launch { setUser(repo.guestUser()) }
    }

    fun logout() {
        prefs.edit().remove(KEY_USER_ID).apply()
        _user.value = null
    }

    fun clearAuthError() { _authError.value = null }
    fun clearMessage() { _message.value = null }
    fun showMessage(text: String) { _message.value = text }

    private fun setUser(user: UserEntity) {
        prefs.edit().putLong(KEY_USER_ID, user.id).apply()
        _authError.value = null
        _user.value = user
    }

    fun updateName(name: String) {
        val current = _user.value ?: return
        viewModelScope.launch { _user.value = repo.updateName(current, name) }
    }

    fun addVehicle(plate: String, type: String, label: String) {
        val current = _user.value ?: return
        viewModelScope.launch {
            repo.addVehicle(current.id, plate, type, label)
                .onFailure { _message.value = it.message }
                .onSuccess { _message.value = "Vehicle added" }
        }
    }

    fun deleteVehicle(vehicle: VehicleEntity) {
        val current = _user.value ?: return
        viewModelScope.launch { repo.deleteVehicle(vehicle.id, current.id) }
    }

    fun observeSlots(lotId: Long): Flow<List<SlotEntity>> = repo.observeSlots(lotId)

    fun observeOverlapping(lotId: Long, start: Long, end: Long): Flow<List<BookingEntity>> =
        repo.observeOverlapping(lotId, start, end)

    fun holdBooking(
        lot: ParkingLotEntity,
        slot: SlotEntity,
        vehiclePlate: String,
        startMillis: Long,
        endMillis: Long,
        onResult: (BookingResult) -> Unit
    ) {
        val current = _user.value ?: return
        viewModelScope.launch {
            onResult(repo.holdBooking(current, lot, slot, vehiclePlate, startMillis, endMillis))
        }
    }

    fun confirmBooking(bookingId: Long, onResult: (BookingResult) -> Unit) {
        viewModelScope.launch { onResult(repo.confirmBooking(bookingId)) }
    }

    fun cancelBooking(bookingId: Long) {
        viewModelScope.launch {
            when (val result = repo.cancelBooking(bookingId)) {
                is BookingResult.Success -> _message.value = "Booking cancelled"
                is BookingResult.Failure -> _message.value = result.message
            }
        }
    }

    fun extendBooking(bookingId: Long, extraHours: Int, extraPaise: Long) {
        viewModelScope.launch {
            when (val result = repo.extendBooking(bookingId, extraHours, extraPaise)) {
                is BookingResult.Success -> _message.value = "Extended by ${extraHours}h"
                is BookingResult.Failure -> _message.value = result.message
            }
        }
    }

    fun markNotificationsRead() {
        val current = _user.value ?: return
        viewModelScope.launch { repo.markNotificationsRead(current.id) }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            repo.resetDemoData()
            _message.value = "Demo lots reset"
        }
    }

    companion object {
        private const val KEY_USER_ID = "user_id"
    }
}
