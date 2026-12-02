package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class QuickResolveExtendedColors(
    val primaryDeep: Color = CobaltPrimaryDeep,
    val primarySubtle: Color = CobaltPrimarySubtle,
    val primaryFixed: Color = CobaltPrimaryFixed,
    val primaryBorder: Color = CobaltPrimaryBorder,
    val secondaryFixed: Color = EmeraldSecondaryFixed,
    val statusResolvedBg: Color = StatusResolvedBg,
    val statusResolvedText: Color = StatusResolvedText,
    val surfaceChatTint: Color = SurfaceChatTint,
    val subtleCardBorder: Color = SubtleCardBorder
)

val LocalQuickResolveColors = staticCompositionLocalOf { QuickResolveExtendedColors() }

private val QuickResolveLightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = OnCobaltPrimary,
    primaryContainer = CobaltPrimaryContainer,
    onPrimaryContainer = OnCobaltPrimaryContainer,
    secondary = EmeraldSecondary,
    onSecondary = OnEmeraldSecondary,
    secondaryContainer = EmeraldSecondaryContainer,
    onSecondaryContainer = OnEmeraldSecondaryContainer,
    tertiary = CeruleanTertiary,
    onTertiary = OnCeruleanTertiary,
    tertiaryContainer = CeruleanTertiaryContainer,
    onTertiaryContainer = OnCeruleanTertiaryContainer,
    background = SurfaceAiry,
    onBackground = InkOnSurface,
    surface = SurfaceAiry,
    onSurface = InkOnSurface,
    surfaceVariant = SurfaceContainerHighest,
    onSurfaceVariant = SlateOnSurfaceVariant,
    surfaceContainerLowest = SurfaceLowest,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = SurfaceContainerHighest,
    surfaceBright = SurfaceBright,
    surfaceDim = SurfaceDim,
    outline = OutlineCool,
    outlineVariant = OutlineVariantCool,
    error = CrimsonError,
    onError = OnCrimsonError,
    errorContainer = CrimsonErrorContainer,
    onErrorContainer = OnCrimsonErrorContainer,
    inverseSurface = InverseSurface,
    inverseOnSurface = InverseOnSurface,
    inversePrimary = InversePrimary,
    surfaceTint = CobaltPrimary
)

val QuickResolveShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun QuickResolveTheme(
    content: @Composable () -> Unit
) {
    val extendedColors = QuickResolveExtendedColors()
    CompositionLocalProvider(LocalQuickResolveColors provides extendedColors) {
        MaterialTheme(
            colorScheme = QuickResolveLightColorScheme,
            typography = QuickResolveTypography,
            shapes = QuickResolveShapes,
            content = content
        )
    }
}

object QuickResolveTokens {
    val extended: QuickResolveExtendedColors
        @Composable get() = LocalQuickResolveColors.current
}
