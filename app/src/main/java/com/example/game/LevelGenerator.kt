package com.example.game

import kotlin.random.Random

/**
 * Generates 1,000,000 (1 million) distinct, deterministic, playable Bubble Shooter levels:
 * - Level 1: Easy Tutorial
 * - Levels 2..10: Easy
 * - Levels 11..25: Medium
 * - Levels 26..50: Challenging
 * - Levels 51..75: Hard
 * - Levels 76..100: Expert
 * - Levels 101..1,000: Master
 * - Levels 1,001..100,000: Champion
 * - Levels 100,001..1,000,000: Legend
 */
object LevelGenerator {
    const val MAX_LEVEL = 1_000_000

    private const val MAX_CACHE_ENTRIES = 16
    private val levelCache = object : LinkedHashMap<Int, LevelConfig>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, LevelConfig>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    @Synchronized
    fun getLevel(levelNumber: Int): LevelConfig {
        val clamped = levelNumber.coerceIn(1, MAX_LEVEL)
        return levelCache.getOrPut(clamped) { generateLevel(clamped) }
    }

    private fun generateLevel(level: Int): LevelConfig {
        val tier = LevelTier.forLevel(level)
        val rng = Random(level.toLong() * 9187L + 421L)

        // Level 1: Friendly, super-fun tutorial level
        if (level == 1) {
            return buildTutorialLevel()
        }

        // Level 2: Showcases egg cracking + wooden bumper trick shot like reference Image 1
        if (level == 2) {
            return buildEggShowcaseLevel()
        }

        // Level 3: Showcases chick rescue pods + bomb & barrel like reference Image 2
        if (level == 3) {
            return buildChickShowcaseLevel()
        }

        val colorsCount = when (tier) {
            LevelTier.TUTORIAL -> 3
            LevelTier.EASY -> if (level <= 6) 3 else 4
            LevelTier.MEDIUM -> 4
            LevelTier.CHALLENGING,
            LevelTier.HARD,
            LevelTier.EXPERT,
            LevelTier.MASTER,
            LevelTier.CHAMPION,
            LevelTier.LEGEND -> 5
        }
        val paletteOrder = listOf(
            BubbleColor.BLUE, BubbleColor.GREEN, BubbleColor.RED, BubbleColor.YELLOW, BubbleColor.PURPLE
        )
        val colors = paletteOrder.shuffled(Random(level.toLong() * 131L)).take(colorsCount)

        val objectiveType = when {
            level % 3 == 0 -> ObjectiveType.RESCUE_CHICKS
            level % 3 == 2 -> ObjectiveType.COLLECT_EGGS
            else -> ObjectiveType.CLEAR_ALL
        }

        val rows = when (tier) {
            LevelTier.TUTORIAL -> 4
            LevelTier.EASY -> (4 + (level % 2)).coerceAtMost(5)
            LevelTier.MEDIUM -> (5 + (level % 2)).coerceAtMost(6)
            LevelTier.CHALLENGING -> (6 + (level % 2)).coerceAtMost(7)
            LevelTier.HARD -> (6 + (level % 3)).coerceAtMost(8)
            LevelTier.EXPERT -> (7 + (level % 2)).coerceAtMost(8)
            LevelTier.MASTER, LevelTier.CHAMPION -> (7 + (level % 2)).coerceAtMost(8)
            LevelTier.LEGEND -> 8
        }

        val patternIndex = level % 8
        val cells = mutableListOf<BubbleCell>()

        for (r in 0 until rows) {
            val cols = HexGrid.maxCols(r)
            for (c in 0 until cols) {
                val keep = when (patternIndex) {
                    0 -> true // solid wall
                    1 -> !(r >= rows - 2 && (c == 0 || c == cols - 1)) // rounded arch
                    2 -> (c + r) % 2 == 0 || r <= 2 // checkerboard overhang
                    3 -> c in (r / 2)..(cols - 1 - r / 2) // inverted pyramid
                    4 -> c != cols / 2 || r <= 1 // twin towers
                    5 -> absFromCenter(c, cols) >= (if (r in 2..3) 1 else 0) // ring hole
                    6 -> (r % 2 == 0) || c !in listOf(2, cols - 3) // pillars
                    else -> r <= 1 || rng.nextFloat() < 0.84f // organic cluster
                }
                if (!keep) continue

                // Cluster same colors organically so players can make satisfying matches!
                val color = when {
                    level % 5 == 0 -> colors[(r / 2 + c / 2) % colors.size]
                    level % 4 == 1 -> colors[(c / 3 + r) % colors.size]
                    level % 3 == 0 -> colors[(absFromCenter(c, cols) + r) % colors.size]
                    else -> {
                        val clusterKey = (c / 2) + r * 2
                        colors[(clusterKey + rng.nextInt(if (tier == LevelTier.EXPERT) 3 else 2)) % colors.size]
                    }
                }
                cells.add(BubbleCell(r, c, color, BubbleKind.NORMAL, wobblePhase = (r * 0.7f + c * 0.4f)))
            }
        }

        // Inject Eggs for COLLECT_EGGS levels
        if (objectiveType == ObjectiveType.COLLECT_EGGS) {
            val eggCount = when (tier) {
                LevelTier.EASY -> 4
                LevelTier.MEDIUM -> 6
                LevelTier.CHALLENGING -> 7
                LevelTier.HARD -> 8
                LevelTier.EXPERT -> 9
                else -> 4
            }.coerceAtMost(cells.size / 3)

            val candidateIndices = cells.indices.filter { cells[it].row <= 1 }.ifEmpty { cells.indices.toList() }
            val chosen = candidateIndices.shuffled(rng).take(eggCount).toSet()
            chosen.forEach { idx ->
                cells[idx] = cells[idx].copy(kind = BubbleKind.EGG)
            }
            // If not enough on top rows, add from row 2
            var currentEggs = cells.count { it.kind == BubbleKind.EGG }
            if (currentEggs < eggCount) {
                for (i in cells.indices) {
                    if (currentEggs >= eggCount) break
                    if (cells[i].kind == BubbleKind.NORMAL && cells[i].row == 2) {
                        cells[i] = cells[i].copy(kind = BubbleKind.EGG)
                        currentEggs++
                    }
                }
            }
        }

        // Inject Chicks for RESCUE_CHICKS levels
        if (objectiveType == ObjectiveType.RESCUE_CHICKS) {
            val chickCount = when (tier) {
                LevelTier.EASY -> 2
                LevelTier.MEDIUM -> 3
                LevelTier.CHALLENGING -> 4
                LevelTier.HARD -> 5
                LevelTier.EXPERT -> 6
                else -> 2
            }.coerceAtMost(cells.size / 4)

            val chosenSpots = cells.indices
                .filter { cells[it].row in 1..(rows - 2) && cells[it].col in 1..(HexGrid.maxCols(cells[it].row) - 2) }
                .shuffled(rng)
                .take(chickCount)

            chosenSpots.forEach { idx ->
                cells[idx] = cells[idx].copy(kind = BubbleKind.CHICK)
            }
        }

        // Inject exciting Bomb hazards & Powder Barrels on higher levels
        if (level >= 8 && cells.size > 20) {
            val bombCount = when {
                level >= 76 -> 3
                level >= 40 -> 2
                else -> 1
            }
            val normalIndices = cells.indices.filter { cells[it].kind == BubbleKind.NORMAL && cells[it].row >= 1 }
            normalIndices.shuffled(rng).take(bombCount).forEach { idx ->
                cells[idx] = cells[idx].copy(kind = BubbleKind.BOMB_HAZARD)
            }
        }

        if (level >= 15 && level % 2 == 1 && cells.size > 24) {
            val barrelCount = if (level >= 60) 2 else 1
            val normalIndices = cells.indices.filter { cells[it].kind == BubbleKind.NORMAL && cells[it].row >= 2 }
            normalIndices.shuffled(rng).take(barrelCount).forEach { idx ->
                cells[idx] = cells[idx].copy(kind = BubbleKind.BARREL_HAZARD)
            }
        }

        // Automatically inject Golden Point & Star Bonus bubbles so every 1-2 levels feel extra rewarding!
        val goldenCount = when {
            level >= 30 -> 3
            level >= 10 -> 2
            else -> 1
        }
        val starCount = when {
            level >= 25 -> 2
            level % 2 == 1 || level >= 6 -> 1
            else -> 0
        }
        val goldCandidates = cells.indices.filter { cells[it].kind == BubbleKind.NORMAL && cells[it].row in 1..(rows - 1) }
        val chosenGold = goldCandidates.shuffled(rng).take(goldenCount)
        chosenGold.forEach { idx ->
            cells[idx] = cells[idx].copy(kind = BubbleKind.GOLDEN)
        }
        val starCandidates = cells.indices.filter { cells[it].kind == BubbleKind.NORMAL && cells[it].row in 1..(rows - 1) }
        starCandidates.shuffled(rng).take(starCount).forEach { idx ->
            cells[idx] = cells[idx].copy(kind = BubbleKind.STAR)
        }

        // Automatic mid-level fresh bonus wave on every 2nd level (gives +6 moves + Golden & Star bubbles!)
        val bonusWaves = if (level >= 2 && level % 2 == 0) 1 else 0

        // Automatically inject Golden Point & Star Bonus bubbles so every 1-2 levels feel extra rewarding!
        val goldenCount = when {
            level >= 30 -> 3
            level >= 10 -> 2
            else -> 1
        }
        val starCount = when {
            level >= 25 -> 2
            level % 2 == 1 || level >= 6 -> 1
            else -> 0
        }
        val goldCandidates = cells.indices.filter { cells[it].kind == BubbleKind.NORMAL && cells[it].row in 1..(rows - 1) }
        val chosenGold = goldCandidates.shuffled(rng).take(goldenCount)
        chosenGold.forEach { idx ->
            cells[idx] = cells[idx].copy(kind = BubbleKind.GOLDEN)
        }
        val starCandidates = cells.indices.filter { cells[it].kind == BubbleKind.NORMAL && cells[it].row in 1..(rows - 1) }
        starCandidates.shuffled(rng).take(starCount).forEach { idx ->
            cells[idx] = cells[idx].copy(kind = BubbleKind.STAR)
        }

        // Automatic mid-level fresh bonus wave on every 2nd level (gives +6 moves + Golden & Star bubbles!)
        val bonusWaves = if (level >= 2 && level % 2 == 0) 1 else 0

        // Wooden Bumpers for strategic bounce shots
        val bumpers = mutableListOf<WoodenBumper>()
        if (level >= 4 && level % 2 == 0) {
            val by = (rows + 0.35f) * HexGrid.ROW_STEP
            when (level % 6) {
                0 -> {
                    bumpers.add(WoodenBumper(0.0f, by, 0.34f, by))
                    bumpers.add(WoodenBumper(0.66f, by, 1.0f, by))
                }
                2 -> {
                    bumpers.add(WoodenBumper(0.26f, by, 0.74f, by))
                }
                4 -> {
                    // Angled side deflectors
                    bumpers.add(WoodenBumper(0.0f, by + 0.08f, 0.22f, by - 0.05f))
                    bumpers.add(WoodenBumper(1.0f, by + 0.08f, 0.78f, by - 0.05f))
                }
            }
        }

        val targetCount = when (objectiveType) {
            ObjectiveType.CLEAR_ALL -> cells.count { it.kind != BubbleKind.BOMB_HAZARD && it.kind != BubbleKind.BARREL_HAZARD }
            ObjectiveType.RESCUE_CHICKS -> cells.count { it.kind == BubbleKind.CHICK }
            ObjectiveType.COLLECT_EGGS -> cells.count { it.kind == BubbleKind.EGG }
        }

        val baseMoves = when (tier) {
            LevelTier.TUTORIAL -> 26
            LevelTier.EASY -> 24 + (rows * 2)
            LevelTier.MEDIUM -> 22 + (rows * 2)
            LevelTier.CHALLENGING -> 21 + (rows * 2)
            LevelTier.HARD -> 20 + (rows * 2)
            LevelTier.EXPERT -> 20 + (rows * 2)
            LevelTier.MASTER -> 20 + (rows * 2)
            LevelTier.CHAMPION -> 19 + (rows * 2)
            LevelTier.LEGEND -> 19 + (rows * 2)
        }.coerceIn(22, 42)

        val oneStar = (cells.size * 12).coerceAtLeast(180)
        val twoStar = (oneStar * 1.9f).toInt()
        val threeStar = (oneStar * 2.9f).toInt()

        val title = when (objectiveType) {
            ObjectiveType.RESCUE_CHICKS -> "Chick Rescue"
            ObjectiveType.COLLECT_EGGS -> "Egg Harvest"
            ObjectiveType.CLEAR_ALL -> "Meadow Pop"
        }

        return LevelConfig(
            levelNumber = level,
            title = title,
            tier = tier,
            colors = colors,
            movesLimit = baseMoves,
            objectiveType = objectiveType,
            targetCount = targetCount,
            starThresholds = Triple(oneStar, twoStar, threeStar),
            coinReward = (35 + ((level.coerceAtMost(500) / 5) * 10)).coerceAtMost(500),
            initialBubbles = cells,
            bumpers = bumpers,
            bonusWaves = bonusWaves
        )
    }

    private fun absFromCenter(col: Int, cols: Int): Int {
        val mid = cols / 2
        return kotlin.math.abs(col - mid)
    }

    private fun buildTutorialLevel(): LevelConfig {
        val colors = listOf(BubbleColor.YELLOW, BubbleColor.RED, BubbleColor.BLUE, BubbleColor.GREEN)
        val cells = mutableListOf<BubbleCell>()
        for (c in 0 until HexGrid.maxCols(0)) {
            val colColor = when {
                c < 3 -> BubbleColor.RED
                c < 6 -> BubbleColor.BLUE
                else -> BubbleColor.GREEN
            }
            cells.add(BubbleCell(0, c, colColor))
        }
        for (c in 0 until HexGrid.maxCols(1)) {
            val colColor = when {
                c < 3 -> BubbleColor.GREEN
                c < 6 -> BubbleColor.YELLOW
                else -> BubbleColor.BLUE
            }
            cells.add(BubbleCell(1, c, colColor))
        }
        for (c in 1 until HexGrid.maxCols(2) - 1) {
            val colColor = when {
                c < 5 -> BubbleColor.YELLOW
                else -> BubbleColor.RED
            }
            cells.add(BubbleCell(2, c, colColor))
        }
        // Central dangling yellow cluster with a Golden Bonus bubble so the very first shot feels awesome!
        for (c in 3..5) {
            cells.add(BubbleCell(3, c, BubbleColor.YELLOW, if (c == 4) BubbleKind.GOLDEN else BubbleKind.NORMAL))
        }
        return LevelConfig(
            levelNumber = 1,
            title = "First Pop!",
            tier = LevelTier.TUTORIAL,
            colors = colors,
            movesLimit = 25,
            objectiveType = ObjectiveType.CLEAR_ALL,
            targetCount = cells.size,
            starThresholds = Triple(240, 520, 820),
            coinReward = 60,
            initialBubbles = cells,
            bumpers = emptyList(),
            isTutorial = true
        )
    }

    private fun buildEggShowcaseLevel(): LevelConfig {
        val colors = listOf(BubbleColor.RED, BubbleColor.BLUE, BubbleColor.GREEN, BubbleColor.YELLOW, BubbleColor.PURPLE)
        val cells = mutableListOf<BubbleCell>()
        for (c in 0 until HexGrid.maxCols(0)) {
            val color = when (c) {
                0, 1 -> BubbleColor.RED
                2, 3 -> BubbleColor.BLUE
                4, 5 -> BubbleColor.PURPLE
                else -> BubbleColor.GREEN
            }
            cells.add(BubbleCell(0, c, color, BubbleKind.EGG))
        }
        for (c in 0 until HexGrid.maxCols(1)) {
            val color = if (c < 5) BubbleColor.RED else BubbleColor.YELLOW
            cells.add(BubbleCell(1, c, color))
        }
        for (c in 0 until HexGrid.maxCols(2)) {
            val color = if (c < 6) BubbleColor.BLUE else BubbleColor.YELLOW
            cells.add(BubbleCell(2, c, color))
        }
        for (c in 0..6) {
            val color = if (c < 3) BubbleColor.GREEN else BubbleColor.PURPLE
            cells.add(BubbleCell(3, c, color))
        }
        for (c in 0..5) {
            val bonusKind = when (c) {
                2 -> BubbleKind.GOLDEN
                4 -> BubbleKind.STAR
                else -> BubbleKind.NORMAL
            }
            cells.add(BubbleCell(4, c, BubbleColor.YELLOW, bonusKind))
        }
        val by1 = 1.0f * HexGrid.ROW_STEP + 0.01f
        val by2 = 5.15f * HexGrid.ROW_STEP
        val bumpers = listOf(
            WoodenBumper(0.0f, by1, 0.58f, by1, 0.042f),
            WoodenBumper(0.0f, by2, 0.55f, by2, 0.042f),
            WoodenBumper(0.95f, 3.0f * HexGrid.ROW_STEP, 0.84f, 4.9f * HexGrid.ROW_STEP, 0.042f)
        )
        return LevelConfig(
            levelNumber = 2,
            title = "Cracked Eggs",
            tier = LevelTier.EASY,
            colors = colors,
            movesLimit = 28,
            objectiveType = ObjectiveType.COLLECT_EGGS,
            targetCount = cells.count { it.kind == BubbleKind.EGG },
            starThresholds = Triple(400, 820, 1250),
            coinReward = 65,
            initialBubbles = cells,
            bumpers = bumpers,
            bonusWaves = 1
        )
    }

    private fun buildChickShowcaseLevel(): LevelConfig {
        val colors = listOf(BubbleColor.RED, BubbleColor.BLUE, BubbleColor.GREEN, BubbleColor.YELLOW)
        val cells = mutableListOf<BubbleCell>()
        for (r in 0..5) {
            val cols = HexGrid.maxCols(r)
            for (c in 0 until cols) {
                val isChick = (r == 2 && c == 1) || (r == 2 && c == 7) || (r == 4 && c == 2)
                val isBomb = (r == 0 && c in 0..1) || (r == 3 && c == 4)
                val isBarrel = (r == 5 && c == 3)
                val color = when {
                    c < 3 -> BubbleColor.YELLOW
                    c < 6 -> BubbleColor.GREEN
                    else -> BubbleColor.RED
                }
                val kind = when {
                    isChick -> BubbleKind.CHICK
                    isBomb -> BubbleKind.BOMB_HAZARD
                    isBarrel -> BubbleKind.BARREL_HAZARD
                    r == 3 && c == 1 -> BubbleKind.STAR
                    r == 3 && c == 6 -> BubbleKind.GOLDEN
                    r == 4 && c == 5 -> BubbleKind.STAR
                    else -> BubbleKind.NORMAL
                }
                val finalColor = if (r >= 4 && c < 5 && !isChick) BubbleColor.BLUE else color
                cells.add(BubbleCell(r, c, finalColor, kind))
            }
        }
        val by = 3.5f * HexGrid.ROW_STEP
        val bumpers = listOf(
            WoodenBumper(0.22f, by, 0.56f, by, 0.042f)
        )
        return LevelConfig(
            levelNumber = 3,
            title = "Chick Rescue",
            tier = LevelTier.EASY,
            colors = colors,
            movesLimit = 30,
            objectiveType = ObjectiveType.RESCUE_CHICKS,
            targetCount = 3,
            starThresholds = Triple(520, 1040, 1580),
            coinReward = 75,
            initialBubbles = cells,
            bumpers = bumpers,
            bonusWaves = bonusWaves
        )
    }
}
