package com.kairoplay.app.data.remote

import retrofit2.http.Body
import retrofit2.http.POST

interface AniListApi {
    @POST("/")
    suspend fun query(@Body body: GraphQlRequest): GraphQlResponse
    companion object { const val BASE_URL = "https://graphql.anilist.co/" }
}

internal object AniListQueries {
    private fun gql(text: String): String = text.replace('§', '$').trimIndent()
    private const val MEDIA_FIELDS = """
        fragment M on Media {
          idMal
          title { romaji english }
          coverImage { large color }
          format
          episodes
          status
          averageScore
          genres
          isAdult
          bannerImage
          popularity
          nextAiringEpisode { episode airingAt }
        }
    """
    val MEDIA_PAGE: String = gql("""
        query (§page: Int, §perPage: Int, §sort: [MediaSort], §status: MediaStatus, §format: MediaFormat,
               §genre: String, §tag: String, §search: String, §popMin: Int, §seasonYear: Int,
               §country: CountryCode) {
          Page(page: §page, perPage: §perPage) {
            pageInfo { hasNextPage }
            media(type: ANIME, isAdult: false, sort: §sort, status: §status, format: §format,
                  genre: §genre, tag: §tag, search: §search, popularity_greater: §popMin,
                  seasonYear: §seasonYear, countryOfOrigin: §country) {
              ...M
              startDate { year month day }
            }
          }
        }
        """ + MEDIA_FIELDS)
    val RECENT_EPISODES: String = gql("""
        query (§page: Int, §perPage: Int, §from: Int, §to: Int) {
          Page(page: §page, perPage: §perPage) {
            pageInfo { hasNextPage }
            airingSchedules(airingAt_greater: §from, airingAt_lesser: §to, sort: TIME_DESC) {
              episode
              airingAt
              media { ...M }
            }
          }
        }
        """ + MEDIA_FIELDS)
    val SCHEDULE: String = gql("""
        query (§page: Int, §perPage: Int, §from: Int, §to: Int) {
          Page(page: §page, perPage: §perPage) {
            pageInfo { hasNextPage }
            airingSchedules(airingAt_greater: §from, airingAt_lesser: §to, sort: TIME) {
              episode
              airingAt
              media { ...M }
            }
          }
        }
        """ + MEDIA_FIELDS)
    val DETAIL: String = gql("""
        query (§idMal: Int) {
          Media(idMal: §idMal, type: ANIME) {
            ...M
            description(asHtml: false)
            trailer { id site }
            externalLinks { site url type }
            season
            seasonYear
            startDate { year }
            duration
            studios(isMain: true) { nodes { name } }
            recommendations(sort: RATING_DESC, perPage: 8) { nodes { mediaRecommendation { ...M } } }
            characters(sort: ROLE, perPage: 8) {
              edges {
                role
                node { name { full } image { large } }
                voiceActors(language: JAPANESE) { name { full } image { large } }
              }
            }
          }
        }
        """ + MEDIA_FIELDS)
    val BY_IDS: String = gql("""
        query (§ids: [Int], §perPage: Int) {
          Page(page: 1, perPage: §perPage) {
            media(idMal_in: §ids, type: ANIME) { ...M }
          }
        }
        """ + MEDIA_FIELDS)
    val RECOMMENDATIONS: String = gql("""
        query (§idMal: Int) {
          Media(idMal: §idMal, type: ANIME) {
            recommendations(sort: RATING_DESC, perPage: 8) {
              nodes { mediaRecommendation { ...M } }
            }
          }
        }
        """ + MEDIA_FIELDS)
    val EPISODE_INFO: String = gql("""
        query (§idMal: Int) {
          Media(idMal: §idMal, type: ANIME) {
            status
            episodes
            nextAiringEpisode { episode airingAt }
          }
        }
        """)
}