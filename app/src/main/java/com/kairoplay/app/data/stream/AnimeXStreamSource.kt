package com.kairoplay.app.data.stream

import com.kairoplay.app.data.remote.AnimeXApi

/** Mengambil episode dan server langsung dari katalog AnimeX. */
class AnimeXStreamSource(
    private val api: AnimeXApi,
) : DetailedStreamSource {
    override val name: String = "AnimeX"

    override suspend fun resolveDetailed(request: StreamRequest): ResolvedStream? {
        val server = api.streamFor(request.animeTitle, request.episodeNumber, request.animeId) ?: return null
        val headers = buildMap {
            putAll(server.headers)
            server.referer?.takeIf { it.isNotBlank() }?.let { put("Referer", it) }
        }
        val path = server.url.substringBefore('?').substringBefore('#').lowercase()
        val kind = when {
            path.endsWith(".m3u8") -> StreamKind.HLS
            path.endsWith(".mp4") || path.endsWith(".m4v") || path.endsWith(".webm") -> StreamKind.PROGRESSIVE
            else -> StreamKind.AUTO
        }
        return ResolvedStream(server.url, name, isFallback, kind, headers)
    }
}
