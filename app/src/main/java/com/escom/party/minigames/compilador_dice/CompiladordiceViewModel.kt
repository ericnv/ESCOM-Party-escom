package com.escom.party.minigames.compilador_dice

import com.escom.party.model.GameEvent
import com.escom.party.model.MinigameOutcome
import com.escom.party.model.Player
import com.escom.party.network.MultiplayerManager
import com.escom.party.utils.GameSensorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class CompiladordicePhase {
    IDLE, SHOWING, PLAYER_TURN, WIN, LOSE
}

class CompiladordiceViewModel(
    private val localPlayer: Player,
    private val multiplayerManager: MultiplayerManager,
    private val sensorManager: GameSensorManager? = null
) {
    private val viewModelScope = CoroutineScope(Job() + Dispatchers.Main)

    private val _phase           = MutableStateFlow<CompiladordicePhase>(CompiladordicePhase.IDLE)
    val phase: StateFlow<CompiladordicePhase> = _phase.asStateFlow()

    private val _highlightedButton = MutableStateFlow<Int?>(null)
    val highlightedButton: StateFlow<Int?> = _highlightedButton.asStateFlow()

    private val _round = MutableStateFlow(0)
    val round: StateFlow<Int> = _round.asStateFlow()

    private val _scores = MutableStateFlow<Map<String, Int>>(emptyMap())
    val scores: StateFlow<Map<String, Int>> = _scores.asStateFlow()

    /**
     * Resultado del minijuego. Se vuelve no-nulo cuando el juego termina
     * (WIN o LOSE). La Screen lo observa para llamar a GameSession.
     * Se limpia al reiniciar con reset().
     */
    private val _outcome = MutableStateFlow<MinigameOutcome?>(null)
    val outcome: StateFlow<MinigameOutcome?> = _outcome.asStateFlow()

    private var sequence       = mutableListOf<Int>()
    private var playerSequence = mutableListOf<Int>()
    private val maxRounds      = 10

    init {
        viewModelScope.launch {
            multiplayerManager.incomingEvents.collect { event ->
                handleRemoteEvent(event)
            }
        }

        // Escuchar eventos de shake del acelerómetro
        if (sensorManager != null) {
            viewModelScope.launch {
                sensorManager.isShaking.collect { isShaking ->
                    if (isShaking && _phase.value == CompiladordicePhase.PLAYER_TURN) {
                        // Shake activado: seleccionar botón aleatorio o poder especial
                        val randomButton = Random.nextInt(0, 4)
                        onButtonTapped(randomButton)
                    }
                }
            }
        }
    }

    fun startGame() {
        sequence.clear()
        playerSequence.clear()
        _round.value  = 0
        _scores.value = mapOf(localPlayer.id to 0)
        _outcome.value = null
        nextRound()
    }

    fun onButtonTapped(buttonIndex: Int) {
        if (_phase.value != CompiladordicePhase.PLAYER_TURN) return

        viewModelScope.launch {
            multiplayerManager.sendEvent(
                GameEvent.MinigameAction(
                    playerId = localPlayer.id,
                    action   = "BUTTON_TAP",
                    payload  = buttonIndex.toString()
                )
            )
            processButtonTap(buttonIndex)
        }
    }

    private suspend fun processButtonTap(buttonIndex: Int) {
        playerSequence.add(buttonIndex)
        highlightButton(buttonIndex)

        if (playerSequence.last() != sequence[playerSequence.size - 1]) {
            // Error: el jugador perdió
            _scores.value = _scores.value.toMutableMap().apply {
                this[localPlayer.id] = (this[localPlayer.id] ?: 0) - 1
            }
            // Construir resultado antes de cambiar fase
            _outcome.value = buildOutcome(localPlayerWon = false)
            _phase.value   = CompiladordicePhase.LOSE
            return
        }

        if (playerSequence.size == sequence.size) {
            if (sequence.size >= maxRounds) {
                _scores.value = _scores.value.toMutableMap().apply {
                    this[localPlayer.id] = (this[localPlayer.id] ?: 0) + 10
                }
                // Construir resultado antes de cambiar fase
                _outcome.value = buildOutcome(localPlayerWon = true)
                _phase.value   = CompiladordicePhase.WIN
            } else {
                nextRound()
            }
        }
    }

    /**
     * Construye el MinigameOutcome ordenando a los jugadores.
     * El jugador local va primero si ganó, último si perdió.
     * Los demás jugadores van en el medio.
     */
    private fun buildOutcome(localPlayerWon: Boolean): MinigameOutcome {
        val allIds   = multiplayerManager.connectedPlayers.value.map { it.id }
        val otherIds = allIds.filter { it != localPlayer.id }

        return MinigameOutcome(
            rankings = if (localPlayerWon)
                listOf(localPlayer.id) + otherIds
            else
                otherIds + listOf(localPlayer.id)
        )
    }

    private fun nextRound() {
        _round.value += 1
        sequence.add(Random.nextInt(0, 4))
        playerSequence.clear()
        viewModelScope.launch { showSequence() }
    }

    private suspend fun showSequence() {
        _phase.value = CompiladordicePhase.SHOWING
        for (buttonIndex in sequence) {
            kotlinx.coroutines.delay(300)
            _highlightedButton.value = buttonIndex
            kotlinx.coroutines.delay(500)
            _highlightedButton.value = null
            kotlinx.coroutines.delay(300)
        }
        _phase.value = CompiladordicePhase.PLAYER_TURN
    }

    private suspend fun highlightButton(buttonIndex: Int) {
        _highlightedButton.value = buttonIndex
        kotlinx.coroutines.delay(150)
        _highlightedButton.value = null
    }

    private fun handleRemoteEvent(event: GameEvent) {
        if (event !is GameEvent.MinigameAction) return
        if (event.playerId == localPlayer.id) return
        if (event.action != "BUTTON_TAP") return
        val buttonIndex = event.payload.toIntOrNull() ?: return
        viewModelScope.launch { }
    }

    fun reset() {
        _phase.value           = CompiladordicePhase.IDLE
        _highlightedButton.value = null
        _round.value           = 0
        _scores.value          = emptyMap()
        _outcome.value         = null   // ← limpiar el resultado al reiniciar
        sequence.clear()
        playerSequence.clear()
    }

    fun onCleared() { 
        sensorManager?.stopListening()
        viewModelScope.cancel() 
    }
}
