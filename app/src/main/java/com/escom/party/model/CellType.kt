package com.escom.party.model

/**
 * Tipos de casilla que pueden existir en el tablero.
 * Cada tipo tiene un efecto diferente cuando el jugador cae en él.
 */
enum class CellType {
    START,          // Casilla inicial, sin efecto
    NORMAL,         // Casilla normal, sin efecto
    SAES,           // 50% avanzas 3 / 50% pierdes turno
    CAFETERIA,      // +5 créditos académicos
    EXTRAORDINARIO, // Duelo de dados: ganador +8 créditos
    OBSTACULO,      // Retrocedes 2 casillas
    META            // ¡Ganaste! Fin del juego
}