package com.escom.party.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

/**
 * Sealed class que representa todos los eventos del juego.
 * Estos eventos se envían por la red y son independientes del método de conexión.
 * Los minijuegos NUNCA saben si están conectados por Bluetooth, WiFi o local,
 * solo reciben y emiten GameEvents.
 */
@Serializable
sealed class GameEvent {
    /**
     * Se emite cuando un jugador se une a la partida.
     */
    @Serializable
    @SerialName("PlayerJoined")
    data class PlayerJoined(val player: Player) : GameEvent()

    /**
     * Se emite cuando un jugador se desconecta.
     */
    @Serializable
    @SerialName("PlayerLeft")
    data class PlayerLeft(val playerId: String) : GameEvent()

    /**
     * Se emite cuando el juego principal comienza.
     */
    @Serializable
    @SerialName("GameStarted")
    data class GameStarted(val players: List<Player>) : GameEvent()

    /**
     * Se emite cuando un jugador realiza una acción en un minijuego.
     * 
     * @param playerId ID del jugador que realiza la acción
     * @param action Nombre de la acción (ej: "BUTTON_TAP", "ANSWER_SELECTED")
     * @param payload Datos adicionales serializados como String (JSON)
     */
    @Serializable
    @SerialName("MinigameAction")
    data class MinigameAction(
        val playerId: String,
        val action: String,
        val payload: String
    ) : GameEvent()

    /**
     * Se emite cuando termina un minijuego.
     * 
     * @param winnerId ID del jugador ganador (o null si hay empate)
     * @param scores Mapa con los scores de cada jugador
     */
    @Serializable
    @SerialName("MinigameResult")
    data class MinigameResult(
        val winnerId: String?,
        val scores: Map<String, Int>
    ) : GameEvent()
}
