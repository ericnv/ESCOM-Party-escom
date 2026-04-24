package com.escom.party.model

/**
 * Resultado que devuelve un minijuego al tablero cuando termina.
 *
 * El tablero usa esto para repartir créditos a cada jugador según
 * su puesto. Así cualquier minijuego (existente o futuro) puede
 * conectarse al tablero sin que el tablero conozca su lógica interna.
 *
 * @param rankings  Lista de IDs de jugadores ordenados del 1° al último.
 *                  Ejemplo: ["player_1", "player_3", "player_2"] significa
 *                  que player_1 quedó primero, player_3 segundo, etc.
 */
data class MinigameOutcome(
    val rankings: List<String>
)

/**
 * Créditos que da el tablero según el puesto obtenido en el minijuego.
 * Inspirado en Mario Party: el ganador se lleva más, pero todos ganan algo.
 */
object MinigameRewards {
    fun creditsForRank(rank: Int): Int = when (rank) {
        0 -> 10   // 1° lugar
        1 -> 6    // 2° lugar
        2 -> 3    // 3° lugar
        else -> 1 // 4° o más
    }
}

