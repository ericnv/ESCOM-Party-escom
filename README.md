# ESCOM Party - Juego de Mesa Android

Una aplicación Android estilo Mario Party ambientada en la carrera de Ingeniería en Sistemas Computacionales (ESCOM).

## Estructura del Proyecto

```
mario_party/
├── app/
│   ├── src/main/
│   │   ├── java/com/escom/party/
│   │   │   ├── model/                           # Data classes (Player, GameEvent)
│   │   │   ├── network/                         # Gestión de conexión multijugador
│   │   │   ├── ui/
│   │   │   │   ├── theme/                      # Colores y estilos
│   │   │   │   └── screens/                    # Pantallas principales
│   │   │   └── minigames/
│   │   │       └── compilador_dice/            # Primer minijuego
│   │   ├── AndroidManifest.xml
│   │   └── res/                                 # Recursos
│   └── build.gradle.kts
├── build.gradle.kts                             # Configuración raíz
└── settings.gradle.kts
```

## PARTE 1 - ARQUITECTURA BASE

### 1. **model/Player.kt**
- Data class serializable con UUID, nombre, score e indicador de host
- Compatible con JSON para transmisión por red

### 2. **model/GameEvent.kt**
- Sealed class que define todos los eventos del juego
- Eventos: `PlayerJoined`, `PlayerLeft`, `GameStarted`, `MinigameAction`, `MinigameResult`
- Los minijuegos SOLO interactúan mediante estos eventos
- Agnóstico del medio de conexión

### 3. **network/MultiplayerManager.kt**
- Interfaz que define el contrato para multijugador
- Properties: `incomingEvents` (Flow), `connectedPlayers` (StateFlow)
- Functions: `sendEvent()`, `disconnect()`
- Los ViewModels dependen de esta interfaz, no de implementaciones concretas

### 4. **network/LocalMultiplayerManager.kt**
- Implementación "loopback" para desarrollo sin Bluetooth
- Los eventos se envían y regresan inmediatamente
- Permite testear minijuegos sin hardware real

### 5. **network/MultiplayerModule.kt**
- Singleton que provee la instancia global del MultiplayerManager
- **PUNTO CLAVE**: Para cambiar a Bluetooth, solo modifica esta línea:
  ```kotlin
  val manager: MultiplayerManager = BluetoothMultiplayerManager(...)
  ```
- Nada más necesita cambiar

**Ventaja de la arquitectura:** Los minijuegos nunca saben si están en red o local. Solo emiten/reciben GameEvents.

---

## PARTE 2 - NAVEGACIÓN Y MENÚ

### 6. **ui/theme/Color.kt**
- Paleta de colores personalizada:
  - Background: `#0D0D1A` (negro profundo)
  - Primary: `#E63946` (rojo)
  - Secondary: `#00D4AA` (cyan)
  - Accent: `#FFD60A` (amarillo)
  - Botones Compilador: Rojo, Verde, Azul, Amarillo

### 7. **MainActivity.kt**
- Configura el tema ESCOMPartyTheme
- NavHost con rutas:
  - "menu" → MenuScreen
  - "lobby" → LobbyScreen
  - "compilador_dice" → CompiladordiceScreen
  - "debug_blitz" → DebugBlitzScreen (placeholder)
  - "pull_request" → PullRequestScreen (placeholder)

### 8. **MenuScreen.kt**
- Título "ESCOM PARTY" en rojo y subtítulo en cyan
- 3 botones para minijuegos
- 1 botón especial "MULTIJUGADOR" para lobby

### 9. **LobbyScreen.kt**
- Muestra "Sala de espera"
- Lista de jugadores conectados desde `MultiplayerModule.manager.connectedPlayers`
- Información per-jugador: nombre, score, indicador de host

---

## PARTE 3 - EL COMPILADOR DICE 🎲

Minijuego Simon Says con temática de compilador.

### **MECÁNICA:**

1. **4 botones en grid 2x2** con colores: Rojo, Verde, Azul, Amarillo
2. **Fase máquina:** Generar secuencia aleatoria → botones destellen 500ms ON, 300ms OFF
3. **Fase jugador:** El jugador repite tapping en orden correcto
4. **Validación:**
   - Si falla → LOSE
   - Si completa → siguiente ronda
   - **10 rondas ganadas** → WIN
5. **Animación:** Color animado con `animateColorAsState`

### **INTEGRACIÓN MULTIJUGADOR:**

```kotlin
fun onButtonTapped(buttonIndex: Int) {
    // 1. Enviar evento de red
    val action = GameEvent.MinigameAction(
        playerId = localPlayer.id,
        action = "BUTTON_TAP",
        payload = buttonIndex.toString()
    )
    multiplayerManager.sendEvent(action)
    
    // 2. Procesar localmente (MISMA FUNCIÓN)
    processButtonTap(buttonIndex)
}
```

**La función `processButtonTap()` es idéntica si la acción vino de:**
- Pantalla local del jugador
- Red (otro jugador)

Esto permite que múltiples jugadores interactúen simultáneamente.

### **Archivos:**

**CompiladordiceViewModel.kt**
- Recibe `MultiplayerManager` y `Player` en constructor (inyección manual sin Hilt)
- States: `phase`, `highlightedButton`, `round`, `scores`
- Functions: `startGame()`, `onButtonTapped(index)`, `reset()`
- Maneja eventos remotos automáticamente

**CompiladordiceScreen.kt**
- Grid 2x2 de botones con animación de color
- Texto de estado dinámico
- Botón "INICIAR JUEGO" solo en fase IDLE
- ResultOverlay para ganar/perder con opciones Reintentar/Menú
- Usa `animateColorAsState` para brightness del botón

---

## DEPENDENCIAS

```kotlin
// Compose UI
androidx.compose.ui:ui:1.5.4
androidx.compose.material3:material3:1.1.2
androidx.navigation:navigation-compose:2.7.5

// Coroutines (para async)
org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3
org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3

// Serialization (JSON para red)
org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.0
```

**Sin librerías adicionales:** No usa Hilt, Room, Retrofit, etc. Solo lo esencial.

---

## CÓMO COMPILAR Y EJECUTAR

```bash
# Compilar
./gradlew build

# Ejecutar en emulador
./gradlew installDebug

# O directamente en Android Studio
gradlew assembleDebug
```

---

## PRÓXIMOS PASOS (Versión 2)

1. **Bluetooth/WiFi Direct:** Reemplazar `MultiplayerModule.kt` con `BluetoothMultiplayerManager`
2. **Minijuegos 2 y 3:** Debug Blitz y Pull Request
3. **Lógica de turnos:** Sistema para determinar turno de cada jugador
4. **Visualización remota:** Mostrar acciones de otros jugadores en tiempo real
5. **Sonidos y efectos:** Animaciones en las transiciones

---

## NOTAS DEL DESARROLLADOR

- **Sin Hilt:** ViewModel se instancia manualmente: `remember { CompiladordiceViewModel(...) }`
- **Sin Room:** No hay persistencia local aún
- **Flow-based:** Usa `StateFlow` y `Flow` para reactividad
- **Nivel básico:** Código legible y bien comentado en español

¡Listo para la siguiente fase! 🎮
