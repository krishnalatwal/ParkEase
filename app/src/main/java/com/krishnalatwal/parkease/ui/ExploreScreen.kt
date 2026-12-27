package com.krishnalatwal.parkease.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EvStation
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishnalatwal.parkease.data.ParkingLotEntity
import com.krishnalatwal.parkease.data.SeedData
import com.krishnalatwal.parkease.domain.Pricing

enum class LotSort { RATING, PRICE_LOW, DISTANCE }

/**
 * Map-forward explore: gradient hero with skyline art, floating glass search
 * (real Haze blur over the scrolling sheet), filter chips, then bottom-sheet
 * style lot cards with per-lot Canvas art.
 */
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
    val hazeState = rememberParkHazeState()
    val listState = rememberLazyListState()
    val showFloatingSearch = listState.firstVisibleItemIndex >= 2 ||
        (listState.firstVisibleItemIndex == 1 && listState.firstVisibleItemScrollOffset > 120)
    val scheme = MaterialTheme.colorScheme
    val dark = isDarkScheme()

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

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().parkHazeSource(hazeState),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            item(key = "hero") {
                Box(Modifier.fillMaxWidth()) {
                    LotArt(seed = 42L, modifier = Modifier.fillMaxWidth().height(252.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(252.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.42f),
                                        Color.Transparent,
                                        scheme.background.copy(alpha = 0.55f)
                                    )
                                )
                            )
                    )
                    Column(Modifier.padding(horizontal = 20.dp).padding(top = 22.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ParkColors.BrandGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.LocalParking,
                                    contentDescription = null,
                                    tint = ParkColors.OnLime,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "ParkEase",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    "Reserve before you arrive",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.82f)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.35f))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.MyLocation, contentDescription = null,
                                    tint = ParkColors.LimeBright, modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    SeedData.REF_LABEL,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }
                        Spacer(Modifier.height(26.dp))
                        Text(
                            "Hello, ${user?.name?.substringBefore(" ") ?: "there"}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            "Where are you parking today?",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            // Bottom-sheet surface that the lot cards live on.
            item(key = "sheetTop") {
                Column(
                    Modifier
                        .offset(y = (-26).dp)
                        .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                        .background(scheme.background.copy(alpha = 0.92f))
                        .padding(top = 14.dp)
                ) {
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(44.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(scheme.outlineVariant)
                    )
                    Spacer(Modifier.height(16.dp))
                    Box(Modifier.padding(horizontal = 16.dp)) {
                        SearchBar(query = query, onQueryChange = { query = it })
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatPill(
                            Icons.Filled.LocalParking,
                            "${lots.size} lots",
                            "near ${SeedData.REF_LABEL}"
                        )
                        StatPill(
                            Icons.Filled.LocalOffer,
                            lots.minOfOrNull { it.pricePerHourPaise }
                                ?.let { "from ${Pricing.formatInr(it)}/hr" } ?: "—",
                            "best price"
                        )
                        StatPill(
                            Icons.Filled.Favorite,
                            "${favourites.size} saved",
                            "favourites"
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ParkChip("Top rated", sort == LotSort.RATING, { sort = LotSort.RATING }, icon = Icons.Filled.Star)
                        ParkChip("Cheapest", sort == LotSort.PRICE_LOW, { sort = LotSort.PRICE_LOW }, icon = Icons.Filled.LocalOffer)
                        ParkChip("Nearest", sort == LotSort.DISTANCE, { sort = LotSort.DISTANCE }, icon = Icons.Filled.Place)
                        ParkChip("EV charging", evOnly, { evOnly = !evOnly }, icon = Icons.Filled.EvStation)
                        ParkChip("Favourites", favouritesOnly, { favouritesOnly = !favouritesOnly }, icon = Icons.Filled.Favorite)
                        listOf(50L, 80L).forEach { cap ->
                            ParkChip(
                                "Under ₹$cap/hr",
                                maxPriceRupees == cap,
                                { maxPriceRupees = if (maxPriceRupees == cap) null else cap }
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(
                        Modifier.padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (lots.isEmpty()) "Finding parking" else "${filtered.size} places to park",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "Demo data",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    // 38dp: cards below are offset up 26dp over the sheet edge.
                    Spacer(Modifier.height(38.dp))
                }
            }

            if (lots.isEmpty()) {
                items(3, key = { "shimmer$it" }) {
                    Box(Modifier.padding(horizontal = 16.dp).padding(bottom = 14.dp).offset(y = (-26).dp)) {
                        ShimmerLotCard()
                    }
                }
            } else if (filtered.isEmpty()) {
                item(key = "empty") {
                    Box(Modifier.offset(y = (-26).dp)) {
                        EmptyState(
                            kind = EmptyArtKind.SEARCH,
                            title = "No lots match",
                            body = "Try a different area, or clear the search and filters to see every lot near ${SeedData.REF_LABEL}.",
                            actionLabel = "Clear search and filters",
                            onAction = {
                                query = ""
                                maxPriceRupees = null
                                evOnly = false
                                favouritesOnly = false
                            }
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { lot ->
                    Box(
                        Modifier
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 14.dp)
                            .offset(y = (-26).dp)
                            .animateItem()
                    ) {
                        LotCard(
                            lot = lot,
                            isFavourite = favourites.any { it.lotId == lot.id },
                            onToggleFavourite = {
                                viewModel.toggleFavourite(lot.id, favourites.any { it.lotId == lot.id })
                            }
                        ) { onLotClick(lot) }
                    }
                }
            }
        }

        // Floating glass search appears once the sheet scrolls under it,
        // blurring the content beneath (Haze).
        AnimatedVisibility(
            visible = showFloatingSearch,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                Modifier
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp)
                    .fillMaxWidth()
            ) {
                SearchBar(query = query, onQueryChange = { query = it }, hazeState = hazeState)
            }
        }
        // Keep the sheet's top corners reading over the hero in light mode too.
        if (!dark) Spacer(Modifier.height(0.dp))
    }
}

@Composable
private fun LotCard(
    lot: ParkingLotEntity,
    isFavourite: Boolean,
    onToggleFavourite: () -> Unit,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val distance = Geo.distanceKm(SeedData.REF_LAT, SeedData.REF_LNG, lot.latitude, lot.longitude)
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(0.dp),
        onClick = onClick
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(122.dp)) {
                LotArt(seed = lot.id, modifier = Modifier.fillMaxSize())
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.38f))
                            )
                        )
                )
                // Rating pill
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = ParkColors.Amber, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "${lot.rating}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
                // Favourite
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.40f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .semantics { role = Role.Button }
                        .clickable { onToggleFavourite() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isFavourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFavourite) "Remove from favourites" else "Save to favourites",
                        tint = if (isFavourite) Color(0xFFFB7185) else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (lot.open24Hours) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.AccessTime, contentDescription = null, tint = ParkColors.LimeBright, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "Open 24 hours",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            lot.name,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Place, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "${lot.area}, ${lot.city} · ${Geo.label(distance)} away",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            Pricing.formatInr(lot.pricePerHourPaise),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = scheme.primary
                        )
                        Text(
                            "per hour",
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
                }
            }
        }
    }
}

/** Glass search field (in-flow on the sheet, floating with Haze on scroll). */
@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    hazeState: dev.chrisbanes.haze.HazeState? = null
) {
    val scheme = MaterialTheme.colorScheme
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        hazeState = hazeState
    ) {
        Row(Modifier.height(52.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Search, contentDescription = null,
                tint = scheme.primary, modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        "Search area, lot or city",
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                    cursorBrush = SolidColor(scheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            AnimatedVisibility(visible = query.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .semantics { role = Role.Button }
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Close, contentDescription = "Clear search",
                        tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
