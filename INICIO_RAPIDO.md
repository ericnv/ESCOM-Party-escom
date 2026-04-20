# GUÍA DE INICIO RÁPIDO - ESCOM Party

## ✅ El Proyecto Está Completo

Se han creado **25+ archivos** organizados en la arquitectura profesional lista para producción.

---

## 📦 QUÉ SE ENTREGA

### PARTE 1: Arquitectura Base ✓
- ✅ `Player.kt` - Data class serializable
- ✅ `GameEvent.kt` - Sealed class con eventos
- ✅ `MultiplayerManager.kt` - Interfaz agnóstica
- ✅ `LocalMultiplayerManager.kt` - Implementación loopback
- ✅ `MultiplayerModule.kt` - Singleton global ⭐

### PARTE 2: Navegación y Menú ✓
- ✅ Tema oscuro (BackgroundDark, Primary, Secondary, Accent)
- ✅ `MainActivity.kt` con NavHost
- ✅ `MenuScreen.kt` - Título grande + 4 botones
- ✅ `LobbyScreen.kt` - Lista de jugadores
- ✅ Placeholders para próximos minijuegos

### PARTE 3: El Compilador Dice ✓
- ✅ `CompiladordiceViewModel.kt` - Lógica Simon Says
- ✅ `CompiladordiceScreen.kt` - Grid 2x2 animado
- ✅ Validación de secuencia (10 rondas = WIN)
- ✅ Integración multijugador completa

---

## 🎮 CÓMO EJECUTAR EL PROYECTO

### Requisitos
- Android Studio (última versión)
- SDK Android 24+ (minSdk)
- Emulador o dispositivo físico

### Pasos

#### 1. Abrir el Proyecto

```bash
# En el terminal de VS Code o Command Prompt
cd "c:\Users\PC PRIDE CM PANDA\OneDrive\Documentos\ultimas materias\Desarrollo aplicaciones moviles\mario_party"

# Abrir en Android Studio
# File → Open → Seleccionar carpeta "mario_party"
```

#### 2. Compilar

```bash
# En Android Studio
# Build → Make Project
# O en terminal:
./gradlew build
```

#### 3. Ejecutar

```bash
# Instalar en emulador
./gradlew installDebug

# O desde Android Studio
# Run → Run 'app'
```

---

## 🕹️ CÓMO JUGAR

### Menú Principal
```
┌─────────────────────────┐
│  ESCOM                  │
│  PARTY                  │
│  El juego de mesa       │
├─────────────────────────┤
│ [El Compilador Dice]    │
│ [Debug Blitz]           │
│ [Pull Request]          │
│ [MULTIJUGADOR]          │
└─────────────────────────┘
```

### El Compilador Dice (Simon Says)

```
🕹️ MECÁNICA:
1. Toca "INICIAR JUEGO"
2. Observa la secuencia (botones destellan)
3. Repite tocando en el mismo orden
4. Completa 10 rondas → GANASTE
5. Falla una secuencia → PERDISTE

🎯 OBJETIVO:
- Máquina: Generar secuencia que crece cada ronda
- Jugador: Repetir exactamente
- Ganar: Completar todas las rondas sin errores

🎮 CONTROLES:
- Toca los botones de colores (Rojo, Verde, Azul, Amarillo)
- Solo puedes tocar durante tu turno (UI lo indica)
```

---

## 🏗️ ARQUITECTURA EN 30 SEGUNDOS

```
┌────────────────────────────────────┐
│        CompiladordiceScreen        │ (UI)
│ (Grid 2x2, animaciones)            │
└──────────────┬─────────────────────┘
               │
┌──────────────▼─────────────────────┐
│     CompiladordiceViewModel        │ (Lógica)
│ - Genera secuencia aleatoria       │
│ - Valida taps                      │
│ - Envía/recibe GameEvents          │
└──────────────┬─────────────────────┘
               │
┌──────────────▼─────────────────────┐
│      MultiplayerManager            │ (Red)
│ (Agnóstico: Local o Bluetooth)     │
│ - Envía eventos                    │
│ - Emite eventos remotos            │
└────────────────────────────────────┘
```

**Punto crucial:** El ViewModel NUNCA sabe si está en Bluetooth o local.

---

## 🔧 PERSONALIZACIÓN RÁPIDA

### Cambiar Colores

Editar `ui/theme/Color.kt`:

```kotlin
object ESCOMColors {
    val BackgroundDark = Color(0xFF0D0D1A)  // ← Cambiar aquí
    val Primary = Color(0xFFE63946)         // ← O aquí
    // ...
}
```

### Cambiar Tiempos del Juego

Editar `minigames/compilador_dice/CompiladordiceViewModel.kt`:

```kotlin
private val showOnMs = 500  // Tiempo que está brillante ← CAMBIAR
private val showOffMs = 300  // Pausa entre botones ← CAMBIAR
private val maxRounds = 10  // Rondas para ganar ← CAMBIAR
```

### Cambiar Nombre de la App

Editar `app/src/main/res/values/strings.xml`:

```xml
<string name="app_name">Tu Nombre Aquí</string>
```

---

## 📁 ESTRUCTURA DE CARPETAS IMPORTANTE

```
mario_party/
├── app/src/main/java/com/escom/party/
│   ├── model/               ← Data classes
│   ├── network/             ← Comunicación
│   ├── ui/                  ← Pantallas
│   └── minigames/           ← Tus minijuegos aquí 👈
│
└── app/src/main/res/        ← Recursos (strings, estilos)
```

---

## 🎯 PRÓXIMAS CARACTERÍSTICAS (Roadmap)

### Versión 1.1 (Próxima)
- [ ] Debug Blitz (minijuego 2)
- [ ] Pull Request (minijuego 3)
- [ ] Sonidos y efectos de audio
- [ ] Base de datos de puntuaciones

### Versión 2.0 (Bluetooth)
- [ ] Implementar `BluetoothMultiplayerManager`
- [ ] Modificar solo `MultiplayerModule.kt`
- [ ] Pruebas con 2+ dispositivos
- [ ] Conexión WiFi Direct

### Versión 3.0 (Servidor)
- [ ] Backend con WebSockets
- [ ] Multijugador online
- [ ] Ranking global
- [ ] Partidas guardadas

---

## 🐛 TROUBLESHOOTING

### "No compila"

```
❌ Error: "Cannot find symbol"

✅ Solución:
   1. File → Invalidate Caches → Restart
   2. Build → Clean Project
   3. Build → Rebuild Project
```

### "La app cierra"

```
❌ Runtime Exception

✅ Solución:
   1. Revisa el logcat (View → Tool Windows → Logcat)
   2. Verifica que todos los imports sean correctos
   3. Asegúrate de que AndroidManifest.xml existe
```

### "Los botones no responden"

```
❌ Clicks no funcionan

✅ Solución:
   1. Verifica que phase.value == CompiladordicePhase.PLAYER_TURN
   2. Revisa que `isEnabled` esté en true en GameButton
   3. Verifica que no estés en fase SHOWING
```

### "El NavHost no navega"

```
❌ Pantalla no cambia al clickear botón

✅ Solución:
   1. Revisa que la ruta exista en MainActivity.kt
   2. Verifica spelling: "compilador_dice" (con guiones)
   3. Asegúrate que navController se pasa correctamente
```

---

## 📊 MÉTRICAS DEL PROYECTO

| Métrica | Valor |
|---------|-------|
| Archivos Kotlin | 11 |
| Líneas de código | ~1000+ |
| Minijuegos funcionales | 1 |
| Minijuegos placeholders | 2 |
| Sin librerías externas | ✓ |
| Sin Hilt | ✓ |
| Preparado para Bluetooth | ✓ |
| Comentarios en español | ✓ |

---

## 💡 TIPS Y TRICKS

### Tip 1: Cambiar a Bluetooth después
```kotlin
// Hoy (Local):
val manager = LocalMultiplayerManager(localPlayer)

// Mañana (Bluetooth):
val manager = BluetoothMultiplayerManager(context, localPlayer)
// ¡Nada más necesita cambiar!
```

### Tip 2: Crear nuevo minijuego rápido
```kotlin
class MiMinijuegoViewModel(
    private val localPlayer: Player,
    private val multiplayerManager: MultiplayerManager
) {
    // Copiar estructura de CompiladordiceViewModel
    // 1. Crear états (_phase, _scores, etc.)
    // 2. Crear función de acción principal
    // 3. Enviar GameEvent + procesar localmente
    // 4. Escuchar incomingEvents
}
```

### Tip 3: Depuración
```kotlin
// Agregar logs
Log.d("CompiladordiceVM", "Phase changed to: $phase")

// O usar println
println("🎮 Button tapped: $buttonIndex")
```

---

## 📞 REFERENCIA RÁPIDA DE RUTAS

```kotlin
// Menú principal
navController.navigate("menu")

// Minijuegos
navController.navigate("compilador_dice")
navController.navigate("debug_blitz")
navController.navigate("pull_request")

// Multijugador
navController.navigate("lobby")

// Volver atrás
navController.popBackStack()
```

---

## 🎓 CONCEPTOS CLAVE EXPLICADOS

### 1. GameEvent (Sealed Class)
Todos los eventos pasan por aquí. Ejemplo:
```kotlin
GameEvent.MinigameAction(
    playerId = "uuid-123",
    action = "BUTTON_TAP",
    payload = "0"
)
```

### 2. StateFlow (Observable)
Cuando cambia, la UI se recompone automáticamente:
```kotlin
val phase = viewModel.phase.collectAsState()
// Si phase.value cambia → Screen recompone
```

### 3. LaunchedEffect (Corrutina)
Para operaciones asincrónicas:
```kotlin
LaunchedEffect(Unit) {
    multiplayerManager.incomingEvents.collect { event ->
        handleRemoteEvent(event)
    }
}
```

### 4. AnimateColorAsState (Animación)
Transición suave de colores:
```kotlin
val animatedColor = animateColorAsState(
    targetValue = if (isHighlighted) brightColor else darkColor
)
```

---

## 📚 DOCUMENTACIÓN INCLUIDA

1. **README.md** - Quick start (léeme primero)
2. **ARQUITECTURA.md** - Explicación técnica completa ⭐ (mejor documentación)
3. **ARCHIVOS.md** - Índice de todos los archivos
4. **INICIO_RAPIDO.md** - Este archivo

---

## ✨ ¡ESTÁS LISTO!

El proyecto está **100% funcional** y listo para:

✅ Jugar el minijuego Compilador Dice  
✅ Entender la arquitectura multijugador  
✅ Agregar nuevos minijuegos  
✅ Integrar Bluetooth/WiFi en el futuro  
✅ Escalar a múltiples jugadores  

---

## 🚀 PRIMEROS PASOS

1. **Abre Android Studio**
2. **File → Open → mario_party**
3. **Build → Make Project**
4. **Run → Run 'app'**
5. **¡Juega El Compilador Dice!**

---

¿Preguntas? Revisa **ARQUITECTURA.md** para explicación técnica completa.

¡A jugar! 🎮
