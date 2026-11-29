package com.snakechase.app.engine

import com.snakechase.app.domain.model.PlayerOrb
import com.snakechase.app.domain.model.SnakeEntity
import com.snakechase.app.domain.model.SnakeMode
import com.snakechase.app.domain.model.SnakeRole
import com.snakechase.app.domain.model.SnakeSegment
import com.snakechase.app.domain.model.Vec2
import com.snakechase.app.levels.SnakePersonalityConfig
import com.snakechase.app.levels.SnakeSetupConfig
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min

object SnakeAI {

    private fun rotateTo(current: Float, target: Float, maxStep: Float): Float {
        var diff = target - current
        while (diff > kotlin.math.PI) diff -= (2 * kotlin.math.PI).toFloat()
        while (diff < -kotlin.math.PI) diff += (2 * kotlin.math.PI).toFloat()
        return if (kotlin.math.abs(diff) <= maxStep) {
            target
        } else {
            current + kotlin.math.sign(diff) * maxStep
        }
    }

    /**
     * Initializes a fresh SnakeEntity.
     */
    fun createInitialSnake(
        role: SnakeRole,
        spawnPos: Vec2,
        config: SnakeSetupConfig,
        customSegmentCount: Int? = null,
    ): SnakeEntity {
        val personality = if (role == SnakeRole.PRIMARY) config.personality else config.splitPersonality
        val initialHistory = List(150) { spawnPos }
        val spacing = config.segmentSpacing.toInt().coerceAtLeast(1)
        val segmentCount = customSegmentCount ?: config.initialSegments
        val segments = (1..segmentCount).map { i ->
            SnakeSegment(
                position = spawnPos - Vec2(i * config.segmentSpacing, 0f),
                angle = 0f,
            )
        }
        val initialSpeed = personality.baseSpeed * personality.warmUpSpeedFactor
        return SnakeEntity(
            role = role,
            headPosition = spawnPos,
            segments = segments,
            headAngle = 0f,
            speed = initialSpeed,
            targetSpeed = personality.baseSpeed,
            mode = if (role == SnakeRole.PRIMARY) SnakeMode.CHASE else SnakeMode.FLANK,
            alertLevel = 0f,
            headRadius = config.headRadius,
            bodyRadius = config.headRadius * 0.88f,
            history = initialHistory,
            isVisible = true,
        )
    }

    /**
     * Updates snake head position, dynamic difficulty curves, and sinuous trailing body segments.
     */
    fun updateSnake(
        snake: SnakeEntity,
        player: PlayerOrb,
        config: SnakePersonalityConfig,
        segmentSpacing: Float,
        elapsedSurvivalTimeMs: Long,
        deltaTimeSec: Float,
        subStageSpeedMultiplier: Float = 1.0f,
        arenaSize: Vec2 = Vec2(800f, 600f),
        solids: List<Solid> = emptyList(),
        allies: List<SnakeEntity> = emptyList(),
    ): SnakeEntity {
        val survivalSec = elapsedSurvivalTimeMs / 1000f

        // 0. Handle Concussion Stun
        val deltaMs = (deltaTimeSec * 1000f).toLong()
        val newStunMs = max(0L, snake.stunRemainingMs - deltaMs)
        if (newStunMs > 0L) {
            // Stunned snakes don't move, but a bar still swinging round shoves them aside
            // rather than sweeping through them.
            return keepClear(
                snake.copy(
                    stunRemainingMs = newStunMs,
                    mode = SnakeMode.STUNNED,
                    speed = 0f,
                    alertLevel = 0.5f,
                ),
                solids,
                segmentSpacing,
                arenaSize,
            )
        }

        // 1. Dynamic Difficulty Speed Curve (Exact formula from main.js getSpeed(t))
        val warmUpSec = (config.warmUpDurationMs / 1000f).coerceAtLeast(0.1f)
        val warmupProgress = (survivalSec / warmUpSec).coerceIn(0f, 1f)
        val warmupFactor = config.warmUpSpeedFactor + (1f - config.warmUpSpeedFactor) * warmupProgress

        val baseCalculatedSpeed = min(config.maxSpeed, config.baseSpeed + survivalSec * config.speedScaling)
        val effectiveSpeed = baseCalculatedSpeed * warmupFactor * subStageSpeedMultiplier

        // 2. Dynamic Turn Rate Curve (Exact formula from main.js getTurnRate(t))
        val effectiveTurnRate = min(config.maxTurnRate, config.baseTurnRate + survivalSec * config.turnScaling)

        // 3. Determine Predictive Target Point
        val lookaheadSec = (config.lookaheadMs / 1000f).coerceIn(0f, 1.5f)
        val predictedPlayerPos = player.position + (player.velocity * lookaheadSec)

        // 4. Apply Flanking / Intercept Offset
        // The side offset fades out as the snake closes in: a fixed offset up close makes the aim
        // point swing around the orb with the snake, and the snake circles it forever. A snake that
        // was caught circling drops the flank and comes straight in.
        val nav = snake.nav
        val toPredicted = predictedPlayerPos - snake.headPosition
        val flankFade = ((toPredicted.length() - FLANK_FULL_STOP) / (FLANK_FULL_FROM - FLANK_FULL_STOP)).coerceIn(0f, 1f)
        val flank = if (nav.detourSec > 0f) 0f else config.flankOffsetPx * flankFade
        // Teamwork: a second snake doesn't trail the first. It aims past the orb, at the far side
        // from its partner, so the two close in from opposite directions (a pincer).
        val partner = if (snake.role == SnakeRole.PRIMARY) null else allies.minByOrNull { it.headPosition.distanceTo(predictedPlayerPos) }
        val pincer = partner?.let { p ->
            val fromPartner = predictedPlayerPos - p.headPosition
            if (fromPartner.lengthSquared() < 1f || nav.detourSec > 0f) null else fromPartner.normalized() * (PINCER_PX * flankFade)
        }
        val rawTarget = when {
            pincer != null -> predictedPlayerPos + pincer
            flank != 0f -> {
                val toPlayer = toPredicted.normalized()
                val perp = Vec2(-toPlayer.y, toPlayer.x)
                predictedPlayerPos + (perp * flank)
            }
            else -> predictedPlayerPos
        }.let { t ->
            // Spacing: heads that bunch up while still away from the orb push apart.
            if (toPredicted.length() < SPACING_NEAR_ORB) return@let t
            allies.fold(t) { acc, a ->
                val apart = snake.headPosition - a.headPosition
                val d = apart.length()
                if (d < 1f || d >= SPACING_PX) acc else acc + apart * ((SPACING_PX - d) * SPACING_PUSH / d)
            }
        }
        // Lookahead and flank offsets can project the aim point past a wall when the
        // player hugs an edge; aiming at an in-bounds point stops the snake overshooting.
        val wallMargin = snake.headRadius
        val finalTarget = Vec2(
            rawTarget.x.coerceIn(wallMargin, arenaSize.x - wallMargin),
            rawTarget.y.coerceIn(wallMargin, arenaSize.y - wallMargin),
        )

        // 4b. Cover in the way: follow a planned route instead of pushing at the obstacle.
        var navState = nav.copy(
            replanInSec = nav.replanInSec - deltaTimeSec,
            detourSec = max(0f, nav.detourSec - deltaTimeSec),
        )
        // A second snake routes around its partner's body too, so when the first snake takes one
        // way round the cover, the second takes another instead of following it nose to tail.
        val routeSolids = if (partner == null) {
            solids
        } else {
            solids + allies.flatMap { a -> a.segments.map { Solid.Capsule(it.position, it.position, a.bodyRadius) } }
        }
        val viewBlocked = solids.isNotEmpty() &&
            !SnakeNavigator.lineOfSight(snake.headPosition, finalTarget, snake.headRadius, routeSolids)
        val steerTarget = if (viewBlocked || navState.detourSec > 0f) {
            if (navState.path.isEmpty() || navState.replanInSec <= 0f) {
                navState = navState.copy(
                    path = SnakeNavigator.planPath(snake.headPosition, finalTarget, snake.headRadius + 2f, routeSolids, arenaSize),
                    replanInSec = REPLAN_EVERY_SEC,
                )
            }
            nextWaypoint(snake.headPosition, snake.headRadius, navState.path, routeSolids)
        } else {
            navState = navState.copy(path = emptyList())
            finalTarget
        }

        // 5. Steer Head towards Target with angular interpolation
        val desiredDir = steerTarget - snake.headPosition
        val probe = min(90f, max(snake.headRadius * 2f, desiredDir.length()))
        val desiredAngle = Solid.steer(
            snake.headPosition,
            snake.headRadius,
            atan2(desiredDir.y, desiredDir.x),
            snake.headAngle,
            probe,
            solids,
        )
        val maxTurn = effectiveTurnRate * deltaTimeSec
        val newAngle = rotateTo(snake.headAngle, desiredAngle, maxTurn)

        // 6. Advance Head Position
        val moveDir = Vec2.fromAngle(newAngle, 1f)
        val brake = if (!viewBlocked && nav.nearSec > NEAR_PATIENCE_SEC) {
            brakeForTurn(snake.headPosition, newAngle, player.position, effectiveSpeed, effectiveTurnRate)
        } else {
            1f
        }
        val freeHeadPos = snake.headPosition + (moveDir * effectiveSpeed * brake * deltaTimeSec)
        // 6a. Walls, bars and blocks are solid: push back out and glide along the surface.
        val (unboundedHeadPos, slideAngle) = Solid.resolve(snake.headPosition, freeHeadPos, snake.headRadius, solids)

        // 6b. Arena Wall Handling — clamp + slide.
        // The head never leaves the arena; if it hits a wall, the velocity component into
        // that wall is dropped so the snake glides along it (body follows via history).
        val minX = wallMargin
        val maxX = arenaSize.x - wallMargin
        val minY = wallMargin
        val maxY = arenaSize.y - wallMargin
        val newHeadPos = Vec2(
            unboundedHeadPos.x.coerceIn(minX, maxX),
            unboundedHeadPos.y.coerceIn(minY, maxY),
        )
        val hitX = newHeadPos.x != unboundedHeadPos.x
        val hitY = newHeadPos.y != unboundedHeadPos.y
        val finalAngle = when {
            hitX && hitY -> newAngle // Corner: keep turning toward target, it frees itself.
            hitX && moveDir.y != 0f -> atan2(moveDir.y, 0f) // Slide vertically.
            hitY && moveDir.x != 0f -> atan2(0f, moveDir.x) // Slide horizontally.
            slideAngle != null -> slideAngle
            else -> newAngle
        }

        // 7. Sinuous Breadcrumb History Queue (100% Matching Phaser history.unshift)
        val currentHistory = if (snake.history.isEmpty()) {
            List(150) { newHeadPos }
        } else {
            listOf(newHeadPos) + snake.history
        }.take(150)

        val updatedSegments = segmentsFrom(currentHistory, newHeadPos, snake.segments.size, segmentSpacing)

        // 8. Dynamic Alert Level (< 80px shifts head glow)
        val distToPlayer = newHeadPos.distanceTo(player.position)
        val alert = if (distToPlayer < 80f) (80f - distToPlayer) / 80f else 0f

        // 9. Circling check: count how far the head has turned since it last got clearly closer.
        // Close to a full turn with no progress means it is going round in circles, so it takes
        // the planned route straight at the orb for a while (no flank, route re-planned now).
        val mark = nav.progressMark + MARK_RELAX_PER_SEC * deltaTimeSec
        navState = navState.copy(nearSec = if (distToPlayer < NEAR_RANGE) nav.nearSec + deltaTimeSec else 0f)
        navState = if (distToPlayer < mark - PROGRESS_STEP) {
            navState.copy(turnSinceProgress = 0f, progressMark = distToPlayer)
        } else {
            val turned = navState.turnSinceProgress + wrap(finalAngle - snake.headAngle)
            if (abs(turned) >= CIRCLE_TURN) {
                navState.copy(turnSinceProgress = 0f, progressMark = distToPlayer, detourSec = DETOUR_SEC, replanInSec = 0f)
            } else {
                navState.copy(turnSinceProgress = turned, progressMark = mark)
            }
        }

        return keepClear(
            snake.copy(
                headPosition = newHeadPos,
                segments = updatedSegments,
                headAngle = finalAngle,
                speed = effectiveSpeed,
                alertLevel = alert,
                history = currentHistory,
                nav = navState,
                // A stun that ran out part-way through this frame is over: without clearing it the
                // leftover ms stuck, so the snake looked dazed forever and bars could never stun it again.
                stunRemainingMs = 0L,
                mode = if (snake.mode == SnakeMode.STUNNED) awakeMode(snake.role) else snake.mode,
            ),
            solids,
            segmentSpacing,
            arenaSize,
        )
    }

    /** The mode a snake hunts in when not stunned (as set in [createInitialSnake]). */
    private fun awakeMode(role: SnakeRole) = if (role == SnakeRole.PRIMARY) SnakeMode.CHASE else SnakeMode.FLANK

    /** Body segments laid along the head's trail, [segmentSpacing] trail points apart. */
    private fun segmentsFrom(history: List<Vec2>, head: Vec2, count: Int, segmentSpacing: Float): List<SnakeSegment> {
        val spacing = segmentSpacing.toInt().coerceAtLeast(1)
        return (0 until count).map { i ->
            val histIdx = minOf((i + 1) * spacing, history.size - 1)
            val segPos = history[histIdx]
            val prevPos = if (histIdx > 0) history[histIdx - 1] else head
            SnakeSegment(segPos, atan2(prevPos.y - segPos.y, prevPos.x - segPos.x))
        }
    }

    /**
     * Pushes the head and the body's trail out of any solid that has moved into them: a bar
     * swinging round, a block sliding past, a creature wandering by, or a whirlpool's drift. So a
     * snake never seems to pass through anything, even while it is stunned.
     */
    fun keepClear(snake: SnakeEntity, solids: List<Solid>, segmentSpacing: Float, arenaSize: Vec2): SnakeEntity {
        if (solids.isEmpty()) return snake
        fun inArena(p: Vec2, r: Float) = Vec2(p.x.coerceIn(r, arenaSize.x - r), p.y.coerceIn(r, arenaSize.y - r))
        val head = inArena(Solid.pushClear(snake.headPosition, snake.headRadius, solids), snake.headRadius)
        var moved = head != snake.headPosition
        val history = snake.history.mapIndexed { i, p ->
            val q = if (i == 0) head else inArena(Solid.pushClear(p, snake.bodyRadius, solids), snake.bodyRadius)
            if (q != p) moved = true
            q
        }
        if (!moved) return snake
        return snake.copy(
            headPosition = head,
            history = history,
            segments = if (history.isEmpty()) snake.segments else segmentsFrom(history, head, snake.segments.size, segmentSpacing),
        )
    }

    /** The farthest of the next few route points the head can reach in a straight line. */
    private fun nextWaypoint(head: Vec2, radius: Float, path: List<Vec2>, solids: List<Solid>): Vec2 {
        var start = 0
        while (start < path.lastIndex && path[start].distanceTo(head) < SnakeNavigator.CELL) start++
        var pick = path[start]
        for (i in start + 1..min(start + 3, path.lastIndex)) {
            if (SnakeNavigator.lineOfSight(head, path[i], radius, solids)) pick = path[i]
        }
        return pick
    }

    /**
     * Speed factor (0.55..1) that lets the snake make the turn onto [target]. Heading [angle] and
     * the target fix the one circle through both, of radius d / (2 sin θ); if that is tighter than
     * the snake can turn at full speed (speed / turnRate), it slows until it fits.
     */
    private fun brakeForTurn(head: Vec2, angle: Float, target: Vec2, speed: Float, turnRate: Float): Float {
        if (speed <= 0f || turnRate <= 0f) return 1f
        val to = target - head
        val d = to.length()
        if (d < 1f) return 1f
        val sinTheta = abs(kotlin.math.sin(wrap(atan2(to.y, to.x) - angle)))
        if (sinTheta < 0.05f) return 1f
        val needed = d / (2f * sinTheta)
        val canDo = speed / turnRate
        return if (needed >= canDo) 1f else max(MIN_BRAKE, needed / canDo)
    }

    private fun wrap(a: Float): Float {
        var d = a
        while (d > PI) d -= (2 * PI).toFloat()
        while (d < -PI) d += (2 * PI).toFloat()
        return d
    }

    /** Flank offset is full at this distance or more from the orb... */
    private const val FLANK_FULL_FROM = 300f

    /** ...and gone at this distance or less. */
    private const val FLANK_FULL_STOP = 70f
    private const val REPLAN_EVERY_SEC = 0.3f

    /** Turning this far (about 0.85 of a circle) without getting closer counts as circling. */
    private val CIRCLE_TURN = (1.7 * PI).toFloat()

    /** Getting this much closer counts as progress and resets the turn count. */
    private const val PROGRESS_STEP = 30f

    /** Lets the progress mark drift up, so an orb that runs away doesn't block progress forever. */
    private const val MARK_RELAX_PER_SEC = 20f
    private const val DETOUR_SEC = 2f

    /** Close to the orb means within this distance... */
    private const val NEAR_RANGE = 150f

    /** ...and after this long close by without a catch, the snake brakes into its turns. */
    private const val NEAR_PATIENCE_SEC = 1f

    /** Braking never goes below this share of full speed. */
    private const val MIN_BRAKE = 0.55f

    /** How far past the orb (away from its partner) a second snake aims, at full distance. */
    private const val PINCER_PX = 130f

    /** Partner heads closer than this push apart, while still [SPACING_NEAR_ORB] or more from the orb. */
    private const val SPACING_PX = 110f
    private const val SPACING_NEAR_ORB = 140f
    private const val SPACING_PUSH = 2f
}
