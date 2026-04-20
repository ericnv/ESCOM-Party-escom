package com.escom.party.network

import com.escom.party.model.GameEvent
import com.escom.party.model.Player
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Implementación local de MultiplayerManager para desarrollo y testing.
 * 
 * Cuando se envía un evento, este regresa inmediatamente como si viniera
 * de otro jugador (efecto loopback). Permite desarrollar minijuegos sin
 * necesidad de Bluetooth real.
 * 
 * NOTA: Esta es una implementación de ejemplo. En producción se reemplazaría
 * por BluetoothMultiplayerManager o WiFiDirectMultiplayerManager sin cambiar
 * el contrato (interfaz).
 */
class LocalMultiplayerManager(
    private val localPlayer: Player
) : MultiplayerManager {

    // Flow privado mutable para emitir eventos
    private val _incomingEvents = MutableSharedFlow<GameEvent>(replay = 0)
    override val incomingEvents: Flow<GameEvent> = _incomingEvents.asSharedFlow()

    // StateFlow privado mutable para jugadores conectados
    private val _connectedPlayers = MutableStateFlow<List<Player>>(listOf(localPlayer))
    override val connectedPlayers: StateFlow<List<Player>> = _connectedPlayers.asStateFlow()

    /**
     * Envía un evento. En la implementación local, el evento se regresa
     * inmediatamente al mismo flujo de entrada (loopback).
     */
    override suspend fun sendEvent(event: GameEvent) {
        // Simular un pequeño delay de red para realismo
        kotlinx.coroutines.delay(10L)
        
        // El evento regresa inmediatamente como si viniera de la red
        _incomingEvents.emit(event)
    }

    /**
     * Limpia recursos. En esta implementación local no hay mucho que hacer.
     */
    override suspend fun disconnect() {
        _connectedPlayers.value = emptyList()
    }

    /**
     * Método auxiliar para agregar un jugador local (para simulación).
     */
    fun addLocalPlayer(player: Player) {
        _connectedPlayers.value = _connectedPlayers.value + player
    }

    /**
     * Método auxiliar para remover un jugador local (para simulación).
     */
    fun removeLocalPlayer(playerId: String) {
        _connectedPlayers.value = _connectedPlayers.value.filter { it.id != playerId }
    }
}
