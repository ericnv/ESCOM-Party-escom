package com.escom.party.board

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.escom.party.game.GameSession
import com.escom.party.minigames.MinigameRegistry
import com.escom.party.model.*
import com.escom.party.network.MultiplayerManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlin.math.abs
import kotlin.random.Random

class BoardViewModel(
    private val players: List<Player>,
    private val multiplayerManager: MultiplayerManager
) : ViewModel() {

    private val _state = MutableStateFlow(
        BoardState(
            cells  = generateCells(),
            tokens = players.map { PlayerToken(player = it) }
        )
    )
    val state: StateFlow<BoardState> = _state.asStateFlow()

    // ── Tirar dado ────────────────────────────────────────────────────────────

    fun rollDice() {
        val s = _state.value
        if (s.phase != BoardPhase.WAITING_ROLL) return

        val currentToken = s.tokens[s.currentPlayerIndex]

        if (s.skippedPlayers.contains(currentToken.player.id)) {
            _state.value = s.copy(skippedPlayers = s.skippedPlayers - currentToken.player.id)
            nextTurn()
            return
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(phase = BoardPhase.ROLLING)
            repeat(14) {
                _state.value = _state.value.copy(diceValue = Random.nextInt(1, 7))
                delay(55L)
            }
            val resultado = Random.nextInt(1, 7)
            _state.value = _state.value.copy(diceValue = resultado, phase = BoardPhase.MOVING)
            delay(350L)
            moveCurrentPlayer(resultado)
        }
    }

    // ── Movimiento ────────────────────────────────────────────────────────────

    private suspend fun moveCurrentPlayer(steps: Int) {
        val totalCells = _state.value.cells.size
        val playerIdx  = _state.value.currentPlayerIndex

        repeat(steps) {
            delay(270L)
            val token     = _state.value.tokens[playerIdx]
            val newIndex  = minOf(token.cellIndex + 1, totalCells - 1)
            val newTokens = _state.value.tokens.toMutableList().apply {
                this[playerIdx] = token.copy(cellIndex = newIndex)
            }
            _state.value = _state.value.copy(tokens = newTokens)

            if (newIndex >= totalCells - 1) {
                endGame(_state.value.tokens[playerIdx].player)
                return
            }
        }
        applyCellEffect()
    }

    // ── Efectos de casillas ───────────────────────────────────────────────────

    private fun applyCellEffect() {
        val playerIdx    = _state.value.currentPlayerIndex
        val currentToken = _state.value.tokens[playerIdx]
        val cell         = _state.value.cells[currentToken.cellIndex]

        if (cell.type == CellType.EXTRAORDINARIO) {
            val available = MinigameRegistry.availableMinigames()
            if (available.isEmpty()) { nextTurn(); return }
            _state.value = _state.value.copy(
                phase           = BoardPhase.MINIGAME_TRIGGERED,
                pendingMinigame = available.random()
            )
            return
        }

        val effect: CellEffect? = when (cell.type) {
            CellType.SAES -> if (Random.nextBoolean()) {
                CellEffect(CellType.SAES, "🖥️  SAES",
                    "¡Inscripción temprana!\nAvanzas 3 casillas.", spacesChange = 3)
            } else {
                CellEffect(CellType.SAES, "🖥️  SAES",
                    "Error 500: servidor caído.\nPierdes el próximo turno.", skipTurn = true)
            }
            CellType.CAFETERIA -> CellEffect(CellType.CAFETERIA, "☕  Cafetería",
                "¡Buen café del súper!\nGanas 5 créditos académicos.", creditsChange = 5)
            CellType.OBSTACULO -> CellEffect(CellType.OBSTACULO, "🚧  Obstáculo",
                "¡Manifestación en los pasillos!\nRetrocedes 2 casillas.", spacesChange = -2)
            else -> null
        }

        if (effect != null) {
            _state.value = _state.value.copy(phase = BoardPhase.CELL_EFFECT, currentEffect = effect)
        } else {
            nextTurn()
        }
    }

    fun onMinigameLaunched() {
        GameSession.onMinigameFinished = { outcome -> applyMinigameOutcome(outcome) }
        _state.value = _state.value.copy(pendingMinigame = null)
    }

    fun applyMinigameOutcome(outcome: MinigameOutcome) {
        val updatedTokens = _state.value.tokens.toMutableList()
        outcome.rankings.forEachIndexed { rank, playerId ->
            val idx = updatedTokens.indexOfFirst { it.player.id == playerId }
            if (idx >= 0) {
                val credits = MinigameRewards.creditsForRank(rank)
                updatedTokens[idx] = updatedTokens[idx].copy(
                    credits = updatedTokens[idx].credits + credits
                )
            }
        }
        _state.value = _state.value.copy(tokens = updatedTokens)
        nextTurn()
    }

    fun dismissEffect() {
        val effect = _state.value.currentEffect ?: run { nextTurn(); return }
        val idx    = _state.value.currentPlayerIndex
        val token  = _state.value.tokens[idx]

        when {
            effect.spacesChange != 0 -> {
                viewModelScope.launch {
                    applySpaces(effect.spacesChange)
                    _state.value = _state.value.copy(currentEffect = null)
                    nextTurn()
                }
            }
            effect.creditsChange != 0 -> {
                val updated = _state.value.tokens.toMutableList().apply {
                    this[idx] = token.copy(credits = token.credits + effect.creditsChange)
                }
                _state.value = _state.value.copy(tokens = updated, currentEffect = null)
                nextTurn()
            }
            effect.skipTurn -> {
                _state.value = _state.value.copy(
                    skippedPlayers = _state.value.skippedPlayers + token.player.id,
                    currentEffect  = null
                )
                nextTurn()
            }
            else -> {
                _state.value = _state.value.copy(currentEffect = null)
                nextTurn()
            }
        }
    }

    // ── Utilidades ────────────────────────────────────────────────────────────

    private suspend fun applySpaces(spaces: Int) {
        val totalCells = _state.value.cells.size
        val idx        = _state.value.currentPlayerIndex
        repeat(abs(spaces)) {
            delay(220L)
            val token    = _state.value.tokens[idx]
            val newIndex = (token.cellIndex + if (spaces > 0) 1 else -1).coerceIn(0, totalCells - 1)
            val updated  = _state.value.tokens.toMutableList().apply {
                this[idx] = token.copy(cellIndex = newIndex)
            }
            _state.value = _state.value.copy(tokens = updated)
        }
    }

    private fun nextTurn() {
        val next = (_state.value.currentPlayerIndex + 1) % _state.value.tokens.size
        _state.value = _state.value.copy(
            currentPlayerIndex = next,
            phase              = BoardPhase.WAITING_ROLL,
            currentEffect      = null,
            pendingMinigame    = null
        )
    }

    private fun endGame(winner: Player) {
        viewModelScope.cancel()
        _state.value = _state.value.copy(phase = BoardPhase.GAME_OVER, winner = winner)
    }

    // ── Generación del tablero ────────────────────────────────────────────────

    private fun generateCells(): List<BoardCell> {
        val types = listOf(
            CellType.START,          CellType.NORMAL,         CellType.SAES,
            CellType.NORMAL,         CellType.CAFETERIA,      CellType.NORMAL,
            CellType.EXTRAORDINARIO, CellType.NORMAL,         CellType.SAES,
            CellType.NORMAL,         CellType.OBSTACULO,      CellType.NORMAL,
            CellType.CAFETERIA,      CellType.NORMAL,         CellType.SAES,
            CellType.NORMAL,         CellType.EXTRAORDINARIO, CellType.NORMAL,
            CellType.CAFETERIA,      CellType.NORMAL,         CellType.OBSTACULO,
            CellType.NORMAL,         CellType.SAES,           CellType.NORMAL,
            CellType.EXTRAORDINARIO, CellType.NORMAL,         CellType.OBSTACULO,
            CellType.NORMAL,         CellType.CAFETERIA,      CellType.NORMAL,
            CellType.SAES,           CellType.EXTRAORDINARIO, CellType.NORMAL,
            CellType.META
        )
        return generatePositions().mapIndexed { i, (x, y) ->
            BoardCell(index = i, type = types.getOrElse(i) { CellType.NORMAL }, x = x, y = y)
        }
    }

    private fun generatePositions(): List<Pair<Float, Float>> {
        val list = mutableListOf<Pair<Float, Float>>()
        val step = 0.12f
        for (i in 0..7) list.add(0.05f + i * step to 0.88f)
        list.add(0.89f to 0.74f)
        for (i in 0..7) list.add(0.89f - i * step to 0.63f)
        list.add(0.05f to 0.50f)
        for (i in 0..7) list.add(0.05f + i * step to 0.38f)
        list.add(0.89f to 0.25f)
        for (i in 0..6) list.add(0.89f - i * step to 0.12f)
        return list
    }
}

// ── Factory ───────────────────────────────────────────────────────────────────

class BoardViewModelFactory(
    private val players: List<Player>,
    private val multiplayerManager: MultiplayerManager
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        BoardViewModel(players, multiplayerManager) as T
}