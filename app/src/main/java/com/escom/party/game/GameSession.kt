package com.escom.party.game

import com.escom.party.model.MinigameOutcome

/**
 * Puente singleton entre el tablero y los minijuegos.
 * También almacena el modo de juego actual para que los minijuegos
 * puedan adaptar su comportamiento (local vs bluetooth).
 */
object GameSession {

    /**
     * Callback registrado por BoardViewModel antes de navegar al minijuego.
     * El minijuego lo invoca con el ranking al terminar. Se limpia después de usarse.
     */
    var onMinigameFinished: ((MinigameOutcome) -> Unit)? = null

    /**
     * true  = multijugador local (turno por turno en el mismo dispositivo)
     * false = multijugador Bluetooth (cada jugador en su propio dispositivo)
     * Se establece en LobbyScreen antes de navegar al tablero.
     */
    var isLocalMode: Boolean = true
}