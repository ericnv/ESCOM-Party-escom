package com.escom.party.network

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import com.escom.party.model.GameEvent
import com.escom.party.model.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.util.UUID

/**
 * Implementación de MultiplayerManager usando Bluetooth Classic (no BLE).
 *
 * Roles:
 * - Host (servidor): escucha conexiones entrantes en BluetoothServerSocket
 * - Client: se conecta al host usando su dirección MAC
 *
 * Comunicación:
 * - Se usa kotlinx.serialization para serializar GameEvent a JSON
 * - Cada mensaje es una línea JSON terminada con \n
 * - Una corrutina de lectura consume mensajes del socket y los emite
 * - Una corrutina de escritura envía mensajes a través del socket
 *
 * Ciclo de vida:
 * - Llamar a disconnect() para cerrar sockets y cancelar corrutinas
 * - Manejo de permisos Android 12+ (BLUETOOTH_CONNECT, BLUETOOTH_SCAN)
 */
class BluetoothMultiplayerManager(
    private val context: Context,
    private val localPlayer: Player,
    private val bluetoothAdapter: BluetoothAdapter?,
    private val isHostMode: Boolean
) : MultiplayerManager {

    private val scope = CoroutineScope(Job() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }

    // Flow de eventos entrantes
    private val _incomingEvents = MutableSharedFlow<GameEvent>(replay = 0)
    override val incomingEvents: Flow<GameEvent> = _incomingEvents.asSharedFlow()

    // StateFlow de jugadores conectados
    private val _connectedPlayers = MutableStateFlow<List<Player>>(listOf(localPlayer))
    override val connectedPlayers: StateFlow<List<Player>> = _connectedPlayers.asStateFlow()

    // Sockets y streams
    private var serverSocket: BluetoothServerSocket? = null
    private var clientSocket: BluetoothSocket? = null
    private var reader: BufferedReader? = null
    private var writer: PrintWriter? = null

    // Job para lectura de mensajes
    private var readJob: Job? = null
    private var acceptJob: Job? = null

    // UUID para el servicio Bluetooth (debe ser consistente entre dispositivos)
    companion object {
        private val SERVICE_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private const val SERVICE_NAME = "ESCOM_Party"
    }

    init {
        if (isHostMode) {
            startHostMode()
        }
    }

    /**
     * Inicia el modo host (servidor). Crea un BluetoothServerSocket
     * que acepta conexiones entrantes de clientes.
     */
    private fun startHostMode() {
        acceptJob = scope.launch {
            try {
                if (!hasPermission(Manifest.permission.BLUETOOTH_CONNECT)) {
                    return@launch
                }

                val serverSocket = bluetoothAdapter?.listenUsingRfcommWithServiceRecord(
                    SERVICE_NAME,
                    SERVICE_UUID
                ) ?: return@launch

                this@BluetoothMultiplayerManager.serverSocket = serverSocket

                while (true) {
                    try {
                        // Bloquea hasta que un cliente se conecta
                        val socket = serverSocket.accept()
                        handleIncomingConnection(socket)
                    } catch (e: Exception) {
                        if (!serverSocket.isClosed) {
                            // Log error pero sigue aceptando conexiones
                            e.printStackTrace()
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Conecta como cliente a un dispositivo host específico.
     *
     * @param remoteDevice El dispositivo Bluetooth del host
     */
    suspend fun connectAsClient(remoteDevice: BluetoothDevice) {
        try {
            if (!hasPermission(Manifest.permission.BLUETOOTH_CONNECT)) {
                return
            }

            val socket = remoteDevice.createRfcommSocketToServiceRecord(SERVICE_UUID)
            clientSocket = socket

            // Bloquea hasta que la conexión se establece
            socket.connect()

            // Configurar streams
            setupStreams(socket)
            startReadingMessages()
        } catch (e: Exception) {
            e.printStackTrace()
            clientSocket = null
        }
    }

    /**
     * Maneja una conexión entrante del host.
     */
    private suspend fun handleIncomingConnection(socket: BluetoothSocket) {
        try {
            if (!hasPermission(Manifest.permission.BLUETOOTH_CONNECT)) {
                return
            }

            this.clientSocket = socket
            setupStreams(socket)
            startReadingMessages()

            // Notificar que un jugador se conectó
            val remotePlayer = Player(
                id = socket.remoteDevice.address,
                name = socket.remoteDevice.name ?: "Jugador",
                score = 0,
                isHost = false
            )
            _connectedPlayers.value = _connectedPlayers.value + remotePlayer
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Configura BufferedReader y PrintWriter a partir del socket.
     */
    private fun setupStreams(socket: BluetoothSocket) {
        try {
            val inputStream = socket.inputStream
            val outputStream = socket.outputStream

            reader = BufferedReader(InputStreamReader(inputStream))
            writer = PrintWriter(outputStream, true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Inicia una corrutina que lee continuamente mensajes del socket.
     */
    private fun startReadingMessages() {
        readJob = scope.launch {
            try {
                val r = reader ?: return@launch

                while (true) {
                    val line = r.readLine() ?: break  // null indica EOF

                    // Deserializar JSON a GameEvent
                    try {
                        val event = json.decodeFromString<GameEvent>(line)
                        _incomingEvents.emit(event)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Envía un evento serializado al socket.
     */
    override suspend fun sendEvent(event: GameEvent) {
        try {
            val w = writer ?: return

            val json = json.encodeToString(event)
            w.println(json)  // println agrega \n automáticamente
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Desconecta y limpia todos los recursos.
     */
    override suspend fun disconnect() {
        try {
            // Cancelar corrutinas
            readJob?.cancel()
            acceptJob?.cancel()

            // Cerrar streams
            reader?.close()
            writer?.close()

            // Cerrar sockets
            clientSocket?.close()
            serverSocket?.close()

            // Limpiar estado
            _connectedPlayers.value = listOf(localPlayer)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Verifica si tenemos permiso en tiempo de ejecución.
     * Para Android 12+ (API 31+), verifica BLUETOOTH_CONNECT y BLUETOOTH_SCAN.
     */
    private fun hasPermission(permission: String): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12+
            ActivityCompat.checkSelfPermission(
                context,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            // Android 11 e inferior
            ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH
            ) == PackageManager.PERMISSION_GRANTED
        }
    }
}
