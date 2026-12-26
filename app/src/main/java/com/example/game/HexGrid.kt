package com.example.game

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Exact staggered hexagonal grid in normalized board coordinates:
 * - Board X spans [0.0f, 1.0f]
 * - Board Y starts at 0.0f (ceiling) and increases downward
 * - Even rows hold 10 big glossy bubbles, odd rows hold 9 staggered bubbles
 */
object HexGrid {
    const val COLS_EVEN = 10
    const val COLS_ODD = 9
    const val MAX_ROWS = 14
    const val DANGER_ROW = 11 // Bubbles reaching past this risk game over

    const val BUBBLE_RADIUS = 0.05f
    const val BUBBLE_DIAMETER = BUBBLE_RADIUS * 2f
    val ROW_STEP = (BUBBLE_RADIUS * sqrt(3.0)).toFloat() // ~0.0866f

    // Launcher position in normalized board units
    const val LAUNCHER_X = 0.5f
    const val LAUNCHER_Y = 1.24f

    fun maxCols(row: Int): Int = if (row % 2 == 0) COLS_EVEN else COLS_ODD

    fun isValid(row: Int, col: Int): Boolean =
        row in 0 until MAX_ROWS && col in 0 until maxCols(row)

    fun cellCenter(row: Int, col: Int): Pair<Float, Float> {
        val xOffset = if (row % 2 == 0) BUBBLE_RADIUS else BUBBLE_DIAMETER
        val x = xOffset + col * BUBBLE_DIAMETER
        val y = BUBBLE_RADIUS + row * ROW_STEP
        return x to y
    }

    fun neighbors(row: Int, col: Int): List<GridPos> {
        val offsets = if (row % 2 == 0) {
            listOf(
                0 to -1, 0 to 1,
                -1 to -1, -1 to 0,
                1 to -1, 1 to 0
            )
        } else {
            listOf(
                0 to -1, 0 to 1,
                -1 to 0, -1 to 1,
                1 to 0, 1 to 1
            )
        }
        return offsets.mapNotNull { (dr, dc) ->
            val nr = row + dr
            val nc = col + dc
            if (isValid(nr, nc)) GridPos(nr, nc) else null
        }
    }

    fun nearestEmptyCell(
        x: Float,
        y: Float,
        occupied: Set<GridPos>
    ): GridPos {
        val approxRow = ((y - BUBBLE_RADIUS) / ROW_STEP).roundToInt().coerceIn(0, MAX_ROWS - 1)
        var best: GridPos? = null
        var bestDist = Float.MAX_VALUE

        val searchRows = (max(0, approxRow - 2)..(approxRow + 2).coerceAtMost(MAX_ROWS - 1))
        for (r in searchRows) {
            val cols = maxCols(r)
            for (c in 0 until cols) {
                val pos = GridPos(r, c)
                if (pos in occupied) continue
                val (cx, cy) = cellCenter(r, c)
                val d = hypot(x - cx, y - cy)
                if (d < bestDist) {
                    bestDist = d
                    best = pos
                }
            }
        }
        if (best != null) return best

        // Full fallback scan
        for (r in 0 until MAX_ROWS) {
            for (c in 0 until maxCols(r)) {
                val pos = GridPos(r, c)
                if (pos in occupied) continue
                val (cx, cy) = cellCenter(r, c)
                val d = hypot(x - cx, y - cy)
                if (d < bestDist) {
                    bestDist = d
                    best = pos
                }
            }
        }
        return best ?: GridPos(0, 0)
    }

    fun findColorCluster(
        cellsByPos: Map<GridPos, BubbleCell>,
        startPos: GridPos,
        targetColor: BubbleColor
    ): Set<GridPos> {
        val visited = mutableSetOf<GridPos>()
        val queue = ArrayDeque<GridPos>()
        queue.add(startPos)
        visited.add(startPos)

        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (nb in neighbors(cur.row, cur.col)) {
                if (nb in visited) continue
                val cell = cellsByPos[nb] ?: continue
                if (cell.kind == BubbleKind.BOMB_HAZARD || cell.kind == BubbleKind.BARREL_HAZARD) continue
                if (cell.color == targetColor || cell.kind == BubbleKind.RAINBOW) {
                    visited.add(nb)
                    queue.add(nb)
                }
            }
        }
        return visited
    }

    fun findFloatingBubbles(cells: List<BubbleCell>): Set<GridPos> {
        if (cells.isEmpty()) return emptySet()
        val map = cells.associateBy { GridPos(it.row, it.col) }
        val anchored = mutableSetOf<GridPos>()
        val queue = ArrayDeque<GridPos>()

        // Any cell in row 0 is anchored to the ceiling
        cells.forEach { cell ->
            if (cell.row == 0) {
                val p = GridPos(cell.row, cell.col)
                anchored.add(p)
                queue.add(p)
            }
        }

        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (nb in neighbors(cur.row, cur.col)) {
                if (nb !in anchored && nb in map) {
                    anchored.add(nb)
                    queue.add(nb)
                }
            }
        }

        return map.keys - anchored
    }

    fun reflectOffBumper(
        px: Float,
        py: Float,
        vx: Float,
        vy: Float,
        bumper: WoodenBumper,
        radius: Float
    ): Pair<Float, Float>? {
        val dx = bumper.x2 - bumper.x1
        val dy = bumper.y2 - bumper.y1
        val lenSq = dx * dx + dy * dy
        if (lenSq < 1e-6f) return null

        val t = (((px - bumper.x1) * dx + (py - bumper.y1) * dy) / lenSq).coerceIn(0f, 1f)
        val closestX = bumper.x1 + t * dx
        val closestY = bumper.y1 + t * dy
        val distX = px - closestX
        val distY = py - closestY
        val dist = hypot(distX, distY)
        val minHit = radius + bumper.thicknessNorm * 0.5f

        if (dist < minHit && dist > 1e-5f) {
            val nx = distX / dist
            val ny = distY / dist
            val dot = vx * nx + vy * ny
            if (dot < 0f) {
                val rvx = vx - 2f * dot * nx
                val rvy = vy - 2f * dot * ny
                return rvx to rvy
            }
        }
        return null
    }

    data class AimResult(
        val points: List<Pair<Float, Float>>,
        val impactPoint: Pair<Float, Float>?,
        val snappedCell: GridPos?
    )

    /**
     * Exact raycast aiming preview supporting side walls AND wooden bumper bounces.
     */
    fun computeAimTrajectory(
        startX: Float,
        startY: Float,
        angleRad: Float,
        cells: List<BubbleCell>,
        bumpers: List<WoodenBumper>,
        maxPoints: Int = 34,
        maxBounces: Int = 3
    ): AimResult {
        var x = startX
        var y = startY
        var vx = kotlin.math.cos(angleRad)
        var vy = kotlin.math.sin(angleRad)
        if (vy > -0.14f) vy = -0.14f // clamp shallow horizontal shots
        val norm = hypot(vx, vy)
        vx /= norm
        vy /= norm

        val step = 0.011f
        val dotSpacing = 0.048f
        var distSinceDot = dotSpacing * 0.4f
        var bounces = 0

        val points = mutableListOf<Pair<Float, Float>>()
        val occupied = cells.map { GridPos(it.row, it.col) }.toSet()
        val cellCenters = cells.map { cellCenter(it.row, it.col) }
        val hitDist = BUBBLE_DIAMETER * 0.87f

        var impact: Pair<Float, Float>? = null
        var snap: GridPos? = null

        for (i in 0 until 260) {
            x += vx * step
            y += vy * step
            distSinceDot += step

            // Left / right walls
            if (x < BUBBLE_RADIUS) {
                x = BUBBLE_RADIUS
                vx = abs(vx)
                bounces++
                if (bounces > maxBounces) break
            } else if (x > 1f - BUBBLE_RADIUS) {
                x = 1f - BUBBLE_RADIUS
                vx = -abs(vx)
                bounces++
                if (bounces > maxBounces) break
            }

            // Wooden bumpers
            var bouncedBumper = false
            for (b in bumpers) {
                val refl = reflectOffBumper(x, y, vx, vy, b, BUBBLE_RADIUS * 0.82f)
                if (refl != null) {
                    vx = refl.first
                    vy = refl.second
                    x += vx * step * 1.6f
                    y += vy * step * 1.6f
                    bounces++
                    bouncedBumper = true
                    break
                }
            }
            if (bouncedBumper && bounces > maxBounces) break

            // Ceiling hit
            if (y <= BUBBLE_RADIUS) {
                y = BUBBLE_RADIUS
                impact = x to y
                snap = nearestEmptyCell(x, y, occupied)
                break
            }

            // Bubble hit
            var hitBubble = false
            for ((cx, cy) in cellCenters) {
                if (hypot(x - cx, y - cy) < hitDist) {
                    hitBubble = true
                    break
                }
            }
            if (hitBubble) {
                impact = x to y
                snap = nearestEmptyCell(x, y, occupied)
                break
            }

            if (distSinceDot >= dotSpacing && points.size < maxPoints) {
                points.add(x to y)
                distSinceDot = 0f
            }
        }

        return AimResult(points, impact, snap)
    }
}
