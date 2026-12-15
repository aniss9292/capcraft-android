package io.github.artcraftandroid.capcraft.ui.common

import androidx.compose.animation.core.FastOutSlowInEasing
import io.github.artcraftandroid.capcraft.ui.arrive
import io.github.artcraftandroid.capcraft.ui.Settle
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import io.github.artcraftandroid.capcraft.ui.Design
import io.github.artcraftandroid.capcraft.ui.RoundedTop
import io.github.artcraftandroid.capcraft.ui.Rounded
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import io.github.artcraftandroid.capcraft.ui.Palette
import io.github.artcraftandroid.capcraft.ui.Type
import kotlinx.coroutines.delay

/** A list of actions sliding up from the bottom, with a Cancel row. */
@Composable
fun ActionSheet(
    title: String? = null,
    body: String? = null,
    actions: List<Pair<String, () -> Unit>>,
    destructive: Set<String> = emptySet(),
    onDismiss: () -> Unit,
) {
    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
    BackHandler(onBack = onDismiss)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visibleState = shown,
            enter = slideInVertically(tween(if (Design.expressive) 300 else 220, easing = if (Design.expressive) Settle else FastOutSlowInEasing)) { it },
            exit = slideOutVertically(tween(180)) { it },
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedTop(14.dp))
                    .background(Palette.Panel)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .navigationBarsPadding(),
            ) {
                if (Design.expressive) {
                    Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 12.dp).size(32.dp, 4.dp).clip(CircleShape).background(Palette.HintIcon))
                }
                if (title != null || body != null) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
                        title?.let { Text(it, style = Type.BodyStrong, maxLines = 1) }
                        body?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(it, style = Type.Small)
                        }
                    }
                    Divider()
                }
                actions.forEachIndexed { i, (label, action) ->
                    // in the expressive look the actions are one connected list: round at its ends
                    val card = if (!Design.expressive) {
                        Modifier.fillMaxWidth()
                    } else {
                        val top = if (i == 0) 20.dp else 4.dp
                        val bottom = if (i == actions.lastIndex) 20.dp else 4.dp
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 1.dp)
                            .clip(RoundedCornerShape(top, top, bottom, bottom)).background(Palette.Card)
                    }
                    Row(
                        card
                            .clickable { onDismiss(); action() }
                            .padding(horizontal = 20.dp, vertical = 15.dp),
                    ) {
                        Text(label, style = Type.Body.copy(color = if (label in destructive) Palette.Danger else Palette.Text))
                    }
                }
                Box(Modifier.fillMaxWidth().height(8.dp).background(if (Design.expressive) Palette.Panel else Palette.Black))
                Box(
                    (if (Design.expressive) Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp).clip(CircleShape).background(Palette.DockBack) else Modifier.fillMaxWidth())
                        .clickable(onClick = onDismiss).padding(vertical = 15.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("Cancel", style = Type.Body) }
            }
        }
    }
}

@Composable
fun Divider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(0.5.dp).background(Palette.Divider))
}

/** A centred dialog with a message, optional content, and Cancel / [confirm] buttons. */
@Composable
fun ConfirmDialog(
    text: String,
    confirm: String,
    destructive: Boolean = false,
    onDismiss: () -> Unit,
    content: (@Composable () -> Unit)? = null,
    onConfirm: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .arrive()
                .widthIn(max = 320.dp)
                .clip(Rounded(14.dp))
                .background(Palette.Panel),
        ) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 18.dp)) {
                Text(text, style = Type.BodyStrong.copy(textAlign = TextAlign.Center), modifier = Modifier.fillMaxWidth())
                content?.let {
                    Spacer(Modifier.height(16.dp))
                    it()
                }
            }
            if (Design.expressive) {
                // two pills: the action filled, Cancel tonal
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier.weight(1f).height(48.dp).clip(CircleShape).background(Palette.DockBack).clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) { Text("Cancel", style = Type.BodyStrong) }
                    Box(
                        Modifier.weight(1f).height(48.dp).clip(CircleShape).background(if (destructive) Palette.Danger else Palette.Accent)
                            .clickable(onClick = onConfirm),
                        contentAlignment = Alignment.Center,
                    ) { Text(confirm, style = Type.BodyStrong.copy(color = if (destructive) Color(0xFF690005) else Palette.OnAccent)) }
                }
            } else {
                Divider()
                Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Box(Modifier.weight(1f).fillMaxSize().clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                        Text("Cancel", style = Type.Body.copy(color = Palette.TextSecondary))
                    }
                    Box(Modifier.weight(1f).fillMaxSize().clickable(onClick = onConfirm), contentAlignment = Alignment.Center) {
                        Text(confirm, style = Type.BodyStrong.copy(color = if (destructive) Palette.Danger else Palette.Accent))
                    }
                }
            }
        }
    }
}

/** A short message near the bottom of the screen that goes away by itself. */
@Composable
fun Toast(message: String?, bottom: androidx.compose.ui.unit.Dp = 120.dp, onGone: () -> Unit) {
    if (message == null) return
    LaunchedEffect(message) {
        delay(2200)
        onGone()
    }
    Box(Modifier.fillMaxSize().padding(bottom = bottom), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(160)) + slideInVertically(tween(240, easing = Settle)) { it / 2 },
            exit = fadeOut(tween(120)),
        ) {
            Box(
                Modifier
                    .clip(Rounded(8.dp))
                    .background(if (Design.expressive) Color(0xFFDEE3E5) else Color(0xE6333333))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) { Text(message, style = if (Design.expressive) Type.Body.copy(color = Color(0xFF2B3133)) else Type.Body) }
        }
    }
}
