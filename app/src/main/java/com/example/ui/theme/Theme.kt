package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = ChronoAmberPrimaryDark,
    onPrimary = ChronoOnAmberPrimaryDark,
    primaryContainer = ChronoAmberContainerDark,
    onPrimaryContainer = ChronoOnAmberContainerDark,
    secondary = ChronoSlateSecondaryDark,
    onSecondary = ChronoOnSlateSecondaryDark,
    secondaryContainer = ChronoSlateContainerDark,
    onSecondaryContainer = ChronoOnSlateContainerDark,
    tertiary = ChronoTealTertiaryDark,
    onTertiary = ChronoOnTealTertiaryDark,
    tertiaryContainer = ChronoTealContainerDark,
    onTertiaryContainer = ChronoOnTealContainerDark,
    background = ChronoDarkBackground,
    onBackground = ChronoDarkOnBackground,
    surface = ChronoDarkSurface,
    onSurface = ChronoDarkOnSurface,
    surfaceVariant = ChronoDarkSurfaceVariant,
    onSurfaceVariant = ChronoDarkOnSurfaceVariant,
    outline = ChronoDarkOutline,
    error = ChronoErrorDark,
    onError = ChronoOnErrorDark,
    errorContainer = ChronoErrorContainerDark,
    onErrorContainer = ChronoOnErrorContainerDark,
)

private val LightColorScheme = lightColorScheme(
    primary = ChronoAmberPrimary,
    onPrimary = ChronoOnAmberPrimary,
    primaryContainer = ChronoAmberContainer,
    onPrimaryContainer = ChronoOnAmberContainer,
    secondary = ChronoSlateSecondary,
    onSecondary = ChronoOnSlateSecondary,
    secondaryContainer = ChronoSlateContainer,
    onSecondaryContainer = ChronoOnSlateContainer,
    tertiary = ChronoTealTertiary,
    onTertiary = ChronoOnTealTertiary,
    tertiaryContainer = ChronoTealContainer,
    onTertiaryContainer = ChronoOnTealContainer,
    background = ChronoLightBackground,
    onBackground = ChronoLightOnBackground,
    surface = ChronoLightSurface,
    onSurface = ChronoLightOnSurface,
    surfaceVariant = ChronoLightSurfaceVariant,
    onSurfaceVariant = ChronoLightOnSurfaceVariant,
    outline = ChronoLightOutline,
    error = ChronoErrorLight,
    onError = ChronoOnErrorLight,
    errorContainer = ChronoErrorContainerLight,
    onErrorContainer = ChronoOnErrorContainerLight,
)

val ChronoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

@Composable
fun ChronoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ChronoTypography,
        shapes = ChronoShapes,
        content = content,
    )
}
