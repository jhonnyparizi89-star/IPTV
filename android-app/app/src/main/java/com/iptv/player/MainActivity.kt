package com.iptv.player

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iptv.player.data.AppConfig
import com.iptv.player.data.DeviceRegisterRequest
import com.iptv.player.data.DeviceStatusResponse
import com.iptv.player.data.LiveCategory
import com.iptv.player.data.PanelApiClient
import com.iptv.player.data.ProgressItem
import com.iptv.player.data.SeriesSummary
import com.iptv.player.data.VodItem
import com.iptv.player.ui.DashboardSection
import com.iptv.player.ui.HomeScreen
import com.iptv.player.ui.LiveTvScreen
import com.iptv.player.ui.PairingScreen
import com.iptv.player.ui.PlayerScreen
import com.iptv.player.ui.SeriesScreen
import com.iptv.player.ui.SettingsScreen
import com.iptv.player.ui.VodScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface AppRoute {
    data object Pairing : AppRoute
    data object Home : AppRoute
    data object LiveTv : AppRoute
    data class Vod(val title: String) : AppRoute
    data object Series : AppRoute
    data object Account : AppRoute
    data object Settings : AppRoute
    data class Player(
        val itemId: String,
        val title: String,
        val streamUrl: String,
        val initialPositionMs: Long,
        val returnTo: AppRoute
    ) : AppRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val isTv = isTelevisionDevice()
        val deviceId = Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID)
            ?: "android-unknown"
        val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
        val prefs = getSharedPreferences("iptv_prefs", Context.MODE_PRIVATE)
        val initialBaseUrl = prefs.getString("panel_base_url", "http://10.0.2.2:3000/api/v1")
            ?: "http://10.0.2.2:3000/api/v1"

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                val scope = rememberCoroutineScope()
                var baseUrl by remember { mutableStateOf(initialBaseUrl) }
                val apiClient = remember(baseUrl) { PanelApiClient(baseUrl) }
                var route by remember { mutableStateOf<AppRoute>(AppRoute.Pairing) }
                var pairingCode by remember { mutableStateOf<String?>(null) }
                var status by remember { mutableStateOf("connecting") }
                var errorMessage by remember { mutableStateOf<String?>(null) }
                var deviceSession by remember { mutableStateOf<DeviceStatusResponse?>(null) }

                var liveCategories by remember { mutableStateOf<List<LiveCategory>>(emptyList()) }
                var vodItems by remember { mutableStateOf<List<VodItem>>(emptyList()) }
                var seriesItems by remember { mutableStateOf<List<SeriesSummary>>(emptyList()) }
                var favoriteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
                var progressMap by remember { mutableStateOf<Map<String, ProgressItem>>(emptyMap()) }
                var catalogLoading by remember { mutableStateOf(false) }
                var catalogError by remember { mutableStateOf<String?>(null) }

                fun loadUserData(token: String) {
                    scope.launch {
                        runCatching { apiClient.getFavorites(token) }
                            .onSuccess { res -> favoriteIds = res.items.map { it.itemId }.toSet() }
                        runCatching { apiClient.getProgress(token) }
                            .onSuccess { res -> progressMap = res.items.associateBy { it.itemId } }
                    }
                }

                fun refreshStatus() {
                    scope.launch {
                        runCatching {
                            apiClient.getDeviceStatus(deviceId)
                        }.onSuccess { res ->
                            pairingCode = res.pairingCode
                            status = res.status
                            errorMessage = null
                            if (res.status == "active" && !res.token.isNullOrBlank()) {
                                deviceSession = res
                                loadUserData(res.token)
                                route = AppRoute.Home
                            }
                        }.onFailure { err ->
                            errorMessage = err.message
                        }
                    }
                }

                fun openLiveTv() {
                    val token = deviceSession?.token ?: return
                    route = AppRoute.LiveTv
                    catalogLoading = true
                    catalogError = null
                    scope.launch {
                        runCatching { apiClient.getLiveCatalog(token) }
                            .onSuccess { liveCategories = it.categories }
                            .onFailure { catalogError = it.message }
                        catalogLoading = false
                    }
                }

                fun openVod(title: String) {
                    val token = deviceSession?.token ?: return
                    route = AppRoute.Vod(title)
                    catalogLoading = true
                    catalogError = null
                    scope.launch {
                        runCatching { apiClient.getVodCatalog(token) }
                            .onSuccess { vodItems = it.items }
                            .onFailure { catalogError = it.message }
                        catalogLoading = false
                    }
                }

                fun openSeries() {
                    val token = deviceSession?.token ?: return
                    route = AppRoute.Series
                    catalogLoading = true
                    catalogError = null
                    scope.launch {
                        runCatching { apiClient.getSeriesCatalog(token) }
                            .onSuccess { seriesItems = it.items }
                            .onFailure { catalogError = it.message }
                        catalogLoading = false
                    }
                }

                LaunchedEffect(baseUrl) {
                    runCatching {
                        apiClient.registerDevice(
                            DeviceRegisterRequest(
                                deviceId = deviceId,
                                deviceName = deviceName,
                                platform = if (isTv) "tv" else "mobile",
                                appVersion = "1.0.0"
                            )
                        )
                    }.onSuccess { res ->
                        pairingCode = res.pairingCode
                        status = res.status
                        errorMessage = null
                        if (res.status == "active") {
                            refreshStatus()
                        }
                    }.onFailure { err ->
                        status = "offline"
                        errorMessage = err.message
                    }
                }

                LaunchedEffect(route, status, baseUrl) {
                    if (route is AppRoute.Pairing && status == "pending") {
                        while (true) {
                            delay(4000L)
                            runCatching { apiClient.getDeviceStatus(deviceId) }
                                .onSuccess { res ->
                                    pairingCode = res.pairingCode
                                    status = res.status
                                    if (res.status == "active" && !res.token.isNullOrBlank()) {
                                        deviceSession = res
                                        loadUserData(res.token)
                                        route = AppRoute.Home
                                    }
                                }
                        }
                    }
                }

                when (val current = route) {
                    is AppRoute.Pairing -> {
                        PairingScreen(
                            deviceId = deviceId,
                            pairingCode = pairingCode,
                            status = status,
                            errorMessage = errorMessage,
                            isTv = isTv,
                            onRefreshStatus = { refreshStatus() },
                            onOpenSettings = { route = AppRoute.Settings }
                        )
                    }

                    is AppRoute.Home -> {
                        val session = deviceSession
                        HomeScreen(
                            brandConfig = session?.appConfig ?: AppConfig(),
                            userName = session?.user?.name ?: "Cliente",
                            playlistName = session?.playlist?.name ?: "Lista Principal",
                            onSelectSection = { section ->
                                when (section) {
                                    DashboardSection.LIVE_TV, DashboardSection.SPORTS -> openLiveTv()
                                    DashboardSection.MOVIES -> openVod("Filmes")
                                    DashboardSection.SERIES -> openSeries()
                                    DashboardSection.FAVORITES -> openVod("Favoritos & Retomada")
                                    DashboardSection.RELOAD -> refreshStatus()
                                    DashboardSection.ACCOUNT -> {
                                        route = AppRoute.Account
                                    }
                                    DashboardSection.SETTINGS -> {
                                        route = AppRoute.Settings
                                    }
                                }
                            }
                        )
                    }

                    is AppRoute.LiveTv -> {
                        val token = deviceSession?.token.orEmpty()
                        LiveTvScreen(
                            categories = liveCategories,
                            favoriteIds = favoriteIds,
                            loading = catalogLoading,
                            errorMessage = catalogError,
                            onLoadEpg = { channelId -> apiClient.getEpg(token, channelId).programs },
                            onToggleFavorite = { channel ->
                                val nextFav = !favoriteIds.contains(channel.id)
                                favoriteIds = if (nextFav) favoriteIds + channel.id else favoriteIds - channel.id
                                scope.launch {
                                    runCatching { apiClient.setFavorite(token, channel.id, "live", nextFav) }
                                }
                            },
                            onPlayChannel = { channel ->
                                route = AppRoute.Player(
                                    itemId = channel.id,
                                    title = channel.name,
                                    streamUrl = channel.streamUrl,
                                    initialPositionMs = 0L,
                                    returnTo = AppRoute.LiveTv
                                )
                            },
                            onBack = {
                                route = if (deviceSession?.status == "active") AppRoute.Home else AppRoute.Pairing
                            }
                        )
                    }

                    is AppRoute.Vod -> {
                        VodScreen(
                            title = current.title,
                            items = vodItems,
                            progressMap = progressMap,
                            loading = catalogLoading,
                            errorMessage = catalogError,
                            onPlayItem = { item, resumeMs ->
                                route = AppRoute.Player(
                                    itemId = item.id,
                                    title = item.title,
                                    streamUrl = item.streamUrl,
                                    initialPositionMs = resumeMs,
                                    returnTo = current
                                )
                            },
                            onBack = {
                                route = if (deviceSession?.status == "active") AppRoute.Home else AppRoute.Pairing
                            }
                        )
                    }

                    is AppRoute.Series -> {
                        val token = deviceSession?.token.orEmpty()
                        SeriesScreen(
                            seriesList = seriesItems,
                            progressMap = progressMap,
                            loading = catalogLoading,
                            errorMessage = catalogError,
                            onLoadSeriesDetail = { seriesId -> apiClient.getSeriesDetail(token, seriesId) },
                            onPlayEpisode = { ep, resumeMs ->
                                route = AppRoute.Player(
                                    itemId = ep.id,
                                    title = ep.title,
                                    streamUrl = ep.streamUrl,
                                    initialPositionMs = resumeMs,
                                    returnTo = AppRoute.Series
                                )
                            },
                            onBack = {
                                route = if (deviceSession?.status == "active") AppRoute.Home else AppRoute.Pairing
                            }
                        )
                    }

                    is AppRoute.Account -> {
                        val session = deviceSession
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF0A0F1C))
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Minha Conta & Aparelho", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Usuário: ${session?.user?.name ?: "-"}", color = Color(0xFFD1D5DB))
                            Text("Validade: ${session?.user?.expiresAt ?: "-"}", color = Color(0xFFD1D5DB))
                            Text("Device ID: $deviceId", color = Color(0xFF9CA3AF))
                            Text("Lista: ${session?.playlist?.name ?: "-"}", color = Color(0xFF9CA3AF))
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(onClick = { route = AppRoute.Home }) {
                                Text("Voltar")
                            }
                        }
                    }

                    is AppRoute.Settings -> {
                        SettingsScreen(
                            currentBaseUrl = baseUrl,
                            activeTheme = deviceSession?.appConfig?.theme ?: "tema2",
                            onSaveBaseUrl = { newUrl ->
                                if (newUrl.isNotBlank()) {
                                    prefs.edit().putString("panel_base_url", newUrl).apply()
                                    baseUrl = newUrl
                                    route = AppRoute.Pairing
                                }
                            },
                            onBack = {
                                route = if (deviceSession?.status == "active") AppRoute.Home else AppRoute.Pairing
                            }
                        )
                    }

                    is AppRoute.Player -> {
                        val token = deviceSession?.token.orEmpty()
                        PlayerScreen(
                            title = current.title,
                            streamUrl = current.streamUrl,
                            initialPositionMs = current.initialPositionMs,
                            onSaveProgress = { pos, dur ->
                                if (token.isNotBlank()) {
                                    scope.launch {
                                        runCatching { apiClient.saveProgress(token, current.itemId, pos, dur) }
                                        loadUserData(token)
                                    }
                                }
                            },
                            onBack = { route = current.returnTo }
                        )
                    }
                }
            }
        }
    }

    private fun isTelevisionDevice(): Boolean {
        val uiModeManager = getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val isTvMode = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
        val hasLeanback = packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        return isTvMode || hasLeanback
    }
}
