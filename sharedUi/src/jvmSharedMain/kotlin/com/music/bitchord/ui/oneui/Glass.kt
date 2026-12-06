package com.music.bitchord.ui.oneui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.bitchord.ui.components.optimizedHazeEffect
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint

/** In-app glass blur radius [MEASURED range 20–30dp]. */
val OneUiGlassBlur: Dp = 24.dp

@Composable
fun oneUiGlassStyle(): HazeStyle {
    val c = OneUi.colors
    return HazeStyle(
        backgroundColor = c.background,
        tints = listOfNotNull(
            HazeTint(c.glass),
            if (c.isDark) HazeTint(c.glassTint) else null,
        ),
        blurRadius = OneUiGlassBlur,
        noiseFactor = 0f,
        fallbackTint = HazeTint(c.surface.copy(alpha = 0.92f)),
    )
}

/**
 * One UI 9 glass for floating elements (bottom nav pill, top action pill, mini player, go-to-top).
 * Uses BitChord's [optimizedHazeEffect] (0.33x input scale) for 120Hz performance.
 */
@Composable
fun Modifier.oneUiGlass(
    hazeState: HazeState?,
    shape: Shape,
    elevation: Dp = OneUiDimens.ElevationMd,
    reduceBlur: Boolean = false,
): Modifier {
    val c = OneUi.colors
    if (hazeState == null || reduceBlur) {
        return oneUiGlassFallback(shape, elevation)
    }
    val style = oneUiGlassStyle()
    return this
        .shadow(
            elevation = if (c.isDark) 0.dp else elevation,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.06f),
            spotColor = Color.Black.copy(alpha = 0.10f),
        )
        .clip(shape)
        .optimizedHazeEffect(state = hazeState, style = style)
        .border(
            width = 1.dp,
            shape = shape,
            brush = if (c.isDark) {
                Brush.verticalGradient(listOf(c.glassRim, Color.Transparent))
            } else {
                Brush.linearGradient(listOf(c.glassRim, c.glassRim))
            },
        )
}

@Composable
fun Modifier.oneUiGlassFallback(
    shape: Shape,
    elevation: Dp = OneUiDimens.ElevationMd,
): Modifier {
    val c = OneUi.colors
    return this
        .shadow(
            elevation = if (c.isDark) 0.dp else elevation,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.06f),
            spotColor = Color.Black.copy(alpha = 0.10f),
        )
        .clip(shape)
        .background(c.surface.copy(alpha = 0.92f))
        .border(1.dp, c.glassRim, shape)
}

/** Bottom progressive edge veil (≈117dp): blur + background scrim ramping to the bottom edge. */
@Composable
fun OneUiBottomEdgeVeil(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    height: Dp = OneUiDimens.EdgeVeilBottom,
    reduceBlur: Boolean = false,
) {
    val bg = OneUi.colors.background
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .then(
                if (!reduceBlur) {
                    Modifier.optimizedHazeEffect(state = hazeState) {
                        blurRadius = OneUiGlassBlur
                        backgroundColor = bg
                        tints = emptyList()
                        noiseFactor = 0f
                        progressive = HazeProgressive.verticalGradient(startIntensity = 0f, endIntensity = 1f)
                    }
                } else {
                    Modifier
                },
            )
            .background(
                Brush.verticalGradient(
                    0f to bg.copy(alpha = 0f),
                    0.55f to bg.copy(alpha = 0.55f),
                    1f to bg.copy(alpha = 0.94f),
                ),
            ),
    )
}

/** Top progressive edge veil: status bar + 35dp. */
@Composable
fun OneUiTopEdgeVeil(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    reduceBlur: Boolean = false,
) {
    val bg = OneUi.colors.background
    Column(
        modifier
            .fillMaxWidth()
            .then(
                if (!reduceBlur) {
                    Modifier.optimizedHazeEffect(state = hazeState) {
                        blurRadius = OneUiGlassBlur
                        backgroundColor = bg
                        tints = emptyList()
                        noiseFactor = 0f
                        progressive = HazeProgressive.verticalGradient(startIntensity = 1f, endIntensity = 0f)
                    }
                } else {
                    Modifier
                },
            )
            .background(
                Brush.verticalGradient(
                    0f to bg.copy(alpha = 0.92f),
                    0.55f to bg.copy(alpha = 0.55f),
                    1f to bg.copy(alpha = 0f),
                ),
            ),
    ) {
        Box(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Box(Modifier.height(OneUiDimens.EdgeVeilTopExtra))
    }
}
