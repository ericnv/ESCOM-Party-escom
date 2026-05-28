package com.escom.party.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Gestor centralizado de permisos de tiempo de ejecución.
 * Abstrae las diferencias entre Android 12+ y versiones anteriores.
 */
object PermissionManager {

    // Permisos necesarios según la versión de Android
    fun getBluetoothPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12+
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            // Android 11 e inferior
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN
            )
        }
    }

    fun getSensorPermissions(): Array<String> {
        return arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION
        )
    }

    fun getNotificationPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+
            arrayOf(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            emptyArray()
        }
    }

    /**
     * Verifica si tenemos todos los permisos necesarios.
     */
    fun hasBluetoothPermissions(context: Context): Boolean {
        return getBluetoothPermissions().all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasSensorPermissions(context: Context): Boolean {
        return getSensorPermissions().all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasNotificationPermissions(context: Context): Boolean {
        return getNotificationPermissions().all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Solicita permisos de forma asincrónica.
     * Activity debe implementar onRequestPermissionsResult para procesar la respuesta.
     */
    fun requestBluetoothPermissions(activity: ComponentActivity, requestCode: Int = 1001) {
        val permissions = getBluetoothPermissions()
        if (!hasBluetoothPermissions(activity)) {
            ActivityCompat.requestPermissions(activity, permissions, requestCode)
        }
    }

    fun requestSensorPermissions(activity: ComponentActivity, requestCode: Int = 1002) {
        val permissions = getSensorPermissions()
        if (!hasSensorPermissions(activity)) {
            ActivityCompat.requestPermissions(activity, permissions, requestCode)
        }
    }

    fun requestNotificationPermissions(activity: ComponentActivity, requestCode: Int = 1003) {
        val permissions = getNotificationPermissions()
        if (permissions.isNotEmpty() && !hasNotificationPermissions(activity)) {
            ActivityCompat.requestPermissions(activity, permissions, requestCode)
        }
    }
}
