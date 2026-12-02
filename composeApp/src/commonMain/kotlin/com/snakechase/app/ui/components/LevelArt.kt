package com.snakechase.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap
import snakechase.composeapp.generated.resources.Res
import kotlin.coroutines.cancellation.CancellationException

/**
 * The five level paintings, loaded once for the whole app and shared by every screen that shows
 * them (menu cards, the arena, victory and game-over screens, share cards, the profile).
 *
 * Why not plain `painterResource`: on the web it fetches each image inside the composable that
 * asked for it and never retries, so a dropped request or a screen that closes mid-download left a
 * card blank. It also scales each bitmap up to the screen's pixel density, which on a 3x phone
 * turns one painting into ~45 MB of memory; five of them could exhaust the browser's WebAssembly
 * heap, so only the first one or two appeared. Here each painting is decoded once at its natural
 * size (~6 MB), in an app-wide scope no screen can cancel, and retried until it arrives.
 */
object LevelArt {
    const val COUNT = 5

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val bitmaps = MutableStateFlow<Map<Int, ImageBitmap>>(emptyMap())
    private var started = false

    /** Decoding a large painting is heavy; two at a time keeps phones and the browser responsive. */
    private val decodeSlots = Semaphore(2)

    /** The most recent loading failure, kept for diagnostics (tests report it). */
    internal var lastError: Throwable? = null
        private set

    /** Paintings loaded so far, keyed by level id (1..5). */
    val loaded: StateFlow<Map<Int, ImageBitmap>> = bitmaps.asStateFlow()

    /** Starts loading every painting, Level 1 first. Safe to call more than once. */
    fun preload() {
        if (started) return
        started = true
        for (id in 1..COUNT) scope.launch { loadUntilDone(id) }
    }

    @OptIn(ExperimentalResourceApi::class)
    private suspend fun loadUntilDone(levelId: Int) {
        var attempt = 0
        while (levelId !in bitmaps.value) {
            try {
                val bitmap = decodeSlots.withPermit { decode(levelArtPath(levelId)) }
                bitmaps.update { it + (levelId to bitmap) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                lastError = e
                // A failed fetch (flaky mobile data, offline for a moment) is tried again,
                // waiting a little longer each time: 0.5 s, 1 s, 2 s, ... up to 15 s.
                delay(retryDelayMs(attempt++))
            }
        }
    }

    // Res.readBytes reads the file directly. getDrawableResourceBytes would first ask the system
    // for the screen's density, which throws on a machine without a display (CI test runners).
    @OptIn(ExperimentalResourceApi::class)
    private suspend fun decode(path: String): ImageBitmap = Res.readBytes(path).decodeToImageBitmap()

    internal fun retryDelayMs(attempt: Int): Long = (500L shl attempt.coerceAtMost(5)).coerceAtMost(15_000L)
}

/** This level's painting once it has loaded, or null while it is still on its way. */
@Composable
fun rememberLevelArt(levelId: Int): ImageBitmap? {
    LevelArt.preload()
    return LevelArt.loaded.collectAsState().value[levelId.coerceIn(1, LevelArt.COUNT)]
}

/**
 * A level's painting, cropped to fill its box. Until it has loaded, a soft wash in the level's own
 * colours stands in, and the painting fades in over it when it arrives.
 */
@Composable
fun LevelArtImage(levelId: Int, modifier: Modifier = Modifier, alpha: Float = 1f) {
    val art = rememberLevelArt(levelId)
    val shown by animateFloatAsState(if (art != null) 1f else 0f, tween(450), label = "artFade")
    val look = levelLook(levelId)
    Box(modifier) {
        if (shown < 1f) {
            Box(
                Modifier.matchParentSize().graphicsLayer { this.alpha = alpha }.background(
                    Brush.verticalGradient(listOf(look.panel, look.shade)),
                ),
            )
        }
        if (art != null) {
            Image(
                bitmap = art,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().graphicsLayer { this.alpha = alpha * shown },
            )
        }
    }
}
