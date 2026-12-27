package com.krishnalatwal.parkease

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import com.krishnalatwal.parkease.ui.ParkBackground
import com.krishnalatwal.parkease.ui.ParkColors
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
                ParkBackground {
                    ParkEaseApp()
                }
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
    val scheme = MaterialTheme.colorScheme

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
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = {
            SnackbarHost(snackbar) { data ->
                Snackbar(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(18.dp),
                    containerColor = scheme.surfaceContainerHighest,
                    contentColor = scheme.onSurface
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.CheckCircle, contentDescription = null,
                            tint = scheme.primary, modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(data.visuals.message, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                FloatingNavBar(
                    route = route,
                    unread = unread,
                    onSelect = { route = it }
                )
            }
        }
    ) { padding ->
        val modifier = Modifier.padding(padding)
        AnimatedContent(
            targetState = route,
            transitionSpec = {
                (fadeIn() + slideInHorizontally { it / 10 }) togetherWith
                    (fadeOut() + slideOutHorizontally { -it / 10 })
            },
            label = "route"
        ) { current ->
            when (current) {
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
}

/** Floating glass pill navigation with a springy gradient indicator. */
@Composable
private fun FloatingNavBar(route: Route, unread: Int, onSelect: (Route) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 14.dp, top = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(scheme.surface.copy(alpha = 0.92f))
                .border(1.dp, scheme.outlineVariant, RoundedCornerShape(30.dp))
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(
                icon = Icons.Filled.Explore,
                label = "Explore",
                selected = route is Route.Explore,
                onClick = { onSelect(Route.Explore) },
                modifier = Modifier.weight(1f)
            )
            NavItem(
                icon = Icons.Filled.ConfirmationNumber,
                label = "Bookings",
                selected = route is Route.Bookings,
                onClick = { onSelect(Route.Bookings) },
                modifier = Modifier.weight(1f)
            )
            NavItem(
                icon = Icons.Filled.Notifications,
                label = "Alerts",
                selected = route is Route.Notifications,
                badge = unread,
                onClick = { onSelect(Route.Notifications) },
                modifier = Modifier.weight(1f)
            )
            NavItem(
                icon = Icons.Filled.Person,
                label = "Profile",
                selected = route is Route.Profile,
                onClick = { onSelect(Route.Profile) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun NavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: Int = 0
) {
    val scheme = MaterialTheme.colorScheme
    val indicatorHeight by animateDpAsState(
        targetValue = if (selected) 52.dp else 44.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 320f),
        label = "navIndicator"
    )
    Box(
        modifier = modifier
            .height(56.dp)
            .semantics { role = Role.Tab }
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(indicatorHeight)
                .padding(horizontal = 3.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    if (selected) ParkColors.BrandGradient
                    else Brush.linearGradient(
                        listOf(
                            androidx.compose.ui.graphics.Color.Transparent,
                            androidx.compose.ui.graphics.Color.Transparent
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        icon,
                        contentDescription = label,
                        tint = if (selected) ParkColors.OnLime else scheme.onSurfaceVariant,
                        modifier = Modifier.size(23.dp)
                    )
                    if (badge > 0) {
                        Box(
                            Modifier
                                .size(17.dp)
                                .clip(CircleShape)
                                .background(scheme.error)
                                .border(1.5.dp, scheme.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (badge > 9) "9+" else "$badge",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onError
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) ParkColors.OnLime else scheme.onSurfaceVariant
                )
            }
        }
    }
}
