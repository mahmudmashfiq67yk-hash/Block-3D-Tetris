package com.example.render

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.example.game.ActivePiece
import com.example.game.CameraState
import com.example.game.GRID_D
import com.example.game.GRID_H
import com.example.game.GRID_W
import com.example.game.GridSnapshot
import com.example.game.LayerFlash
import com.example.game.Particle
import com.example.game.PieceDefinitions
import com.example.game.PieceType
import com.example.game.TetrisUiState
import com.example.game.Vec3f
import com.example.game.Vec3i
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LayerColors
import com.example.ui.theme.VioletGlow
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private data class FaceDef(
    val nx: Int,
    val ny: Int,
    val nz: Int,
    val corners: Array<Vec3f>,
)

private val CUBE_FACES: Array<FaceDef> = arrayOf(
    // +Y Top
    FaceDef(0, 1, 0, arrayOf(Vec3f(0f, 1f, 0f), Vec3f(1f, 1f, 0f), Vec3f(1f, 1f, 1f), Vec3f(0f, 1f, 1f))),
    // -Y Bottom
    FaceDef(0, -1, 0, arrayOf(Vec3f(0f, 0f, 1f), Vec3f(1f, 0f, 1f), Vec3f(1f, 0f, 0f), Vec3f(0f, 0f, 0f))),
    // +X Right
    FaceDef(1, 0, 0, arrayOf(Vec3f(1f, 0f, 1f), Vec3f(1f, 1f, 1f), Vec3f(1f, 1f, 0f), Vec3f(1f, 0f, 0f))),
    // -X Left
    FaceDef(-1, 0, 0, arrayOf(Vec3f(0f, 0f, 0f), Vec3f(0f, 1f, 0f), Vec3f(0f, 1f, 1f), Vec3f(0f, 0f, 1f))),
    // +Z Front
    FaceDef(0, 0, 1, arrayOf(Vec3f(0f, 0f, 1f), Vec3f(0f, 1f, 1f), Vec3f(1f, 1f, 1f), Vec3f(1f, 0f, 1f))),
    // -Z Back
    FaceDef(0, 0, -1, arrayOf(Vec3f(1f, 0f, 0f), Vec3f(1f, 1f, 0f), Vec3f(0f, 1f, 0f), Vec3f(0f, 0f, 0f))),
)

private class RenderQuad(
    val p0x: Float, val p0y: Float,
    val p1x: Float, val p1y: Float,
    val p2x: Float, val p2y: Float,
    val p3x: Float, val p3y: Float,
    val depth: Float,
    val fill: Color,
    val stroke: Color,
    val strokeWidth: Float,
    val highlightSpecular: Boolean = false,
)

private class Projector(
    val cx: Float,
    val cy: Float,
    val focal: Float,
    val camPos: Vec3f,
    val right: Vec3f,
    val up: Vec3f,
    val forward: Vec3f,
) {
    fun project(wx: Float, wy: Float, wz: Float): Pair<Offset, Float>? {
        val dx = wx - camPos.x
        val dy = wy - camPos.y
        val dz = wz - camPos.z
        val z = dx * forward.x + dy * forward.y + dz * forward.z
        if (z <= 0.4f) return null
        val x = dx * right.x + dy * right.y + dz * right.z
        val y = dx * up.x + dy * up.y + dz * up.z
        val scale = focal / z
        return Pair(Offset(cx + x * scale, cy - y * scale), z)
    }

    companion object {
        fun build(
            width: Float,
            height: Float,
            camera: CameraState,
            targetY: Float = GRID_H * 0.47f,
            distanceScale: Float = 1.0f,
            verticalBias: Float = 0.02f,
        ): Projector {
            val yaw = camera.yaw
            val pitch = camera.pitch
            val cosP = cos(pitch)
            val sinP = sin(pitch)
            val cosY = cos(yaw)
            val sinY = sin(yaw)

            val dist = (if (camera.pitch > 1.05f) 18.8f else 20.6f) * distanceScale
            val camPos = Vec3f(
                sinY * cosP * dist,
                targetY + sinP * dist,
                cosY * cosP * dist,
            )

            // Look direction from camera to (0, targetY, 0)
            val fwd = normalize(Vec3f(-camPos.x, targetY - camPos.y, -camPos.z))
            val worldUp = Vec3f(0f, 1f, 0f)
            // Right = fwd x worldUp
            val rawRight = cross(fwd, worldUp)
            val right = normalize(if (lenSq(rawRight) < 0.0001f) Vec3f(cosY, 0f, -sinY) else rawRight)
            // True camera Up = right x fwd
            val up = normalize(cross(right, fwd))

            val minDim = min(width, height)
            val focal = minDim * (if (camera.pitch > 1.05f) 1.52f else 1.48f)
            return Projector(
                cx = width * 0.5f,
                cy = height * (0.5f + verticalBias),
                focal = focal,
                camPos = camPos,
                right = right,
                up = up,
                forward = fwd,
            )
        }
    }
}

private fun cross(a: Vec3f, b: Vec3f) = Vec3f(
    a.y * b.z - a.z * b.y,
    a.z * b.x - a.x * b.z,
    a.x * b.y - a.y * b.x,
)

private fun lenSq(v: Vec3f) = v.x * v.x + v.y * v.y + v.z * v.z

private fun normalize(v: Vec3f): Vec3f {
    val l = sqrt(lenSq(v)).coerceAtLeast(1e-5f)
    return Vec3f(v.x / l, v.y / l, v.z / l)
}

private fun shadeColor(base: Color, nx: Int, ny: Int, nz: Int, alpha: Float = 1f, boost: Float = 0f): Color {
    // Key light upper-left-front + gentle ambient
    val lx = 0.42f
    val ly = 0.80f
    val lz = 0.43f
    val ndl = (nx * lx + ny * ly + nz * lz).coerceAtLeast(0f)
    val rim = if (nz < 0 || nx < 0) 0.08f else 0f
    val factor = (0.44f + ndl * 0.56f + rim + boost).coerceIn(0.28f, 1.32f)
    return if (factor <= 1f) {
        Color(
            red = (base.red * factor).coerceIn(0f, 1f),
            green = (base.green * factor).coerceIn(0f, 1f),
            blue = (base.blue * factor).coerceIn(0f, 1f),
            alpha = alpha,
        )
    } else {
        val whiten = (factor - 1f) * 0.72f
        lerp(base, Color.White, whiten.coerceIn(0f, 0.55f)).copy(alpha = alpha)
    }
}

@Composable
fun Tetris3DPlayfieldCanvas(
    state: TetrisUiState,
    modifier: Modifier = Modifier,
) {
    val reusablePath = remember { Path() }
    Canvas(modifier = modifier) {
        val tick = state.renderTick // Read tick to ensure redraw on animations
        if (tick < 0L) return@Canvas

        // Ambient radial spotlight beneath well
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x282156A8), Color(0x0D112046), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.56f),
                radius = min(size.width, size.height) * 0.75f,
            ),
        )

        val projector = Projector.build(
            width = size.width,
            height = size.height,
            camera = state.camera,
            targetY = GRID_H * 0.48f,
            distanceScale = 1.0f,
            verticalBias = 0.04f,
        )

        // 1. Floor grid and back cage
        drawFloorAndCage(projector, backPass = true)

        // 2. Vertical guide rails + ghost footprint
        val active = state.activePiece
        if (active != null && state.phase != com.example.game.GamePhase.MENU) {
            drawGhostGuides(projector, active, state.ghostY)
        }

        // 3. Collect all depth-sorted voxel quads (locked + ghost + active + flashes)
        val quads = ArrayList<RenderQuad>(480)
        collectLockedQuads(projector, state.grid, quads)

        if (active != null && state.phase != com.example.game.GamePhase.MENU) {
            if (state.ghostY < active.pos.y) {
                collectGhostQuads(projector, active, state.ghostY, quads)
            }
            collectActiveQuads(projector, active, quads)
        }

        if (state.flashes.isNotEmpty()) {
            collectFlashQuads(projector, state.flashes, quads)
        }

        // Sort far-to-near (painter's algorithm)
        quads.sortByDescending { it.depth }

        for (q in quads) {
            reusablePath.reset()
            reusablePath.moveTo(q.p0x, q.p0y)
            reusablePath.lineTo(q.p1x, q.p1y)
            reusablePath.lineTo(q.p2x, q.p2y)
            reusablePath.lineTo(q.p3x, q.p3y)
            reusablePath.close()

            drawPath(reusablePath, color = q.fill, style = Fill)
            if (q.strokeWidth > 0f) {
                drawPath(reusablePath, color = q.stroke, style = Stroke(width = q.strokeWidth))
            }
            if (q.highlightSpecular) {
                // Crisp subtle glossy diagonal sheen on top faces
                drawLine(
                    color = Color.White.copy(alpha = 0.24f),
                    start = Offset((q.p0x + q.p3x) * 0.5f, (q.p0y + q.p3y) * 0.5f),
                    end = Offset((q.p1x + q.p2x) * 0.5f, (q.p1y + q.p2y) * 0.5f),
                    strokeWidth = 1.2f,
                )
            }
        }

        // 4. Crisp front well rim edges for spatial containment
        drawFloorAndCage(projector, backPass = false)

        // 5. Particle burst overlay
        if (state.particles.isNotEmpty()) {
            drawParticles(projector, state.particles)
        }
    }
}

private fun DrawScope.drawFloorAndCage(projector: Projector, backPass: Boolean) {
    val halfW = GRID_W * 0.5f
    val halfD = GRID_D * 0.5f
    val topY = GRID_H.toFloat()

    if (backPass) {
        // Draw glowing floor base slab
        val f0 = projector.project(-halfW, 0f, -halfD)?.first
        val f1 = projector.project(halfW, 0f, -halfD)?.first
        val f2 = projector.project(halfW, 0f, halfD)?.first
        val f3 = projector.project(-halfW, 0f, halfD)?.first
        if (f0 != null && f1 != null && f2 != null && f3 != null) {
            val floorPath = Path().apply {
                moveTo(f0.x, f0.y); lineTo(f1.x, f1.y); lineTo(f2.x, f2.y); lineTo(f3.x, f3.y); close()
            }
            drawPath(floorPath, color = Color(0x550F234A), style = Fill)
        }

        // Floor grid lines
        val gridLineColor = ElectricCyan.copy(alpha = 0.22f)
        for (ix in 0..GRID_W) {
            val x = ix - halfW
            val a = projector.project(x, 0f, -halfD)?.first
            val b = projector.project(x, 0f, halfD)?.first
            if (a != null && b != null) {
                drawLine(gridLineColor, a, b, strokeWidth = if (ix == 0 || ix == GRID_W) 2.2f else 1.2f)
            }
        }
        for (iz in 0..GRID_D) {
            val z = iz - halfD
            val a = projector.project(-halfW, 0f, z)?.first
            val b = projector.project(halfW, 0f, z)?.first
            if (a != null && b != null) {
                drawLine(gridLineColor, a, b, strokeWidth = if (iz == 0 || iz == GRID_D) 2.2f else 1.2f)
            }
        }

        // Subtle elevation tick bands on back vertical posts
        val corners = arrayOf(
            Vec3f(-halfW, 0f, -halfD),
            Vec3f(halfW, 0f, -halfD),
            Vec3f(halfW, 0f, halfD),
            Vec3f(-halfW, 0f, halfD),
        )
        for (c in corners) {
            val bot = projector.project(c.x, 0f, c.z)?.first
            val top = projector.project(c.x, topY, c.z)?.first
            if (bot != null && top != null) {
                drawLine(Color(0x4580B5FF), bot, top, strokeWidth = 1.6f)
            }
        }

        // Layer elevation horizontal rings every 3 levels for effortless height perception
        for (y in 3 until GRID_H step 3) {
            val ringColor = LayerColors[y].copy(alpha = 0.16f)
            val c0 = projector.project(-halfW, y.toFloat(), -halfD)?.first
            val c1 = projector.project(halfW, y.toFloat(), -halfD)?.first
            val c2 = projector.project(halfW, y.toFloat(), halfD)?.first
            val c3 = projector.project(-halfW, y.toFloat(), halfD)?.first
            if (c0 != null && c1 != null && c2 != null && c3 != null) {
                drawLine(ringColor, c0, c1, strokeWidth = 1.1f)
                drawLine(ringColor, c1, c2, strokeWidth = 1.1f)
                drawLine(ringColor, c2, c3, strokeWidth = 1.1f)
                drawLine(ringColor, c3, c0, strokeWidth = 1.1f)
            }
        }
    } else {
        // Subtle luminous top opening frame
        val t0 = projector.project(-halfW, topY, -halfD)?.first
        val t1 = projector.project(halfW, topY, -halfD)?.first
        val t2 = projector.project(halfW, topY, halfD)?.first
        val t3 = projector.project(-halfW, topY, halfD)?.first
        val rim = ElectricCyan.copy(alpha = 0.36f)
        if (t0 != null && t1 != null && t2 != null && t3 != null) {
            drawLine(rim, t0, t1, strokeWidth = 1.8f)
            drawLine(rim, t1, t2, strokeWidth = 1.8f)
            drawLine(rim, t2, t3, strokeWidth = 1.8f)
            drawLine(rim, t3, t0, strokeWidth = 1.8f)
        }
    }
}

private fun DrawScope.drawGhostGuides(projector: Projector, active: ActivePiece, ghostY: Int) {
    val halfW = GRID_W * 0.5f
    val halfD = GRID_D * 0.5f
    if (ghostY >= active.pos.y) return
    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
    val guideColor = active.type.color.copy(alpha = 0.36f)

    // Draw vertical guide lines from the 4 corners of the lowest footprint voxels
    val seenXZ = HashSet<Pair<Int, Int>>()
    for (b in active.blocks) {
        val wx = active.pos.x + b.x
        val wz = active.pos.z + b.z
        if (!seenXZ.add(Pair(wx, wz))) continue
        val wyTop = (active.pos.y + b.y).toFloat()
        val wyBot = (ghostY + b.y).toFloat()
        val cx = wx - halfW + 0.5f
        val cz = wz - halfD + 0.5f
        val pTop = projector.project(cx, wyTop, cz)?.first
        val pBot = projector.project(cx, wyBot, cz)?.first
        if (pTop != null && pBot != null) {
            drawLine(guideColor, pTop, pBot, strokeWidth = 1.5f, pathEffect = dash)
        }
    }
}

private fun collectLockedQuads(
    projector: Projector,
    grid: GridSnapshot,
    out: MutableList<RenderQuad>,
) {
    val halfW = GRID_W * 0.5f
    val halfD = GRID_D * 0.5f
    for (y in 0 until GRID_H) {
        for (z in 0 until GRID_D) {
            for (x in 0 until GRID_W) {
                val cell = grid.cells[y][z][x]
                if (cell == 0) continue
                val baseColor = PieceDefinitions.colorForLayer(cell - 1)
                addCubeQuads(
                    projector = projector,
                    wx = x - halfW,
                    wy = y.toFloat(),
                    wz = z - halfD,
                    baseColor = baseColor,
                    alpha = 0.96f,
                    strokeColor = Color(0x55081020),
                    strokeWidth = 1.2f,
                    boost = 0f,
                    isGhost = false,
                    cullCheck = { nx, ny, nz ->
                        val ax = x + nx
                        val ay = y + ny
                        val az = z + nz
                        ax in 0 until GRID_W && ay in 0 until GRID_H && az in 0 until GRID_D && grid.cells[ay][az][ax] != 0
                    },
                    out = out,
                )
            }
        }
    }
}

private fun collectActiveQuads(
    projector: Projector,
    piece: ActivePiece,
    out: MutableList<RenderQuad>,
) {
    val halfW = GRID_W * 0.5f
    val halfD = GRID_D * 0.5f
    val occupied = piece.blocks.toHashSet()
    for (b in piece.blocks) {
        val x = piece.pos.x + b.x
        val y = piece.pos.y + b.y
        val z = piece.pos.z + b.z
        addCubeQuads(
            projector = projector,
            wx = x - halfW,
            wy = y.toFloat(),
            wz = z - halfD,
            baseColor = piece.type.color,
            alpha = 0.98f,
            strokeColor = Color.White.copy(alpha = 0.72f),
            strokeWidth = 1.8f,
            boost = 0.14f,
            isGhost = false,
            cullCheck = { nx, ny, nz ->
                Vec3i(b.x + nx, b.y + ny, b.z + nz) in occupied
            },
            out = out,
        )
    }
}

private fun collectGhostQuads(
    projector: Projector,
    piece: ActivePiece,
    ghostY: Int,
    out: MutableList<RenderQuad>,
) {
    val halfW = GRID_W * 0.5f
    val halfD = GRID_D * 0.5f
    val occupied = piece.blocks.toHashSet()
    for (b in piece.blocks) {
        val x = piece.pos.x + b.x
        val y = ghostY + b.y
        val z = piece.pos.z + b.z
        addCubeQuads(
            projector = projector,
            wx = x - halfW,
            wy = y.toFloat(),
            wz = z - halfD,
            baseColor = piece.type.color,
            alpha = 0.16f,
            strokeColor = piece.type.color.copy(alpha = 0.78f),
            strokeWidth = 1.4f,
            boost = 0.05f,
            isGhost = true,
            cullCheck = { nx, ny, nz ->
                Vec3i(b.x + nx, b.y + ny, b.z + nz) in occupied
            },
            out = out,
        )
    }
}

private fun collectFlashQuads(
    projector: Projector,
    flashes: List<LayerFlash>,
    out: MutableList<RenderQuad>,
) {
    val halfW = GRID_W * 0.5f
    val halfD = GRID_D * 0.5f
    for (f in flashes) {
        val t = (f.remainingSec / f.totalSec).coerceIn(0f, 1f)
        val wy = f.y.toFloat() + 0.5f
        val expand = (1f - t) * 0.35f
        val p0 = projector.project(-halfW - expand, wy, -halfD - expand) ?: continue
        val p1 = projector.project(halfW + expand, wy, -halfD - expand) ?: continue
        val p2 = projector.project(halfW + expand, wy, halfD + expand) ?: continue
        val p3 = projector.project(-halfW - expand, wy, halfD + expand) ?: continue
        val avgDepth = (p0.second + p1.second + p2.second + p3.second) * 0.25f - 0.15f
        out.add(
            RenderQuad(
                p0.first.x, p0.first.y,
                p1.first.x, p1.first.y,
                p2.first.x, p2.first.y,
                p3.first.x, p3.first.y,
                depth = avgDepth,
                fill = Color.White.copy(alpha = t * 0.72f),
                stroke = ElectricCyan.copy(alpha = t * 0.95f),
                strokeWidth = 2.6f,
            ),
        )
    }
}

private fun addCubeQuads(
    projector: Projector,
    wx: Float,
    wy: Float,
    wz: Float,
    baseColor: Color,
    alpha: Float,
    strokeColor: Color,
    strokeWidth: Float,
    boost: Float,
    isGhost: Boolean,
    cullCheck: (Int, Int, Int) -> Boolean,
    out: MutableList<RenderQuad>,
) {
    val inset = if (isGhost) 0.04f else 0.025f
    val span = 1f - inset * 2f
    val ox = wx + inset
    val oy = wy + inset
    val oz = wz + inset

    for (face in CUBE_FACES) {
        if (cullCheck(face.nx, face.ny, face.nz)) continue
        // Backface culling relative to camera position
        val fcx = ox + span * 0.5f + face.nx * span * 0.5f
        val fcy = oy + span * 0.5f + face.ny * span * 0.5f
        val fcz = oz + span * 0.5f + face.nz * span * 0.5f
        val toCamX = projector.camPos.x - fcx
        val toCamY = projector.camPos.y - fcy
        val toCamZ = projector.camPos.z - fcz
        val dot = toCamX * face.nx + toCamY * face.ny + toCamZ * face.nz
        if (dot <= 0f) continue

        val c = face.corners
        val p0 = projector.project(ox + c[0].x * span, oy + c[0].y * span, oz + c[0].z * span) ?: continue
        val p1 = projector.project(ox + c[1].x * span, oy + c[1].y * span, oz + c[1].z * span) ?: continue
        val p2 = projector.project(ox + c[2].x * span, oy + c[2].y * span, oz + c[2].z * span) ?: continue
        val p3 = projector.project(ox + c[3].x * span, oy + c[3].y * span, oz + c[3].z * span) ?: continue

        val avgDepth = (p0.second + p1.second + p2.second + p3.second) * 0.25f
        val fill = if (isGhost) {
            baseColor.copy(alpha = alpha)
        } else {
            shadeColor(baseColor, face.nx, face.ny, face.nz, alpha = alpha, boost = boost)
        }
        out.add(
            RenderQuad(
                p0.first.x, p0.first.y,
                p1.first.x, p1.first.y,
                p2.first.x, p2.first.y,
                p3.first.x, p3.first.y,
                depth = avgDepth,
                fill = fill,
                stroke = strokeColor,
                strokeWidth = strokeWidth,
                highlightSpecular = !isGhost && face.ny == 1,
            ),
        )
    }
}

private fun DrawScope.drawParticles(projector: Projector, particles: List<Particle>) {
    val halfW = GRID_W * 0.5f
    val halfD = GRID_D * 0.5f
    for (p in particles) {
        val proj = projector.project(p.x - halfW, p.y, p.z - halfD) ?: continue
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        val radius = ((p.size * projector.focal) / proj.second).coerceIn(2f, 14f) * alpha
        drawCircle(
            color = lerp(p.color, Color.White, 0.35f).copy(alpha = alpha),
            radius = radius,
            center = proj.first,
        )
    }
}

/**
 * Compact 3D mini-preview for Next (পরবর্তী) and Hold (রাখুন) pieces.
 */
@Composable
fun MiniPiece3DCanvas(
    pieceType: PieceType?,
    yaw: Float,
    modifier: Modifier = Modifier,
) {
    val reusablePath = remember { Path() }
    Canvas(modifier = modifier) {
        if (pieceType == null) return@Canvas
        val blocks = pieceType.baseBlocks
        val minX = blocks.minOf { it.x }
        val maxX = blocks.maxOf { it.x }
        val minY = blocks.minOf { it.y }
        val maxY = blocks.maxOf { it.y }
        val minZ = blocks.minOf { it.z }
        val maxZ = blocks.maxOf { it.z }

        val cxBlock = (minX + maxX + 1) * 0.5f
        val cyBlock = (minY + maxY + 1) * 0.5f
        val czBlock = (minZ + maxZ + 1) * 0.5f

        val cam = CameraState(yaw = yaw, pitch = 0.56f, targetYaw = yaw, targetPitch = 0.56f)
        val cosP = cos(cam.pitch)
        val sinP = sin(cam.pitch)
        val cosY = cos(cam.yaw)
        val sinY = sin(cam.yaw)
        val dist = 7.4f
        val camPos = Vec3f(sinY * cosP * dist, sinP * dist, cosY * cosP * dist)
        val fwd = normalize(Vec3f(-camPos.x, -camPos.y, -camPos.z))
        val right = normalize(cross(fwd, Vec3f(0f, 1f, 0f)))
        val up = normalize(cross(right, fwd))
        val projector = Projector(
            cx = size.width * 0.5f,
            cy = size.height * 0.5f,
            focal = min(size.width, size.height) * 1.55f,
            camPos = camPos,
            right = right,
            up = up,
            forward = fwd,
        )

        val occupied = blocks.toHashSet()
        val quads = ArrayList<RenderQuad>(64)
        for (b in blocks) {
            addCubeQuads(
                projector = projector,
                wx = b.x - cxBlock,
                wy = b.y - cyBlock,
                wz = b.z - czBlock,
                baseColor = pieceType.color,
                alpha = 0.98f,
                strokeColor = Color.White.copy(alpha = 0.7f),
                strokeWidth = 1.2f,
                boost = 0.1f,
                isGhost = false,
                cullCheck = { nx, ny, nz -> Vec3i(b.x + nx, b.y + ny, b.z + nz) in occupied },
                out = quads,
            )
        }
        quads.sortByDescending { it.depth }
        for (q in quads) {
            reusablePath.reset()
            reusablePath.moveTo(q.p0x, q.p0y)
            reusablePath.lineTo(q.p1x, q.p1y)
            reusablePath.lineTo(q.p2x, q.p2y)
            reusablePath.lineTo(q.p3x, q.p3y)
            reusablePath.close()
            drawPath(reusablePath, color = q.fill, style = Fill)
            drawPath(reusablePath, color = q.stroke, style = Stroke(width = q.strokeWidth))
        }
    }
}

/**
 * Hero decorative 3D orbiting voxel sculpture displayed on the Bengali start screen.
 */
@Composable
fun HeroShowcase3DCanvas(
    yaw: Float,
    modifier: Modifier = Modifier,
) {
    val reusablePath = remember { Path() }
    val demoBlocks = remember {
        listOf(
            // Base cluster
            Pair(Vec3i(-1, 0, -1), Color(0xFF06B6D4)),
            Pair(Vec3i(0, 0, -1), Color(0xFF06B6D4)),
            Pair(Vec3i(1, 0, -1), Color(0xFF2EE59D)),
            Pair(Vec3i(-1, 0, 0), Color(0xFF38BDF8)),
            Pair(Vec3i(0, 0, 0), Color(0xFFF59E0B)),
            Pair(Vec3i(1, 0, 0), Color(0xFFF97316)),
            Pair(Vec3i(0, 0, 1), Color(0xFFFF4D8D)),
            // Middle layer
            Pair(Vec3i(-1, 1, -1), VioletGlow),
            Pair(Vec3i(0, 1, -1), Color(0xFFA855F7)),
            Pair(Vec3i(0, 1, 0), Color(0xFFFACC15)),
            Pair(Vec3i(1, 1, 0), Color(0xFFFF4D8D)),
            // Floating active polycube above
            Pair(Vec3i(0, 3, 0), ElectricCyan),
            Pair(Vec3i(1, 3, 0), ElectricCyan),
            Pair(Vec3i(0, 3, 1), ElectricCyan),
            Pair(Vec3i(0, 4, 0), ElectricCyan),
        )
    }
    val occupied = remember(demoBlocks) { demoBlocks.map { it.first }.toHashSet() }

    Canvas(modifier = modifier) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x3D38E8FF), Color(0x199E6BFF), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.52f),
                radius = min(size.width, size.height) * 0.5f,
            ),
            radius = min(size.width, size.height) * 0.5f,
            center = Offset(size.width * 0.5f, size.height * 0.52f),
        )

        val pitch = 0.54f
        val cosP = cos(pitch)
        val sinP = sin(pitch)
        val cosY = cos(yaw)
        val sinY = sin(yaw)
        val dist = 9.2f
        val targetY = 1.6f
        val camPos = Vec3f(sinY * cosP * dist, targetY + sinP * dist, cosY * cosP * dist)
        val fwd = normalize(Vec3f(-camPos.x, targetY - camPos.y, -camPos.z))
        val right = normalize(cross(fwd, Vec3f(0f, 1f, 0f)))
        val up = normalize(cross(right, fwd))
        val projector = Projector(
            cx = size.width * 0.5f,
            cy = size.height * 0.52f,
            focal = min(size.width, size.height) * 1.48f,
            camPos = camPos,
            right = right,
            up = up,
            forward = fwd,
        )

        val quads = ArrayList<RenderQuad>(120)
        for ((pos, color) in demoBlocks) {
            val isFloating = pos.y >= 3
            addCubeQuads(
                projector = projector,
                wx = pos.x - 0.5f,
                wy = pos.y.toFloat(),
                wz = pos.z - 0.5f,
                baseColor = color,
                alpha = if (isFloating) 0.98f else 0.94f,
                strokeColor = if (isFloating) Color.White.copy(alpha = 0.85f) else Color(0x66061020),
                strokeWidth = if (isFloating) 1.8f else 1.3f,
                boost = if (isFloating) 0.16f else 0.04f,
                isGhost = false,
                cullCheck = { nx, ny, nz -> Vec3i(pos.x + nx, pos.y + ny, pos.z + nz) in occupied },
                out = quads,
            )
        }
        quads.sortByDescending { it.depth }
        for (q in quads) {
            reusablePath.reset()
            reusablePath.moveTo(q.p0x, q.p0y)
            reusablePath.lineTo(q.p1x, q.p1y)
            reusablePath.lineTo(q.p2x, q.p2y)
            reusablePath.lineTo(q.p3x, q.p3y)
            reusablePath.close()
            drawPath(reusablePath, color = q.fill, style = Fill)
            drawPath(reusablePath, color = q.stroke, style = Stroke(width = q.strokeWidth))
            if (q.highlightSpecular) {
                drawLine(
                    color = Color.White.copy(alpha = 0.28f),
                    start = Offset((q.p0x + q.p3x) * 0.5f, (q.p0y + q.p3y) * 0.5f),
                    end = Offset((q.p1x + q.p2x) * 0.5f, (q.p1y + q.p2y) * 0.5f),
                    strokeWidth = 1.3f,
                )
            }
        }
    }
}
