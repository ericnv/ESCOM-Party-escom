package com.escom.party

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.escom.party.minigames.compilador_dice.CompiladordiceScreen
import com.escom.party.ui.screens.DebugBlitzScreen
import com.escom.party.ui.screens.LobbyScreen
import com.escom.party.ui.screens.MenuScreen
import com.escom.party.ui.screens.PullRequestScreen
import com.escom.party.ui.theme.ESCOMColors
import com.escom.party.ui.theme.ESCOMPartyTheme

/**
 * Activity principal de ESCOM Party.
 * 
 * Configura:
 * - El tema personalizado
 * - El NavHost con todas las rutas del juego
 * - La navegación entre pantallas
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ESCOMPartyTheme {
                // Configurar surface de fondo
                Surface(
                    modifier = Modifier.background(ESCOMColors.BackgroundDark)
                ) {
                    // NavHost principal con todas las rutas
                    val navController = rememberNavController()

                    NavHost(
                        navController = navController,
                        startDestination = "menu"
                    ) {
                        // Pantalla de menú principal
                        composable("menu") {
                            MenuScreen(navController)
                        }

                        // Sala de espera multijugador
                        composable("lobby") {
                            LobbyScreen(navController)
                        }

                        // Minijuegos
                        composable("compilador_dice") {
                            CompiladordiceScreen(navController)
                        }

                        composable("debug_blitz") {
                            DebugBlitzScreen(navController)
                        }

                        composable("pull_request") {
                            PullRequestScreen(navController)
                        }
                    }
                }
            }
        }
    }
}
