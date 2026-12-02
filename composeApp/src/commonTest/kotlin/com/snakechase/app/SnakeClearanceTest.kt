package com.snakechase.app

import com.snakechase.app.domain.model.GamePhase
import com.snakechase.app.domain.model.GameState
import com.snakechase.app.domain.model.Obstacle
import com.snakechase.app.domain.model.PlayerOrb
import com.snakechase.app.domain.model.SnakeMode
import com.snakechase.app.domain.model.SnakeRole
import com.snakechase.app.domain.model.Vec2
import com.snakechase.app.engine.GameEngine
import com.snakechase.app.engine.SnakeAI
import com.snakechase.app.engine.Solid
import com.snakechase.app.levels.LevelRegistry
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Snakes never pass through bars, blocks or the worlds' creatures (play testing found them
 * crossing the water world's jellyfish and spinning bar). They go around, unharmed.
 */
class SnakeClearanceTest {
    private val cfg = LevelRegistry.getById(2).snakeConfig

    @Test
    fun everyCreature_isSolidToSnakes() {
        val creatures = listOf(
            Obstacle.Shark(id = "s", position = Vec2(100f, 100f), velocity = Vec2.ZERO),
            Obstacle.Jellyfish(id = "j", position = Vec2(200f, 100f)),
            Obstacle.ForestProwler(id = "p", position = Vec2(300f, 100f)),
            Obstacle.Isopod(id = "i", position = Vec2(400f, 100f)),
        )
        assertEquals(4, Solid.from(creatures).size)
    }

    @Test
    fun aCreatureInTheWay_isWalkedAround() {
        val isopod = Solid.from(listOf(Obstacle.Isopod(id = "i", position = Vec2(400f, 300f), radius = 33f)))
        var snake = SnakeAI.createInitialSnake(SnakeRole.PRIMARY, Vec2(150f, 300f), cfg)
        val prey = Vec2(620f, 300f)
        val orb = PlayerOrb(position = prey, targetPosition = prey)
        var closest = Float.MAX_VALUE
        var worst = Float.MAX_VALUE
        var t = 20_000L
        repeat(600) {
            snake = SnakeAI.updateSnake(snake, orb, cfg.personality, cfg.segmentSpacing, t, 1f / 60f, solids = isopod)
            t += 16L
            closest = minOf(closest, snake.headPosition.distanceTo(prey))
            worst = minOf(worst, isopod[0].gap(snake.headPosition, snake.headRadius))
        }
        assertTrue(worst > -1.5f, "head went into the isopod (gap $worst)")
        assertTrue(closest < 60f, "snake should get around the isopod to the orb, got within $closest")
    }

    @Test
    fun aStunnedSnake_isShovedAsideByABar_notCutThrough() {
        // A snake lying across where a bar is about to be, stunned so it can't steer away.
        var snake = SnakeAI.createInitialSnake(SnakeRole.PRIMARY, Vec2(400f, 300f), cfg)
            .copy(stunRemainingMs = 1_000L, history = List(150) { i -> Vec2(400f - i * 1.5f, 300f) })
        val bar = listOf(Solid.Capsule(Vec2(330f, 220f), Vec2(330f, 380f), 7f))
        val orb = PlayerOrb(position = Vec2(700f, 500f))
        snake = SnakeAI.updateSnake(snake, orb, cfg.personality, cfg.segmentSpacing, 20_000L, 1f / 60f, solids = bar)
        assertTrue(snake.isStunned)
        snake.segments.forEach { seg ->
            assertTrue(bar[0].gap(seg.position, snake.bodyRadius) > -1f, "segment ${seg.position} still inside the bar")
        }
    }

    @Test
    fun aStunEndingMidFrame_isFullyOver() {
        // 8 ms of stun left, then a 16 ms frame: the snake must wake up, not stay "stunned".
        var snake = SnakeAI.createInitialSnake(SnakeRole.PRIMARY, Vec2(200f, 300f), cfg).copy(stunRemainingMs = 8L)
        val orb = PlayerOrb(position = Vec2(600f, 300f))
        snake = SnakeAI.updateSnake(snake, orb, cfg.personality, cfg.segmentSpacing, 20_000L, 0.016f)
        assertEquals(0L, snake.stunRemainingMs)
        assertTrue(!snake.isStunned)
        assertEquals(SnakeMode.CHASE, snake.mode)
    }

    /**
     * Every world's final stage (all obstacles out, both snakes hunting) for a while, with the orb
     * circling: no snake's head or body may ever pass into a bar, block or creature.
     */
    @Test
    fun inEveryWorld_snakesStayOutOfBarsBlocksAndCreatures() {
        for (levelId in 1..5) {
            val level = LevelRegistry.getById(levelId)
            val last = level.subStages.last()
            var s = GameEngine.startLevel(levelId, GameState()).copy(phase = GamePhase.PLAYING, godModeEnabled = true)
            s = s.copy(hud = s.hud.copy(currentSubStage = level.subStages.lastIndex - 1, survivalTimeMs = last.startAtMs - 50L))
            val frames = ((level.completionTimeMs - last.startAtMs - 1_000L).coerceAtMost(15_000L) / 16L).toInt()
            var worst = 0f
            var where = ""
            for (f in 0 until frames) {
                val a = f * 0.012f
                val aim = Vec2(400f + 230f * cos(a * PI.toFloat()), 300f + 170f * sin(a * PI.toFloat()))
                s = GameEngine.tick(s, aim, 16L).newState
                if (s.phase != GamePhase.PLAYING) break
                // The jump unlocks every obstacle at once, some on top of a snake; the next
                // frames push it clear. Measure from then on.
                if (f < 10) continue
                val solids = Solid.from(s.obstacles)
                for (snake in listOfNotNull(s.primarySnake, s.splitSnake) + s.extraSnakes) {
                    for (solid in solids) {
                        // How far each centre is from the solid's surface (< 0 = the centre is inside).
                        // Squeezed between two moving things a body may be pressed thin, but its
                        // centre must never cross into one: that is what passing through looks like.
                        val g = minOf(
                            solid.gap(snake.headPosition, 0f),
                            snake.segments.minOfOrNull { solid.gap(it.position, 0f) } ?: Float.MAX_VALUE,
                        )
                        if (g < worst) {
                            worst = g
                            val headGap = solid.gap(snake.headPosition, 0f)
                            where = "level $levelId frame $f, ${if (headGap <= g) "head" else "body"} " +
                                "${snake.headPosition} stunned=${snake.isStunned} in $solid, solids=${solids.size}"
                        }
                    }
                }
            }
            assertTrue(worst >= 0f, "a snake's centre went ${-worst} px into a solid ($where)")
        }
    }
}
