package com.escom.party.minigames.fast_fourier_run

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.escom.party.game.GameSession
import com.escom.party.model.Player
import com.escom.party.network.MultiplayerModule
import com.escom.party.ui.theme.ESCOMColors
import kotlin.math.sin

// ── Colores del juego ─────────────────────────────────────────────────────────
private val ColorGround     = Color(0xFF1E1E3A)
private val ColorPlayer     = Color(0xFF00D4AA)
private val ColorPlayerDead = Color(0xFFE63946)
private val ColorObsSine    = Color(0xFFE63946)
private val ColorObsSquare  = Color(0xFF9B59B6)
private val ColorObsSaw     = Color(0xFF00D4AA)

// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun FastFourierRunScreen(navController: NavController) {
    val manager     = MultiplayerModule.manager
    val localPlayer = MultiplayerModule.getLocalPlayer()
    val allPlayers  = remember {
        manager.connectedPlayers.value.ifEmpty { listOf(localPlayer) }
    }
    val isLocal = remember { GameSession.isLocalMode }

    val viewModel = remember {
        FastFourierRunViewModel(
            localPlayer        = localPlayer,
            allPlayers         = allPlayers,
            multiplayerManager = manager,
            isLocalMultiplayer = isLocal
        )
    }

    DisposableEffect(Unit) { onDispose { viewModel.clear() } }

    val state by viewModel.state.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D1A))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // ── HUD superior ───────────────────────────────────────────────
            GameHUD(state = state)

            // ── Área de juego (tap para saltar) ────────────────────────────
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures { viewModel.onJump() }
                    }
            ) {
                GameCanvas(state = state)
            }

            // ── Instrucción inferior ────────────────────────────────────────
            if (state.phase == FFRunPhase.PLAYING) {
                Text(
                    text      = "TAP para saltar  •  ${state.currentWaveType.displayName}",
                    fontSize  = 11.sp,
                    color     = ESCOMColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier  = Modifier
                        .fillMaxWidth()
                        .background(ESCOMColors.SurfaceDark)
                        .padding(vertical = 6.dp)
                )
            }
        }

        // ── Overlays ──────────────────────────────────────────────────────────
        when (state.phase) {
            FFRunPhase.WAITING_START ->
                WaitingOverlay(
                    state      = state,
                    allPlayers = allPlayers,
                    isLocal    = isLocal,
                    onReady    = { viewModel.onReadyPressed() },
                    onBack     = { navController.popBackStack() }
                )
            FFRunPhase.COUNTDOWN ->
                CountdownOverlay(value = state.countdownValue)
            FFRunPhase.PLAYER_FINISHED ->
                PlayerFinishedOverlay(
                    state      = state,
                    allPlayers = allPlayers,
                    localPlayer = localPlayer,
                    isLocal    = isLocal,
                    onNext     = { viewModel.onNextPlayerReady() }
                )
            FFRunPhase.ALL_FINISHED ->
                AllFinishedOverlay(
                    state      = state,
                    allPlayers = allPlayers,
                    onBack     = { navController.popBackStack() }
                )
            else -> {}
        }
    }
}

// ── HUD ───────────────────────────────────────────────────────────────────────

@Composable
private fun GameHUD(state: FFRunState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ESCOMColors.SurfaceDark)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Column {
            Text("Señales esquivadas", fontSize = 10.sp, color = ESCOMColors.TextSecondary)
            Text(
                text       = "${state.score}",
                fontSize   = 22.sp,
                fontWeight = FontWeight.Bold,
                color      = ESCOMColors.Accent
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Tipo de onda", fontSize = 10.sp, color = ESCOMColors.TextSecondary)
            Text(
                text     = state.currentWaveType.displayName,
                fontSize = 12.sp,
                color    = obstacleColor(state.currentWaveType)
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("Tiempo", fontSize = 10.sp, color = ESCOMColors.TextSecondary)
            Text(
                text       = "${state.timeLeft}s",
                fontSize   = 22.sp,
                fontWeight = FontWeight.Bold,
                color      = if (state.timeLeft <= 10) ESCOMColors.Primary else Color.White
            )
        }
    }
}

// ── Canvas del juego ──────────────────────────────────────────────────────────

@Composable
private fun GameCanvas(state: FFRunState) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w         = size.width
        val h         = size.height
        val groundPad = h * 0.18f
        val playH     = h - groundPad
        val jumpScale = playH * 0.8f

        // Fondo con onda decorativa
        drawWaveBackground(w, h, groundPad, state.currentWaveType)

        // Suelo
        drawRect(
            color   = ColorGround,
            topLeft = Offset(0f, h - groundPad),
            size    = Size(w, groundPad)
        )
        drawLine(
            color       = ESCOMColors.Secondary,
            start       = Offset(0f, h - groundPad),
            end         = Offset(w, h - groundPad),
            strokeWidth = 2.dp.toPx(),
            cap         = StrokeCap.Round
        )

        // Obstáculos
        state.obstacles.forEach { obs ->
            val obsColor = obstacleColor(obs.waveType)
            val cx       = w * obs.x
            val obsW     = w * 0.065f
            val obsH     = obs.height * jumpScale
            val top      = h - groundPad - obsH

            drawRect(
                color   = obsColor.copy(alpha = 0.8f),
                topLeft = Offset(cx - obsW / 2, top),
                size    = Size(obsW, obsH)
            )
            // Borde superior brillante
            drawLine(
                color       = obsColor,
                start       = Offset(cx - obsW / 2, top),
                end         = Offset(cx + obsW / 2, top),
                strokeWidth = 3.dp.toPx()
            )
        }

        // Jugador
        val playerX  = w * 0.2f
        val radius   = w * 0.044f
        val playerCY = h - groundPad - (state.playerY * jumpScale) - radius
        val pColor   = if (state.isDead) ColorPlayerDead else ColorPlayer

        // Sombra
        drawCircle(
            color  = pColor.copy(alpha = 0.2f),
            radius = radius * 1.5f,
            center = Offset(playerX, playerCY)
        )
        // Círculo del jugador
        drawCircle(color = pColor, radius = radius, center = Offset(playerX, playerCY))
        // Borde
        drawCircle(
            color  = Color.White,
            radius = radius,
            center = Offset(playerX, playerCY),
            style  = Stroke(width = 2.dp.toPx())
        )
    }
}

private fun DrawScope.drawWaveBackground(
    w: Float,
    h: Float,
    groundPad: Float,
    waveType: WaveType
) {
    val bgColor = when (waveType) {
        WaveType.SINE     -> Color(0xFF110808)
        WaveType.SQUARE   -> Color(0xFF0C0814)
        WaveType.SAWTOOTH -> Color(0xFF081212)
    }
    drawRect(color = bgColor, topLeft = Offset(0f, 0f), size = Size(w, h - groundPad))

    // Línea de onda decorativa
    val midY      = (h - groundPad) * 0.45f
    val amplitude = (h - groundPad) * 0.12f
    val lineColor = when (waveType) {
        WaveType.SINE     -> Color(0xFF2A0A0A)
        WaveType.SQUARE   -> Color(0xFF1A0828)
        WaveType.SAWTOOTH -> Color(0xFF082828)
    }

    val steps = 100
    for (i in 0 until steps) {
        val x1 = w * i / steps
        val x2 = w * (i + 1) / steps
        val t1 = x1 / w * 4f
        val t2 = x2 / w * 4f

        fun waveY(t: Float) = midY - amplitude * when (waveType) {
            WaveType.SINE     -> sin(t * Math.PI).toFloat()
            WaveType.SQUARE   -> if (sin(t * Math.PI) > 0) 1f else -1f
            WaveType.SAWTOOTH -> (t % 1f) * 2f - 1f
        }

        drawLine(
            color       = lineColor,
            start       = Offset(x1, waveY(t1)),
            end         = Offset(x2, waveY(t2)),
            strokeWidth = 2.dp.toPx()
        )
    }
}

// ── Overlays ──────────────────────────────────────────────────────────────────

@Composable
private fun WaitingOverlay(
    state: FFRunState,
    allPlayers: List<Player>,
    isLocal: Boolean,
    onReady: () -> Unit,
    onBack: () -> Unit
) {
    val currentPlayer = if (isLocal)
        allPlayers.getOrNull(state.currentLocalPlayerIndex) else null

    FullOverlay {
        Text("🎵", fontSize = 52.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            text       = "Fast Fourier Run",
            fontSize   = 26.sp,
            fontWeight = FontWeight.Black,
            color      = ESCOMColors.Secondary,
            textAlign  = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text      = "Salta los obstáculos.\nSobrevive 30 segundos.",
            fontSize  = 13.sp,
            color     = ESCOMColors.TextSecondary,
            textAlign = TextAlign.Center
        )
        if (currentPlayer != null) {
            Spacer(Modifier.height(16.dp))
            Text(
                text       = "Turno de: ${currentPlayer.name}",
                fontSize   = 16.sp,
                fontWeight = FontWeight.Bold,
                color      = ESCOMColors.Accent,
                textAlign  = TextAlign.Center
            )
        }
        Spacer(Modifier.height(24.dp))
        OverlayBtn(
            text    = "¡Estoy listo!",
            color   = ESCOMColors.Secondary,
            onClick = onReady
        )
        Spacer(Modifier.height(10.dp))
        OverlayBtn(text = "Volver", color = ESCOMColors.SurfaceDark, onClick = onBack)
    }
}

@Composable
private fun CountdownOverlay(value: Int) {
    Box(
        contentAlignment = Alignment.Center,
        modifier         = Modifier
            .fillMaxSize()
            .background(Color(0xBB000000))
    ) {
        Text(
            text       = if (value > 0) "$value" else "¡YA!",
            fontSize   = 96.sp,
            fontWeight = FontWeight.Black,
            color      = ESCOMColors.Accent
        )
    }
}

@Composable
private fun PlayerFinishedOverlay(
    state: FFRunState,
    allPlayers: List<Player>,
    localPlayer: Player,
    isLocal: Boolean,
    onNext: () -> Unit
) {
    // En local: el jugador que acaba de terminar es el que estaba ANTES del índice actual
    val justFinished = if (isLocal)
        allPlayers.getOrNull(state.currentLocalPlayerIndex - 1)
    else
        localPlayer

    val score = justFinished?.let { state.playerScores[it.id] } ?: state.score

    val nextPlayer = if (isLocal)
        allPlayers.getOrNull(state.currentLocalPlayerIndex) else null

    FullOverlay {
        Text(if (state.isDead) "💀" else "⏱️", fontSize = 48.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            text       = if (state.isDead) "¡Error de señal!" else "¡Tiempo agotado!",
            fontSize   = 22.sp,
            fontWeight = FontWeight.Bold,
            color      = if (state.isDead) ESCOMColors.Primary else ESCOMColors.Accent,
            textAlign  = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text       = "Señales esquivadas: $score",
            fontSize   = 18.sp,
            fontWeight = FontWeight.Bold,
            color      = ESCOMColors.TextPrimary,
            textAlign  = TextAlign.Center
        )

        if (isLocal && nextPlayer != null) {
            Spacer(Modifier.height(20.dp))
            Text(
                text      = "Pasa el teléfono a:",
                fontSize  = 13.sp,
                color     = ESCOMColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            Text(
                text       = nextPlayer.name,
                fontSize   = 20.sp,
                fontWeight = FontWeight.Bold,
                color      = ESCOMColors.Secondary,
                textAlign  = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            OverlayBtn(
                text    = "¡Listo, es mi turno!",
                color   = ESCOMColors.Secondary,
                onClick = onNext
            )
        } else if (!isLocal) {
            Spacer(Modifier.height(20.dp))
            val remaining = allPlayers.size - state.playersFinished.size
            Text(
                text      = if (remaining > 0)
                    "Esperando a $remaining jugador(es)..."
                else
                    "Calculando resultados...",
                fontSize  = 14.sp,
                color     = ESCOMColors.TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AllFinishedOverlay(
    state: FFRunState,
    allPlayers: List<Player>,
    onBack: () -> Unit
) {
    val sorted = allPlayers.sortedByDescending { state.playerScores[it.id] ?: 0 }

    FullOverlay {
        Text("🏆", fontSize = 48.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            text       = "Resultados",
            fontSize   = 24.sp,
            fontWeight = FontWeight.Bold,
            color      = ESCOMColors.Accent
        )
        Spacer(Modifier.height(16.dp))

        sorted.forEachIndexed { pos, player ->
            val score = state.playerScores[player.id] ?: 0
            val medal = when (pos) { 0 -> "🥇"; 1 -> "🥈"; 2 -> "🥉"; else -> "${pos + 1}." }
            Row(
                modifier              = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text     = "$medal ${player.name}",
                    fontSize = 16.sp,
                    color    = if (pos == 0) ESCOMColors.Accent else ESCOMColors.TextPrimary
                )
                Text(
                    text       = "$score señales",
                    fontSize   = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color      = ESCOMColors.Secondary
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        OverlayBtn(text = "Volver al tablero", color = ESCOMColors.Primary, onClick = onBack)
    }
}

// ── Composables reutilizables ─────────────────────────────────────────────────

@Composable
private fun FullOverlay(content: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier         = Modifier
            .fillMaxSize()
            .background(Color(0xEE0D0D1A))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier            = Modifier
                .fillMaxWidth(0.85f)
                .background(ESCOMColors.SurfaceDark, RoundedCornerShape(20.dp))
                .padding(28.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun OverlayBtn(text: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick  = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors   = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor   = if (color == ESCOMColors.SurfaceDark)
                ESCOMColors.TextPrimary else ESCOMColors.BackgroundDark
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text       = text,
            fontSize   = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier   = Modifier.padding(vertical = 8.dp)
        )
    }
}

private fun obstacleColor(waveType: WaveType): Color = when (waveType) {
    WaveType.SINE     -> ColorObsSine
    WaveType.SQUARE   -> ColorObsSquare
    WaveType.SAWTOOTH -> ColorObsSaw
}