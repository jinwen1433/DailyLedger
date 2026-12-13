package com.jw.dailyledger.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeEffect

internal data class LiquidGlassNavigationItem<T>(
    val value: T,
    val label: String,
    @param:DrawableRes val iconRes: Int,
    val testTag: String,
)

/**
 * A restrained take on AndroidLiquidGlass' LiquidBottomTabs:
 * one 56dp lens inside a 64dp translucent capsule, with all four insets at 4dp.
 */
@Composable
internal fun <T> LiquidGlassNavigationBar(
    items: List<LiquidGlassNavigationItem<T>>,
    selectedItem: T,
    onSelected: (T) -> Unit,
    hazeState: HazeState,
    hazeStyle: HazeStyle,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return

    val selectedIndex = items.indexOfFirst { it.value == selectedItem }.coerceAtLeast(0)
    val selectedPosition by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 1f, stiffness = 420f),
        label = "bottom-bar-selection",
    )
    val interactionSources = remember(items) {
        List(items.size) { MutableInteractionSource() }
    }
    val pressedStates = interactionSources.map { it.collectIsPressedAsState() }
    val lensPressed by animateFloatAsState(
        targetValue = if (pressedStates.getOrNull(selectedIndex)?.value == true) 1f else 0f,
        animationSpec = tween(durationMillis = 90),
        label = "bottom-bar-lens-press",
    )
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val containerColor = if (dark) Color(0xFF121212) else Color(0xFFFAFAFA)

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val barWidth = minOf(maxWidth * 0.72f, 420.dp)
        Surface(
            modifier = Modifier
                .width(barWidth)
                .height(64.dp)
                .clip(CircleShape)
                .hazeEffect(state = hazeState, style = hazeStyle)
                .testTag("floating_bottom_bar"),
            shape = CircleShape,
            color = containerColor.copy(alpha = if (dark) 0.32f else 0.42f),
            border = BorderStroke(
                width = 1.dp,
                color = if (dark) {
                    Color.White.copy(alpha = 0.13f)
                } else {
                    Color.White.copy(alpha = 0.52f)
                },
            ),
            shadowElevation = 3.dp,
            tonalElevation = 0.dp,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                if (dark) {
                                    Color.White.copy(alpha = 0.06f)
                                } else {
                                    Color.White.copy(alpha = 0.32f)
                                },
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.14f),
                                containerColor.copy(alpha = if (dark) 0.18f else 0.28f),
                            ),
                        ),
                    )
                    .padding(4.dp),
            ) {
                val tabWidth = maxWidth / items.size
                LiquidGlassSelectionLens(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = tabWidth * selectedPosition)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .testTag("bottom_bar_selection_lens"),
                    pressProgress = lensPressed,
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .selectableGroup(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEachIndexed { index, item ->
                        val selected = selectedItem == item.value
                        val iconColor by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f)
                            },
                            animationSpec = tween(durationMillis = 120),
                            label = "tab-icon-color",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .selectable(
                                    selected = selected,
                                    onClick = { onSelected(item.value) },
                                    role = Role.Tab,
                                    interactionSource = interactionSources[index],
                                    indication = null,
                                )
                                .testTag(item.testTag),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(item.iconRes),
                                contentDescription = item.label,
                                modifier = Modifier.size(24.dp),
                                tint = iconColor,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassSelectionLens(
    pressProgress: Float,
    modifier: Modifier = Modifier,
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val lensColor = if (dark) Color.White else Color.Black
    val accent = MaterialTheme.colorScheme.primary
    val scale = lerp(1f, 1.018f, pressProgress)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawWithCache {
                val cornerRadius = CornerRadius(size.height / 2f)
                val restTint = if (dark) 0.065f else 0.055f
                val lensFill = Brush.verticalGradient(
                    colors = listOf(
                        lensColor.copy(alpha = restTint + (0.025f * pressProgress)),
                        lensColor.copy(alpha = (restTint * 0.84f) + (0.015f * pressProgress)),
                        lensColor.copy(alpha = restTint * 0.68f),
                    ),
                )
                val glassSheen = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (dark) 0.075f else 0.18f),
                        Color.Transparent,
                        Color.Transparent,
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                val accentWash = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.032f + (0.022f * pressProgress)),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.52f, size.height * 0.56f),
                    radius = size.maxDimension * 0.68f,
                )
                val rim = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (dark) 0.16f else 0.48f),
                        lensColor.copy(alpha = 0.025f),
                        lensColor.copy(alpha = 0.07f),
                    ),
                )

                onDrawBehind {
                    drawRoundRect(brush = lensFill, cornerRadius = cornerRadius)
                    drawRoundRect(brush = accentWash, cornerRadius = cornerRadius)
                    drawRoundRect(
                        brush = glassSheen,
                        cornerRadius = cornerRadius,
                        blendMode = BlendMode.Screen,
                    )
                    drawRoundRect(
                        brush = rim,
                        cornerRadius = cornerRadius,
                        style = Stroke(width = 0.5.dp.toPx()),
                    )
                }
            },
    )
}
