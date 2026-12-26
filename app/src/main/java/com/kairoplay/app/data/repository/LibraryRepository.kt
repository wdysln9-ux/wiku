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
import org.json.JSONArray
import org.json.JSONObject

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
        dao.removeHistory(malId)
        dao.removeEpisodeProgress(malId)
    }

    suspend fun clearHistory() {
        dao.clearHistory()
        dao.clearEpisodeProgress()
    }


    /** JSON backup lokal berisi SEMUA judul dan seluruh progres episode. */
    suspend fun exportHistoryBackup(): String {
        val root = JSONObject()
            .put("format", "wiku-watch-history")
            .put("version", 1)
            .put("exportedAt", System.currentTimeMillis())
        val titles = JSONArray()
        dao.getAllHistoryForBackup().forEach { item ->
            titles.put(JSONObject()
                .put("malId", item.malId)
                .put("title", item.title)
                .put("imageUrl", item.imageUrl)
                .put("type", item.type)
                .put("episodes", item.episodes)
                .put("status", item.status)
                .put("score", item.score)
                .put("lastEpisode", item.lastEpisode)
                .put("positionMs", item.positionMs)
                .put("durationMs", item.durationMs)
                .put("updatedAt", item.updatedAt))
        }
        val episodes = JSONArray()
        dao.getAllEpisodeProgressForBackup().forEach { item ->
            episodes.put(JSONObject()
                .put("malId", item.malId)
                .put("episode", item.episode)
                .put("positionMs", item.positionMs)
                .put("durationMs", item.durationMs)
                .put("completed", item.completed)
                .put("updatedAt", item.updatedAt))
        }
        root.put("animeHistory", titles)
        root.put("episodeProgress", episodes)
        return root.toString(2)
    }

    /** Impor mengganti seluruh riwayat yang ada; watchlist dan data lain tidak disentuh. */
    suspend fun importHistoryBackup(json: String) {
        val root = JSONObject(json)
        require(root.optString("format") == "wiku-watch-history" && root.optInt("version") == 1) {
            "Format file backup tidak dikenali."
        }
        val titles = root.optJSONArray("animeHistory") ?: JSONArray()
        val episodes = root.optJSONArray("episodeProgress") ?: JSONArray()
        require(titles.length() <= 100_000 && episodes.length() <= 1_000_000) {
            "File backup terlalu besar."
        }
        fun JSONObject.nullableString(key: String): String? =
            if (isNull(key) || !has(key)) null else optString(key)
        fun JSONObject.nullableInt(key: String): Int? =
            if (isNull(key) || !has(key)) null else optInt(key)
        fun JSONObject.nullableDouble(key: String): Double? =
            if (isNull(key) || !has(key)) null else optDouble(key)

        val historyItems = buildList {
            for (i in 0 until titles.length()) {
                val item = titles.getJSONObject(i)
                val malId = item.getInt("malId")
                require(malId > 0)
                add(AnimeHistoryEntity(
                    malId = malId,
                    title = item.getString("title"),
                    imageUrl = item.nullableString("imageUrl"),
                    type = item.nullableString("type"),
                    episodes = item.nullableInt("episodes"),
                    status = item.nullableString("status"),
                    score = item.nullableDouble("score"),
                    lastEpisode = item.optInt("lastEpisode"),
                    positionMs = item.optLong("positionMs"),
                    durationMs = item.optLong("durationMs"),
                    updatedAt = item.optLong("updatedAt"),
                ))
            }
        }
        val progressItems = buildList {
            for (i in 0 until episodes.length()) {
                val item = episodes.getJSONObject(i)
                val malId = item.getInt("malId")
                val episode = item.getInt("episode")
                require(malId > 0 && episode > 0)
                add(EpisodeProgressEntity(
                    malId = malId,
                    episode = episode,
                    positionMs = item.optLong("positionMs"),
                    durationMs = item.optLong("durationMs"),
                    completed = item.optBoolean("completed"),
                    updatedAt = item.optLong("updatedAt"),
                ))
            }
        }
        require(historyItems.map { it.malId }.distinct().size == historyItems.size) {
            "File backup memiliki data anime duplikat."
        }
        require(progressItems.map { it.malId to it.episode }.distinct().size == progressItems.size) {
            "File backup memiliki data episode duplikat."
        }
        dao.replaceHistoryBackup(historyItems, progressItems)
    }

    private companion object {
        const val COMPLETED_FRACTION = 0.92
    }
}
