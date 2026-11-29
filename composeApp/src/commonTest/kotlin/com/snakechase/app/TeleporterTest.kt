package com.snakechase.app

import com.snakechase.app.domain.model.GamePhase
import com.snakechase.app.domain.model.GameState
import com.snakechase.app.domain.model.Obstacle
import com.snakechase.app.domain.model.Vec2
import com.snakechase.app.engine.GameEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Coming out of a teleporter the orb must not shoot off toward the cursor it left behind at the
 * other portal (play testing: it jolted almost to the middle of the arena).
 */
class TeleporterTest {
    private val portal = Obstacle.Teleporter(id = "t", posA = Vec2(120f, 120f), posB = Vec2(680f, 480f), radius = 26f)

    private fun enter(): Pair<GameState, GameEngine.EngineTickResult> {
        var s = GameEngine.startLevel(1, GameState()).copy(phase = GamePhase.PLAYING)
        s = s.copy(
            obstacles = listOf(portal),
            player = s.player.copy(position = Vec2(120f, 120f), targetPosition = Vec2(120f, 120f)),
            primarySnake = s.primarySnake?.copy(headPosition = Vec2(60f, 560f)),
        )
        val result = GameEngine.tick(s, Vec2(120f, 120f), 16L)
        return s to result
    }

    @Test
    fun goingThrough_comesOutAtRest_andReportsWhere() {
        val (_, result) = enter()
        val out = result.newState.player
        assertEquals(Vec2(680f, 480f), out.position)
        assertEquals(Vec2.ZERO, out.velocity)
        assertEquals(GameEngine.TELEPORT_SETTLE_MS, out.teleportSettleMs)
        assertEquals(Vec2(680f, 480f), assertNotNull(result.events.teleportedTo))
    }

    @Test
    fun withTheCursorLeftAtThePortal_theOrbDriftsInsteadOfDashing() {
        var s = enter().second.newState
        val exit = s.player.position
        // The mouse is still at the entry portal for half a second.
        repeat(30) {
            s = GameEngine.tick(s.copy(primarySnake = s.primarySnake?.copy(headPosition = Vec2(60f, 560f))), Vec2(120f, 120f), 16L).newState
        }
        val moved = s.player.position.distanceTo(exit)
        // At full speed (700/s) half a second would cover ~340 px; settling keeps it well under that.
        assertTrue(moved < 120f, "orb dashed $moved px back toward the old cursor")
        assertTrue(GameEngine.settleSpeedFactor(0L) == 1f && GameEngine.settleSpeedFactor(GameEngine.TELEPORT_SETTLE_MS) < 0.2f)
    }
}
