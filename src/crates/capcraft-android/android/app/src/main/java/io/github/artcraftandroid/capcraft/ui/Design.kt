package io.github.artcraftandroid.capcraft.ui

import android.content.Context
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min

/**
 * Which of the two looks the app wears: the classic one, or Material 3 Expressive. A snapshot state,
 * so whatever reads it (the palette, the type, the shapes) is drawn again when it changes.
 */
object Design {
    private const val FILE = "design"
    private const val KEY = "expressive"

    var expressive by mutableStateOf(false)
        private set

    fun load(context: Context) {
        expressive = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY, false)
    }

    fun choose(context: Context, on: Boolean) {
        expressive = on
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
    }
}

/**
 * The radius a corner of [radius] takes in the look worn: the expressive one doubles it, up to 28dp,
 * which on anything small makes a pill. Hairline tracks and handles keep theirs.
 */
fun softened(radius: Dp): Dp = if (!Design.expressive || radius < 3.dp) radius else max(radius, min(radius * 2, 28.dp))

/** Every rounded rectangle of the app. */
fun Rounded(radius: Dp): RoundedCornerShape = RoundedCornerShape(softened(radius))

/** A sheet: round at the top only. */
fun RoundedTop(radius: Dp): RoundedCornerShape = RoundedCornerShape(topStart = softened(radius), topEnd = softened(radius))

/**
 * The expressive look's answer to a finger: the control gives on a spring while [source] is pressed.
 * Still in the classic look. Put it before the clip and background, so they give too.
 */
@Composable
fun Modifier.bounce(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && Design.expressive) 0.9f else 1f,
        spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "bounce",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
