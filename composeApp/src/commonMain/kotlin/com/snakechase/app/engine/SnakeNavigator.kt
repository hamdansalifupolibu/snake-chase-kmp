package com.snakechase.app.engine

import com.snakechase.app.domain.model.Vec2
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Route planning for snakes. Local steering ([Solid.steer]) only looks a short way ahead, so an orb
 * tucked behind bars can make it swing back and forth around them forever. When the straight line
 * to the orb is blocked, the snake asks this planner for a way around: A* over a coarse grid of the
 * arena, then the route is shortened to the few corners that matter.
 */
object SnakeNavigator {
    /** Grid cell size in arena units: fine enough for the gaps between bars, cheap enough per frame. */
    const val CELL = 20f
    private val SQRT2 = sqrt(2f)

    /**
     * True when a circle of [clearance] can travel straight from [from] to [to] without touching a
     * solid. The last [clearance] of the line is not checked, so an orb pressed against a wall still
     * counts as reachable.
     */
    fun lineOfSight(from: Vec2, to: Vec2, clearance: Float, solids: List<Solid>): Boolean {
        if (solids.isEmpty()) return true
        val d = to - from
        val len = d.length()
        val reach = len - clearance
        if (reach <= 0f) return true
        val steps = ceil(reach / 8f).toInt()
        for (i in 1..steps) {
            val p = from + d * (reach * i / steps / len)
            if (solids.any { it.gap(p, clearance) < 0f }) return false
        }
        return true
    }

    /**
     * A route from [from] to [to] for a head of radius [clearance] that keeps clear of [solids] and
     * inside [arena]. Returns the corners to steer through, ending at [to]. If no route exists, it
     * returns just [to], so the snake falls back to steering straight at the orb.
     */
    fun planPath(from: Vec2, to: Vec2, clearance: Float, solids: List<Solid>, arena: Vec2): List<Vec2> {
        val cols = max(1, ceil(arena.x / CELL).toInt())
        val rows = max(1, ceil(arena.y / CELL).toInt())
        val n = cols * rows
        fun center(i: Int) = Vec2((i % cols + 0.5f) * CELL, (i / cols + 0.5f) * CELL)
        fun cellOf(p: Vec2) = (p.y / CELL).toInt().coerceIn(0, rows - 1) * cols + (p.x / CELL).toInt().coerceIn(0, cols - 1)

        val blocked = BooleanArray(n) { i ->
            val c = center(i)
            val outside = c.x < clearance || c.y < clearance || c.x > arena.x - clearance || c.y > arena.y - clearance
            outside || solids.any { it.gap(c, clearance) < 0f }
        }
        val start = cellOf(from)
        val goal = nearestFree(cellOf(to), cols, rows, blocked) ?: return listOf(to)
        if (start == goal) return listOf(to)

        val gx = goal % cols
        val gy = goal / cols
        fun heuristic(i: Int): Float {
            val dx = abs(i % cols - gx)
            val dy = abs(i / cols - gy)
            return (max(dx, dy) + (SQRT2 - 1f) * min(dx, dy)) * CELL
        }

        val g = FloatArray(n) { Float.MAX_VALUE }
        val cameFrom = IntArray(n) { -1 }
        val closed = BooleanArray(n)
        val open = MinHeap(n)
        g[start] = 0f
        open.push(start, heuristic(start))
        var found = false
        while (open.isNotEmpty()) {
            val cur = open.pop()
            if (closed[cur]) continue
            if (cur == goal) {
                found = true
                break
            }
            closed[cur] = true
            val cx = cur % cols
            val cy = cur / cols
            for (dy in -1..1) {
                for (dx in -1..1) {
                    if (dx == 0 && dy == 0) continue
                    val nx = cx + dx
                    val ny = cy + dy
                    if (nx !in 0 until cols || ny !in 0 until rows) continue
                    val next = ny * cols + nx
                    if (blocked[next] || closed[next]) continue
                    // No cutting corners: a diagonal step needs both side cells free.
                    if (dx != 0 && dy != 0 && (blocked[cy * cols + nx] || blocked[ny * cols + cx])) continue
                    val cost = g[cur] + if (dx != 0 && dy != 0) SQRT2 * CELL else CELL
                    if (cost < g[next]) {
                        g[next] = cost
                        cameFrom[next] = cur
                        open.push(next, cost + heuristic(next))
                    }
                }
            }
        }
        if (!found) return listOf(to)

        val cells = ArrayList<Vec2>()
        var at = goal
        while (at != start && at != -1) {
            cells.add(center(at))
            at = cameFrom[at]
        }
        cells.reverse()
        cells[cells.lastIndex] = to
        return shorten(from, cells, clearance, solids)
    }

    /** Keeps only the corners: from each point, jump to the farthest later point in plain sight. */
    private fun shorten(from: Vec2, points: List<Vec2>, clearance: Float, solids: List<Solid>): List<Vec2> {
        val out = ArrayList<Vec2>()
        var anchor = from
        var i = 0
        // Slightly thinner test than the grid used, so grid rounding doesn't keep extra corners.
        val c = clearance * 0.9f
        while (i < points.size) {
            var j = points.lastIndex
            while (j > i && !lineOfSight(anchor, points[j], c, solids)) j--
            out.add(points[j])
            anchor = points[j]
            i = j + 1
        }
        return out
    }

    /** The free cell nearest to [cell] (the orb may sit closer to a wall than a snake head fits). */
    private fun nearestFree(cell: Int, cols: Int, rows: Int, blocked: BooleanArray): Int? {
        if (!blocked[cell]) return cell
        val cx = cell % cols
        val cy = cell / cols
        for (ring in 1..4) {
            var best: Int? = null
            var bestD = Int.MAX_VALUE
            for (y in cy - ring..cy + ring) {
                for (x in cx - ring..cx + ring) {
                    if (x !in 0 until cols || y !in 0 until rows) continue
                    val i = y * cols + x
                    if (blocked[i]) continue
                    val d = (x - cx) * (x - cx) + (y - cy) * (y - cy)
                    if (d < bestD) {
                        bestD = d
                        best = i
                    }
                }
            }
            if (best != null) return best
        }
        return null
    }

    /** A small binary min-heap of grid cells keyed by score (common code has no PriorityQueue). */
    private class MinHeap(capacity: Int) {
        private var nodes = IntArray(capacity)
        private var keys = FloatArray(capacity)
        private var size = 0

        fun isNotEmpty() = size > 0

        fun push(node: Int, key: Float) {
            if (size == nodes.size) {
                nodes = nodes.copyOf(size * 2)
                keys = keys.copyOf(size * 2)
            }
            var i = size++
            nodes[i] = node
            keys[i] = key
            while (i > 0) {
                val parent = (i - 1) / 2
                if (keys[parent] <= keys[i]) break
                swap(i, parent)
                i = parent
            }
        }

        fun pop(): Int {
            val top = nodes[0]
            size--
            if (size > 0) {
                nodes[0] = nodes[size]
                keys[0] = keys[size]
                var i = 0
                while (true) {
                    val l = 2 * i + 1
                    val r = l + 1
                    var smallest = i
                    if (l < size && keys[l] < keys[smallest]) smallest = l
                    if (r < size && keys[r] < keys[smallest]) smallest = r
                    if (smallest == i) break
                    swap(i, smallest)
                    i = smallest
                }
            }
            return top
        }

        private fun swap(a: Int, b: Int) {
            val n = nodes[a]
            nodes[a] = nodes[b]
            nodes[b] = n
            val k = keys[a]
            keys[a] = keys[b]
            keys[b] = k
        }
    }
}
