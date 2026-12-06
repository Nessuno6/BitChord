package com.music.bitchord.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.oneui.OneUi
import com.music.bitchord.ui.oneui.OneUiDimens
import com.music.bitchord.ui.oneui.OneUiDuration
import com.music.bitchord.ui.oneui.OneUiEasing
import com.music.bitchord.ui.oneui.RecoilKind
import com.music.bitchord.ui.oneui.oneUiGlass
import com.music.bitchord.ui.oneui.recoilClickable
import dev.chrisbanes.haze.HazeState

data class BottomTab(
    val label: String,
    val icon: ImageVector,
)

/**
 * The gap between the pill's glass edge and the tabs inside it.
 *
 * Apple's selection sits about 4pt in from its tab bar's edge, measured off
 * the WWDC Liquid Glass frames; it was 8 here, then 6.
 *
 * Shared with [GlassNavBar], which is meant to measure the same as this bar
 * rather than merely near it.
 */
internal val PILL_INSET = OneUiDimens.BottomNavPadding
internal val NAV_BAR_GUTTER = OneUiDimens.PageMargin
internal val NAV_BAR_LIFT = OneUiDimens.BottomNavOffset

internal val floatingBarInsets: WindowInsets
    @Composable get() = WindowInsets.navigationBars.union(WindowInsets(bottom = GESTURE_BAR_FLOOR))

private val GESTURE_BAR_FLOOR = 15.dp

internal val TAB_VERTICAL_PADDING = 4.dp
internal val TAB_ICON_LABEL_GAP = 2.dp
internal val TAB_ICON_SIZE = OneUiDimens.IconSize

@Composable
internal fun tabLabelStyle(): TextStyle =
    OneUi.type.navLabel.copy(fontSize = 10.sp)

internal val GlassSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 320f)
internal const val STRETCH = 0.16f
internal const val SQUASH = 0.5f

/**
 * One UI 9 floating bottom navigation capsule [DECODED/MEASURED]:
 * - 56dp tall, 8dp above bottom safe area, centred, max 430dp width
 * - 4dp inner horizontal padding (2dp when 5+ items)
 * - Selected indicator = inner 48dp capsule (4dp vertical inset) that jumps + recoils
 * - 24dp icons, 10sp label (bold when selected)
 * - One UI 9 glass fill (#CCFCFCFF light / #CC3A3A3D dark), 24dp blur, 1px rim, 4dp light shadow
 */
@Composable
fun FloatingBottomBar(
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    /** Called when the user taps the currently active tab (scroll-to-top). */
    onActiveTabTap: () -> Unit = {},
) {
    val c = OneUi.colors
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val haptics = rememberHaptics()
    val horizontalPad = if (tabs.size >= 5) 2.dp else OneUiDimens.BottomNavPadding

    Row(
        modifier = modifier
            .windowInsetsPadding(floatingBarInsets)
            .padding(horizontal = NAV_BAR_GUTTER)
            .padding(bottom = NAV_BAR_LIFT)
            .widthIn(max = OneUiDimens.BottomNavMaxWidth)
            .fillMaxWidth()
            .height(OneUiDimens.BottomNavHeight)
            .oneUiGlass(
                hazeState = hazeState,
                shape = CircleShape,
                elevation = OneUiDimens.ElevationMd,
                reduceBlur = reduceDynamicBlur,
            )
            .padding(horizontal = horizontalPad),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { index, tab ->
            val selected = index == selectedIndex
            val pulse = remember { Animatable(0f) }
            LaunchedEffect(selected) {
                if (selected && !reduceAnimation) {
                    pulse.snapTo(1f)
                    pulse.animateTo(0f, tween(OneUiDuration.RecoilRelease, easing = OneUiEasing.Default))
                } else {
                    pulse.snapTo(0f)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(OneUiDimens.BottomNavHeight)
                    .padding(vertical = OneUiDimens.SelectedInset)
                    .recoilClickable(
                        kind = RecoilKind.Button,
                        shape = CircleShape,
                        role = Role.Tab,
                    ) {
                        if (selected) {
                            onActiveTabTap()
                        } else {
                            haptics.play(Haptic.Select)
                        }
                        onTabSelected(index)
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val s = 1f - 0.04f * pulse.value
                                scaleX = s
                                scaleY = s
                            }
                            .background(
                                color = c.selectedCapsule.copy(
                                    alpha = (c.selectedCapsule.alpha * (1f + 1.4f * pulse.value)).coerceAtMost(0.55f),
                                ),
                                shape = CircleShape,
                            ),
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) c.onSurface else c.onSurfaceVariant,
                        modifier = Modifier.size(OneUiDimens.IconSize),
                    )
                    Spacer(Modifier.height(TAB_ICON_LABEL_GAP))
                    Text(
                        text = tab.label,
                        style = OneUi.type.navLabel.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        ),
                        color = if (selected) c.onSurface else c.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
