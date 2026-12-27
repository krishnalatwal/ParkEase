package com.krishnalatwal.parkease.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishnalatwal.parkease.data.BookingEntity
import com.krishnalatwal.parkease.domain.BookingRules
import com.krishnalatwal.parkease.domain.BookingStatus
import com.krishnalatwal.parkease.domain.Pricing
import kotlinx.coroutines.delay

private enum class BookingFilter(val label: String) {
    ALL("All"), UPCOMING("Upcoming"), ACTIVE("Active"), PAST("Past")
}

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
    var filter by remember { mutableStateOf(BookingFilter.ALL) }
    val scheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000)
            now = System.currentTimeMillis()
        }
    }

    fun effectiveOf(booking: BookingEntity): BookingStatus = BookingRules.effectiveStatus(
        BookingStatus.valueOf(booking.status),
        booking.startMillis, booking.endMillis, booking.createdMillis, now
    )

    val active = bookings.firstOrNull { effectiveOf(it) == BookingStatus.ACTIVE }
    val visible = bookings.filter { booking ->
        when (filter) {
            BookingFilter.ALL -> true
            BookingFilter.UPCOMING -> effectiveOf(booking) in
                listOf(BookingStatus.HELD, BookingStatus.BOOKED)
            BookingFilter.ACTIVE -> effectiveOf(booking) == BookingStatus.ACTIVE
            BookingFilter.PAST -> effectiveOf(booking) in
                listOf(BookingStatus.COMPLETED, BookingStatus.CANCELLED)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Column {
                ParkTopBar(
                    title = "My bookings",
                    subtitle = when {
                        bookings.isEmpty() -> "Your reserved slots live here"
                        active != null -> "You are parked right now"
                        else -> "${bookings.size} booking(s) on this device"
                    },
                    horizontalPadding = 0.dp
                )
                if (bookings.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BookingFilter.entries.forEach { option ->
                            ParkChip(
                                label = option.label,
                                selected = filter == option,
                                onClick = { filter = option }
                            )
                        }
                    }
                }
            }
        }

        if (active != null && filter != BookingFilter.PAST) {
            item(key = "activeHero") {
                ActiveBookingHero(
                    booking = active,
                    now = now,
                    onTicket = { onTicket(active) },
                    onExtend = { extendTarget = active }
                )
            }
        }

        if (bookings.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    kind = EmptyArtKind.TICKET,
                    title = "No bookings yet",
                    body = "Find a lot, pick your exact slot, and your QR ticket will live here — ready before you arrive.",
                    actionLabel = "Explore parking",
                    onAction = onExplore
                )
            }
        } else if (visible.isEmpty()) {
            item(key = "emptyFilter") {
                EmptyState(
                    kind = EmptyArtKind.PARKING,
                    title = "Nothing here",
                    body = "No ${filter.label.lowercase()} bookings right now. Try another filter.",
                    actionLabel = "Show all bookings",
                    onAction = { filter = BookingFilter.ALL }
                )
            }
        } else {
            items(
                visible.filter { it.id != active?.id || filter == BookingFilter.PAST },
                key = { it.id }
            ) { booking ->
                BookingCard(
                    booking = booking,
                    effective = effectiveOf(booking),
                    now = now,
                    modifier = Modifier.animateItem(),
                    onTicket = { onTicket(booking) },
                    onExtend = { extendTarget = booking },
                    onCancel = { cancelTarget = booking }
                )
            }
        }
        item(key = "footer") { Spacer(Modifier.height(10.dp)) }
    }

    cancelTarget?.let { booking ->
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            shape = RoundedCornerShape(26.dp),
            containerColor = scheme.surfaceContainerHigh,
            icon = {
                Icon(Icons.Filled.Close, contentDescription = null, tint = scheme.error)
            },
            title = { Text("Cancel booking?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "${booking.lotName} · Slot ${booking.slotLabel} · ${booking.code}. " +
                        "The slot is released immediately and the demo refund is instant."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.cancelBooking(booking.id)
                    cancelTarget = null
                }) { Text("Cancel booking", color = scheme.error, fontWeight = FontWeight.Bold) }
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
            shape = RoundedCornerShape(26.dp),
            containerColor = scheme.surfaceContainerHigh,
            icon = {
                Icon(Icons.Filled.Schedule, contentDescription = null, tint = scheme.primary)
            },
            title = { Text("Extend by 1 hour?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "New end: ${Format.dateTime(booking.endMillis + 3_600_000L)}" +
                        (extra?.let {
                            "\nExtra fare: ${Pricing.formatInr(it.totalPaise)} incl. GST (demo)"
                        } ?: "")
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (extra != null) viewModel.extendBooking(booking.id, 1, extra.totalPaise)
                    extendTarget = null
                }) { Text("Extend", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { extendTarget = null }) { Text("Not now") }
            }
        )
    }
}

/** Hero card for the booking you are parked in right now, with countdown ring. */
@Composable
private fun ActiveBookingHero(
    booking: BookingEntity,
    now: Long,
    onTicket: () -> Unit,
    onExtend: () -> Unit
) {
    val total = (booking.endMillis - booking.startMillis).coerceAtLeast(1L)
    val remaining = (booking.endMillis - now).coerceAtLeast(0L)
    val scheme = MaterialTheme.colorScheme
    GlassCard(Modifier.fillMaxWidth(), cornerRadius = 28.dp, contentPadding = PaddingValues(0.dp)) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF14532D), Color(0xFF0E3B2A))
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 13.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(9.dp).clip(RoundedCornerShape(50))
                            .background(ParkColors.Lime)
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        "PARKED NOW",
                        style = MaterialTheme.typography.labelLarge,
                        color = ParkColors.LimeBright
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        booking.code,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
            Row(
                Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CountdownRing(
                    progress = remaining.toFloat() / total.toFloat(),
                    centerText = Format.countdown(remaining).removeSuffix(" left"),
                    subText = "remaining",
                    size = 124.dp
                )
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        booking.lotName,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LocalParking, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Slot ${booking.slotLabel}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.width(12.dp))
                        Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(booking.vehiclePlate, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Until ${Format.dateTime(booking.endMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }
            Row(
                Modifier.padding(horizontal = 18.dp).padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GradientButton(
                    text = "Show ticket",
                    onClick = onTicket,
                    icon = Icons.Filled.QrCode2,
                    modifier = Modifier.weight(1f)
                )
                GhostButton(
                    text = "Extend +1h",
                    onClick = onExtend,
                    icon = Icons.Filled.Schedule,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BookingCard(
    booking: BookingEntity,
    effective: BookingStatus,
    now: Long,
    modifier: Modifier = Modifier,
    onTicket: () -> Unit,
    onExtend: () -> Unit,
    onCancel: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    GlassCard(modifier.fillMaxWidth(), cornerRadius = 24.dp, contentPadding = PaddingValues(0.dp)) {
        Column {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(scheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.LocalParking, contentDescription = null,
                            tint = scheme.onPrimaryContainer, modifier = Modifier.size(19.dp)
                        )
                        Text(
                            booking.slotLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onPrimaryContainer
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        booking.lotName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "${booking.vehiclePlate} · ${booking.code}",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${Format.dateTime(booking.startMillis)} to ${Format.time(booking.endMillis)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (effective == BookingStatus.BOOKED) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Starts in " + Format.countdown(booking.startMillis - now).removeSuffix(" left"),
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.primary
                        )
                    }
                    if (effective == BookingStatus.ACTIVE) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            Format.countdown(booking.endMillis - now),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.primary
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    StatusPill(effective)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        Pricing.formatInr(booking.amountPaise),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "demo paid",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
            val showActions = effective == BookingStatus.BOOKED ||
                effective == BookingStatus.ACTIVE ||
                BookingRules.canExtend(effective) ||
                BookingRules.canCancel(effective)
            if (showActions) {
                Row(
                    Modifier.padding(horizontal = 18.dp).padding(bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (effective == BookingStatus.BOOKED || effective == BookingStatus.ACTIVE) {
                        GradientButton(
                            text = "Ticket",
                            onClick = onTicket,
                            icon = Icons.Filled.ConfirmationNumber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (BookingRules.canExtend(effective)) {
                        GhostButton(
                            text = "Extend +1h",
                            onClick = onExtend,
                            icon = Icons.Filled.Schedule,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (BookingRules.canCancel(effective)) {
                        GhostButton(
                            text = "Cancel",
                            onClick = onCancel,
                            danger = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
