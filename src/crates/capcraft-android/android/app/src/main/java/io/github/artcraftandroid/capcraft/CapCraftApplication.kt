package io.github.artcraftandroid.capcraft

import android.app.Application
import android.content.ComponentCallbacks2
import android.system.Os
import io.github.artcraftandroid.capcraft.core.init
import io.github.artcraftandroid.capcraft.core.trimMemory
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class CapCraftApplication : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The engine, started once per process on a background thread. */
    val engine: Deferred<Result<Unit>> by lazy {
        scope.async {
            runCatching {
                // Rust's temporary folder and home on Android are not the app's own: point them at
                // it before the library first reads them.
                Os.setenv("TMPDIR", cacheDir.absolutePath, true)
                Os.setenv("HOME", filesDir.absolutePath, true)
                File(cacheDir, "exports").mkdirs()
                init(filesDir.absolutePath, cacheDir.absolutePath)
                NativeContext.start(this@CapCraftApplication)
                engineLoaded = true
            }
        }
    }

    @Volatile
    private var engineLoaded = false

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Every level the system raises while the editor is on screen, not
        // only the one that comes when the app is hidden: the running-low
        // levels are the ones a phone raises when the preview's memory is
        // too much, and the engine can give its pictures back before the
        // system kills the process for them.
        val wanted = level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE
        if (wanted && engineLoaded) {
            scope.launch { runCatching { trimMemory() } }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        if (engineLoaded) {
            scope.launch { runCatching { trimMemory() } }
        }
    }
}
