# ESCOM Party - Documentación de Arquitectura

## 📋 Resumen General

Este es un juego de mesa tipo Mario Party para Android, donde los minijuegos son completamente **agnósticos de la red**. No importa si están en Bluetooth, WiFi Direct o modo local: **todos reciben y emiten GameEvents**.

La arquitectura está diseñada para ser:
- ✅ **Escalable:** Agregar minijuegos sin tocar el código de red
- ✅ **Testeable:** Desarrollar offline sin Bluetooth
- ✅ **Mantenible:** Cambiar de red (Bluetooth → WiFi) modificando UNA línea
- ✅ **Simple:** Sin Hilt, sin librerías externas innecesarias

---

## 🏗️ PARTE 1: ARQUITECTURA BASE

### Flujo de Datos (Architecture)

```
┌─────────────────────────────────────────────────────────────┐
│                     CompiladordiceScreen (UI)               │
│  - Muestra botones                                          │
│  - Llama viewModel.onButtonTapped(0)                        │
└──────────────────────┬──────────────────────────────────────┘
                       │
┌──────────────────────▼──────────────────────────────────────┐
│            CompiladordiceViewModel (Business Logic)         │
│  - Genera secuencia                                         │
│  - Valida taps                                              │
│  - onButtonTapped(index):                                   │
│    1. Envía GameEvent.MinigameAction a la red               │
│    2. Procesa localmente con processButtonTap()             │
│  - Escucha incomingEvents para otros jugadores              │
└──────────────────────┬──────────────────────────────────────┘
                       │ (agnóstico de red: usa MultiplayerManager)
┌──────────────────────▼──────────────────────────────────────┐
│              MultiplayerManager (Interfaz)                  │
│  abstract fun sendEvent(GameEvent)                          │
│  abstract val incomingEvents: Flow<GameEvent>               │
│  abstract val connectedPlayers: StateFlow<Player>           │
└──────────────────────┬──────────────────────────────────────┘
                       │
        ┌──────────────┴──────────────┐
        │                             │
┌───────▼───────────────┐   ┌────────▼───────────┐
│ LocalMultiplayerManager│   │ BluetoothManager*   │
│ (para desarrollo)      │   │ (próxima versión)   │
│ - Loopback events      │   │ - Envía por red     │
└────────────────────────┘   └─────────────────────┘
     *Intercambiable en MultiplayerModule.kt
```

### Archivo: `model/Player.kt`

```kotlin
@Serializable
data class Player(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Jugador",
    val score: Int = 0,
    val isHost: Boolean = false
)
```

**¿Qué hace?**
- Representa a cada jugador en el juego
- `@Serializable` permite convertir a JSON para enviar por red
- UUID único genera IDs sin colisiones
- `isHost` indica quién está a cargo de la sala

---

### Archivo: `model/GameEvent.kt`

```kotlin
@Serializable
sealed class GameEvent {
    data class PlayerJoined(val player: Player) : GameEvent()
    data class PlayerLeft(val playerId: String) : GameEvent()
    data class GameStarted(val players: List<Player>) : GameEvent()
    data class MinigameAction(
        val playerId: String,
        val action: String,
        val payload: String  // JSON string con datos
    ) : GameEvent()
    data class MinigameResult(
        val winnerId: String?,
        val scores: Map<String, Int>
    ) : GameEvent()
}
```

**¿Qué hace?**
- Define TODOS los eventos posibles del juego
- Cada minijuego solo entiende `MinigameAction` (su acción) y `MinigameResult` (resultado)
- **Crítico:** No conoce sobre Bluetooth, WiFi, ni conexión local
- Los minijuegos envían/reciben eventos igual en cualquier medio

**Ejemplo en Compilador Dice:**
```kotlin
// Cuando toca botón 0 → envía esto:
GameEvent.MinigameAction(
    playerId = "uuid-del-jugador",
    action = "BUTTON_TAP",
    payload = "0"  // El número del botón
)
```

---

### Archivo: `network/MultiplayerManager.kt` (Interfaz)

```kotlin
interface MultiplayerManager {
    val incomingEvents: Flow<GameEvent>
    val connectedPlayers: StateFlow<List<Player>>
    
    suspend fun sendEvent(event: GameEvent)
    suspend fun disconnect()
}
```

**¿Qué hace?**
- Define el "contrato" que cualquier implementación debe cumplir
- Los ViewModels NUNCA conocen la implementación concreta
- `incomingEvents`: Flow que emite eventos de otros jugadores
- `connectedPlayers`: StateFlow observable de jugadores conectados

**Ventaja:** Si mañana cambias a Bluetooth, los ViewModels no cambian.

---

### Archivo: `network/LocalMultiplayerManager.kt`

```kotlin
class LocalMultiplayerManager(
    private val localPlayer: Player
) : MultiplayerManager {
    
    private val _incomingEvents = MutableSharedFlow<GameEvent>()
    override val incomingEvents = _incomingEvents.asSharedFlow()
    
    override suspend fun sendEvent(event: GameEvent) {
        delay(10L)  // Simular latencia
        _incomingEvents.emit(event)  // ← LOOPBACK: regresa inmediatamente
    }
}
```

**¿Qué hace?**
- Implementación de desarrollo sin hardware
- Todos los eventos que envías **te regresan** como si vinieran de la red
- Permite desarrollar minijuegos sin Bluetooth real
- Simula latencia con `delay()` para realismo

---

### Archivo: `network/MultiplayerModule.kt` (Singleton)

```kotlin
object MultiplayerModule {
    private val localPlayer = Player(
        id = UUID.randomUUID().toString(),
        name = "Yo",
        score = 0,
        isHost = true
    )
    
    // ⭐ CAMBIAR AQUÍ CUANDO IMPLEMENTES BLUETOOTH
    val manager: MultiplayerManager = LocalMultiplayerManager(localPlayer)
    
    fun getLocalPlayer(): Player = localPlayer
}
```

**¿Qué hace?**
- Provee instancia global única del manager
- En CompiladordiceViewModel: `val manager = MultiplayerModule.manager`
- **PUNTO CRÍTICO:** Cuando implementes Bluetooth:
  ```kotlin
  // Solo cambia esta línea:
  val manager: MultiplayerManager = BluetoothMultiplayerManager(...)
  // Nada más. Ni los ViewModels, ni los minijuegos cambian.
  ```

---

## 🎨 PARTE 2: NAVEGACIÓN Y MENÚ

### Archivo: `ui/theme/Color.kt`

Paleta de colores personalizada:

```kotlin
object ESCOMColors {
    val BackgroundDark = Color(0xFF0D0D1A)  // Negro profundo ESCOM
    val Primary = Color(0xFFE63946)         // Rojo para acciones
    val Secondary = Color(0xFF00D4AA)       // Cyan para destaque
    val Accent = Color(0xFFFFD60A)          // Amarillo para énfasis
    
    // Minijuego Compilador Dice
    val ButtonRed = Color(0xFFE63946)       
    val ButtonGreen = Color(0xFF00C48C)     
    val ButtonBlue = Color(0xFF5B8DEF)      
    val ButtonYellow = Color(0xFFFFD60A)    
}
```

Justificación:
- Contraste alto para legibilidad en dispositivos móviles
- Colores vibrantes para visibilidad en todos los minijuegos
- Tema oscuro para reducir fatiga visual

---

### Archivo: `ui/theme/Theme.kt`

```kotlin
@Composable
fun ESCOMPartyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = ESCOMColors.Primary,
            secondary = ESCOMColors.Secondary,
            background = ESCOMColors.BackgroundDark,
            // ...
        ),
        content = content
    )
}
```

**¿Qué hace?** Aplica colores globales a toda la UI.

---

### Archivo: `MainActivity.kt`

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ESCOMPartyTheme {
                val navController = rememberNavController()
                NavHost(navController, startDestination = "menu") {
                    composable("menu") { MenuScreen(navController) }
                    composable("lobby") { LobbyScreen(navController) }
                    composable("compilador_dice") { CompiladordiceScreen(navController) }
                    // ...
                }
            }
        }
    }
}
```

**¿Qué hace?**
- Punto de entrada de la aplicación
- NavHost maneja navegación entre pantallas
- Aplica tema global ESCOMPartyTheme

---

### Archivo: `ui/screens/MenuScreen.kt`

Pantalla principal con:
- ✓ Título "ESCOM PARTY" grande en rojo
- ✓ Subtítulo en cyan
- ✓ 3 botones para minijuegos
- ✓ 1 botón "MULTIJUGADOR"

---

### Archivo: `ui/screens/LobbyScreen.kt`

Sala de espera multijugador:
- ✓ Lista de jugadores de `MultiplayerModule.manager.connectedPlayers`
- ✓ Muestra nombre, score, e indicador de host (👑)
- ✓ Botón para volver

---

## 🎮 PARTE 3: EL COMPILADOR DICE (Simon Says con Temática de Compilador)

### Mecánica del Juego

**Fase 1: Máquina**
```
0. Generar número aleatorio (0-3) → agregar a secuencia
1. Para cada botón en secuencia:
   - Botón BRILLA 500ms (color completo)
   - Pausa 300ms (color 60% opacidad)
2. Pasar a Fase Jugador
```

**Fase 2: Jugador**
```
1. El jugador toca botones
2. Cada tap → valida contra secuencia
3. Si falla → LOSE
4. Si completa secuencia → Fase 1 ronda siguiente
5. Si llega a ronda 10 → WIN
```

---

### Archivo: `minigames/compilador_dice/CompiladordiceViewModel.kt`

```kotlin
class CompiladordiceViewModel(
    private val localPlayer: Player,
    private val multiplayerManager: MultiplayerManager
)
```

**Estados:**
```kotlin
_phase: MutableStateFlow<CompiladordicePhase> // IDLE, SHOWING, PLAYER_TURN, WIN, LOSE
_highlightedButton: MutableStateFlow<Int?>     // Índice del botón que brilla
_round: MutableStateFlow<Int>                  // Ronda actual (1-10)
_scores: MutableStateFlow<Map<String, Int>>    // Puntuaciones
```

**Flujo de evento clave — `onButtonTapped()`:**

```kotlin
fun onButtonTapped(buttonIndex: Int) {
    // 1️⃣ ENVIAR A LA RED
    val action = GameEvent.MinigameAction(
        playerId = localPlayer.id,
        action = "BUTTON_TAP",
        payload = buttonIndex.toString()
    )
    multiplayerManager.sendEvent(action)
    
    // 2️⃣ PROCESAR LOCALMENTE (MISMA FUNCIÓN)
    processButtonTap(buttonIndex)
}
```

**En `processButtonTap()`:**
```kotlin
private suspend fun processButtonTap(buttonIndex: Int) {
    playerSequence.add(buttonIndex)
    highlightButton(buttonIndex)  // Flash visual
    
    // Validar
    if (playerSequence.last() != sequence[playerSequence.size - 1]) {
        _phase.value = CompiladordicePhase.LOSE  // ❌ FALLO
        return
    }
    
    // Si completó la secuencia
    if (playerSequence.size == sequence.size) {
        if (sequence.size >= maxRounds) {
            _phase.value = CompiladordicePhase.WIN  // ✅ GANÓ
        } else {
            nextRound()  // Siguiente ronda
        }
    }
}
```

**¿Por qué funciona en multijugador?**

Cuando otro jugador toca un botón:
1. El ViewModel recibe `GameEvent.MinigameAction` de `incomingEvents`
2. Llama a `processButtonTap()` igual que si fuera local
3. La lógica es **idéntica** sin importar el origen

---

### Archivo: `minigames/compilador_dice/CompiladordiceScreen.kt`

```kotlin
@Composable
fun CompiladordiceScreen(navController: NavController) {
    val viewModel = remember {
        CompiladordiceViewModel(
            MultiplayerModule.getLocalPlayer(),
            MultiplayerModule.manager
        )
    }
    
    val phase = viewModel.phase.collectAsState()
    val highlightedButton = viewModel.highlightedButton.collectAsState()
    // ...
    
    Column { /* UI */ }
}
```

**Estructura UI:**

```
┌─────────────────────────────────────┐
│  El Compilador Dice                 │
│  Observa la secuencia... (estado)   │
│  Ronda 3 / 10                       │
├─────────────────────────────────────┤
│        🎮 Grid 2x2 de Botones       │
│  ┌──────────────┬──────────────┐    │
│  │  🔴 Rojo     │  🟢 Verde    │    │
│  │  (animado)   │  (animado)   │    │
│  ├──────────────┼──────────────┤    │
│  │  🔵 Azul     │  🟡 Amarillo │    │
│  │  (animado)   │  (animado)   │    │
│  └──────────────┴──────────────┘    │
├─────────────────────────────────────┤
│  [INICIAR JUEGO] (fase IDLE)        │
│  Puntuación: 5                      │
└─────────────────────────────────────┘
```

**Animación de botones:**

```kotlin
@Composable
fun GameButton(...) {
    val animatedColor = animateColorAsState(
        targetValue = if (isHighlighted) 
            baseColor.copy(alpha = 1f)  // Brillante
        else 
            baseColor.copy(alpha = 0.6f)  // Oscuro
    )
    
    Column(
        modifier = Modifier
            .background(animatedColor.value, RoundedCornerShape(16.dp))
            .clickable(enabled = isEnabled) { onTap() }
    ) { /* contenido */ }
}
```

**Transiciones de fase:**

| Fase | Acción | UI |
|------|--------|-----|
| IDLE | Usuario toca "INICIAR" | Botón activo |
| SHOWING | Máquina muestra secuencia | Botones destellan, clicks deshabilitados |
| PLAYER_TURN | Espera input del jugador | "Tu turno", botones activos |
| WIN | Jugador completó 10 rondas | "¡GANASTE!" overlay |
| LOSE | Jugador falló | "Perdiste" overlay + botones deshabilitados |

---

## 📊 Integración Multijugador: Ejemplo Completo

Imagina 2 jugadores en red:

```
DISPOSITIVO A (Jugador 1)          DISPOSITIVO B (Jugador 2)
━━━━━━━━━━━━━━━━━━━━━━━━           ━━━━━━━━━━━━━━━━━━━━━━━━
1. Toca botón 1 (rojo)
   ↓
   onButtonTapped(1)
   ├─ Envía: MinigameAction(A, "BUTTON_TAP", "1")
   ├─ A: MultiplayerManager.sendEvent()
   └─ Procesa localmente: processButtonTap(1)
   
2. El evento "viaja por red"
   (en Local solo regresa inmediatamente)
                                   3. Recibe evento
                                      ↓
                                      incomingEvents.collect()
                                      ↓
                                      handleRemoteEvent()
                                      ↓
                                      Muestra que A tocó botón 1
```

---

## 🚀 Cómo Cambiar a Bluetooth (Versión 2)

1. **Crear archivo nuevo:** `network/BluetoothMultiplayerManager.kt`

```kotlin
class BluetoothMultiplayerManager(
    private val context: Context,
    private val localPlayer: Player
) : MultiplayerManager {
    
    override val incomingEvents = MutableSharedFlow<GameEvent>()
    override val connectedPlayers = MutableStateFlow<List<Player>>(listOf(localPlayer))
    
    override suspend fun sendEvent(event: GameEvent) {
        // Serializar a JSON
        val json = Json.encodeToString(event)
        // Enviar por Bluetooth
        bluetoothSocket.outputStream.write(json.toByteArray())
    }
}
```

2. **Cambiar UNA línea en `MultiplayerModule.kt`:**

```kotlin
// Antes:
val manager: MultiplayerManager = LocalMultiplayerManager(localPlayer)

// Después:
val manager: MultiplayerManager = BluetoothMultiplayerManager(context, localPlayer)
```

3. **¡Listo!** Todos los minijuegos siguen funcionando sin cambios.

---

## 📦 Dependencias Mínimas

```kotlin
// Compose (UI)
androidx.compose.ui:ui:1.5.4
androidx.compose.material3:material3:1.1.2
androidx.navigation:navigation-compose:2.7.5

// Kotlin
org.jetbrains.kotlinx:kotlinx-coroutines-*:1.7.3
org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.0

// Android
androidx.activity:activity-compose:1.8.0
androidx.core:core-ktx:1.12.0
```

**Sin Hilt, sin Room, sin Retrofit.** Solo lo que necesitas.

---

## ✅ Checklist: Antes de Pasar a Bluetooth

- [ ] Se ejecuta sin errores
- [ ] MenuScreen navega correctamente
- [ ] CompiladordiceScreen funciona (single-player)
- [ ] Los botones responden y aníman
- [ ] Ganas después de 10 rondas
- [ ] Pierdes al fallar una secuencia
- [ ] LobbyScreen muestra jugador local
- [ ] Los estados se actualizan correctamente

---

## 🎯 Próximos Minijuegos (Plantilla)

```kotlin
// debug_blitz/DebugBlitzViewModel.kt
class DebugBlitzViewModel(
    private val localPlayer: Player,
    private val multiplayerManager: MultiplayerManager
) {
    override val incomingEvents: Flow<GameEvent> = multiplayerManager.incomingEvents
    override val connectedPlayers: StateFlow<List<Player>> = 
        multiplayerManager.connectedPlayers
    
    fun onAction(data: String) {
        viewModelScope.launch {
            // Enviar evento + procesar
            multiplayerManager.sendEvent(
                GameEvent.MinigameAction("DEBUG_ANSWER", data)
            )
            validate(data)
        }
    }
}
```

Cada minijuego sigue **exactamente** este patrón.

---

## 📝 Notas Finales

1. **Sin Hilt:** ViewModel se instancia manualmente en `Screen`
   ```kotlin
   val viewModel = remember { CompiladordiceViewModel(...) }
   ```

2. **Flow Reactivo:** Los states se actualizan automáticamente
   ```kotlin
   val phase = viewModel.phase.collectAsState()  // Recompone cuando cambia
   ```

3. **Eventos de Red:** No requieren serialización extra
   ```kotlin
   @Serializable
   data class MinigameAction(...) : GameEvent()  // Ya serializable
   ```

4. **Multijugador sin Complicaciones:** Los minijuegos nunca saben si es red o local

---

¡El proyecto está listo para desarrollo! 🚀

