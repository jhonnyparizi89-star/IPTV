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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iptv.player.data.EpisodeItem
import com.iptv.player.data.ProgressItem
import com.iptv.player.data.SeriesDetailResponse
import com.iptv.player.data.SeriesSummary
import kotlinx.coroutines.launch

@Composable
fun SeriesScreen(
    seriesList: List<SeriesSummary>,
    progressMap: Map<String, ProgressItem>,
    loading: Boolean,
    errorMessage: String?,
    onLoadSeriesDetail: suspend (String) -> SeriesDetailResponse,
    onPlayEpisode: (EpisodeItem, Long) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedDetail by remember { mutableStateOf<SeriesDetailResponse?>(null) }
    var selectedSeasonNumber by remember(selectedDetail) {
        mutableStateOf(selectedDetail?.seasons?.firstOrNull()?.number)
    }
    var detailLoading by remember { mutableStateOf(false) }
    var detailError by remember { mutableStateOf<String?>(null) }

    fun handleBack() {
        if (selectedDetail != null) {
            selectedDetail = null
            detailError = null
        } else {
            onBack()
        }
    }

    BackHandler { handleBack() }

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
                text = selectedDetail?.title ?: "Séries",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Button(onClick = { handleBack() }) {
                Text("Voltar")
            }
        }

        if (loading || detailLoading) {
            Text("Carregando séries...", color = Color(0xFF9CA3AF))
            return@Column
        }

        val activeError = detailError ?: errorMessage
        if (!activeError.isNullOrBlank()) {
            Text(activeError, color = Color(0xFFF87171))
            return@Column
        }

        val detail = selectedDetail
        if (detail == null) {
            if (seriesList.isEmpty()) {
                Text("Nenhuma série disponível na fonte vinculada.", color = Color(0xFF9CA3AF))
                return@Column
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 210.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(seriesList, key = { it.id }) { series ->
                    SeriesCard(
                        series = series,
                        onClick = {
                            detailLoading = true
                            detailError = null
                            scope.launch {
                                runCatching { onLoadSeriesDetail(series.id) }
                                    .onSuccess { res ->
                                        selectedDetail = res
                                        selectedSeasonNumber = res.seasons.firstOrNull()?.number
                                    }
                                    .onFailure { err -> detailError = err.message }
                                detailLoading = false
                            }
                        }
                    )
                }
            }
        } else {
            val seasons = detail.seasons
            val activeSeason = seasons.find { it.number == selectedSeasonNumber } ?: seasons.firstOrNull()

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Temporadas
                LazyColumn(
                    modifier = Modifier
                        .weight(0.28f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(seasons, key = { it.number }) { season ->
                        SeriesRowItem(
                            title = "Temporada ${season.number}",
                            subtitle = "${season.episodes.size} episódios",
                            selected = activeSeason?.number == season.number,
                            onClick = { selectedSeasonNumber = season.number }
                        )
                    }
                }

                // Episódios
                LazyColumn(
                    modifier = Modifier
                        .weight(0.72f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val episodes = activeSeason?.episodes.orEmpty()
                    items(episodes, key = { it.id }) { ep ->
                        val resumeMs = progressMap[ep.id]?.positionMs ?: 0L
                        SeriesRowItem(
                            title = "${ep.episodeNumber}. ${ep.title}",
                            subtitle = if (resumeMs > 5000L) "Continuar de ${resumeMs / 1000}s" else "Assistir episódio",
                            selected = false,
                            onClick = { onPlayEpisode(ep, resumeMs) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeriesCard(series: SeriesSummary, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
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
            Text(
                text = series.category.uppercase(),
                color = Color(0xFF34D399),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = series.title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2
            )
            Text(
                text = "Ver temporadas",
                color = Color(0xFF9CA3AF),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun SeriesRowItem(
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
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, color = Color(0xFF9CA3AF), fontSize = 12.sp)
        }
    }
}
