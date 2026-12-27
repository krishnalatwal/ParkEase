package com.krishnalatwal.parkease.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishnalatwal.parkease.data.BookingEntity
import com.krishnalatwal.parkease.data.BookingResult
import com.krishnalatwal.parkease.data.ParkingLotEntity
import com.krishnalatwal.parkease.data.SlotEntity
import com.krishnalatwal.parkease.domain.BookingRules
import com.krishnalatwal.parkease.domain.Pricing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private val FlowSteps = listOf("Slot", "Confirm", "Pay", "Ticket")

@Composable
private fun ErrorBanner(message: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.errorContainer.copy(alpha = 0.55f))
            .border(1.dp, scheme.error.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = scheme.error, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = scheme.onErrorContainer)
    }
}

@Composable
private fun DemoBanner(text: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ParkColors.Amber.copy(alpha = 0.14f))
            .border(1.dp, ParkColors.Amber.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Info, contentDescription = null, tint = ParkColors.Amber, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
    }
}

/* ------------------------------------------------------------------ */
/* Confirm booking                                                     */
/* ------------------------------------------------------------------ */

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
    val scheme = MaterialTheme.colorScheme

    Column(modifier.fillMaxSize()) {
        ParkTopBar(
            title = "Confirm booking",
            subtitle = "${lot.name} · Slot ${slot.label}",
            onBack = onBack
        )
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            StepIndicator(current = 1, labels = FlowSteps)
            Spacer(Modifier.height(22.dp))

            GlassCard(Modifier.fillMaxWidth(), cornerRadius = 26.dp, contentPadding = PaddingValues(0.dp)) {
                Column {
                    Box(Modifier.fillMaxWidth().height(104.dp)) {
                        LotArt(seed = lot.id, modifier = Modifier.fillMaxSize())
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                                )
                            )
                        )
                        Row(
                            Modifier.align(Alignment.BottomStart).padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ParkColors.BrandGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    slot.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ParkColors.OnLime
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(lot.name, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                Text(
                                    "${lot.area}, ${lot.city}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                    Column(Modifier.padding(18.dp)) {
                        SummaryRow("Slot", "${slot.label} (${slot.type})")
                        SummaryRow("From", Format.dateTime(startMillis))
                        SummaryRow("To", Format.dateTime(endMillis))
                        SummaryRow("Duration", "${fare.billableHours} hour(s)")
                        Spacer(Modifier.height(10.dp))
                        DashedDivider()
                        Spacer(Modifier.height(10.dp))
                        SummaryRow("Base fare", Pricing.formatInr(fare.basePaise))
                        SummaryRow("GST (18%)", Pricing.formatInr(fare.gstPaise))
                        SummaryRow("Total", Pricing.formatInr(fare.totalPaise), bold = true, valueColor = scheme.primary)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            SectionHeader(title = "Your vehicle", subtitle = "The plate the gate will check")
            Spacer(Modifier.height(12.dp))
            if (vehicles.isNotEmpty()) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    vehicles.forEach { vehicle ->
                        val selected = plate == vehicle.plate
                        GlassCard(
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            onClick = { selectedPlate = vehicle.plate }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    vehicleIcon(vehicle.type),
                                    contentDescription = null,
                                    tint = if (selected) scheme.primary else scheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        vehicle.plate,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        vehicle.type + if (vehicle.label.isNotBlank()) " · ${vehicle.label}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Spacer(Modifier.width(10.dp))
                                    Box(
                                        Modifier.size(10.dp).clip(CircleShape)
                                            .background(ParkColors.Lime)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
            ParkTextField(
                value = newPlate,
                onValueChange = { newPlate = it.uppercase(); selectedPlate = null },
                label = if (vehicles.isEmpty()) "Vehicle plate, e.g. DL8CAF1234" else "Or enter another plate",
                leadingIcon = Icons.Filled.Badge
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Car", "Bike", "EV").forEach { type ->
                    ParkChip(
                        label = type,
                        selected = newType == type,
                        onClick = { newType = type },
                        icon = vehicleIcon(type)
                    )
                }
            }

            error?.let {
                Spacer(Modifier.height(16.dp))
                ErrorBanner(it)
            }

            Spacer(Modifier.height(26.dp))
            GradientButton(
                text = "Hold slot and pay ${Pricing.formatInr(fare.totalPaise)}",
                onClick = {
                    if (plate.isBlank()) {
                        error = "Enter your vehicle plate"
                        return@GradientButton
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
                loading = busy,
                icon = Icons.Filled.Lock,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Timer, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Slot is held for 10 minutes while you pay. Payment is a demo — no real money moves.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Demo payment                                                        */
/* ------------------------------------------------------------------ */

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
    val scheme = MaterialTheme.colorScheme

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            now = System.currentTimeMillis()
        }
    }
    val holdLeft = (booking.createdMillis + BookingRules.HOLD_MILLIS - now).coerceAtLeast(0L)
    val holdMinutes = holdLeft / 60_000
    val holdSeconds = (holdLeft % 60_000) / 1_000

    Column(modifier.fillMaxSize()) {
        ParkTopBar(
            title = "Payment",
            subtitle = "Demo checkout · ${booking.code}"
        )
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            StepIndicator(current = 2, labels = FlowSteps)
            Spacer(Modifier.height(22.dp))

            GlassCard(Modifier.fillMaxWidth(), cornerRadius = 26.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CountdownRing(
                        progress = holdLeft.toFloat() / BookingRules.HOLD_MILLIS.toFloat(),
                        centerText = "%d:%02d".format(holdMinutes, holdSeconds),
                        subText = "slot held",
                        size = 112.dp
                    )
                    Spacer(Modifier.width(18.dp))
                    Column(Modifier.weight(1f)) {
                        Text(lot.name, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(6.dp))
                        SummaryRow("Slot", booking.slotLabel)
                        SummaryRow("Vehicle", booking.vehiclePlate)
                        SummaryRow("Booking", booking.code)
                        SummaryRow(
                            "Amount",
                            Pricing.formatInr(booking.amountPaise),
                            bold = true,
                            valueColor = scheme.primary
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            DemoBanner(
                "Simulated payment for the demo build. No gateway is connected, " +
                    "no money is charged, and nothing you type leaves this phone."
            )

            Spacer(Modifier.height(22.dp))
            SectionHeader(title = "Pay with", subtitle = "UPI or card (demo)")
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MethodCard(
                    label = "UPI",
                    caption = "Instant, demo",
                    icon = Icons.Filled.AccountBalanceWallet,
                    selected = method == "UPI",
                    onClick = { method = "UPI" },
                    modifier = Modifier.weight(1f)
                )
                MethodCard(
                    label = "Card",
                    caption = "16-digit, demo",
                    icon = Icons.Filled.CreditCard,
                    selected = method == "Card",
                    onClick = { method = "Card" },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(16.dp))
            AnimatedContent(
                targetState = method,
                transitionSpec = {
                    (fadeIn() + slideInHorizontally { it / 6 }) togetherWith
                        (fadeOut() + slideOutHorizontally { -it / 6 })
                },
                label = "payMethod"
            ) { current ->
                if (current == "UPI") {
                    ParkTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = "UPI ID, e.g. name@okhdfc",
                        leadingIcon = Icons.Filled.AccountBalanceWallet,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                } else {
                    ParkTextField(
                        value = cardNumber,
                        onValueChange = { cardNumber = it.filter { c -> c.isDigit() }.take(16) },
                        label = "Card number (demo)",
                        placeholder = "1234 5678 9012 3456",
                        leadingIcon = Icons.Filled.CreditCard,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }

            error?.let {
                Spacer(Modifier.height(16.dp))
                ErrorBanner(it)
            }

            Spacer(Modifier.height(26.dp))
            GradientButton(
                text = "Pay ${Pricing.formatInr(booking.amountPaise)} (demo)",
                onClick = {
                    val valid = if (method == "UPI") {
                        upiId.contains("@") && upiId.length >= 5
                    } else {
                        cardNumber.length == 16
                    }
                    if (!valid) {
                        error = if (method == "UPI") "Enter a valid UPI ID" else "Enter a 16-digit card number"
                        return@GradientButton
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
                loading = busy,
                icon = Icons.Filled.Security,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            GhostButton(
                text = "Cancel and release slot",
                onClick = {
                    viewModel.cancelBooking(booking.id)
                    onCancelHold()
                },
                enabled = !busy,
                danger = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MethodCard(
    label: String,
    caption: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (selected) Brush.linearGradient(
                    listOf(scheme.primaryContainer, scheme.secondaryContainer)
                ) else Brush.linearGradient(
                    listOf(scheme.surface.copy(alpha = 0.6f), scheme.surface.copy(alpha = 0.6f))
                )
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) scheme.primary else scheme.outlineVariant,
                shape = RoundedCornerShape(20.dp)
            )
            .semantics { role = Role.Button }
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Column {
            Icon(
                icon, contentDescription = null,
                tint = if (selected) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(caption, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
        }
        if (selected) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(ParkColors.Lime)
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/* Perforated QR ticket                                                */
/* ------------------------------------------------------------------ */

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
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ParkTopBar(title = "Your ticket", subtitle = "Show the QR at entry", horizontalPadding = 0.dp)
        StepIndicator(current = 3, labels = FlowSteps)
        Spacer(Modifier.height(18.dp))
        LottieSuccess(Modifier.size(96.dp))
        Spacer(Modifier.height(8.dp))
        Text("Booking confirmed", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Your slot is reserved. Drive in, scan, park.",
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(22.dp))

        GlassCard(
            Modifier.fillMaxWidth(),
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(0.dp)
        ) {
            Column {
                // Ticket header band
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(ParkColors.BrandGradient)
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.LocalParking, contentDescription = null,
                            tint = ParkColors.OnLime, modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                booking.lotName,
                                style = MaterialTheme.typography.titleLarge,
                                color = ParkColors.OnLime
                            )
                            Text(
                                "Slot ${booking.slotLabel} · ${booking.vehiclePlate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ParkColors.OnLime.copy(alpha = 0.85f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "TICKET",
                                style = MaterialTheme.typography.labelSmall,
                                color = ParkColors.OnLime.copy(alpha = 0.75f),
                                letterSpacing = 2.sp
                            )
                            Text(
                                booking.code,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = ParkColors.OnLime
                            )
                        }
                    }
                }

                Column(
                    Modifier.padding(horizontal = 20.dp).padding(top = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White)
                            .border(1.dp, scheme.outlineVariant, RoundedCornerShape(22.dp))
                            .padding(16.dp)
                    ) {
                        Image(
                            bitmap = qr.asImageBitmap(),
                            contentDescription = "Booking QR code ${booking.code}",
                            modifier = Modifier.size(208.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.QrCode2, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(
                            "Show this QR at entry",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }

                // Perforation with notch cutouts
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DashedDivider()
                    Box(
                        Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = (-34).dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(scheme.background)
                            .border(1.dp, scheme.outlineVariant, CircleShape)
                    )
                    Box(
                        Modifier
                            .align(Alignment.CenterEnd)
                            .offset(x = 34.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(scheme.background)
                            .border(1.dp, scheme.outlineVariant, CircleShape)
                    )
                }

                Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TicketField(
                            icon = Icons.Filled.CalendarMonth,
                            label = "From",
                            value = Format.dateTime(booking.startMillis),
                            modifier = Modifier.weight(1f)
                        )
                        TicketField(
                            icon = Icons.Filled.Schedule,
                            label = "To",
                            value = Format.dateTime(booking.endMillis),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TicketField(
                            icon = Icons.Filled.DirectionsCar,
                            label = "Vehicle",
                            value = booking.vehiclePlate,
                            modifier = Modifier.weight(1f)
                        )
                        TicketField(
                            icon = Icons.Filled.ReceiptLong,
                            label = "Paid (demo)",
                            value = Pricing.formatInr(booking.amountPaise),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    BarcodeStripes(seed = booking.code, modifier = Modifier.fillMaxWidth().height(44.dp))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        booking.code,
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        letterSpacing = 4.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Place, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(7.dp))
            Text(
                "Extend or cancel anytime from My Bookings.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(20.dp))
        GradientButton(
            text = "View my bookings",
            onClick = onDone,
            icon = Icons.Filled.ReceiptLong,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun TicketField(icon: ImageVector, label: String, value: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(5.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    }
}

/** Deterministic barcode-style stripes derived from the ticket code. */
@Composable
private fun BarcodeStripes(seed: String, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.onSurface
    Canvas(modifier) {
        val random = Random(seed.hashCode().toLong())
        var x = 0f
        while (x < size.width) {
            val w = 2f + random.nextFloat() * 7f
            if (random.nextFloat() < 0.72f) {
                drawLine(color, Offset(x, 0f), Offset(x, size.height), strokeWidth = w)
            }
            x += w + 2.5f + random.nextFloat() * 4f
        }
    }
}
