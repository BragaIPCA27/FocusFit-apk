package com.focusfit.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Typography
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.focusfit.app.R

// Full Material 3 palette generated from FocusFit green (#2F7D5B, "tonal spot", 2021 spec), so every
// surface, card and container is tinted to match instead of falling back to the default purple-grey.
private val LightColors = lightColorScheme(
    primary = Color(0xFF236A4C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFAAF2CB),
    onPrimaryContainer = Color(0xFF005236),
    inversePrimary = Color(0xFF8FD5B0),
    secondary = Color(0xFF4D6356),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD0E8D8),
    onSecondaryContainer = Color(0xFF364B3F),
    tertiary = Color(0xFF3D6473),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC0E9FA),
    onTertiaryContainer = Color(0xFF234C5A),
    // High contrast: white cards on a light grey background.
    background = Color(0xFFF1F3F0),
    onBackground = Color(0xFF171D19),
    surface = Color(0xFFF1F3F0),
    onSurface = Color(0xFF171D19),
    surfaceVariant = Color(0xFFDCE5DD),
    onSurfaceVariant = Color(0xFF404943),
    surfaceTint = Color(0xFF236A4C),
    inverseSurface = Color(0xFF141816),
    inverseOnSurface = Color(0xFFEDF2EC),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    outline = Color(0xFF707973),
    outlineVariant = Color(0xFFC0C9C1),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF1F3F0),
    surfaceDim = Color(0xFFD6DBD5),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEAEDE9),
    surfaceContainerHighest = Color(0xFFE2E6E1),
    surfaceContainerLow = Color(0xFFF8FAF7),
    surfaceContainerLowest = Color(0xFFFFFFFF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FD5B0),
    onPrimary = Color(0xFF003824),
    primaryContainer = Color(0xFF005236),
    onPrimaryContainer = Color(0xFFAAF2CB),
    inversePrimary = Color(0xFF236A4C),
    secondary = Color(0xFFB4CCBC),
    onSecondary = Color(0xFF20352A),
    secondaryContainer = Color(0xFF364B3F),
    onSecondaryContainer = Color(0xFFD0E8D8),
    tertiary = Color(0xFFA5CDDE),
    onTertiary = Color(0xFF063543),
    tertiaryContainer = Color(0xFF234C5A),
    onTertiaryContainer = Color(0xFFC0E9FA),
    background = Color(0xFF0A0C0B),
    onBackground = Color(0xFFDEE4DE),
    surface = Color(0xFF0A0C0B),
    onSurface = Color(0xFFDEE4DE),
    surfaceVariant = Color(0xFF404943),
    onSurfaceVariant = Color(0xFFC0C9C1),
    surfaceTint = Color(0xFF8FD5B0),
    inverseSurface = Color(0xFFDEE4DE),
    inverseOnSurface = Color(0xFF2C322E),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF8A938C),
    outlineVariant = Color(0xFF404943),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF353B36),
    surfaceDim = Color(0xFF0A0C0B),
    surfaceContainer = Color(0xFF181C1A),
    surfaceContainerHigh = Color(0xFF202522),
    surfaceContainerHighest = Color(0xFF282D2A),
    surfaceContainerLow = Color(0xFF121513),
    surfaceContainerLowest = Color(0xFF050706),
)

/** Rounder corners everywhere (cards use medium, dialogs extraLarge). */
private val FocusFitShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@OptIn(ExperimentalTextApi::class)
/** Outfit (SIL Open Font License, see docs/licenses): headings and big numbers. Body text stays Roboto. */
val Outfit = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { w ->
        Font(R.font.outfit, w, variationSettings = FontVariation.Settings(FontVariation.weight(w.weight)))
    },
)

private val FocusFitTypography = Typography().run {
    fun TextStyle.outfit(weight: FontWeight) = copy(fontFamily = Outfit, fontWeight = weight)
    copy(
        displayLarge = displayLarge.outfit(FontWeight.SemiBold),
        displayMedium = displayMedium.outfit(FontWeight.SemiBold),
        displaySmall = displaySmall.outfit(FontWeight.SemiBold),
        headlineLarge = headlineLarge.outfit(FontWeight.SemiBold),
        headlineMedium = headlineMedium.outfit(FontWeight.SemiBold),
        headlineSmall = headlineSmall.outfit(FontWeight.SemiBold),
        titleLarge = titleLarge.outfit(FontWeight.SemiBold),
        titleMedium = titleMedium.outfit(FontWeight.SemiBold),
    )
}

@Composable
fun FocusFitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val ctx = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colors, typography = FocusFitTypography, shapes = FocusFitShapes, content = content)
}
