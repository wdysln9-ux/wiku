package com.kairoplay.app.data.stream

import com.kairoplay.app.data.remote.AnimeXApi

/** Mengambil episode dan server langsung dari katalog AnimeX. */
class AnimeXStreamSource(
    private val api: AnimeXApi,
) : StreamSource {
    override val name: String = "AnimeX"

    override suspend fun resolve(request: StreamRequest): String? =
        api.streamFor(request.animeTitle, request.episodeNumber, request.animeId)?.url
}
