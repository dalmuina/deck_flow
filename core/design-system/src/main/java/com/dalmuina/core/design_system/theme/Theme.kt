package com.dalmuina.core.design_system.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Colors the redesign needs beyond Material's scheme. Use via DeckFlowTheme.colors */
@Immutable
data class DeckFlowColors(
    val card: Color, // task card / active deck background
    val cardBorder: Color,
    val vivid: Color, // timer ring, progress, "Done" half circle, active border
    val onVivid: Color,
    val warm: Color, // "Later" text/icon
    val warmContainer: Color,
    val warmVivid: Color, // "Later" half circle
    val onWarmVivid: Color,
    val heat: List<Color>, // stats calendar levels 0..4
)

private val LightScheme =
    lightColorScheme(
        primary = LightPrimary,
        onPrimary = LightOnPrimary,
        primaryContainer = LightPrimaryContainer,
        onPrimaryContainer = LightPrimary,
        secondary = LightVivid,
        onSecondary = LightOnVivid,
        tertiary = LightWarm,
        tertiaryContainer = LightWarmContainer,
        onTertiaryContainer = LightWarm,
        background = LightBackground,
        onBackground = LightOnSurface,
        surface = LightSurface,
        onSurface = LightOnSurface,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightOnSurfaceVariant,
        secondaryContainer = LightPrimaryContainer,
        onSecondaryContainer = LightPrimary,
        surfaceContainerLowest = LightSurface,
        surfaceContainerLow = LightSurface,
        surfaceContainer = LightSurface,
        surfaceContainerHigh = LightSurface,
        surfaceContainerHighest = LightSurfaceVariant,
        outline = LightOutline,
        outlineVariant = LightOutline,
    )

private val DarkScheme =
    darkColorScheme(
        primary = DarkPrimary,
        onPrimary = DarkOnPrimary,
        primaryContainer = DarkPrimaryContainer,
        onPrimaryContainer = DarkPrimary,
        secondary = DarkVivid,
        onSecondary = DarkOnVivid,
        tertiary = DarkWarm,
        tertiaryContainer = DarkWarmContainer,
        onTertiaryContainer = DarkWarm,
        background = DarkBackground,
        onBackground = DarkOnSurface,
        surface = DarkSurface,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkOnSurfaceVariant,
        secondaryContainer = DarkPrimaryContainer,
        onSecondaryContainer = DarkPrimary,
        surfaceContainerLowest = DarkSurface,
        surfaceContainerLow = DarkSurface,
        surfaceContainer = DarkSurface,
        surfaceContainerHigh = DarkSurface,
        surfaceContainerHighest = DarkSurfaceVariant,
        outline = DarkOutline,
        outlineVariant = DarkOutline,
    )

private val LightExtra =
    DeckFlowColors(
        LightCard,
        LightCardBorder,
        LightVivid,
        LightOnVivid,
        LightWarm,
        LightWarmContainer,
        LightWarmVivid,
        LightOnWarmVivid,
        LightHeat,
    )
private val DarkExtra =
    DeckFlowColors(DarkCard, DarkCardBorder, DarkVivid, DarkOnVivid, DarkWarm, DarkWarmContainer, DarkWarmVivid, DarkOnWarmVivid, DarkHeat)

val DeckFlowShapes =
    Shapes(
        small = RoundedCornerShape(12.dp), // calendar day cells
        medium = RoundedCornerShape(20.dp), // deck editor rows, stat tiles
        large = RoundedCornerShape(26.dp), // dialogs, deck cards, nav bar
        extraLarge = RoundedCornerShape(28.dp), // task card
    )

private val LocalDeckFlowColors = staticCompositionLocalOf { LightExtra }

@Composable
fun DeckFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalDeckFlowColors provides if (darkTheme) DarkExtra else LightExtra) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = DeckFlowTypography,
            shapes = DeckFlowShapes,
            content = content,
        )
    }
}

object DeckFlowTheme {
    val colors: DeckFlowColors
        @Composable get() = LocalDeckFlowColors.current
}
