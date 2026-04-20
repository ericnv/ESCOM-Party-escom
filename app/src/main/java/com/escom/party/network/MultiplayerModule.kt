package com.escom.party.network

import com.escom.party.model.Player
import java.util.UUID

/**
 * Objeto singleton que gestiona la instancia global del MultiplayerManager.
 * 
 * ARQUITECTURA:
 * - Cuando necesitamos cambiar de LocalMultiplayerManager a BluetoothMultiplayerManager,
 *   SOLO modificamos este archivo.
 * - Los minijuegos y ViewModels nunca cambian.
 * - Acceso global seguro desde cualquier parte del código.
 * 
 * PASO DE PRODUCCIÓN:
 * Simplemente reemplaza la línea de `manager =` con:
 *    manager = BluetoothMultiplayerManager(context, localPlayer)
 * Y agrega el archivo BluetoothMultiplayerManager.kt sin cambiar nada más.
 */
object MultiplayerModule {
    
    // Jugador local del dispositivo (con UUID único)
    private val localPlayer = Player(
        id = UUID.randomUUID().toString(),
        name = "Yo",
        score = 0,
        isHost = true // El primer dispositivo es anfitrión
    )

    // La instancia global del gestor multijugador
    // Cambiar esto es lo ÚNICO que necesitas modificar para integrar otra estrategia de red
    val manager: MultiplayerManager = LocalMultiplayerManager(localPlayer)

    // Acceso al jugador local actual
    fun getLocalPlayer(): Player = localPlayer
}
