package com.krishnalatwal.parkease.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.krishnalatwal.parkease.data.BookingEntity
import com.krishnalatwal.parkease.domain.BookingRules
import com.krishnalatwal.parkease.domain.BookingStatus
import com.krishnalatwal.parkease.domain.Pricing
import kotlinx.coroutines.delay

@Composable
fun BookingsScreen(
    viewModel: ParkEaseViewModel,
    modifier: Modifier = Modifier,
    onTicket: (BookingEntity) -> Unit,
    onExplore: () -> Unit
) {
    val bookings by viewModel.bookings.collectAsState()
    val lots by viewModel.lots.collectAsState()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var cancelTarget by remember { mutableStateOf<BookingEntity?>(null) }
    var extendTarget by remember { mutableStateOf<BookingEntity?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(16.dp))
        Text("My bookings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        if (bookings.isEmpty()) {
            Text(
                "No bookings yet. Find a lot and reserve your slot.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onExplore, modifier = Modifier.fillMaxWidth()) { Text("Explore parking") }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(bookings, key = { it.id }) { booking ->
                val effective = BookingRules.effectiveStatus(
                    BookingStatus.valueOf(booking.status),
                    booking.startMillis, booking.endMillis, booking.createdMillis, now
                )
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row {
                            Column(Modifier.weight(1f)) {
                                Text(booking.lotName, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Slot ${booking.slotLabel} · ${booking.vehiclePlate} · ${booking.code}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusChip(effective)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "${Format.dateTime(booking.startMillis)} → ${Format.dateTime(booking.endMillis)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            Pricing.formatInr(booking.amountPaise) + " (demo paid)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (effective == BookingStatus.ACTIVE) {
                            Text(
                                Format.countdown(booking.endMillis - now),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (effective == BookingStatus.BOOKED) {
                            Text(
                                "Starts in " + Format.countdown(booking.startMillis - now).removeSuffix(" left"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (effective == BookingStatus.BOOKED || effective == BookingStatus.ACTIVE) {
                                Button(onClick = { onTicket(booking) }) { Text("Ticket") }
                            }
                            if (BookingRules.canExtend(effective)) {
                                OutlinedButton(onClick = { extendTarget = booking }) { Text("Extend +1h") }
                            }
                            if (BookingRules.canCancel(effective)) {
                                OutlinedButton(onClick = { cancelTarget = booking }) { Text("Cancel") }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    cancelTarget?.let { booking ->
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            title = { Text("Cancel booking?") },
            text = { Text("${booking.lotName} · Slot ${booking.slotLabel} · ${booking.code}. Demo refund is instant.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.cancelBooking(booking.id)
                    cancelTarget = null
                }) { Text("Cancel booking") }
            },
            dismissButton = {
                TextButton(onClick = { cancelTarget = null }) { Text("Keep it") }
            }
        )
    }

    extendTarget?.let { booking ->
        val lot = lots.firstOrNull { it.id == booking.lotId }
        val extra = lot?.let { Pricing.extensionFare(it.pricePerHourPaise, 1) }
        AlertDialog(
            onDismissRequest = { extendTarget = null },
            title = { Text("Extend by 1 hour?") },
            text = {
                Text(
                    "New end: ${Format.dateTime(booking.endMillis + 3_600_000L)}" +
                        (extra?.let { "\nExtra fare: ${Pricing.formatInr(it.totalPaise)} incl. GST (demo)" } ?: "")
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (extra != null) viewModel.extendBooking(booking.id, 1, extra.totalPaise)
                    extendTarget = null
                }) { Text("Extend") }
            },
            dismissButton = {
                TextButton(onClick = { extendTarget = null }) { Text("Not now") }
            }
        )
    }
}

@Composable
private fun StatusChip(status: BookingStatus) {
    val label = when (status) {
        BookingStatus.HELD -> "Held"
        BookingStatus.BOOKED -> "Booked"
        BookingStatus.ACTIVE -> "Active"
        BookingStatus.COMPLETED -> "Completed"
        BookingStatus.CANCELLED -> "Cancelled"
    }
    AssistChip(
        onClick = {},
        label = { Text(label) },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = when (status) {
                BookingStatus.ACTIVE -> MaterialTheme.colorScheme.primaryContainer
                BookingStatus.BOOKED -> MaterialTheme.colorScheme.secondaryContainer
                BookingStatus.HELD -> MaterialTheme.colorScheme.tertiaryContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
        )
    )
}
