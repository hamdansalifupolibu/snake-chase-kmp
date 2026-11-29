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
    private val cfg = LevelRegistry.getById(4).snakeConfig

    /**
     * Share of the hunt (both snakes still 150 px or more from the orb) in which one snake's head
     * rides along the other's body, in Crystal Tundra's last stage with all its cover out.
     */
    private fun trailingShare(teamwork: Boolean): Float {
        val level = LevelRegistry.getById(4)
        var obstacles = ObstacleController.initializeObstacles(level.obstacleConfig, level.subStages.lastIndex)
        var a = SnakeAI.createInitialSnake(SnakeRole.PRIMARY, Vec2(120f, 120f), cfg)
        var b = SnakeAI.createInitialSnake(SnakeRole.SPLIT, Vec2(150f, 110f), cfg)
        var together = 0
        var counted = 0
        var t = 20_000L
        fun rides(x: SnakeEntity, y: SnakeEntity) = y.segments.any { it.position.distanceTo(x.headPosition) < 34f }
        for (f in 0 until 1500) {
            val ang = f * 0.004f * PI.toFloat()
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
        return if (counted == 0) 0f else together.toFloat() / counted
    }

    @Test
    fun aSecondSnake_doesNotRideOnTheFirstOnesTail() {
        val alone = trailingShare(teamwork = false)
        val team = trailingShare(teamwork = true)
        println("TEAMWORK trailing share: without=$alone with=$team")
        // Measured when this was written: about a third of the hunt without teamwork, under a tenth with it.
        assertTrue(team < 0.15f, "snakes rode together ${(team * 100).toInt()}% of the hunt")
        assertTrue(team < alone / 2f, "teamwork should at least halve the riding together ($team vs $alone)")
    }
}
