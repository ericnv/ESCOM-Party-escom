package com.escom.party.minigames.hungry_calculators

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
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
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

// ── Paleta del minijuego ──────────────────────────────────────────────────────
private val ColBg        = Color(0xFF07071A)
private val ColArena     = Color(0xFF0E0E2A)
private val ColArenaEdge = Color(0xFF2A2A6A)
private val ColGrid      = Color(0xFF111130)

private val ColBitZero   = Color(0xFF666688)
private val ColBitOne    = Color(0xFFDDDDFF)
private val ColBitGold   = Color(0xFFFFD60A)
private val ColBitOver   = Color(0xFFE63946)
private val ColBitCarry  = Color(0xFF00D4AA)

private val ColSlots = mapOf(
    Slot.BOTTOM to Color(0xFF00D4AA),   // Cyan
    Slot.TOP    to Color(0xFFE63946),   // Rojo
    Slot.LEFT   to Color(0xFF7F52FF),   // Morado
    Slot.RIGHT  to Color(0xFF3DDC84)    // Verde
)

private val ZONE_H = 118.dp

// ─────────────────────────────────────────────────────────────────────────────
// Pantalla principal
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun HungryCalculatorsScreen(navController: NavController) {
    val manager     = MultiplayerModule.manager
    val localPlayer = MultiplayerModule.getLocalPlayer()
    val allPlayers  = remember {
        manager.connectedPlayers.value.ifEmpty { listOf(localPlayer) }
    }
    val isLocal = remember { GameSession.isLocalMode }

    val viewModel = remember {
        HungryCalculatorsViewModel(
            localPlayer        = localPlayer,
            allPlayers         = allPlayers,
            multiplayerManager = manager,
            isLocal            = isLocal
        )
    }
    DisposableEffect(Unit) { onDispose { viewModel.clear() } }

    val state by viewModel.state.collectAsState()

    // Determinar qué zonas de jugador mostrar
    val hasTop    = state.calcs.any { it.slot == Slot.TOP }
    val hasBottom = state.calcs.any { it.slot == Slot.BOTTOM }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ColBg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // Zona jugador ARRIBA (rotada 180° para que lo lea desde el borde superior)
            if (hasTop) {
                val topCalc = state.calcs.first { it.slot == Slot.TOP }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ZONE_H)
                        .rotate(180f)   // ← el jugador mira desde arriba
                ) {
                    PlayerZone(
                        calc      = topCalc,
                        color     = ColSlots[Slot.TOP] ?: ESCOMColors.Primary,
                        calcIndex = state.calcs.indexOf(topCalc),
                        onGrab    = { viewModel.grab(it) }
                    )
                }
            }

            // ARENA — área central de juego
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val cw = constraints.maxWidth.toFloat()
                val ch = constraints.maxHeight.toFloat()

                // Canvas principal: fondo, arena, bits, brazos, popups
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircuitBackground(cw, ch)
                    drawArena(cw, ch)
                    state.bits.forEach { bit -> drawBit(bit, cw, ch) }
                    state.calcs.forEach { calc ->
                        if (calc.grabExt > 0f) {
                            drawGrabber(calc, cw, ch, ColSlots[calc.slot] ?: ESCOMColors.Secondary)
                        }
                    }
                    state.popups.forEach { popup -> drawPopup(popup, cw, ch) }
                }

                // HUD de tiempo en el centro de la arena
                TimerHUD(state = state)
            }

            // Zona jugador ABAJO
            if (hasBottom) {
                val botCalc = state.calcs.first { it.slot == Slot.BOTTOM }
                PlayerZone(
                    calc      = botCalc,
                    color     = ColSlots[Slot.BOTTOM] ?: ESCOMColors.Secondary,
                    calcIndex = state.calcs.indexOf(botCalc),
                    onGrab    = { viewModel.grab(it) },
                    modifier  = Modifier
                        .fillMaxWidth()
                        .height(ZONE_H)
                )
            }
        }

        // Overlays
        when (state.phase) {
            HCPhase.WAITING_START     -> WaitingOverlay(
                state      = state,
                allPlayers = allPlayers,
                isLocal    = isLocal,
                onReady    = { viewModel.onReady() },
                onBack     = { navController.popBackStack() }
            )
            HCPhase.COUNTDOWN         -> CountdownOverlay(value = state.countdown)
            HCPhase.LOCAL_NEXT_PLAYER -> NextPlayerOverlay(
                state      = state,
                allPlayers = allPlayers,
                onReady    = { viewModel.onReady() }
            )
            HCPhase.WAITING_BT_SCORES -> WaitingBtOverlay(state = state, allPlayers = allPlayers)
            HCPhase.ALL_FINISHED      -> ResultsOverlay(
                state      = state,
                allPlayers = allPlayers,
                localPlayer = localPlayer,
                onBack     = { navController.popBackStack() }
            )
            else -> {}
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Zona de jugador
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PlayerZone(
    calc:      CalcPlayer,
    color:     Color,
    calcIndex: Int,
    onGrab:    (Int) -> Unit,
    modifier:  Modifier = Modifier
        .fillMaxWidth()
        .height(ZONE_H)
) {
    val canGrab  = calc.grabState == GrabState.IDLE
    val cooldown = if (calc.grabState == GrabState.COOLDOWN) calc.cooldown else 1f

    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.10f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ── Info izquierda: nombre, score, bytes ──────────────────────────
        Column(
            modifier            = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Nombre + bytes formados
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text(
                    text       = calc.player.name,
                    fontSize   = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color      = color
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (calc.hasCarry) {
                        Text("×2 ", fontSize = 11.sp, color = ColBitCarry, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text     = "${calc.bytesFormed} bytes · ${calc.score} pts",
                        fontSize = 11.sp,
                        color    = ESCOMColors.TextSecondary
                    )
                }
            }

            // Buffer de 8 bits visual
            BitBufferRow(buffer = calc.buffer, color = color)

            // Cooldown bar (cuando está en cooldown)
            if (calc.grabState == GrabState.COOLDOWN) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(ESCOMColors.SurfaceDark, CircleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(cooldown)
                            .height(3.dp)
                            .background(color, CircleShape)
                    )
                }
            }
        }

        // ── Botón de captura ──────────────────────────────────────────────
        Button(
            onClick  = { onGrab(calcIndex) },
            enabled  = canGrab,
            modifier = Modifier
                .width(90.dp)
                .fillMaxHeight(),
            colors   = ButtonDefaults.buttonColors(
                containerColor         = color,
                contentColor           = ColBg,
                disabledContainerColor = color.copy(alpha = 0.25f),
                disabledContentColor   = color.copy(alpha = 0.5f)
            ),
            shape    = RoundedCornerShape(14.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🤏", fontSize = 22.sp)
                Text(
                    text       = if (canGrab) "CAPTURA" else "...",
                    fontSize   = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign  = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun BitBufferRow(buffer: List<Int>, color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier              = Modifier.fillMaxWidth()
    ) {
        repeat(8) { i ->
            val filled = i < buffer.size
            val value  = if (filled) buffer[i] else -1

            Box(
                contentAlignment = Alignment.Center,
                modifier         = Modifier
                    .size(22.dp)
                    .background(
                        color = when {
                            !filled    -> ESCOMColors.SurfaceDark
                            value == 1 -> color.copy(alpha = 0.85f)
                            else       -> Color(0xFF444460)
                        },
                        shape = RoundedCornerShape(4.dp)
                    )
            ) {
                if (filled) {
                    Text(
                        text       = if (value == 1) "1" else "0",
                        fontSize   = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color      = if (value == 1) ColBg else ESCOMColors.TextSecondary
                    )
                }
            }
        }
        // Indicador de valor si hay al menos 4 bits
        if (buffer.size >= 4) {
            Spacer(Modifier.width(4.dp))
            val partial = buffer.fold(0) { acc, b -> acc * 2 + b }
            Text(
                text     = "= $partial",
                fontSize = 10.sp,
                color    = color.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.CenterVertically)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// HUD del timer
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun TimerHUD(state: HCGameState) {
    if (state.phase != HCPhase.PLAYING) return

    Box(
        modifier         = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Row(
            modifier              = Modifier
                .padding(top = 8.dp)
                .background(ColBg.copy(alpha = 0.75f), RoundedCornerShape(20.dp))
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("⏱", fontSize = 14.sp)
            Text(
                text       = "${state.timeLeft}s",
                fontSize   = 18.sp,
                fontWeight = FontWeight.Black,
                color      = if (state.timeLeft <= 10) ColBitOver else Color.White
            )
            // Bits activos
            Text("·", fontSize = 14.sp, color = ESCOMColors.TextSecondary)
            Text(
                text     = "${state.bits.size} bits",
                fontSize = 12.sp,
                color    = ESCOMColors.TextSecondary
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Canvas — funciones de dibujo
// ─────────────────────────────────────────────────────────────────────────────

private fun DrawScope.drawCircuitBackground(w: Float, h: Float) {
    val grid = 36.dp.toPx()
    var x    = 0f
    while (x <= w) {
        drawLine(ColGrid, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
        x += grid
    }
    var y = 0f
    while (y <= h) {
        drawLine(ColGrid, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
        y += grid
    }
    // Puntos en las intersecciones
    x = 0f
    while (x <= w) {
        y = 0f
        while (y <= h) {
            drawCircle(Color(0xFF1E1E40), 2.5f, Offset(x, y))
            y += grid
        }
        x += grid
    }
}

private fun DrawScope.drawArena(w: Float, h: Float) {
    val l  = HungryCalculatorsViewModel.AL * w
    val r  = HungryCalculatorsViewModel.AR * w
    val t  = HungryCalculatorsViewModel.AT * h
    val b  = HungryCalculatorsViewModel.AB * h
    val cr = CornerRadius(16.dp.toPx())

    // Fondo de la arena
    drawRoundRect(ColArena, topLeft = Offset(l, t), size = Size(r - l, b - t), cornerRadius = cr)

    // Glow del borde (múltiples capas)
    for (i in 4 downTo 1) {
        val alpha  = 0.04f * i
        val expand = i * 3.5f
        drawRoundRect(
            color      = ColBitCarry,
            topLeft    = Offset(l - expand, t - expand),
            size       = Size(r - l + expand * 2, b - t + expand * 2),
            cornerRadius = CornerRadius((16 + expand).dp.toPx()),
            style      = Stroke(width = 1.5.dp.toPx()),
            alpha      = alpha
        )
    }
    // Borde principal
    drawRoundRect(
        color        = ColArenaEdge,
        topLeft      = Offset(l, t),
        size         = Size(r - l, b - t),
        cornerRadius = cr,
        style        = Stroke(width = 1.5.dp.toPx())
    )
}

private fun DrawScope.drawBit(bit: HCBit, w: Float, h: Float) {
    val cx = bit.x * w
    val cy = bit.y * h
    val r  = when (bit.type) {
        HCBitType.GOLDEN_ONE -> 16.dp.toPx()
        HCBitType.OVERFLOW   -> 15.dp.toPx()
        else                 -> 13.dp.toPx()
    }
    val baseColor = when (bit.type) {
        HCBitType.ZERO        -> ColBitZero
        HCBitType.ONE         -> ColBitOne
        HCBitType.GOLDEN_ONE  -> ColBitGold
        HCBitType.OVERFLOW    -> ColBitOver
        HCBitType.CARRY       -> ColBitCarry
    }

    // Glow exterior (3 capas)
    for (i in 3 downTo 1) {
        drawCircle(
            color  = baseColor.copy(alpha = 0.07f * i),
            radius = r * (1f + i * 0.55f),
            center = Offset(cx, cy)
        )
    }
    // Cuerpo del bit
    drawCircle(baseColor, r, Offset(cx, cy))
    // Borde interior brillante
    drawCircle(
        color  = Color.White.copy(alpha = 0.25f),
        radius = r,
        center = Offset(cx, cy),
        style  = Stroke(width = 1.5.dp.toPx())
    )
    // Reflejo superior
    drawCircle(
        color  = Color.White.copy(alpha = 0.35f),
        radius = r * 0.30f,
        center = Offset(cx - r * 0.22f, cy - r * 0.25f)
    )

    // Texto del bit (usando nativeCanvas para mejor control)
    drawIntoCanvas { canvas ->
        val paint = Paint().apply {
            color     = if (bit.type == HCBitType.ZERO) 0xFFAAAAAA.toInt() else 0xFF0D0D1A.toInt()
            textSize  = (r * 0.95f)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            typeface  = Typeface.DEFAULT_BOLD
        }
        canvas.nativeCanvas.drawText(
            bit.type.displayChar,
            cx,
            cy + paint.textSize * 0.35f,
            paint
        )
    }
}

private fun DrawScope.drawGrabber(calc: CalcPlayer, w: Float, h: Float, color: Color) {
    val rect  = calc.run {
        val ext = grabExt
        val reach = ext * HungryCalculatorsViewModel.GRAB_MAX_R
        val hw    = HungryCalculatorsViewModel.GRAB_HALF_W
        when (slot) {
            Slot.BOTTOM -> HCRect(0.5f - hw, 0.5f + hw, HungryCalculatorsViewModel.AB - reach, HungryCalculatorsViewModel.AB)
            Slot.TOP    -> HCRect(0.5f - hw, 0.5f + hw, HungryCalculatorsViewModel.AT, HungryCalculatorsViewModel.AT + reach)
            Slot.LEFT   -> HCRect(HungryCalculatorsViewModel.AL, HungryCalculatorsViewModel.AL + reach, 0.5f - hw, 0.5f + hw)
            Slot.RIGHT  -> HCRect(HungryCalculatorsViewModel.AR - reach, HungryCalculatorsViewModel.AR, 0.5f - hw, 0.5f + hw)
        }
    }
    val pxL = rect.l * w
    val pxR = rect.r * w
    val pxT = rect.t * h
    val pxB = rect.b * h
    val armW = pxR - pxL
    val armH = pxB - pxT

    // Glow del brazo
    for (i in 3 downTo 1) {
        val expand = i * 3.5f
        drawRoundRect(
            color        = color.copy(alpha = 0.07f * i),
            topLeft      = Offset(pxL - expand, pxT - expand),
            size         = Size(armW + expand * 2, armH + expand * 2),
            cornerRadius = CornerRadius(8.dp.toPx())
        )
    }
    // Cuerpo del brazo
    drawRoundRect(
        color        = color.copy(alpha = 0.75f),
        topLeft      = Offset(pxL, pxT),
        size         = Size(armW, armH),
        cornerRadius = CornerRadius(6.dp.toPx())
    )
    // Línea central (efecto de "energía")
    val (lx1, ly1, lx2, ly2) = when (calc.slot) {
        Slot.BOTTOM, Slot.TOP -> floatArrayOf((pxL + pxR) / 2f, pxT, (pxL + pxR) / 2f, pxB)
        else                  -> floatArrayOf(pxL, (pxT + pxB) / 2f, pxR, (pxT + pxB) / 2f)
    }
    drawLine(
        color  = Color.White.copy(alpha = 0.4f),
        start  = Offset(lx1, ly1),
        end    = Offset(lx2, ly2),
        strokeWidth = 2.dp.toPx(),
        cap    = StrokeCap.Round
    )
    // Glow en la punta del brazo
    val tipX = when (calc.slot) {
        Slot.BOTTOM -> (pxL + pxR) / 2f
        Slot.TOP    -> (pxL + pxR) / 2f
        Slot.LEFT   -> pxR
        Slot.RIGHT  -> pxL
    }
    val tipY = when (calc.slot) {
        Slot.BOTTOM -> pxT
        Slot.TOP    -> pxB
        Slot.LEFT   -> (pxT + pxB) / 2f
        Slot.RIGHT  -> (pxT + pxB) / 2f
    }
    val tipR = minOf(armW, armH) * 0.7f
    drawCircle(color.copy(alpha = 0.5f), tipR * 1.5f, Offset(tipX, tipY))
    drawCircle(color, tipR * 0.85f, Offset(tipX, tipY))
    drawCircle(Color.White.copy(alpha = 0.6f), tipR * 0.3f, Offset(tipX - tipR * 0.2f, tipY - tipR * 0.2f))
}

private fun DrawScope.drawPopup(popup: HCPopup, w: Float, h: Float) {
    val floatOffset = (1f - popup.life) * 60f  // sube a medida que desaparece
    val cx = popup.nx * w
    val cy = popup.ny * h - floatOffset
    val alpha = popup.life.coerceIn(0f, 1f)

    drawIntoCanvas { canvas ->
        val lines    = popup.text.split("\n")
        val mainSize = if (popup.text.contains("BYTE")) 22f.dp.toPx() else 18f.dp.toPx()
        val subSize  = 14f.dp.toPx()

        lines.forEachIndexed { i, line ->
            val sz = if (i == 0) mainSize else subSize
            val paint = Paint().apply {
                color       = if (popup.isBonus) ColBitGold.toArgb() else ColBitOver.toArgb()
                textSize    = sz
                textAlign   = Paint.Align.CENTER
                isAntiAlias = true
                typeface    = Typeface.DEFAULT_BOLD
                this.alpha  = (alpha * 255).toInt().coerceIn(0, 255)
            }
            // Sombra
            val shadow = Paint(paint).apply {
                color = 0xFF000000.toInt(); this.alpha = (alpha * 160).toInt()
            }
            val lineY = cy + i * (sz + 4.dp.toPx())
            canvas.nativeCanvas.drawText(line, cx + 1.5f, lineY + 1.5f, shadow)
            canvas.nativeCanvas.drawText(line, cx, lineY, paint)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Overlays
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun WaitingOverlay(
    state:      HCGameState,
    allPlayers: List<Player>,
    isLocal:    Boolean,
    onReady:    () -> Unit,
    onBack:     () -> Unit
) {
    val firstCalc = state.calcs.firstOrNull()

    GameOverlayContainer {
        Text("🖥️", fontSize = 52.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text(
            text       = "Hungry Calculators",
            fontSize   = 22.sp,
            fontWeight = FontWeight.Black,
            color      = ESCOMColors.Accent,
            textAlign  = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text      = "Captura bits para formar bytes.\n¡Los bytes de mayor valor dan más puntos!",
            fontSize  = 12.sp,
            color     = ESCOMColors.TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))

        // Leyenda de bits
        Column(
            modifier            = Modifier
                .fillMaxWidth()
                .background(ESCOMColors.SurfaceDark, RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            LegendRow("0/1", ColBitZero, "Bit normal — 1 pt")
            LegendRow("1✦",  ColBitGold, "Bit dorado — 3 pts")
            LegendRow("×2",  ColBitCarry, "Carry — siguiente byte ×2")
            LegendRow("!",   ColBitOver,  "Overflow — borra últimos 2 bits")
        }

        Spacer(Modifier.height(14.dp))

        // Modo de juego
        if (isLocal && allPlayers.size > 2) {
            Row(
                modifier              = Modifier
                    .fillMaxWidth()
                    .background(ESCOMColors.Accent.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                    .padding(8.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("📱", fontSize = 16.sp)
                Text(
                    text     = "${allPlayers.size} jugadores — por turnos de 2 en 2",
                    fontSize = 11.sp,
                    color    = ESCOMColors.Accent
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        if (firstCalc != null) {
            Text(
                text       = "Turno de: ${firstCalc.player.name}",
                fontSize   = 14.sp,
                fontWeight = FontWeight.Bold,
                color      = ColSlots[firstCalc.slot] ?: ESCOMColors.Primary,
                textAlign  = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
        }

        OverlayButton("¡A capturar bytes! 🤏", ESCOMColors.Accent, ESCOMColors.BackgroundDark, onReady)
        Spacer(Modifier.height(8.dp))
        OverlayButton("Volver", ESCOMColors.SurfaceDark, ESCOMColors.TextPrimary, onBack)
    }
}

@Composable
private fun LegendRow(symbol: String, color: Color, desc: String) {
    Row(
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier         = Modifier
                .size(24.dp)
                .background(color.copy(alpha = 0.25f), CircleShape)
        ) {
            Text(symbol, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color)
        }
        Text(desc, fontSize = 11.sp, color = ESCOMColors.TextSecondary)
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
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text       = if (value > 0) "$value" else "¡CAPTURA!",
                fontSize   = 88.sp,
                fontWeight = FontWeight.Black,
                color      = ESCOMColors.Accent
            )
            if (value == 0) {
                Text("🤏 🖥️ 🤏", fontSize = 32.sp)
            }
        }
    }
}

@Composable
private fun NextPlayerOverlay(
    state:      HCGameState,
    allPlayers: List<Player>,
    onReady:    () -> Unit
) {
    val nextCalcs = state.calcs
    GameOverlayContainer {
        Text("✅", fontSize = 40.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            text       = "¡Ronda completada!",
            fontSize   = 20.sp,
            fontWeight = FontWeight.Bold,
            color      = ESCOMColors.Secondary
        )
        Spacer(Modifier.height(14.dp))
        Text("Pasen el teléfono a:", fontSize = 13.sp, color = ESCOMColors.TextSecondary)
        Spacer(Modifier.height(4.dp))

        nextCalcs.forEach { c ->
            val color = ColSlots[c.slot] ?: ESCOMColors.Primary
            Row(
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier              = Modifier.padding(vertical = 3.dp)
            ) {
                Box(Modifier.size(12.dp).background(color, CircleShape))
                Text(c.player.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = color)
            }
        }

        Spacer(Modifier.height(18.dp))
        OverlayButton("¡Listos! Continuar", ESCOMColors.Primary, Color.White, onReady)
    }
}

@Composable
private fun WaitingBtOverlay(state: HCGameState, allPlayers: List<Player>) {
    val done    = state.finishedIds.size
    val total   = allPlayers.size
    GameOverlayContainer {
        Text("⏳", fontSize = 44.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            text       = "Esperando a otros jugadores...",
            fontSize   = 16.sp,
            fontWeight = FontWeight.Bold,
            color      = ESCOMColors.Secondary,
            textAlign  = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text("$done / $total completados", fontSize = 14.sp, color = ESCOMColors.TextSecondary)

        Spacer(Modifier.height(12.dp))
        val myScore = state.allScores[state.calcs.firstOrNull()?.player?.id] ?: 0
        Text(
            text       = "Tu puntaje: $myScore pts",
            fontSize   = 18.sp,
            fontWeight = FontWeight.Bold,
            color      = ESCOMColors.Accent
        )
    }
}

@Composable
private fun ResultsOverlay(
    state:       HCGameState,
    allPlayers:  List<Player>,
    localPlayer: Player,
    onBack:      () -> Unit
) {
    val sorted = allPlayers.sortedByDescending { state.allScores[it.id] ?: 0 }

    GameOverlayContainer {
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
            val score   = state.allScores[player.id] ?: 0
            val isLocal = player.id == localPlayer.id
            val medal   = when (pos) { 0 -> "🥇"; 1 -> "🥈"; 2 -> "🥉"; else -> "${pos + 1}." }

            Row(
                modifier              = Modifier
                    .fillMaxWidth()
                    .background(
                        if (pos == 0) ESCOMColors.Accent.copy(alpha = 0.1f) else Color.Transparent,
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text(
                    text     = "$medal ${player.name}${if (isLocal) " (Tú)" else ""}",
                    fontSize = 15.sp,
                    color    = if (pos == 0) ESCOMColors.Accent else ESCOMColors.TextPrimary,
                    fontWeight = if (isLocal) FontWeight.Bold else FontWeight.Normal
                )
                Text(
                    text       = "$score pts",
                    fontSize   = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color      = ESCOMColors.Secondary
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        OverlayButton("Volver al tablero", ESCOMColors.Primary, Color.White, onBack)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Composables reutilizables
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun GameOverlayContainer(content: @Composable ColumnScope.() -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier         = Modifier
            .fillMaxSize()
            .background(Color(0xEE07071A))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .background(ESCOMColors.SurfaceDark, RoundedCornerShape(20.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content             = content
        )
    }
}

@Composable
private fun OverlayButton(
    text:         String,
    bgColor:      Color,
    contentColor: Color,
    onClick:      () -> Unit
) {
    Button(
        onClick  = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors   = ButtonDefaults.buttonColors(
            containerColor = bgColor,
            contentColor   = contentColor
        ),
        shape    = RoundedCornerShape(12.dp)
    ) {
        Text(
            text       = text,
            fontSize   = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier   = Modifier.padding(vertical = 8.dp)
        )
    }
}