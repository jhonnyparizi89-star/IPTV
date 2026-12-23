package com.iptv.player.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iptv.player.data.AppConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DashboardSection {
    LIVE_TV,
    MOVIES,
    SERIES,
    SPORTS,
    FAVORITES,
    SETTINGS,
    RELOAD,
    ACCOUNT
}

@Composable
fun HomeScreen(
    brandConfig: AppConfig,
    userName: String,
    playlistName: String,
    onSelectSection: (DashboardSection) -> Unit
) {
    val bgBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF0A0F1C), Color(0xFF121A2B), Color(0xFF0B101B))
    )
    val dateLabel = remember {
        SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale("pt", "BR")).format(Date())
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .padding(20.dp)
    ) {
        val isWide = maxWidth >= 640.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar (Logo central/esquerda + data + status do usuário)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = userName,
                        color = Color(0xFFE5E7EB),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = playlistName,
                        color = Color(0xFF9CA3AF),
                        fontSize = 12.sp
                    )
                }

                Text(
                    text = brandConfig.brandName,
                    color = Color(0xFF60A5FA),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                )

                Text(
                    text = dateLabel,
                    color = Color(0xFF9CA3AF),
                    fontSize = 13.sp
                )
            }

            if (isWide) {
                // Layout TV Box / Tablet (Tema 2 da imagem)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Coluna Esquerda: Card grande TV ao Vivo
                    DashboardTile(
                        title = "TV ao Vivo",
                        subtitle = "Canais & Guia EPG",
                        iconText = "TV",
                        accent = Color(0xFF2563EB),
                        modifier = Modifier
                            .weight(0.28f)
                            .fillMaxHeight(),
                        onClick = { onSelectSection(DashboardSection.LIVE_TV) }
                    )

                    // Coluna Central: Grade 2x2 (Filmes, Séries, Futebol, Favoritos)
                    Column(
                        modifier = Modifier
                            .weight(0.38f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            DashboardTile(
                                title = "Filmes",
                                subtitle = "Catálogo VOD",
                                iconText = "VOD",
                                accent = Color(0xFF7C3AED),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = { onSelectSection(DashboardSection.MOVIES) }
                            )
                            DashboardTile(
                                title = "Séries",
                                subtitle = "Episódios",
                                iconText = "SER",
                                accent = Color(0xFF059669),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = { onSelectSection(DashboardSection.SERIES) }
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            DashboardTile(
                                title = "Esportes",
                                subtitle = "Ao Vivo & Jogos",
                                iconText = "ESP",
                                accent = Color(0xFFD97706),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = { onSelectSection(DashboardSection.SPORTS) }
                            )
                            DashboardTile(
                                title = "Favoritos",
                                subtitle = "Retomar & Lista",
                                iconText = "FAV",
                                accent = Color(0xFFDB2777),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = { onSelectSection(DashboardSection.FAVORITES) }
                            )
                        }
                    }

                    // Coluna Direita: Banner Destaque (485x345) + Ações Rápidas
                    Column(
                        modifier = Modifier
                            .weight(0.34f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        BannerCard(
                            title = brandConfig.bannerTitle,
                            subtitle = "Destaques da Programação",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            onClick = { onSelectSection(DashboardSection.MOVIES) }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CompactActionButton(
                                label = "Atualizar",
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectSection(DashboardSection.RELOAD) }
                            )
                            CompactActionButton(
                                label = "Conta",
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectSection(DashboardSection.ACCOUNT) }
                            )
                            CompactActionButton(
                                label = "Ajustes",
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectSection(DashboardSection.SETTINGS) }
                            )
                        }
                    }
                }
            } else {
                // Layout Mobile (Toque em tela vertical)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BannerCard(
                        title = brandConfig.bannerTitle,
                        subtitle = "Destaques da Programação",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(485f / 260f),
                        onClick = { onSelectSection(DashboardSection.MOVIES) }
                    )

                    DashboardTile(
                        title = "TV ao Vivo",
                        subtitle = "Canais & Guia EPG",
                        iconText = "TV",
                        accent = Color(0xFF2563EB),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        onClick = { onSelectSection(DashboardSection.LIVE_TV) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DashboardTile(
                            title = "Filmes",
                            subtitle = "Catálogo VOD",
                            iconText = "VOD",
                            accent = Color(0xFF7C3AED),
                            modifier = Modifier
                                .weight(1f)
                                .height(110.dp),
                            onClick = { onSelectSection(DashboardSection.MOVIES) }
                        )
                        DashboardTile(
                            title = "Séries",
                            subtitle = "Episódios",
                            iconText = "SER",
                            accent = Color(0xFF059669),
                            modifier = Modifier
                                .weight(1f)
                                .height(110.dp),
                            onClick = { onSelectSection(DashboardSection.SERIES) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DashboardTile(
                            title = "Esportes",
                            subtitle = "Jogos",
                            iconText = "ESP",
                            accent = Color(0xFFD97706),
                            modifier = Modifier
                                .weight(1f)
                                .height(100.dp),
                            onClick = { onSelectSection(DashboardSection.SPORTS) }
                        )
                        DashboardTile(
                            title = "Favoritos",
                            subtitle = "Retomar",
                            iconText = "FAV",
                            accent = Color(0xFFDB2777),
                            modifier = Modifier
                                .weight(1f)
                                .height(100.dp),
                            onClick = { onSelectSection(DashboardSection.FAVORITES) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CompactActionButton(
                            label = "Atualizar",
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectSection(DashboardSection.RELOAD) }
                        )
                        CompactActionButton(
                            label = "Conta",
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectSection(DashboardSection.ACCOUNT) }
                        )
                        CompactActionButton(
                            label = "Ajustes",
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectSection(DashboardSection.SETTINGS) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardTile(
    title: String,
    subtitle: String,
    iconText: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .scale(if (focused) 1.03f else 1f)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (focused) Color(0xFF1F2A44) else Color(0xFF161E31),
        border = BorderStroke(
            width = if (focused) 2.5.dp else 1.dp,
            color = if (focused) Color(0xFF60A5FA) else Color(0xFF28354E)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .background(accent.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = iconText,
                    color = accent,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = Color(0xFF9CA3AF),
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BannerCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .scale(if (focused) 1.02f else 1f)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF161E31),
        border = BorderStroke(
            width = if (focused) 2.5.dp else 1.dp,
            color = if (focused) Color(0xFF60A5FA) else Color(0xFF28354E)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF1E3A8A), Color(0xFF0F172A))
                    )
                )
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Text(
                    text = "EM DESTAQUE",
                    color = Color(0xFF93C5FD),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = subtitle,
                    color = Color(0xFFD1D5DB),
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun CompactActionButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .height(48.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (focused) Color(0xFF2563EB) else Color(0xFF1A2236),
        border = BorderStroke(1.dp, if (focused) Color.White else Color(0xFF2E3B59))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
