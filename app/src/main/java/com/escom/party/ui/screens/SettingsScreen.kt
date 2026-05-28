package com.escom.party.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.escom.party.ui.theme.ESCOMColors
import com.escom.party.ui.theme.LocalThemeManager
import com.escom.party.ui.theme.ThemeType
import com.escom.party.utils.GameSensorManager
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(navController: NavController) {
    var soundEnabled     by remember { mutableStateOf(true) }
    var vibrationEnabled by remember { mutableStateOf(true) }
    var musicEnabled     by remember { mutableStateOf(true) }

    val context = LocalContext.current
    val themeManager = LocalThemeManager.current
    val scope = rememberCoroutineScope()
    val sensorManager = remember { GameSensorManager.getInstance(context) }

    var selectedTheme by remember { mutableStateOf(ThemeType.GUINDA_IPN) }
    var darkModeAuto by remember { mutableStateOf(true) }
    var accelEnabled by remember { mutableStateOf(true) }
    var lightSensorEnabled by remember { mutableStateOf(true) }
    var gyroEnabled by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ESCOMColors.BackgroundDark)
            .padding(24.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text       = "Configuración",
            fontSize   = 32.sp,
            fontWeight = FontWeight.Bold,
            color      = ESCOMColors.Primary,
            modifier   = Modifier.padding(bottom = 24.dp)
        )

        // ────────────────────────────────────────────────────────────
        // TEMAS
        // ────────────────────────────────────────────────────────────
        SectionTitle(text = "Tema")

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ESCOMColors.SurfaceDark, RoundedCornerShape(10.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Text("Tema", fontSize = 15.sp, color = ESCOMColors.TextPrimary)
            Column(horizontalAlignment = Alignment.End) {
                Button(
                    onClick = {
                        selectedTheme = ThemeType.GUINDA_IPN
                        scope.launch { themeManager?.setThemeType(ThemeType.GUINDA_IPN) }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedTheme == ThemeType.GUINDA_IPN) ESCOMColors.Primary else Color(0xFF333333)
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text("Guinda IPN", fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = {
                        selectedTheme = ThemeType.AZUL_ESCOM
                        scope.launch { themeManager?.setThemeType(ThemeType.AZUL_ESCOM) }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedTheme == ThemeType.AZUL_ESCOM) ESCOMColors.Primary else Color(0xFF333333)
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text("Azul ESCOM", fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        SettingSwitch(
            label    = "Modo oscuro automático",
            checked  = darkModeAuto,
            onChange = { 
                darkModeAuto = it
                scope.launch { themeManager?.setDarkMode(if (it) null else false) }
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        // ────────────────────────────────────────────────────────────
        // SENSORES
        // ────────────────────────────────────────────────────────────
        SectionTitle(text = "Sensores")

        SettingSwitch(
            label    = "Acelerómetro (Shake)",
            checked  = accelEnabled,
            onChange = { 
                accelEnabled = it
                sensorManager.setAccelEnabled(it)
            }
        )

        SettingSwitch(
            label    = "Sensor de luz",
            checked  = lightSensorEnabled,
            onChange = { 
                lightSensorEnabled = it
                sensorManager.setLightEnabled(it)
            }
        )

        SettingSwitch(
            label    = "Giroscopio",
            checked  = gyroEnabled,
            onChange = { 
                gyroEnabled = it
                sensorManager.setGyroEnabled(it)
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        // ────────────────────────────────────────────────────────────
        // AUDIO
        // ────────────────────────────────────────────────────────────
        SectionTitle(text = "Audio")

        SettingSwitch(
            label    = "Efectos de sonido",
            checked  = soundEnabled,
            onChange = { soundEnabled = it }
        )
        SettingSwitch(
            label    = "Música de fondo",
            checked  = musicEnabled,
            onChange = { musicEnabled = it }
        )

        Spacer(modifier = Modifier.height(24.dp))

        SectionTitle(text = "Experiencia")

        SettingSwitch(
            label    = "Vibración",
            checked  = vibrationEnabled,
            onChange = { vibrationEnabled = it }
        )

        Spacer(modifier = Modifier.height(24.dp))

        SectionTitle(text = "Información")

        InfoRow(label = "Versión",    value = "1.0.0")
        InfoRow(label = "Escuela",    value = "ESCOM – IPN")
        InfoRow(label = "Minijuegos", value = "1 de 3")

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick  = { navController.popBackStack() },
            modifier = Modifier.fillMaxWidth(),
            colors   = ButtonDefaults.buttonColors(
                containerColor = ESCOMColors.Primary,
                contentColor   = Color.White
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text       = "Volver",
                fontSize   = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier   = Modifier.padding(vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text       = text.uppercase(),
        fontSize   = 12.sp,
        fontWeight = FontWeight.Bold,
        color      = ESCOMColors.Secondary,
        modifier   = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun SettingSwitch(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ESCOMColors.SurfaceDark, RoundedCornerShape(10.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Text(
            text     = label,
            fontSize = 15.sp,
            color    = ESCOMColors.TextPrimary
        )
        Switch(
            checked         = checked,
            onCheckedChange = onChange,
            colors          = SwitchDefaults.colors(
                checkedThumbColor   = ESCOMColors.Accent,
                checkedTrackColor   = ESCOMColors.Secondary,
                uncheckedThumbColor = ESCOMColors.TextSecondary,
                uncheckedTrackColor = ESCOMColors.SurfaceDark
            )
        )
    }
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 14.sp, color = ESCOMColors.TextSecondary)
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ESCOMColors.TextPrimary)
    }
}