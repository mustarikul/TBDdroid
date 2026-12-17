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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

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
 * A gentle fade-in for content that arrives from the network, staggered slightly for
 * adjacent rows. It only animates alpha so nothing shifts position while a screen
 * opens; under reduced motion it is an immediate state change.
 */
@Composable
fun Modifier.staggeredAppear(index: Int = 0): Modifier {
    val reduced = rememberReducedMotion()
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) {
            progress.snapTo(1f)
        } else {
            delay((index.coerceIn(0, 5) * 22L).coerceAtMost(120L))
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 180),
            )
        }
    }
    return this.graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
    }
}

/**
 * The Material 3 Expressive rotating ring: four rounded, colourful arc segments spin
 * around a circle and breathe gently. Reduced-motion users get the same ring held still.
 */
@Composable
fun ExpressiveLoader(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    color: Color = Color.Unspecified,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = if (color == Color.Unspecified) {
        listOf(
            scheme.primary,
            scheme.tertiary,
            scheme.secondary,
            scheme.primary.copy(alpha = 0.55f),
        )
    } else {
        listOf(
            color,
            color.copy(alpha = 0.45f),
            color,
            color.copy(alpha = 0.7f),
        )
    }

    if (rememberReducedMotion()) {
        LoadingRing(modifier, size, palette, rotation = 0f, scale = 1f)
        return
    }

    val transition = rememberInfiniteTransition(label = "expressiveLoader")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "loaderRotation",
    )
    val scale by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "loaderPulse",
    )
    LoadingRing(modifier, size, palette, rotation = rotation, scale = scale)
}

@Composable
private fun LoadingRing(
    modifier: Modifier,
    size: Dp,
    palette: List<Color>,
    rotation: Float,
    scale: Float,
) {
    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        val diameter = this.size.minDimension
        val strokeWidth = diameter * 0.145f
        val arcSize = Size(diameter - strokeWidth, diameter - strokeWidth)
        val topLeft = Offset(
            x = (this.size.width - arcSize.width) / 2f,
            y = (this.size.height - arcSize.height) / 2f,
        )
        rotate(rotation, pivot = center) {
            palette.forEachIndexed { index, arcColor ->
                drawArc(
                    color = arcColor,
                    startAngle = index * 90f + 10f,
                    sweepAngle = 64f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }
    }
}
