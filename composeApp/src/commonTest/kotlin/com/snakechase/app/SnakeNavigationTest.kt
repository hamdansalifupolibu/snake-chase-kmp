package com.snakechase.app

import com.snakechase.app.domain.model.PlayerOrb
import com.snakechase.app.domain.model.Rect
import com.snakechase.app.domain.model.SnakeRole
import com.snakechase.app.domain.model.Vec2
import com.snakechase.app.engine.ObstacleController
import com.snakechase.app.engine.SnakeAI
import com.snakechase.app.engine.SnakeNavigator
import com.snakechase.app.engine.Solid
import com.snakechase.app.levels.LevelRegistry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Snakes must find their way to an orb hiding behind cover, not circle the bars around it.
 * (Found in play testing: on Neon Grove, hiding between the spinning bar and the two log bars left
 * both snakes going round in circles.)
 */
class SnakeNavigationTest {
    private val grove = LevelRegistry.getById(2)
    private val arena = Vec2(800f, 600f)

    /** Seconds until a snake reaches a still orb at [spot] on Neon Grove, or null if it never does. */
    private fun secondsToCatch(spot: Vec2, role: SnakeRole, start: Vec2, maxSec: Float = 10f): Float? {
        val cfg = grove.snakeConfig
        val personality = if (role == SnakeRole.PRIMARY) cfg.personality else cfg.splitPersonality
        var obstacles = ObstacleController.initializeObstacles(grove.obstacleConfig, 5)
        var snake = SnakeAI.createInitialSnake(role, start, cfg)
        val orb = PlayerOrb(position = spot, targetPosition = spot)
        val dt = 1f / 60f
        var t = 20_000L
        repeat((maxSec / dt).toInt()) { frame ->
            snake = SnakeAI.updateSnake(snake, orb, personality, cfg.segmentSpacing, t, dt, arenaSize = arena, solids = Solid.from(obstacles))
            obstacles = ObstacleController.updateObstacles(obstacles, dt, 16L)
            if (snake.headPosition.distanceTo(spot) - snake.headRadius < 12f) return frame * dt
            t += 16L
        }
        return null
    }

    @Test
    fun bothGroveSnakes_reachAnOrbHidingBetweenTheBars() {
        // Hiding spots around the two log bars and the spinning bar, approached from three corners.
        val spots = listOf(Vec2(420f, 220f), Vec2(545f, 215f), Vec2(470f, 115f), Vec2(560f, 335f), Vec2(230f, 220f))
        val starts = listOf(Vec2(100f, 100f), Vec2(700f, 520f), Vec2(120f, 520f))
        val misses = mutableListOf<String>()
        for (spot in spots) {
            for (role in SnakeRole.entries) {
                for (start in starts) {
                    if (secondsToCatch(spot, role, start) == null) misses += "$role from $start to $spot"
                }
            }
        }
        assertTrue(misses.isEmpty(), "snakes never reached the hiding orb (circling?): $misses")
    }

    @Test
    fun aFlankingSnake_closesInInsteadOfOrbiting() {
        // Neon Grove's snakes aim ~140 px to one side; up close that offset must fade out.
        val cfg = grove.snakeConfig
        var snake = SnakeAI.createInitialSnake(SnakeRole.PRIMARY, Vec2(100f, 100f), cfg)
        val spot = Vec2(400f, 300f)
        val orb = PlayerOrb(position = spot, targetPosition = spot)
        var caught = false
        var t = 20_000L
        repeat(360) {
            snake = SnakeAI.updateSnake(snake, orb, cfg.personality, cfg.segmentSpacing, t, 1f / 60f, arenaSize = arena)
            if (snake.headPosition.distanceTo(spot) - snake.headRadius < 12f) caught = true
            t += 16L
        }
        assertTrue(caught, "a flanking snake should reach a still orb in open ground within 6 s")
    }

    @Test
    fun planPath_goesAroundAWallAndEndsAtTheTarget() {
        val wall = Solid.Box(Rect(380f, 100f, 40f, 400f))
        val from = Vec2(200f, 300f)
        val to = Vec2(600f, 300f)
        val path = SnakeNavigator.planPath(from, to, 16f, listOf(wall), arena)
        assertEquals(to, path.last())
        assertTrue(path.size >= 2, "a wall in the way needs at least one corner, got $path")
        var prev = from
        for (p in path) {
            assertTrue(SnakeNavigator.lineOfSight(prev, p, 14f, listOf(wall)), "leg $prev -> $p cuts through the wall")
            prev = p
        }
    }

    @Test
    fun lineOfSight_seesPastOpenGroundButNotThroughABar() {
        val bar = Solid.Capsule(Vec2(400f, 200f), Vec2(400f, 400f), 7f)
        assertTrue(SnakeNavigator.lineOfSight(Vec2(100f, 100f), Vec2(700f, 100f), 16f, listOf(bar)))
        assertTrue(!SnakeNavigator.lineOfSight(Vec2(100f, 300f), Vec2(700f, 300f), 16f, listOf(bar)))
    }
}
