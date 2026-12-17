package com.example.engine

import com.example.model.BearTrapObj
import com.example.model.ChestObj
import com.example.model.CrowFlock
import com.example.model.ExitGateObj
import com.example.model.GeneratorObj
import com.example.model.HatchObj
import com.example.model.HookObj
import com.example.model.KillerType
import com.example.model.LockerObj
import com.example.model.PalletObj
import com.example.model.PalletState
import com.example.model.SurvivorItem
import com.example.model.TrialMap
import com.example.model.WindowObj
import java.util.ArrayDeque
import kotlin.math.abs

enum class TileType {
    GRASS,
    PATH,
    FLOOR,
    WALL,
    TREE,
    LOW_OBSTACLE,
    GATE_DOOR
}

data class TrialWorldMap(
    val mapType: TrialMap,
    val cols: Int,
    val rows: Int,
    val tileSize: Float,
    val tiles: Array<Array<TileType>>,
    val generators: MutableList<GeneratorObj>,
    val pallets: MutableList<PalletObj>,
    val windows: MutableList<WindowObj>,
    val hooks: MutableList<HookObj>,
    val lockers: MutableList<LockerObj>,
    val chests: MutableList<ChestObj>,
    val exitGates: MutableList<ExitGateObj>,
    val hatch: HatchObj,
    val bearTraps: MutableList<BearTrapObj>,
    val crows: MutableList<CrowFlock>,
    val survivorSpawns: List<Pair<Float, Float>>,
    val killerSpawn: Pair<Float, Float>
) {
    val worldWidth: Float get() = cols * tileSize
    val worldHeight: Float get() = rows * tileSize

    fun tileAt(col: Int, row: Int): TileType {
        if (col !in 0 until cols || row !in 0 until rows) return TileType.WALL
        return tiles[row][col]
    }

    fun isTileSolid(col: Int, row: Int, gatesOpen: List<Boolean>): Boolean {
        if (col !in 0 until cols || row !in 0 until rows) return true
        return when (tiles[row][col]) {
            TileType.WALL, TileType.TREE, TileType.LOW_OBSTACLE -> true
            TileType.GATE_DOOR -> {
                if (col == 0) !gatesOpen.getOrElse(0) { false }
                else !gatesOpen.getOrElse(1) { false }
            }
            else -> false
        }
    }

    fun isBlockedForEntity(
        x: Float,
        y: Float,
        radius: Float,
        isKiller: Boolean,
        treatDroppedPalletsAsSolid: Boolean = true
    ): Boolean {
        val gatesOpen = exitGates.map { it.isOpen }
        val minCol = ((x - radius) / tileSize).toInt()
        val maxCol = ((x + radius) / tileSize).toInt()
        val minRow = ((y - radius) / tileSize).toInt()
        val maxRow = ((y + radius) / tileSize).toInt()
        for (r in minRow..maxRow) {
            for (c in minCol..maxCol) {
                if (isTileSolid(c, r, gatesOpen)) return true
            }
        }
        // Exit gate escape zone blocked for Killer
        if (isKiller && (x < tileSize * 1.1f || x > (cols - 1.1f) * tileSize)) {
            return true
        }
        // Windows block normal walking (must vault)
        for (w in windows) {
            val halfW = if (w.isVertical) 10f else tileSize * 0.48f
            val halfH = if (w.isVertical) tileSize * 0.48f else 10f
            if (abs(x - w.x) < halfW + radius && abs(y - w.y) < halfH + radius) {
                return true
            }
        }
        // Dropped pallets block movement until broken or vaulted
        if (treatDroppedPalletsAsSolid) {
            for (p in pallets) {
                if (p.state == PalletState.DROPPED) {
                    val halfW = if (p.isVertical) 12f else tileSize * 0.44f
                    val halfH = if (p.isVertical) tileSize * 0.44f else 12f
                    if (abs(x - p.x) < halfW + radius && abs(y - p.y) < halfH + radius) {
                        return true
                    }
                }
            }
        }
        return false
    }

    fun blocksProjectile(x: Float, y: Float): Boolean {
        val c = (x / tileSize).toInt()
        val r = (y / tileSize).toInt()
        val t = tileAt(c, r)
        return t == TileType.WALL || t == TileType.TREE
    }

    fun hasLineOfSight(x1: Float, y1: Float, x2: Float, y2: Float): Boolean {
        val steps = 16
        for (i in 1 until steps) {
            val t = i.toFloat() / steps
            val px = x1 + (x2 - x1) * t
            val py = y1 + (y2 - y1) * t
            val c = (px / tileSize).toInt()
            val r = (py / tileSize).toInt()
            val tile = tileAt(c, r)
            if (tile == TileType.WALL || tile == TileType.TREE) return false
        }
        return true
    }

    fun nextStepTowards(fromX: Float, fromY: Float, toX: Float, toY: Float): Pair<Float, Float> {
        val startCol = (fromX / tileSize).toInt().coerceIn(1, cols - 2)
        val startRow = (fromY / tileSize).toInt().coerceIn(1, rows - 2)
        val goalCol = (toX / tileSize).toInt().coerceIn(1, cols - 2)
        val goalRow = (toY / tileSize).toInt().coerceIn(1, rows - 2)

        if (startCol == goalCol && startRow == goalRow) return toX to toY

        val total = cols * rows
        val parent = IntArray(total) { -1 }
        val visited = BooleanArray(total)
        val queue = ArrayDeque<Int>()
        val startIdx = startRow * cols + startCol
        val goalIdx = goalRow * cols + goalCol

        visited[startIdx] = true
        queue.add(startIdx)

        val dirs = intArrayOf(1, 0, -1, 0, 0, 1, 0, -1)
        var found = false
        var bestFallback = startIdx
        var bestDist = abs(goalCol - startCol) + abs(goalRow - startRow)
        val gatesOpen = exitGates.map { it.isOpen }

        while (queue.isNotEmpty()) {
            val curr = queue.removeFirst()
            if (curr == goalIdx) {
                found = true
                break
            }
            val cr = curr / cols
            val cc = curr % cols
            val d = abs(goalCol - cc) + abs(goalRow - cr)
            if (d < bestDist) {
                bestDist = d
                bestFallback = curr
            }
            for (i in 0 until 4) {
                val nc = cc + dirs[i * 2]
                val nr = cr + dirs[i * 2 + 1]
                if (nc in 1 until cols - 1 && nr in 1 until rows - 1) {
                    val nIdx = nr * cols + nc
                    if (!visited[nIdx] && !isTileSolid(nc, nr, gatesOpen)) {
                        visited[nIdx] = true
                        parent[nIdx] = curr
                        queue.add(nIdx)
                    }
                }
            }
        }

        var step = if (found) goalIdx else bestFallback
        if (step == startIdx) return toX to toY
        while (parent[step] != -1 && parent[step] != startIdx) {
            step = parent[step]
        }
        val sr = step / cols
        val sc = step % cols
        return (sc + 0.5f) * tileSize to (sr + 0.5f) * tileSize
    }
}

object MapGenerator {
    const val TILE_SIZE = 48f
    private const val COLS = 34
    private const val ROWS = 26

    fun generate(mapType: TrialMap, killerType: KillerType): TrialWorldMap {
        val tiles = Array(ROWS) { r ->
            Array(COLS) { c ->
                if (r == 0 || r == ROWS - 1 || c == 0 || c == COLS - 1) TileType.TREE
                else TileType.GRASS
            }
        }

        // Exit Gate doorways on West (col 0) and East (col 33)
        for (r in 12..13) {
            tiles[r][0] = TileType.GATE_DOOR
            tiles[r][COLS - 1] = TileType.GATE_DOOR
            tiles[r][1] = TileType.PATH
            tiles[r][COLS - 2] = TileType.PATH
        }

        // Main muddy forest trails
        for (c in 2 until COLS - 2) {
            tiles[12][c] = TileType.PATH
            tiles[13][c] = TileType.PATH
        }
        for (r in 2 until ROWS - 2) {
            tiles[r][16] = TileType.PATH
            tiles[r][17] = TileType.PATH
        }

        // Helper to paint rectangles
        fun fillRect(c1: Int, r1: Int, c2: Int, r2: Int, t: TileType) {
            for (r in r1..r2) for (c in c1..c2) {
                if (r in 1 until ROWS - 1 && c in 1 until COLS - 1) tiles[r][c] = t
            }
        }

        // Killer Cabin / Shack in the woods (cols 6..11, rows 16..21)
        fillRect(6, 16, 11, 21, TileType.FLOOR)
        for (c in 6..11) {
            tiles[16][c] = TileType.WALL
            tiles[21][c] = TileType.WALL
        }
        for (r in 16..21) {
            tiles[r][6] = TileType.WALL
            tiles[r][11] = TileType.WALL
        }
        tiles[16][8] = TileType.FLOOR
        tiles[18][11] = TileType.FLOOR
        tiles[19][6] = TileType.FLOOR

        // Central Ruined Forest Clearing (cols 14..19, rows 10..15)
        fillRect(14, 10, 19, 15, TileType.FLOOR)
        tiles[10][14] = TileType.WALL; tiles[10][15] = TileType.WALL
        tiles[10][18] = TileType.WALL; tiles[10][19] = TileType.WALL
        tiles[15][14] = TileType.WALL; tiles[15][15] = TileType.WALL
        tiles[15][18] = TileType.WALL; tiles[15][19] = TileType.WALL
        tiles[12][14] = TileType.WALL; tiles[13][19] = TileType.WALL

        // NW Haunted Woods Loop (cols 4..9, rows 4..8)
        fillRect(4, 4, 4, 8, TileType.TREE)
        tiles[6][4] = TileType.GRASS // pallet gap
        fillRect(5, 4, 8, 4, TileType.TREE)
        fillRect(9, 4, 9, 8, TileType.LOW_OBSTACLE)
        tiles[8][7] = TileType.TREE; tiles[8][8] = TileType.TREE

        // NE Twisted Pine Maze (cols 23..29, rows 4..9)
        fillRect(23, 4, 27, 4, TileType.WALL)
        fillRect(23, 5, 23, 8, TileType.WALL)
        tiles[6][23] = TileType.GRASS // window gap
        fillRect(27, 6, 29, 6, TileType.LOW_OBSTACLE)
        fillRect(29, 7, 29, 9, TileType.TREE)

        // SE Graveyard & Deadwood Loops (cols 22..28, rows 16..21)
        fillRect(22, 16, 25, 16, TileType.LOW_OBSTACLE)
        fillRect(22, 18, 22, 21, TileType.TREE)
        fillRect(26, 17, 26, 20, TileType.TREE)
        tiles[19][26] = TileType.GRASS // pallet gap
        fillRect(27, 21, 29, 21, TileType.LOW_OBSTACLE)

        // Scattered creepy forest pine trees & mossy tombstones
        tiles[2][8] = TileType.TREE; tiles[2][9] = TileType.TREE
        tiles[2][21] = TileType.TREE; tiles[3][21] = TileType.TREE
        tiles[10][2] = TileType.TREE; tiles[15][2] = TileType.TREE
        tiles[10][31] = TileType.TREE; tiles[15][31] = TileType.TREE
        tiles[23][9] = TileType.TREE; tiles[23][19] = TileType.TREE
        tiles[15][27] = TileType.TREE; tiles[15][28] = TileType.TREE

        if (mapType == TrialMap.AUTOHAVEN) {
            fillRect(12, 5, 13, 6, TileType.LOW_OBSTACLE)
            fillRect(20, 19, 21, 20, TileType.LOW_OBSTACLE)
            fillRect(4, 13, 5, 14, TileType.TREE)
        } else if (mapType == TrialMap.ASYLUM) {
            fillRect(11, 4, 13, 4, TileType.WALL)
            fillRect(20, 21, 21, 21, TileType.WALL)
            fillRect(13, 18, 13, 20, TileType.LOW_OBSTACLE)
        } else {
            fillRect(12, 6, 13, 6, TileType.TREE)
            fillRect(20, 18, 21, 18, TileType.LOW_OBSTACLE)
            fillRect(28, 13, 29, 14, TileType.TREE)
        }

        fun tileCenter(c: Int, r: Int): Pair<Float, Float> =
            (c + 0.5f) * TILE_SIZE to (r + 0.5f) * TILE_SIZE

        val generators = mutableListOf(
            GeneratorObj(0, tileCenter(16, 12).first, tileCenter(16, 12).second), // Center
            GeneratorObj(1, tileCenter(8, 18).first, tileCenter(8, 18).second),   // Shack
            GeneratorObj(2, tileCenter(6, 6).first, tileCenter(6, 6).second),     // NW Gym
            GeneratorObj(3, tileCenter(25, 6).first, tileCenter(25, 6).second),   // NE Yard
            GeneratorObj(4, tileCenter(24, 19).first, tileCenter(24, 19).second), // SE Maze
            GeneratorObj(5, tileCenter(16, 4).first, tileCenter(16, 4).second),   // North Mid
            GeneratorObj(6, tileCenter(16, 22).first, tileCenter(16, 22).second)  // South Mid
        )

        val pallets = mutableListOf(
            PalletObj(0, tileCenter(8, 16).first, tileCenter(8, 16).second, isVertical = false),   // Shack God Pallet
            PalletObj(1, tileCenter(4, 6).first, tileCenter(4, 6).second, isVertical = true),       // NW Pallet
            PalletObj(2, tileCenter(26, 19).first, tileCenter(26, 19).second, isVertical = true),   // SE Pallet
            PalletObj(3, tileCenter(13, 12).first, tileCenter(13, 12).second, isVertical = true),   // West Center
            PalletObj(4, tileCenter(20, 12).first, tileCenter(20, 12).second, isVertical = true),   // East Center
            PalletObj(5, tileCenter(11, 8).first, tileCenter(11, 8).second, isVertical = false),    // Upper Mid-Left
            PalletObj(6, tileCenter(21, 8).first, tileCenter(21, 8).second, isVertical = false),    // Upper Mid-Right
            PalletObj(7, tileCenter(13, 21).first, tileCenter(13, 21).second, isVertical = false),  // Lower Mid-Left
            PalletObj(8, tileCenter(28, 11).first, tileCenter(28, 11).second, isVertical = true),   // East Gate Loop
            PalletObj(9, tileCenter(3, 11).first, tileCenter(3, 11).second, isVertical = true)      // West Gate Loop
        )

        val windows = mutableListOf(
            WindowObj(0, tileCenter(6, 19).first, tileCenter(6, 19).second, isVertical = true),    // Shack Window
            WindowObj(1, tileCenter(14, 12).first, tileCenter(14, 12).second, isVertical = true),  // Center West Window
            WindowObj(2, tileCenter(19, 13).first, tileCenter(19, 13).second, isVertical = true),  // Center East Window
            WindowObj(3, tileCenter(23, 6).first, tileCenter(23, 6).second, isVertical = true),    // NE Window
            WindowObj(4, tileCenter(9, 6).first, tileCenter(9, 6).second, isVertical = true),      // NW Window
            WindowObj(5, tileCenter(22, 17).first, tileCenter(22, 17).second, isVertical = true)   // SE Window
        )

        val hooks = mutableListOf(
            HookObj(0, tileCenter(3, 3).first, tileCenter(3, 3).second),
            HookObj(1, tileCenter(12, 3).first, tileCenter(12, 3).second),
            HookObj(2, tileCenter(21, 3).first, tileCenter(21, 3).second),
            HookObj(3, tileCenter(30, 4).first, tileCenter(30, 4).second),
            HookObj(4, tileCenter(4, 22).first, tileCenter(4, 22).second),
            HookObj(5, tileCenter(13, 23).first, tileCenter(13, 23).second),
            HookObj(6, tileCenter(21, 23).first, tileCenter(21, 23).second),
            HookObj(7, tileCenter(30, 22).first, tileCenter(30, 22).second),
            HookObj(8, tileCenter(16, 15).first, tileCenter(16, 15).second)
        )

        val lockers = mutableListOf(
            LockerObj(0, tileCenter(7, 17).first, tileCenter(7, 17).second),
            LockerObj(1, tileCenter(15, 11).first, tileCenter(15, 11).second),
            LockerObj(2, tileCenter(18, 11).first, tileCenter(18, 11).second),
            LockerObj(3, tileCenter(24, 5).first, tileCenter(24, 5).second),
            LockerObj(4, tileCenter(5, 5).first, tileCenter(5, 5).second),
            LockerObj(5, tileCenter(23, 20).first, tileCenter(23, 20).second)
        )

        val chests = mutableListOf(
            ChestObj(0, tileCenter(10, 20).first, tileCenter(10, 20).second, containedItem = SurvivorItem.MEDKIT),
            ChestObj(1, tileCenter(28, 8).first, tileCenter(28, 8).second, containedItem = SurvivorItem.FLASHLIGHT),
            ChestObj(2, tileCenter(7, 7).first, tileCenter(7, 7).second, containedItem = SurvivorItem.TOOLBOX)
        )

        val exitGates = mutableListOf(
            ExitGateObj(0, tileCenter(1, 11).first, tileCenter(1, 11).second, isLeftWall = true),
            ExitGateObj(1, tileCenter(COLS - 2, 14).first, tileCenter(COLS - 2, 14).second, isLeftWall = false)
        )

        val hatch = HatchObj(
            x = tileCenter(15, 18).first,
            y = tileCenter(15, 18).second
        )

        val bearTraps = if (killerType == KillerType.TRAPPER) {
            mutableListOf(
                BearTrapObj(0, tileCenter(6, 20).first, tileCenter(6, 20).second),
                BearTrapObj(1, tileCenter(14, 13).first, tileCenter(14, 13).second),
                BearTrapObj(2, tileCenter(23, 7).first, tileCenter(23, 7).second)
            )
        } else {
            mutableListOf()
        }

        val crows = mutableListOf(
            CrowFlock(tileCenter(10, 10).first, tileCenter(10, 10).second),
            CrowFlock(tileCenter(22, 10).first, tileCenter(22, 10).second),
            CrowFlock(tileCenter(11, 15).first, tileCenter(11, 15).second),
            CrowFlock(tileCenter(27, 15).first, tileCenter(27, 15).second),
            CrowFlock(tileCenter(6, 12).first, tileCenter(6, 12).second),
            CrowFlock(tileCenter(18, 20).first, tileCenter(18, 20).second)
        )

        return TrialWorldMap(
            mapType = mapType,
            cols = COLS,
            rows = ROWS,
            tileSize = TILE_SIZE,
            tiles = tiles,
            generators = generators,
            pallets = pallets,
            windows = windows,
            hooks = hooks,
            lockers = lockers,
            chests = chests,
            exitGates = exitGates,
            hatch = hatch,
            bearTraps = bearTraps,
            crows = crows,
            survivorSpawns = listOf(
                tileCenter(3, 4),
                tileCenter(30, 5),
                tileCenter(4, 23),
                tileCenter(30, 23)
            ),
            killerSpawn = tileCenter(17, 7)
        )
    }
}
