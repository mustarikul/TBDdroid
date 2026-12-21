package com.torrentbd.app.ui

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * System animator scale, read the same way Android's own window animations read it.
 * A scale of 0 means "remove animations" is on, so decorative motion should become an
 * immediate state change and utility motion becomes a short cross-fade.
 */
private fun animatorScale(resolver: ContentResolver): Float =
    runCatching {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)

@Composable
fun rememberReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    var scale by remember { mutableFloatStateOf(animatorScale(resolver)) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                scale = animatorScale(resolver)
            }
        }
        runCatching {
            resolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                false,
                observer,
            )
        }
        onDispose { runCatching { resolver.unregisterContentObserver(observer) } }
    }
    return scale == 0f
}

/**
 * Springy press feedback for surfaces that open something. The scale is subtle and
 * returns with an expressive spring, while the normal ripple still communicates the tap.
 */
@Composable
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier {
    val reduced = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduced) 0.968f else 1f,
        animationSpec = if (reduced) snap() else spring(
            dampingRatio = 0.55f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "pressScale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = enabled,
            onClick = onClick,
        )
}

/**
 * Kept for call-site compatibility with the 0.10/0.11 screens. Material 3 Expressive lists
 * do not fade rows in and out as they scroll; lazy lists recycle their items, so a
 * per-item entrance animation replayed every time a row entered the viewport. Screen-level
 * motion is handled by the shared-axis transition in MainActivity instead.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun Modifier.staggeredAppear(index: Int = 0): Modifier = this

/**
 * Material 3 Expressive contained loading indicator: a rounded container holding a soft
 * lobed shape that slowly rotates while morphing between a circle and a bloom.
 * Reduced-motion users get the bloom held still.
 */
@Composable
fun ExpressiveLoader(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    color: Color = Color.Unspecified,
    contained: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val indicator = if (color == Color.Unspecified) scheme.primary else color
    val container = if (color == Color.Unspecified) {
        scheme.secondaryContainer
    } else {
        color.copy(alpha = 0.18f)
    }
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (contained) Modifier.clip(CircleShape).background(container) else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        ExpressiveMorph(
            color = indicator,
            modifier = Modifier.size(if (contained) size * 0.62f else size),
        )
    }
}

@Composable
private fun ExpressiveMorph(color: Color, modifier: Modifier) {
    if (rememberReducedMotion()) {
        LoadingMorph(modifier, color, rotation = 0f, morph = 0.45f)
        return
    }
    val transition = rememberInfiniteTransition(label = "expressiveLoader")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "loaderRotation",
    )
    val morph by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 860, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "loaderMorph",
    )
    LoadingMorph(modifier, color, rotation = rotation, morph = morph)
}

@Composable
private fun LoadingMorph(modifier: Modifier, color: Color, rotation: Float, morph: Float) {
    Canvas(modifier) {
        val radius = size.minDimension / 2f
        val lobes = 7
        val count = lobes * 2
        val outer = radius * (0.74f + 0.26f * morph)
        val inner = radius * (0.74f - 0.16f * morph)
        val points = ArrayList<Offset>(count)
        val spin = Math.toRadians(rotation.toDouble())
        for (i in 0 until count) {
            val angle = spin + i * (2.0 * Math.PI / count) - Math.PI / 2.0
            val r = if (i % 2 == 0) outer else inner
            points.add(
                Offset(
                    x = center.x + (cos(angle) * r).toFloat(),
                    y = center.y + (sin(angle) * r).toFloat(),
                ),
            )
        }
        val path = Path()
        val start = midpointOf(points[count - 1], points[0])
        path.moveTo(start.x, start.y)
        for (i in 0 until count) {
            val current = points[i]
            val next = points[(i + 1) % count]
            val mid = midpointOf(current, next)
            path.quadraticBezierTo(current.x, current.y, mid.x, mid.y)
        }
        path.close()
        drawPath(path, color)
    }
}

private fun midpointOf(a: Offset, b: Offset): Offset =
    Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f)
