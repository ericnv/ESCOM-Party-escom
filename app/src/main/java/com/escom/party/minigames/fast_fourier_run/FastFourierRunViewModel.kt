package com.escom.party.minigames.fast_fourier_run

import com.escom.party.game.GameSession
import com.escom.party.model.GameEvent
import com.escom.party.model.MinigameOutcome
import com.escom.party.model.Player
import com.escom.party.network.MultiplayerManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlin.math.sin

// ── Modelos del minijuego ─────────────────────────────────────────────────────

enum class WaveType(val displayName: String) {
    SINE    ("Onda Senoidal"),
    SQUARE  ("Onda Cuadrada"),
    SAWTOOTH("Diente de Sierra")
}

data class FFObstacle(
    val id: Int,
    val x: Float,       // posición horizontal [0..1.2], se mueve hacia la izquierda
    val height: Float,  // altura normalizada del obstáculo [0.1..0.55]
    val waveType: WaveType
)

enum class FFRunPhase {
    WAITING_START,    // Esperando que el jugador actual pulse "Listo"
    COUNTDOWN,        // Cuenta regresiva 3-2-1
    PLAYING,          // En juego
    PLAYER_FINISHED,  // Este jugador terminó (local: esperar al siguiente)
    ALL_FINISHED      // Todos terminaron, mostrar resultados
}

data class FFRunState(
    val phase: FFRunPhase = FFRunPhase.WAITING_START,
    // ── Física ──────────────────────────────────────────────────────────────
    val playerY: Float = 0f,
    val playerVelocityY: Float = 0f,
    val isOnGround: Boolean = true,
    val isDead: Boolean = false,
    // ── Mundo ───────────────────────────────────────────────────────────────
    val obstacles: List<FFObstacle> = emptyList(),
    val currentWaveType: WaveType = WaveType.SINE,
    // ── Progreso ────────────────────────────────────────────────────────────
    val score: Int = 0,
    val timeLeft: Int = 30,
    val countdownValue: Int = 3,
    // ── Multijugador ────────────────────────────────────────────────────────
    val currentLocalPlayerIndex: Int = 0,
    val playerScores: Map<String, Int> = emptyMap(),
    val playersFinished: Set<String> = emptySet()
)

// ── ViewModel ─────────────────────────────────────────────────────────────────

/**
 * ViewModel del minijuego Fast Fourier Run.
 *
 * MODO LOCAL: jugadores toman turnos en el mismo dispositivo.
 *   - Cada jugador juega 30 segundos con los mismos obstáculos.
 *   - Al terminar, "pasa el teléfono" al siguiente.
 *   - Al final, se calcula ranking por score.
 *
 * MODO BLUETOOTH: todos juegan simultáneamente en sus dispositivos.
 *   - Cada dispositivo genera y juega su propia run.
 *   - Al terminar, envía su score por la red.
 *   - Cuando todos reportaron, se calcula el ranking.
 */
class FastFourierRunViewModel(
    private val localPlayer: Player,
    private val allPlayers: List<Player>,
    private val multiplayerManager: MultiplayerManager,
    private val isLocalMultiplayer: Boolean
) {
    private val scope = CoroutineScope(Job() + Dispatchers.Main)

    private val _state = MutableStateFlow(
        FFRunState(playerScores = allPlayers.associate { it.id to 0 })
    )
    val state: StateFlow<FFRunState> = _state.asStateFlow()

    // Constantes de física
    private val gravity       = -0.004f
    private val jumpForce     = 0.11f
    private val obstacleSpeed = 0.006f

    // Control del loop
    private var gameLoopJob: Job? = null
    private var timerJob: Job? = null
    private var frameCount = 0
    private var obstacleIdCounter = 0
    private var spawnInterval = 100  // frames entre obstáculos

    init {
        scope.launch {
            multiplayerManager.incomingEvents.collect { event ->
                handleNetworkEvent(event)
            }
        }
    }

    // ── API pública ───────────────────────────────────────────────────────────

    /** El jugador actual toca "Listo" en la pantalla de espera. */
    fun onReadyPressed() = startCountdown()

    /** Toca la pantalla para saltar. */
    fun onJump() {
        if (_state.value.phase != FFRunPhase.PLAYING) return
        if (!_state.value.isOnGround || _state.value.isDead) return
        _state.value = _state.value.copy(
            playerVelocityY = jumpForce,
            isOnGround      = false
        )
    }

    /** En modo local: el siguiente jugador toca "Listo, es mi turno". */
    fun onNextPlayerReady() = startCountdown()

    // ── Flujo interno ─────────────────────────────────────────────────────────

    private fun startCountdown() {
        scope.launch {
            _state.value = _state.value.copy(phase = FFRunPhase.COUNTDOWN, countdownValue = 3)
            for (i in 3 downTo 1) {
                _state.value = _state.value.copy(countdownValue = i)
                delay(900L)
            }
            beginRun()
        }
    }

    private fun beginRun() {
        frameCount        = 0
        obstacleIdCounter = 0
        spawnInterval     = 100

        _state.value = _state.value.copy(
            phase           = FFRunPhase.PLAYING,
            playerY         = 0f,
            playerVelocityY = 0f,
            isOnGround      = true,
            isDead          = false,
            obstacles       = emptyList(),
            score           = 0,
            timeLeft        = 30,
            currentWaveType = WaveType.SINE
        )

        timerJob?.cancel()
        timerJob = scope.launch {
            for (remaining in 29 downTo 0) {
                delay(1000L)
                if (_state.value.phase != FFRunPhase.PLAYING) break
                _state.value = _state.value.copy(timeLeft = remaining)
                if (remaining == 0) finishRun()
            }
        }

        gameLoopJob?.cancel()
        gameLoopJob = scope.launch {
            while (_state.value.phase == FFRunPhase.PLAYING && !_state.value.isDead) {
                tick()
                delay(16L)
            }
        }
    }

    private fun tick() {
        val s = _state.value
        if (s.isDead || s.phase != FFRunPhase.PLAYING) return
        frameCount++

        // ── Física del jugador ──────────────────────────────────────────────
        var playerY   = s.playerY
        var velocityY = s.playerVelocityY
        var onGround  = s.isOnGround

        if (!onGround) {
            velocityY += gravity
            playerY   += velocityY
            if (playerY <= 0f) {
                playerY   = 0f
                velocityY = 0f
                onGround  = true
            }
        }

        // ── Obstáculos ──────────────────────────────────────────────────────
        var obstacles = s.obstacles.map { it.copy(x = it.x - obstacleSpeed) }
        val scored    = obstacles.count { it.x < -0.12f }
        obstacles     = obstacles.filter { it.x >= -0.12f }

        // Cambiar tipo de onda cada cierta cantidad de frames
        val waveType = WaveType.values()[(frameCount / 600) % 3]

        // Generar obstáculo nuevo
        if (frameCount % spawnInterval == 0) {
            obstacles = obstacles + generateObstacle(waveType)
            if (spawnInterval > 60) spawnInterval -= 1  // va acelerando
        }

        // ── Colisión (círculo vs AABB) ──────────────────────────────────────
        val px = 0.2f
        val py = playerY + 0.05f
        val pr = 0.045f
        val collision = obstacles.any { obs ->
            val closestX = px.coerceIn(obs.x - 0.035f, obs.x + 0.035f)
            val closestY = py.coerceIn(0f, obs.height)
            val dx = px - closestX
            val dy = py - closestY
            (dx * dx + dy * dy) < (pr * pr)
        }

        _state.value = s.copy(
            playerY         = playerY,
            playerVelocityY = velocityY,
            isOnGround      = onGround,
            obstacles       = obstacles,
            score           = s.score + scored,
            currentWaveType = waveType
        )

        if (collision) {
            gameLoopJob?.cancel()
            timerJob?.cancel()
            _state.value = _state.value.copy(isDead = true)
            scope.launch { delay(600L); finishRun() }
        }
    }

    private fun generateObstacle(waveType: WaveType): FFObstacle {
        val t = frameCount * 0.05f
        val height = when (waveType) {
            WaveType.SINE ->
                0.15f + 0.16f * ((sin(t.toDouble()) + 1.0) / 2.0).toFloat()
            WaveType.SQUARE ->
                if ((frameCount / spawnInterval) % 2 == 0) 0.34f else 0.16f
            WaveType.SAWTOOTH -> {
                val pos = (frameCount / spawnInterval) % 5
                0.12f + pos * 0.055f
            }
        }
        return FFObstacle(
            id       = obstacleIdCounter++,
            x        = 1.1f,
            height   = height.coerceIn(0.1f, 0.55f),
            waveType = waveType
        )
    }

    private fun finishRun() {
        timerJob?.cancel()
        gameLoopJob?.cancel()

        val finalScore    = _state.value.score
        val currentPlayer = if (isLocalMultiplayer)
            allPlayers.getOrNull(_state.value.currentLocalPlayerIndex) ?: localPlayer
        else
            localPlayer

        val updatedScores = _state.value.playerScores.toMutableMap()
        updatedScores[currentPlayer.id] = finalScore

        // Siempre notificamos por red (en local modo hace loopback, en bt viaja al otro)
        scope.launch {
            multiplayerManager.sendEvent(
                GameEvent.MinigameAction(
                    playerId = localPlayer.id,
                    action   = "FFR_SCORE",
                    payload  = finalScore.toString()
                )
            )
        }

        if (isLocalMultiplayer) {
            val nextIdx = _state.value.currentLocalPlayerIndex + 1
            if (nextIdx >= allPlayers.size) {
                // Todos jugaron en este dispositivo
                _state.value = _state.value.copy(
                    phase           = FFRunPhase.ALL_FINISHED,
                    playerScores    = updatedScores,
                    playersFinished = allPlayers.map { it.id }.toSet()
                )
                deliverOutcome(updatedScores)
            } else {
                // Siguiente turno local
                _state.value = _state.value.copy(
                    phase                   = FFRunPhase.PLAYER_FINISHED,
                    playerScores            = updatedScores,
                    currentLocalPlayerIndex = nextIdx
                )
            }
        } else {
            // Bluetooth: esperar a que todos reporten
            val finished = _state.value.playersFinished + localPlayer.id
            val allDone  = finished.size >= allPlayers.size
            _state.value = _state.value.copy(
                phase           = if (allDone) FFRunPhase.ALL_FINISHED else FFRunPhase.PLAYER_FINISHED,
                playerScores    = updatedScores,
                playersFinished = finished
            )
            if (allDone) deliverOutcome(updatedScores)
        }
    }

    private fun deliverOutcome(scores: Map<String, Int>) {
        val rankings = scores.entries.sortedByDescending { it.value }.map { it.key }
        GameSession.onMinigameFinished?.invoke(MinigameOutcome(rankings = rankings))
        GameSession.onMinigameFinished = null
    }

    private fun handleNetworkEvent(event: GameEvent) {
        if (event !is GameEvent.MinigameAction) return
        if (event.playerId == localPlayer.id) return
        if (event.action != "FFR_SCORE") return

        val score           = event.payload.toIntOrNull() ?: return
        val updatedScores   = _state.value.playerScores.toMutableMap()
        updatedScores[event.playerId] = score
        val finished        = _state.value.playersFinished + event.playerId
        val allDone         = finished.size >= allPlayers.size

        _state.value = _state.value.copy(
            playerScores    = updatedScores,
            playersFinished = finished,
            phase           = if (allDone) FFRunPhase.ALL_FINISHED else _state.value.phase
        )
        if (allDone && !isLocalMultiplayer) deliverOutcome(updatedScores)
    }

    fun clear() { scope.cancel() }
}