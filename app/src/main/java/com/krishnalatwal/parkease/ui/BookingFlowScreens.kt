package com.krishnalatwal.parkease.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishnalatwal.parkease.data.BookingEntity
import com.krishnalatwal.parkease.data.BookingResult
import com.krishnalatwal.parkease.data.ParkingLotEntity
import com.krishnalatwal.parkease.data.SlotEntity
import com.krishnalatwal.parkease.domain.Pricing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingScreen(
    viewModel: ParkEaseViewModel,
    lot: ParkingLotEntity,
    slot: SlotEntity,
    startMillis: Long,
    endMillis: Long,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onHeld: (BookingEntity) -> Unit
) {
    val vehicles by viewModel.vehicles.collectAsState()
    var selectedPlate by remember { mutableStateOf<String?>(null) }
    var newPlate by remember { mutableStateOf("") }
    var newType by remember { mutableStateOf("Car") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val fare = Pricing.fare(lot.pricePerHourPaise, startMillis, endMillis)
    val plate = selectedPlate ?: vehicles.firstOrNull()?.plate ?: newPlate.trim().uppercase()

    Column(modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Confirm booking", fontWeight = FontWeight.SemiBold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp)
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(lot.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("${lot.area}, ${lot.city}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    SummaryRow("Slot", "${slot.label} (${slot.type})")
                    SummaryRow("From", Format.dateTime(startMillis))
                    SummaryRow("To", Format.dateTime(endMillis))
                    SummaryRow("Duration", "${fare.billableHours} hour(s)")
                    Spacer(Modifier.height(8.dp))
                    SummaryRow("Base fare", Pricing.formatInr(fare.basePaise))
                    SummaryRow("GST (18%)", Pricing.formatInr(fare.gstPaise))
                    SummaryRow("Total", Pricing.formatInr(fare.totalPaise), bold = true)
                }
            }

            Spacer(Modifier.height(20.dp))
            Text("Vehicle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            if (vehicles.isNotEmpty()) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    vehicles.forEach { vehicle ->
                        FilterChip(
                            selected = plate == vehicle.plate,
                            onClick = { selectedPlate = vehicle.plate },
                            label = { Text("${vehicle.plate} · ${vehicle.type}") }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            OutlinedTextField(
                value = newPlate,
                onValueChange = { newPlate = it.uppercase(); selectedPlate = null },
                label = { Text(if (vehicles.isEmpty()) "Vehicle plate, e.g. DL8CAF1234" else "Or enter another plate") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Car", "Bike", "EV").forEach { type ->
                    FilterChip(
                        selected = newType == type,
                        onClick = { newType = type },
                        label = { Text(type) }
                    )
                }
            }

            error?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    if (plate.isBlank()) {
                        error = "Enter your vehicle plate"
                        return@Button
                    }
                    busy = true
                    error = null
                    // Save a newly typed vehicle for next time (fire and forget).
                    if (vehicles.none { it.plate == plate }) {
                        viewModel.addVehicle(plate, newType, "")
                    }
                    viewModel.holdBooking(lot, slot, plate, startMillis, endMillis) { result ->
                        busy = false
                        when (result) {
                            is BookingResult.Success -> onHeld(result.booking)
                            is BookingResult.Failure -> error = result.message
                        }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp))
                else Text("Hold slot & pay ${Pricing.formatInr(fare.totalPaise)}")
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Slot is held for 10 minutes while you pay. Payment is a demo — no real money moves.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
    viewModel: ParkEaseViewModel,
    booking: BookingEntity,
    lot: ParkingLotEntity,
    modifier: Modifier = Modifier,
    onPaid: (BookingEntity) -> Unit,
    onCancelHold: () -> Unit
) {
    var method by remember { mutableStateOf("UPI") }
    var upiId by remember { mutableStateOf("") }
    var cardNumber by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Payment (demo)", fontWeight = FontWeight.SemiBold) })
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    SummaryRow("Lot", lot.name)
                    SummaryRow("Slot", booking.slotLabel)
                    SummaryRow("Vehicle", booking.vehiclePlate)
                    SummaryRow("Booking", booking.code)
                    SummaryRow("Amount", Pricing.formatInr(booking.amountPaise), bold = true)
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "This is a simulated payment for the demo build. " +
                    "No gateway is connected and no money is charged.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("UPI", "Card").forEach { option ->
                    FilterChip(
                        selected = method == option,
                        onClick = { method = option },
                        label = { Text(option) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (method == "UPI") {
                OutlinedTextField(
                    value = upiId, onValueChange = { upiId = it },
                    label = { Text("UPI ID, e.g. name@okhdfc") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                OutlinedTextField(
                    value = cardNumber,
                    onValueChange = { cardNumber = it.filter { c -> c.isDigit() }.take(16) },
                    label = { Text("Card number (demo)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            error?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    val valid = if (method == "UPI") {
                        upiId.contains("@") && upiId.length >= 5
                    } else {
                        cardNumber.length == 16
                    }
                    if (!valid) {
                        error = if (method == "UPI") "Enter a valid UPI ID" else "Enter a 16-digit card number"
                        return@Button
                    }
                    busy = true
                    error = null
                    scope.launch {
                        delay(900) // simulate gateway round-trip
                        viewModel.confirmBooking(booking.id) { result ->
                            busy = false
                            when (result) {
                                is BookingResult.Success -> onPaid(result.booking)
                                is BookingResult.Failure -> error = result.message
                            }
                        }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp))
                else Text("Pay ${Pricing.formatInr(booking.amountPaise)} (demo)")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    viewModel.cancelBooking(booking.id)
                    onCancelHold()
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Cancel and release slot") }
        }
    }
}

@Composable
fun TicketScreen(
    booking: BookingEntity,
    modifier: Modifier = Modifier,
    onDone: () -> Unit
) {
    val qrContent = remember(booking.code) {
        "PARKEASE|${booking.code}|${booking.lotName}|${booking.slotLabel}|" +
            "${booking.vehiclePlate}|${booking.startMillis}|${booking.endMillis}"
    }
    val qr = remember(qrContent) { qrBitmap(qrContent) }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Text("Booking confirmed", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(booking.code, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(20.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    bitmap = qr.asImageBitmap(),
                    contentDescription = "Booking QR code",
                    modifier = Modifier.size(220.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Show this QR at entry",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                SummaryRow("Lot", booking.lotName)
                SummaryRow("Slot", booking.slotLabel)
                SummaryRow("Vehicle", booking.vehiclePlate)
                SummaryRow("From", Format.dateTime(booking.startMillis))
                SummaryRow("To", Format.dateTime(booking.endMillis))
                SummaryRow("Paid (demo)", Pricing.formatInr(booking.amountPaise), bold = true)
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("View my bookings")
        }
    }
}
