package com.escom.party.model

import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Data class que representa a un jugador en el juego.
 * 
 * @param id Identificador único del jugador (UUID convertido a String para serialización)
 * @param name Nombre del jugador
 * @param score Puntuación actual del jugador
 * @param isHost Si true, este jugador es el anfitrión/host de la partida
 */
@Serializable
data class Player(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Jugador",
    val score: Int = 0,
    val isHost: Boolean = false
)
