package com.iptv.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PairingScreen(
    deviceId: String,
    pairingCode: String?,
    status: String,
    errorMessage: String?,
    isTv: Boolean,
    onRefreshStatus: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F1117)),
        color = Color(0xFF0F1117)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isTv) 48.dp else 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isTv) "Ativação na TV Box" else "Ativação no Celular",
                color = Color.White,
                fontSize = if (isTv) 32.sp else 24.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Informe o código abaixo no Painel Web para liberar este aparelho.",
                color = Color(0xFF9CA3AF),
                style = MaterialTheme.typography.bodyLarge
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = pairingCode ?: "------",
                color = Color(0xFF60A5FA),
                fontSize = if (isTv) 52.sp else 40.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 6.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Device ID: $deviceId | Status: $status",
                color = Color(0xFF9CA3AF),
                style = MaterialTheme.typography.bodyMedium
            )

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errorMessage,
                    color = Color(0xFFF87171),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onRefreshStatus) {
                    Text(text = "Verificar Ativação")
                }
                OutlinedButton(onClick = onOpenSettings) {
                    Text(text = "Configurar Servidor")
                }
            }
        }
    }
}
