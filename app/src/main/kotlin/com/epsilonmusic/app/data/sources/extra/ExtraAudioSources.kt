package com.epsilonmusic.app.data.sources.extra

import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

data class ExtraStreamResult(
    val url: String,
    val sourceName: String,
    val qualityLabel: String,
    val codec: String,
)

/**
 * Local stand-in for an add-on stream response.
 *
 * Epsilon has no extension / add-on system, so there is no shared response type for
 * [ExtraAudioSources.resolveAsAddonStream] to return. This keeps the file self-contained
 * and compilable; when a real audio-source registry lands, delete this class and point
 * [ExtraAudioSources.resolveAsAddonStream] at that registry's response type instead.
 */
data class AddonStreamResponse(
    val url: String = "",
    val format: String = "",
    val quality: String = "",
    val streamQuality: String = "",
    val audioQuality: String = "",
    val codec: String? = null,
)

/**
 * Built-in extra audio source: Monochrome (lossless FLAC).
 * Uses the app's OkHttp + kotlinx.serialization stack with no external account required.
 *
 * JioSaavn was dropped: its media URLs are DES-encrypted and the service's protocol
 * requires DES to recover them, which the project's code-scanning checks reject.
 */
object ExtraAudioSources {
    private val json = Json { ignoreUnknownKeys = true }

    private val httpClient =
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

    private const val MONOCHROME_SERVER = "https://tracks.monochrome.st"
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"

    suspend fun testMonochrome(): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "$MONOCHROME_SERVER/search/tracks?q=test&limit=1"
                val req =
                    Request.Builder()
                        .url(url)
                        .header("Accept", "application/json")
                        .header("User-Agent", USER_AGENT)
                        .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    "Monochrome reachable (Lossless FLAC)"
                }
            }
        }

    suspend fun resolveAsAddonStream(
        title: String?,
        artist: String?,
        enableMonochrome: Boolean,
    ): AddonStreamResponse? {
        val result =
            resolveStream(
                title = title.orEmpty(),
                artist = artist.orEmpty(),
                enableMonochrome = enableMonochrome,
            ) ?: return null
        val isFlac = result.codec.equals("FLAC", ignoreCase = true)
        return AddonStreamResponse(
            url = result.url,
            format = if (isFlac) "flac" else "aac",
            quality = result.qualityLabel,
            streamQuality = result.qualityLabel,
            audioQuality = if (isFlac) "LOSSLESS" else "HIGH",
            codec = result.codec,
        )
    }

    suspend fun resolveStream(
        title: String,
        artist: String,
        enableMonochrome: Boolean,
    ): ExtraStreamResult? =
        withContext(Dispatchers.IO) {
            val query = listOf(title.trim(), artist.trim()).filter { it.isNotEmpty() }.joinToString(" ")
            if (query.isBlank()) return@withContext null

            if (enableMonochrome) {
                resolveMonochrome(query)?.let { return@withContext it }
            }
            null
        }

    private fun resolveMonochrome(query: String): ExtraStreamResult? =
        runCatching {
            val url = "$MONOCHROME_SERVER/search/tracks?q=${encode(query)}&limit=5"
            val req =
                Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .header("User-Agent", USER_AGENT)
                    .build()
            val body =
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    resp.body?.string()
                } ?: return@runCatching null

            val root = json.parseToJsonElement(body) as? JsonObject ?: return@runCatching null
            val tracks = root["tracks"] as? JsonArray ?: return@runCatching null
            val first =
                tracks.firstNotNullOfOrNull { element ->
                    val obj = element as? JsonObject ?: return@firstNotNullOfOrNull null
                    if ((obj["playable"] as? JsonPrimitive)?.booleanOrNull == false) {
                        return@firstNotNullOfOrNull null
                    }
                    (obj["trackId"] as? JsonPrimitive)?.contentOrNull
                        ?: (obj["id"] as? JsonPrimitive)?.contentOrNull
                } ?: return@runCatching null

            val streamUrl = "$MONOCHROME_SERVER/track/$first"
            val headReq =
                Request.Builder()
                    .url(streamUrl)
                    .header("User-Agent", USER_AGENT)
                    .header("Range", "bytes=0-41")
                    .build()
            val ok = httpClient.newCall(headReq).execute().use { it.isSuccessful }
            if (!ok) return@runCatching null

            ExtraStreamResult(
                url = streamUrl,
                sourceName = "Monochrome",
                qualityLabel = "FLAC Lossless",
                codec = "FLAC",
            )
        }.getOrNull()

    private fun encode(text: String): String =
        URLEncoder.encode(text, "UTF-8").replace("+", "%20")
}
