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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.iptv.player.data.EpgProgram
import com.iptv.player.data.LiveCategory
import com.iptv.player.data.LiveChannel

@Composable
fun LiveTvScreen(
    categories: List<LiveCategory>,
    favoriteIds: Set<String>,
    loading: Boolean,
    errorMessage: String?,
    onLoadEpg: suspend (String) -> List<EpgProgram>,
    onToggleFavorite: (LiveChannel) -> Unit,
    onPlayChannel: (LiveChannel) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedCategory by remember(categories) { mutableStateOf(categories.firstOrNull()) }
    var selectedChannel by remember(selectedCategory) {
        mutableStateOf(selectedCategory?.channels?.firstOrNull())
    }
    var epgPrograms by remember { mutableStateOf<List<EpgProgram>>(emptyList()) }

    LaunchedEffect(selectedChannel?.id) {
        val ch = selectedChannel ?: return@LaunchedEffect
        epgPrograms = runCatching { onLoadEpg(ch.epgId ?: ch.id) }.getOrDefault(emptyList())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F1C))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TV ao Vivo",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Button(onClick = onBack) {
                Text("Voltar")
            }
        }

        if (loading) {
            Text("Carregando canais...", color = Color(0xFF9CA3AF))
            return@Column
        }

        if (!errorMessage.isNullOrBlank()) {
            Text(errorMessage, color = Color(0xFFF87171))
            return@Column
        }

        if (categories.isEmpty()) {
            Text("Nenhum canal disponível na lista configurada.", color = Color(0xFF9CA3AF))
            return@Column
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Categorias
            LazyColumn(
                modifier = Modifier
                    .weight(0.28f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories, key = { it.id }) { category ->
                    val isSelected = selectedCategory?.id == category.id
                    FocusableListRow(
                        title = category.name,
                        subtitle = "${category.channels.size} canais",
                        selected = isSelected,
                        onClick = { selectedCategory = category }
                    )
                }
            }

            // Canais
            LazyColumn(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val channels = selectedCategory?.channels.orEmpty()
                items(channels, key = { it.id }) { channel ->
                    val isFav = favoriteIds.contains(channel.id)
                    FocusableListRow(
                        title = channel.name + if (isFav) " ★" else "",
                        subtitle = "Tocar agora",
                        selected = selectedChannel?.id == channel.id,
                        onClick = {
                            selectedChannel = channel
                            onPlayChannel(channel)
                        }
                    )
                }
            }

            // Guia EPG e Ações do Canal
            Column(
                modifier = Modifier
                    .weight(0.30f)
                    .fillMaxHeight()
                    .background(Color(0xFF141B2D), RoundedCornerShape(12.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = selectedChannel?.name ?: "Selecione um canal",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                selectedChannel?.let { channel ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onPlayChannel(channel) }) {
                            Text("Assistir")
                        }
                        Button(onClick = { onToggleFavorite(channel) }) {
                            Text(if (favoriteIds.contains(channel.id)) "Desfavoritar" else "Favoritar")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Programação (EPG)",
                    color = Color(0xFF93C5FD),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (epgPrograms.isEmpty()) {
                    Text("Sem informações de programação.", color = Color(0xFF9CA3AF), fontSize = 13.sp)
                } else {
                    epgPrograms.take(4).forEach { prog ->
                        Text(
                            text = "• ${prog.title}",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (prog.description.isNotBlank()) {
                            Text(
                                text = prog.description,
                                color = Color(0xFF9CA3AF),
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusableListRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = when {
            focused -> Color(0xFF1E3A8A)
            selected -> Color(0xFF1F2A44)
            else -> Color(0xFF161E31)
        },
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = if (focused) Color.White else Color(0xFF28354E)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = Color(0xFF9CA3AF), fontSize = 12.sp)
        }
    }
}
