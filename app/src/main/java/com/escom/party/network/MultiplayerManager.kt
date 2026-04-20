package com.escom.party.network

import com.escom.party.model.GameEvent
import com.escom.party.model.Player
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Interfaz que define el contrato para la comunicación multijugador.
 * 
 * Esta interfaz es agnóstica del medio de comunicación (Bluetooth, WiFi Direct, local).
 * Los minijuegos NUNCA interactúan directamente con esta interfaz. Solo el ViewModel
 * de cada minijuego la usa para enviar/recibir eventos.
 * 
 * La implementación concreta (LocalMultiplayerManager, BluetoothManager, etc.)
 * es intercambiable sin cambiar el código de los minijuegos.
 */
interface MultiplayerManager {
    /**
     * Flow que emite todos los GameEvent que llegan de otros jugadores.
     * Los minijuegos se suscriben a este flow para procesar eventos remotos.
     */
    val incomingEvents: Flow<GameEvent>

    /**
     * StateFlow que contiene la lista actual de jugadores conectados.
     * Se actualiza en tiempo real cuando jugadores se unen o salen.
     */
    val connectedPlayers: StateFlow<List<Player>>

    /**
     * Envía un evento a los demás jugadores.
     * Suspendible para permitir operaciones asincrónicas.
     * 
     * @param event El evento a enviar
     */
    suspend fun sendEvent(event: GameEvent)

    /**
     * Desconecta el gestor multijugador y limpia recursos.
     */
    suspend fun disconnect()
}
