package io.github.artcraftandroid.capcraft.ui

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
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
    private const val DYNAMIC = "dynamic"

    var expressive by mutableStateOf(false)
        private set

    /** The expressive look in the phone's own colours (Android 12 and later) rather than the app's cyan. */
    var dynamic by mutableStateOf(true)
        private set

    /** The phone's colours, in the dark editor's tones and in the home screen's either: null when not worn. */
    var dark by mutableStateOf<ColorScheme?>(null)
        private set
    var light by mutableStateOf<ColorScheme?>(null)
        private set

    /** Whether this Android has colours of its own to lend. */
    val canBeDynamic get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun load(context: Context) {
        val saved = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        expressive = saved.getBoolean(KEY, false)
        dynamic = saved.getBoolean(DYNAMIC, true)
        lend(context)
    }

    fun choose(context: Context, on: Boolean) {
        expressive = on
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
        lend(context)
    }

    fun chooseDynamic(context: Context, on: Boolean) {
        dynamic = on
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(DYNAMIC, on).apply()
        lend(context)
    }

    private fun lend(context: Context) {
        val worn = expressive && dynamic && canBeDynamic
        dark = if (worn) dynamicDarkColorScheme(context) else null
        light = if (worn) dynamicLightColorScheme(context) else null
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
