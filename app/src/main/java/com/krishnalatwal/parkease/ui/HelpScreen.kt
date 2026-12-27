package com.krishnalatwal.parkease.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/* ------------------------------------------------------------------ */
/* Onboarding                                                          */
/* ------------------------------------------------------------------ */

private data class OnboardingPage(
    val icon: ImageVector,
    val title: String,
    val body: String,
    val seed: Long
)

/** First-launch onboarding: three value props, then auth. */
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pages = listOf(
        OnboardingPage(
            Icons.Filled.LocalParking,
            "Reserve before you arrive",
            "Pick a lot, choose your exact slot and time, and it is held for you — no circling the block, no guessing.",
            seed = 11L
        ),
        OnboardingPage(
            Icons.Filled.QrCode2,
            "QR ticket entry",
            "Pay in the app (demo) and show your QR ticket at the gate. Extend or cancel anytime from My Bookings.",
            seed = 23L
        ),
        OnboardingPage(
            Icons.Filled.Map,
            "Free maps, honest pricing",
            "OpenStreetMap directions and the fare shown upfront with GST. No hidden charges, no account needed to look around.",
            seed = 37L
        )
    )
    var page by remember { mutableIntStateOf(0) }
    val scheme = MaterialTheme.colorScheme

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 28.dp, bottom = 28.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(ParkColors.BrandGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.LocalParking, contentDescription = null,
                    tint = ParkColors.OnLime, modifier = Modifier.size(25.dp)
                )
            }
            Spacer(Modifier.width(11.dp))
            Text("ParkEase", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .semantics { role = Role.Button }
                    .clickable { onDone() }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(26.dp))

        AnimatedContent(
            targetState = page,
            transitionSpec = {
                (fadeIn() + slideInHorizontally { it / 3 }) togetherWith
                    (fadeOut() + slideOutHorizontally { -it / 3 })
            },
            label = "onboardingPage",
            modifier = Modifier.weight(1f)
        ) { current ->
            val data = pages[current]
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .border(1.dp, scheme.outlineVariant, RoundedCornerShape(32.dp))
                ) {
                    LotArt(seed = data.seed, modifier = Modifier.fillMaxSize())
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.42f))
                                )
                            )
                    )
                    if (current == 0) {
                        LottiePin(
                            Modifier
                                .align(Alignment.Center)
                                .size(150.dp)
                        )
                    } else {
                        Box(
                            Modifier
                                .align(Alignment.Center)
                                .size(104.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.38f))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                data.icon,
                                contentDescription = null,
                                tint = ParkColors.LimeBright,
                                modifier = Modifier.size(52.dp)
                            )
                        }
                    }
                    Row(
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.CheckCircle, contentDescription = null,
                            tint = ParkColors.LimeBright, modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            when (current) {
                                0 -> "Slot held for 10 minutes while you pay"
                                1 -> "Works offline, generated on your phone"
                                else -> "No API keys, no billing account"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
                Spacer(Modifier.height(28.dp))
                Text(
                    data.title,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Start
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    data.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = scheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            pages.forEachIndexed { index, _ ->
                val width by animateDpAsState(
                    targetValue = if (index == page) 34.dp else 10.dp,
                    animationSpec = spring(dampingRatio = 0.6f, stiffness = 300f),
                    label = "pageDot"
                )
                Box(
                    Modifier
                        .width(width)
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (index == page) ParkColors.BrandGradient
                            else Brush.linearGradient(
                                listOf(scheme.surfaceVariant, scheme.surfaceVariant)
                            )
                        )
                )
                if (index < pages.lastIndex) Spacer(Modifier.width(8.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
        GradientButton(
            text = if (page < pages.lastIndex) "Next" else "Get started",
            onClick = { if (page < pages.lastIndex) page++ else onDone() },
            icon = Icons.AutoMirrored.Filled.ArrowForward,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/* ------------------------------------------------------------------ */
/* Help and FAQ                                                        */
/* ------------------------------------------------------------------ */

@Composable
fun HelpScreen(modifier: Modifier = Modifier, onBack: () -> Unit) {
    val faqs = listOf(
        "How does booking work?" to
            "Choose a lot, pick date/time/duration and a free slot, confirm your vehicle, and pay (demo). Your slot is held for 10 minutes during payment, then confirmed with a QR ticket.",
        "Can someone else book my slot?" to
            "No. Held, booked and active bookings block the slot for overlapping times. Back-to-back bookings (one ends exactly when yours starts) are allowed.",
        "How is the fare calculated?" to
            "Hourly price × billable hours (rounded up, minimum 1 hour) + 18% GST. The full break-up is shown before you pay.",
        "Can I extend or cancel?" to
            "Yes, from My Bookings. Extend by an hour if the slot is free after your end time. Cancel any time before the booking starts; demo refunds are instant.",
        "Is payment real?" to
            "No — this build uses simulated UPI/card payment, clearly labelled. No money moves and no card details leave your phone.",
        "Do I need an account?" to
            "You can continue as guest. Accounts and bookings are stored on this device in the demo build.",
        "Why do lots say 'demo data'?" to
            "The seeded Delhi NCR lots demonstrate the full flow. The optional Supabase backend (see README) is how real lots and shared availability plug in.",
        "How do I get directions?" to
            "Open a lot and tap 'Directions in Maps app'. The in-app map uses OpenStreetMap — free, with no API key."
    )
    var expanded by remember { mutableIntStateOf(0) }
    val scheme = MaterialTheme.colorScheme

    Column(modifier.fillMaxSize()) {
        ParkTopBar(
            title = "Help and FAQ",
            subtitle = "Booking, fares, refunds, directions",
            onBack = onBack
        )
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCard(Modifier.fillMaxWidth(), cornerRadius = 26.dp, contentPadding = PaddingValues(0.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF14532D), Color(0xFF0E3B2A))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(ParkColors.BrandGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.SupportAgent, contentDescription = null,
                                tint = ParkColors.OnLime, modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(Modifier.width(15.dp))
                        Column {
                            Text(
                                "How can we help?",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                "Answers for the whole booking flow, below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            faqs.forEachIndexed { index, (question, answer) ->
                val isOpen = expanded == index
                GlassCard(
                    Modifier.fillMaxWidth().animateContentSize(),
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { role = Role.Button }
                                .clickable { expanded = if (isOpen) -1 else index }
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.HelpOutline, contentDescription = null,
                                tint = if (isOpen) scheme.primary else scheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                question,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                if (isOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (isOpen) "Collapse" else "Expand",
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        AnimatedVisibility(
                            visible = isOpen,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Text(
                                answer,
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(
                                    start = 51.dp, end = 18.dp, bottom = 18.dp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
