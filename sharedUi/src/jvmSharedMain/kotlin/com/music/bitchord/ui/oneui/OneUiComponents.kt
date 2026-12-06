package com.music.bitchord.ui.oneui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp

/** Grouped card: flat surface colour, 26dp radius, no shadow/border. */
@Composable
fun OneUiCardGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(OneUiShapes.Card)
            .background(OneUi.colors.surface),
        content = content,
    )
}

/** Section label between cards: 13sp medium gray, 14dp start inset (inside 10dp page margin = 24dp). */
@Composable
fun OneUiSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = OneUi.type.sectionLabel,
        color = OneUi.colors.onSurfaceVariant,
        modifier = modifier.padding(start = 14.dp, top = 16.dp, bottom = 8.dp),
    )
}

/** One UI 9 list row with inset hairline divider and recoil press feedback. */
@Composable
fun OneUiListRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    value: String? = null,
    leadingIcon: Painter? = null,
    leadingCircleColor: Color? = null,
    showDivider: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = OneUi.colors
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (summary != null || value != null) OneUiDimens.ListRowDouble else OneUiDimens.ListRowSingle)
                .then(
                    if (onClick != null) {
                        Modifier.recoilClickable(RecoilKind.List, RectangleShape, onClick = onClick)
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                if (leadingCircleColor != null) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(leadingCircleColor, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(leadingIcon, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Icon(leadingIcon, null, tint = c.onSurface, modifier = Modifier.size(OneUiDimens.IconSize))
                }
                Spacer(Modifier.width(16.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = OneUi.type.listPrimary, color = c.onSurface)
                if (value != null) Text(value, style = OneUi.type.listSecondary, color = c.accent)
                if (summary != null) Text(summary, style = OneUi.type.listSecondary, color = c.onSurfaceVariant)
            }
            if (trailing != null) {
                Spacer(Modifier.width(12.dp))
                trailing()
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = if (leadingIcon != null) 60.dp else 16.dp, end = 16.dp),
                thickness = 0.5.dp,
                color = c.divider,
            )
        }
    }
}

/** Tonal capsule button (radius 999dp, recoil). */
@Composable
fun OneUiCapsuleButton(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = OneUi.colors.surfaceContainer,
    contentColor: Color = OneUi.colors.onSurface,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(CircleShape)
            .background(containerColor)
            .recoilClickable(RecoilKind.Button, CircleShape, enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = OneUi.type.button,
            color = contentColor.copy(alpha = if (enabled) 1f else 0.4f),
        )
    }
}

/** Accent text button (e.g. "See all"). */
@Composable
fun OneUiTextButton(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = OneUi.colors.accent,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .recoilClickable(RecoilKind.Button, CircleShape, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(text = text, style = OneUi.type.button, color = color)
    }
}

/** Filter / segment chip: selected = gray capsule, unselected = text only. */
@Composable
fun OneUiChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = OneUi.colors
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(if (selected) c.selectedCapsule else Color.Transparent)
            .recoilClickable(RecoilKind.Button, CircleShape, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = OneUi.type.chip,
            color = if (selected) c.onSurface else c.onSurfaceVariant,
        )
    }
}
