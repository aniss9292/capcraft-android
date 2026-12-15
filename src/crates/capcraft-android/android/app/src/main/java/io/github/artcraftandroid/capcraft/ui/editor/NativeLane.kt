package io.github.artcraftandroid.capcraft.ui.editor

import android.media.AudioManager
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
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

/** Opens [path] and answers once the player is ready, muted: the engine plays the sound. [fail] hears a later error. */
private suspend fun VideoView.load(path: String, fail: () -> Unit): MediaPlayer = suspendCancellableCoroutine { wait ->
    setOnPreparedListener { player ->
        player.setVolume(0f, 0f)
        if (wait.isActive) wait.resume(player)
    }
    setOnErrorListener { _, _, _ ->
        if (wait.isActive) wait.resumeWithException(IllegalStateException("the player could not open $path")) else fail()
        true
    }
    setVideoPath(path)
}

/** Moves the player to [ms] of the file, and answers once the picture there is up. */
private suspend fun MediaPlayer.seek(ms: Long) = suspendCancellableCoroutine { wait ->
    setOnSeekCompleteListener { if (wait.isActive) wait.resume(Unit) }
    seekTo(ms.coerceAtLeast(0L), MediaPlayer.SEEK_CLOSEST)
}

/**
 * The player over [run], following the playhead. It is ready before Play is pressed: the clip under the playhead is
 * loaded and parked on the exact frame, and that frame - the file's own picture, at full quality - is what shows while
 * paused, so Play only starts it and Stop only parks it again, with no change of picture either way. It plays muted (the
 * engine plays the sound and keeps the clock) and is put right if it drifts.
 *
 * [onLive] says whether its picture is the one on screen. It is not while the playhead is being dragged, nor while a
 * clip loads: then the engine draws, as it does for anything the player cannot show.
 */
@Composable
internal fun NativeLane(vm: EditorViewModel, run: List<ClipView>, onLive: (Boolean) -> Unit, modifier: Modifier = Modifier.fillMaxSize()) {
    val lane = remember { Lane() }
    AndroidView(
        // the engine plays the sound; the player must not take the focus from it
        factory = { context -> VideoView(context).also { it.setAudioFocusRequest(AudioManager.AUDIOFOCUS_NONE); lane.view = it } },
        onRelease = {
            runCatching { it.stopPlayback() }
            lane.view = null
            lane.player = null
            lane.clip = null
        },
        modifier = modifier,
    )
    fun clipAt(us: Long) = run.firstOrNull { us >= it.startUs && us < it.startUs + it.durationUs }
    // the source position the playhead means in the clip
    fun wanted(clip: ClipView) = clip.sourceStartUs + (vm.playhead - clip.startUs)
    LaunchedEffect(run) {
        var wasPlaying = false
        // while playing the playhead is the clock's, so only the clip it is in matters; at rest, where it is
        snapshotFlow { vm.playing.let { playing -> Triple(clipAt(vm.playhead)?.id, playing, if (playing) 0L else vm.playhead) } }
            .distinctUntilChanged()
            .collectLatest { (id, playing, _) ->
                val view = lane.view ?: return@collectLatest
                val clip = run.firstOrNull { it.id == id }
                val stopping = wasPlaying && !playing
                wasPlaying = playing
                if (clip == null) {
                    onLive(false)
                    lane.clip = null
                    lane.player = null
                    runCatching { view.pause() }
                    return@collectLatest
                }
                try {
                    // a finger on the timeline: the engine draws what it passes, and the player parks once it rests
                    if (!playing && !stopping) {
                        onLive(false)
                        delay(250)
                    }
                    val parked = lane.player
                    val player = if (parked != null && lane.clip?.path == clip.path) {
                        parked
                    } else {
                        onLive(false)
                        lane.player = null
                        view.load(clip.path) { onLive(false) }.also { lane.player = it }
                    }
                    lane.clip = clip
                    if (playing) {
                        val have = runCatching { player.currentPosition * 1000L }.getOrDefault(Long.MIN_VALUE)
                        // parked where the playhead is, it starts at once
                        if (abs(have - wanted(clip)) > 80_000L) player.seek(wanted(clip) / 1000L)
                        view.start()
                    } else {
                        runCatching { view.pause() }
                        player.seek(wanted(clip) / 1000L)
                    }
                    onLive(true)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // the engine's picture carries on if the player cannot
                    android.util.Log.w("CapCraft", "native lane: ${e.message}")
                    onLive(false)
                    lane.player = null
                }
            }
    }
    // a player runs at its own pace, the clock at the sound's: put the picture right when they part
    LaunchedEffect(run) {
        while (isActive) {
            delay(400)
            val player = lane.player
            val clip = lane.clip
            if (player == null || clip == null || !vm.playing) continue
            val have = runCatching { player.currentPosition * 1000L }.getOrNull() ?: continue
            val want = wanted(clip)
            if (abs(have - want) > 300_000L) runCatching { player.seekTo((want / 1000L).coerceAtLeast(0L), MediaPlayer.SEEK_CLOSEST) }
        }
    }
    DisposableEffect(Unit) { onDispose { onLive(false) } }
}
