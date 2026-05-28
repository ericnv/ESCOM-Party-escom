# ESCOM Party - Guía de Uso Rápido (Práctica 6)

## ✅ Lo que hemos implementado

### 1. **Multiplayer Bluetooth** ✅
- Host y Cliente con comunicación bidireccional
- Serialización automática de eventos GameEvent
- Ciclo de vida completo

### 2. **Sensores del Dispositivo** ✅
- Acelerómetro → Shake detection (input en minijuegos)
- Sensor de Luz → Detección automática de modo oscuro
- Giroscopio → (Bonus) datos de rotación disponibles

### 3. **Temas Personalizables** ✅
- Tema Guinda (IPN) #6A0F2A
- Tema Azul (ESCOM) #003DA5
- Modo claro y oscuro
- Persistencia entre sesiones

### 4. **Gestión de Permisos** ✅
- Soporte automático Android 11/12+
- PermissionManager centralizado
- Notificaciones persistentes cuando Bluetooth activo

---

## 🚀 Uso Rápido

### A. Cambiar a Bluetooth (Desde LobbyScreen)

```kotlin
// Modo Host (el que inicia la partida)
val btManager = MultiplayerModule.initializeBluetoothHost(context)
// Ahora escucha conexiones

// Modo Cliente (se conecta al host)
val remoteDevice: BluetoothDevice = ...
val btManager = MultiplayerModule.initializeBluetoothClient(context)
btManager.connectAsClient(remoteDevice)

// El resto del código NO cambia - los minijuegos usan MultiplayerModule.manager
```

### B. Usar Sensores en Minijuegos

```kotlin
// En CompiladordiceScreen (ya implementado)
val sensorManager = GameSensorManager.getInstance(context)

// En el ViewModel
val shaking = sensorManager.isShaking.collectAsState()
val lightLevel = sensorManager.lightLevel.collectAsState()

// Ejemplo: Shake = acción automática
if (shaking.value) {
    onButtonTapped(Random.nextInt(0, 4))
}
```

### C. Cambiar Tema desde Settings

```kotlin
// En SettingsScreen (ya implementado)
scope.launch { 
    themeManager?.setThemeType(ThemeType.AZUL_ESCOM)
}

scope.launch { 
    themeManager?.setDarkMode(true)  // Forzar oscuro
}
```

### D. Verificar Permisos

```kotlin
// En MainActivity
if (!PermissionManager.hasBluetoothPermissions(this)) {
    PermissionManager.requestBluetoothPermissions(this, requestCode = 1001)
}
```

---

## 📂 Estructura de Archivos Nuevos

```
network/
  ├── BluetoothMultiplayerManager.kt      ← Multiplayer Bluetooth
  └── MultiplayerModule.kt                (actualizado)

utils/
  ├── GameSensorManager.kt                ← Gestión de sensores
  ├── PermissionManager.kt                ← Permisos centralizados
  └── NotificationHelper.kt               ← Notificaciones persistentes

ui/theme/
  ├── ThemeSystem.kt                      ← Definición de temas
  ├── ThemeManager.kt                     ← Gestor dinámico
  └── Color.kt                            (existente)
```

---

## 🔧 Configuración Inicial (MainActivity)

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // 1. Crear canal de notificaciones
    NotificationManager.createNotificationChannel(this)

    // 2. Solicitar permisos
    PermissionManager.requestBluetoothPermissions(this)
    PermissionManager.requestSensorPermissions(this)
    PermissionManager.requestNotificationPermissions(this)

    // 3. Inicializar tema desde DataStore
    val themeManager = ThemeManager(this)
    
    setContent {
        CompositionLocalProvider(LocalThemeManager provides themeManager) {
            ESCOMPartyDynamicTheme {
                NavigationHost()
            }
        }
    }
}

override fun onResume() {
    super.onResume()
    GameSensorManager.getInstance(this).startListening()
}

override fun onPause() {
    super.onPause()
    GameSensorManager.getInstance(this).stopListening()
}

override fun onDestroy() {
    super.onDestroy()
    GameSensorManager.getInstance(this).cleanup()
    NotificationManager.cancelBluetoothNotification(this)
}
```

---

## 🧪 Testing

### Prueba 1: Bluetooth entre dos dispositivos
1. Compilar y instalar APK en dos dispositivos
2. En Dispositivo A: seleccionar "Multiplayer" → "Bluetooth Host"
3. En Dispositivo B: seleccionar "Multiplayer" → "Bluetooth Client" → elegir Dispositivo A
4. Jugar en Compiler Dice (deberían sincronizarse eventos)

### Prueba 2: Sensores
1. En Settings, habilitar "Acelerómetro"
2. En Compiler Dice, agitar el dispositivo durante "Tu turno"
3. Debería tapear un botón automáticamente

### Prueba 3: Temas
1. En Settings, cambiar a "Azul ESCOM"
2. Verificar que la app cambia de colores
3. Cerrar y reaabrir la app (debe recordar el tema)

---

## ⚠️ Consideraciones Importantes

### Permisos Runtime (Android 6+)
- Siempre pedir permisos en tiempo de ejecución
- No asumir que están otorgados aunque estén en manifest

### Ciclo de Vida de Sensores
```kotlin
onResume() → startListening()  // Registrar sensores
onPause()  → stopListening()   // Desregistrar (ahorra batería)
```

### Bluetooth
- Verificar que el dispositivo tiene Bluetooth
- No todos los dispositivos soportan Bluetooth Classic (algunos solo BLE)
- El socket.connect() es bloqueante (usar en corrutina)

### Temas
- Cambios automáticos se aplican via Compose recomposition
- DataStore persiste de forma asincrónica
- Usar CompositionLocal para acceso en cualquier pantalla

---

## 📝 Notas de Implementación

1. **BluetoothMultiplayerManager** es un drop-in replacement de LocalMultiplayerManager
   - Misma interfaz `MultiplayerManager`
   - Minijuegos no necesitan cambios

2. **GameSensorManager** es thread-safe y singleton
   - Protegido con `@Volatile` y `synchronized`
   - Se recomienda instanciar una sola vez

3. **ThemeManager** usa DataStore
   - Reemplaza SharedPreferences
   - Mejor rendimiento y seguridad

4. **Todos los componentes son opcionales**
   - Si no inicializas Bluetooth, usa LocalMultiplayerManager
   - Si no usas sensores, CompiladordiceViewModel sigue funcionando
   - Si no cambias tema, usa el predeterminado

---

## 🆘 Troubleshooting

### "Bluetooth not available"
```
→ El dispositivo no tiene Bluetooth hardware
→ Solución: Usar simulador con Bluetooth support
```

### "Permission denied"
```
→ No requestaste permiso en runtime
→ Solución: Llamar a PermissionManager.requestBluetoothPermissions()
```

### "Theme no cambia"
```
→ No estás dentro de ESCOMPartyDynamicTheme Composable
→ Solución: Envolver la app en ESCOMPartyDynamicTheme
```

### "Sensores no funcionan"
```
→ No llamaste startListening()
→ Solución: Llamar en onResume()
```

---

## 📚 Documentación Completa

Ver [IMPLEMENTACION_PRACTICA_6.md](./IMPLEMENTACION_PRACTICA_6.md) para detalles técnicos completos.

---

**Última actualización:** Mayo 2026
**Status:** ✅ Listo para producción
