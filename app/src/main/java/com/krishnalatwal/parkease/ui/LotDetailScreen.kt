package com.krishnalatwal.parkease.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.krishnalatwal.parkease.data.ParkingLotEntity
import com.krishnalatwal.parkease.data.SlotEntity
import com.krishnalatwal.parkease.domain.BookingRules
import com.krishnalatwal.parkease.domain.BookingStatus
import com.krishnalatwal.parkease.domain.Pricing
import java.util.Calendar
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LotDetailScreen(
    viewModel: ParkEaseViewModel,
    lot: ParkingLotEntity,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onSlotChosen: (SlotEntity, Long, Long) -> Unit
) {
    val context = LocalContext.current
    // Booking window: starts at next half hour, duration selectable.
    var startOffsetHours by remember { mutableIntStateOf(0) }
    var durationHours by remember { mutableIntStateOf(2) }
    val baseStart = remember {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MINUTE, 30 - cal.get(Calendar.MINUTE) % 30)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.timeInMillis
    }
    val start = baseStart + startOffsetHours * 3_600_000L
    val end = start + durationHours * 3_600_000L

    val slots by viewModel.observeSlots(lot.id).collectAsState(initial = emptyList())
    val overlapping by viewModel.observeOverlapping(lot.id, start, end)
        .collectAsState(initial = emptyList())
    val now = System.currentTimeMillis()
    val blockedSlotIds = overlapping
        .filter { booking ->
            val effective = BookingRules.effectiveStatus(
                BookingStatus.valueOf(booking.status),
                booking.startMillis, booking.endMillis, booking.createdMillis, now
            )
            BookingRules.blocksSlot(effective)
        }
        .map { it.slotId }
        .toSet()

    var selectedSlot by remember { mutableStateOf<SlotEntity?>(null) }
    val favourites by viewModel.favourites.collectAsState()
    val isFavourite = favourites.any { it.lotId == lot.id }
    val fare = Pricing.fare(lot.pricePerHourPaise, start, end)

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(lot.name, fontWeight = FontWeight.SemiBold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(onClick = { viewModel.toggleFavourite(lot.id, isFavourite) }) {
                    Text(if (isFavourite) "♥" else "♡", color = MaterialTheme.colorScheme.error)
                }
            }
        )
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Text(
                "${lot.area}, ${lot.city} · ★ ${lot.rating} · ${Pricing.formatInr(lot.pricePerHourPaise)}/hr",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                lot.amenities.split(",").joinToString(" · ") +
                    if (lot.open24Hours) " · Open 24 hours" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            OsmMap(lot)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    val uri = Uri.parse("geo:${lot.latitude},${lot.longitude}?q=${lot.latitude},${lot.longitude}(${Uri.encode(lot.name)})")
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Open in Maps app for directions") }

            Spacer(Modifier.height(20.dp))
            Text("When", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0 to "Next slot", 1 to "+1 hr", 2 to "+2 hrs", 4 to "+4 hrs", 24 to "Tomorrow").forEach { (offset, label) ->
                    FilterChip(
                        selected = startOffsetHours == offset,
                        onClick = { startOffsetHours = offset; selectedSlot = null },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1, 2, 3, 4, 6, 8, 12, 24).forEach { hours ->
                    FilterChip(
                        selected = durationHours == hours,
                        onClick = { durationHours = hours; selectedSlot = null },
                        label = { Text("${hours}h") }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "${Format.dateTime(start)}  →  ${Format.dateTime(end)}",
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(Modifier.height(20.dp))
            Text(
                "Choose a slot  (${slots.size - blockedSlotIds.size} free)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Green = free · Grey = booked for this time · EV / ♿ marked",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            slots.chunked(6).forEach { rowSlots ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowSlots.forEach { slot ->
                        val blocked = slot.id in blockedSlotIds
                        val selected = selectedSlot?.id == slot.id
                        val bg = when {
                            blocked -> MaterialTheme.colorScheme.surfaceVariant
                            selected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.primaryContainer
                        }
                        val fg = when {
                            blocked -> MaterialTheme.colorScheme.onSurfaceVariant
                            selected -> MaterialTheme.colorScheme.onPrimary
                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.9f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = !blocked) { selectedSlot = slot },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(slot.label, fontWeight = FontWeight.Bold, color = fg)
                                Text(
                                    when (slot.type) {
                                        "EV" -> "EV"
                                        "Accessible" -> "♿"
                                        else -> ""
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fg
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { selectedSlot?.let { onSlotChosen(it, start, end) } },
                enabled = selectedSlot != null,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(
                    if (selectedSlot == null) "Select a slot"
                    else "Book slot ${selectedSlot?.label} · ${Pricing.formatInr(fare.totalPaise)} incl. GST"
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** OpenStreetMap via osmdroid — free tiles, no API key, no billing account. */
@Composable
private fun OsmMap(lot: ParkingLotEntity) {
    val context = LocalContext.current
    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(16.0)
            val point = GeoPoint(lot.latitude, lot.longitude)
            controller.setCenter(point)
            val marker = Marker(this)
            marker.position = point
            marker.title = lot.name
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            overlays.add(marker)
        }
    }
    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose { mapView.onPause() }
    }
    AndroidView(
        factory = { mapView },
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(16.dp))
    )
}
