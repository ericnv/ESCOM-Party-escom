package com.escom.party.network

import android.bluetooth.BluetoothAdapter
import android.content.Context
import com.escom.party.model.Player
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

/**
 * Objeto singleton que gestiona la instancia global del MultiplayerManager.
 * 
 * ARQUITECTURA:
 * - Cuando necesitamos cambiar de LocalMultiplayerManager a BluetoothMultiplayerManager,
 *   se usa setManager() para cambiar la instancia en tiempo de ejecución.
 * - Los minijuegos y ViewModels nunca cambian; siempre usan MultiplayerModule.manager.
 * - Acceso global seguro desde cualquier parte del código.
 * 
 * FLUJO DE USO:
 * 1. En MainActivity/LobbyScreen, detectar si el usuario quiere Bluetooth
 * 2. Llamar a MultiplayerModule.initializeBluetoothManager() o similar
 * 3. El resto del código usa MultiplayerModule.manager sin cambios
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
    // Por defecto, usar LocalMultiplayerManager para desarrollo
    private val _manager = MutableStateFlow<MultiplayerManager>(
        LocalMultiplayerManager(localPlayer)
    )
    val manager: MultiplayerManager
        get() = _manager.value

    // StateFlow para observar cambios de manager
    val managerFlow: StateFlow<MultiplayerManager> = _manager

    // Acceso al jugador local actual
    fun getLocalPlayer(): Player = localPlayer

    /**
     * Cambia el manager a una nueva implementación.
     * Útil para cambiar entre Local, Bluetooth, etc.
     */
    fun setManager(newManager: MultiplayerManager) {
        _manager.value = newManager
    }

    /**
     * Inicializa BluetoothMultiplayerManager en modo host.
     * Debe ser llamado antes de navegar al lobby.
     */
    fun initializeBluetoothHost(context: Context): BluetoothMultiplayerManager {
        val adapter = BluetoothAdapter.getDefaultAdapter()
        val btManager = BluetoothMultiplayerManager(
            context = context,
            localPlayer = localPlayer,
            bluetoothAdapter = adapter,
            isHostMode = true
        )
        setManager(btManager)
        return btManager
    }

    /**
     * Inicializa BluetoothMultiplayerManager en modo cliente.
     * El cliente se conectará a un host después.
     */
    fun initializeBluetoothClient(context: Context): BluetoothMultiplayerManager {
        val adapter = BluetoothAdapter.getDefaultAdapter()
        val btManager = BluetoothMultiplayerManager(
            context = context,
            localPlayer = localPlayer.copy(isHost = false),
            bluetoothAdapter = adapter,
            isHostMode = false
        )
        setManager(btManager)
        return btManager
    }

    /**
     * Vuelve a LocalMultiplayerManager (útil para testing).
     */
    fun resetToLocal() {
        setManager(LocalMultiplayerManager(localPlayer))
    }
}
