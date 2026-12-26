package com.kairoplay.app.data.repository

import com.kairoplay.app.data.remote.AnimeXApi
import com.kairoplay.app.data.local.AnimeHistoryEntity
import com.kairoplay.app.data.local.EpisodeProgressEntity
import com.kairoplay.app.data.local.LibraryDao
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.EpisodeLogItem
import com.kairoplay.app.data.model.EpisodeProgress
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.data.model.toAnime
import com.kairoplay.app.data.model.toDomain
import com.kairoplay.app.data.model.toHistoryItem
import com.kairoplay.app.data.model.toWatchlistEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Watchlist + riwayat tontonan yang tersimpan lokal (Room) dan bertahan setelah aplikasi/HP ditutup. */
class LibraryRepository(private val dao: LibraryDao, private val animeX: AnimeXApi? = null) {

    // ---------------- Watchlist ----------------

    val watchlist: Flow<List<Anime>> = dao.observeWatchlist().map { list -> list.map { it.toAnime() } }

    val watchlistIds: Flow<Set<Int>> = dao.observeWatchlistIds().map { it.toSet() }

    fun isInWatchlist(malId: Int): Flow<Boolean> = dao.observeInWatchlist(malId)

    /** Menambah ke watchlist jika belum ada, atau menghapusnya jika sudah ada. */
    suspend fun toggleWatchlist(anime: Anime) {
        val currentlySaved = dao.isInWatchlist(anime.malId)
        val nextFavorite = !currentlySaved
        val api = animeX
        val sourceId = anime.sourceId ?: api?.sourceIdForLocal(anime.malId)
        if (api?.currentAccount() != null) {
            val remoteId = sourceId ?: return
            if (runCatching { api.setFavorite(remoteId, nextFavorite) }.isFailure) return
        }
        if (currentlySaved) {
            dao.removeWatchlist(anime.malId)
        } else {
            dao.upsertWatchlist(anime.toWatchlistEntity(System.currentTimeMillis()))
        }
    }

    suspend fun removeFromWatchlist(malId: Int) {
        val api = animeX
        val sourceId = api?.sourceIdForLocal(malId)
        if (api?.currentAccount() != null) {
            val remoteId = sourceId ?: return
            if (runCatching { api.setFavorite(remoteId, false) }.isFailure) return
        }
        dao.removeWatchlist(malId)
    }

    /** Impor favorit akun AnimeX ke daftar lokal tanpa menghapus item lokal yang belum disinkronkan. */
    suspend fun syncAnimeXFavorites() {
        val api = animeX ?: return
        if (api.currentAccount() == null) return
        for (page in 0 until 100) {
            val remote = api.favoriteAnimeItems(page)
            if (remote.isEmpty()) break
            remote.forEach { anime ->
                dao.upsertWatchlist(anime.toWatchlistEntity(System.currentTimeMillis()))
            }
            if (remote.size < 30) break
        }
    }

    /** Impor riwayat akun AnimeX ke Room, tanpa menimpa posisi tontonan lokal yang sudah ada. */
    suspend fun syncAnimeXHistory() {
        val api = animeX ?: return
        if (api.currentAccount() == null) return
        val remote = runCatching { api.historyRecords() }.getOrDefault(emptyList())
        remote.forEach { record ->
            runCatching {
                val anime = record.anime
                val now = System.currentTimeMillis()
                val previous = dao.observeHistoryFor(anime.malId).first()
                dao.upsertHistory(
                    AnimeHistoryEntity(
                        malId = anime.malId,
                        title = anime.title,
                        imageUrl = anime.imageUrl,
                        type = anime.type,
                        episodes = anime.episodes,
                        status = anime.status,
                        score = anime.score,
                        lastEpisode = maxOf(previous?.lastEpisode ?: 0, record.episode),
                        positionMs = previous?.positionMs ?: 0L,
                        durationMs = previous?.durationMs ?: 0L,
                        updatedAt = maxOf(previous?.updatedAt ?: 0L, now),
                    ),
                )
                if (dao.getEpisodeProgress(anime.malId, record.episode) == null) {
                    dao.upsertEpisodeProgress(
                        EpisodeProgressEntity(
                            malId = anime.malId,
                            episode = record.episode,
                            positionMs = 0L,
                            durationMs = 0L,
                            completed = false,
                            updatedAt = now,
                        ),
                    )
                }
            }
        }
    }

    // ---------------- Riwayat ----------------

    val history: Flow<List<HistoryItem>> = dao.observeHistory().map { list -> list.map { it.toHistoryItem() } }

    val historyIds: Flow<Set<Int>> = dao.observeHistoryIds().map { it.toSet() }

    /** Mode "Multi": setiap episode yang pernah dibuka sebagai satu baris. */
    val episodeLog: Flow<List<EpisodeLogItem>> = dao.observeEpisodeLog().map { rows ->
        rows.map { row ->
            EpisodeLogItem(
                malId = row.malId,
                title = row.title,
                imageUrl = row.imageUrl,
                episode = row.episode,
                positionMs = row.positionMs,
                durationMs = row.durationMs,
                completed = row.completed,
                updatedAt = row.updatedAt,
            )
        }
    }

    suspend fun removeEpisodeLog(malId: Int, episode: Int) {
        runCatching { animeX?.removeHistoryEpisodeForLocal(malId, episode) }
        dao.removeEpisodeProgressItem(malId, episode)
    }

    fun historyFor(malId: Int): Flow<HistoryItem?> = dao.observeHistoryFor(malId).map { it?.toHistoryItem() }

    fun episodeProgress(malId: Int): Flow<Map<Int, EpisodeProgress>> =
        dao.observeEpisodeProgress(malId).map { list -> list.associate { it.episode to it.toDomain() } }

    suspend fun getEpisodeProgress(malId: Int, episode: Int): EpisodeProgress? =
        dao.getEpisodeProgress(malId, episode)?.toDomain()

    /** Dipanggil saat sebuah episode dibuka: membuat/menyegarkan baris riwayat judul tersebut. */
    suspend fun markEpisodeOpened(anime: Anime, episode: Int) {
        val now = System.currentTimeMillis()
        val previous = dao.getEpisodeProgress(anime.malId, episode)
        dao.upsertEpisodeProgress(
            previous?.copy(updatedAt = now)
                ?: EpisodeProgressEntity(
                    malId = anime.malId,
                    episode = episode,
                    positionMs = 0L,
                    durationMs = 0L,
                    completed = false,
                    updatedAt = now,
                ),
        )
        dao.upsertHistory(
            AnimeHistoryEntity(
                malId = anime.malId,
                title = anime.title,
                imageUrl = anime.imageUrl,
                type = anime.type,
                episodes = anime.episodes,
                status = anime.status,
                score = anime.score,
                lastEpisode = episode,
                positionMs = if (previous?.completed == true) 0L else previous?.positionMs ?: 0L,
                durationMs = previous?.durationMs ?: 0L,
                updatedAt = now,
            ),
        )
        runCatching { animeX?.recordHistoryForLocal(anime.malId, episode) }
    }

    /** Dipanggil saat pengguna pindah episode dari dalam pemutar (baris riwayat judul sudah ada). */
    suspend fun markEpisodeSwitched(malId: Int, episode: Int) {
        if (malId <= 0) return
        val now = System.currentTimeMillis()
        val previous = dao.getEpisodeProgress(malId, episode)
        dao.upsertEpisodeProgress(
            previous?.copy(updatedAt = now)
                ?: EpisodeProgressEntity(
                    malId = malId,
                    episode = episode,
                    positionMs = 0L,
                    durationMs = 0L,
                    completed = false,
                    updatedAt = now,
                ),
        )
        dao.updateHistoryProgress(
            malId = malId,
            episode = episode,
            positionMs = if (previous?.completed == true) 0L else previous?.positionMs ?: 0L,
            durationMs = previous?.durationMs ?: 0L,
            updatedAt = now,
        )
        runCatching { animeX?.recordHistoryForLocal(malId, episode) }
    }

    /** Menyimpan posisi putar terakhir. Episode dianggap selesai jika sudah ditonton ≥ 92%. */
    suspend fun saveProgress(malId: Int, episode: Int, positionMs: Long, durationMs: Long) {
        if (malId <= 0 || positionMs < 0L) return
        val now = System.currentTimeMillis()
        val completed = durationMs > 0L && positionMs >= (durationMs * COMPLETED_FRACTION).toLong()
        val previous = dao.getEpisodeProgress(malId, episode)
        dao.upsertEpisodeProgress(
            EpisodeProgressEntity(
                malId = malId,
                episode = episode,
                positionMs = positionMs,
                durationMs = durationMs,
                completed = completed || previous?.completed == true,
                updatedAt = now,
            ),
        )
        dao.updateHistoryProgress(malId, episode, positionMs, durationMs, now)
    }

    suspend fun removeHistory(malId: Int) {
        runCatching { animeX?.removeHistoryForLocal(malId) }
        dao.removeHistory(malId)
        dao.removeEpisodeProgress(malId)
    }

    suspend fun clearHistory() {
        runCatching { animeX?.removeAllHistory() }
        dao.clearHistory()
        dao.clearEpisodeProgress()
    }

    private companion object {
        const val COMPLETED_FRACTION = 0.92
    }
}
