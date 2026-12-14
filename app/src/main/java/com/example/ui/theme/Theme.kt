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

private val AzmatLightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = OnTerracottaPrimary,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = CardamomSecondary,
    onSecondary = OnCardamomSecondary,
    secondaryContainer = CardamomContainer,
    onSecondaryContainer = OnCardamomContainer,
    tertiary = BrassGoldTertiary,
    onTertiary = OnBrassGoldTertiary,
    tertiaryContainer = BrassGoldContainer,
    onTertiaryContainer = OnBrassGoldContainer,
    background = IvoryBackground,
    onBackground = EspressoOnBackground,
    surface = WarmWhiteSurface,
    onSurface = EspressoOnSurface,
    surfaceVariant = SandSurfaceVariant,
    onSurfaceVariant = WarmBrownOnSurfaceVariant,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = CrimsonError,
    onError = OnCrimsonError,
    errorContainer = CrimsonErrorContainer,
    onErrorContainer = OnCrimsonErrorContainer
)

private val AzmatDarkColorScheme = darkColorScheme(
    primary = DarkAmberPrimary,
    onPrimary = DarkOnAmberPrimary,
    primaryContainer = DarkAmberContainer,
    onPrimaryContainer = DarkOnAmberContainer,
    secondary = DarkEmeraldSecondary,
    onSecondary = DarkOnEmeraldSecondary,
    secondaryContainer = DarkEmeraldContainer,
    onSecondaryContainer = DarkOnEmeraldContainer,
    tertiary = DarkGoldTertiary,
    onTertiary = DarkOnGoldTertiary,
    tertiaryContainer = DarkGoldContainer,
    onTertiaryContainer = DarkOnGoldContainer,
    background = EspressoBackground,
    onBackground = CreamOnBackground,
    surface = EspressoSurface,
    onSurface = CreamOnSurface,
    surfaceVariant = DarkUmberSurfaceVariant,
    onSurfaceVariant = WarmSandOnSurfaceVariant,
    outline = DarkWarmOutline,
    outlineVariant = DarkWarmOutlineVariant,
    error = CrimsonError,
    onError = OnCrimsonError,
    errorContainer = CrimsonErrorContainer,
    onErrorContainer = OnCrimsonErrorContainer
)

val AzmatShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AzmatBandiStoreTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> AzmatDarkColorScheme
        else -> AzmatLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AzmatTypography,
        shapes = AzmatShapes,
        content = content
    )
}
