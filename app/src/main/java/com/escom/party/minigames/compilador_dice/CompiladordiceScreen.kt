package com.escom.party.minigames.compilador_dice

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.escom.party.game.GameSession
import com.escom.party.minigames.compilador_dice.CompiladordicePhase.*
import com.escom.party.network.MultiplayerModule
import com.escom.party.ui.theme.ESCOMColors
import com.escom.party.utils.GameSensorManager

@Composable
fun CompiladordiceScreen(navController: NavController) {
    val manager     = MultiplayerModule.manager
    val localPlayer = MultiplayerModule.getLocalPlayer()
    val context     = LocalContext.current
    val sensorManager = remember { GameSensorManager.getInstance(context) }

    val viewModel = remember {
        CompiladordiceViewModel(localPlayer, manager, sensorManager)
    }

    val phase            = viewModel.phase.collectAsState()
    val highlightedButton = viewModel.highlightedButton.collectAsState()
    val round            = viewModel.round.collectAsState()
    val scores           = viewModel.scores.collectAsState()
    val outcome          = viewModel.outcome.collectAsState()

    // Iniciar escucha de sensores
    LaunchedEffect(Unit) {
        sensorManager.startListening()
    }

    DisposableEffect(Unit) {
        onDispose { 
            viewModel.onCleared()
            sensorManager.stopListening()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ESCOMColors.BackgroundDark)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // ── Encabezado ────────────────────────────────────────────────────────
        Column(
            modifier            = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text       = "El Compilador Dice",
                fontSize   = 28.sp,
                fontWeight = FontWeight.Bold,
                color      = ESCOMColors.Primary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text     = phaseToString(phase.value),
                fontSize = 16.sp,
                color    = ESCOMColors.Secondary
            )
            if (round.value > 0) {
                Text(
                    text     = "Ronda ${round.value} / 10",
                    fontSize = 14.sp,
                    color    = ESCOMColors.Accent,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // ── Grid de botones ───────────────────────────────────────────────────
        Column(
            modifier            = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier              = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                GameButton(0, ESCOMColors.ButtonRed,    highlightedButton.value == 0, phase.value == PLAYER_TURN, { viewModel.onButtonTapped(0) }, Modifier.weight(1f))
                GameButton(1, ESCOMColors.ButtonGreen,  highlightedButton.value == 1, phase.value == PLAYER_TURN, { viewModel.onButtonTapped(1) }, Modifier.weight(1f))
            }
            Row(
                modifier              = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                GameButton(2, ESCOMColors.ButtonBlue,   highlightedButton.value == 2, phase.value == PLAYER_TURN, { viewModel.onButtonTapped(2) }, Modifier.weight(1f))
                GameButton(3, ESCOMColors.ButtonYellow, highlightedButton.value == 3, phase.value == PLAYER_TURN, { viewModel.onButtonTapped(3) }, Modifier.weight(1f))
            }
        }

        // ── Pie de pantalla ───────────────────────────────────────────────────
        Column(
            modifier            = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (phase.value == IDLE) {
                Button(
                    onClick  = { viewModel.startGame() },
                    modifier = Modifier.fillMaxWidth(),
                    colors   = ButtonDefaults.buttonColors(
                        containerColor = ESCOMColors.Accent,
                        contentColor   = Color.Black
                    ),
                    shape    = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text     = "INICIAR JUEGO",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }

            if (phase.value == WIN || phase.value == LOSE) {
                ResultOverlay(
                    title    = if (phase.value == WIN) "¡COMPILACIÓN EXITOSA! 🎉" else "💀 ERROR DE COMPILACIÓN",
                    subtitle = if (phase.value == WIN)
                        "Completaste las 10 rondas"
                    else
                        "Secuencia incorrecta en ronda ${round.value}",
                    onRestart = { viewModel.reset() },
                    // Al volver: notifica al tablero (si venimos de él) y regresa
                    onReturn  = {
                        val currentOutcome = outcome.value
                        if (currentOutcome != null) {
                            GameSession.onMinigameFinished?.invoke(currentOutcome)
                            GameSession.onMinigameFinished = null
                        }
                        navController.popBackStack()
                    }
                )
            }

            if (scores.value.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text     = "Puntuación: ${scores.value[localPlayer.id] ?: 0}",
                    fontSize = 14.sp,
                    color    = ESCOMColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun GameButton(
    index: Int,
    baseColor: Color,
    isHighlighted: Boolean,
    isEnabled: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedColor = animateColorAsState(
        targetValue = if (isHighlighted) baseColor.copy(alpha = 1f)
        else               baseColor.copy(alpha = 0.6f),
        label       = "btnColor"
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
            text     = when (index) { 0 -> "🔴"; 1 -> "🟢"; 2 -> "🔵"; else -> "🟡" },
            fontSize = 40.sp
        )
    }
}

@Composable
private fun ResultOverlay(
    title: String,
    subtitle: String,
    onRestart: () -> Unit,
    onReturn: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ESCOMColors.SurfaceDark, RoundedCornerShape(16.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = title,    fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ESCOMColors.Primary)
        Spacer(Modifier.height(8.dp))
        Text(text = subtitle, fontSize = 14.sp, color = ESCOMColors.TextSecondary)
        Spacer(Modifier.height(24.dp))
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick  = onRestart,
                modifier = Modifier.weight(1f),
                colors   = ButtonDefaults.buttonColors(
                    containerColor = ESCOMColors.Secondary,
                    contentColor   = ESCOMColors.BackgroundDark
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text     = "Reintentar",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            Button(
                onClick  = onReturn,
                modifier = Modifier.weight(1f),
                colors   = ButtonDefaults.buttonColors(
                    containerColor = ESCOMColors.Primary,
                    contentColor   = Color.White
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text     = "Volver",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}

private fun phaseToString(phase: CompiladordicePhase): String = when (phase) {
    IDLE        -> "Toca INICIAR JUEGO"
    SHOWING     -> "Observa la secuencia..."
    PLAYER_TURN -> "Tu turno"
    WIN         -> "¡Ganaste!"
    LOSE        -> "Fallaste"
}