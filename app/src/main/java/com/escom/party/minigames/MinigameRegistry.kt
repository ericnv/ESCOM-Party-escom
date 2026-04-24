package com.escom.party.minigames

enum class MinigameId(val displayName: String, val description: String) {
    COMPILADOR_DICE(
        displayName = "El Compilador Dice",
        description = "Repite la secuencia de colores sin equivocarte"
    ),
    FAST_FOURIER_RUN(
        displayName = "Fast Fourier Run",
        description = "Salta los obstáculos que siguen ondas de señales"
    ),
    HUNGRY_CALCULATORS(
        displayName = "Hungry Calculators",
        description = "Captura bits para formar bytes de alto valor"
    ),
    DEBUG_BLITZ(
        displayName = "Debug Blitz",
        description = "Toca los bugs antes de que se acabe el tiempo"
    ),
    PULL_REQUEST_WARS(
        displayName = "Pull Request Wars",
        description = "Jala la barra hacia tu lado presionando COMMIT"
    )
}

object MinigameRegistry {

    fun route(id: MinigameId): String = when (id) {
        MinigameId.COMPILADOR_DICE     -> "compilador_dice"
        MinigameId.FAST_FOURIER_RUN    -> "fast_fourier_run"
        MinigameId.HUNGRY_CALCULATORS  -> "hungry_calculators"
        MinigameId.DEBUG_BLITZ         -> "debug_blitz"
        MinigameId.PULL_REQUEST_WARS   -> "pull_request"
    }

    fun isImplemented(id: MinigameId): Boolean = when (id) {
        MinigameId.COMPILADOR_DICE     -> true
        MinigameId.FAST_FOURIER_RUN    -> true
        MinigameId.HUNGRY_CALCULATORS  -> true
        MinigameId.DEBUG_BLITZ         -> false
        MinigameId.PULL_REQUEST_WARS   -> false
    }

    fun availableMinigames(): List<MinigameId> =
        MinigameId.values().filter { isImplemented(it) }

    fun randomAvailable(): MinigameId =
        availableMinigames().random()
}