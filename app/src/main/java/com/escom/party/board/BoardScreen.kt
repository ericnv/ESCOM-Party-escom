package com.escom.party.board

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.escom.party.minigames.MinigameRegistry
import com.escom.party.model.*
import com.escom.party.network.MultiplayerModule
import com.escom.party.ui.theme.ESCOMColors

// ── Colores del tablero ───────────────────────────────────────────────────────
private val CellNormal  = Color(0xFF252560)
private val CellSaes    = Color(0xFFB01E2A)
private val CellCafe    = Color(0xFF7A4A22)
private val CellExtra   = Color(0xFFB08800)
private val CellObst    = Color(0xFF5A1A78)
private val CellStart   = Color(0xFF116640)
private val CellMeta    = Color(0xFFB8860B)
private val PathColor   = Color(0xFF1E1E50)

private val TokenColors = listOf(
    Color(0xFF00D4AA),
    Color(0xFFE63946),
    Color(0xFF7F52FF),
    Color(0xFF3DDC84),
)

// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun BoardScreen(navController: NavController) {
    val localPlayer = MultiplayerModule.getLocalPlayer()
    val manager     = MultiplayerModule.manager

    val players = remember {
        // Usa los jugadores que están conectados en el manager.
        // En local mode siempre habrá al menos 2 (el host + los que se
        // agregaron en LobbyScreen).
        val connected = manager.connectedPlayers.value
        if (connected.isNotEmpty()) connected
        else listOf(localPlayer, Player(id = "p2", name = "Jugador 2"))
    }

    val viewModel: BoardViewModel = viewModel(
        factory = remember { BoardViewModelFactory(players, manager) }
    )

    val state by viewModel.state.collectAsState()

    // ── Detectar cuando hay que lanzar un minijuego ───────────────────────────
    // Cuando pendingMinigame cambia a un valor no nulo, navegamos al minijuego.
    LaunchedEffect(state.pendingMinigame) {
        val minigame = state.pendingMinigame
        if (minigame != null) {
            viewModel.onMinigameLaunched()  // Registra callback y limpia pendingMinigame
            navController.navigate(MinigameRegistry.route(minigame))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ESCOMColors.BackgroundDark)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            BoardHUD(state = state)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                BoardArea(state = state)
            }

            DiceArea(
                state  = state,
                onRoll = { viewModel.rollDice() }
            )
        }

        // ── Overlay: efecto de casilla ────────────────────────────────────────
        if (state.phase == BoardPhase.CELL_EFFECT && state.currentEffect != null) {
            CellEffectOverlay(
                effect    = state.currentEffect!!,
                onDismiss = { viewModel.dismissEffect() }
            )
        }

        // ── Overlay: minijuego próximo (breve transición) ─────────────────────
        if (state.phase == BoardPhase.MINIGAME_TRIGGERED) {
            MinigameTransitionOverlay()
        }

        // ── Overlay: fin de juego ─────────────────────────────────────────────
        if (state.phase == BoardPhase.GAME_OVER && state.winner != null) {
            GameOverOverlay(
                winner     = state.winner!!,
                tokens     = state.tokens,
                onBackMenu = { navController.navigate("welcome") {
                    popUpTo("welcome") { inclusive = true }
                }}
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// HUD
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun BoardHUD(state: BoardState) {
    if (state.tokens.isEmpty()) return
    val currentToken = state.tokens[state.currentPlayerIndex]

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ESCOMColors.SurfaceDark)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text       = "Turno de: ${currentToken.player.name}",
            fontSize   = 14.sp,
            color      = ESCOMColors.Secondary,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            state.tokens.forEachIndexed { i, token ->
                val tokenColor = TokenColors.getOrElse(i) { ESCOMColors.Primary }
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(tokenColor, CircleShape)
                    )
                    Text(
                        text     = "${token.player.name}: ${token.credits} cr.",
                        fontSize = 11.sp,
                        color    = if (i == state.currentPlayerIndex)
                            ESCOMColors.Accent
                        else
                            ESCOMColors.TextSecondary
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// TABLERO
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun BoardArea(state: BoardState) {
    if (state.cells.isEmpty()) return

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
    ) {
        val boardW = maxWidth
        val boardH = maxHeight
        val cellW  = 40.dp
        val cellH  = 30.dp

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawBoardPath(state.cells, size.width, size.height)
        }

        state.cells.forEach { cell ->
            BoardCellItem(
                cell   = cell,
                boardW = boardW,
                boardH = boardH,
                cellW  = cellW,
                cellH  = cellH
            )
        }

        state.tokens.forEachIndexed { playerIdx, token ->
            val cell       = state.cells.getOrNull(token.cellIndex) ?: return@forEachIndexed
            val tokenColor = TokenColors.getOrElse(playerIdx) { ESCOMColors.Primary }
            val tokenSize  = 20.dp
            val sameCell   = state.tokens.filter { it.cellIndex == token.cellIndex }
            val posInCell  = sameCell.indexOf(token)
            val offsetX    = (posInCell * 8).dp

            Box(
                contentAlignment = Alignment.Center,
                modifier         = Modifier
                    .offset(
                        x = boardW * cell.x - tokenSize / 2 + offsetX,
                        y = boardH * cell.y - tokenSize / 2 - (cellH / 2) - 2.dp
                    )
                    .size(tokenSize)
                    .background(tokenColor, CircleShape)
                    .border(1.5.dp, Color.White, CircleShape)
            ) {
                Text(
                    text       = token.player.name.first().uppercase(),
                    fontSize   = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color      = Color.White
                )
            }
        }
    }
}

private fun DrawScope.drawBoardPath(cells: List<BoardCell>, width: Float, height: Float) {
    cells.zipWithNext().forEach { (a, b) ->
        drawLine(
            color       = PathColor,
            start       = Offset(a.x * width, a.y * height),
            end         = Offset(b.x * width, b.y * height),
            strokeWidth = 7.dp.toPx(),
            cap         = StrokeCap.Round
        )
    }
}

@Composable
private fun BoardCellItem(cell: BoardCell, boardW: Dp, boardH: Dp, cellW: Dp, cellH: Dp) {
    val baseColor   = cellColor(cell.type)
    val highlight   = cell.type == CellType.START || cell.type == CellType.META
    val borderColor = if (highlight) ESCOMColors.Accent else baseColor.copy(alpha = 0.6f)

    Box(
        contentAlignment = Alignment.Center,
        modifier         = Modifier
            .offset(x = boardW * cell.x - cellW / 2, y = boardH * cell.y - cellH / 2)
            .size(cellW, cellH)
            .background(baseColor, RoundedCornerShape(6.dp))
            .border(
                width = if (highlight) 1.5.dp else 0.8.dp,
                color = borderColor,
                shape = RoundedCornerShape(6.dp)
            )
    ) {
        Text(text = cellIcon(cell.type), fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// DADO
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DiceArea(state: BoardState, onRoll: () -> Unit) {
    val isRolling = state.phase == BoardPhase.ROLLING
    val canRoll   = state.phase == BoardPhase.WAITING_ROLL
    val current   = state.tokens.getOrNull(state.currentPlayerIndex)

    val diceColor by animateColorAsState(
        targetValue   = if (isRolling) ESCOMColors.Accent else ESCOMColors.Primary,
        animationSpec = tween(100),
        label         = "diceColor"
    )

    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .background(ESCOMColors.SurfaceDark)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier         = Modifier
                .size(56.dp)
                .background(diceColor, RoundedCornerShape(12.dp))
        ) {
            Text(text = diceEmoji(state.diceValue), fontSize = 30.sp)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = when (state.phase) {
                    BoardPhase.WAITING_ROLL      -> "¡Tu turno, ${current?.player?.name ?: ""}!"
                    BoardPhase.ROLLING           -> "Tirando..."
                    BoardPhase.MOVING            -> "Moviendo..."
                    BoardPhase.CELL_EFFECT       -> "Casilla especial..."
                    BoardPhase.MINIGAME_TRIGGERED -> "¡Minijuego! ⭐"
                    BoardPhase.GAME_OVER         -> "¡Fin del juego!"
                },
                fontSize   = 14.sp,
                color      = ESCOMColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text     = "Casilla ${(current?.cellIndex ?: 0) + 1} / ${state.cells.size}",
                fontSize = 11.sp,
                color    = ESCOMColors.TextSecondary
            )
        }

        Button(
            onClick  = onRoll,
            enabled  = canRoll,
            colors   = ButtonDefaults.buttonColors(
                containerColor         = ESCOMColors.Secondary,
                contentColor           = ESCOMColors.BackgroundDark,
                disabledContainerColor = Color(0xFF333355)
            ),
            shape    = RoundedCornerShape(12.dp),
            modifier = Modifier.height(48.dp)
        ) {
            Text(
                text       = if (canRoll) "Tirar 🎲" else "...",
                fontSize   = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// OVERLAYS
// ─────────────────────────────────────────────────────────────────────────────

/** Pantalla de transición rápida mientras se navega al minijuego. */
@Composable
private fun MinigameTransitionOverlay() {
    Box(
        contentAlignment = Alignment.Center,
        modifier         = Modifier
            .fillMaxSize()
            .background(Color(0xEE000000))
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("⭐", fontSize = 52.sp)
            Spacer(Modifier.height(12.dp))
            Text(
                text       = "¡MINIJUEGO!",
                fontSize   = 28.sp,
                fontWeight = FontWeight.Black,
                color      = ESCOMColors.Accent
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text     = "Todos los jugadores participan",
                fontSize = 13.sp,
                color    = ESCOMColors.TextSecondary
            )
        }
    }
}

@Composable
private fun CellEffectOverlay(effect: CellEffect, onDismiss: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier         = Modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
    ) {
        Column(
            horizontalAlignment   = Alignment.CenterHorizontally,
            verticalArrangement   = Arrangement.spacedBy(16.dp),
            modifier              = Modifier
                .fillMaxWidth(0.85f)
                .background(ESCOMColors.SurfaceDark, RoundedCornerShape(20.dp))
                .padding(28.dp)
        ) {
            val titleColor = cellEffectTitleColor(effect.cellType)

            Text(
                text       = effect.title,
                fontSize   = 22.sp,
                fontWeight = FontWeight.Bold,
                color      = titleColor,
                textAlign  = TextAlign.Center
            )
            Text(
                text      = effect.message,
                fontSize  = 15.sp,
                color     = ESCOMColors.TextPrimary,
                textAlign = TextAlign.Center
            )

            if (effect.creditsChange != 0 || effect.spacesChange != 0 || effect.skipTurn) {
                Box(
                    modifier = Modifier
                        .background(titleColor.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = when {
                            effect.creditsChange > 0  -> "+${effect.creditsChange} créditos 🎓"
                            effect.creditsChange < 0  -> "${effect.creditsChange} créditos 📉"
                            effect.spacesChange  > 0  -> "+${effect.spacesChange} casillas ⬆️"
                            effect.spacesChange  < 0  -> "${effect.spacesChange} casillas ⬇️"
                            effect.skipTurn           -> "Pierdes el próximo turno ⏭️"
                            else -> ""
                        },
                        fontSize   = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color      = titleColor
                    )
                }
            }

            Button(
                onClick  = onDismiss,
                colors   = ButtonDefaults.buttonColors(
                    containerColor = titleColor,
                    contentColor   = Color.White
                ),
                shape    = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text       = "Continuar",
                    fontSize   = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier   = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun GameOverOverlay(winner: Player, tokens: List<PlayerToken>, onBackMenu: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier         = Modifier
            .fillMaxSize()
            .background(Color(0xEE000000))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier            = Modifier
                .fillMaxWidth(0.85f)
                .background(ESCOMColors.SurfaceDark, RoundedCornerShape(20.dp))
                .padding(32.dp)
        ) {
            Text("🎓", fontSize = 52.sp, textAlign = TextAlign.Center)
            Text(
                text       = "¡${winner.name} se graduó!",
                fontSize   = 24.sp,
                fontWeight = FontWeight.Bold,
                color      = ESCOMColors.Accent,
                textAlign  = TextAlign.Center
            )
            Text(text = "Créditos finales:", fontSize = 14.sp, color = ESCOMColors.TextSecondary)

            tokens.sortedByDescending { it.credits }.forEachIndexed { pos, token ->
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text  = "${pos + 1}. ${token.player.name}",
                        fontSize = 15.sp,
                        color = if (token.player.id == winner.id) ESCOMColors.Accent
                        else ESCOMColors.TextPrimary
                    )
                    Text(
                        text       = "${token.credits} cr.",
                        fontSize   = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color      = ESCOMColors.Secondary
                    )
                }
            }

            Button(
                onClick  = onBackMenu,
                colors   = ButtonDefaults.buttonColors(
                    containerColor = ESCOMColors.Primary,
                    contentColor   = Color.White
                ),
                shape    = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Text(
                    text       = "Volver al Menú",
                    fontSize   = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier   = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Funciones de estilo
// ─────────────────────────────────────────────────────────────────────────────

private fun cellColor(type: CellType): Color = when (type) {
    CellType.START          -> CellStart
    CellType.NORMAL         -> CellNormal
    CellType.SAES           -> CellSaes
    CellType.CAFETERIA      -> CellCafe
    CellType.EXTRAORDINARIO -> CellExtra
    CellType.OBSTACULO      -> CellObst
    CellType.META           -> CellMeta
}

private fun cellIcon(type: CellType): String = when (type) {
    CellType.START          -> "▶"
    CellType.NORMAL         -> "·"
    CellType.SAES           -> "💻"
    CellType.CAFETERIA      -> "☕"
    CellType.EXTRAORDINARIO -> "⭐"
    CellType.OBSTACULO      -> "🚧"
    CellType.META           -> "🎓"
}

private fun cellEffectTitleColor(type: CellType): Color = when (type) {
    CellType.SAES      -> ESCOMColors.Primary
    CellType.CAFETERIA -> Color(0xFFD4A028)
    CellType.OBSTACULO -> Color(0xFF9B59B6)
    else               -> ESCOMColors.Secondary
}

private fun diceEmoji(value: Int): String = when (value) {
    1 -> "⚀"; 2 -> "⚁"; 3 -> "⚂"; 4 -> "⚃"; 5 -> "⚄"; else -> "⚅"
}