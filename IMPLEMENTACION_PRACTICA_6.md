# Práctica 6 - Implementación Completada

## Descripción General

Este documento detalla la implementación de los requisitos de la Práctica 6:
1. **Multiplayer Bluetooth** (componente crítico)
2. **Integración de Sensores** (acelerómetro, luz, giroscopio)
3. **Sistema de Temas Personalizable** (Guinda IPN, Azul ESCOM, modo claro/oscuro)
4. **Gestión de Permisos y Ciclo de Vida**

---

## 1. MULTIPLAYER BLUETOOTH

### Archivo Principal: `BluetoothMultiplayerManager.kt`

**Características:**
- Implementa la interfaz `MultiplayerManager` (drop-in replacement)
- Soporta rol **host** (servidor) y **cliente**
- Usa **Bluetooth Classic** (no BLE) con API Android nativa
- Serialización de eventos con `kotlinx.serialization`
- Reconexión automática mediante listeners de corrutinas
- Manejo de permisos Android 12+ (`BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN`)

**Cómo funciona:**

#### Modo Host
```kotlin
// En MainActivity o LobbyScreen
val bluetoothManager = MultiplayerModule.initializeBluetoothHost(context)
// Ahora acepta conexiones entrantes en BluetoothServerSocket
```

El host:
1. Crea un `BluetoothServerSocket` que escucha en el UUID del servicio
2. Acepta conexiones entrantes de clientes
3. Para cada conexión, configura streams (BufferedReader/PrintWriter)
4. Emite eventos recibidos al `incomingEvents` Flow

#### Modo Cliente
```kotlin
// En LobbyScreen, después de descubrir dispositivos
val remoteDevice: BluetoothDevice = ...
val bluetoothManager = MultiplayerModule.initializeBluetoothClient(context)
bluetoothManager.connectAsClient(remoteDevice)
```

El cliente:
1. Crea un socket hacia el host usando `createRfcommSocketToServiceRecord()`
2. Se conecta de forma síncrona (blocking)
3. Configura streams y comienza a escuchar

**Serialización de Eventos:**
```kotlin
// Envío
val event = GameEvent.MinigameAction(playerId, "BUTTON_TAP", "2")
val json = Json.encodeToString(event)  // {"playerId":"...", "action":"BUTTON_TAP", ...}
writer.println(json)  // \n termina el mensaje

// Recepción
val line = reader.readLine()  // Bloquea hasta \n
val event = Json.decodeFromString<GameEvent>(line)
_incomingEvents.emit(event)
```

**Permisos (AndroidManifest.xml):**
```xml
<!-- Android 11 e inferior -->
<uses-permission android:name="android.permission.BLUETOOTH" />
<uses-permission android:name="android.permission.BLUETOOTH_ADMIN" />

<!-- Android 12+ -->
<uses-permission android:name="android.permission.BLUETOOTH_CONNECT" />
<uses-permission android:name="android.permission.BLUETOOTH_SCAN" />
```

**Ciclo de Vida:**
```kotlin
// En onCreate
MultiplayerModule.initializeBluetoothHost(this)  // o initializeBluetoothClient

// En onPause/onDestroy
coroutineScope.launch { MultiplayerModule.manager.disconnect() }
```

---

## 2. INTEGRACIÓN DE SENSORES

### Archivo Principal: `GameSensorManager.kt`

**Sensores Implementados:**
1. **Acelerómetro** (TYPE_ACCELEROMETER) → Detección de shake
2. **Sensor de Luz** (TYPE_LIGHT) → Nivel de luz ambiental (lux)
3. **Giroscopio** (TYPE_GYROSCOPE) → Rotación en ejes X, Y, Z (bonus)

**API Singleton:**
```kotlin
val sensorManager = GameSensorManager.getInstance(context)

// En onResume()
sensorManager.startListening()

// En onPause()
sensorManager.stopListening()

// En onDestroy()
sensorManager.cleanup()
```

**Monitoreo en Tiempo Real (StateFlows):**
```kotlin
val isShaking = sensorManager.isShaking.collectAsState()
val shakeIntensity = sensorManager.shakeIntensity.collectAsState()
val lightLevel = sensorManager.lightLevel.collectAsState()
val gyroX = sensorManager.gyroX.collectAsState()
```

**Integración en Minijuego (Compiler Dice):**
```kotlin
// CompiladordiceViewModel ahora recibe sensorManager
class CompiladordiceViewModel(
    localPlayer: Player,
    multiplayerManager: MultiplayerManager,
    sensorManager: GameSensorManager?  // Opcional
)

// El ViewModel escucha shakes y tapea un botón aleatorio
init {
    if (sensorManager != null) {
        viewModelScope.launch {
            sensorManager.isShaking.collect { isShaking ->
                if (isShaking && _phase.value == PLAYER_TURN) {
                    onButtonTapped(Random.nextInt(0, 4))
                }
            }
        }
    }
}
```

**Configuración de Umbrales:**
```kotlin
// Cambiar sensibilidad del shake (m/s²)
sensorManager.setShakeThreshold(20f)  // Más sensible
sensorManager.setShakeThreshold(30f)  // Menos sensible

// Cambiar umbral de luz para modo oscuro automático (lux)
sensorManager.setLightThreshold(50f)   // < 50 = oscuro
```

**Determinar si usar modo oscuro:**
```kotlin
if (sensorManager.shouldUseDarkMode()) {
    // Usar tema oscuro
}
```

**Habilitar/Deshabilitar Sensores:**
```kotlin
sensorManager.setAccelEnabled(true)   // Habilitar acelerómetro
sensorManager.setLightEnabled(false)  // Deshabilitar luz
sensorManager.setGyroEnabled(true)    // Habilitar giroscopio
```

---

## 3. SISTEMA DE TEMAS PERSONALIZABLE

### Archivos Principales:
- `ThemeSystem.kt` → Definición de paletas de colores
- `ThemeManager.kt` → Gestor dinámico con DataStore

**Temas Disponibles:**
```kotlin
enum class ThemeType {
    GUINDA_IPN,   // #6A0F2A (color del IPN)
    AZUL_ESCOM    // #003DA5 (color de ESCOM)
}
```

**Cada tema tiene variantes Claro y Oscuro:**
```kotlin
object ColorPalette {
    object GuindaDark : ColorPalette { ... }
    object GuindaLight : ColorPalette { ... }
    object AzulDark : ColorPalette { ... }
    object AzulLight : ColorPalette { ... }
}
```

**Uso en MainActivity:**
```kotlin
@Composable
fun MainScreen() {
    val themeManager = LocalThemeManager.current ?: return
    val themeType by themeManager.themeTypeFlow().collectAsState(ThemeType.GUINDA_IPN)
    val darkModeOverride by themeManager.darkModeFlow().collectAsState(null)
    
    CompositionLocalProvider(LocalThemeManager provides themeManager) {
        ESCOMPartyDynamicTheme(themeType, darkModeOverride) {
            NavigationHost()
        }
    }
}
```

**Cambiar Tema desde SettingsScreen:**
```kotlin
scope.launch { 
    themeManager?.setThemeType(ThemeType.AZUL_ESCOM)
}
```

**Modo Oscuro Automático:**
```kotlin
// null = automático (usa isSystemInDarkTheme())
// true = forzar oscuro
// false = forzar claro

scope.launch { 
    themeManager?.setDarkMode(null)  // Automático
}
```

**Persistencia:**
- Usa `DataStore<Preferences>` (reemplaza SharedPreferences)
- Los cambios se guardan automáticamente
- Se restauran al reiniciar la app

---

## 4. GESTIÓN DE PERMISOS Y CICLO DE VIDA

### PermissionManager.kt

**API Centralizada:**
```kotlin
// Verificar permisos
if (PermissionManager.hasBluetoothPermissions(context)) {
    // Proceder
}

// Solicitar permisos
PermissionManager.requestBluetoothPermissions(activity)
PermissionManager.requestSensorPermissions(activity)
PermissionManager.requestNotificationPermissions(activity)
```

**Manejo de Diferencias Android 12+:**
```kotlin
// Automático según versión
val permissions = PermissionManager.getBluetoothPermissions()
// Android 12+: [BLUETOOTH_CONNECT, BLUETOOTH_SCAN]
// Android 11-: [BLUETOOTH, BLUETOOTH_ADMIN]
```

### NotificationHelper.kt

**Notificación Persistente Cuando Bluetooth Está Activo:**
```kotlin
// En onCreate de MainActivity
NotificationManager.createNotificationChannel(this)

// Cuando se activa Bluetooth
NotificationManager.showBluetoothActiveNotification(context, playerCount = 1)

// Cuando se desactiva
NotificationManager.cancelBluetoothNotification(context)
```

**Ciclo de Vida Correcto:**
```kotlin
override fun onResume() {
    super.onResume()
    sensorManager.startListening()  // Registrar sensores
}

override fun onPause() {
    super.onPause()
    sensorManager.stopListening()   // Desregistrar (ahorrar batería)
}

override fun onDestroy() {
    super.onDestroy()
    sensorManager.cleanup()
    runBlocking { multiplayerManager.disconnect() }
    NotificationManager.cancelBluetoothNotification(this)
}
```

---

## 5. CAMBIOS EN ARCHIVOS EXISTENTES

### `AndroidManifest.xml`
```xml
<!-- Permisos actualizados para Android 12+ -->
<uses-permission android:name="android.permission.BLUETOOTH_CONNECT" />
<uses-permission android:name="android.permission.BLUETOOTH_SCAN" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

### `build.gradle.kts`
```kotlin
dependencies {
    // Nueva dependencia para DataStore
    implementation("androidx.datastore:datastore-preferences:1.0.0")
}
```

### `MultiplayerModule.kt`
```kotlin
// Ahora es dinámico, permite cambiar manager en tiempo de ejecución
fun initializeBluetoothHost(context: Context): BluetoothMultiplayerManager
fun initializeBluetoothClient(context: Context): BluetoothMultiplayerManager
fun resetToLocal()
```

### `CompiladordiceViewModel.kt`
```kotlin
// Ahora soporta sensores
class CompiladordiceViewModel(
    localPlayer: Player,
    multiplayerManager: MultiplayerManager,
    sensorManager: GameSensorManager? = null  // Nuevo parámetro
)
```

### `CompiladordiceScreen.kt`
```kotlin
// Pasar GameSensorManager al ViewModel
val sensorManager = GameSensorManager.getInstance(context)
val viewModel = CompiladordiceViewModel(localPlayer, manager, sensorManager)

// Gestionar ciclo de vida
LaunchedEffect(Unit) { sensorManager.startListening() }
DisposableEffect(Unit) { onDispose { sensorManager.stopListening() } }
```

### `SettingsScreen.kt`
```kotlin
// Nuevos controles para:
// - Cambiar tema (Guinda/Azul)
// - Modo oscuro automático
// - Habilitar/deshabilitar sensores
```

---

## 6. DECISIONES DE DISEÑO

### 1. **Bluetooth Classic vs BLE**
- **Decisión:** Bluetooth Classic (API de Android estándar)
- **Razón:** Mayor alcance, mejor para comunicación sostenida, menos overhead
- **Requisitos:** Usar `BluetoothSocket` y `BluetoothServerSocket` directamente

### 2. **Serialización con kotlinx.serialization**
- **Decisión:** JSON con `kotlinx.serialization` (ya en dependencias)
- **Razón:** Tipo-seguro, eficiente, integración nativa con Kotlin
- **Formato:** Líneas JSON terminadas con `\n`

### 3. **DataStore para Persistencia**
- **Decisión:** DataStore en lugar de SharedPreferences
- **Razón:** Recomendado en Android, seguro (corrutinas), tipado
- **Beneficio:** Reemplazo moderno y futuro-proof

### 4. **Singleton con Lazy Initialization**
- **Decisión:** `GameSensorManager` como singleton con `getInstance()`
- **Razón:** Evita múltiples instancias de SensorManager, ahorro de recursos
- **Seguridad:** Thread-safe con `@Volatile` y `synchronized`

### 5. **Adaptación Automática a Luz Ambiental**
- **Decisión:** Sugerir modo oscuro basado en sensor de luz
- **Razón:** Comodidad de usuario en diferentes ambientes
- **Implementación:** Umbral configurable (50 lux por defecto)

---

## 7. TESTING & VALIDACIÓN

### Verificar Bluetooth
```kotlin
// En MainActivity.onCreate()
val adapter = BluetoothAdapter.getDefaultAdapter()
if (adapter == null) {
    Toast.makeText(this, "Bluetooth no disponible", Toast.LENGTH_SHORT).show()
}

// Habilitar Bluetooth
if (!adapter.isEnabled) {
    startActivityForResult(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), 1)
}

// Descubrir dispositivos (se necesita BLUETOOTH_SCAN)
val receiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val device = intent?.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)
        device?.let { Log.d("BT", "Dispositivo encontrado: ${it.name}") }
    }
}
context.registerReceiver(receiver, IntentFilter(BluetoothDevice.ACTION_FOUND))
adapter.startDiscovery()
```

### Verificar Sensores
```kotlin
// En CompiladordiceScreen
val sensorManager = GameSensorManager.getInstance(context)
Log.d("Sensors", "Shake: ${sensorManager.isShaking.value}")
Log.d("Sensors", "Light: ${sensorManager.lightLevel.value} lux")
Log.d("Sensors", "Gyro X: ${sensorManager.gyroX.value}")
```

### Verificar Temas
```kotlin
// En SettingsScreen
scope.launch {
    themeManager?.setThemeType(ThemeType.GUINDA_IPN)
    themeManager?.setDarkMode(true)
    // Recomposición automática
}
```

---

## 8. PRÓXIMOS PASOS (OPCIONALES)

1. **WiFi Direct** - Implementar `WiFiDirectMultiplayerManager`
2. **Más Minijuegos** - Adaptar nuevos juegos para multiplicador
3. **Persistencia de Estado** - Guardar partidas parciales
4. **Sonido/Vibración** - Efectos de audio, feedback háptico
5. **Estadísticas** - Historial de partidas, rankings

---

## RESUMEN DE ARCHIVOS NUEVOS

```
app/src/main/java/com/escom/party/
├── network/
│   ├── BluetoothMultiplayerManager.kt     ← [NUEVO] Multiplayer Bluetooth
│   └── MultiplayerModule.kt               (ACTUALIZADO)
├── utils/
│   ├── GameSensorManager.kt               ← [NUEVO] Sensores
│   ├── PermissionManager.kt               ← [NUEVO] Permisos
│   └── NotificationHelper.kt              ← [NUEVO] Notificaciones
├── ui/theme/
│   ├── ThemeSystem.kt                     ← [NUEVO] Definición de temas
│   ├── ThemeManager.kt                    ← [NUEVO] Gestor dinámico
│   └── Theme.kt                           (EXISTENTE)
└── minigames/compilador_dice/
    └── CompiladordiceViewModel.kt         (ACTUALIZADO con sensores)
```

**Archivos modificados:**
- `AndroidManifest.xml` - Permisos
- `build.gradle.kts` - DataStore
- `SettingsScreen.kt` - Temas y sensores
- `CompiladordiceScreen.kt` - Integración de sensores
- `MultiplayerModule.kt` - API dinámica

---

**Autor:** GitHub Copilot
**Fecha:** Mayo 2026
**Estado:** Implementación Completa ✅
