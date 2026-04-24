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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.escom.party.ui.theme.ESCOMColors

@Composable
fun SettingsScreen(navController: NavController) {
    var soundEnabled     by remember { mutableStateOf(true) }
    var vibrationEnabled by remember { mutableStateOf(true) }
    var musicEnabled     by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ESCOMColors.BackgroundDark)
            .padding(24.dp)
    ) {
        Text(
            text       = "Configuración",
            fontSize   = 32.sp,
            fontWeight = FontWeight.Bold,
            color      = ESCOMColors.Primary,
            modifier   = Modifier.padding(bottom = 24.dp)
        )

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