package com.escom.party.minigames.compilador_dice

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.escom.party.minigames.compilador_dice.CompiladordicePhase.IDLE
import com.escom.party.minigames.compilador_dice.CompiladordicePhase.LOSE
import com.escom.party.minigames.compilador_dice.CompiladordicePhase.PLAYER_TURN
import com.escom.party.minigames.compilador_dice.CompiladordicePhase.SHOWING
import com.escom.party.minigames.compilador_dice.CompiladordicePhase.WIN
import com.escom.party.network.MultiplayerModule
import com.escom.party.ui.theme.ESCOMColors

/**
 * Pantalla del minijuego "El Compilador Dice" (Simon Says con temática de compilador).
 * 
 * MECÁNICA:
 * - 4 botones en grid 2x2 (Rojo, Verde, Azul, Amarillo)
 * - Máquina genera secuencia aleatoria que crece cada ronda
 * - Fase máquina: botones destellen en orden (el jugador no puede tocar)
 * - Fase jugador: el jugador debe repetir la secuencia
 * - Fallo = LOSE, Completa = siguiente ronda
 * - 10 rondas para ganar
 * 
 * INTEGRACIÓN MULTIJUGADOR:
 * - Al tocar botón: se envía MinigameAction a la red
 * - La función de validación es independiente de si vino de red o pantalla
 * - Otros jugadores pueden ver acciones (próxima versión con UI remota)
 */
@Composable
fun CompiladordiceScreen(navController: NavController) {
    // Obtener instancias inyectadas sin Hilt
    val manager = MultiplayerModule.manager
    val localPlayer = MultiplayerModule.getLocalPlayer()

    // Crear ViewModel
    val viewModel = remember {
        CompiladordiceViewModel(localPlayer, manager)
    }

    // Observar estados
    val phase = viewModel.phase.collectAsState()
    val highlightedButton = viewModel.highlightedButton.collectAsState()
    val round = viewModel.round.collectAsState()
    val scores = viewModel.scores.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ESCOMColors.BackgroundDark)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Encabezado con estado
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "El Compilador Dice",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = ESCOMColors.Primary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = phaseToString(phase.value),
                fontSize = 16.sp,
                color = ESCOMColors.Secondary
            )

            if (round.value > 0) {
                Text(
                    text = "Ronda ${round.value} / 10",
                    fontSize = 14.sp,
                    color = ESCOMColors.Accent,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // Área de botones (grid 2x2)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Fila superior: Rojo y Verde
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                GameButton(
                    index = 0,
                    baseColor = ESCOMColors.ButtonRed,
                    isHighlighted = highlightedButton.value == 0,
                    isEnabled = phase.value == PLAYER_TURN,
                    onTap = { viewModel.onButtonTapped(0) },
                    modifier = Modifier.weight(1f)
                )

                GameButton(
                    index = 1,
                    baseColor = ESCOMColors.ButtonGreen,
                    isHighlighted = highlightedButton.value == 1,
                    isEnabled = phase.value == PLAYER_TURN,
                    onTap = { viewModel.onButtonTapped(1) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Fila inferior: Azul y Amarillo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                GameButton(
                    index = 2,
                    baseColor = ESCOMColors.ButtonBlue,
                    isHighlighted = highlightedButton.value == 2,
                    isEnabled = phase.value == PLAYER_TURN,
                    onTap = { viewModel.onButtonTapped(2) },
                    modifier = Modifier.weight(1f)
                )

                GameButton(
                    index = 3,
                    baseColor = ESCOMColors.ButtonYellow,
                    isHighlighted = highlightedButton.value == 3,
                    isEnabled = phase.value == PLAYER_TURN,
                    onTap = { viewModel.onButtonTapped(3) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Pie de pantalla: botón de acción y puntuación
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (phase.value == IDLE) {
                Button(
                    onClick = { viewModel.startGame() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ESCOMColors.Accent,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "INICIAR JUEGO",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }

            // Mostrar resultados
            if (phase.value == WIN) {
                ResultOverlay(
                    title = "¡GANASTE!",
                    subtitle = "Completaste todas las rondas",
                    onRestart = { viewModel.reset() },
                    onMenu = { navController.popBackStack() }
                )
            }

            if (phase.value == LOSE) {
                ResultOverlay(
                    title = "Perdiste",
                    subtitle = "Secuencia incorrecta en ronda ${round.value}",
                    onRestart = { viewModel.reset() },
                    onMenu = { navController.popBackStack() }
                )
            }

            // Puntuación
            if (scores.value.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Puntuación: ${scores.value[localPlayer.id] ?: 0}",
                    fontSize = 14.sp,
                    color = ESCOMColors.TextSecondary
                )
            }
        }
    }
}

/**
 * Composable para un botón del juego con animación de brillo.
 */
@Composable
private fun GameButton(
    index: Int,
    baseColor: Color,
    isHighlighted: Boolean,
    isEnabled: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Animar el cambio de color usando animateColorAsState
    val animatedColor = animateColorAsState(
        targetValue = if (isHighlighted) baseColor.copy(alpha = 1f) else baseColor.copy(alpha = 0.6f),
        label = "buttonColorAnimation"
    )

    Column(
        modifier = modifier
            .size(100.dp)
            .background(animatedColor.value, RoundedCornerShape(16.dp))
            .clickable(enabled = isEnabled && !isHighlighted) { onTap() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = when (index) {
                0 -> "🔴"
                1 -> "🟢"
                2 -> "🔵"
                else -> "🟡"
            },
            fontSize = 40.sp
        )
    }
}

/**
 * Overlay que muestra el resultado final (ganar o perder).
 */
@Composable
private fun ResultOverlay(
    title: String,
    subtitle: String,
    onRestart: () -> Unit,
    onMenu: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ESCOMColors.SurfaceDark, RoundedCornerShape(16.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = ESCOMColors.Primary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = subtitle,
            fontSize = 14.sp,
            color = ESCOMColors.TextSecondary
        )

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onRestart,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ESCOMColors.Secondary,
                    contentColor = ESCOMColors.BackgroundDark
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Reintentar", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp))
            }

            Button(
                onClick = onMenu,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ESCOMColors.Primary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Menú", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp))
            }
        }
    }
}

/**
 * Función auxiliar para convertir el estado a string legible.
 */
private fun phaseToString(phase: CompiladordicePhase): String = when (phase) {
    IDLE -> "Toca INICIAR JUEGO"
    SHOWING -> "Observa la secuencia..."
    PLAYER_TURN -> "Tu turno"
    WIN -> "¡Ganaste!"
    LOSE -> "Fallaste"
}
