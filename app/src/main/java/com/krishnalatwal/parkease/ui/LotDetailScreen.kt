package com.krishnalatwal.parkease.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.krishnalatwal.parkease.data.ParkingLotEntity
import com.krishnalatwal.parkease.data.SeedData
import com.krishnalatwal.parkease.data.SlotEntity
import com.krishnalatwal.parkease.domain.BookingRules
import com.krishnalatwal.parkease.domain.BookingStatus
import com.krishnalatwal.parkease.domain.Pricing
import java.util.Calendar
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

/**
 * Lot detail: map hero with glass controls, amenity pills, typical-occupancy
 * chart, time/duration chips, custom slot grid, sticky glass booking bar.
 * All availability logic unchanged — derived from overlapping bookings.
 */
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
    val scheme = MaterialTheme.colorScheme
    val distance = Geo.distanceKm(SeedData.REF_LAT, SeedData.REF_LNG, lot.latitude, lot.longitude)
    val hazeState = rememberParkHazeState()

    Box(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .parkHazeSource(hazeState)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 118.dp)
        ) {
            // Map hero with glass controls
            Box(Modifier.fillMaxWidth().height(300.dp)) {
                OsmMap(lot, Modifier.fillMaxSize())
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Transparent,
                                    scheme.background.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconCircleButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack)
                    Spacer(Modifier.weight(1f))
                    IconCircleButton(
                        icon = if (isFavourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFavourite) "Remove from favourites" else "Save to favourites",
                        onClick = { viewModel.toggleFavourite(lot.id, isFavourite) },
                        tint = if (isFavourite) Color(0xFFFB7185) else null
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.48f))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = ParkColors.Amber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${lot.rating}", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    Spacer(Modifier.width(10.dp))
                    Icon(Icons.Filled.Place, contentDescription = null, tint = ParkColors.LimeBright, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "${Geo.label(distance)} from ${SeedData.REF_LABEL}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }

            Column(Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(lot.name, style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${lot.area}, ${lot.city}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            Pricing.formatInr(lot.pricePerHourPaise),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = scheme.primary
                        )
                        Text(
                            "per hour + GST",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    lot.amenities.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        .forEach { AmenityPill(it) }
                    if (lot.open24Hours) AmenityPill("Open 24 hours")
                }
                Spacer(Modifier.height(14.dp))
                GhostButton(
                    text = "Directions in Maps app",
                    onClick = {
                        val uri = Uri.parse(
                            "geo:${lot.latitude},${lot.longitude}?q=${lot.latitude},${lot.longitude}(${Uri.encode(lot.name)})"
                        )
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    },
                    icon = Icons.Filled.Directions,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(22.dp))
                GlassCard(Modifier.fillMaxWidth()) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(9.dp))
                            Text("Typical occupancy", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.weight(1f))
                            Text(
                                "usually busy 6–9 PM",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        OccupancyChart(seed = lot.id)
                    }
                }

                Spacer(Modifier.height(26.dp))
                SectionHeader(
                    title = "When are you parking?",
                    subtitle = "Start time and duration"
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        0 to "Next slot", 1 to "+1 hr", 2 to "+2 hrs",
                        4 to "+4 hrs", 24 to "Tomorrow"
                    ).forEach { (offset, label) ->
                        ParkChip(
                            label = label,
                            selected = startOffsetHours == offset,
                            onClick = { startOffsetHours = offset; selectedSlot = null },
                            icon = if (offset == 0) Icons.Filled.Schedule else null
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 2, 3, 4, 6, 8, 12, 24).forEach { hours ->
                        ParkChip(
                            label = "${hours}h",
                            selected = durationHours == hours,
                            onClick = { durationHours = hours; selectedSlot = null },
                            icon = if (hours == 2) Icons.Filled.Timer else null
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(scheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.CalendarMonth, contentDescription = null,
                                tint = scheme.onPrimaryContainer, modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            AnimatedContent(
                                targetState = start to end,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "window"
                            ) { (s, e) ->
                                Column {
                                    Text(
                                        Format.dateTime(s),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        "until ${Format.dateTime(e)} · ${fare.billableHours}h billed",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Text(
                            Pricing.formatInr(fare.totalPaise),
                            style = MaterialTheme.typography.titleLarge,
                            color = scheme.primary
                        )
                    }
                }

                Spacer(Modifier.height(26.dp))
                SectionHeader(
                    title = "Choose your slot",
                    subtitle = if (slots.isEmpty()) "Loading bays"
                    else "${slots.size - blockedSlotIds.size} of ${slots.size} bays free for this window"
                )
                Spacer(Modifier.height(14.dp))
                if (slots.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        repeat(3) { ShimmerBox(Modifier.fillMaxWidth().height(68.dp), cornerRadius = 14.dp) }
                    }
                } else {
                    GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.LocalParking, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Entry",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = scheme.onSurfaceVariant
                                )
                                Spacer(Modifier.weight(1f))
                                Icon(Icons.Filled.AccessTime, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    Format.time(start),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            SlotGrid(
                                slots = slots,
                                blockedSlotIds = blockedSlotIds,
                                selectedSlotId = selectedSlot?.id,
                                onSelect = { selectedSlot = it }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        // Sticky glass booking bar
        GlassCard(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
                .fillMaxWidth(),
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(14.dp),
            hazeState = hazeState
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        selectedSlot?.let { "Slot ${it.label} · ${it.type}" } ?: "No slot selected",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "${Pricing.formatInr(fare.totalPaise)} incl. GST · ${fare.billableHours}h",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                GradientButton(
                    text = if (selectedSlot == null) "Select a slot" else "Book slot",
                    onClick = { selectedSlot?.let { onSlotChosen(it, start, end) } },
                    enabled = selectedSlot != null,
                    modifier = Modifier.width(158.dp)
                )
            }
        }
    }
}

/** OpenStreetMap via osmdroid — free tiles, no API key, no billing account. */
@Composable
private fun OsmMap(lot: ParkingLotEntity, modifier: Modifier = Modifier) {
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
    AndroidView(factory = { mapView }, modifier = modifier)
}
