package com.torrentbd.app.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp

/**
 * Material 3 Expressive style pull-to-refresh: drag down past the top of a scrollable
 * child to reveal a small contained indicator. Release past the threshold (or keep
 * pulling while [refreshing]) to run [onRefresh]; the indicator stays parked until the
 * caller clears [refreshing].
 */
@Composable
fun PullToRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    topInset: Dp = 8.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val reduced = rememberReducedMotion()
    val density = LocalDensity.current
    val threshold = with(density) { 64.dp.toPx() }
    val maxPull = with(density) { 116.dp.toPx() }
    val settle = with(density) { 50.dp.toPx() }
    val maxOffset = with(density) { 76.dp.toPx() }
    var pull by remember { mutableFloatStateOf(0f) }
    val currentOnRefresh by rememberUpdatedState(onRefresh)
    val currentRefreshing by rememberUpdatedState(refreshing)

    val connection = remember(enabled, threshold, maxPull) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!enabled || pull <= 0f) return Offset.Zero
                if (available.y < 0f) {
                    val consumed = (-available.y).coerceAtMost(pull)
                    pull -= consumed
                    return Offset(0f, -consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!enabled || currentRefreshing || available.y <= 0f) return Offset.Zero
                val resistance = 0.55f * (1f - (pull / maxPull).coerceIn(0f, 1f) * 0.55f)
                pull = (pull + available.y * resistance).coerceAtMost(maxPull)
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!enabled) return Velocity.Zero
                if (pull >= threshold && !currentRefreshing) {
                    currentOnRefresh()
                    animateTo(settle, reduced)
                } else if (pull > 0f) {
                    animateTo(0f, reduced)
                }
                return Velocity.Zero
            }

            private suspend fun animateTo(target: Float, instant: Boolean) {
                if (instant) {
                    pull = target
                    return
                }
                animate(
                    initialValue = pull,
                    targetValue = target,
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ) { value, _ -> pull = value }
            }
        }
    }

    LaunchedEffect(refreshing) {
        if (refreshing) {
            if (reduced) {
                pull = settle
            } else if (pull < settle) {
                animate(
                    initialValue = pull,
                    targetValue = settle,
                    animationSpec = tween(160),
                ) { value, _ -> pull = value }
            }
        } else if (pull > 0f) {
            if (reduced) {
                pull = 0f
            } else {
                animate(
                    initialValue = pull,
                    targetValue = 0f,
                    animationSpec = tween(180),
                ) { value, _ -> pull = value }
            }
        }
    }

    Box(modifier.nestedScroll(connection)) {
        content()
        if (pull > 0f || refreshing) {
            val shown = (pull / 14f).coerceIn(0f, 1f)
            val armed = refreshing || pull >= threshold
            val rotation = ((pull / threshold).coerceIn(0f, 1f) * 180f)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topInset)
                    .graphicsLayer {
                        translationY = (pull * 0.5f).coerceAtMost(maxOffset)
                        alpha = shown
                        val scale = 0.72f + 0.28f * shown
                        scaleX = scale
                        scaleY = scale
                    },
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    tonalElevation = 3.dp,
                    shadowElevation = 3.dp,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (armed) {
                            ExpressiveLoader(size = 24.dp, contained = false)
                        } else {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = "Pull to refresh",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = rotation },
                            )
                        }
                    }
                }
            }
        }
    }
}
