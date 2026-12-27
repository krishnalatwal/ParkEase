package com.krishnalatwal.parkease.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishnalatwal.parkease.data.ParkingLotEntity
import com.krishnalatwal.parkease.data.SeedData
import com.krishnalatwal.parkease.domain.Pricing

enum class LotSort { RATING, PRICE_LOW, DISTANCE }

@Composable
fun ExploreScreen(
    viewModel: ParkEaseViewModel,
    modifier: Modifier = Modifier,
    onLotClick: (ParkingLotEntity) -> Unit
) {
    val lots by viewModel.lots.collectAsState()
    val user by viewModel.user.collectAsState()
    var query by remember { mutableStateOf("") }
    var maxPriceRupees by remember { mutableStateOf<Long?>(null) }
    var evOnly by remember { mutableStateOf(false) }
    var favouritesOnly by remember { mutableStateOf(false) }
    val favourites by viewModel.favourites.collectAsState()
    var sort by remember { mutableStateOf(LotSort.RATING) }

    val filtered = lots
        .filter { lot ->
            val q = query.trim().lowercase()
            q.isEmpty() || lot.name.lowercase().contains(q) ||
                lot.area.lowercase().contains(q) || lot.city.lowercase().contains(q)
        }
        .filter { maxPriceRupees == null || it.pricePerHourPaise <= (maxPriceRupees ?: Long.MAX_VALUE) * 100 }
        .filter { !evOnly || it.amenities.contains("EV", ignoreCase = true) }
        .filter { !favouritesOnly || favourites.any { fav -> fav.lotId == it.id } }
        .sortedWith(
            when (sort) {
                LotSort.RATING -> compareByDescending { it.rating }
                LotSort.PRICE_LOW -> compareBy { it.pricePerHourPaise }
                LotSort.DISTANCE -> compareBy {
                    Geo.distanceKm(SeedData.REF_LAT, SeedData.REF_LNG, it.latitude, it.longitude)
                }
            }
        )

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(16.dp))
        Text(
            "Hello, ${user?.name ?: "there"}",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Parking near ${SeedData.REF_LABEL} · demo data",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            placeholder = { Text("Search area, lot or city") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = sort == LotSort.RATING, onClick = { sort = LotSort.RATING }, label = { Text("Top rated") })
            FilterChip(selected = sort == LotSort.PRICE_LOW, onClick = { sort = LotSort.PRICE_LOW }, label = { Text("Cheapest") })
            FilterChip(selected = sort == LotSort.DISTANCE, onClick = { sort = LotSort.DISTANCE }, label = { Text("Nearest") })
            FilterChip(selected = evOnly, onClick = { evOnly = !evOnly }, label = { Text("EV charging") })
            FilterChip(selected = favouritesOnly, onClick = { favouritesOnly = !favouritesOnly }, label = { Text("♥ Favourites") })
            listOf(50L, 80L).forEach { cap ->
                FilterChip(
                    selected = maxPriceRupees == cap,
                    onClick = { maxPriceRupees = if (maxPriceRupees == cap) null else cap },
                    label = { Text("Under ₹$cap/hr") }
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            Text(
                "No parking lots match. Try clearing search or filters.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 24.dp)
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(filtered, key = { it.id }) { lot ->
                LotCard(
                    lot = lot,
                    isFavourite = favourites.any { it.lotId == lot.id },
                    onToggleFavourite = {
                        viewModel.toggleFavourite(lot.id, favourites.any { it.lotId == lot.id })
                    }
                ) { onLotClick(lot) }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun LotCard(lot: ParkingLotEntity, isFavourite: Boolean, onToggleFavourite: () -> Unit, onClick: () -> Unit) {
    val distance = Geo.distanceKm(SeedData.REF_LAT, SeedData.REF_LNG, lot.latitude, lot.longitude)
    Card(modifier = Modifier.fillMaxWidth().clickable { onClick() }) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    lot.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    if (isFavourite) "♥" else "♡",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.clickable { onToggleFavourite() }.padding(4.dp)
                )
                Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(" ${lot.rating}", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "${lot.area}, ${lot.city} · ${Geo.label(distance)} away",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${Pricing.formatInr(lot.pricePerHourPaise)}/hr",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    lot.amenities.split(",").joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (lot.open24Hours) {
                Text(
                    "Open 24 hours",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
