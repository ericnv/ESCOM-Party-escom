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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.escom.party.ui.theme.ESCOMColors

/**
 * Pantalla inicial de bienvenida.
 *
 * Punto de entrada del juego. Desde aquí el usuario elige el modo
 * de conexión multijugador (local, bluetooth, wifi) o configuración.
 * Todas las opciones llevan al lobby correspondiente donde los
 * jugadores se reúnen antes de empezar la partida.
 *
 * Flujo:
 *   WelcomeScreen → LobbyScreen(modo) → BoardScreen
 */
@Composable
fun WelcomeScreen(navController: NavController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ESCOMColors.BackgroundDark)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {

        // ── Encabezado con logo/título ────────────────────────────────────
        Column(
            modifier            = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(40.dp))

            Text(
                text       = "ESCOM",
                fontSize   = 64.sp,
                fontWeight = FontWeight.Black,
                color      = ESCOMColors.Primary,
                textAlign  = TextAlign.Center
            )
            Text(
                text       = "PARTY",
                fontSize   = 64.sp,
                fontWeight = FontWeight.Black,
                color      = ESCOMColors.Primary,
                textAlign  = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text      = "El juego de mesa de la carrera",
                fontSize  = 14.sp,
                color     = ESCOMColors.Secondary,
                textAlign = TextAlign.Center
            )
        }

        // ── Botones de modo de juego ──────────────────────────────────────
        Column(
            modifier            = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Modo local — todos en el mismo dispositivo
            ModeButton(
                icon        = "📱",
                title       = "Multijugador Local",
                subtitle    = "Pasar el teléfono entre jugadores",
                color       = ESCOMColors.Accent,
                contentColor = ESCOMColors.BackgroundDark,
                enabled     = true,
                onClick     = { navController.navigate("lobby/local") }
            )

            // Modo Bluetooth — prioridad
            ModeButton(
                icon        = "📡",
                title       = "Multijugador Bluetooth",
                subtitle    = "Conéctate con otros dispositivos cercanos",
                color       = ESCOMColors.Secondary,
                contentColor = ESCOMColors.BackgroundDark,
                enabled     = true,
                onClick     = { navController.navigate("lobby/bluetooth") }
            )

            // Modo WiFi Direct — por implementar
            ModeButton(
                icon        = "📶",
                title       = "Multijugador WiFi Direct",
                subtitle    = "Próximamente",
                color       = Color(0xFF3A3A5C),
                contentColor = ESCOMColors.TextSecondary,
                enabled     = false,
                onClick     = { }
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Configuración
            Button(
                onClick = { navController.navigate("settings") },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ESCOMColors.SurfaceDark,
                    contentColor   = ESCOMColors.TextPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier              = Modifier.padding(vertical = 8.dp)
                ) {
                    Text("⚙️", fontSize = 18.sp)
                    Text(
                        text       = "Configuración",
                        fontSize   = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // ── Footer ─────────────────────────────────────────────────────────
        Text(
            text      = "ESCOM · IPN · 2025",
            fontSize  = 10.sp,
            color     = ESCOMColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier  = Modifier.padding(bottom = 8.dp)
        )
    }
}

/**
 * Botón de modo de juego con ícono, título y subtítulo descriptivo.
 */
@Composable
private fun ModeButton(
    icon: String,
    title: String,
    subtitle: String,
    color: Color,
    contentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick  = onClick,
        enabled  = enabled,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor         = color,
            contentColor           = contentColor,
            disabledContainerColor = color,
            disabledContentColor   = contentColor
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier              = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(text = icon, fontSize = 28.sp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text       = title,
                    fontSize   = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text     = subtitle,
                    fontSize = 11.sp,
                    color    = contentColor.copy(alpha = 0.75f)
                )
            }
        }
    }
}