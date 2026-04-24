package com.escom.party.minigames.hungry_calculators

import com.escom.party.game.GameSession
import com.escom.party.model.GameEvent
import com.escom.party.model.MinigameOutcome
import com.escom.party.model.Player
import com.escom.party.network.MultiplayerManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlin.math.*
import kotlin.random.Random

// ─────────────────────────────────────────────────────────────────────────────
// Modelos
// ─────────────────────────────────────────────────────────────────────────────

enum class HCPhase {
    WAITING_START,      // Pantalla de inicio
    COUNTDOWN,          // 3-2-1
    PLAYING,            // Jugando
    LOCAL_NEXT_PLAYER,  // Modo local: turno del siguiente jugador
    WAITING_BT_SCORES,  // Bluetooth: esperando scores de otros
    ALL_FINISHED        // Todos terminaron
}

enum class HCBitType(val displayChar: String, val bitValue: Int, val basePoints: Int) {
    ZERO        ("0",  0, 1),   // Gris — forma bytes de bajo valor
    ONE         ("1",  1, 1),   // Blanco — forma bytes de alto valor
    GOLDEN_ONE  ("1✦", 1, 3),   // Dorado — vale 3 pts y forma bytes altos
    OVERFLOW    ("!",  0, 0),   // Rojo — borra los últimos 2 bits del buffer
    CARRY       ("×2", 0, 0)    // Cyan — activa multiplicador ×2 para el siguiente byte
}

data class HCBit(
    val id: Int,
    val type: HCBitType,
    val x: Float,   // normalizado 0..1
    val y: Float,
    val vx: Float,  // velocidad por frame
    val vy: Float
)

enum class GrabState { IDLE, EXTENDING, RETRACTING, COOLDOWN }

/** Posición de la calculadora en la pantalla */
enum class Slot { BOTTOM, TOP, LEFT, RIGHT }

/**
 * Estado de cada calculadora/jugador en el minijuego.
 *
 * @param buffer  Bits recolectados en el byte actual (máx 8)
 * @param hasCarry  Si está activo el multiplicador ×2 para el siguiente byte
 * @param lastByteInfo  Texto para mostrar en popup cuando se forma un byte
 */
data class CalcPlayer(
    val player:      Player,
    val slot:        Slot,
    val buffer:      List<Int>     = emptyList(),
    val score:       Int           = 0,
    val bytesFormed: Int           = 0,
    val grabState:   GrabState     = GrabState.IDLE,
    val grabExt:     Float         = 0f,   // progreso de animación 0..1
    val cooldown:    Float         = 0f,   // progreso del cooldown 0..1
    val hasCarry:    Boolean       = false,
    val lastByteInfo: String?      = null  // usado por popup visual
)

data class HCPopup(
    val id:   Int,
    val text: String,
    val nx:   Float,  // posición normalizada X
    val ny:   Float,  // posición normalizada Y
    val life: Float = 1f,   // 1→0, se usa para fade-out y desplazamiento
    val isBonus: Boolean = true
)

data class HCGameState(
    val phase:         HCPhase              = HCPhase.WAITING_START,
    val bits:          List<HCBit>          = emptyList(),
    val calcs:         List<CalcPlayer>     = emptyList(),
    val timeLeft:      Int                  = 45,
    val countdown:     Int                  = 3,
    val popups:        List<HCPopup>        = emptyList(),
    val localTurnIdx:  Int                  = 0,
    val allScores:     Map<String, Int>     = emptyMap(),
    val finishedIds:   Set<String>          = emptySet()
)

/** Rectángulo simple para detección de colisión */
data class HCRect(val l: Float, val r: Float, val t: Float, val b: Float) {
    fun hit(x: Float, y: Float) = x in l..r && y in t..b
}

// ─────────────────────────────────────────────────────────────────────────────
// ViewModel
// ─────────────────────────────────────────────────────────────────────────────

class HungryCalculatorsViewModel(
    private val localPlayer: Player,
    private val allPlayers: List<Player>,
    private val multiplayerManager: MultiplayerManager,
    private val isLocal: Boolean
) {
    private val scope = CoroutineScope(Job() + Dispatchers.Main)

    private val _state = MutableStateFlow(buildInitialState())
    val state: StateFlow<HCGameState> = _state.asStateFlow()

    companion object {
        // Límites de la arena (normalizados 0..1)
        const val AL = 0.04f   // Arena Left
        const val AR = 0.96f   // Arena Right
        const val AT = 0.14f   // Arena Top
        const val AB = 0.86f   // Arena Bottom

        // Geometría del brazo capturador
        const val GRAB_HALF_W = 0.14f   // Semiancho del brazo
        const val GRAB_MAX_R  = 0.38f   // Alcance máximo (fracción de pantalla)

        const val TICK_MS   = 28L   // ~35 fps
        const val GAME_SECS = 45
        const val MAX_BITS  = 14
    }

    private var bitId = 0
    private var popId = 0
    private var tick  = 0
    private var timerJob: Job? = null
    private var loopJob:  Job? = null

    init {
        scope.launch {
            multiplayerManager.incomingEvents.collect { onNetEvent(it) }
        }
    }

    // ── Estado inicial ────────────────────────────────────────────────────────

    private fun buildInitialState(): HCGameState {
        val calcs = buildCalcsForTurn(0)
        return HCGameState(
            calcs     = calcs,
            allScores = allPlayers.associate { it.id to 0 }
        )
    }

    /**
     * Construye la lista de calculadoras para un turno local dado.
     * Modo local simultáneo: 2 jugadores por turno (BOTTOM y TOP).
     * Modo Bluetooth: solo el jugador local (siempre BOTTOM).
     */
    private fun buildCalcsForTurn(turnIdx: Int): List<CalcPlayer> {
        if (!isLocal) {
            // Bluetooth: un jugador por dispositivo, siempre BOTTOM
            return listOf(CalcPlayer(player = localPlayer, slot = Slot.BOTTOM))
        }
        val offset = turnIdx * 2
        val slots  = listOf(Slot.BOTTOM, Slot.TOP)
        return allPlayers.drop(offset).take(2).mapIndexed { i, p ->
            CalcPlayer(player = p, slot = slots[i])
        }
    }

    // ── API pública ───────────────────────────────────────────────────────────

    fun onReady() {
        scope.launch {
            _state.value = _state.value.copy(phase = HCPhase.COUNTDOWN)
            for (n in 3 downTo 1) {
                _state.value = _state.value.copy(countdown = n)
                delay(900L)
            }
            startRound()
        }
    }

    /**
     * El jugador en la posición [calcIdx] presiona su botón de captura.
     * En modo Bluetooth solo existe el índice 0 (jugador local).
     */
    fun grab(calcIdx: Int) {
        val calcs = _state.value.calcs
        if (calcIdx >= calcs.size) return
        if (calcs[calcIdx].grabState != GrabState.IDLE) return
        if (_state.value.phase != HCPhase.PLAYING) return

        val updated = calcs.toMutableList()
        updated[calcIdx] = calcs[calcIdx].copy(grabState = GrabState.EXTENDING, grabExt = 0f)
        _state.value = _state.value.copy(calcs = updated)

        // En Bluetooth: avisar a los demás para que vean la animación
        if (!isLocal) {
            scope.launch {
                multiplayerManager.sendEvent(
                    GameEvent.MinigameAction(localPlayer.id, "HC_GRAB", "")
                )
            }
        }
    }

    // ── Gestión de rondas ─────────────────────────────────────────────────────

    private fun startRound() {
        tick = 0
        _state.value = _state.value.copy(
            phase    = HCPhase.PLAYING,
            bits     = emptyList(),
            timeLeft = GAME_SECS,
            calcs    = _state.value.calcs.map { c ->
                c.copy(
                    buffer = emptyList(), score = 0, bytesFormed = 0,
                    grabState = GrabState.IDLE, hasCarry = false,
                    grabExt = 0f, cooldown = 0f
                )
            }
        )

        repeat(5) { spawnBit() }   // bits iniciales

        timerJob?.cancel()
        timerJob = scope.launch {
            for (sec in GAME_SECS - 1 downTo 0) {
                delay(1000L)
                if (_state.value.phase != HCPhase.PLAYING) return@launch
                _state.value = _state.value.copy(timeLeft = sec)
                if (sec == 0) endRound()
            }
        }

        loopJob?.cancel()
        loopJob = scope.launch {
            while (_state.value.phase == HCPhase.PLAYING) {
                gameTick()
                delay(TICK_MS)
            }
        }
    }

    private fun endRound() {
        timerJob?.cancel()
        loopJob?.cancel()

        val newScores = _state.value.allScores.toMutableMap()

        if (isLocal) {
            // Guardar scores de este turno
            _state.value.calcs.forEach { c -> newScores[c.player.id] = c.score }

            val nextTurn   = _state.value.localTurnIdx + 1
            val hasMore    = nextTurn * 2 < allPlayers.size

            if (hasMore) {
                // Siguiente turno: preparar nuevos jugadores
                _state.value = _state.value.copy(
                    phase        = HCPhase.LOCAL_NEXT_PLAYER,
                    allScores    = newScores,
                    localTurnIdx = nextTurn,
                    calcs        = buildCalcsForTurn(nextTurn)
                )
            } else {
                _state.value = _state.value.copy(
                    phase     = HCPhase.ALL_FINISHED,
                    allScores = newScores
                )
                deliverOutcome(newScores)
            }
        } else {
            // Bluetooth: publicar score propio y esperar los demás
            val myScore  = _state.value.calcs.firstOrNull()?.score ?: 0
            newScores[localPlayer.id] = myScore

            scope.launch {
                multiplayerManager.sendEvent(
                    GameEvent.MinigameAction(localPlayer.id, "HC_SCORE", myScore.toString())
                )
            }

            val finished = _state.value.finishedIds + localPlayer.id
            val allDone  = finished.size >= allPlayers.size

            _state.value = _state.value.copy(
                phase       = if (allDone) HCPhase.ALL_FINISHED else HCPhase.WAITING_BT_SCORES,
                allScores   = newScores,
                finishedIds = finished
            )
            if (allDone) deliverOutcome(newScores)
        }
    }

    private fun deliverOutcome(scores: Map<String, Int>) {
        val rankings = scores.entries.sortedByDescending { it.value }.map { it.key }
        GameSession.onMinigameFinished?.invoke(MinigameOutcome(rankings = rankings))
        GameSession.onMinigameFinished = null
    }

    // ── Loop de juego ─────────────────────────────────────────────────────────

    private fun gameTick() {
        val s = _state.value
        if (s.phase != HCPhase.PLAYING) return
        tick++

        // 1. Mover bits con física de rebote
        val movedBits = s.bits.map { b ->
            var x  = b.x + b.vx
            var y  = b.y + b.vy
            var vx = b.vx
            var vy = b.vy
            // Añadir micro-perturbación aleatoria para movimiento orgánico
            vx += (Random.nextFloat() - 0.5f) * 0.00015f
            vy += (Random.nextFloat() - 0.5f) * 0.00015f
            // Limitar velocidad máxima
            val speed = sqrt(vx * vx + vy * vy)
            if (speed > 0.006f) { vx *= 0.006f / speed; vy *= 0.006f / speed }
            // Rebote en paredes de la arena
            if (x < AL || x > AR) { vx = -vx; x = x.coerceIn(AL, AR) }
            if (y < AT || y > AB) { vy = -vy; y = y.coerceIn(AT, AB) }
            b.copy(x = x, y = y, vx = vx, vy = vy)
        }.toMutableList()

        // 2. Generar bits según el tiempo restante
        val spawnEvery = when {
            s.timeLeft > 30 -> 95
            s.timeLeft > 15 -> 70
            else            -> 48    // ¡caos al final!
        }
        if (tick % spawnEvery == 0 && movedBits.size < MAX_BITS) {
            movedBits.add(makeBit())
        }

        // 3. Actualizar brazos capturadores y detectar colisiones
        val calcs     = s.calcs.toMutableList()
        val newPopups = s.popups.toMutableList()

        for (i in calcs.indices) {
            var c = calcs[i]
            when (c.grabState) {
                GrabState.EXTENDING -> {
                    val ext = (c.grabExt + 0.10f).coerceAtMost(1f)
                    // Detectar colisión con bits en el camino del brazo
                    val rect   = grabRect(c.slot, ext)
                    val caught = movedBits.filter { rect.hit(it.x, it.y) }

                    if (caught.isNotEmpty()) {
                        movedBits.removeAll(caught.toSet())
                        // Bluetooth: avisar qué bits se tomaron
                        if (!isLocal) {
                            scope.launch {
                                caught.forEach { bit ->
                                    multiplayerManager.sendEvent(
                                        GameEvent.MinigameAction(
                                            localPlayer.id, "HC_BIT_TAKEN", bit.id.toString()
                                        )
                                    )
                                }
                            }
                        }
                        for (bit in caught) {
                            val (newCalc, popup) = processBit(c, bit)
                            c = newCalc
                            popup?.let { newPopups.add(it) }
                        }
                    }
                    c = c.copy(
                        grabExt  = ext,
                        grabState = if (ext >= 1f) GrabState.RETRACTING else GrabState.EXTENDING
                    )
                }
                GrabState.RETRACTING -> {
                    val ext = (c.grabExt - 0.058f).coerceAtLeast(0f)
                    c = c.copy(
                        grabExt  = ext,
                        grabState = if (ext <= 0f) GrabState.COOLDOWN else GrabState.RETRACTING
                    )
                }
                GrabState.COOLDOWN -> {
                    val cd = (c.cooldown + 0.055f).coerceAtMost(1f)
                    c = if (cd >= 1f) {
                        c.copy(grabState = GrabState.IDLE, cooldown = 0f)
                    } else {
                        c.copy(cooldown = cd)
                    }
                }
                GrabState.IDLE -> { /* Nada */ }
            }
            calcs[i] = c
        }

        // 4. Envejecer popups
        val agedPopups = newPopups.mapNotNull { p ->
            val l = p.life - 0.016f
            if (l <= 0f) null else p.copy(life = l)
        }

        _state.value = s.copy(bits = movedBits, calcs = calcs, popups = agedPopups)
    }

    // ── Geometría del brazo ───────────────────────────────────────────────────

    fun grabRect(slot: Slot, ext: Float): HCRect {
        val reach = ext * GRAB_MAX_R
        val hw    = GRAB_HALF_W
        return when (slot) {
            Slot.BOTTOM -> HCRect(0.5f - hw, 0.5f + hw, AB - reach, AB)
            Slot.TOP    -> HCRect(0.5f - hw, 0.5f + hw, AT, AT + reach)
            Slot.LEFT   -> HCRect(AL, AL + reach, 0.5f - hw, 0.5f + hw)
            Slot.RIGHT  -> HCRect(AR - reach, AR, 0.5f - hw, 0.5f + hw)
        }
    }

    // ── Lógica de bits ────────────────────────────────────────────────────────

    /**
     * Procesa la captura de un bit.
     * Retorna el nuevo estado del jugador y un popup opcional.
     */
    private fun processBit(calc: CalcPlayer, bit: HCBit): Pair<CalcPlayer, HCPopup?> {
        return when (bit.type) {

            HCBitType.OVERFLOW -> {
                // Borra los últimos 2 bits del buffer
                val lost = minOf(2, calc.buffer.size)
                val popup = makePopup("⚠ OVERFLOW\n-$lost bits", calc.slot, isBonus = false)
                Pair(calc.copy(buffer = calc.buffer.dropLast(lost)), popup)
            }

            HCBitType.CARRY -> {
                val popup = makePopup("↑ CARRY ×2", calc.slot)
                Pair(calc.copy(hasCarry = true), popup)
            }

            else -> {
                val pts       = bit.type.basePoints
                val newBuffer = calc.buffer + bit.type.bitValue
                val newScore  = calc.score + pts

                if (newBuffer.size >= 8) {
                    // ¡Se formó un byte!
                    val byteVal    = newBuffer.take(8).fold(0) { acc, b -> acc * 2 + b }
                    val byteBonus  = byteVal / 10   // 0-25 puntos bonus
                    val multiplier = if (calc.hasCarry) 2 else 1
                    val totalBonus = byteBonus * multiplier
                    val binStr     = byteVal.toString(2).padStart(8, '0')

                    val popup = makePopup(
                        text    = "BYTE $binStr\n= $byteVal (${totalBonus}pts)",
                        slot    = calc.slot,
                        isBonus = true,
                        big     = true
                    )
                    Pair(
                        calc.copy(
                            buffer       = emptyList(),
                            score        = newScore + totalBonus,
                            bytesFormed  = calc.bytesFormed + 1,
                            hasCarry     = false,
                            lastByteInfo = "0x${byteVal.toString(16).uppercase().padStart(2, '0')}"
                        ),
                        popup
                    )
                } else {
                    Pair(calc.copy(buffer = newBuffer, score = newScore), null)
                }
            }
        }
    }

    private fun makePopup(
        text: String, slot: Slot,
        isBonus: Boolean = true,
        big: Boolean = false
    ): HCPopup {
        val (nx, ny) = when (slot) {
            Slot.BOTTOM -> 0.5f to 0.72f
            Slot.TOP    -> 0.5f to 0.28f
            Slot.LEFT   -> 0.2f to 0.5f
            Slot.RIGHT  -> 0.8f to 0.5f
        }
        return HCPopup(id = popId++, text = text, nx = nx, ny = ny, isBonus = isBonus)
    }

    private fun makeBit(): HCBit {
        val type = when {
            Random.nextFloat() < 0.05f -> HCBitType.CARRY
            Random.nextFloat() < 0.10f -> HCBitType.OVERFLOW
            Random.nextFloat() < 0.22f -> HCBitType.GOLDEN_ONE
            Random.nextFloat() < 0.62f -> HCBitType.ONE
            else                       -> HCBitType.ZERO
        }
        // Spawn en la zona central de la arena
        val cx    = 0.30f + Random.nextFloat() * 0.40f
        val cy    = 0.35f + Random.nextFloat() * 0.30f
        val angle = Random.nextFloat() * 2f * PI.toFloat()
        val speed = 0.0022f + Random.nextFloat() * 0.0018f
        return HCBit(
            id  = bitId++, type = type,
            x   = cx, y = cy,
            vx  = cos(angle) * speed, vy = sin(angle) * speed
        )
    }

    private fun spawnBit() {
        if (_state.value.bits.size >= MAX_BITS) return
        _state.value = _state.value.copy(bits = _state.value.bits + makeBit())
    }

    // ── Eventos de red (Bluetooth) ────────────────────────────────────────────

    private fun onNetEvent(event: GameEvent) {
        if (event !is GameEvent.MinigameAction) return
        if (event.playerId == localPlayer.id) return

        when (event.action) {
            // Otro jugador tomó un bit → eliminarlo de nuestra arena
            "HC_BIT_TAKEN" -> {
                val id = event.payload.toIntOrNull() ?: return
                _state.value = _state.value.copy(
                    bits = _state.value.bits.filter { it.id != id }
                )
            }
            // Otro jugador reportó su score final
            "HC_SCORE" -> {
                val score    = event.payload.toIntOrNull() ?: return
                val updated  = _state.value.allScores.toMutableMap().apply {
                    this[event.playerId] = score
                }
                val finished = _state.value.finishedIds + event.playerId
                val allDone  = finished.size >= allPlayers.size
                _state.value = _state.value.copy(
                    allScores   = updated,
                    finishedIds = finished,
                    phase       = if (allDone) HCPhase.ALL_FINISHED else _state.value.phase
                )
                if (allDone) deliverOutcome(updated)
            }
            // Otro jugador activó su brazo → mostrar animación
            "HC_GRAB" -> {
                val idx = _state.value.calcs.indexOfFirst { it.player.id == event.playerId }
                if (idx >= 0) {
                    val updated = _state.value.calcs.toMutableList()
                    if (updated[idx].grabState == GrabState.IDLE) {
                        updated[idx] = updated[idx].copy(
                            grabState = GrabState.EXTENDING, grabExt = 0f
                        )
                        _state.value = _state.value.copy(calcs = updated)
                    }
                }
            }
        }
    }

    fun clear() { scope.cancel() }
}