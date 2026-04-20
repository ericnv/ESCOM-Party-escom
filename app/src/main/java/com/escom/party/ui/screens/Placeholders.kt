package com.escom.party.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.escom.party.ui.theme.ESCOMColors

/**
 * Pantalla placeholder para Debug Blitz.
 * Se implementará en versión futura.
 */
@Composable
fun DebugBlitzScreen(navController: NavController) {
    PlaceholderMinigameScreen(
        title = "Debug Blitz",
        description = "Minijuego próximamente",
        onBack = { navController.popBackStack() }
    )
}

/**
 * Pantalla placeholder para Pull Request.
 * Se implementará en versión futura.
 */
@Composable
fun PullRequestScreen(navController: NavController) {
    PlaceholderMinigameScreen(
        title = "Pull Request",
        description = "Minijuego próximamente",
        onBack = { navController.popBackStack() }
    )
}

/**
 * Composable auxiliar que muestra un placeholder para minijuegos no implementados.
 */
@Composable
private fun PlaceholderMinigameScreen(
    title: String,
    description: String,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ESCOMColors.BackgroundDark),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = ESCOMColors.Primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = description,
            fontSize = 18.sp,
            color = ESCOMColors.TextSecondary
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(
                containerColor = ESCOMColors.Secondary,
                contentColor = ESCOMColors.BackgroundDark
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "Volver",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 24.dp)
            )
        }
    }
}
