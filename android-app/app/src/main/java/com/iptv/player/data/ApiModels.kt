package com.iptv.player.data

import kotlinx.serialization.Serializable

@Serializable
data class DeviceRegisterRequest(
    val deviceId: String,
    val deviceName: String,
    val platform: String,
    val appVersion: String
)

@Serializable
data class DeviceRegisterResponse(
    val deviceId: String,
    val pairingCode: String,
    val status: String
)

@Serializable
data class DeviceUserInfo(
    val id: String,
    val name: String,
    val expiresAt: String
)

@Serializable
data class DevicePlaylistInfo(
    val id: String,
    val name: String,
    val sourceType: String
)

@Serializable
data class AppConfig(
    val theme: String = "tema2",
    val brandName: String = "ATV",
    val bannerUrl: String = "",
    val bannerTitle: String = "Destaque"
)

@Serializable
data class DeviceStatusResponse(
    val deviceId: String,
    val pairingCode: String,
    val status: String,
    val token: String? = null,
    val user: DeviceUserInfo? = null,
    val playlist: DevicePlaylistInfo? = null,
    val appConfig: AppConfig? = null
)

@Serializable
data class LiveChannel(
    val id: String,
    val name: String,
    val logoUrl: String = "",
    val streamUrl: String,
    val epgId: String? = null
)

@Serializable
data class LiveCategory(
    val id: String,
    val name: String,
    val channels: List<LiveChannel>
)

@Serializable
data class LiveCatalogResponse(
    val categories: List<LiveCategory>
)

@Serializable
data class VodItem(
    val id: String,
    val title: String,
    val category: String = "Geral",
    val posterUrl: String = "",
    val streamUrl: String,
    val durationMs: Long = 0L
)

@Serializable
data class VodCatalogResponse(
    val items: List<VodItem>
)

@Serializable
data class SeriesSummary(
    val id: String,
    val title: String,
    val category: String = "Geral",
    val posterUrl: String = ""
)

@Serializable
data class SeriesCatalogResponse(
    val items: List<SeriesSummary>
)

@Serializable
data class EpisodeItem(
    val id: String,
    val title: String,
    val episodeNumber: Int = 1,
    val streamUrl: String,
    val posterUrl: String = "",
    val durationMs: Long = 0L
)

@Serializable
data class SeasonItem(
    val number: Int,
    val episodes: List<EpisodeItem>
)

@Serializable
data class SeriesDetailResponse(
    val id: String,
    val title: String,
    val category: String = "Geral",
    val posterUrl: String = "",
    val seasons: List<SeasonItem>
)

@Serializable
data class EpgProgram(
    val title: String,
    val start: String,
    val end: String,
    val description: String = ""
)

@Serializable
data class EpgResponse(
    val channelId: String,
    val programs: List<EpgProgram>
)

@Serializable
data class FavoriteItem(
    val userId: String = "",
    val itemId: String,
    val type: String
)

@Serializable
data class FavoritesResponse(
    val items: List<FavoriteItem>
)

@Serializable
data class FavoriteUpdateRequest(
    val itemId: String,
    val type: String,
    val favorite: Boolean
)

@Serializable
data class ProgressItem(
    val userId: String = "",
    val itemId: String,
    val positionMs: Long,
    val durationMs: Long = 0L,
    val updatedAt: String = ""
)

@Serializable
data class ProgressResponse(
    val items: List<ProgressItem>
)

@Serializable
data class ProgressUpdateRequest(
    val itemId: String,
    val positionMs: Long,
    val durationMs: Long
)
