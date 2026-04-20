package com.escom.party.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.escom.party.ui.theme.ESCOMColors

/**
 * Pantalla de menú principal de ESCOM Party.
 * 
 * Muestra:
 * - Título grande "ESCOM PARTY" en rojo
 * - Subtítulo en cyan
 * - 3 botones para cada minijuego
 * - 1 botón para acceder al multijugador
 */
@Composable
fun MenuScreen(navController: NavController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ESCOMColors.BackgroundDark)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Espaciador superior
        Column(
            modifier = Modifier.weight(0.3f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Título principal
            Text(
                text = "ESCOM",
                fontSize = 54.sp,
                fontWeight = FontWeight.Black,
                color = ESCOMColors.Primary
            )
            Text(
                text = "PARTY",
                fontSize = 54.sp,
                fontWeight = FontWeight.Black,
                color = ESCOMColors.Primary
            )

            // Subtítulo
            Text(
                text = "El juego de mesa de la carrera",
                fontSize = 16.sp,
                color = ESCOMColors.Secondary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // Botones de minijuegos
        Column(
            modifier = Modifier
                .weight(0.6f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MenuButton(
                text = "El Compilador Dice",
                onClick = { navController.navigate("compilador_dice") }
            )

            MenuButton(
                text = "Debug Blitz",
                onClick = { navController.navigate("debug_blitz") }
            )

            MenuButton(
                text = "Pull Request",
                onClick = { navController.navigate("pull_request") }
            )

            // Botón especial para multijugador
            Button(
                onClick = { navController.navigate("lobby") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ESCOMColors.Secondary,
                    contentColor = ESCOMColors.BackgroundDark
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "MULTIJUGADOR",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        }

        // Espaciador inferior
        Column(modifier = Modifier.weight(0.1f)) {}
    }
}

/**
 * Composable auxiliar para botones de minijuegos en el menú.
 */
@Composable
private fun MenuButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = ESCOMColors.Primary,
            contentColor = Color.White
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = text,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 12.dp)
        )
    }
}
