package com.example.game

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure 5x12x5 3D Tetris simulation engine.
 * Cell values: 0 = empty, >0 = filled (stores Y-layer color index + 1 for clear elevation reading).
 */
class Tetris3DEngine(
    private val random: Random = Random.Default,
) {
    val width = GRID_W
    val height = GRID_H
    val depth = GRID_D

    private val grid = Array(height) { Array(depth) { IntArray(width) } }
    private var gridVersion = 0L
    private val bag = ArrayDeque<PieceType>()

    var mode: GameMode = GameMode.CLASSIC_3D
        private set
    var activePiece: ActivePiece? = null
        private set
    var nextPiece: PieceType? = null
        private set
    var holdPiece: PieceType? = null
        private set
    var holdUsedThisTurn: Boolean = false
        private set
    var score: Int = 0
        private set
    var level: Int = 1
        private set
    var layersCleared: Int = 0
        private set
    var combo: Int = 0
        private set
    var isGameOver: Boolean = false
        private set

    fun startNewGame(selectedMode: GameMode) {
        mode = selectedMode
        for (y in 0 until height) {
            for (z in 0 until depth) {
                grid[y][z].fill(0)
            }
        }
        gridVersion++
        bag.clear()
        score = 0
        level = 1
        layersCleared = 0
        combo = 0
        holdPiece = null
        holdUsedThisTurn = false
        isGameOver = false
        nextPiece = drawFromBag()
        spawnNextPiece()
    }

    fun snapshotGrid(): GridSnapshot {
        val copy = Array(height) { y ->
            Array(depth) { z ->
                grid[y][z].copyOf()
            }
        }
        return GridSnapshot(width, height, depth, gridVersion, copy)
    }

    fun dropIntervalSec(): Float {
        // Starts comfortable for 3D spatial planning, ramps briskly with level
        val base = if (mode == GameMode.EASY_FLAT) 1.05f else 1.18f
        return (base - (level - 1) * 0.085f).coerceAtLeast(0.20f)
    }

    private fun drawFromBag(): PieceType {
        if (bag.isEmpty()) {
            val pool = PieceDefinitions.piecesForMode(mode).shuffled(random)
            bag.addAll(pool)
        }
        return bag.removeFirst()
    }

    private fun createSpawnPiece(type: PieceType): ActivePiece {
        val blocks = type.baseBlocks
        val maxY = blocks.maxOf { it.y }
        val spawnY = (height - 1) - maxY
        val spawnPos = Vec3i(width / 2, spawnY, depth / 2)
        return ActivePiece(type, blocks, spawnPos)
    }

    fun spawnNextPiece(): Boolean {
        val upcoming = nextPiece ?: drawFromBag()
        nextPiece = drawFromBag()
        holdUsedThisTurn = false
        val candidate = createSpawnPiece(upcoming)
        // Try slight vertical/horizontal spawn adjustment if a piece protrudes near edge
        val adjusted = fitInsideSpawn(candidate)
        if (!canPlace(adjusted.blocks, adjusted.pos)) {
            activePiece = candidate
            isGameOver = true
            return false
        }
        activePiece = adjusted
        return true
    }

    private fun fitInsideSpawn(piece: ActivePiece): ActivePiece {
        var px = piece.pos.x
        var pz = piece.pos.z
        val minX = piece.blocks.minOf { it.x } + px
        val maxX = piece.blocks.maxOf { it.x } + px
        val minZ = piece.blocks.minOf { it.z } + pz
        val maxZ = piece.blocks.maxOf { it.z } + pz
        if (minX < 0) px -= minX
        if (maxX >= width) px -= (maxX - (width - 1))
        if (minZ < 0) pz -= minZ
        if (maxZ >= depth) pz -= (maxZ - (depth - 1))
        return piece.copy(pos = Vec3i(px, piece.pos.y, pz))
    }

    fun canPlace(blocks: List<Vec3i>, pos: Vec3i): Boolean {
        for (b in blocks) {
            val x = pos.x + b.x
            val y = pos.y + b.y
            val z = pos.z + b.z
            if (x < 0 || x >= width || z < 0 || z >= depth || y < 0) return false
            if (y < height && grid[y][z][x] != 0) return false
        }
        return true
    }

    fun computeGhostY(): Int {
        val piece = activePiece ?: return 0
        var gy = piece.pos.y
        while (canPlace(piece.blocks, Vec3i(piece.pos.x, gy - 1, piece.pos.z))) {
            gy--
        }
        return gy
    }

    fun move(dx: Int, dz: Int): Boolean {
        val piece = activePiece ?: return false
        if (isGameOver) return false
        val target = Vec3i(piece.pos.x + dx, piece.pos.y, piece.pos.z + dz)
        if (!canPlace(piece.blocks, target)) return false
        activePiece = piece.copy(pos = target)
        return true
    }

    /** Moves relative to camera yaw angle: dirX=+1 right, -1 left; dirFwd=+1 forward into screen, -1 backward. */
    fun moveCameraRelative(yaw: Float, screenRight: Int, screenForward: Int): Boolean {
        val (dx, dz) = cameraRelativeDelta(yaw, screenRight, screenForward)
        return move(dx, dz)
    }

    fun rotate(axis: Axis, clockwise: Boolean = true): Boolean {
        val piece = activePiece ?: return false
        if (isGameOver) return false
        val rotated = PieceDefinitions.rotateBlocks(piece.blocks, axis, clockwise)
        // Wall-kick offsets prioritized cleanly for 5x12x5 well
        val kicks = listOf(
            Vec3i(0, 0, 0),
            Vec3i(1, 0, 0),
            Vec3i(-1, 0, 0),
            Vec3i(0, 0, 1),
            Vec3i(0, 0, -1),
            Vec3i(0, 1, 0),
            Vec3i(1, 0, 1),
            Vec3i(-1, 0, -1),
            Vec3i(1, 0, -1),
            Vec3i(-1, 0, 1),
            Vec3i(2, 0, 0),
            Vec3i(-2, 0, 0),
            Vec3i(0, 0, 2),
            Vec3i(0, 0, -2),
        )
        for (kick in kicks) {
            val testPos = piece.pos + kick
            if (canPlace(rotated, testPos)) {
                activePiece = ActivePiece(piece.type, rotated, testPos)
                return true
            }
        }
        return false
    }

    /** Returns true if moved down by 1, false if blocked at bottom. */
    fun softDrop(): Boolean {
        val piece = activePiece ?: return false
        if (isGameOver) return false
        val target = Vec3i(piece.pos.x, piece.pos.y - 1, piece.pos.z)
        if (canPlace(piece.blocks, target)) {
            activePiece = piece.copy(pos = target)
            return true
        }
        return false
    }

    /** Moves down with manual soft-drop bonus point. */
    fun manualSoftDrop(): Boolean {
        val moved = softDrop()
        if (moved) score += 2
        return moved
    }

    data class LockResult(
        val clearedLayers: List<Int>,
        val leveledUp: Boolean,
        val gameOver: Boolean,
        val particles: List<Particle>,
    )

    fun hardDrop(): LockResult {
        val piece = activePiece ?: return LockResult(emptyList(), false, false, emptyList())
        if (isGameOver) return LockResult(emptyList(), false, true, emptyList())
        val ghostY = computeGhostY()
        val distance = (piece.pos.y - ghostY).coerceAtLeast(0)
        score += distance * 4
        activePiece = piece.copy(pos = Vec3i(piece.pos.x, ghostY, piece.pos.z))
        return lockActivePiece()
    }

    fun lockActivePiece(): LockResult {
        val piece = activePiece ?: return LockResult(emptyList(), false, isGameOver, emptyList())
        var overflow = false
        for (b in piece.worldBlocks()) {
            if (b.y >= height) {
                overflow = true
            } else if (b.y in 0 until height && b.x in 0 until width && b.z in 0 until depth) {
                grid[b.y][b.z][b.x] = b.y + 1
            }
        }
        gridVersion++

        if (overflow) {
            isGameOver = true
            return LockResult(emptyList(), false, true, emptyList())
        }

        // Check full XZ layers
        val fullLayers = mutableListOf<Int>()
        for (y in 0 until height) {
            var full = true
            for (z in 0 until depth) {
                for (x in 0 until width) {
                    if (grid[y][z][x] == 0) {
                        full = false
                        break
                    }
                }
                if (!full) break
            }
            if (full) fullLayers.add(y)
        }

        val spawnedParticles = mutableListOf<Particle>()
        var leveledUp = false

        if (fullLayers.isNotEmpty()) {
            combo++
            // Generate spark bursts across each cleared layer before shifting down
            for (y in fullLayers) {
                val layerColor = PieceDefinitions.colorForLayer(y)
                for (z in 0 until depth) {
                    for (x in 0 until width) {
                        repeat(2) {
                            spawnedParticles.add(
                                Particle(
                                    x = x.toFloat() + 0.5f,
                                    y = y.toFloat() + 0.5f,
                                    z = z.toFloat() + 0.5f,
                                    vx = (random.nextFloat() - 0.5f) * 6.5f,
                                    vy = 2.0f + random.nextFloat() * 4.5f,
                                    vz = (random.nextFloat() - 0.5f) * 6.5f,
                                    color = layerColor,
                                    size = 0.14f + random.nextFloat() * 0.14f,
                                    life = 0.7f + random.nextFloat() * 0.45f,
                                    maxLife = 1.15f,
                                ),
                            )
                        }
                    }
                }
            }

            // Collapse layers downward
            var writeY = 0
            for (readY in 0 until height) {
                if (readY !in fullLayers) {
                    if (writeY != readY) {
                        for (z in 0 until depth) {
                            for (x in 0 until width) {
                                // Recolor by new Y elevation so layer colors stay faithful
                                grid[writeY][z][x] = if (grid[readY][z][x] != 0) writeY + 1 else 0
                            }
                        }
                    }
                    writeY++
                }
            }
            while (writeY < height) {
                for (z in 0 until depth) {
                    grid[writeY][z].fill(0)
                }
                writeY++
            }
            gridVersion++

            val count = fullLayers.size
            val basePts = when (count) {
                1 -> 250
                2 -> 700
                3 -> 1500
                else -> 2800
            }
            score += basePts * level + (combo - 1) * 150 * level
            layersCleared += count

            val newLevel = 1 + (layersCleared / 4)
            if (newLevel > level) {
                level = newLevel
                leveledUp = true
            }
        } else {
            combo = 0
            score += 15 * level
        }

        val ok = spawnNextPiece()
        return LockResult(
            clearedLayers = fullLayers,
            leveledUp = leveledUp,
            gameOver = !ok,
            particles = spawnedParticles,
        )
    }

    fun holdCurrentPiece(): Boolean {
        val current = activePiece ?: return false
        if (isGameOver || holdUsedThisTurn) return false
        val previousHold = holdPiece
        holdPiece = current.type
        holdUsedThisTurn = true
        if (previousHold == null) {
            spawnNextPiece()
            holdUsedThisTurn = true
        } else {
            val candidate = fitInsideSpawn(createSpawnPiece(previousHold))
            if (!canPlace(candidate.blocks, candidate.pos)) {
                isGameOver = true
                return false
            }
            activePiece = candidate
        }
        return true
    }

    companion object {
        fun cameraRelativeDelta(yaw: Float, screenRight: Int, screenForward: Int): Pair<Int, Int> {
            val fwdX = -sin(yaw)
            val fwdZ = -cos(yaw)
            val rightX = cos(yaw)
            val rightZ = -sin(yaw)

            val rawX = rightX * screenRight + fwdX * screenForward
            val rawZ = rightZ * screenRight + fwdZ * screenForward
            return if (abs(rawX) >= abs(rawZ)) {
                Pair(if (rawX >= 0f) 1 else -1, 0)
            } else {
                Pair(0, if (rawZ >= 0f) 1 else -1)
            }
        }
    }
}
