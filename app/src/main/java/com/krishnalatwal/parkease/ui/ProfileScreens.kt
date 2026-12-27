package com.krishnalatwal.parkease.ui

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun NotificationsScreen(viewModel: ParkEaseViewModel, modifier: Modifier = Modifier) {
    val notifications by viewModel.notifications.collectAsState()

    LaunchedEffect(Unit) { viewModel.markNotificationsRead() }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(16.dp))
        Text("Alerts", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        if (notifications.isEmpty()) {
            Text(
                "No alerts yet. Booking confirmations and changes will appear here.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(notifications, key = { it.id }) { notification ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(notification.title, fontWeight = FontWeight.SemiBold)
                        Text(notification.body, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            Format.dateTime(notification.createdMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
fun ProfileScreen(viewModel: ParkEaseViewModel, modifier: Modifier = Modifier, onHelp: () -> Unit = {}) {
    val user by viewModel.user.collectAsState()
    val vehicles by viewModel.vehicles.collectAsState()
    var name by remember(user?.id) { mutableStateOf(user?.name ?: "") }
    var plate by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Car") }
    var label by remember { mutableStateOf("") }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        Text("Profile", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            user?.email ?: "",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (user?.isGuest == true) {
            Text(
                "Guest account — register to keep bookings under your own account.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = name, onValueChange = { name = it },
            label = { Text("Display name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { if (name.isNotBlank()) viewModel.updateName(name) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save name") }

        Spacer(Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(Modifier.height(16.dp))
        Text("My vehicles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        if (vehicles.isEmpty()) {
            Text(
                "No vehicles saved yet.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        vehicles.forEach { vehicle ->
            Card(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Row(
                    Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(vehicle.plate, fontWeight = FontWeight.Bold)
                        Text(
                            vehicle.type + if (vehicle.label.isNotBlank()) " · ${vehicle.label}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { viewModel.deleteVehicle(vehicle) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete vehicle")
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = plate, onValueChange = { plate = it.uppercase() },
            label = { Text("Plate, e.g. DL8CAF1234") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Car", "Bike", "EV").forEach { option ->
                FilterChip(
                    selected = type == option,
                    onClick = { type = option },
                    label = { Text(option) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = label, onValueChange = { label = it },
            label = { Text("Label (optional), e.g. Home car") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                viewModel.addVehicle(plate, type, label)
                plate = ""; label = ""
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Add vehicle") }

        Spacer(Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(Modifier.height(16.dp))
        Text("Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onHelp, modifier = Modifier.fillMaxWidth()) {
            Text("Help & FAQ")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { viewModel.resetDemoData() }, modifier = Modifier.fillMaxWidth()) {
            Text("Reset demo parking lots")
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { viewModel.logout() }, modifier = Modifier.fillMaxWidth()) {
            Text("Log out", color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "ParkEase 2.0.0 · Student project revived to production, 2026.\n" +
                "Demo data and simulated payments. Map data © OpenStreetMap contributors.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
    }
}
