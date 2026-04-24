package com.escom.party

import com.escom.party.minigames.hungry_calculators.HungryCalculatorsScreen
import com.escom.party.minigames.fast_fourier_run.FastFourierRunScreen
import com.escom.party.game.GameSession
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.escom.party.board.BoardScreen
import com.escom.party.minigames.compilador_dice.CompiladordiceScreen
import com.escom.party.ui.screens.DebugBlitzScreen
import com.escom.party.ui.screens.LobbyMode
import com.escom.party.ui.screens.LobbyScreen
import com.escom.party.ui.screens.PullRequestScreen
import com.escom.party.ui.screens.SettingsScreen
import com.escom.party.ui.screens.WelcomeScreen
import com.escom.party.ui.theme.ESCOMColors
import com.escom.party.ui.theme.ESCOMPartyTheme

/**
 * Activity principal de ESCOM Party.
 *
 * Configura el NavHost con todas las rutas del juego.
 *
 * Flujo de navegación:
 *   welcome → lobby/{mode} → tablero → minijuegos → tablero → ...
 *   welcome → settings
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ESCOMPartyTheme {
                Surface(
                    modifier = Modifier.background(ESCOMColors.BackgroundDark)
                ) {
                    val navController = rememberNavController()

                    NavHost(
                        navController    = navController,
                        startDestination = "welcome"
                    ) {
                        // ── Bienvenida ─────────────────────────────────────
                        composable("welcome") {
                            WelcomeScreen(navController)
                        }

                        // ── Configuración ──────────────────────────────────
                        composable("settings") {
                            SettingsScreen(navController)
                        }

                        // ── Lobby con modo dinámico en la ruta ─────────────
                        // URL ejemplo: "lobby/local", "lobby/bluetooth"
                        composable(
                            route     = "lobby/{mode}",
                            arguments = listOf(
                                navArgument("mode") { type = NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val modeStr = backStackEntry.arguments
                                ?.getString("mode") ?: "local"
                            val mode = when (modeStr) {
                                "bluetooth" -> LobbyMode.BLUETOOTH
                                "wifi"      -> LobbyMode.WIFI
                                else        -> LobbyMode.LOCAL
                            }
                            LobbyScreen(navController, mode)
                        }

                        // ── Tablero principal ──────────────────────────────
                        composable("tablero") {
                            BoardScreen(navController)
                        }

                        // ── Minijuegos ─────────────────────────────────────
                        composable("compilador_dice") {
                            CompiladordiceScreen(navController)
                        }

                        composable("fast_fourier_run") {
                            FastFourierRunScreen(navController)
                        }

                        composable("hungry_calculators") {
                            HungryCalculatorsScreen(navController)
                        }

                        composable("debug_blitz") {
                            DebugBlitzScreen(
                                navController = navController,
                                onFinished = { outcome ->
                                    GameSession.onMinigameFinished?.invoke(outcome)
                                    GameSession.onMinigameFinished = null
                                }
                            )
                        }

                        composable("pull_request") {
                            PullRequestScreen(
                                navController = navController,
                                onFinished = { outcome ->
                                    GameSession.onMinigameFinished?.invoke(outcome)
                                    GameSession.onMinigameFinished = null
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}