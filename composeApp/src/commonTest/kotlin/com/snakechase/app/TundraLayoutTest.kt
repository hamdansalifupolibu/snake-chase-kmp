package com.snakechase.app

import com.snakechase.app.domain.model.Difficulty
import com.snakechase.app.domain.model.Obstacle
import com.snakechase.app.engine.ObstacleController
import com.snakechase.app.levels.LevelRegistry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Crystal Tundra's layout, as tuned in play testing. */
class TundraLayoutTest {
    private val tundra = LevelRegistry.getById(4)

    @Test
    fun theTopAndBottomIsopods_setOffInOppositeDirections() {
        val isopods = ObstacleController.initializeObstacles(tundra.obstacleConfig, 1).filterIsInstance<Obstacle.Isopod>()
        val top = isopods.first { it.id == "isopod_ne" }
        val bottom = isopods.first { it.id == "isopod_south" }
        assertTrue(top.position.y < bottom.position.y, "isopod_ne walks the top, isopod_south the bottom")
        val topDx = top.patrolPoints[1].x - top.patrolPoints[0].x
        val bottomDx = bottom.patrolPoints[1].x - bottom.patrolPoints[0].x
        assertTrue(top.position.x > 400f && topDx < 0f, "the top one starts on the right, walking left")
        assertTrue(bottom.position.x < 400f && bottomDx > 0f, "the bottom one starts on the left, walking right")
    }

    @Test
    fun easyTundra_isLighterInItsLastStages_butKeepsEveryKind() {
        val lastStage = tundra.subStages.lastIndex
        val easy = ObstacleController.initializeObstacles(tundra.obstacleConfig, lastStage, difficulty = Difficulty.EASY, levelId = 4)
        val hard = ObstacleController.initializeObstacles(tundra.obstacleConfig, lastStage, difficulty = Difficulty.HARD, levelId = 4)
        assertTrue(easy.size <= 6, "Easy's final Tundra stage has ${easy.size} obstacles: ${easy.map { it.id }}")
        assertEquals(1, easy.count { it is Obstacle.Isopod }, "one frostling on Easy")
        assertEquals(1, easy.count { it is Obstacle.FallingEmber }, "one icicle drop on Easy")
        assertEquals(hard.map { it::class }.toSet(), easy.map { it::class }.toSet(), "every kind still appears")
    }

    @Test
    fun theCrackedIceRectangle_isGone() {
        val all = ObstacleController.initializeObstacles(tundra.obstacleConfig, tundra.subStages.lastIndex)
        assertTrue(all.none { it is Obstacle.DangerZone }, "no thin-ice danger zone on the Tundra")
    }
}
