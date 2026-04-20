package com.escom.party.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.escom.party.network.MultiplayerModule
import com.escom.party.ui.theme.ESCOMColors
import androidx.compose.ui.graphics.Color

/**
 * Pantalla de sala de espera multijugador.
 * 
 * Muestra:
 * - Título "Sala de espera"
 * - Lista de jugadores conectados
 * - Estado de la conexión
 * - Botón para volver al menú
 */
@Composable
fun LobbyScreen(navController: NavController) {
    val manager = MultiplayerModule.manager
    val connectedPlayers = manager.connectedPlayers.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ESCOMColors.BackgroundDark)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Título
        Text(
            text = "Sala de Espera",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = ESCOMColors.Secondary,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        // Subtítulo
        Text(
            text = "Próximamente — Conexión Bluetooth/WiFi",
            fontSize = 14.sp,
            color = ESCOMColors.TextSecondary,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        // Sección de jugadores
        Text(
            text = "Jugadores Conectados (${connectedPlayers.value.size})",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = ESCOMColors.Primary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        )

        // Lista de jugadores
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(ESCOMColors.SurfaceDark, RoundedCornerShape(12.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(connectedPlayers.value) { player ->
                PlayerItemRow(player = player)
            }

            // Si no hay jugadores
            if (connectedPlayers.value.isEmpty()) {
                item {
                    Text(
                        text = "No hay jugadores conectados",
                        fontSize = 14.sp,
                        color = ESCOMColors.TextSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    )
                }
            }
        }

        // Botón de volver
        Button(
            onClick = { navController.popBackStack() },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ESCOMColors.Primary,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "Volver al Menú",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
    }
}

/**
 * Composable que representa una fila de jugador en la lista.
 */
@Composable
private fun PlayerItemRow(player: com.escom.party.model.Player) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ESCOMColors.BackgroundDark, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Text(
            text = player.name,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = ESCOMColors.TextPrimary
        )
        Text(
            text = "Score: ${player.score} ${if (player.isHost) "👑 Host" else ""}",
            fontSize = 12.sp,
            color = ESCOMColors.TextSecondary
        )
    }
}
