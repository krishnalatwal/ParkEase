package com.krishnalatwal.parkease

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krishnalatwal.parkease.data.BookingEntity
import com.krishnalatwal.parkease.data.ParkingLotEntity
import com.krishnalatwal.parkease.data.SlotEntity
import com.krishnalatwal.parkease.ui.AuthScreen
import com.krishnalatwal.parkease.ui.BookingScreen
import com.krishnalatwal.parkease.ui.BookingsScreen
import com.krishnalatwal.parkease.ui.ExploreScreen
import com.krishnalatwal.parkease.ui.HelpScreen
import com.krishnalatwal.parkease.ui.OnboardingScreen
import com.krishnalatwal.parkease.ui.LotDetailScreen
import com.krishnalatwal.parkease.ui.NotificationsScreen
import com.krishnalatwal.parkease.ui.ParkEaseTheme
import com.krishnalatwal.parkease.ui.ParkEaseViewModel
import com.krishnalatwal.parkease.ui.PaymentScreen
import com.krishnalatwal.parkease.ui.ProfileScreen
import com.krishnalatwal.parkease.ui.TicketScreen

/** Simple explicit navigation state — no nav-graph magic, every route visible here. */
sealed class Route {
    data object Explore : Route()
    data object Bookings : Route()
    data object Notifications : Route()
    data object Profile : Route()
    data class LotDetail(val lot: ParkingLotEntity) : Route()
    data class Booking(val lot: ParkingLotEntity, val slot: SlotEntity, val start: Long, val end: Long) : Route()
    data class Payment(val booking: BookingEntity, val lot: ParkingLotEntity) : Route()
    data class Ticket(val booking: BookingEntity) : Route()
    data object Help : Route()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ParkEaseTheme {
                ParkEaseApp()
            }
        }
    }
}

@Composable
fun ParkEaseApp(viewModel: ParkEaseViewModel = viewModel()) {
    val user by viewModel.user.collectAsState()
    val message by viewModel.message.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var route by remember { mutableStateOf<Route>(Route.Explore) }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val onboardingPrefs = remember {
        context.getSharedPreferences("parkease_onboarding", android.content.Context.MODE_PRIVATE)
    }
    var onboardingSeen by remember {
        mutableStateOf(onboardingPrefs.getBoolean("seen", false))
    }
    if (!onboardingSeen) {
        OnboardingScreen(onDone = {
            onboardingPrefs.edit().putBoolean("seen", true).apply()
            onboardingSeen = true
        })
        return
    }

    if (user == null) {
        AuthScreen(viewModel)
        return
    }

    val showBottomBar = route is Route.Explore || route is Route.Bookings ||
        route is Route.Notifications || route is Route.Profile
    val unread = notifications.count { !it.isRead }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = route is Route.Explore,
                        onClick = { route = Route.Explore },
                        icon = { Icon(Icons.Filled.Explore, contentDescription = "Explore") },
                        label = { Text("Explore") }
                    )
                    NavigationBarItem(
                        selected = route is Route.Bookings,
                        onClick = { route = Route.Bookings },
                        icon = { Icon(Icons.Filled.ConfirmationNumber, contentDescription = "Bookings") },
                        label = { Text("Bookings") }
                    )
                    NavigationBarItem(
                        selected = route is Route.Notifications,
                        onClick = { route = Route.Notifications },
                        icon = {
                            BadgedBox(badge = { if (unread > 0) Badge { Text("$unread") } }) {
                                Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
                            }
                        },
                        label = { Text("Alerts") }
                    )
                    NavigationBarItem(
                        selected = route is Route.Profile,
                        onClick = { route = Route.Profile },
                        icon = { Icon(Icons.Filled.Person, contentDescription = "Profile") },
                        label = { Text("Profile") }
                    )
                }
            }
        }
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (val current = route) {
            is Route.Explore -> ExploreScreen(
                viewModel = viewModel,
                modifier = modifier,
                onLotClick = { route = Route.LotDetail(it) }
            )
            is Route.Bookings -> BookingsScreen(
                viewModel = viewModel,
                modifier = modifier,
                onTicket = { route = Route.Ticket(it) },
                onExplore = { route = Route.Explore }
            )
            is Route.Notifications -> NotificationsScreen(viewModel, modifier)
            is Route.Profile -> ProfileScreen(viewModel, modifier, onHelp = { route = Route.Help })
            is Route.Help -> HelpScreen(modifier = modifier, onBack = { route = Route.Profile })
            is Route.LotDetail -> LotDetailScreen(
                viewModel = viewModel,
                lot = current.lot,
                modifier = modifier,
                onBack = { route = Route.Explore },
                onSlotChosen = { slot, start, end -> route = Route.Booking(current.lot, slot, start, end) }
            )
            is Route.Booking -> BookingScreen(
                viewModel = viewModel,
                lot = current.lot,
                slot = current.slot,
                startMillis = current.start,
                endMillis = current.end,
                modifier = modifier,
                onBack = { route = Route.LotDetail(current.lot) },
                onHeld = { booking -> route = Route.Payment(booking, current.lot) }
            )
            is Route.Payment -> PaymentScreen(
                viewModel = viewModel,
                booking = current.booking,
                lot = current.lot,
                modifier = modifier,
                onPaid = { confirmed -> route = Route.Ticket(confirmed) },
                onCancelHold = { route = Route.LotDetail(current.lot) }
            )
            is Route.Ticket -> TicketScreen(
                booking = current.booking,
                modifier = modifier,
                onDone = { route = Route.Bookings }
            )
        }
    }
}
