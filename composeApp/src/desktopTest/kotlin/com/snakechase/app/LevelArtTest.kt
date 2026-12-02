package com.snakechase.app

import com.snakechase.app.ui.components.LevelArt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/** The five level paintings load once, at their own size, for every screen to share. */
class LevelArtTest {
    @Test
    fun allFivePaintingsLoad_atTheirNaturalSize() = runBlocking {
        LevelArt.preload()
        val art = withTimeoutOrNull(20_000) { LevelArt.loaded.first { it.size == LevelArt.COUNT } }
            ?: fail("paintings did not load; last error: ${LevelArt.lastError}")

        assertEquals((1..5).toSet(), art.keys)
        art.forEach { (id, bitmap) ->
            // Not scaled up to the screen's density: a 3x screen would make each ~45 MB.
            assertTrue(bitmap.width in 1_000..1_700 && bitmap.height in 800..1_100, "level $id is ${bitmap.width}x${bitmap.height}")
        }
    }

    @Test
    fun failedDownloads_retryWithGrowingWaits_cappedAt15Seconds() {
        assertEquals(listOf(500L, 1_000L, 2_000L, 4_000L, 8_000L, 15_000L, 15_000L), (0..6).map(LevelArt::retryDelayMs))
    }
}
