package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LayerColors
import kotlin.math.roundToInt

object PieceDefinitions {

    // Classic flat tetrominoes (lying horizontally in XZ plane at start)
    private val FLAT_I = PieceType(
        id = "I",
        labelBn = "আই",
        baseBlocks = listOf(Vec3i(-1, 0, 0), Vec3i(0, 0, 0), Vec3i(1, 0, 0), Vec3i(2, 0, 0)),
        color = Color(0xFF22D3EE),
        is3D = false,
    )

    private val FLAT_O = PieceType(
        id = "O",
        labelBn = "বর্গ",
        baseBlocks = listOf(Vec3i(0, 0, 0), Vec3i(1, 0, 0), Vec3i(0, 0, 1), Vec3i(1, 0, 1)),
        color = Color(0xFFFACC15),
        is3D = false,
    )

    private val FLAT_T = PieceType(
        id = "T",
        labelBn = "টি",
        baseBlocks = listOf(Vec3i(-1, 0, 0), Vec3i(0, 0, 0), Vec3i(1, 0, 0), Vec3i(0, 0, 1)),
        color = Color(0xFFA855F7),
        is3D = false,
    )

    private val FLAT_L = PieceType(
        id = "L",
        labelBn = "এল",
        baseBlocks = listOf(Vec3i(-1, 0, 0), Vec3i(0, 0, 0), Vec3i(1, 0, 0), Vec3i(1, 0, 1)),
        color = Color(0xFFF97316),
        is3D = false,
    )

    private val FLAT_S = PieceType(
        id = "S",
        labelBn = "এস",
        baseBlocks = listOf(Vec3i(0, 0, 0), Vec3i(1, 0, 0), Vec3i(-1, 0, 1), Vec3i(0, 0, 1)),
        color = Color(0xFF2EE59D),
        is3D = false,
    )

    private val FLAT_MINI_L = PieceType(
        id = "V",
        labelBn = "কোণা",
        baseBlocks = listOf(Vec3i(0, 0, 0), Vec3i(1, 0, 0), Vec3i(0, 0, 1)),
        color = Color(0xFF38BDF8),
        is3D = false,
    )

    private val FLAT_DOT = PieceType(
        id = "P",
        labelBn = "জোড়া",
        baseBlocks = listOf(Vec3i(0, 0, 0), Vec3i(1, 0, 0)),
        color = Color(0xFFFB7185),
        is3D = false,
    )

    // True 3D polycubes (span all three axes X, Y, Z)
    private val POLY_CORNER_3D = PieceType(
        id = "Corner3D",
        labelBn = "কর্নার 3D",
        baseBlocks = listOf(
            Vec3i(0, 0, 0),
            Vec3i(1, 0, 0),
            Vec3i(0, 0, 1),
            Vec3i(0, 1, 0),
        ),
        color = Color(0xFFFF4D8D),
        is3D = true,
    )

    private val POLY_TWIST_L = PieceType(
        id = "TwistL",
        labelBn = "টুইস্ট L",
        baseBlocks = listOf(
            Vec3i(0, 0, 0),
            Vec3i(1, 0, 0),
            Vec3i(1, 0, 1),
            Vec3i(1, 1, 1),
        ),
        color = Color(0xFF60A5FA),
        is3D = true,
    )

    private val POLY_TWIST_R = PieceType(
        id = "TwistR",
        labelBn = "টুইস্ট R",
        baseBlocks = listOf(
            Vec3i(0, 0, 0),
            Vec3i(-1, 0, 0),
            Vec3i(-1, 0, 1),
            Vec3i(-1, 1, 1),
        ),
        color = Color(0xFFFBBF24),
        is3D = true,
    )

    private val POLY_TOWER_L = PieceType(
        id = "TowerL",
        labelBn = "টাওয়ার L",
        baseBlocks = listOf(
            Vec3i(0, 0, 0),
            Vec3i(1, 0, 0),
            Vec3i(0, 1, 0),
            Vec3i(0, 1, 1),
        ),
        color = Color(0xFF34D399),
        is3D = true,
    )

    val EASY_PIECES: List<PieceType> = listOf(
        FLAT_I,
        FLAT_O,
        FLAT_T,
        FLAT_L,
        FLAT_S,
        FLAT_MINI_L,
        FLAT_DOT,
    )

    val CLASSIC_3D_PIECES: List<PieceType> = listOf(
        FLAT_O,
        FLAT_T,
        FLAT_L,
        FLAT_S,
        FLAT_MINI_L,
        POLY_CORNER_3D,
        POLY_TWIST_L,
        POLY_TWIST_R,
        POLY_TOWER_L,
        FLAT_I,
    )

    fun piecesForMode(mode: GameMode): List<PieceType> =
        if (mode == GameMode.EASY_FLAT) EASY_PIECES else CLASSIC_3D_PIECES

    /** Integer 90-degree right-handed rotation around the specified axis. */
    fun rotateBlock(v: Vec3i, axis: Axis, clockwise: Boolean = true): Vec3i {
        val dir = if (clockwise) 1 else -1
        return when (axis) {
            Axis.X -> Vec3i(v.x, -dir * v.z, dir * v.y)
            Axis.Y -> Vec3i(dir * v.z, v.y, -dir * v.x)
            Axis.Z -> Vec3i(-dir * v.y, dir * v.x, v.z)
        }
    }

    /** Re-centers rotated blocks near their pivot so rotation stays tight and predictable. */
    fun rotateBlocks(blocks: List<Vec3i>, axis: Axis, clockwise: Boolean = true): List<Vec3i> {
        val rotated = blocks.map { rotateBlock(it, axis, clockwise) }
        val avgX = rotated.map { it.x }.average().roundToInt()
        val avgY = rotated.map { it.y }.average().roundToInt()
        val avgZ = rotated.map { it.z }.average().roundToInt()
        // Keep shift minimal (only if pivot drifts far)
        val sx = if (kotlin.math.abs(avgX) >= 1) avgX else 0
        val sy = if (kotlin.math.abs(avgY) >= 1) avgY else 0
        val sz = if (kotlin.math.abs(avgZ) >= 1) avgZ else 0
        return rotated.map { Vec3i(it.x - sx, it.y - sy, it.z - sz) }
    }

    /** Returns color mapped cleanly by Y elevation layer (0..11). */
    fun colorForLayer(y: Int): Color {
        val idx = y.coerceIn(0, LayerColors.lastIndex)
        return LayerColors[idx]
    }
}
