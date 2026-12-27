package com.krishnalatwal.parkease.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Accessible
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsSubway
import androidx.compose.material.icons.filled.ElectricCar
import androidx.compose.material.icons.filled.EvStation
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Garage
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.krishnalatwal.parkease.data.SlotEntity
import com.krishnalatwal.parkease.domain.BookingStatus
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlin.math.max
import kotlin.random.Random

/* ------------------------------------------------------------------ */
/* Background + glass                                                  */
/* ------------------------------------------------------------------ */

/**
 * App background: deep gradient with soft aurora glows and a faint dot grid.
 * Every screen sits on this so glass cards have something to refract.
 */
@Composable
fun ParkBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val dark = isDarkScheme()
    Box(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        scheme.background,
                        if (dark) Color(0xFF0A1810) else Color(0xFFE7F1DE),
                        scheme.background
                    )
                )
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val glowAlpha = if (dark) 0.16f else 0.10f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(ParkColors.Lime.copy(alpha = glowAlpha), Color.Transparent)
                ),
                radius = size.minDimension * 0.85f,
                center = Offset(size.width * 0.92f, size.height * 0.02f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(ParkColors.Teal.copy(alpha = glowAlpha * 0.8f), Color.Transparent)
                ),
                radius = size.minDimension * 0.7f,
                center = Offset(size.width * -0.05f, size.height * 0.55f)
            )
            val dot = scheme.onBackground.copy(alpha = if (dark) 0.05f else 0.06f)
            val step = 34.dp.toPx()
            var x = step / 2
            while (x < size.width) {
                var y = step / 2
                while (y < size.height) {
                    drawCircle(dot, radius = 1.4f, center = Offset(x, y))
                    y += step
                }
                x += step
            }
        }
        content()
    }
}

/** Haze state holder (kept here so screens never import Haze directly). */
@Composable
fun rememberParkHazeState(): HazeState = remember { HazeState() }

/** Mark scrolling content as the blur source for glass overlays above it. */
fun Modifier.parkHazeSource(state: HazeState): Modifier = this.hazeSource(state)

/**
 * Glassmorphism card: translucent surface, hairline border, top highlight.
 * Pass [hazeState] when the card floats over scrolling content for real blur
 * (Haze 1.2.1 hazeEffect); without it the translucent fill still reads glass.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    hazeState: HazeState? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val dark = isDarkScheme()
    val shape = RoundedCornerShape(cornerRadius)
    var boxModifier = modifier.clip(shape)
    if (hazeState != null) {
        boxModifier = boxModifier.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = scheme.surface,
                tints = listOf(HazeTint(scheme.surface.copy(alpha = if (dark) 0.45f else 0.55f))),
                blurRadius = 24.dp,
                noiseFactor = 0.04f
            )
        )
    }
    boxModifier = boxModifier
        .background(
            Brush.verticalGradient(
                listOf(
                    scheme.surface.copy(alpha = if (dark) 0.78f else 0.88f),
                    scheme.surfaceContainer.copy(alpha = if (dark) 0.62f else 0.78f)
                )
            )
        )
        .border(1.dp, scheme.outlineVariant.copy(alpha = 0.9f), shape)
    if (onClick != null) {
        boxModifier = boxModifier
            .semantics { role = Role.Button }
            .clickable { onClick() }
    }
    Box(boxModifier) {
        // Top edge highlight, the detail that sells the glass.
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = if (dark) 0.14f else 0.7f))
        )
        Box(Modifier.padding(contentPadding)) { content() }
    }
}

/* ------------------------------------------------------------------ */
/* Buttons, chips, fields                                              */
/* ------------------------------------------------------------------ */

/** Signature lime-to-emerald gradient CTA with spring press feedback. */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "ctaScale"
    )
    Box(
        modifier = modifier
            .height(56.dp)
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (enabled) ParkColors.BrandGradient
                else Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            )
            .semantics { role = Role.Button }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled && !loading
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = ParkColors.OnLime,
                strokeWidth = 2.5.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = ParkColors.OnLime, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) ParkColors.OnLime
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Quiet glass secondary button. */
@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    danger: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val content = if (danger) scheme.error else scheme.onSurface
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(scheme.surface.copy(alpha = 0.55f))
            .border(1.dp, if (danger) scheme.error.copy(alpha = 0.5f) else scheme.outlineVariant, RoundedCornerShape(18.dp))
            .semantics { role = Role.Button }
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 18.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) content else scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Filter / selector pill. 48dp tall for a proper touch target. */
@Composable
fun ParkChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        if (selected) ParkColors.Lime else scheme.surface.copy(alpha = 0.6f),
        label = "chipBg"
    )
    val fg by animateColorAsState(
        if (selected) ParkColors.OnLime else scheme.onSurfaceVariant,
        label = "chipFg"
    )
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(
                1.dp,
                if (selected) ParkColors.Lime else scheme.outlineVariant,
                RoundedCornerShape(16.dp)
            )
            .semantics { role = Role.Button }
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(7.dp))
            }
            Text(label, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
        }
    }
}

/** Premium text field: glass fill, 16dp radius, icon slot, error support. */
@Composable
fun ParkTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    supportingText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        leadingIcon = leadingIcon?.let {
            { Icon(it, contentDescription = null, tint = scheme.onSurfaceVariant) }
        },
        trailingIcon = trailingIcon,
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        singleLine = singleLine,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = scheme.primary,
            unfocusedBorderColor = scheme.outlineVariant,
            focusedContainerColor = scheme.surface.copy(alpha = 0.65f),
            unfocusedContainerColor = scheme.surface.copy(alpha = 0.5f),
            errorContainerColor = scheme.surface.copy(alpha = 0.5f),
            cursorColor = scheme.primary,
            focusedLabelColor = scheme.primary
        ),
        modifier = modifier.fillMaxWidth()
    )
}

/** Circular glass icon button (48dp). */
@Composable
fun IconCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    container: Color? = null
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(container ?: scheme.surface.copy(alpha = 0.72f))
            .border(1.dp, scheme.outlineVariant, CircleShape)
            .semantics { role = Role.Button }
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint ?: scheme.onSurface, modifier = Modifier.size(22.dp))
    }
}

/** Screen header with optional back button and trailing actions. */
@Composable
fun ParkTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    horizontalPadding: Dp = 16.dp,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = horizontalPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconCircleButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        actions()
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onAction() }
                    .padding(horizontal = 10.dp, vertical = 12.dp)
            ) {
                Text(
                    actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

/** Small glass stat pill: icon + value + label. */
@Composable
fun StatPill(icon: ImageVector, value: String, label: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surface.copy(alpha = 0.6f))
            .border(1.dp, scheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(9.dp))
        Column {
            Text(value, style = MaterialTheme.typography.titleSmall)
            Text(label, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
fun SummaryRow(label: String, value: String, bold: Boolean = false, valueColor: Color? = null) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End
        )
    }
}

/** Booking status pill with a live dot. */
@Composable
fun StatusPill(status: BookingStatus) {
    val scheme = MaterialTheme.colorScheme
    val (label, color) = when (status) {
        BookingStatus.ACTIVE -> "Active now" to ParkColors.Lime
        BookingStatus.BOOKED -> "Booked" to ParkColors.Emerald
        BookingStatus.HELD -> "Held" to ParkColors.Amber
        BookingStatus.COMPLETED -> "Completed" to scheme.onSurfaceVariant
        BookingStatus.CANCELLED -> "Cancelled" to scheme.error
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(7.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

/** Booking-flow step indicator (1 Lot, 2 Confirm, 3 Pay, 4 Ticket). */
@Composable
fun StepIndicator(current: Int, labels: List<String>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        labels.forEachIndexed { index, label ->
            val done = index < current
            val active = index == current
            val scheme = MaterialTheme.colorScheme
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                done || active -> ParkColors.BrandGradient
                                else -> Brush.linearGradient(
                                    listOf(scheme.surfaceVariant, scheme.surfaceVariant)
                                )
                            }
                        )
                        .border(
                            1.dp,
                            if (done || active) ParkColors.Lime else scheme.outlineVariant,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (done) {
                        Icon(
                            Icons.Filled.CheckCircle, contentDescription = null,
                            tint = ParkColors.OnLime, modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            "${index + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (active) ParkColors.OnLime else scheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) scheme.primary else scheme.onSurfaceVariant
                )
            }
            if (index < labels.lastIndex) {
                Box(
                    Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                        .padding(bottom = 20.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (done) ParkColors.Lime
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                )
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Icons for domain concepts                                           */
/* ------------------------------------------------------------------ */

fun amenityIcon(amenity: String): ImageVector = when {
    amenity.contains("EV", ignoreCase = true) -> Icons.Filled.EvStation
    amenity.contains("CCTV", ignoreCase = true) -> Icons.Filled.Videocam
    amenity.contains("Covered", ignoreCase = true) -> Icons.Filled.Garage
    amenity.contains("Valet", ignoreCase = true) -> Icons.Filled.VpnKey
    amenity.contains("Metro", ignoreCase = true) -> Icons.Filled.DirectionsSubway
    amenity.contains("Shuttle", ignoreCase = true) -> Icons.Filled.DirectionsBus
    else -> Icons.Filled.CheckCircle
}

fun vehicleIcon(type: String): ImageVector = when (type) {
    "Bike" -> Icons.Filled.TwoWheeler
    "EV" -> Icons.Filled.ElectricCar
    else -> Icons.Filled.DirectionsCar
}

@Composable
fun AmenityPill(amenity: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(scheme.surfaceVariant.copy(alpha = 0.7f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(amenityIcon(amenity), contentDescription = null, tint = scheme.primary, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(amenity, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
    }
}

/* ------------------------------------------------------------------ */
/* Canvas art: lot scenes, occupancy, empty states, shimmer            */
/* ------------------------------------------------------------------ */

/**
 * Deterministic Canvas artwork per lot (seeded by lot id): dusk skyline,
 * lit windows, road with parking bays. No network imagery needed, so no
 * image-loading library either — every lot still gets its own identity.
 */
@Composable
fun LotArt(seed: Long, modifier: Modifier = Modifier) {
    val palettes = listOf(
        listOf(Color(0xFF0E3B2A), Color(0xFF14532D), Color(0xFF1E6B45)),
        listOf(Color(0xFF0B2E3D), Color(0xFF0E4A5C), Color(0xFF12707A)),
        listOf(Color(0xFF2A2A12), Color(0xFF4A3D10), Color(0xFF6B5416)),
        listOf(Color(0xFF1B2A4A), Color(0xFF243B6B), Color(0xFF2E4F8A))
    )
    val palette = palettes[(seed % palettes.size).toInt().let { if (it < 0) -it else it }]
    Canvas(modifier) {
        val random = Random(seed * 7919)
        drawRect(Brush.verticalGradient(palette))
        // Moon / sun disc with halo
        val discCenter = Offset(size.width * (0.68f + random.nextFloat() * 0.2f), size.height * 0.30f)
        drawCircle(ParkColors.LimeBright.copy(alpha = 0.18f), size.minDimension * 0.34f, discCenter)
        drawCircle(Color(0xFFF7FEE7).copy(alpha = 0.92f), size.minDimension * 0.13f, discCenter)
        // Skyline
        val horizon = size.height * 0.72f
        var x = -10f
        while (x < size.width) {
            val w = size.width * (0.08f + random.nextFloat() * 0.10f)
            val h = size.height * (0.28f + random.nextFloat() * 0.38f)
            drawRect(
                color = Color(0xFF07130C).copy(alpha = 0.82f),
                topLeft = Offset(x, horizon - h),
                size = Size(w, h)
            )
            val cols = max(1, (w / 16f).toInt())
            val rows = max(1, (h / 18f).toInt())
            for (c in 0 until cols) for (r in 0 until rows) {
                if (random.nextFloat() < 0.42f) {
                    drawRect(
                        color = ParkColors.Amber.copy(alpha = 0.85f),
                        topLeft = Offset(x + 5f + c * 16f, horizon - h + 7f + r * 18f),
                        size = Size(5f, 7f)
                    )
                }
            }
            x += w + size.width * 0.015f
        }
        // Road with parking bays
        drawRect(Color(0xFF0A120D), Offset(0f, horizon), Size(size.width, size.height - horizon))
        val bayW = size.width / 7f
        for (i in 0..7) {
            drawLine(
                ParkColors.Lime.copy(alpha = 0.75f),
                Offset(i * bayW, horizon + 6f),
                Offset(i * bayW - bayW * 0.22f, size.height - 4f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }
        drawLine(
            Color.White.copy(alpha = 0.5f),
            Offset(0f, horizon + 3f), Offset(size.width, horizon + 3f),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f))
        )
    }
}

/** Hand-drawn typical-occupancy bars (deterministic per lot, labelled typical). */
@Composable
fun OccupancyChart(seed: Long, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val values = remember(seed) {
        val random = Random(seed * 104729)
        List(12) { index ->
            val peak = when (index) {
                in 3..5 -> 0.78f
                in 8..10 -> 0.88f
                else -> 0.45f
            }
            (peak + random.nextFloat() * 0.22f - 0.08f).coerceIn(0.15f, 0.98f)
        }
    }
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(96.dp)) {
            val gap = 8.dp.toPx()
            val barW = (size.width - gap * (values.size - 1)) / values.size
            values.forEachIndexed { index, value ->
                val barH = size.height * value
                val left = index * (barW + gap)
                drawRoundRect(
                    color = scheme.surfaceVariant,
                    topLeft = Offset(left, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(barW / 2, barW / 2)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(ParkColors.LimeBright, ParkColors.Emerald)),
                    topLeft = Offset(left, size.height - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2, barW / 2)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("6 AM", "9 AM", "12 PM", "3 PM", "6 PM", "9 PM").forEach {
                Text(it, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            }
        }
    }
}

enum class EmptyArtKind { PARKING, TICKET, BELL, SEARCH, VEHICLE, HEART }

/** Rich Canvas empty state: glass disc, orbit rings, parking bays, icon. */
@Composable
fun EmptyState(
    kind: EmptyArtKind,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val icon = when (kind) {
        EmptyArtKind.PARKING -> Icons.Filled.LocalParking
        EmptyArtKind.TICKET -> Icons.Filled.ConfirmationNumber
        EmptyArtKind.BELL -> Icons.Filled.NotificationsNone
        EmptyArtKind.SEARCH -> Icons.Filled.Search
        EmptyArtKind.VEHICLE -> Icons.Filled.DirectionsCar
        EmptyArtKind.HEART -> Icons.Filled.Favorite
    }
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(168.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2, size.height / 2 - 8.dp.toPx())
                drawCircle(
                    Brush.radialGradient(
                        listOf(ParkColors.Lime.copy(alpha = 0.20f), Color.Transparent)
                    ),
                    radius = size.minDimension / 2, center = center
                )
                drawCircle(
                    scheme.primary.copy(alpha = 0.35f),
                    radius = size.minDimension * 0.34f, center = center,
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                    )
                )
                drawCircle(
                    scheme.surface.copy(alpha = 0.85f),
                    radius = size.minDimension * 0.27f, center = center
                )
                drawCircle(
                    scheme.outlineVariant,
                    radius = size.minDimension * 0.27f, center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                // Parking bays along the bottom
                val groundY = size.height - 16.dp.toPx()
                val bayW = size.width / 5f
                for (i in 0..5) {
                    drawLine(
                        scheme.primary.copy(alpha = 0.55f),
                        Offset(i * bayW, groundY),
                        Offset(i * bayW - bayW * 0.25f, size.height - 2.dp.toPx()),
                        strokeWidth = 2.5f, cap = StrokeCap.Round
                    )
                }
                drawLine(
                    scheme.outlineVariant,
                    Offset(0f, groundY), Offset(size.width, groundY),
                    strokeWidth = 1.5f
                )
                // Orbit dots
                listOf(0.16f to 0.24f, 0.86f to 0.30f, 0.78f to 0.12f).forEach { (fx, fy) ->
                    drawCircle(
                        ParkColors.Lime.copy(alpha = 0.8f), radius = 3.5f,
                        center = Offset(size.width * fx, size.height * fy)
                    )
                }
            }
            Icon(
                icon, contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(46.dp).padding(bottom = 0.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            GradientButton(actionLabel, onAction, Modifier.fillMaxWidth(0.82f))
        }
    }
}

/** Shimmer placeholder block. */
@Composable
fun ShimmerBox(modifier: Modifier = Modifier, cornerRadius: Dp = 16.dp) {
    val scheme = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1300, easing = LinearEasing), RepeatMode.Restart
        ),
        label = "shimmerProgress"
    )
    Box(
        modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(scheme.surfaceVariant.copy(alpha = 0.55f))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val band = size.width * 0.55f
            val startX = -band + progress * (size.width + band * 2)
            drawRect(
                brush = Brush.linearGradient(
                    listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.13f),
                        Color.Transparent
                    ),
                    start = Offset(startX, 0f),
                    end = Offset(startX + band, size.height)
                )
            )
        }
    }
}

@Composable
fun ShimmerLotCard() {
    GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        Column {
            ShimmerBox(Modifier.fillMaxWidth().height(118.dp), cornerRadius = 0.dp)
            Column(Modifier.padding(18.dp)) {
                ShimmerBox(Modifier.fillMaxWidth(0.62f).height(20.dp))
                Spacer(Modifier.height(10.dp))
                ShimmerBox(Modifier.fillMaxWidth(0.42f).height(14.dp))
                Spacer(Modifier.height(16.dp))
                Row {
                    ShimmerBox(Modifier.width(86.dp).height(30.dp))
                    Spacer(Modifier.width(10.dp))
                    ShimmerBox(Modifier.width(86.dp).height(30.dp))
                }
            }
        }
    }
}

/** Dashed perforation divider (ticket stub line). */
@Composable
fun DashedDivider(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    Canvas(modifier.fillMaxWidth().height(2.dp)) {
        drawLine(
            color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 9f))
        )
    }
}

/* ------------------------------------------------------------------ */
/* Slot grid + countdown ring                                          */
/* ------------------------------------------------------------------ */

/**
 * Custom parking-slot visualisation: rows of bays with an aisle label,
 * EV / accessible markers, blocked bays showing a car, spring selection.
 */
@Composable
fun SlotGrid(
    slots: List<SlotEntity>,
    blockedSlotIds: Set<Long>,
    selectedSlotId: Long?,
    onSelect: (SlotEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        slots.chunked(6).forEach { rowSlots ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .width(26.dp)
                        .height(68.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(scheme.surfaceVariant.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        rowSlots.first().label.take(1),
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                rowSlots.forEach { slot ->
                    val blocked = slot.id in blockedSlotIds
                    val selected = slot.id == selectedSlotId
                    val bg by animateColorAsState(
                        when {
                            selected -> ParkColors.Lime
                            blocked -> scheme.surfaceVariant.copy(alpha = 0.55f)
                            else -> scheme.primaryContainer.copy(alpha = 0.55f)
                        },
                        label = "slotBg"
                    )
                    val fg = when {
                        selected -> ParkColors.OnLime
                        blocked -> scheme.onSurfaceVariant.copy(alpha = 0.65f)
                        else -> scheme.onPrimaryContainer
                    }
                    val scale by animateFloatAsState(
                        if (selected) 1.06f else 1f,
                        animationSpec = spring(dampingRatio = 0.5f, stiffness = 380f),
                        label = "slotScale"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .scale(scale)
                            .clip(RoundedCornerShape(14.dp))
                            .background(bg)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = when {
                                    selected -> ParkColors.LimeBright
                                    blocked -> scheme.outlineVariant.copy(alpha = 0.6f)
                                    else -> scheme.primary.copy(alpha = 0.45f)
                                },
                                shape = RoundedCornerShape(14.dp)
                            )
                            .semantics {
                                role = Role.Button
                                contentDescription =
                                    "Slot ${slot.label}, ${slot.type}" +
                                        when {
                                            blocked -> ", booked for this time"
                                            selected -> ", selected"
                                            else -> ", free"
                                        }
                            }
                            .clickable(enabled = !blocked) { onSelect(slot) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                slot.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = fg
                            )
                            Spacer(Modifier.height(2.dp))
                            Icon(
                                when {
                                    blocked -> Icons.Filled.DirectionsCar
                                    slot.type == "EV" -> Icons.Filled.Bolt
                                    slot.type == "Accessible" -> Icons.Filled.Accessible
                                    else -> Icons.Filled.LocalParking
                                },
                                contentDescription = null,
                                tint = fg.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LegendDot(scheme.primaryContainer, "Free")
            LegendDot(ParkColors.Lime, "Selected")
            LegendDot(scheme.surfaceVariant, "Booked")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp))
        )
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Gradient countdown ring for active bookings / payment hold. */
@Composable
fun CountdownRing(
    progress: Float,
    centerText: String,
    subText: String,
    modifier: Modifier = Modifier,
    size: Dp = 132.dp
) {
    val scheme = MaterialTheme.colorScheme
    val animated by animateFloatAsState(
        progress.coerceIn(0f, 1f),
        animationSpec = tween(700),
        label = "ringProgress"
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 11.dp.toPx()
            val inset = stroke / 2 + 2.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            drawArc(
                color = scheme.surfaceVariant,
                startAngle = -90f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(inset, inset), size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = ParkColors.BrandGradient,
                startAngle = -90f, sweepAngle = 360f * animated, useCenter = false,
                topLeft = Offset(inset, inset), size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Text(
                centerText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Text(
                subText,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/* Lottie (hand-authored assets, no network)                           */
/* ------------------------------------------------------------------ */

/** Pulsing location pin, loops forever. Asset: assets/lottie/parking_pin.json */
@Composable
fun LottiePin(modifier: Modifier = Modifier) {
    val composition by rememberLottieComposition(LottieCompositionSpec.Asset("lottie/parking_pin.json"))
    val progress by animateLottieCompositionAsState(
        composition, iterations = LottieConstants.IterateForever
    )
    LottieAnimation(composition, progress = { progress }, modifier = modifier)
}

/** Success check, plays once and holds. Asset: assets/lottie/success_check.json */
@Composable
fun LottieSuccess(modifier: Modifier = Modifier) {
    val composition by rememberLottieComposition(LottieCompositionSpec.Asset("lottie/success_check.json"))
    val progress by animateLottieCompositionAsState(composition, iterations = 1)
    LottieAnimation(composition, progress = { progress }, modifier = modifier)
}
