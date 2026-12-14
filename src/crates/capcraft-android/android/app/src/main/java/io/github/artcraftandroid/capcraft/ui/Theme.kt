package io.github.artcraftandroid.capcraft.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun pick(classic: Long, expressive: Long) = Color(if (Design.expressive) expressive else classic)

/**
 * CapCraft's palette: a black editor with one cyan accent, or in the expressive look the Material 3
 * dark tones grown from that cyan.
 */
object Palette {
    val Black = Color(0xFF000000)
    /** The editor's chrome: top bar, timeline and dock. */
    val Chrome get() = pick(0xFF0D0D0D, 0xFF0E1415)
    /** Panels and sheets over the editor. */
    val Panel get() = pick(0xFF1A1A1A, 0xFF1A2122)
    /** Cards and raised rows. */
    val Card get() = pick(0xFF242424, 0xFF252B2C)
    val CardPressed get() = pick(0xFF2E2E2E, 0xFF303637)
    val Divider get() = pick(0xFF2A2A2A, 0xFF3F484A)
    val Accent get() = pick(0xFF00CAE0, 0xFF4FD8EB)
    /** Words on the accent: the Export button's dark ink. */
    val OnAccent get() = pick(0xFF1E2129, 0xFF00363D)
    /** Words on the accent that the classic look writes in white. */
    val AccentInk get() = pick(0xFFFFFFFF, 0xFF00363D)
    /** A toned-down accent behind what is picked, and the ink on it. */
    val Container get() = pick(0xFF2E2E2E, 0xFF004F58)
    val OnContainer get() = pick(0xFFFFFFFF, 0xFF97F0FF)
    /** The editor's top part: top bar, preview surround and play bar. */
    val EditorTop get() = pick(0xFF141414, 0xFF0E1415)
    /** The timeline and the bottom bar under it. */
    val Timeline get() = pick(0xFF1C1C1C, 0xFF161D1E)
    /** The bottom bar while a clip is selected, and the panels. */
    val DockSelected get() = pick(0xFF262626, 0xFF1F2627)
    /** The back button of a bottom bar level. */
    val DockBack get() = pick(0xFF3C3C3C, 0xFF334B4F)
    /** Labels and icons in the bottom bar. */
    val DockText get() = pick(0xFFD4D4D4, 0xFFDEE3E5)
    /** The resolution chip in the top bar. */
    val Chip get() = pick(0xFF292A2C, 0xFF334B4F)
    /** The "add audio" / "add text" rows and their tiles. */
    val HintRow get() = pick(0xFF262626, 0xFF252B2C)
    val HintIcon get() = pick(0xFF6B6B70, 0xFF899294)
    val Text get() = pick(0xFFFFFFFF, 0xFFF0F5F6)
    val TextSecondary get() = pick(0xFFA3A3A3, 0xFFBFC8CA)
    val TextTertiary get() = pick(0xFF6B6B6B, 0xFF899294)
    val Disabled get() = pick(0xFF4D4D4D, 0xFF4A5457)
    /** Timeline clip colours by row. */
    val TextClip = Color(0xFFE67300)
    /** Captions, a lighter amber than titles. */
    val CaptionClip = Color(0xFFDA9208)
    val EffectClip = Color(0xFF7E61EE)
    val FilterClip = Color(0xFFE36BBF)
    val StickerClip = Color(0xFFDCB108)
    val AudioClip get() = pick(0xFF2A5256, 0xFF004F58)
    /** Beat marks on sound clips. */
    val Beat = Color(0xFFFFD60A)
    val AudioWave get() = pick(0xFF00B2C2, 0xFF4FD8EB)
    val OverlayClip get() = pick(0xFF2B2B2B, 0xFF303637)
    val Danger get() = pick(0xFFFF4D4F, 0xFFFFB4AB)
}

/**
 * One of the greys a panel paints by hand, as the look worn has it: itself in the classic look, the
 * Material 3 surface of the same weight in the expressive one.
 */
fun shade(classic: Long): Color {
    if (!Design.expressive) return Color(classic)
    return Color(
        when ((classic and 0xFF).toInt()) {
            in 0x00..0x1F -> 0xFF1A2122
            in 0x20..0x2F -> 0xFF252B2C
            in 0x30..0x3F -> 0xFF303637
            else -> 0xFF5C6668
        },
    )
}

object Type {
    private val expressive get() = Design.expressive
    val Title get() = TextStyle(color = Palette.Text, fontSize = if (expressive) 20.sp else 17.sp, fontWeight = if (expressive) FontWeight.Bold else FontWeight.SemiBold)
    val Body get() = TextStyle(color = Palette.Text, fontSize = 14.sp)
    val BodyStrong get() = TextStyle(color = Palette.Text, fontSize = 14.sp, fontWeight = if (expressive) FontWeight.SemiBold else FontWeight.Medium)
    val Small get() = TextStyle(color = Palette.TextSecondary, fontSize = 12.sp)
    val Tiny get() = TextStyle(color = Palette.TextSecondary, fontSize = 10.sp)
    val DockLabel get() = TextStyle(color = Palette.Text, fontSize = 10.sp, fontWeight = if (expressive) FontWeight.Medium else FontWeight.Normal)
}

@Composable
fun CapCraftTheme(content: @Composable () -> Unit) {
    val colors = darkColorScheme(
        primary = Palette.Accent,
        onPrimary = Palette.OnAccent,
        background = Palette.Black,
        surface = Palette.Panel,
        onSurface = Palette.Text,
        onBackground = Palette.Text,
    )
    MaterialTheme(
        // sliders, switches and menus are Material's own: they take these
        colorScheme = if (!Design.expressive) colors else colors.copy(
            primaryContainer = Palette.Container,
            onPrimaryContainer = Palette.OnContainer,
            secondaryContainer = Palette.DockBack,
            surfaceVariant = Palette.CardPressed,
            onSurfaceVariant = Palette.TextSecondary,
            surfaceContainer = Palette.Card,
            surfaceContainerHigh = Palette.Card,
            surfaceContainerHighest = Palette.CardPressed,
            outline = Palette.HintIcon,
            outlineVariant = Palette.Divider,
        ),
        shapes = if (!Design.expressive) Shapes() else Shapes(extraSmall = Rounded(8.dp), small = Rounded(10.dp)),
        content = content,
    )
}
