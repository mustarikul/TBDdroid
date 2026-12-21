package com.torrentbd.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop

/**
 * Route-level controller for the floating "back to top" arrow. The host owns the arrow
 * and the scroll distance; scrollable children register themselves with
 * [rememberScrollToTopListState] / [rememberScrollToTopScrollState].
 */
class ScrollToTopController internal constructor() {
    internal var requests by mutableIntStateOf(0)
    internal var atTop by mutableStateOf(false)

    fun scrollToTop() {
        requests++
    }
}

val LocalScrollToTop = staticCompositionLocalOf<ScrollToTopController?> { null }

/**
 * Hosts the scroll-to-top arrow over a route. It tracks how far the content has been
 * scrolled from nested-scroll deltas and shows a circular arrow once the reader is well
 * down a long page. The arrow is an overlay and its programmatic scroll is not a drag,
 * so it never arms pull-to-refresh.
 */
@Composable
fun ScrollToTopHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val reduced = rememberReducedMotion()
    val view = LocalView.current
    val threshold = with(density) { 640.dp.toPx() }
    var scrolled by rememberSaveable { mutableFloatStateOf(0f) }
    val controller = remember { ScrollToTopController() }

    // A list snapping back to its very top (filter change, data reload, arrow tap)
    // clears the accumulated distance so the arrow does not linger.
    LaunchedEffect(controller) {
        snapshotFlow { controller.atTop }.collect { if (it) scrolled = 0f }
    }

    val connection = remember(threshold) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (consumed.y != 0f) {
                    scrolled = (scrolled - consumed.y).coerceAtLeast(0f)
                }
                return Offset.Zero
            }
        }
    }

    val show = scrolled >= threshold && !controller.atTop

    CompositionLocalProvider(LocalScrollToTop provides controller) {
        Box(modifier.nestedScroll(connection)) {
            content()
            AnimatedVisibility(
                visible = show,
                enter = if (reduced) {
                    EnterTransition.None
                } else {
                    fadeIn(tween(160)) + scaleIn(tween(180), initialScale = 0.8f)
                },
                exit = if (reduced) {
                    ExitTransition.None
                } else {
                    fadeOut(tween(120)) + scaleOut(tween(140), targetScale = 0.8f)
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        view.confirmHaptic()
                        scrolled = 0f
                        controller.scrollToTop()
                    },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowUpward,
                        contentDescription = "Scroll to top",
                    )
                }
            }
        }
    }
}

/** [rememberLazyListState] that also answers the host's scroll-to-top arrow. */
@Composable
fun rememberScrollToTopListState(): LazyListState {
    val state = rememberLazyListState()
    val controller = LocalScrollToTop.current
    ScrollToTopSync(
        controller = controller,
        atTop = { state.firstVisibleItemIndex == 0 && state.firstVisibleItemScrollOffset == 0 },
        scrollToTop = { state.glideToTop() },
    )
    return state
}

/** [rememberScrollState] that also answers the host's scroll-to-top arrow. */
@Composable
fun rememberScrollToTopScrollState(): ScrollState {
    val state = rememberScrollState()
    val controller = LocalScrollToTop.current
    ScrollToTopSync(
        controller = controller,
        atTop = { state.value == 0 },
        scrollToTop = { state.glideToTop() },
    )
    return state
}

/**
 * One continuous eased glide back to the top. The default LazyList spring starts abruptly
 * and slams into place on a long list; this scales the duration with the distance and
 * decelerates into the top. The remaining distance is estimated from the visible rows and
 * any leftover tail is finished with the list's own item animation.
 */
private suspend fun LazyListState.glideToTop() {
    if (firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0) return
    val visible = layoutInfo.visibleItemsInfo
    val average = if (visible.isEmpty()) {
        0f
    } else {
        visible.sumOf { it.size }.toFloat() / visible.size
    }
    val distance = firstVisibleItemIndex * average + firstVisibleItemScrollOffset
    if (distance > 0f) {
        val duration = (distance / 7.5f).toInt().coerceIn(280, 680)
        animateScrollBy(-distance, tween(durationMillis = duration, easing = FastOutSlowInEasing))
    }
    if (firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0) {
        animateScrollToItem(0)
    }
}

private suspend fun ScrollState.glideToTop() {
    if (value <= 0) return
    val duration = (value / 7.5f).toInt().coerceIn(280, 680)
    animateScrollTo(0, tween(durationMillis = duration, easing = FastOutSlowInEasing))
}

@Composable
private fun ScrollToTopSync(
    controller: ScrollToTopController?,
    atTop: () -> Boolean,
    scrollToTop: suspend () -> Unit,
) {
    if (controller == null) return
    LaunchedEffect(controller) {
        snapshotFlow(atTop).collect { controller.atTop = it }
    }
    LaunchedEffect(controller) {
        snapshotFlow { controller.requests }.drop(1).collect {
            scrollToTop()
        }
    }
}
