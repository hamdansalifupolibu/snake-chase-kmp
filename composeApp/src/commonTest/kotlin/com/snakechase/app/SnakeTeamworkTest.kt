package com.snakechase.app

import com.snakechase.app.domain.model.PlayerOrb
import com.snakechase.app.domain.model.SnakeEntity
import com.snakechase.app.domain.model.SnakeRole
import com.snakechase.app.domain.model.Vec2
import com.snakechase.app.engine.ObstacleController
import com.snakechase.app.engine.SnakeAI
import com.snakechase.app.engine.Solid
import com.snakechase.app.levels.LevelRegistry
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Two snakes hunt as a team: they come at the orb from different sides instead of riding nose to
 * tail along the same path (play testing: "the two snakes are just following each other").
 */
class SnakeTeamworkTest {
    /**
     * Frames of the hunt (both snakes 150 px or more from the orb) in which one snake's head rides
     * along the other's body, and all hunting frames, in a world's last stage with all its cover.
     */
    private fun riding(levelId: Int, clockwise: Boolean, teamwork: Boolean): Pair<Int, Int> {
        val level = LevelRegistry.getById(levelId)
        val cfg = level.snakeConfig
        var obstacles = ObstacleController.initializeObstacles(level.obstacleConfig, level.subStages.lastIndex)
        var a = SnakeAI.createInitialSnake(SnakeRole.PRIMARY, Vec2(120f, 120f), cfg)
        var b = SnakeAI.createInitialSnake(SnakeRole.SPLIT, Vec2(150f, 110f), cfg)
        var together = 0
        var counted = 0
        var t = 20_000L
        val dir = if (clockwise) 1f else -1f
        fun rides(x: SnakeEntity, y: SnakeEntity) = y.segments.any { it.position.distanceTo(x.headPosition) < 34f }
        for (f in 0 until 1500) {
            val ang = dir * f * 0.004f * PI.toFloat()
            val pos = Vec2(400f + 250f * cos(ang), 300f + 190f * sin(ang))
            val orb = PlayerOrb(position = pos, targetPosition = pos)
            val solids = Solid.from(obstacles)
            a = SnakeAI.updateSnake(a, orb, cfg.personality, cfg.segmentSpacing, t, 1f / 60f, solids = solids, allies = if (teamwork) listOf(b) else emptyList())
            b = SnakeAI.updateSnake(b, orb, cfg.splitPersonality, cfg.segmentSpacing, t, 1f / 60f, solids = solids, allies = if (teamwork) listOf(a) else emptyList())
            obstacles = ObstacleController.updateObstacles(obstacles, 1f / 60f, 16L)
            t += 16L
            if (f < 60) continue
            if (a.headPosition.distanceTo(pos) > 150f && b.headPosition.distanceTo(pos) > 150f) {
                counted++
                if (rides(a, b) || rides(b, a)) together++
            }
        }
        return together to counted
    }

    private fun share(teamwork: Boolean): Float {
        val runs = listOf(4 to true, 4 to false, 2 to true, 2 to false).map { (lvl, cw) -> riding(lvl, cw, teamwork) }
        return runs.sumOf { it.first }.toFloat() / runs.sumOf { it.second }.coerceAtLeast(1)
    }

    @Test
    fun aSecondSnake_doesNotRideOnTheFirstOnesTail() {
        val alone = share(teamwork = false)
        val team = share(teamwork = true)
        println("TEAMWORK riding share: without=$alone with=$team")
        assertTrue(team < alone / 2f, "teamwork should at least halve the riding together ($team vs $alone)")
    }
}
