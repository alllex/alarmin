package me.alllex.alarmin.ui.theme

import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.dp
import me.alllex.alarmin.R

/*
 * "Soft paper": warm uncoated-paper tones, ink for the selection and one terracotta action.
 * Soft corners, no borders, no shadows. The palette is fixed and does not follow the wallpaper.
 * The window backgrounds in res/values/themes.xml and res/values-night/themes.xml repeat the paper
 * colors, so launch has no flash.
 */

private val LightPaper = lightColorScheme(
    background = Color(0xFFF2EDE3), // paper
    surface = Color(0xFFF2EDE3),
    onBackground = Color(0xFF2A2621), // ink
    onSurface = Color(0xFF2A2621),
    onSurfaceVariant = Color(0xFF9C9284), // muted
    surfaceContainer = Color(0xFFE9E2D4), // tile
    surfaceContainerHigh = Color(0xFFDDD4C2), // tile, one step darker
    inverseSurface = Color(0xFF2A2621), // selection fill
    inverseOnSurface = Color(0xFFF2EDE3),
    primary = Color(0xFFB5532B), // terracotta
    onPrimary = Color(0xFFFFF8EE),
)

private val DarkPaper = darkColorScheme(
    background = Color(0xFF1B1916),
    surface = Color(0xFF1B1916),
    onBackground = Color(0xFFECE5D7),
    onSurface = Color(0xFFECE5D7),
    onSurfaceVariant = Color(0xFF8A8275),
    surfaceContainer = Color(0xFF25221E),
    surfaceContainerHigh = Color(0xFF312D28),
    inverseSurface = Color(0xFFECE5D7),
    inverseOnSurface = Color(0xFF1B1916),
    primary = Color(0xFFD2733F),
    onPrimary = Color(0xFF1B1916),
)

/** The resting color of a tile. */
val ColorScheme.tile: Color get() = surfaceContainer

/** A tile held under the finger: one step darker than [tile]. */
val ColorScheme.tilePressed: Color get() = surfaceContainerHigh

/** The corner radius of every tile and button. */
val PaperShape = RoundedCornerShape(16.dp)

/** Google Fonts, fetched through Google Play services and cached by them. */
private val GoogleFontsProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.gms_fonts_certs
)

/**
 * Manrope from Google Fonts.
 * Until it is available, or on a device without Play services, the system sans-serif is shown instead.
 */
private val ManropeFamily: FontFamily = run {
    val manrope = GoogleFont("Manrope")
    FontFamily(
        listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)
            .map { Font(googleFont = manrope, fontProvider = GoogleFontsProvider, weight = it) }
    )
}

/**
 * Outfit Medium from Google Fonts, for the "alarmin" title only: its single-storey "a" matches the logo.
 * Like Manrope, it falls back to the system sans-serif until it is available.
 */
val TitleFontFamily: FontFamily =
    FontFamily(Font(googleFont = GoogleFont("Outfit"), fontProvider = GoogleFontsProvider, weight = FontWeight.Medium))

/** Manrope with tabular figures, so digits keep the same width as they change. */
private val PaperText = TextStyle(fontFamily = ManropeFamily, fontFeatureSettings = "tnum")

private val PaperTypography = Typography().run {
    Typography(
        displayLarge = displayLarge.merge(PaperText),
        displayMedium = displayMedium.merge(PaperText),
        displaySmall = displaySmall.merge(PaperText),
        headlineLarge = headlineLarge.merge(PaperText),
        headlineMedium = headlineMedium.merge(PaperText),
        headlineSmall = headlineSmall.merge(PaperText),
        titleLarge = titleLarge.merge(PaperText),
        titleMedium = titleMedium.merge(PaperText),
        titleSmall = titleSmall.merge(PaperText),
        bodyLarge = bodyLarge.merge(PaperText),
        bodyMedium = bodyMedium.merge(PaperText),
        bodySmall = bodySmall.merge(PaperText),
        labelLarge = labelLarge.merge(PaperText),
        labelMedium = labelMedium.merge(PaperText),
        labelSmall = labelSmall.merge(PaperText),
    )
}

/**
 * The 160 ms ease-out fade that every color change in the app uses.
 * When the system animator duration scale is 0 (Remove animations), the fade is skipped:
 * Compose animations are scaled by that setting.
 */
fun <T> paperFade(durationMillis: Int = 160): TweenSpec<T> = tween(durationMillis, easing = EaseOut)

/**
 * The Soft paper theme, light or dark following the system night mode.
 * Material ripples are off: pressed tiles darken instead.
 */
@Composable
fun AlarminTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkPaper else LightPaper,
        typography = PaperTypography,
        shapes = Shapes(medium = PaperShape, large = PaperShape),
    ) {
        CompositionLocalProvider(LocalRippleConfiguration provides null, content = content)
    }
}
