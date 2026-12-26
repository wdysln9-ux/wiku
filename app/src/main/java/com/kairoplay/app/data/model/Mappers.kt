package com.kairoplay.app.data.model

import com.kairoplay.app.data.local.AnimeHistoryEntity
import com.kairoplay.app.data.local.EpisodeProgressEntity
import com.kairoplay.app.data.local.SubscriptionEntity
import com.kairoplay.app.data.local.WatchlistEntity
fun Anime.toWatchlistEntity(now: Long): WatchlistEntity = WatchlistEntity(
    malId = malId,
    title = title,
    imageUrl = imageUrl,
    type = type,
    episodes = episodes,
    status = status,
    score = score,
    addedAt = now,
)

fun WatchlistEntity.toAnime(): Anime = Anime(
    malId = malId,
    title = title,
    imageUrl = imageUrl,
    type = type,
    episodes = episodes,
    status = status,
    score = score,
)

fun AnimeHistoryEntity.toHistoryItem(): HistoryItem = HistoryItem(
    anime = Anime(
        malId = malId,
        title = title,
        imageUrl = imageUrl,
        type = type,
        episodes = episodes,
        status = status,
        score = score,
    ),
    lastEpisode = lastEpisode,
    positionMs = positionMs,
    durationMs = durationMs,
    updatedAt = updatedAt,
)

fun EpisodeProgressEntity.toDomain(): EpisodeProgress = EpisodeProgress(
    episode = episode,
    positionMs = positionMs,
    durationMs = durationMs,
    completed = completed,
)

fun SubscriptionEntity.toDomain(): Subscription = Subscription(
    malId = malId,
    title = title,
    imageUrl = imageUrl,
    knownEpisodes = knownEpisodes,
    subscribedAt = subscribedAt,
)
