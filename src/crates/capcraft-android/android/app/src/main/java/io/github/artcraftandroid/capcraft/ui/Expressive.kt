package io.github.artcraftandroid.capcraft.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import io.github.artcraftandroid.capcraft.R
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

/**
 * The app's icon while the engine starts: it pops in on a spring, then breathes over a ring that spreads and fades,
 * in place of a bare spinner.
 */
@Composable
fun AppIconLoader(modifier: Modifier = Modifier) {
    val entry = remember { Animatable(0f) }
    LaunchedEffect(Unit) { entry.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow)) }
    val loop = rememberInfiniteTransition(label = "icon")
    val breath by loop.animateFloat(1f, 1.07f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breath")
    val ring by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(1700, easing = LinearOutSlowInEasing)), label = "ring")
    val tint = Palette.Accent
    Box(modifier.size(176.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(tint.copy(alpha = (1f - ring) * 0.4f), radius = size.minDimension / 2f * (0.55f + 0.45f * ring), style = Stroke(3.dp.toPx()))
        }
        Box(
            Modifier.size(96.dp)
                .graphicsLayer {
                    val k = entry.value * breath
                    scaleX = k
                    scaleY = k
                    alpha = entry.value.coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(28.dp))
                .background(Color.Black)
                .border(1.dp, Palette.Divider, RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center,
        ) {
            // the launcher's foreground is drawn for a 66dp safe zone in a 108dp square: scaled up to fill the tile
            Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, modifier = Modifier.requiredSize(150.dp))
        }
    }
}
