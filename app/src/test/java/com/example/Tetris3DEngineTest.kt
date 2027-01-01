package com.example

import com.example.game.Axis
import com.example.game.GameMode
import com.example.game.PieceDefinitions
import com.example.game.Tetris3DEngine
import com.example.game.Vec3i
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.random.Random

class Tetris3DEngineTest {

    @Test
    fun rotateBlock_fourQuarterTurnsReturnsIdentity() {
        val original = Vec3i(1, 2, -1)
        for (axis in Axis.entries) {
            var cur = original
            repeat(4) { cur = PieceDefinitions.rotateBlock(cur, axis, clockwise = true) }
            assertEquals("Axis $axis should return to identity after 4 rotations", original, cur)
        }
    }

    @Test
    fun cameraRelativeDelta_matchesCardinalYaw() {
        // Yaw = 0 -> camera on +Z looking toward -Z
        assertEquals(Pair(1, 0), Tetris3DEngine.cameraRelativeDelta(0f, screenRight = 1, screenForward = 0))
        assertEquals(Pair(-1, 0), Tetris3DEngine.cameraRelativeDelta(0f, screenRight = -1, screenForward = 0))
        assertEquals(Pair(0, -1), Tetris3DEngine.cameraRelativeDelta(0f, screenRight = 0, screenForward = 1))
        assertEquals(Pair(0, 1), Tetris3DEngine.cameraRelativeDelta(0f, screenRight = 0, screenForward = -1))

        // Yaw = PI/2 -> camera on +X looking toward -X
        val yaw90 = (PI / 2.0).toFloat()
        assertEquals(Pair(-1, 0), Tetris3DEngine.cameraRelativeDelta(yaw90, screenRight = 0, screenForward = 1))
        assertEquals(Pair(0, -1), Tetris3DEngine.cameraRelativeDelta(yaw90, screenRight = 1, screenForward = 0))
    }

    @Test
    fun startGame_spawnsValidPieceAndGhost() {
        val engine = Tetris3DEngine(Random(42))
        engine.startNewGame(GameMode.CLASSIC_3D)
        val piece = engine.activePiece
        assertNotNull(piece)
        assertNotNull(engine.nextPiece)
        assertTrue(engine.canPlace(piece!!.blocks, piece.pos))
        assertTrue(engine.computeGhostY() <= piece.pos.y)
        assertEquals(0, engine.computeGhostY())
    }

    @Test
    fun hardDrop_locksPieceAndAwardsScore() {
        val engine = Tetris3DEngine(Random(123))
        engine.startNewGame(GameMode.EASY_FLAT)
        val result = engine.hardDrop()
        assertFalse(result.gameOver)
        assertTrue(engine.score > 0)
        val grid = engine.snapshotGrid()
        val filledCount = grid.cells.sumOf { layer -> layer.sumOf { row -> row.count { it != 0 } } }
        assertTrue(filledCount >= 2)
    }

    @Test
    fun holdPiece_swapsOncePerTurn() {
        val engine = Tetris3DEngine(Random(7))
        engine.startNewGame(GameMode.CLASSIC_3D)
        val firstId = engine.activePiece!!.type.id
        assertTrue(engine.holdCurrentPiece())
        assertEquals(firstId, engine.holdPiece?.id)
        // Cannot hold twice on the same turn
        assertFalse(engine.holdCurrentPiece())
    }

    @Test
    fun rotateWithWallKick_keepsPieceInBounds() {
        val engine = Tetris3DEngine(Random(99))
        engine.startNewGame(GameMode.CLASSIC_3D)
        // Push to far right edge
        repeat(6) { engine.move(1, 0) }
        engine.rotate(Axis.Y)
        engine.rotate(Axis.X)
        engine.rotate(Axis.Z)
        val active = engine.activePiece!!
        assertTrue(engine.canPlace(active.blocks, active.pos))
    }
}
