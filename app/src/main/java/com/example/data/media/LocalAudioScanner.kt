package com.example.data.media

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.data.local.MusicaEntity
import com.example.data.local.OrigemMusica
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalAudioScanner(private val context: Context) {

    suspend fun scanDeviceAudio(): List<MusicaEntity> = withContext(Dispatchers.IO) {
        val results = mutableListOf<MusicaEntity>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.IS_MUSIC
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.MIME_TYPE} IN ('audio/mpeg', 'audio/mp4', 'audio/aac', 'audio/x-m4a')"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val displayName = cursor.getString(nameCol).orEmpty()
                    val mimeType = cursor.getString(mimeCol).orEmpty()
                    val duration = cursor.getLong(durationCol)

                    val isSupportedFormat = displayName.endsWith(".mp3", ignoreCase = true) ||
                        displayName.endsWith(".m4a", ignoreCase = true) ||
                        mimeType.contains("mpeg", ignoreCase = true) ||
                        mimeType.contains("mp4", ignoreCase = true) ||
                        mimeType.contains("aac", ignoreCase = true)

                    if (!isSupportedFormat || duration < 3_000L) continue

                    val contentUri = ContentUris.withAppendedId(collection, mediaId)
                    val albumId = cursor.getLong(albumIdCol)
                    val albumArtUri = ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"),
                        albumId
                    ).toString()

                    val rawTitle = cursor.getString(titleCol).orEmpty().ifBlank {
                        displayName.substringBeforeLast('.')
                    }
                    val rawArtist = cursor.getString(artistCol).orEmpty().let {
                        if (it.isBlank() || it == "<unknown>") "Artista Desconhecido" else it
                    }
                    val rawAlbum = cursor.getString(albumCol).orEmpty()

                    results.add(
                        MusicaEntity(
                            id = "local_$mediaId",
                            titulo = rawTitle,
                            artista = rawArtist,
                            album = rawAlbum,
                            duracaoMs = duration,
                            uri = contentUri.toString(),
                            capaUri = albumArtUri,
                            origem = OrigemMusica.LOCAL,
                            naBiblioteca = false
                        )
                    )
                }
            }
        }
        results
    }

    suspend fun importSingleAudioUri(uri: Uri): MusicaEntity? = withContext(Dispatchers.IO) {
        runCatching {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Temporary permission still works for current session
            }

            var fileName = "Faixa Importada"
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) fileName = c.getString(idx) ?: fileName
                    }
                }

            val retriever = MediaMetadataRetriever()
            var title = fileName.substringBeforeLast('.')
            var artist = "Arquivo Local"
            var album = ""
            var durationMs = 0L

            try {
                retriever.setDataSource(context, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() }?.let { title = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?.takeIf { it.isNotBlank() }?.let { artist = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                    ?.takeIf { it.isNotBlank() }?.let { album = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.let { durationMs = it }
            } finally {
                runCatching { retriever.release() }
            }

            MusicaEntity(
                id = "uri_${uri.toString().hashCode().toUInt()}",
                titulo = title,
                artista = artist,
                album = album,
                duracaoMs = durationMs,
                uri = uri.toString(),
                capaUri = null,
                origem = OrigemMusica.LOCAL,
                naBiblioteca = true
            )
        }.getOrNull()
    }
}
