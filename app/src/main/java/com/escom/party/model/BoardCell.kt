package com.escom.party.model

/**
 * Representa una casilla del tablero.
 *
 * @param index  Posición en el camino (0 = START, último = META)
 * @param type   Qué tipo de casilla es y qué efecto tiene
 * @param x      Posición horizontal normalizada (0f = izquierda, 1f = derecha)
 * @param y      Posición vertical normalizada   (0f = arriba,    1f = abajo)
 *
 * Las coordenadas x,y son fracciones del área del tablero.
 * La pantalla las convierte a dp multiplicando por el ancho/alto real.
 */
data class BoardCell(
    val index: Int,
    val type: CellType,
    val x: Float,
    val y: Float
)