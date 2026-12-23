package com.iptv.player.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class PanelApiClient(
    private val baseUrl: String = "http://10.0.2.2:3000/api/v1"
) {
    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun registerDevice(requestPayload: DeviceRegisterRequest): DeviceRegisterResponse =
        withContext(Dispatchers.IO) {
            val body = json.encodeToString(requestPayload).toRequestBody(jsonMediaType)
            val request = Request.Builder()
                .url("$baseUrl/devices/register")
                .post(body)
                .build()

            executeJson(request, "registrar dispositivo")
        }

    suspend fun getDeviceStatus(deviceId: String): DeviceStatusResponse =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$baseUrl/devices/$deviceId/status")
                .get()
                .build()

            executeJson(request, "consultar status")
        }

    suspend fun getLiveCatalog(token: String): LiveCatalogResponse =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$baseUrl/catalog/live")
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()

            executeJson(request, "carregar canais")
        }

    suspend fun getVodCatalog(token: String): VodCatalogResponse =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$baseUrl/catalog/vod")
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()

            executeJson(request, "carregar filmes")
        }

    suspend fun getSeriesCatalog(token: String): SeriesCatalogResponse =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$baseUrl/catalog/series")
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()

            executeJson(request, "carregar séries")
        }

    suspend fun getSeriesDetail(token: String, seriesId: String): SeriesDetailResponse =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$baseUrl/catalog/series/$seriesId")
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()

            executeJson(request, "carregar episódios da série")
        }

    suspend fun getEpg(token: String, channelId: String): EpgResponse =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$baseUrl/epg?channelId=$channelId")
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()

            executeJson(request, "carregar guia EPG")
        }

    suspend fun getFavorites(token: String): FavoritesResponse =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$baseUrl/user/favorites")
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()

            executeJson(request, "carregar favoritos")
        }

    suspend fun setFavorite(token: String, itemId: String, type: String, favorite: Boolean) =
        withContext(Dispatchers.IO) {
            val body = json.encodeToString(FavoriteUpdateRequest(itemId, type, favorite))
                .toRequestBody(jsonMediaType)
            val request = Request.Builder()
                .url("$baseUrl/user/favorites")
                .addHeader("Authorization", "Bearer $token")
                .put(body)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Erro ao atualizar favorito (${response.code})")
                }
            }
        }

    suspend fun getProgress(token: String): ProgressResponse =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$baseUrl/user/progress")
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()

            executeJson(request, "carregar retomada")
        }

    suspend fun saveProgress(token: String, itemId: String, positionMs: Long, durationMs: Long) =
        withContext(Dispatchers.IO) {
            val body = json.encodeToString(ProgressUpdateRequest(itemId, positionMs, durationMs))
                .toRequestBody(jsonMediaType)
            val request = Request.Builder()
                .url("$baseUrl/user/progress")
                .addHeader("Authorization", "Bearer $token")
                .put(body)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Erro ao salvar progresso (${response.code})")
                }
            }
        }

    private inline fun <reified T> executeJson(request: Request, action: String): T {
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                error("Erro ao $action (${response.code}): $raw")
            }
            return json.decodeFromString(raw)
        }
    }
}
