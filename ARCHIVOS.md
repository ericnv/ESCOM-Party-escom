# ÍNDICE DE ARCHIVOS - ESCOM Party

## 📁 Estructura Completa del Proyecto

```
mario_party/
│
├─ 📄 build.gradle.kts (Configuración raíz)
├─ 📄 settings.gradle.kts
├─ 📄 README.md (Quick Start)
├─ 📄 ARQUITECTURA.md (Este archivo - Guía completa)
├─ 📄 ARCHIVOS.md (Este archivo - Índice)
├─ 📄 .gitignore
├─ 📄 local.properties
└─ app/
    ├─ 📄 build.gradle.kts (Dependencias del app)
    ├─ 📄 proguard-rules.pro
    │
    └─ src/main/
        ├─ 📄 AndroidManifest.xml (Configuración de app)
        │
        ├─ res/
        │   └─ values/
        │       ├─ 📄 strings.xml (Strings estáticas)
        │       └─ 📄 styles.xml (Estilos del tema)
        │
        └─ java/com/escom/party/
            │
            ├─ 📄 MainActivity.kt ⭐ PUNTO DE ENTRADA
            │   └─ Contiene NavHost y rutas principales
            │
            ├─ model/ (Data Classes)
            │   ├─ 📄 Player.kt
            │   │   └─ @Serializable para JSON
            │   └─ 📄 GameEvent.kt
            │       └─ Sealed class con todos los eventos
            │
            ├─ network/ (Arquitectura de Comunicación)
            │   ├─ 📄 MultiplayerManager.kt (Interfaz)
            │   │   └─ Define contrato: sendEvent(), incomingEvents
            │   ├─ 📄 LocalMultiplayerManager.kt (Implementación local)
            │   │   └─ Modo loopback para desarrollo
            │   └─ 📄 MultiplayerModule.kt (Singleton) ⭐
            │       └─ CAMBIAR AQUÍ PARA BLUETOOTH
            │
            ├─ ui/
            │   │
            │   ├─ theme/
            │   │   ├─ 📄 Color.kt (Paleta de colores ESCOM)
            │   │   └─ 📄 Theme.kt (MaterialTheme)
            │   │
            │   └─ screens/
            │       ├─ 📄 MenuScreen.kt
            │       │   └─ Título, 3 minijuegos, botón multijugador
            │       ├─ 📄 LobbyScreen.kt
            │       │   └─ Sala de espera + lista de jugadores
            │       └─ 📄 Placeholders.kt
            │           ├─ DebugBlitzScreen()
            │           └─ PullRequestScreen()
            │
            └─ minigames/
                └─ compilador_dice/ (Minijuego: Simon Says)
                    ├─ 📄 CompiladordiceViewModel.kt ⭐
                    │   ├─ Genera secuencia aleatoria
                    │   ├─ Valida taps
                    │   ├─ Envía/recibe GameEvents
                    │   └─ Estados: IDLE, SHOWING, PLAYER_TURN, WIN, LOSE
                    │
                    └─ 📄 CompiladordiceScreen.kt
                        ├─ Grid 2x2 de botones (Rojo, Verde, Azul, Amarillo)
                        ├─ Animaciones con animateColorAsState
                        ├─ Overlays de ganar/perder
                        └─ Instancia ViewModel sin Hilt
```

---

## 📋 QUÉ HACE CADA ARCHIVO

### 🔴 ARQUITECTURA BASE (model/ y network/)

| Archivo | Propósito | Líneas |
|---------|-----------|--------|
| **Player.kt** | Data class serializable del jugador | ~15 |
| **GameEvent.kt** | Sealed class de todos los eventos | ~50 |
| **MultiplayerManager.kt** | Interfaz (contrato) del gestor multijugador | ~25 |
| **LocalMultiplayerManager.kt** | Implementación loopback para desarrollo | ~50 |
| **MultiplayerModule.kt** | Singleton que provee el manager global ⭐ | ~25 |

### 🎨 UI Y NAVEGACIÓN (ui/)

| Archivo | Propósito | Líneas |
|---------|-----------|--------|
| **Color.kt** | Paleta de colores (BackgroundDark, Primary, etc.) | ~20 |
| **Theme.kt** | MaterialTheme con colores personalizados | ~20 |
| **MainActivity.kt** | Activity principal + NavHost + rutas | ~50 |
| **MenuScreen.kt** | Menú principal (Título + 4 botones) | ~80 |
| **LobbyScreen.kt** | Sala de espera + lista de jugadores | ~90 |
| **Placeholders.kt** | Pantallas placeholder para otros minijuegos | ~60 |

### 🎮 MINIJUEGO - EL COMPILADOR DICE

| Archivo | Propósito | Líneas |
|---------|-----------|--------|
| **CompiladordiceViewModel.kt** | Lógica del juego (Simon Says) | ~180 |
| **CompiladordiceScreen.kt** | Grid 2x2 + Animaciones + Overlays | ~200 |

### ⚙️ CONFIGURACIÓN Y RECURSOS

| Archivo | Propósito | Líneas |
|---------|-----------|--------|
| **build.gradle.kts** (raíz) | Plugins (Android, Kotlin, Serialization) | ~10 |
| **build.gradle.kts** (app) | Dependencias del proyecto | ~70 |
| **settings.gradle.kts** | Configuración de módulos | ~15 |
| **AndroidManifest.xml** | Declaración de actividades y permisos | ~30 |
| **strings.xml** | Strings estáticas | ~3 |
| **styles.xml** | Tema Android | ~3 |
| **proguard-rules.pro** | Reglas de obfuscación | ~12 |
| **README.md** | Guía rápida de inicio | ~150 |
| **ARQUITECTURA.md** | Documentación técnica completa | ~500+ |

---

## 🎯 FLUJO DE DESARROLLO

### 1️⃣ Para Agregar un Nuevo Minijuego

1. Crear carpeta: `minigames/tu_minijuego/`
2. Crear ViewModel:
   ```kotlin
   class TuMinijuegoViewModel(
       private val localPlayer: Player,
       private val multiplayerManager: MultiplayerManager
   )
   ```
3. Crear Screen:
   ```kotlin
   @Composable
   fun TuMinijuegoScreen(navController: NavController) {
       val viewModel = remember { TuMinijuegoViewModel(...) }
   }
   ```
4. Agregar ruta en MainActivity:
   ```kotlin
   composable("tu_minijuego") { TuMinijuegoScreen(navController) }
   ```
5. Agregar botón en MenuScreen

---

### 2️⃣ Para Integrar Bluetooth

1. Crear: `network/BluetoothMultiplayerManager.kt`
2. Cambiar en `MultiplayerModule.kt`:
   ```kotlin
   val manager: MultiplayerManager = BluetoothMultiplayerManager(...)
   ```
3. ¡Listo! Todos los minijuegos funcionan automáticamente

---

### 3️⃣ Para Compilar y Ejecutar

```bash
# Compilar
./gradlew build

# Instalar y ejecutar en emulador
./gradlew installDebug

# Desde Android Studio
# Build → Build Bundle(s) / APK(s) → Build APK(s)
```

---

## 🔑 PUNTOS CLAVE

### ⭐ Cuatro Archivos MÁS IMPORTANTES

1. **MultiplayerModule.kt**
   - Una línea lo cambia TODO
   - Cambiar `LocalMultiplayerManager` → `BluetoothManager` transforma la app

2. **CompiladordiceViewModel.kt**
   - Muestra el patrón correcto para minijuegos
   - `onButtonTapped()` → Envía evento + Procesa localmente
   - Otros minijuegos copian este patrón

3. **GameEvent.kt**
   - Define la "moneda común" de comunicación
   - Todos los eventos pasan por aquí
   - Agnóstico de red

4. **MainActivity.kt**
   - Punto de entrada
   - Define navegación de toda la app

---

## 📊 ESTADÍSTICAS DEL PROYECTO

- **Total de archivos:** 25+
- **Líneas de Kotlin:** ~500+
- **Sin librerías externas:** ✓ (Solo Compose, Coroutines, Serialization)
- **Sin Hilt:** ✓ (Inyección manual)
- **Minijuegos incluidos:** 1 (más 2 placeholders)
- **Jugadores soportados:** 2+ (escalable)
- **Modos de conexión:** Local (Bluetooth ready)

---

## 🚀 ESCALA DE COMPLEJIDAD

```
Nivel 1: Entender la arquitectura (leer ARQUITECTURA.md)
   ↓
Nivel 2: Modificar CompiladordiceScreen (cambiar colores, tiempos)
   ↓
Nivel 3: Crear nuevo minijuego (copiar patrón ViewModel→Screen)
   ↓
Nivel 4: Implementar Bluetooth (crear BluetoothMultiplayerManager)
   ↓
Nivel 5: Agregar persistencia (Room + Database)
   ↓
Nivel 6: Servidor multijugador (Backend con WebSockets)
```

---

## 📞 REFERENCIA RÁPIDA

**¿Cómo...?**

| Pregunta | Solución |
|----------|----------|
| ...cambiar colores? | Editar `ui/theme/Color.kt` |
| ...agregar nueva ruta? | Agregar en `MainActivity.kt` NavHost |
| ...crear minijuego? | Copiar patrón de `compilador_dice/` |
| ...pasar a Bluetooth? | Editar `MultiplayerModule.kt` línea 1 |
| ...escuchar eventos remotos? | ViewModels ya lo hacen automáticamente |
| ...enviar datos entre jugadores? | Usar `gameEvent.MinigameAction()` |
| ...mostrar error? | Cambiar `_phase.value = CompiladordicePhase.LOSE` |
| ...compilar? | `./gradlew build` |

---

## 🎓 CONCEPTOS CLAVE

1. **Sealed Class → GameEvent**
   - Todos los eventos del juego pasan por aquí
   - Type-safe gracias a Kotlin

2. **Flow → Reactividad**
   - `incomingEvents: Flow<GameEvent>`
   - Se actualiza automáticamente

3. **StateFlow → Observable State**
   - `connectedPlayers: StateFlow<List<Player>>`
   - Componentes se recomponen cuando cambia

4. **Inyección Manual sin Hilt**
   - `remember { CompiladordiceViewModel(...) }`
   - Simple, sin boilerplate

5. **Animación con Compose**
   - `animateColorAsState()` para brightness
   - Replace efecto visual sin threads

---

¡Proyecto completo y listo para desarrollar! 🎮
