package com.kairoplay.app.data.repository

import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.GenreSpec
import com.kairoplay.app.data.model.PagedResult
import com.kairoplay.app.data.remote.AnimeXApi
import kotlinx.coroutines.CancellationException
import java.io.IOException
import java.time.LocalDate

/**
 * Seluruh katalog KairoPlay bersumber dari AnimeX. Tidak ada fallback AniList/Jikan:
 * ID sumber disimpan pada Anime.sourceId dan dipakai untuk permintaan detail AnimeX.
 */
class AnimeRepository(
    private val animeX: AnimeXApi,
) {
    suspend fun seasonNow(page: Int, type: String?): Result<PagedResult<Anime>> =
        call { animeX.home("hot", (page - 1).coerceAtLeast(0), type) }

    suspend fun top(page: Int, type: String?): Result<PagedResult<Anime>> =
        call { animeX.explore(page, sort = "views", type = type) }

    suspend fun recentUpdates(page: Int, perPage: Int = RECENT_PAGE): Result<PagedResult<Anime>> =
        call { animeX.recentUpdates((page - 1).coerceAtLeast(0)) }

    suspend fun trending(page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> =
        call { animeX.home("hot", (page - 1).coerceAtLeast(0)) }

    suspend fun hot(page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> =
        call { animeX.home("popular", (page - 1).coerceAtLeast(0)) }

    suspend fun completed(page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> =
        call { animeX.explore(page, sort = "views", status = "completed", type = "tv") }

    suspend fun byGenre(spec: GenreSpec, page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> =
        call { animeX.explore(page, sort = "views", genre = spec.genre, tag = spec.tag) }

    suspend fun upcoming(page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> =
        call { animeX.explore(page, sort = "views", status = "upcoming") }

    suspend fun topRated(page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> =
        call { animeX.explore(page, sort = "score") }

    suspend fun byYear(year: Int, page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> =
        call { animeX.explore(page, sort = "views", year = year) }

    suspend fun byCountry(countryCode: String, page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> =
        call { animeX.explore(page, sort = "views", country = countryCode) }

    suspend fun alphabetical(page: Int, perPage: Int = PAGE): Result<PagedResult<Anime>> =
        call { animeX.explore(page, sort = "title") }

    suspend fun schedule(date: LocalDate, page: Int): Result<PagedResult<Anime>> =
        call {
            val day = DAYS[date.dayOfWeek.value - 1]
            PagedResult(animeX.schedule(day), false)
        }

    suspend fun byIds(ids: List<Int>): Result<List<Anime>> = call {
        ids.mapNotNull { id -> animeX.detail(id) }
    }

    suspend fun search(query: String, page: Int, type: String?): Result<PagedResult<Anime>> =
        call { animeX.search(query, (page - 1).coerceAtLeast(0), type) }

    /** Gunakan ID asli AnimeX bila tersedia; parameter Int hanya untuk data lokal lama. */
    suspend fun detail(anime: Anime): Result<Anime> = call {
        val detail = anime.sourceId?.takeIf { it.isNotBlank() }
            ?.let { animeX.detail(it)?.movie?.compatibilityAnime }
            ?: animeX.detail(anime.malId)
        detail ?: throw IOException("Anime tidak ditemukan di AnimeX.")
    }

    suspend fun detail(sourceId: String): Result<Anime> = call {
        animeX.detail(sourceId)?.movie?.compatibilityAnime
            ?: throw IOException("Anime tidak ditemukan di AnimeX.")
    }

    suspend fun detail(malId: Int): Result<Anime> = call {
        animeX.detail(malId)
            ?: throw IOException("Anime tidak ditemukan di AnimeX.")
    }

    suspend fun airedEpisodeCount(sourceId: String): Result<Int> = call {
        animeX.episodes(sourceId).mapNotNull { it.index?.toIntOrNull() }.maxOrNull() ?: 0
    }

    suspend fun airedEpisodeCount(malId: Int): Result<Int> = call {
        val sourceId = animeX.sourceIdForLocal(malId) ?: malId.toString()
        animeX.episodes(sourceId).mapNotNull { it.index?.toIntOrNull() }.maxOrNull() ?: 0
    }

    private suspend fun <T> call(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private companion object {
        val DAYS = listOf("SENIN", "SELASA", "RABU", "KAMIS", "JUMAT", "SABTU", "MINGGU")
        const val PAGE = 24
        const val RECENT_PAGE = 30
    }
}
