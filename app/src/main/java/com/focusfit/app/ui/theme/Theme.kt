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
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.focusfit.app.R

private val Green = Color(0xFF2F7D5B)
private val GreenLight = Color(0xFF5CC493)
private val Orange = Color(0xFFD9822B)
private val Blue = Color(0xFF3A6FB0)

private val LightColors = lightColorScheme(
    primary = Green,
    secondary = Orange,
    tertiary = Blue,
    primaryContainer = Color(0xFFD8EFE3),
    onPrimaryContainer = Color(0xFF0B3624),
)

private val DarkColors = darkColorScheme(
    primary = GreenLight,
    secondary = Color(0xFFF0A35A),
    tertiary = Color(0xFF7AA8E6),
    primaryContainer = Color(0xFF1F3A2D),
    onPrimaryContainer = Color(0xFFCDEEDC),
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
    MaterialTheme(colorScheme = colors, typography = FocusFitTypography, content = content)
}
