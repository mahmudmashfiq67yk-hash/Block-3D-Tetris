package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GamePhase
import com.example.game.HapticCue
import com.example.game.TetrisViewModel
import com.example.ui.GameScreen
import com.example.ui.MenuScreen
import com.example.ui.theme.Tetris3DTheme

class MainActivity : ComponentActivity() {
    private val viewModel: TetrisViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
        )
        setContent {
            Tetris3DTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val haptic = LocalHapticFeedback.current

                LaunchedEffect(Unit) {
                    viewModel.haptics.collect { cue ->
                        when (cue) {
                            HapticCue.HARD_DROP, HapticCue.CLEAR, HapticCue.GAME_OVER -> {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            HapticCue.TAP, HapticCue.ROTATE, HapticCue.LOCK -> {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                }

                when (state.phase) {
                    GamePhase.MENU -> MenuScreen(
                        state = state,
                        onStartMode = viewModel::startGame,
                        onToggleSound = viewModel::toggleSound,
                        onToggleHaptics = viewModel::toggleHaptics,
                    )
                    GamePhase.PLAYING, GamePhase.PAUSED, GamePhase.GAME_OVER -> GameScreen(
                        state = state,
                        onOrbitCamera = viewModel::orbitCamera,
                        onToggleCameraPreset = viewModel::toggleCameraPreset,
                        onMove = viewModel::moveScreenRelative,
                        onRotate = viewModel::rotateAxis,
                        onSoftDrop = viewModel::softDrop,
                        onHardDrop = viewModel::hardDrop,
                        onHold = viewModel::holdPiece,
                        onTogglePause = viewModel::togglePause,
                        onToggleSound = viewModel::toggleSound,
                        onRestart = { viewModel.startGame(state.mode) },
                        onReturnToMenu = viewModel::returnToMenu,
                    )
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.pauseIfPlaying()
    }
}
