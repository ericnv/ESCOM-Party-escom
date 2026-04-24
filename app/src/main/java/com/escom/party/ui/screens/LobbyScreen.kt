package com.escom.party.ui.screens

import com.escom.party.game.GameSession
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.escom.party.model.Player
import com.escom.party.network.LocalMultiplayerManager
import com.escom.party.network.MultiplayerModule
import com.escom.party.ui.theme.ESCOMColors
import java.util.UUID

/**
 * Modo de conexión multijugador.
 * Se recibe desde la ruta de navegación.
 */
enum class LobbyMode(val displayName: String, val description: String) {
    LOCAL    ("Local",     "Todos en este dispositivo"),
    BLUETOOTH("Bluetooth", "Conectándose a dispositivos cercanos"),
    WIFI     ("WiFi Direct", "Conectándose por WiFi")
}

/**
 * Sala de espera donde los jugadores se reúnen antes de empezar.
 *
 * Funcionamiento según el modo:
 * - LOCAL: el host agrega jugadores manualmente con botón "+"
 * - BLUETOOTH: lista dispositivos Bluetooth descubiertos (por implementar)
 * - WIFI: similar a Bluetooth con WiFi Direct (por implementar)
 *
 * Requisito mínimo: 2 jugadores para empezar.
 */
@Composable
fun LobbyScreen(navController: NavController, mode: LobbyMode) {
    val manager          = MultiplayerModule.manager
    val connectedPlayers by manager.connectedPlayers.collectAsState()
    val canStart         = connectedPlayers.size >= 2

    // Para modo local: agrega un jugador automático al entrar
    LaunchedEffect(Unit) {
        if (mode == LobbyMode.LOCAL) {
            val localMgr = manager as? LocalMultiplayerManager
            // Si solo está el host, agrega un segundo jugador de ejemplo
            if (connectedPlayers.size < 2) {
                localMgr?.addLocalPlayer(
                    Player(
                        id   = UUID.randomUUID().toString(),
                        name = "Jugador 2"
                    )
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ESCOMColors.BackgroundDark)
            .padding(24.dp)
    ) {
        // ── Título y modo ──────────────────────────────────────────────────
        Text(
            text       = "Sala de Espera",
            fontSize   = 28.sp,
            fontWeight = FontWeight.Bold,
            color      = ESCOMColors.Secondary
        )
        Row(
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier              = Modifier.padding(top = 4.dp)
        ) {
            Text(
                text     = modeIcon(mode),
                fontSize = 14.sp
            )
            Text(
                text     = "Modo: ${mode.displayName}",
                fontSize = 13.sp,
                color    = ESCOMColors.Accent
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text     = mode.description,
            fontSize = 11.sp,
            color    = ESCOMColors.TextSecondary
        )

        Spacer(modifier = Modifier.height(24.dp))

        // ── Contador de jugadores ──────────────────────────────────────────
        Text(
            text       = "Jugadores Conectados (${connectedPlayers.size})",
            fontSize   = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color      = ESCOMColors.Primary,
            modifier   = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        )

        // ── Lista de jugadores ─────────────────────────────────────────────
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(ESCOMColors.SurfaceDark, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (connectedPlayers.isEmpty()) {
                item {
                    Text(
                        text     = if (mode == LobbyMode.BLUETOOTH)
                            "Buscando dispositivos..."
                        else
                            "Esperando jugadores...",
                        fontSize = 13.sp,
                        color    = ESCOMColors.TextSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    )
                }
            } else {
                items(connectedPlayers) { player ->
                    PlayerItemRow(player = player)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── Botones inferiores ─────────────────────────────────────────────
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Volver
            Button(
                onClick = { navController.popBackStack() },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ESCOMColors.SurfaceDark,
                    contentColor   = ESCOMColors.TextPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Volver",
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            // Empezar partida
            Button(
                onClick = {
                    GameSession.isLocalMode = (mode == LobbyMode.LOCAL)
                    navController.navigate("tablero")
                },
                enabled = canStart,
                modifier = Modifier.weight(2f),
                colors = ButtonDefaults.buttonColors(
                    containerColor         = ESCOMColors.Primary,
                    contentColor           = Color.White,
                    disabledContainerColor = Color(0xFF333355),
                    disabledContentColor   = ESCOMColors.TextSecondary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text       = if (canStart) "Empezar partida" else "Mínimo 2 jugadores",
                    fontSize   = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier   = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun PlayerItemRow(player: Player) {
    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .background(ESCOMColors.BackgroundDark, RoundedCornerShape(8.dp))
            .padding(12.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Avatar circular con inicial
        androidx.compose.foundation.layout.Box(
            contentAlignment = Alignment.Center,
            modifier         = Modifier
                .height(36.dp)
                .background(ESCOMColors.Primary, CircleShape)
                .padding(horizontal = 12.dp)
        ) {
            Text(
                text       = player.name.first().uppercase(),
                fontSize   = 14.sp,
                fontWeight = FontWeight.Bold,
                color      = Color.White
            )
        }

        // Nombre y etiqueta
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text       = player.name,
                fontSize   = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color      = ESCOMColors.TextPrimary
            )
            Text(
                text     = if (player.isHost) "👑 Host" else "Conectado",
                fontSize = 11.sp,
                color    = ESCOMColors.TextSecondary
            )
        }
    }
}

private fun modeIcon(mode: LobbyMode): String = when (mode) {
    LobbyMode.LOCAL     -> "📱"
    LobbyMode.BLUETOOTH -> "📡"
    LobbyMode.WIFI      -> "📶"
}