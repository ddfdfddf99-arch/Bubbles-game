package com.example

import com.example.game.BubbleCell
import com.example.game.BubbleColor
import com.example.game.BubbleKind
import com.example.game.GridPos
import com.example.game.HexGrid
import com.example.game.LevelGenerator
import com.example.game.ObjectiveType
import com.example.game.WoodenBumper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HexGridAndLevelsTest {

    @Test
    fun millionLevelsAreValidAndBalanced() {
        assertEquals(1_000_000, LevelGenerator.MAX_LEVEL)
        val samples = (1..100).toList() + listOf(
            101, 500, 999, 1_000, 1_001, 5_000, 10_000, 50_000,
            100_000, 100_001, 500_000, 999_999, 1_000_000
        )
        for (lvl in samples) {
            val cfg = LevelGenerator.getLevel(lvl)
            assertEquals("Level number mismatch", lvl, cfg.levelNumber)
            assertTrue("Level $lvl has no bubbles", cfg.initialBubbles.isNotEmpty())
            assertTrue("Level $lvl has invalid moves", cfg.movesLimit >= 20)
            assertTrue("Level $lvl needs colors", cfg.colors.size in 3..5)
            assertTrue("Level $lvl targetCount must be positive", cfg.targetCount > 0)

            val seen = mutableSetOf<GridPos>()
            cfg.initialBubbles.forEach { cell ->
                assertTrue("Level $lvl invalid cell (${cell.row},${cell.col})", HexGrid.isValid(cell.row, cell.col))
                assertTrue("Level $lvl duplicate cell (${cell.row},${cell.col})", seen.add(GridPos(cell.row, cell.col)))
            }

            when (cfg.objectiveType) {
                ObjectiveType.RESCUE_CHICKS -> {
                    assertEquals(cfg.targetCount, cfg.initialBubbles.count { it.kind == BubbleKind.CHICK })
                }
                ObjectiveType.COLLECT_EGGS -> {
                    assertEquals(cfg.targetCount, cfg.initialBubbles.count { it.kind == BubbleKind.EGG })
                }
                ObjectiveType.CLEAR_ALL -> {
                    assertTrue(cfg.initialBubbles.size >= cfg.targetCount)
                }
            }
        }
    }

    @Test
    fun bfsColorClusterMatchesThreeConnected() {
        val cells = listOf(
            BubbleCell(0, 0, BubbleColor.RED),
            BubbleCell(0, 1, BubbleColor.RED),
            BubbleCell(1, 0, BubbleColor.RED),
            BubbleCell(0, 2, BubbleColor.BLUE),
        )
        val map = cells.associateBy { GridPos(it.row, it.col) }
        val cluster = HexGrid.findColorCluster(map, GridPos(0, 0), BubbleColor.RED)
        assertEquals(3, cluster.size)
        assertFalse(GridPos(0, 2) in cluster)
    }

    @Test
    fun floatingBubblesAreDetachedWhenUnanchored() {
        val cells = listOf(
            BubbleCell(0, 0, BubbleColor.BLUE),
            BubbleCell(1, 0, BubbleColor.GREEN), // anchored via (0,0)
            BubbleCell(4, 4, BubbleColor.RED),   // floating!
            BubbleCell(4, 5, BubbleColor.RED),   // floating!
        )
        val floating = HexGrid.findFloatingBubbles(cells)
        assertEquals(setOf(GridPos(4, 4), GridPos(4, 5)), floating)
    }

    @Test
    fun aimingRaycastFindsImpactAndReflectsOffWall() {
        val cells = listOf(
            BubbleCell(0, 4, BubbleColor.YELLOW),
            BubbleCell(0, 5, BubbleColor.YELLOW),
            BubbleCell(1, 4, BubbleColor.YELLOW),
        )
        val result = HexGrid.computeAimTrajectory(
            startX = HexGrid.LAUNCHER_X,
            startY = HexGrid.LAUNCHER_Y,
            angleRad = (-Math.PI / 2.0).toFloat(),
            cells = cells,
            bumpers = emptyList()
        )
        assertTrue(result.points.isNotEmpty())
        assertNotNull(result.impactPoint)
        assertNotNull(result.snappedCell)

        // Bumper bounce check
        val bumper = WoodenBumper(0.2f, 0.7f, 0.8f, 0.7f)
        val refl = HexGrid.reflectOffBumper(0.5f, 0.74f, 0.2f, -1.0f, bumper, 0.05f)
        assertNotNull("Expected downward reflection off horizontal bumper", refl)
        assertTrue(refl!!.second > 0f)
    }

    @Test
    fun goldenAndStarBubblesAndBonusWavesAutoSpawn() {
        assertTrue(com.example.game.GameSettings().autoNextLevel)
        // Level 1 has a Golden bubble to introduce the mechanic
        assertTrue(LevelGenerator.getLevel(1).initialBubbles.any { it.kind == BubbleKind.GOLDEN })
        // Level 2 has Golden, Star, and an automatic Bonus Wave
        val lvl2 = LevelGenerator.getLevel(2)
        assertTrue(lvl2.initialBubbles.any { it.kind == BubbleKind.GOLDEN })
        assertTrue(lvl2.initialBubbles.any { it.kind == BubbleKind.STAR })
        assertEquals(1, lvl2.bonusWaves)
        // Level 3 has both Golden and Star
        val lvl3 = LevelGenerator.getLevel(3)
        assertTrue(lvl3.initialBubbles.any { it.kind == BubbleKind.GOLDEN })
        assertTrue(lvl3.initialBubbles.any { it.kind == BubbleKind.STAR })
        // Levels 6..20 all have Golden & Star, with even levels getting bonusWaves = 1
        for (lvl in 6..20) {
            val cfg = LevelGenerator.getLevel(lvl)
            assertTrue("Level $lvl should have a GOLDEN bubble", cfg.initialBubbles.any { it.kind == BubbleKind.GOLDEN })
            assertTrue("Level $lvl should have a STAR bubble", cfg.initialBubbles.any { it.kind == BubbleKind.STAR })
            assertEquals("Level $lvl bonusWaves", if (lvl % 2 == 0) 1 else 0, cfg.bonusWaves)
        }
    }
}
