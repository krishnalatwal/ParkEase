package com.krishnalatwal.parkease.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font as GoogleFontFile
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishnalatwal.parkease.R

/**
 * ParkEase design system — premium mobility, dark-first.
 *
 * Deep green / near-black surfaces, vivid lime primary, emerald secondary,
 * glass cards over a soft aurora background. Light mode is the same identity
 * on soft mint paper (dark-first palette, not a plain inversion).
 *
 * Typography: Space Grotesk for display/headlines, Inter for body/labels,
 * delivered as downloadable Google Fonts (ui-text-google-fonts). Async font
 * loading falls back to the platform font until the download lands, and
 * permanently on devices without Play services — layout never breaks.
 * Certs: res/values/font_certs.xml; preload: res/font + manifest meta-data.
 */
object ParkColors {
    val Lime = Color(0xFFA3E635)
    val LimeBright = Color(0xFFBEF264)
    val Emerald = Color(0xFF34D399)
    val Teal = Color(0xFF2DD4BF)
    val DeepGreen = Color(0xFF0B3D20)
    val Ink = Color(0xFF060D09)
    val Amber = Color(0xFFFBBF24)
    val OnLime = Color(0xFF14260A)

    /** Signature CTA / hero gradient: lime into emerald. */
    val BrandGradient = Brush.linearGradient(listOf(LimeBright, Lime, Emerald))
    val HeroGradientDark = Brush.verticalGradient(
        listOf(Color(0xFF123B22), Color(0xFF0A2013), Ink)
    )
    val HeroGradientLight = Brush.verticalGradient(
        listOf(Color(0xFF1E5C33), Color(0xFF14452A), Color(0xFF0C2E1B))
    )
}

private val DarkColors = darkColorScheme(
    primary = ParkColors.Lime,
    onPrimary = ParkColors.OnLime,
    primaryContainer = Color(0xFF2A4A12),
    onPrimaryContainer = Color(0xFFD9F99D),
    secondary = ParkColors.Emerald,
    onSecondary = Color(0xFF052E1B),
    secondaryContainer = Color(0xFF0E3B2A),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = ParkColors.Amber,
    onTertiary = Color(0xFF3A2A00),
    tertiaryContainer = Color(0xFF4A3603),
    onTertiaryContainer = Color(0xFFFDE68A),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5B1414),
    onErrorContainer = Color(0xFFFECACA),
    background = ParkColors.Ink,
    onBackground = Color(0xFFEAF6EC),
    surface = Color(0xFF0C1710),
    onSurface = Color(0xFFEAF6EC),
    surfaceVariant = Color(0xFF16241A),
    onSurfaceVariant = Color(0xFFA9BEAB),
    surfaceContainerLowest = Color(0xFF040905),
    surfaceContainerLow = Color(0xFF0A140D),
    surfaceContainer = Color(0xFF101E15),
    surfaceContainerHigh = Color(0xFF16281B),
    surfaceContainerHighest = Color(0xFF1C3322),
    outline = Color(0xFF3D5A45),
    outlineVariant = Color(0xFF22382A),
    inverseSurface = Color(0xFFEAF6EC),
    inverseOnSurface = Color(0xFF122016),
    inversePrimary = Color(0xFF2F7D1F),
    scrim = Color(0xFF000000)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF2F7D1F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9F2C2),
    onPrimaryContainer = Color(0xFF173D08),
    secondary = Color(0xFF0E7A5F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC8F2DF),
    onSecondaryContainer = Color(0xFF06382A),
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFDE9C8),
    onTertiaryContainer = Color(0xFF4A2E00),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFF1F6EC),
    onBackground = Color(0xFF122016),
    surface = Color(0xFFFBFEF8),
    onSurface = Color(0xFF122016),
    surfaceVariant = Color(0xFFE1EDD9),
    onSurfaceVariant = Color(0xFF43543F),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF4F9EF),
    surfaceContainer = Color(0xFFEDF4E6),
    surfaceContainerHigh = Color(0xFFE5EFE0),
    surfaceContainerHighest = Color(0xFFDCE9D4),
    outline = Color(0xFF8AA382),
    outlineVariant = Color(0xFFC4D6BC),
    inverseSurface = Color(0xFF122016),
    inverseOnSurface = Color(0xFFEAF6EC),
    inversePrimary = ParkColors.Lime,
    scrim = Color(0xFF000000)
)

private val GoogleFontsProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

private fun googleFamily(name: String, weights: List<FontWeight>): FontFamily =
    FontFamily(
        weights.map { weight ->
            GoogleFontFile(
                googleFont = GoogleFont(name),
                fontProvider = GoogleFontsProvider,
                weight = weight
            )
        }
    )

/** Space Grotesk — display / headline / title. */
val DisplayFamily: FontFamily =
    googleFamily("Space Grotesk", listOf(FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold))

/** Inter — body / label. */
val BodyFamily: FontFamily = googleFamily(
    "Inter",
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)
)

private fun displayStyle(weight: FontWeight, size: Int, line: Int, spacing: Double = 0.0) =
    TextStyle(
        fontFamily = DisplayFamily, fontWeight = weight,
        fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp
    )

private fun bodyStyle(weight: FontWeight, size: Int, line: Int, spacing: Double = 0.0) =
    TextStyle(
        fontFamily = BodyFamily, fontWeight = weight,
        fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp
    )

private val ParkTypography = Typography(
    displayLarge = displayStyle(FontWeight.Bold, 52, 56, -1.0),
    displayMedium = displayStyle(FontWeight.Bold, 42, 46, -0.8),
    displaySmall = displayStyle(FontWeight.Bold, 34, 38, -0.5),
    headlineLarge = displayStyle(FontWeight.Bold, 30, 34, -0.4),
    headlineMedium = displayStyle(FontWeight.Bold, 26, 30, -0.3),
    headlineSmall = displayStyle(FontWeight.SemiBold, 22, 26),
    titleLarge = displayStyle(FontWeight.SemiBold, 20, 24),
    titleMedium = displayStyle(FontWeight.SemiBold, 16, 20),
    titleSmall = displayStyle(FontWeight.SemiBold, 14, 18),
    bodyLarge = bodyStyle(FontWeight.Normal, 16, 23),
    bodyMedium = bodyStyle(FontWeight.Normal, 14, 20),
    bodySmall = bodyStyle(FontWeight.Normal, 12, 17),
    labelLarge = bodyStyle(FontWeight.SemiBold, 14, 18),
    labelMedium = bodyStyle(FontWeight.SemiBold, 12, 16),
    labelSmall = bodyStyle(FontWeight.SemiBold, 11, 14, 0.4)
)

private val ParkShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

/** True when the active scheme is the dark one (for art/glass alphas). */
@Composable
fun isDarkScheme(): Boolean =
    MaterialTheme.colorScheme.background.luminance() < 0.5f

private fun Color.luminance(): Float =
    0.2126f * red + 0.7152f * green + 0.0722f * blue

@Composable
fun ParkEaseTheme(content: @Composable () -> Unit) {
    // Dark-first: system setting is respected, but both schemes carry the
    // same deep-green/lime identity (light = soft mint paper variant).
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = ParkTypography,
        shapes = ParkShapes,
        content = content
    )
}
