package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI

class TetrisViewModel(application: Application) : AndroidViewModel(application) {
    private val engine = Tetris3DEngine()
    private val soundEngine = SoundEngine()
    private val storage = ScoreStorage(application)

    private val _uiState = MutableStateFlow(
        TetrisUiState(
            bestScoreEasy = storage.getBestScore(GameMode.EASY_FLAT),
            bestScore3D = storage.getBestScore(GameMode.CLASSIC_3D),
            soundEnabled = storage.isSoundEnabled(),
            hapticsEnabled = storage.isHapticsEnabled(),
        ),
    )
    val uiState: StateFlow<TetrisUiState> = _uiState.asStateFlow()

    private val _haptics = MutableSharedFlow<HapticCue>(extraBufferCapacity = 8)
    val haptics: SharedFlow<HapticCue> = _haptics.asSharedFlow()

    private var loopJob: Job? = null
    private var gravityAccumSec = 0f
    private var lockDelayAccumSec = 0f
    private var menuOrbitAccum = 0f
    private var bannerTimerSec = 0f
    private val lockDelayLimitSec = 0.48f

    init {
        soundEngine.enabled = _uiState.value.soundEnabled
        startLoop()
    }

    private fun startLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                delay(16L) // ~60 FPS tick
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.08f)
                lastNs = now
                tick(dt)
            }
        }
    }

    private fun tick(dt: Float) {
        val state = _uiState.value
        val nextCam = stepCamera(state.camera, dt, state.phase == GamePhase.MENU)

        // Update transient particles and flashes even during game over fadeout
        val nextParticles = if (state.particles.isNotEmpty()) {
            state.particles.mapNotNull { p ->
                val nl = p.life - dt
                if (nl <= 0f) null
                else p.copy(
                    x = p.x + p.vx * dt,
                    y = p.y + p.vy * dt,
                    z = p.z + p.vz * dt,
                    vy = p.vy - 9.8f * dt,
                    life = nl,
                )
            }
        } else emptyList()

        val nextFlashes = if (state.flashes.isNotEmpty()) {
            state.flashes.mapNotNull { f ->
                val nr = f.remainingSec - dt
                if (nr <= 0f) null else f.copy(remainingSec = nr)
            }
        } else emptyList()

        if (bannerTimerSec > 0f) {
            bannerTimerSec = (bannerTimerSec - dt).coerceAtLeast(0f)
        }
        val nextBanner = if (bannerTimerSec > 0f) state.lastClearBanner else 0

        if (state.phase == GamePhase.PLAYING && !engine.isGameOver) {
            gravityAccumSec += dt
            val interval = engine.dropIntervalSec()
            if (gravityAccumSec >= interval) {
                gravityAccumSec = 0f
                val movedDown = engine.softDrop()
                if (movedDown) {
                    lockDelayAccumSec = 0f
                }
            }

            // Lock delay when resting on stack/floor so player can slide or rotate
            val active = engine.activePiece
            val grounded = active != null && engine.computeGhostY() == active.pos.y
            if (grounded) {
                lockDelayAccumSec += dt
                if (lockDelayAccumSec >= lockDelayLimitSec) {
                    lockDelayAccumSec = 0f
                    gravityAccumSec = 0f
                    val res = engine.lockActivePiece()
                    applyLockResult(res, hardDropped = false, nextCam, nextParticles, nextFlashes)
                    return
                }
            } else {
                lockDelayAccumSec = 0f
            }

            _uiState.update {
                it.copy(
                    grid = engine.snapshotGrid(),
                    activePiece = engine.activePiece,
                    ghostY = engine.computeGhostY(),
                    nextPiece = engine.nextPiece,
                    holdPiece = engine.holdPiece,
                    holdUsedThisTurn = engine.holdUsedThisTurn,
                    score = engine.score,
                    level = engine.level,
                    layersCleared = engine.layersCleared,
                    combo = engine.combo,
                    lastClearBanner = nextBanner,
                    camera = nextCam,
                    flashes = nextFlashes,
                    particles = nextParticles,
                    renderTick = it.renderTick + 1L,
                )
            }
        } else {
            val needUpdate = nextCam != state.camera ||
                nextParticles.isNotEmpty() || state.particles.isNotEmpty() ||
                nextFlashes.isNotEmpty() || state.flashes.isNotEmpty() ||
                nextBanner != state.lastClearBanner ||
                state.phase == GamePhase.MENU
            if (needUpdate) {
                _uiState.update {
                    it.copy(
                        camera = nextCam,
                        flashes = nextFlashes,
                        particles = nextParticles,
                        lastClearBanner = nextBanner,
                        renderTick = it.renderTick + 1L,
                    )
                }
            }
        }
    }

    private fun stepCamera(cam: CameraState, dt: Float, isMenu: Boolean): CameraState {
        if (isMenu) {
            menuOrbitAccum += dt * 0.42f
            return cam.copy(
                yaw = 0.65f + menuOrbitAccum,
                pitch = 0.52f,
                targetYaw = 0.65f + menuOrbitAccum,
                targetPitch = 0.52f,
            )
        }
        val lerp = (dt * 10f).coerceAtMost(1f)
        val ny = cam.yaw + (cam.targetYaw - cam.yaw) * lerp
        val np = cam.pitch + (cam.targetPitch - cam.pitch) * lerp
        return cam.copy(yaw = ny, pitch = np)
    }

    fun startGame(mode: GameMode = _uiState.value.mode) {
        engine.startNewGame(mode)
        gravityAccumSec = 0f
        lockDelayAccumSec = 0f
        bannerTimerSec = 0f
        val isoCam = CameraState(
            yaw = 0.66f,
            pitch = 0.55f,
            targetYaw = 0.66f,
            targetPitch = 0.55f,
            preset = CameraPreset.ISOMETRIC,
        )
        _uiState.update {
            it.copy(
                phase = GamePhase.PLAYING,
                mode = mode,
                grid = engine.snapshotGrid(),
                activePiece = engine.activePiece,
                ghostY = engine.computeGhostY(),
                nextPiece = engine.nextPiece,
                holdPiece = engine.holdPiece,
                holdUsedThisTurn = false,
                score = 0,
                level = 1,
                layersCleared = 0,
                combo = 0,
                lastClearBanner = 0,
                isNewHighScore = false,
                camera = isoCam,
                flashes = emptyList(),
                particles = emptyList(),
                showDragHint = true,
            )
        }
        haptic(HapticCue.TAP)
    }

    fun togglePause() {
        _uiState.update {
            when (it.phase) {
                GamePhase.PLAYING -> it.copy(phase = GamePhase.PAUSED)
                GamePhase.PAUSED -> it.copy(phase = GamePhase.PLAYING)
                else -> it
            }
        }
    }

    fun pauseIfPlaying() {
        if (_uiState.value.phase == GamePhase.PLAYING) {
            _uiState.update { it.copy(phase = GamePhase.PAUSED) }
        }
    }

    fun returnToMenu() {
        _uiState.update {
            it.copy(
                phase = GamePhase.MENU,
                flashes = emptyList(),
                particles = emptyList(),
                lastClearBanner = 0,
            )
        }
    }

    fun moveScreenRelative(screenRight: Int, screenForward: Int) {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        val yaw = _uiState.value.camera.yaw
        if (engine.moveCameraRelative(yaw, screenRight, screenForward)) {
            lockDelayAccumSec = 0f
            soundEngine.play(SoundCue.MOVE)
            haptic(HapticCue.TAP)
            syncPieceState()
        }
    }

    fun rotateAxis(axis: Axis) {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        if (engine.rotate(axis, clockwise = true)) {
            lockDelayAccumSec = 0f
            soundEngine.play(SoundCue.ROTATE)
            haptic(HapticCue.ROTATE)
            syncPieceState()
        }
    }

    fun softDrop() {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        if (engine.manualSoftDrop()) {
            gravityAccumSec = 0f
            lockDelayAccumSec = 0f
            soundEngine.play(SoundCue.SOFT_DROP)
            haptic(HapticCue.TAP)
            syncPieceState()
        }
    }

    fun hardDrop() {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        gravityAccumSec = 0f
        lockDelayAccumSec = 0f
        val res = engine.hardDrop()
        val state = _uiState.value
        applyLockResult(res, hardDropped = true, state.camera, state.particles, state.flashes)
    }

    fun holdPiece() {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        if (engine.holdCurrentPiece()) {
            gravityAccumSec = 0f
            lockDelayAccumSec = 0f
            soundEngine.play(SoundCue.HOLD)
            haptic(HapticCue.TAP)
            syncPieceState()
        }
    }

    fun orbitCamera(dragDx: Float, dragDy: Float) {
        _uiState.update { state ->
            val sensitivity = 0.0082f
            val newYaw = wrapAngle(state.camera.targetYaw - dragDx * sensitivity)
            val newPitch = (state.camera.targetPitch + dragDy * sensitivity).coerceIn(0.22f, 1.38f)
            val preset = if (newPitch > 1.12f) CameraPreset.TOP_DOWN else CameraPreset.ISOMETRIC
            state.copy(
                camera = state.camera.copy(
                    targetYaw = newYaw,
                    targetPitch = newPitch,
                    preset = preset,
                ),
                showDragHint = false,
            )
        }
    }

    fun toggleCameraPreset() {
        _uiState.update { state ->
            val isTop = state.camera.preset == CameraPreset.TOP_DOWN
            val targetPreset = if (isTop) CameraPreset.ISOMETRIC else CameraPreset.TOP_DOWN
            val targetPitch = if (isTop) 0.55f else 1.30f
            val targetYaw = if (isTop) 0.66f else 0.0f
            state.copy(
                camera = state.camera.copy(
                    targetYaw = targetYaw,
                    targetPitch = targetPitch,
                    preset = targetPreset,
                ),
                showDragHint = false,
            )
        }
        haptic(HapticCue.TAP)
    }

    fun resetCamera() {
        _uiState.update { state ->
            state.copy(
                camera = state.camera.copy(
                    targetYaw = 0.66f,
                    targetPitch = 0.55f,
                    preset = CameraPreset.ISOMETRIC,
                ),
            )
        }
        haptic(HapticCue.TAP)
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        soundEngine.enabled = next
        storage.setSoundEnabled(next)
        _uiState.update { it.copy(soundEnabled = next) }
        if (next) soundEngine.play(SoundCue.MOVE)
    }

    fun toggleHaptics() {
        val next = !_uiState.value.hapticsEnabled
        storage.setHapticsEnabled(next)
        _uiState.update { it.copy(hapticsEnabled = next) }
        if (next) haptic(HapticCue.TAP)
    }

    private fun applyLockResult(
        res: Tetris3DEngine.LockResult,
        hardDropped: Boolean,
        cam: CameraState,
        existingParticles: List<Particle>,
        existingFlashes: List<LayerFlash>,
    ) {
        val newFlashes = existingFlashes + res.clearedLayers.map { LayerFlash(it, 0.44f, 0.44f) }
        val newParticles = existingParticles + res.particles
        var isNewBest = false

        when {
            res.gameOver -> {
                isNewBest = storage.saveBestScore(engine.mode, engine.score)
                soundEngine.play(SoundCue.GAME_OVER)
                haptic(HapticCue.GAME_OVER)
            }
            res.clearedLayers.isNotEmpty() -> {
                bannerTimerSec = 1.25f
                if (res.leveledUp) {
                    soundEngine.play(SoundCue.LEVEL_UP)
                } else {
                    soundEngine.play(SoundCue.LAYER_CLEAR)
                }
                haptic(HapticCue.CLEAR)
            }
            hardDropped -> {
                soundEngine.play(SoundCue.HARD_DROP)
                haptic(HapticCue.HARD_DROP)
            }
            else -> {
                soundEngine.play(SoundCue.LOCK)
                haptic(HapticCue.LOCK)
            }
        }

        val bestEasy = storage.getBestScore(GameMode.EASY_FLAT)
        val best3D = storage.getBestScore(GameMode.CLASSIC_3D)

        _uiState.update {
            it.copy(
                phase = if (res.gameOver) GamePhase.GAME_OVER else it.phase,
                grid = engine.snapshotGrid(),
                activePiece = engine.activePiece,
                ghostY = engine.computeGhostY(),
                nextPiece = engine.nextPiece,
                holdPiece = engine.holdPiece,
                holdUsedThisTurn = engine.holdUsedThisTurn,
                score = engine.score,
                bestScoreEasy = bestEasy,
                bestScore3D = best3D,
                isNewHighScore = isNewBest || it.isNewHighScore,
                level = engine.level,
                layersCleared = engine.layersCleared,
                combo = engine.combo,
                lastClearBanner = if (res.clearedLayers.isNotEmpty()) res.clearedLayers.size else it.lastClearBanner,
                camera = cam,
                flashes = newFlashes,
                particles = newParticles,
                renderTick = it.renderTick + 1L,
            )
        }
    }

    private fun syncPieceState() {
        _uiState.update {
            it.copy(
                activePiece = engine.activePiece,
                ghostY = engine.computeGhostY(),
                nextPiece = engine.nextPiece,
                holdPiece = engine.holdPiece,
                holdUsedThisTurn = engine.holdUsedThisTurn,
                score = engine.score,
                renderTick = it.renderTick + 1L,
            )
        }
    }

    private fun haptic(cue: HapticCue) {
        if (_uiState.value.hapticsEnabled) {
            _haptics.tryEmit(cue)
        }
    }

    private fun wrapAngle(angle: Float): Float {
        var a = angle
        val twoPi = (2.0 * PI).toFloat()
        while (a > PI) a -= twoPi
        while (a < -PI) a += twoPi
        return a
    }

    override fun onCleared() {
        super.onCleared()
        loopJob?.cancel()
        soundEngine.release()
    }
}
