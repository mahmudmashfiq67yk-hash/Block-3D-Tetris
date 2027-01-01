package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.Axis
import com.example.game.CameraPreset
import com.example.game.GamePhase
import com.example.game.PieceType
import com.example.game.TetrisUiState
import com.example.render.MiniPiece3DCanvas
import com.example.render.Tetris3DPlayfieldCanvas
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralMagenta
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.GlassSurfaceStrong
import com.example.ui.theme.ObsidianBgBottom
import com.example.ui.theme.ObsidianBgTop
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GameScreen(
    state: TetrisUiState,
    onOrbitCamera: (dx: Float, dy: Float) -> Unit,
    onToggleCameraPreset: () -> Unit,
    onMove: (screenRight: Int, screenForward: Int) -> Unit,
    onRotate: (Axis) -> Unit,
    onSoftDrop: () -> Unit,
    onHardDrop: () -> Unit,
    onHold: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleSound: () -> Unit,
    onRestart: () -> Unit,
    onReturnToMenu: () -> Unit,
) {
    BackHandler {
        when (state.phase) {
            GamePhase.PLAYING -> onTogglePause()
            GamePhase.PAUSED -> onTogglePause()
            GamePhase.GAME_OVER -> onReturnToMenu()
            else -> {}
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianBgTop, Color(0xFF0A1024), ObsidianBgBottom),
                ),
            ),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top HUD bar with Score, Level, Layers, Camera preset, Sound, Pause
            GameTopHud(
                state = state,
                onToggleCameraPreset = onToggleCameraPreset,
                onToggleSound = onToggleSound,
                onTogglePause = onTogglePause,
            )

            // Main 3D Playfield Viewport with touch drag orbit & floating mini previews
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onOrbitCamera(dragAmount.x, dragAmount.y)
                        }
                    },
            ) {
                Tetris3DPlayfieldCanvas(
                    state = state,
                    modifier = Modifier.fillMaxSize(),
                )

                // Floating Hold (রাখুন) 3D mini preview on top-left (tap to hold/swap!)
                MiniPieceCard(
                    label = stringResource(R.string.label_hold),
                    piece = state.holdPiece,
                    yaw = state.camera.yaw,
                    dimmed = state.holdUsedThisTurn,
                    contentDesc = stringResource(R.string.cd_hold_piece),
                    tag = "btn_hold_piece",
                    onClick = onHold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 12.dp, top = 6.dp),
                )

                // Floating Next (পরবর্তী) 3D mini preview on top-right
                MiniPieceCard(
                    label = stringResource(R.string.label_next),
                    piece = state.nextPiece,
                    yaw = state.camera.yaw,
                    dimmed = false,
                    contentDesc = stringResource(R.string.label_next),
                    tag = "next_piece_preview",
                    onClick = null,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 12.dp, top = 6.dp),
                )

                // Combo / Layer Clear celebration badge
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.lastClearBanner > 0,
                    enter = fadeIn() + scaleIn(initialScale = 0.75f),
                    exit = fadeOut() + scaleOut(targetScale = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = EmeraldPulse.copy(alpha = 0.92f),
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.65f)),
                    ) {
                        Text(
                            text = if (state.combo > 1) {
                                stringResource(R.string.label_combo, state.combo)
                            } else {
                                "+${state.lastClearBanner} ${stringResource(R.string.label_layers)}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF061614),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }

                // First-play drag-to-orbit subtle hint pill
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.showDragHint && state.phase == GamePhase.PLAYING,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = GlassPanel,
                        border = BorderStroke(1.dp, GlassBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = stringResource(R.string.hint_drag_rotate),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }

            // Bottom Ergonomic Control Deck
            GameControlDeck(
                onMove = onMove,
                onRotate = onRotate,
                onSoftDrop = onSoftDrop,
                onHardDrop = onHardDrop,
            )
        }

        // Pause Overlay
        AnimatedVisibility(
            visible = state.phase == GamePhase.PAUSED,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            GameOverlayCard(
                title = stringResource(R.string.paused_title),
                accent = ElectricCyan,
                score = state.score,
                best = state.activeBestScore,
                layers = state.layersCleared,
                isNewHigh = false,
                primaryText = stringResource(R.string.btn_resume),
                primaryIcon = Icons.Rounded.PlayArrow,
                primaryTag = "btn_resume_game",
                onPrimary = onTogglePause,
                onRestart = onRestart,
                onMenu = onReturnToMenu,
            )
        }

        // Game Over Overlay
        AnimatedVisibility(
            visible = state.phase == GamePhase.GAME_OVER,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            GameOverlayCard(
                title = stringResource(R.string.game_over_title),
                accent = CoralMagenta,
                score = state.score,
                best = state.activeBestScore,
                layers = state.layersCleared,
                isNewHigh = state.isNewHighScore,
                primaryText = stringResource(R.string.btn_play_again),
                primaryIcon = Icons.Rounded.Refresh,
                primaryTag = "btn_play_again",
                onPrimary = onRestart,
                onRestart = null,
                onMenu = onReturnToMenu,
            )
        }
    }
}

@Composable
private fun GameTopHud(
    state: TetrisUiState,
    onToggleCameraPreset: () -> Unit,
    onToggleSound: () -> Unit,
    onTogglePause: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Score & stats pill
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(18.dp),
            color = GlassPanel,
            border = BorderStroke(1.dp, GlassBorder),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HudStat(label = stringResource(R.string.label_score), value = state.score.toString(), valueColor = TextPrimary)
                HudStat(label = stringResource(R.string.label_level), value = state.level.toString(), valueColor = ElectricCyan)
                HudStat(label = stringResource(R.string.label_layers), value = state.layersCleared.toString(), valueColor = AmberGold)
            }
        }

        // Camera View Toggle (থ্রিডি / টপ-ডাউন)
        val isTop = state.camera.preset == CameraPreset.TOP_DOWN
        Surface(
            onClick = onToggleCameraPreset,
            shape = RoundedCornerShape(14.dp),
            color = if (isTop) ElectricCyan.copy(alpha = 0.2f) else GlassPanel,
            border = BorderStroke(1.dp, if (isTop) ElectricCyan.copy(alpha = 0.7f) else GlassBorder),
            modifier = Modifier
                .size(48.dp)
                .testTag("btn_camera_toggle")
                .semantics { contentDescription = "Toggle camera" },
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Cameraswitch,
                    contentDescription = null,
                    tint = if (isTop) ElectricCyan else TextPrimary,
                    modifier = Modifier.size(19.dp),
                )
                Text(
                    text = if (isTop) "TOP" else "3D",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    color = if (isTop) ElectricCyan else TextSecondary,
                )
            }
        }

        // Sound toggle
        Surface(
            onClick = onToggleSound,
            shape = CircleShape,
            color = GlassPanel,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .size(48.dp)
                .testTag("btn_hud_sound")
                .semantics {
                    contentDescription = if (state.soundEnabled) "Sound on" else "Sound off"
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (state.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                    contentDescription = null,
                    tint = if (state.soundEnabled) ElectricCyan else TextMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Pause button
        Surface(
            onClick = onTogglePause,
            shape = CircleShape,
            color = GlassPanel,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .size(48.dp)
                .testTag("btn_pause_game")
                .semantics { contentDescription = "Pause" },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Pause,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun HudStat(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
        )
        Text(
            text = value,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = valueColor,
        )
    }
}

@Composable
private fun MiniPieceCard(
    label: String,
    piece: PieceType?,
    yaw: Float,
    dimmed: Boolean,
    contentDesc: String,
    tag: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (dimmed) TextMuted.copy(alpha = 0.6f) else TextSecondary,
            )
            Box(
                modifier = Modifier.size(56.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (piece != null) {
                    MiniPiece3DCanvas(
                        pieceType = piece,
                        yaw = yaw,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = "—",
                        color = TextMuted.copy(alpha = 0.5f),
                        fontSize = 16.sp,
                    )
                }
            }
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            color = GlassPanel.copy(alpha = if (dimmed) 0.52f else 0.85f),
            border = BorderStroke(1.dp, if (dimmed) GlassBorder.copy(alpha = 0.35f) else GlassBorder),
            modifier = modifier
                .testTag(tag)
                .semantics { contentDescription = contentDesc },
            content = content,
        )
    } else {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = GlassPanel.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, GlassBorder),
            modifier = modifier.testTag(tag),
            content = content,
        )
    }
}

@Composable
private fun GameOverlayCard(
    title: String,
    accent: Color,
    score: Int,
    best: Int,
    layers: Int,
    isNewHigh: Boolean,
    primaryText: String,
    primaryIcon: androidx.compose.ui.graphics.vector.ImageVector,
    primaryTag: String,
    onPrimary: () -> Unit,
    onRestart: (() -> Unit)?,
    onMenu: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8060914)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF101933),
            border = BorderStroke(1.4.dp, accent.copy(alpha = 0.65f)),
            tonalElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = accent,
                    textAlign = TextAlign.Center,
                )

                if (isNewHigh) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmberGold.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = AmberGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.new_high_score),
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberGold,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = GlassSurfaceStrong,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        HudStat(stringResource(R.string.label_score), score.toString(), TextPrimary)
                        HudStat(stringResource(R.string.label_best), best.toString(), AmberGold)
                        HudStat(stringResource(R.string.label_layers), layers.toString(), ElectricCyan)
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF070B16),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag(primaryTag),
                ) {
                    Icon(
                        imageVector = primaryIcon,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = primaryText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (onRestart != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onRestart,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_restart_game"),
                    ) {
                        Text(
                            text = stringResource(R.string.btn_restart),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onMenu,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, GlassBorder.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_return_menu"),
                ) {
                    Text(
                        text = stringResource(R.string.btn_menu),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary,
                    )
                }
            }
        }
    }
}
