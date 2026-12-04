package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicaDao {
    @Query("SELECT * FROM musicas WHERE naBiblioteca = 1 ORDER BY adicionadaEm DESC")
    fun observarBiblioteca(): Flow<List<MusicaEntity>>

    @Query("SELECT * FROM musicas WHERE isFavorita = 1 ORDER BY adicionadaEm DESC")
    fun observarFavoritas(): Flow<List<MusicaEntity>>

    @Query("SELECT * FROM musicas WHERE ultimoAcessoEm > 0 ORDER BY ultimoAcessoEm DESC LIMIT 20")
    fun observarRecentes(): Flow<List<MusicaEntity>>

    @Query("SELECT * FROM musicas WHERE origem = 'LOCAL' ORDER BY titulo ASC")
    fun observarLocais(): Flow<List<MusicaEntity>>

    @Query("SELECT * FROM musicas WHERE caminhoDownload IS NOT NULL ORDER BY adicionadaEm DESC")
    fun observarBaixadas(): Flow<List<MusicaEntity>>

    @Query("SELECT * FROM musicas WHERE id = :id LIMIT 1")
    suspend fun buscarPorId(id: String): MusicaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserirOuAtualizar(musica: MusicaEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun inserirSeNaoExistir(musicas: List<MusicaEntity>)

    @Query("UPDATE musicas SET isFavorita = :favorita, naBiblioteca = CASE WHEN :favorita = 1 THEN 1 ELSE naBiblioteca END WHERE id = :id")
    suspend fun definirFavorita(id: String, favorita: Boolean)

    @Query("UPDATE musicas SET naBiblioteca = :naBiblioteca WHERE id = :id")
    suspend fun definirNaBiblioteca(id: String, naBiblioteca: Boolean)

    @Query("UPDATE musicas SET ultimoAcessoEm = :timestamp WHERE id = :id")
    suspend fun atualizarUltimoAcesso(id: String, timestamp: Long)

    @Query("UPDATE musicas SET caminhoDownload = :caminho, origem = 'DOWNLOADED', naBiblioteca = 1 WHERE id = :id")
    suspend fun marcarComoBaixada(id: String, caminho: String)
}

@Dao
interface PlaylistDao {
    @Transaction
    @Query("SELECT * FROM playlists ORDER BY criadaEm DESC")
    fun observarPlaylistsComMusicas(): Flow<List<PlaylistComMusicas>>

    @Transaction
    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    fun observarPlaylistPorId(playlistId: Long): Flow<PlaylistComMusicas?>

    @Query("SELECT COUNT(*) FROM playlists")
    suspend fun contarPlaylists(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun criarPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun excluirPlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun adicionarMusicaNaPlaylist(crossRef: PlaylistMusicaCrossRef)

    @Query("DELETE FROM playlist_musica_cross_ref WHERE playlistId = :playlistId AND musicaId = :musicaId")
    suspend fun removerMusicaDaPlaylist(playlistId: Long, musicaId: String)

    @Query("UPDATE playlists SET capaUri = :capaUri WHERE id = :playlistId AND capaUri IS NULL")
    suspend fun atualizarCapaSeNula(playlistId: Long, capaUri: String?)

    @Query("DELETE FROM playlists WHERE nome IN ('Treino', 'Foco') AND id NOT IN (SELECT DISTINCT playlistId FROM playlist_musica_cross_ref)")
    suspend fun removerPlaylistsPadraoVazias()
}
