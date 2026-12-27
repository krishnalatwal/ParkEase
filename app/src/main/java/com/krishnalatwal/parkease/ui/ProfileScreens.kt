package com.krishnalatwal.parkease.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishnalatwal.parkease.domain.Pricing

/* ------------------------------------------------------------------ */
/* Notifications                                                       */
/* ------------------------------------------------------------------ */

@Composable
fun NotificationsScreen(viewModel: ParkEaseViewModel, modifier: Modifier = Modifier) {
    val notifications by viewModel.notifications.collectAsState()
    val scheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) { viewModel.markNotificationsRead() }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            ParkTopBar(
                title = "Alerts",
                subtitle = if (notifications.isEmpty()) "Booking updates land here"
                else "${notifications.size} update(s) for your bookings",
                horizontalPadding = 0.dp
            )
        }
        if (notifications.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    kind = EmptyArtKind.BELL,
                    title = "All quiet",
                    body = "Booking confirmations, extensions and cancellations will appear here as they happen."
                )
            }
        } else {
            items(notifications, key = { it.id }) { notification ->
                val (icon, tint) = when {
                    notification.title.contains("cancel", ignoreCase = true) ->
                        Icons.Filled.Close to scheme.error
                    notification.title.contains("extend", ignoreCase = true) ->
                        Icons.Filled.Schedule to ParkColors.Amber
                    notification.title.contains("confirm", ignoreCase = true) ||
                        notification.title.contains("book", ignoreCase = true) ->
                        Icons.Filled.ConfirmationNumber to scheme.primary
                    else -> Icons.Filled.Notifications to scheme.secondary
                }
                GlassCard(
                    Modifier.fillMaxWidth().animateItem(),
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(tint.copy(alpha = 0.16f))
                                .border(1.dp, tint.copy(alpha = 0.4f), RoundedCornerShape(15.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(23.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    notification.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!notification.isRead) {
                                    Box(
                                        Modifier.size(9.dp).clip(CircleShape)
                                            .background(ParkColors.Lime)
                                    )
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                notification.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(7.dp))
                            Text(
                                Format.dateTime(notification.createdMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        item(key = "footer") { Spacer(Modifier.height(10.dp)) }
    }
}

/* ------------------------------------------------------------------ */
/* Profile, vehicles, favourites, settings                             */
/* ------------------------------------------------------------------ */

@Composable
fun ProfileScreen(
    viewModel: ParkEaseViewModel,
    modifier: Modifier = Modifier,
    onHelp: () -> Unit = {}
) {
    val user by viewModel.user.collectAsState()
    val vehicles by viewModel.vehicles.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    val favourites by viewModel.favourites.collectAsState()
    val lots by viewModel.lots.collectAsState()
    var name by remember(user?.id) { mutableStateOf(user?.name ?: "") }
    var plate by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Car") }
    var label by remember { mutableStateOf("") }
    var showResetConfirm by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val favouriteLots = lots.filter { lot -> favourites.any { it.lotId == lot.id } }
    val initials = (user?.name ?: "P").trim().split(" ")
        .mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString("")
        .ifEmpty { "P" }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp)
    ) {
        ParkTopBar(
            title = "Profile",
            subtitle = "Account, vehicles and settings",
            horizontalPadding = 0.dp
        )

        // Identity hero
        GlassCard(Modifier.fillMaxWidth(), cornerRadius = 28.dp, contentPadding = PaddingValues(0.dp)) {
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF14532D), Color(0xFF0E3B2A), Color(0xFF0B2E3D))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(ParkColors.BrandGradient)
                                .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                initials,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = ParkColors.OnLime
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                user?.name ?: "Guest",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                user?.email ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (user?.isGuest == true) {
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(ParkColors.Amber.copy(alpha = 0.22f))
                                        .border(1.dp, ParkColors.Amber.copy(alpha = 0.6f), RoundedCornerShape(50))
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Person, contentDescription = null, tint = ParkColors.Amber, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Guest account",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatPill(Icons.Filled.ConfirmationNumber, "${bookings.size}", "bookings", Modifier.weight(1f))
                    StatPill(Icons.Filled.Badge, "${vehicles.size}", "vehicles", Modifier.weight(1f))
                    StatPill(Icons.Filled.Favorite, "${favourites.size}", "favourites", Modifier.weight(1f))
                }
            }
        }
        if (user?.isGuest == true) {
            Spacer(Modifier.height(10.dp))
            Text(
                "Register to keep bookings under your own account instead of the shared guest profile.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(24.dp))
        SectionHeader(title = "Display name")
        Spacer(Modifier.height(12.dp))
        ParkTextField(
            value = name,
            onValueChange = { name = it },
            label = "Display name",
            leadingIcon = Icons.Filled.Person
        )
        Spacer(Modifier.height(12.dp))
        GhostButton(
            text = "Save name",
            onClick = { if (name.isNotBlank()) viewModel.updateName(name) },
            icon = Icons.Filled.Save,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(28.dp))
        SectionHeader(
            title = "My vehicles",
            subtitle = "Pick one at booking, no typing plates"
        )
        Spacer(Modifier.height(12.dp))
        if (vehicles.isEmpty()) {
            GlassCard(Modifier.fillMaxWidth()) {
                EmptyState(
                    kind = EmptyArtKind.VEHICLE,
                    title = "No vehicles saved",
                    body = "Add your plate once and booking becomes one tap."
                )
            }
            Spacer(Modifier.height(14.dp))
        }
        vehicles.forEach { vehicle ->
            GlassCard(
                Modifier.fillMaxWidth().padding(bottom = 10.dp),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(scheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            vehicleIcon(vehicle.type), contentDescription = null,
                            tint = scheme.onPrimaryContainer, modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            vehicle.plate,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            vehicle.type + if (vehicle.label.isNotBlank()) " · ${vehicle.label}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    IconCircleButton(
                        icon = Icons.Filled.Delete,
                        contentDescription = "Delete vehicle ${vehicle.plate}",
                        onClick = { viewModel.deleteVehicle(vehicle) },
                        tint = scheme.error
                    )
                }
            }
        }
        ParkTextField(
            value = plate,
            onValueChange = { plate = it.uppercase() },
            label = "Plate, e.g. DL8CAF1234",
            leadingIcon = Icons.Filled.Badge
        )
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Car", "Bike", "EV").forEach { option ->
                ParkChip(
                    label = option,
                    selected = type == option,
                    onClick = { type = option },
                    icon = vehicleIcon(option)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        ParkTextField(
            value = label,
            onValueChange = { label = it },
            label = "Label (optional), e.g. Home car",
            leadingIcon = Icons.Filled.Label
        )
        Spacer(Modifier.height(14.dp))
        GradientButton(
            text = "Add vehicle",
            onClick = {
                viewModel.addVehicle(plate, type, label)
                plate = ""; label = ""
            },
            icon = Icons.Filled.Add,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(28.dp))
        SectionHeader(
            title = "Favourite lots",
            subtitle = "Hearted from Explore"
        )
        Spacer(Modifier.height(12.dp))
        if (favouriteLots.isEmpty()) {
            GlassCard(Modifier.fillMaxWidth()) {
                EmptyState(
                    kind = EmptyArtKind.HEART,
                    title = "No favourites yet",
                    body = "Tap the heart on any lot in Explore and it will be saved here for quick booking."
                )
            }
        } else {
            favouriteLots.forEach { lot ->
                GlassCard(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LotArt(seed = lot.id, modifier = Modifier.size(width = 92.dp, height = 84.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                            Text(
                                lot.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Place, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "${lot.area}, ${lot.city}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = ParkColors.Amber, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "${lot.rating} · ${Pricing.formatInr(lot.pricePerHourPaise)}/hr",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                        IconCircleButton(
                            icon = Icons.Filled.Favorite,
                            contentDescription = "Remove ${lot.name} from favourites",
                            onClick = { viewModel.toggleFavourite(lot.id, true) },
                            tint = Color(0xFFFB7185),
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        SectionHeader(title = "Settings")
        Spacer(Modifier.height(12.dp))
        GlassCard(Modifier.fillMaxWidth(), cornerRadius = 24.dp, contentPadding = PaddingValues(8.dp)) {
            Column {
                SettingsRow(
                    icon = Icons.Filled.HelpOutline,
                    title = "Help and FAQ",
                    subtitle = "Booking, fares, refunds, directions",
                    onClick = onHelp
                )
                SettingsRow(
                    icon = Icons.Filled.Refresh,
                    title = "Reset demo parking lots",
                    subtitle = "Restore the seeded Delhi NCR catalogue",
                    onClick = { showResetConfirm = true }
                )
                SettingsRow(
                    icon = Icons.Filled.Logout,
                    title = "Log out",
                    subtitle = "Bookings stay on this device",
                    danger = true,
                    onClick = { viewModel.logout() }
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Filled.Info, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "ParkEase 2.0.0 · Student project revived to production, 2026. " +
                    "Demo data and simulated payments. Map data © OpenStreetMap contributors.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            shape = RoundedCornerShape(26.dp),
            containerColor = scheme.surfaceContainerHigh,
            icon = { Icon(Icons.Filled.Refresh, contentDescription = null, tint = scheme.primary) },
            title = { Text("Reset demo lots?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "The seeded parking lots and slots are restored to their original state. " +
                        "Your account, vehicles and bookings are not touched."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetDemoData()
                    showResetConfirm = false
                }) { Text("Reset lots", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    danger: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val tint = if (danger) scheme.error else scheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .semantics { role = Role.Button }
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = if (danger) scheme.error else scheme.onSurface
            )
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
        Icon(
            Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp)
        )
    }
}
