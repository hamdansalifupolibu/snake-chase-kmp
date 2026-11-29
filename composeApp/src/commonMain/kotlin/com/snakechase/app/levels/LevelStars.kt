package com.snakechase.app.levels

/**
 * Star rating for clearing a level. Clearing always earns at least one star;
 * scoring 70% of the level's target earns two, 90% earns three.
 * Each revive used on the way takes the top star off: three stars need a clean run,
 * one revive allows at most two, and two or more allow one.
 * Levels you haven't cleared have no stars at all.
 */
object LevelStars {
    const val TWO_STAR_PCT = 0.70f
    const val THREE_STAR_PCT = 0.90f

    fun forClear(score: Int, levelScoreMax: Int, revivesUsed: Int = 0): Int {
        val pct = if (levelScoreMax > 0) score.toFloat() / levelScoreMax else 1f
        val byScore = when {
            pct >= THREE_STAR_PCT -> 3
            pct >= TWO_STAR_PCT -> 2
            else -> 1
        }
        return byScore.coerceAtMost(maxFor(revivesUsed))
    }

    /** The most stars a run can earn after [revivesUsed] revives (never below one). */
    fun maxFor(revivesUsed: Int): Int = (3 - revivesUsed.coerceAtLeast(0)).coerceAtLeast(1)
}
