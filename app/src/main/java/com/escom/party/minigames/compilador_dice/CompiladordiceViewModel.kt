package com.escom.party.minigames.compilador_dice

import com.escom.party.model.GameEvent
import com.escom.party.model.Player
import com.escom.party.network.MultiplayerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Estados posibles en el minijuego Compilador Dice.
 */
enum class CompiladordicePhase {
    IDLE,           // En espera, no ha empezado
    SHOWING,        // Mostrando la secuencia (fase de máquina)
    PLAYER_TURN,    // Esperando entrada del jugador
    WIN,            // El jugador ganó
    LOSE            // El jugador perdió
}

/**
 * ViewModel para el minijuego "El Compilador Dice" (Simon Says).
 * 
 * RESPONSABILIDADES:
 * - Generar la secuencia aleatoria
 * - Validar las acciones del jugador
 * - Emitir eventos de red (MinigameAction)
 * - Escuchar eventos remotos de otros jugadores
 * - Manejar la lógica de ganar/perder
 * 
 * ARQUITECTURA MULTIJUGADOR:
 * - Cuando toca un botón: procesa localmente Y envía MinigameAction
 * - Cuando recibe MinigameAction remoto: procesa igual que si fuera local
 * - Los minijuegos NUNCA saben si la acción vino de pantalla o de red
 * 
 * @param localPlayer El jugador local actual
 * @param multiplayerManager Gestor de eventos de red (inyectado sin Hilt)
 */
class CompiladordiceViewModel(
    private val localPlayer: Player,
    private val multiplayerManager: MultiplayerManager
) {
    // Scope para corrutinas
    private val viewModelScope = CoroutineScope(Job() + Dispatchers.Main)

    // Estado público (observable)
    private val _phase = MutableStateFlow<CompiladordicePhase>(CompiladordicePhase.IDLE)
    val phase: StateFlow<CompiladordicePhase> = _phase.asStateFlow()

    private val _highlightedButton = MutableStateFlow<Int?>(null)
    val highlightedButton: StateFlow<Int?> = _highlightedButton.asStateFlow()

    private val _round = MutableStateFlow(0)
    val round: StateFlow<Int> = _round.asStateFlow()

    private val _scores = MutableStateFlow<Map<String, Int>>(emptyMap())
    val scores: StateFlow<Map<String, Int>> = _scores.asStateFlow()

    // Estado privado
    private var sequence = mutableListOf<Int>()  // Secuencia que el jugador debe repetir
    private var playerSequence = mutableListOf<Int>()  // Lo que el jugador ha tocado

    private val maxRounds = 10  // Ganar = completar 10 rondas

    init {
        // Escuchar eventos remotos
        viewModelScope.launch {
            multiplayerManager.incomingEvents.collect { event ->
                handleRemoteEvent(event)
            }
        }
    }

    /**
     * Inicia el juego. Genera la primera secuencia.
     */
    fun startGame() {
        sequence.clear()
        playerSequence.clear()
        _round.value = 0
        _scores.value = mapOf(localPlayer.id to 0)
        
        nextRound()
    }

    /**
     * Maneja cuando el jugador toca un botón.
     * 
     * 1. Valida que estemos en la fase correcta
     * 2. Emite evento de red (minijuegos remotos pueden procesar)
     * 3. Procesa la acción localmente
     */
    fun onButtonTapped(buttonIndex: Int) {
        // Solo permite tocar durante PLAYER_TURN
        if (_phase.value != CompiladordicePhase.PLAYER_TURN) return

        viewModelScope.launch {
            // Enviar evento de red
            val action = GameEvent.MinigameAction(
                playerId = localPlayer.id,
                action = "BUTTON_TAP",
                payload = buttonIndex.toString()
            )
            multiplayerManager.sendEvent(action)

            // Procesar el tap localmente
            processButtonTap(buttonIndex)
        }
    }

    /**
     * Procesa un tap de botón (puede venir de pantalla local o de red).
     * Esta función es la MISMA sin importar el origen.
     */
    private suspend fun processButtonTap(buttonIndex: Int) {
        // Agregar a la secuencia del jugador
        playerSequence.add(buttonIndex)

        // Flash visual del botón
        highlightButton(buttonIndex)

        // Validar que sea correcto
        if (playerSequence.last() != sequence[playerSequence.size - 1]) {
            // Error: el jugador perdió
            _scores.value = _scores.value.toMutableMap().apply {
                this[localPlayer.id] = (this[localPlayer.id] ?: 0) - 1
            }
            _phase.value = CompiladordicePhase.LOSE
            return
        }

        // Si completó la secuencia correctamente
        if (playerSequence.size == sequence.size) {
            // Validar si ganó
            if (sequence.size >= maxRounds) {
                _scores.value = _scores.value.toMutableMap().apply {
                    this[localPlayer.id] = (this[localPlayer.id] ?: 0) + 10
                }
                _phase.value = CompiladordicePhase.WIN
            } else {
                // Siguiente ronda
                nextRound()
            }
        }
    }

    /**
     * Comienza la siguiente ronda.
     * Agrega un elemento aleatorio a la secuencia y muestra toda la secuencia.
     */
    private fun nextRound() {
        _round.value += 1
        
        // Agregar un nuevo elemento aleatorio (0-3, 4 botones)
        sequence.add(Random.nextInt(0, 4))
        playerSequence.clear()

        viewModelScope.launch {
            showSequence()
        }
    }

    /**
     * Muestra la secuencia completa (fase de máquina).
     * Cada botón destelya 500ms ON y 300ms OFF.
     */
    private suspend fun showSequence() {
        _phase.value = CompiladordicePhase.SHOWING

        for (buttonIndex in sequence) {
            kotlinx.coroutines.delay(300)  // Pequeña pausa entre botones
            
            // Encender botón con animación
            _highlightedButton.value = buttonIndex
            kotlinx.coroutines.delay(500)  // Mantener 500ms
            
            // Apagar botón
            _highlightedButton.value = null
            kotlinx.coroutines.delay(300)  // Pausa antes del siguiente
        }

        // Cambiar a fase de jugador
        _phase.value = CompiladordicePhase.PLAYER_TURN
    }

    /**
     * Resalta un botón momentáneamente.
     */
    private suspend fun highlightButton(buttonIndex: Int) {
        _highlightedButton.value = buttonIndex
        kotlinx.coroutines.delay(150)
        _highlightedButton.value = null
    }

    /**
     * Maneja eventos remotos (taps de otros jugadores).
     * En este minijuego, solo procesamos BUTTON_TAP si es de otro jugador.
     */
    private fun handleRemoteEvent(event: GameEvent) {
        if (event !is GameEvent.MinigameAction) return
        if (event.playerId == localPlayer.id) return  // Ignorar eventos propios
        if (event.action != "BUTTON_TAP") return

        // Procesar el tap remoto (en un juego real, actualizaría UI remota)
        val buttonIndex = event.payload.toIntOrNull() ?: return
        viewModelScope.launch {
            // Aquí podríamos mostrar el tap del otro jugador en la pantalla
            // Por ahora solo lo emitimos
        }
    }

    /**
     * Reinicia el juego después de ganar o perder.
     */
    fun reset() {
        _phase.value = CompiladordicePhase.IDLE
        _highlightedButton.value = null
        _round.value = 0
        _scores.value = emptyMap()
        sequence.clear()
        playerSequence.clear()
    }

    /**
     * Limpia recursos al destruir el ViewModel.
     */
    fun onCleared() {
        viewModelScope.cancel()
    }
}
