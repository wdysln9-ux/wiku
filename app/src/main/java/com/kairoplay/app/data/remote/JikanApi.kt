package com.kairoplay.app.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface JikanApi {
    @GET("seasons/now")
    suspend fun seasonsNow(@Query("page") page: Int, @Query("limit") limit: Int = PAGE_SIZE, @Query("filter") filter: String? = null, @Query("sfw") sfw: Boolean = true): JikanListResponse<AnimeDto>
    @GET("top/anime")
    suspend fun topAnime(@Query("page") page: Int, @Query("limit") limit: Int = PAGE_SIZE, @Query("type") type: String? = null, @Query("filter") filter: String? = null, @Query("sfw") sfw: Boolean = true): JikanListResponse<AnimeDto>
    @GET("anime")
    suspend fun browseAnime(@Query("page") page: Int, @Query("limit") limit: Int = PAGE_SIZE, @Query("type") type: String? = null, @Query("status") status: String? = null, @Query("order_by") orderBy: String? = null, @Query("sort") sort: String? = null, @Query("sfw") sfw: Boolean = true): JikanListResponse<AnimeDto>
    @GET("schedules")
    suspend fun schedule(@Query("filter") day: String, @Query("page") page: Int, @Query("limit") limit: Int = PAGE_SIZE, @Query("sfw") sfw: Boolean = true): JikanListResponse<AnimeDto>
    @GET("anime")
    suspend fun searchAnime(@Query("q") query: String, @Query("page") page: Int, @Query("limit") limit: Int = PAGE_SIZE, @Query("type") type: String? = null, @Query("sfw") sfw: Boolean = true): JikanListResponse<AnimeDto>
    @GET("anime/{id}/full")
    suspend fun animeFull(@Path("id") id: Int): JikanItemResponse<AnimeDto>
    @GET("anime/{id}/episodes")
    suspend fun episodes(@Path("id") id: Int, @Query("page") page: Int = 1): JikanListResponse<EpisodeDto>
    companion object { const val BASE_URL = "https://api.jikan.moe/v4/"; const val PAGE_SIZE = 24 }
}