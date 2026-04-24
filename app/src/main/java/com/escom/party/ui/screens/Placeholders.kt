package com.escom.party.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.escom.party.model.MinigameOutcome
import com.escom.party.ui.theme.ESCOMColors

/**
 * Esqueleto base para minijuegos aún no implementados.
 *
 * Cualquier compañero que vaya a desarrollar un minijuego debe:
 *   1. Crear su carpeta en minigames/mi_juego/
 *   2. Crear MiJuegoViewModel.kt con la lógica
 *   3. Crear MiJuegoScreen.kt con la UI
 *   4. Registrar en MinigameRegistry.isImplemented() = true
 *   5. Reemplazar la llamada al placeholder en MainActivity
 *
 * Todos los minijuegos deben terminar llamando a onFinished(outcome)
 * con la lista de rankings de los jugadores.
 */

@Composable
fun DebugBlitzScreen(
    navController: NavController,
    onFinished: (MinigameOutcome) -> Unit
) {
    PlaceholderMinigameScreen(
        title       = "Debug Blitz",
        description = "Toca los bugs antes de que se acabe el tiempo",
        emoji       = "🐛",
        onSimulateEnd = {
            // Simula que terminó el minijuego con un ranking ficticio
            onFinished(MinigameOutcome(rankings = emptyList()))
            navController.popBackStack()
        },
        onCancel = { navController.popBackStack() }
    )
}

@Composable
fun PullRequestScreen(
    navController: NavController,
    onFinished: (MinigameOutcome) -> Unit
) {
    PlaceholderMinigameScreen(
        title       = "Pull Request Wars",
        description = "Jala la barra hacia tu lado presionando COMMIT",
        emoji       = "⚔️",
        onSimulateEnd = {
            onFinished(MinigameOutcome(rankings = emptyList()))
            navController.popBackStack()
        },
        onCancel = { navController.popBackStack() }
    )
}

/**
 * UI común del placeholder. Muestra el nombre del juego,
 * su descripción, y dos botones: simular fin o cancelar.
 */
@Composable
private fun PlaceholderMinigameScreen(
    title: String,
    description: String,
    emoji: String,
    onSimulateEnd: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ESCOMColors.BackgroundDark)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = emoji, fontSize = 64.sp)

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text       = title,
            fontSize   = 32.sp,
            fontWeight = FontWeight.Bold,
            color      = ESCOMColors.Primary,
            textAlign  = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text      = description,
            fontSize  = 14.sp,
            color     = ESCOMColors.TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Bandera visual de "en construcción"
        Text(
            text       = "EN DESARROLLO",
            fontSize   = 10.sp,
            fontWeight = FontWeight.Bold,
            color      = ESCOMColors.Accent,
            modifier   = Modifier
                .background(ESCOMColors.Accent.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(40.dp))

        // Botón de simular final (útil para probar el flujo del tablero)
        Button(
            onClick  = onSimulateEnd,
            modifier = Modifier.fillMaxWidth(),
            colors   = ButtonDefaults.buttonColors(
                containerColor = ESCOMColors.Secondary,
                contentColor   = ESCOMColors.BackgroundDark
            ),
            shape    = RoundedCornerShape(12.dp)
        ) {
            Text(
                text       = "Simular fin de minijuego",
                fontSize   = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier   = Modifier.padding(vertical = 10.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick  = onCancel,
            modifier = Modifier.fillMaxWidth(),
            colors   = ButtonDefaults.buttonColors(
                containerColor = ESCOMColors.SurfaceDark,
                contentColor   = Color.White
            ),
            shape    = RoundedCornerShape(12.dp)
        ) {
            Text(
                text       = "Volver al tablero",
                fontSize   = 14.sp,
                fontWeight = FontWeight.Normal,
                modifier   = Modifier.padding(vertical = 8.dp)
            )
        }
    }
}