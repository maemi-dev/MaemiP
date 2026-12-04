package com.example.data.remote

import android.content.Context
import com.example.data.local.MusicaEntity
import com.example.data.local.OrigemMusica
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class ResolvedStream(
    val url: String,
    val mimeType: String,
    val expiresAtMs: Long
)

class YouTubeMusicClient(private val context: Context) {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val streamCache = ConcurrentHashMap<String, ResolvedStream>()

    private val pipedInstances = listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.tokhmi.xyz",
        "https://pipedapi.adminforge.de"
    )

    private val invidiousInstances = listOf(
        "https://inv.nadeko.net",
        "https://invidious.nerdvpn.de"
    )

    suspend fun searchTracks(query: String): Result<List<MusicaEntity>> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return@withContext Result.success(emptyList())

        val innerTubeResults = runCatching { searchViaInnerTube(cleanQuery) }.getOrNull()
        if (!innerTubeResults.isNullOrEmpty()) {
            return@withContext Result.success(innerTubeResults)
        }

        for (base in pipedInstances) {
            val piped = runCatching { searchViaPiped(base, cleanQuery) }.getOrNull()
            if (!piped.isNullOrEmpty()) {
                return@withContext Result.success(piped)
            }
        }

        for (base in invidiousInstances) {
            val inv = runCatching { searchViaInvidious(base, cleanQuery) }.getOrNull()
            if (!inv.isNullOrEmpty()) {
                return@withContext Result.success(inv)
            }
        }

        Result.failure(IllegalStateException("Não foi possível conectar ao catálogo online. Verifique sua internet."))
    }

    suspend fun resolveAudioStreamUrl(
        videoId: String,
        highQuality: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        val cacheKey = "${videoId}_$highQuality"
        val cached = streamCache[cacheKey]
        if (cached != null && System.currentTimeMillis() < cached.expiresAtMs) {
            return@withContext Result.success(cached.url)
        }

        val androidVr = runCatching {
            resolveViaInnerTubePlayer(
                videoId = videoId,
                clientName = "ANDROID_VR",
                clientVersion = "1.60.19",
                userAgent = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 14; en_US) gzip",
                highQuality = highQuality,
                androidSdk = 34
            )
        }.getOrNull()
        if (androidVr != null) {
            streamCache[cacheKey] = androidVr
            return@withContext Result.success(androidVr.url)
        }

        val iosStream = runCatching {
            resolveViaInnerTubePlayer(
                videoId = videoId,
                clientName = "IOS",
                clientVersion = "19.29.1",
                userAgent = "com.google.ios.youtube/19.29.1 (iPhone16,2; U; CPU iOS 17_5_1 like Mac OS X;)",
                highQuality = highQuality,
                androidSdk = null
            )
        }.getOrNull()
        if (iosStream != null) {
            streamCache[cacheKey] = iosStream
            return@withContext Result.success(iosStream.url)
        }

        for (base in pipedInstances) {
            val piped = runCatching { resolveViaPiped(base, videoId, highQuality) }.getOrNull()
            if (piped != null) {
                streamCache[cacheKey] = piped
                return@withContext Result.success(piped.url)
            }
        }

        for (base in invidiousInstances) {
            val inv = runCatching { resolveViaInvidious(base, videoId, highQuality) }.getOrNull()
            if (inv != null) {
                streamCache[cacheKey] = inv
                return@withContext Result.success(inv.url)
            }
        }

        Result.failure(IllegalStateException("Não foi possível extrair o áudio desta faixa."))
    }

    suspend fun downloadTrack(
        musica: MusicaEntity,
        onProgress: (Float) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        val videoId = musica.videoId ?: return@withContext Result.failure(
            IllegalArgumentException("Faixa sem identificador de streaming.")
        )

        val streamResult = resolveAudioStreamUrl(videoId, highQuality = true)
        val url = streamResult.getOrElse { return@withContext Result.failure(it) }

        if (url.contains(".m3u8", ignoreCase = true)) {
            return@withContext Result.failure(
                IllegalStateException("Stream HLS não suportado para download direto.")
            )
        }

        runCatching {
            val dir = File(context.filesDir, "downloads").apply { if (!exists()) mkdirs() }
            val safeId = videoId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val targetFile = File(dir, "$safeId.m4a")
            val tempFile = File(dir, "$safeId.tmp")

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Erro no download: HTTP ${response.code}")
                }
                val body = response.body ?: throw IllegalStateException("Resposta vazia")
                val totalBytes = body.contentLength()
                var downloadedBytes = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            if (totalBytes > 0) {
                                onProgress((downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            onProgress(1f)
            targetFile.absolutePath
        }
    }

    private fun searchViaInnerTube(query: String): List<MusicaEntity> {
        val payload = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "WEB")
                    put("clientVersion", "2.20241126.01.00")
                    put("hl", "pt")
                    put("gl", "BR")
                })
            })
            put("query", "$query music")
        }

        val request = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/search?prettyPrint=false")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
            .header("Accept-Language", "pt-BR,pt;q=0.9,en;q=0.8")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val bodyStr = response.body?.string().orEmpty()
            if (bodyStr.isBlank()) return emptyList()

            val root = JSONObject(bodyStr)
            val collected = mutableListOf<MusicaEntity>()
            val seenIds = mutableSetOf<String>()
            extractVideoRenderers(root, collected, seenIds)
            return collected.take(25)
        }
    }

    private fun extractVideoRenderers(
        node: Any?,
        out: MutableList<MusicaEntity>,
        seenIds: MutableSet<String>
    ) {
        if (out.size >= 30 || node == null) return
        when (node) {
            is JSONObject -> {
                if (node.has("videoRenderer")) {
                    val vr = node.optJSONObject("videoRenderer")
                    if (vr != null) {
                        parseVideoRenderer(vr)?.let { track ->
                            if (seenIds.add(track.id)) {
                                out.add(track)
                            }
                        }
                    }
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (key != "videoRenderer") {
                        extractVideoRenderers(node.opt(key), out, seenIds)
                    }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    extractVideoRenderers(node.opt(i), out, seenIds)
                }
            }
        }
    }

    private fun parseVideoRenderer(vr: JSONObject): MusicaEntity? {
        val videoId = vr.optString("videoId").takeIf { it.isNotBlank() } ?: return null
        val title = readTextObj(vr.optJSONObject("title")).ifBlank { return null }
        val artist = readTextObj(vr.optJSONObject("ownerText"))
            .ifBlank { readTextObj(vr.optJSONObject("longBylineText")) }
            .ifBlank { "YouTube Music" }
        val durationText = readTextObj(vr.optJSONObject("lengthText"))
        val durationMs = parseDurationMs(durationText)
        if (durationMs <= 0L) return null // Skip livestreams/shorts without duration

        return MusicaEntity(
            id = "yt_$videoId",
            titulo = title,
            artista = artist,
            album = "YouTube Streaming",
            duracaoMs = durationMs,
            uri = "yt://$videoId",
            capaUri = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            origem = OrigemMusica.ONLINE,
            videoId = videoId
        )
    }

    private fun readTextObj(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText")
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text").orEmpty())
        }
        return sb.toString().trim()
    }

    private fun searchViaPiped(baseUrl: String, query: String): List<MusicaEntity> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val request = Request.Builder()
            .url("$baseUrl/search?q=$encoded&filter=music_songs")
            .header("User-Agent", "Maemi-P/1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val json = JSONObject(response.body?.string().orEmpty())
            val items = json.optJSONArray("items") ?: return emptyList()
            val list = mutableListOf<MusicaEntity>()
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val urlPath = item.optString("url")
                val videoId = urlPath.substringAfter("v=", "").substringBefore("&")
                    .ifBlank { urlPath.substringAfterLast("/") }
                if (videoId.isBlank()) continue
                val durationSec = item.optLong("duration", 0L)
                if (durationSec <= 0L) continue
                list.add(
                    MusicaEntity(
                        id = "yt_$videoId",
                        titulo = item.optString("title", "Sem Título"),
                        artista = item.optString("uploaderName", "YouTube"),
                        album = "YouTube Streaming",
                        duracaoMs = durationSec * 1000L,
                        uri = "yt://$videoId",
                        capaUri = item.optString("thumbnail")
                            .ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" },
                        origem = OrigemMusica.ONLINE,
                        videoId = videoId
                    )
                )
            }
            return list
        }
    }

    private fun searchViaInvidious(baseUrl: String, query: String): List<MusicaEntity> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val request = Request.Builder()
            .url("$baseUrl/api/v1/search?q=$encoded&type=video")
            .header("User-Agent", "Maemi-P/1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val items = JSONArray(response.body?.string().orEmpty())
            val list = mutableListOf<MusicaEntity>()
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val videoId = item.optString("videoId").takeIf { it.isNotBlank() } ?: continue
                val durationSec = item.optLong("lengthSeconds", 0L)
                if (durationSec <= 0L) continue
                list.add(
                    MusicaEntity(
                        id = "yt_$videoId",
                        titulo = item.optString("title", "Sem Título"),
                        artista = item.optString("author", "YouTube"),
                        album = "YouTube Streaming",
                        duracaoMs = durationSec * 1000L,
                        uri = "yt://$videoId",
                        capaUri = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                        origem = OrigemMusica.ONLINE,
                        videoId = videoId
                    )
                )
            }
            return list
        }
    }

    private fun resolveViaInnerTubePlayer(
        videoId: String,
        clientName: String,
        clientVersion: String,
        userAgent: String,
        highQuality: Boolean,
        androidSdk: Int?
    ): ResolvedStream? {
        val clientObj = JSONObject().apply {
            put("clientName", clientName)
            put("clientVersion", clientVersion)
            put("hl", "pt")
            put("gl", "BR")
            if (androidSdk != null) {
                put("androidSdkVersion", androidSdk)
            }
        }
        val payload = JSONObject().apply {
            put("context", JSONObject().apply { put("client", clientObj) })
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
        }

        val request = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("User-Agent", userAgent)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val root = JSONObject(response.body?.string().orEmpty())
            val streamingData = root.optJSONObject("streamingData") ?: return null
            val adaptiveFormats = streamingData.optJSONArray("adaptiveFormats")

            val candidates = mutableListOf<Triple<String, String, Int>>()
            if (adaptiveFormats != null) {
                for (i in 0 until adaptiveFormats.length()) {
                    val f = adaptiveFormats.optJSONObject(i) ?: continue
                    val mime = f.optString("mimeType")
                    val url = f.optString("url")
                    val bitrate = f.optInt("bitrate", 0)
                    if (mime.startsWith("audio/") && url.isNotBlank()) {
                        candidates.add(Triple(url, mime, bitrate))
                    }
                }
            }

            if (candidates.isNotEmpty()) {
                val mp4Preferred = candidates.filter { it.second.contains("mp4", ignoreCase = true) }
                val pool = mp4Preferred.ifEmpty { candidates }
                val chosen = if (highQuality) {
                    pool.maxByOrNull { it.third }
                } else {
                    pool.sortedBy { it.third }.let { sorted ->
                        sorted.firstOrNull { it.third >= 96_000 } ?: sorted.firstOrNull()
                    }
                }
                if (chosen != null) {
                    return ResolvedStream(
                        url = chosen.first,
                        mimeType = chosen.second,
                        expiresAtMs = System.currentTimeMillis() + 90 * 60 * 1000L
                    )
                }
            }

            val hls = streamingData.optString("hlsManifestUrl")
            if (hls.isNotBlank()) {
                return ResolvedStream(
                    url = hls,
                    mimeType = "application/x-mpegURL",
                    expiresAtMs = System.currentTimeMillis() + 60 * 60 * 1000L
                )
            }
            return null
        }
    }

    private fun resolveViaPiped(baseUrl: String, videoId: String, highQuality: Boolean): ResolvedStream? {
        val request = Request.Builder()
            .url("$baseUrl/streams/$videoId")
            .header("User-Agent", "Maemi-P/1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val root = JSONObject(response.body?.string().orEmpty())
            val audioStreams = root.optJSONArray("audioStreams") ?: return null
            val candidates = mutableListOf<Triple<String, String, Int>>()
            for (i in 0 until audioStreams.length()) {
                val s = audioStreams.optJSONObject(i) ?: continue
                val url = s.optString("url")
                val mime = s.optString("mimeType", "audio/mp4")
                val bitrate = s.optInt("bitrate", 0)
                if (url.isNotBlank()) {
                    candidates.add(Triple(url, mime, bitrate))
                }
            }
            if (candidates.isEmpty()) return null
            val chosen = if (highQuality) {
                candidates.maxByOrNull { it.third }
            } else {
                candidates.minByOrNull { kotlin.math.abs(it.third - 128_000) }
            } ?: return null

            return ResolvedStream(
                url = chosen.first,
                mimeType = chosen.second,
                expiresAtMs = System.currentTimeMillis() + 60 * 60 * 1000L
            )
        }
    }

    private fun resolveViaInvidious(baseUrl: String, videoId: String, highQuality: Boolean): ResolvedStream? {
        val request = Request.Builder()
            .url("$baseUrl/api/v1/videos/$videoId")
            .header("User-Agent", "Maemi-P/1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val root = JSONObject(response.body?.string().orEmpty())
            val formats = root.optJSONArray("adaptiveFormats") ?: return null
            val candidates = mutableListOf<Triple<String, String, Int>>()
            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                val type = f.optString("type")
                val url = f.optString("url")
                val bitrate = f.optString("bitrate").toIntOrNull() ?: 0
                if (type.startsWith("audio/") && url.isNotBlank()) {
                    candidates.add(Triple(url, type, bitrate))
                }
            }
            if (candidates.isEmpty()) return null
            val chosen = if (highQuality) {
                candidates.maxByOrNull { it.third }
            } else {
                candidates.minByOrNull { kotlin.math.abs(it.third - 128_000) }
            } ?: return null

            return ResolvedStream(
                url = chosen.first,
                mimeType = chosen.second,
                expiresAtMs = System.currentTimeMillis() + 60 * 60 * 1000L
            )
        }
    }

    private fun parseDurationMs(text: String): Long {
        if (text.isBlank()) return 0L
        val parts = text.split(":").mapNotNull { it.trim().toLongOrNull() }
        return when (parts.size) {
            2 -> (parts[0] * 60L + parts[1]) * 1000L
            3 -> (parts[0] * 3600L + parts[1] * 60L + parts[2]) * 1000L
            else -> 0L
        }
    }

    fun clearStreamCache() {
        streamCache.clear()
    }
}
