package io.github.artcraftandroid.capcraft.ui.editor

import android.media.MediaPlayer
import android.widget.VideoView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import io.github.artcraftandroid.capcraft.core.ClipView
import io.github.artcraftandroid.capcraft.core.RowKind
import io.github.artcraftandroid.capcraft.core.TimelineView
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.isActive
import kotlin.math.abs

/**
 * The way a 32-bit phone plays a plain timeline: the phone's own video player, as the picker uses, drawing the files
 * themselves at their own size and rate. The engine's way - composite on the GPU, copy to a bitmap, every frame - costs
 * such a phone 60 to 100 ms a picture, and the light copy it reads instead costs the picture its quality.
 *
 * Plain is what the player alone can show: the main track's videos as they are, nothing over them, no effect, text,
 * speed, transform or transition. Anything else, or a 64-bit phone, and the engine draws as it always has. This
 * returns the main track's clips when the whole timeline is plain, else null.
 */
internal fun plainRun(t: TimelineView): List<ClipView>? {
    if (android.os.Process.is64Bit()) return null
    if (t.rows.any { it.kind != RowKind.MAIN && it.kind != RowKind.AUDIO && it.clips.isNotEmpty() }) return null
    val main = t.rows.firstOrNull { it.kind == RowKind.MAIN }?.clips.orEmpty()
    if (main.isEmpty()) return null
    val aspect = t.width.toFloat() / t.height.coerceAtLeast(1u).toFloat()
    return main.takeIf { clips -> clips.all { plainVideo(it, aspect) } }
}

/** A video that fills the frame as it is: the picture's shape the project's, and no field of it set that changes the picture. */
private fun plainVideo(clip: ClipView, aspect: Float): Boolean {
    if (clip.kind != "video" || clip.path.isEmpty() || clip.mediaHeight == 0u || clip.transitionId.isNotEmpty()) return false
    val shape = clip.mediaWidth.toFloat() / clip.mediaHeight.toFloat()
    if (abs(shape - aspect) > aspect * 0.02f) return false
    val json = runCatching { org.json.JSONObject(clip.json) }.getOrNull() ?: return false
    fun size(key: String) = (json.optJSONArray(key)?.length() ?: 0)
    fun set(key: String) = json.has(key) && !json.isNull(key)
    return json.optDouble("scale", 1.0) == 1.0 && json.optDouble("offsetX", 0.0) == 0.0 &&
        json.optDouble("offsetY", 0.0) == 0.0 && json.optDouble("rotation", 0.0) == 0.0 &&
        json.optDouble("opacity", 1.0) == 1.0 && json.optDouble("speed", 1.0) == 1.0 &&
        !json.optBoolean("flipH") && !json.optBoolean("flipV") && json.optString("blend", "").isEmpty() &&
        size("keys") == 0 && size("filters") == 0 && size("videoEffects") == 0 &&
        listOf("speedCurve", "crop", "cutout", "mask", "stabilize", "transitionIn", "enhanced", "background", "stretchX", "stretchY").none(::set)
}

/** What the lane holds between composition and the player's callbacks. */
private class Lane {
    var view: VideoView? = null
    var player: MediaPlayer? = null
    var clip: ClipView? = null
}

/**
 * The player over [run], following the playhead: it loads the clip the playhead is in, starts it where the playhead is
 * (muted: the engine plays the sound and keeps the clock) and puts it right if it drifts. [onLive] says whether its
 * picture is on screen; until it is, and between clips, the engine's picture stays.
 */
@Composable
internal fun NativeLane(vm: EditorViewModel, run: List<ClipView>, onLive: (Boolean) -> Unit, modifier: Modifier = Modifier.fillMaxSize()) {
    val lane = remember { Lane() }
    AndroidView(
        factory = { context -> VideoView(context).also { lane.view = it } },
        onRelease = {
            runCatching { it.stopPlayback() }
            lane.view = null
            lane.player = null
            lane.clip = null
        },
        modifier = modifier,
    )
    // the source position the playhead means in the clip
    fun wanted(clip: ClipView) = clip.sourceStartUs + (vm.playhead - clip.startUs)
    LaunchedEffect(run) {
        snapshotFlow { run.firstOrNull { vm.playhead >= it.startUs && vm.playhead < it.startUs + it.durationUs } }
            .distinctUntilChangedBy { it?.id }
            .collect { clip ->
                onLive(false)
                val view = lane.view ?: return@collect
                lane.player = null
                lane.clip = clip
                if (clip == null) {
                    runCatching { view.pause() }
                    return@collect
                }
                view.setOnInfoListener { _, what, _ ->
                    if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START && lane.clip === clip) onLive(true)
                    true
                }
                // the engine's picture carries on if the player cannot
                view.setOnErrorListener { _, _, _ ->
                    onLive(false)
                    true
                }
                view.setOnPreparedListener { player ->
                    lane.player = player
                    player.setVolume(0f, 0f)
                    player.setOnSeekCompleteListener { view.start() }
                    player.seekTo((wanted(clip) / 1000L).coerceAtLeast(0L), MediaPlayer.SEEK_CLOSEST)
                }
                view.setVideoPath(clip.path)
            }
    }
    // a player runs at its own pace, the clock at the sound's: put the picture right when they part
    LaunchedEffect(run) {
        while (isActive) {
            delay(400)
            val player = lane.player
            val clip = lane.clip
            if (player == null || clip == null) continue
            val have = runCatching { player.currentPosition * 1000L }.getOrNull() ?: continue
            val want = wanted(clip)
            if (abs(have - want) > 300_000L) runCatching { player.seekTo((want / 1000L).coerceAtLeast(0L), MediaPlayer.SEEK_CLOSEST) }
        }
    }
    DisposableEffect(Unit) { onDispose { onLive(false) } }
}
