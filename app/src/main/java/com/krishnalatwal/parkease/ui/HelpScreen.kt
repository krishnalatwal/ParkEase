package com.krishnalatwal.parkease.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** First-launch onboarding: three value props, then auth. */
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pages = listOf(
        "🅿️" to ("Reserve before you arrive" to
            "Pick a lot, choose your exact slot and time, and it is held for you — no circling the block."),
        "🎫" to ("QR ticket entry" to
            "Pay in the app (demo) and show your QR ticket at the gate. Extend or cancel from My Bookings."),
        "🗺️" to ("Free maps, honest pricing" to
            "OpenStreetMap directions, fare shown upfront with GST. No hidden charges, no account needed to look around.")
    )
    var page by remember { mutableIntStateOf(0) }
    val (emoji, text) = pages[page]

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(emoji, fontSize = 64.sp)
        Spacer(Modifier.height(16.dp))
        Text(text.first, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(text.second, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        Text(
            "●".repeat(page + 1) + "○".repeat(pages.size - page - 1),
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { if (page < pages.lastIndex) page++ else onDone() },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text(if (page < pages.lastIndex) "Next" else "Get started") }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("Skip") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
            "Open a lot and tap 'Open in Maps app'. The in-app map uses OpenStreetMap — free, with no API key."
    )

    Column(modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Help & FAQ", fontWeight = FontWeight.SemiBold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            faqs.forEach { (question, answer) ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(question, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(answer, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
