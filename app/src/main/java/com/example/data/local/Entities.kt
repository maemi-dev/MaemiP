package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

object OrigemMusica {
    const val LOCAL = "LOCAL"
    const val ONLINE = "ONLINE"
    const val DOWNLOADED = "DOWNLOADED"
}

@Entity(tableName = "musicas")
data class MusicaEntity(
    @PrimaryKey val id: String,
    val titulo: String,
    val artista: String,
    val album: String = "",
    val duracaoMs: Long = 0L,
    val uri: String,
    val capaUri: String? = null,
    val origem: String = OrigemMusica.LOCAL,
    val videoId: String? = null,
    val caminhoDownload: String? = null,
    val isFavorita: Boolean = false,
    val naBiblioteca: Boolean = false,
    val ultimoAcessoEm: Long = 0L,
    val adicionadaEm: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val nome: String,
    val descricao: String = "",
    val capaUri: String? = null,
    val criadaEm: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_musica_cross_ref",
    primaryKeys = ["playlistId", "musicaId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MusicaEntity::class,
            parentColumns = ["id"],
            childColumns = ["musicaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["playlistId"]),
        Index(value = ["musicaId"])
    ]
)
data class PlaylistMusicaCrossRef(
    val playlistId: Long,
    val musicaId: String,
    val adicionadaEm: Long = System.currentTimeMillis()
)

data class PlaylistComMusicas(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = PlaylistMusicaCrossRef::class,
            parentColumn = "playlistId",
            entityColumn = "musicaId"
        )
    )
    val musicas: List<MusicaEntity>
)
