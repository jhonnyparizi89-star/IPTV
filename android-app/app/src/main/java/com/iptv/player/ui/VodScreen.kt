package com.iptv.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iptv.player.data.ProgressItem
import com.iptv.player.data.VodItem

@Composable
fun VodScreen(
    title: String,
    items: List<VodItem>,
    progressMap: Map<String, ProgressItem>,
    loading: Boolean,
    errorMessage: String?,
    onPlayItem: (VodItem, Long) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F1C))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Button(onClick = onBack) {
                Text("Voltar")
            }
        }

        if (loading) {
            Text("Carregando catálogo...", color = Color(0xFF9CA3AF))
            return@Column
        }

        if (!errorMessage.isNullOrBlank()) {
            Text(errorMessage, color = Color(0xFFF87171))
            return@Column
        }

        if (items.isEmpty()) {
            Text("Nenhum título encontrado nesta seção.", color = Color(0xFF9CA3AF))
            return@Column
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 210.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(items, key = { it.id }) { item ->
                val saved = progressMap[item.id]
                val resumeMs = saved?.positionMs ?: 0L
                VodCard(
                    item = item,
                    resumeMs = resumeMs,
                    onClick = { onPlayItem(item, resumeMs) }
                )
            }
        }
    }
}

@Composable
private fun VodCard(
    item: VodItem,
    resumeMs: Long,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (focused) Color(0xFF1F2A44) else Color(0xFF161E31),
        border = BorderStroke(
            width = if (focused) 2.5.dp else 1.dp,
            color = if (focused) Color(0xFF60A5FA) else Color(0xFF28354E)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = item.category.uppercase(),
                    color = Color(0xFF93C5FD),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2
                )
            }

            Text(
                text = if (resumeMs > 5000L) "Continuar de ${resumeMs / 1000}s" else "Assistir do início",
                color = if (resumeMs > 5000L) Color(0xFF34D399) else Color(0xFF9CA3AF),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
