package io.github.artcraftandroid.capcraft.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The curve things settle on: quick off the mark, a long soft landing. */
val Settle = CubicBezierEasing(0.25f, 1f, 0.5f, 1f)

/**
 * A screen's arrival: it fades up from a touch smaller. Only a screen with no video surface under it, as a
 * surface does not follow its parent's alpha.
 */
@Composable
fun Modifier.arrive(): Modifier {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(260, easing = Settle)) }
    return graphicsLayer {
        alpha = shown.value
        val s = 0.98f + 0.02f * shown.value
        scaleX = s
        scaleY = s
    }
}

/** What a screen with video on it comes up from: black laid over it, then lifted. */
@Composable
fun Reveal() {
    val veil = remember { Animatable(1f) }
    LaunchedEffect(Unit) { veil.animateTo(0f, tween(240, easing = Settle)) }
    if (veil.value > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = veil.value)))
}

/**
 * Something is loading. The classic ring, or in the expressive look a scalloped shape that turns
 * and swells, as Material 3 Expressive's loading indicator does.
 */
@Composable
fun LoadingIndicator(modifier: Modifier = Modifier, color: Color = Palette.Accent, strokeWidth: Dp = 4.dp) {
    if (!Design.expressive) {
        CircularProgressIndicator(color = color, modifier = modifier, strokeWidth = strokeWidth)
        return
    }
    val spin = rememberInfiniteTransition(label = "loading")
    val turn by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "turn")
    val bloom by spin.animateFloat(0.02f, 0.14f, infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bloom")
    Canvas(modifier.size(40.dp)) {
        // a circle pushed out and in seven times round, the push growing and shrinking
        val reach = size.minDimension / 2f
        val base = reach / (1f + 0.14f)
        val path = Path()
        val steps = 84
        for (i in 0..steps) {
            val angle = i * 2f * PI.toFloat() / steps
            val radius = base * (1f + bloom * cos(7f * angle))
            val x = center.x + radius * cos(angle)
            val y = center.y + radius * sin(angle)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        rotate(turn) { drawPath(path, color) }
    }
}

/** How far a job has got: the classic bar, or a thick pill that glides to each new value. */
@Composable
fun Progress(fraction: Float, modifier: Modifier = Modifier, color: Color = Palette.Accent, track: Color = Palette.Disabled) {
    if (!Design.expressive) {
        LinearProgressIndicator(progress = { fraction }, modifier = modifier, color = color, trackColor = track)
        return
    }
    val shown by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(240, easing = Settle), label = "progress")
    Box(modifier.height(8.dp).clip(CircleShape).background(track)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(shown).clip(CircleShape).background(color))
    }
}
