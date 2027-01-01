package com.example.game

import androidx.compose.ui.graphics.Color

const val GRID_W = 5
const val GRID_H = 12
const val GRID_D = 5

enum class GameMode {
    EASY_FLAT,
    CLASSIC_3D,
}

enum class GamePhase {
    MENU,
    PLAYING,
    PAUSED,
    GAME_OVER,
}

enum class CameraPreset {
    ISOMETRIC,
    TOP_DOWN,
}

enum class Axis { X, Y, Z }

data class Vec3i(val x: Int, val y: Int, val z: Int) {
    operator fun plus(other: Vec3i) = Vec3i(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3i) = Vec3i(x - other.x, y - other.y, z - other.z)
}

data class Vec3f(val x: Float, val y: Float, val z: Float)

data class PieceType(
    val id: String,
    val labelBn: String,
    val baseBlocks: List<Vec3i>,
    val color: Color,
    val is3D: Boolean,
)

data class ActivePiece(
    val type: PieceType,
    val blocks: List<Vec3i>, // relative integer offsets around pivot
    val pos: Vec3i,
) {
    fun worldBlocks(): List<Vec3i> = blocks.map { it + pos }
}

data class CameraState(
    val yaw: Float = 0.68f,         // radians around Y axis
    val pitch: Float = 0.56f,       // radians elevation from horizon
    val targetYaw: Float = 0.68f,
    val targetPitch: Float = 0.56f,
    val preset: CameraPreset = CameraPreset.ISOMETRIC,
)

data class LayerFlash(
    val y: Int,
    val remainingSec: Float,
    val totalSec: Float = 0.42f,
)

data class Particle(
    val x: Float,
    val y: Float,
    val z: Float,
    val vx: Float,
    val vy: Float,
    val vz: Float,
    val color: Color,
    val size: Float,
    val life: Float,
    val maxLife: Float,
)

enum class HapticCue {
    TAP,
    ROTATE,
    LOCK,
    HARD_DROP,
    CLEAR,
    GAME_OVER,
}

enum class SoundCue {
    MOVE,
    ROTATE,
    SOFT_DROP,
    HARD_DROP,
    LOCK,
    HOLD,
    LAYER_CLEAR,
    LEVEL_UP,
    GAME_OVER,
}

data class GridSnapshot(
    val width: Int = GRID_W,
    val height: Int = GRID_H,
    val depth: Int = GRID_D,
    val version: Long = 0L,
    val cells: Array<Array<IntArray>>,
) {
    fun get(x: Int, y: Int, z: Int): Int = cells[y][z][x]

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is GridSnapshot) return false
        return version == other.version
    }

    override fun hashCode(): Int = version.hashCode()
}

data class TetrisUiState(
    val phase: GamePhase = GamePhase.MENU,
    val mode: GameMode = GameMode.CLASSIC_3D,
    val grid: GridSnapshot = GridSnapshot(cells = Array(GRID_H) { Array(GRID_D) { IntArray(GRID_W) } }),
    val activePiece: ActivePiece? = null,
    val ghostY: Int = 0,
    val nextPiece: PieceType? = null,
    val holdPiece: PieceType? = null,
    val holdUsedThisTurn: Boolean = false,
    val score: Int = 0,
    val bestScoreEasy: Int = 0,
    val bestScore3D: Int = 0,
    val isNewHighScore: Boolean = false,
    val level: Int = 1,
    val layersCleared: Int = 0,
    val combo: Int = 0,
    val lastClearBanner: Int = 0,
    val camera: CameraState = CameraState(),
    val flashes: List<LayerFlash> = emptyList(),
    val particles: List<Particle> = emptyList(),
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showDragHint: Boolean = true,
    val renderTick: Long = 0L,
) {
    val activeBestScore: Int
        get() = if (mode == GameMode.EASY_FLAT) bestScoreEasy else bestScore3D
}
