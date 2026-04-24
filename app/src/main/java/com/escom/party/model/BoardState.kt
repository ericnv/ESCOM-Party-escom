package com.escom.party.model

import com.escom.party.minigames.MinigameId

/**
 * Ficha de un jugador sobre el tablero.
 */
data class PlayerToken(
    val player: Player,
    val cellIndex: Int = 0,
    val credits: Int = 0
)

/**
 * Fases del turno en el tablero.
 * DUEL fue reemplazado por MINIGAME_TRIGGERED: en lugar de duelo de
 * dados, ahora se lanza un minijuego real al caer en EXTRAORDINARIO.
 */
enum class BoardPhase {
    WAITING_ROLL,        // Esperando que el jugador toque "Tirar Dado"
    ROLLING,             // Animación del dado girando
    MOVING,              // La ficha se mueve casilla por casilla
    CELL_EFFECT,         // Mostrando popup del efecto de la casilla
    MINIGAME_TRIGGERED,  // A punto de navegar a un minijuego
    GAME_OVER            // Alguien llegó a META
}

/**
 * Efecto que produce caer en una casilla especial.
 */
data class CellEffect(
    val cellType: CellType,
    val title: String,
    val message: String,
    val creditsChange: Int = 0,
    val spacesChange: Int = 0,
    val skipTurn: Boolean = false
)

/**
 * Estado completo del tablero en un momento dado.
 * La pantalla se redibuja automáticamente cada vez que cambia.
 *
 * @param pendingMinigame  Minijuego que debe lanzarse. La BoardScreen
 *                         lo detecta y navega. Es null la mayor parte
 *                         del tiempo.
 */
data class BoardState(
    val cells: List<BoardCell> = emptyList(),
    val tokens: List<PlayerToken> = emptyList(),
    val currentPlayerIndex: Int = 0,
    val phase: BoardPhase = BoardPhase.WAITING_ROLL,
    val diceValue: Int = 1,
    val currentEffect: CellEffect? = null,
    val pendingMinigame: MinigameId? = null,
    val skippedPlayers: Set<String> = emptySet(),
    val winner: Player? = null
)