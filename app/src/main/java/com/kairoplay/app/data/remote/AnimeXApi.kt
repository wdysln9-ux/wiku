package com.kairoplay.app.data.remote

import android.content.Context
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.PagedResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.FormBody
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Client katalog Alpha API milik AnimeX.
 *
 * Alpha mewajibkan guest token untuk endpoint publik. Token diminta melalui auth/guest,
 * disimpan sementara, lalu dikirim pada setiap permintaan sebagai X-Guest-Token.
 *
 * Catatan: ID katalog AnimeX tidak otomatis sama dengan MAL ID. Pemetaan ke model KairoPlay
 * masih kompatibilitas sementara; detail berbasis ID eksternal perlu migrasi source-id terpisah.
 */
/** Model data AnimeX memakai ID string asli dari server. */
data class AnimeXDetail(
    val movie: AnimeXItem?,
    val seasons: List<AnimeXItem>,
    val currentEpisode: AnimeXEpisode?,
    val isFavorite: Boolean,
)

data class AnimeXItem(val id: String, val title: String, val compatibilityAnime: Anime?)

data class AnimeXEpisode(
    val id: String,
    val index: String?,
    val title: String?,
    val overview: String?,
    val image: String?,
    val movieId: String?,
)

data class AnimeXServer(
    val id: String?,
    val name: String,
    val quality: String?,
    val url: String,
    val type: String?,
    val referer: String?,
    val headers: Map<String, String>,
)

data class AnimeXHistoryRecord(val anime: Anime, val episode: Int)

class AnimeXApi(context: Context) {
    private val idPrefs = context.applicationContext.getSharedPreferences("animex_source_ids", Context.MODE_PRIVATE)
    private val accountPrefs = context.applicationContext.getSharedPreferences("animex_account", Context.MODE_PRIVATE)
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val guestMutex = Mutex()
    private val accountRefreshMutex = Mutex()

    @Volatile private var guestToken: String? = null
    @Volatile private var guestRefreshAtMs: Long = 0L

    /**
     * Endpoint katalog beranda AnimeX bersifat per-section: 3/2/home/{section}.
     * Endpoint data/home/list hanya mengembalikan ringkasan seluruh beranda dan bukan
     * endpoint untuk mengambil halaman katalog per kategori.
     */
    suspend fun home(section: String, page: Int = 0, type: String? = null): PagedResult<Anime> {
        require(section.matches(Regex("[a-z_]+"))) { "Kategori beranda AnimeX tidak valid." }
        val params = buildMap {
            put("limit", "30")
            if (page > 0) put("page", page.toString())
            // Endpoint resmi home/{section} tidak memakai parameter type.
        }
        return requestList("3/2/home/$section", params)
    }

    suspend fun popular(page: Int = 0): PagedResult<Anime> =
        explore(page, sort = "views")

    suspend fun explore(
        page: Int,
        sort: String = "views",
        keyword: String? = null,
        type: String? = null,
        status: String? = null,
        genre: String? = null,
        tag: String? = null,
        year: Int? = null,
        country: String? = null,
    ): PagedResult<Anime> = requestList("3/2/explore/movie", buildMap {
        put("page", (page - 1).coerceAtLeast(0).toString())
        put("sort", sort)
        if (!keyword.isNullOrBlank()) put("keyword", keyword)
        if (!type.isNullOrBlank()) put("type", type)
        if (!status.isNullOrBlank()) put("status", status)
        if (!genre.isNullOrBlank()) put("genre", genre)
        if (!tag.isNullOrBlank()) put("tag", tag)
        if (year != null) put("year", year.toString())
        if (!country.isNullOrBlank()) put("country", country)
    })

    suspend fun recentUpdates(page: Int = 0): PagedResult<Anime> =
        requestList("data/home/list_new_episode", mapOf("page" to page.toString(), "limit" to "30"))

    suspend fun search(query: String, page: Int = 0, type: String? = null): PagedResult<Anime> =
        explore(page + 1, sort = "views", keyword = query, type = type)

    suspend fun schedule(day: String): List<Anime> =
        requestList("3/2/schedule/data", mapOf("day" to day, "page" to "1", "limit" to "50"), scheduleDay = day).items

    suspend fun detail(id: String): AnimeXDetail? {
        requireSafeId(id)
        val root = get("3/2/movie/detail/$id", emptyMap())
        val data = root.obj("data") ?: root
        val movie = data.obj("movie") ?: data
        val seasons = data.array("season")?.mapNotNull { (it as? JsonObject)?.toAnimeXItem() }.orEmpty()
        val currentEpisode = data.obj("episode")?.toAnimeXEpisode()
        return AnimeXDetail(movie.toAnimeXItem(), seasons, currentEpisode, data.bool("is_fav") ?: false)
    }

    /** Detail kompatibilitas lama; ID wajib tetap ID AnimeX, bukan hasil konversi MAL. */
    suspend fun detail(id: Int): Anime? = detail(idPrefs.getString(id.toString(), null) ?: id.toString())?.movie?.compatibilityAnime
    fun sourceIdForLocal(localId: Int): String? = idPrefs.getString(localId.toString(), null)
    fun imageUrl(raw: String?): String? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() && !it.equals("null", true) } ?: return null
        if (value.startsWith("http://", true) || value.startsWith("https://", true) || value.startsWith("//")) {
            return absoluteImage(value)
        }
        val pokemonId = value.toIntOrNull()
        if (pokemonId != null && pokemonId >= 0) {
            return "https://animein.net/assets/images/pokemon/pk_" + pokemonId.toString().padStart(3, '0') + ".gif"
        }
        if (value.startsWith("pk_", true)) {
            return "https://animein.net/assets/images/pokemon/" + (if (value.endsWith(".gif", true)) value else value + ".gif")
        }
        return absoluteImage(value)
    }


    suspend fun episodes(movieId: String, page: Int? = null): List<AnimeXEpisode> {
        requireSafeId(movieId)
        val params = if (page != null && page > 0) mapOf("page" to page.toString()) else emptyMap()
        val root = get("3/2/movie/episode/$movieId", params)
        val data = root["data"]
        val array = when (data) {
            is JsonArray -> data
            is JsonObject -> data["episode"] as? JsonArray
            else -> null
        } ?: root["episode"] as? JsonArray
        return array?.mapNotNull { (it as? JsonObject)?.toAnimeXEpisode() }.orEmpty()
    }

    suspend fun servers(episodeId: String): List<AnimeXServer> {
        requireSafeId(episodeId)
        val path = "3/2/episode/streamnew/$episodeId"
        val account = currentAccount()
        val root = try {
            execute("GET", path, emptyMap(), null, ensureGuestToken(), bearer = account?.accessToken)
        } catch (first: IOException) {
            if (!first.message.orEmpty().contains("401") || account == null) throw first
            val refreshed = refreshAccount() ?: throw first
            execute("GET", path, emptyMap(), null, ensureGuestToken(force = true), bearer = refreshed.accessToken)
        }
        val data = root.obj("data") ?: root
        val rows = (data["server"] as? JsonArray)
            ?: (data.obj("stream")?.get("server") as? JsonArray)
            ?: (root["server"] as? JsonArray)
        return rows?.mapNotNull { (it as? JsonObject)?.toAnimeXServer() }
            ?.filter { it.url.isNotBlank() }
            .orEmpty()
    }

    /** Prioritaskan ID AnimeX yang sudah tersimpan; pencarian judul hanya menjadi fallback. */
    suspend fun streamFor(title: String, episodeNumber: Int, localAnimeId: Int? = null): AnimeXServer? {
        if (title.isBlank() || episodeNumber < 1) return null
        val mappedId = localAnimeId?.let(::sourceIdForLocal)
        val movieId = mappedId ?: run {
            val results = search(title, 0).items
            val normalized = title.trim().lowercase()
            results.firstOrNull { it.title.trim().lowercase() == normalized }?.sourceId
                ?: results.firstOrNull()?.sourceId
        } ?: return null
        val episode = episodes(movieId).firstOrNull {
            Regex("\\d+").find(it.index.orEmpty())?.value?.toIntOrNull() == episodeNumber
        } ?: return null
        return servers(episode.id).firstOrNull { server ->
            val type = server.type.orEmpty().lowercase()
            val url = server.url.substringBefore('?').lowercase()
            type in setOf("direct", "hls", "mp4") ||
                url.endsWith(".m3u8") || url.endsWith(".mp4")
        }
    }

    data class AccountSession(val userId: String, val username: String?, val email: String?, val accessToken: String, val refreshToken: String?, val expiresAtMs: Long, val refreshAtMs: Long)

    fun currentAccount(): AccountSession? {
        val access = accountPrefs.getString("access_token", null)?.takeIf { it.isNotBlank() } ?: return null
        val userId = accountPrefs.getString("user_id", null)?.takeIf { it.isNotBlank() } ?: return null
        return AccountSession(userId, accountPrefs.getString("username", null), accountPrefs.getString("email", null),
            access, accountPrefs.getString("refresh_token", null), accountPrefs.getLong("expires_at", 0L), accountPrefs.getLong("refresh_at", 0L))
    }

    suspend fun signIn(usernameOrEmail: String, password: String): AccountSession {
        val root = execute("POST", "auth/login", emptyMap(), null, null,
            form = mapOf("username_or_email" to usernameOrEmail.trim(), "password" to password, "device_name" to androidDeviceName()), includeGuest = false)
        return saveAccount(root)
    }

    suspend fun register(username: String, email: String, password: String): String {
        val root = execute("POST", "auth/register", emptyMap(), null, null,
            form = mapOf("username" to username.trim(), "email" to email.trim(), "password" to password, "pokemon" to "152"), includeGuest = false)
        return root.str("message") ?: root.obj("data")?.str("message") ?: "Pendaftaran berhasil."
    }

    suspend fun recoverAccount(email: String): String {
        val root = execute("POST", "auth/forget", emptyMap(), null, null, form = mapOf("email" to email.trim()), includeGuest = false)
        return root.str("message") ?: root.obj("data")?.str("message") ?: "Permintaan pemulihan dikirim."
    }

    suspend fun signOut() {
        val token = currentAccount()?.accessToken
        accountPrefs.edit().clear().apply()
        if (!token.isNullOrBlank()) runCatching {
            execute("POST", "auth/logout", emptyMap(), null, null, bearer = token, includeGuest = false)
        }
    }

    suspend fun refreshAccount(): AccountSession? = accountRefreshMutex.withLock {
        val current = currentAccount() ?: return@withLock null
        val refresh = current.refreshToken?.takeIf { it.isNotBlank() } ?: return@withLock null
        // Request lain mungkin sudah memperbarui token saat kita menunggu mutex.
        val latest = currentAccount() ?: return@withLock null
        if (latest.accessToken != current.accessToken && latest.refreshAtMs > System.currentTimeMillis()) {
            return@withLock latest
        }
        val root = execute("POST", "auth/refresh", emptyMap(),
            buildJsonObject { put("refresh_token", refresh) }.toString(), null, includeGuest = false)
        saveAccount(root, latest)
    }

    // Endpoint sosial resmi AnimeX (lihat NativeCore path dan UserApiSocial pada AnimeX-App).
    suspend fun movieDiscussions(movieId: String, page: Int = 1): JsonObject {
        requireSafeId(movieId)
        return get("data/movie/discussion/list", mapOf("id_movie" to movieId, "page" to page.toString()))
    }

    suspend fun postMovieDiscussion(movieId: String, text: String): JsonObject {
        requireSafeId(movieId)
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        return execute("POST", "data/movie/discussion/do", emptyMap(), null, ensureGuestToken(),
            form = mapOf("text" to text.trim(), "id_movie" to movieId), multipartForm = true, bearer = account.accessToken)
    }

    suspend fun deleteMovieDiscussion(id: String) {
        requireSafeId(id)
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "data/movie/discussion/delete", emptyMap(), null, ensureGuestToken(),
            form = mapOf("id_movie_discussion" to id), bearer = account.accessToken)
    }

    suspend fun editMovieDiscussion(movieId: String, id: String, text: String) {
        requireSafeId(movieId); requireSafeId(id)
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "data/movie/discussion/edit_do", emptyMap(), null, ensureGuestToken(),
            form = mapOf("text" to text.trim(), "id_movie_discussion" to id, "id_movie" to movieId), bearer = account.accessToken)
    }

    suspend fun reportMovieDiscussion(id: String) {
        requireSafeId(id)
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "data/movie/discussion/report", emptyMap(), null, ensureGuestToken(),
            form = mapOf("id_discussion" to id), bearer = account.accessToken)
    }

    suspend fun episodeComments(episodeId: String, page: Int = 0, sort: String = "top"): JsonObject {
        requireSafeId(episodeId)
        return execute("GET", "3/2/comment/data",
            mapOf("id_episode" to episodeId, "page" to page.coerceAtLeast(0).toString(), "sort" to sort),
            null, ensureGuestToken(), bearer = currentAccount()?.accessToken)
    }

    suspend fun postEpisodeComment(episodeId: String, text: String) {
        requireSafeId(episodeId)
        require(text.isNotBlank()) { "Komentar tidak boleh kosong." }
        execute("POST", "3/2/comment/do", emptyMap(), null, ensureGuestToken(),
            form = mapOf("text" to text.trim(), "id_episode" to episodeId), multipartForm = true,
            bearer = currentAccount()?.accessToken)
    }

    suspend fun deleteEpisodeComment(commentId: String) {
        requireSafeId(commentId)
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "3/2/comment/delete", emptyMap(), null, ensureGuestToken(),
            form = mapOf("id_comment" to commentId), bearer = account.accessToken)
    }

    suspend fun editEpisodeComment(episodeId: String, commentId: String, text: String) {
        requireSafeId(episodeId); requireSafeId(commentId)
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "3/2/comment/edit_do", emptyMap(), null, ensureGuestToken(),
            form = mapOf("text" to text.trim(), "id_comment" to commentId, "id_episode" to episodeId),
            bearer = account.accessToken)
    }

    suspend fun episodeCommentAction(commentId: String, type: String) {
        requireSafeId(commentId)
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "3/2/comment/action", emptyMap(), null, ensureGuestToken(),
            form = mapOf("id_comment" to commentId, "type" to type), bearer = account.accessToken)
    }

    suspend fun episodeCommentReplies(commentId: String, page: Int = 1, sort: String = "new"): JsonObject {
        requireSafeId(commentId)
        return execute("GET", "data/comment_replay/data",
            mapOf("id_comment" to commentId, "page" to page.toString(), "sort" to sort),
            null, ensureGuestToken(), bearer = currentAccount()?.accessToken)
    }

    suspend fun postEpisodeReply(commentId: String, text: String) {
        requireSafeId(commentId)
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "data/comment_replay/do", emptyMap(), null, ensureGuestToken(),
            form = mapOf("id_comment" to commentId, "text" to text.trim()), multipartForm = true, bearer = account.accessToken)
    }

    suspend fun editEpisodeReply(replyId: String, text: String) {
        requireSafeId(replyId)
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "data/comment_replay/edit_do", emptyMap(), null, ensureGuestToken(),
            form = mapOf("id_comment_replay" to replyId, "text" to text.trim()), bearer = account.accessToken)
    }

    suspend fun deleteEpisodeReply(replyId: String) {
        requireSafeId(replyId)
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "data/comment_replay/delete", emptyMap(), null, ensureGuestToken(),
            form = mapOf("id_comment_replay" to replyId), bearer = account.accessToken)
    }

    suspend fun reportEpisodeReply(replyId: String) {
        requireSafeId(replyId)
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "data/comment_replay/report", emptyMap(), null, ensureGuestToken(),
            form = mapOf("id_comment_replay" to replyId), bearer = account.accessToken)
    }

    suspend fun reportEpisodeComment(commentId: String) {
        requireSafeId(commentId)
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "3/2/comment/report", emptyMap(), null, ensureGuestToken(),
            form = mapOf("id_comment" to commentId), bearer = account.accessToken)
    }

    suspend fun globalChat(highestId: String? = null, lowestId: String? = null): JsonObject {
        val query = buildMap {
            highestId?.takeIf { it.isNotBlank() }?.let { put("highest_id", it) }
            lowestId?.takeIf { it.isNotBlank() }?.let { put("lowest_id", it) }
        }
        return execute("GET", "3/2/chat/data", query, null, ensureGuestToken(),
            bearer = currentAccount()?.accessToken)
    }

    suspend fun sendGlobalChat(text: String, replyToId: String? = null, movieId: String? = null) {
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        val fields = buildMap {
            put("text", text.trim())
            put("id_chat_replay", replyToId?.takeIf { it.isNotBlank() } ?: "0")
            movieId?.takeIf { it.isNotBlank() }?.let { put("id_movie", it) }
        }
        execute("POST", "3/2/chat/do", emptyMap(), null, ensureGuestToken(),
            form = fields, multipartForm = true, bearer = account.accessToken)
    }

    suspend fun editGlobalChat(chatId: String, text: String) {
        requireSafeId(chatId)
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "3/2/chat/edit_do", emptyMap(), null, ensureGuestToken(),
            form = mapOf("id_chat" to chatId, "text" to text.trim()), bearer = account.accessToken, allowNonJsonSuccess = true)
    }

    suspend fun deleteGlobalChat(chatId: String) {
        requireSafeId(chatId)
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "3/2/chat/delete", emptyMap(), null, ensureGuestToken(),
            form = mapOf("id_chat" to chatId), bearer = account.accessToken, allowNonJsonSuccess = true)
    }

    suspend fun reportGlobalChat(chatId: String) {
        requireSafeId(chatId)
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "3/2/chat/report", emptyMap(), null, ensureGuestToken(),
            form = mapOf("id_chat" to chatId), bearer = account.accessToken, allowNonJsonSuccess = true)
    }

    suspend fun accountProfile(): JsonObject {
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        return execute("GET", "3/2/user/profile/data", emptyMap(), null, ensureGuestToken(), bearer = account.accessToken)
    }

    suspend fun setFavorite(movieId: String, favorite: Boolean) {
        requireSafeId(movieId)
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", if (favorite) "3/2/user/favorite/do" else "3/2/user/favorite/un",
            emptyMap(), null, ensureGuestToken(), form = mapOf("id_movie" to movieId), bearer = account.accessToken)
    }

    suspend fun updateUsername(username: String) {
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "3/2/user/profile/username", emptyMap(), null, ensureGuestToken(),
            form = mapOf("username" to username.trim()), bearer = account.accessToken)
        accountPrefs.edit().putString("username", username.trim()).apply()
    }

    suspend fun updateEmail(email: String) {
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "3/2/user/profile/email", emptyMap(), null, ensureGuestToken(),
            form = mapOf("email" to email.trim()), bearer = account.accessToken)
        accountPrefs.edit().putString("email", email.trim()).apply()
    }

    suspend fun updatePassword(oldPassword: String, newPassword: String) {
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "3/2/user/profile/password", emptyMap(), null, ensureGuestToken(),
            form = mapOf("pass_old" to oldPassword, "pass_new" to newPassword), bearer = account.accessToken)
        accountPrefs.edit().clear().apply()
    }

    suspend fun setFavoriteShare(shared: Boolean) {
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        execute("POST", "3/2/user/favorite/share", emptyMap(), null, ensureGuestToken(),
            form = mapOf("flag" to if (shared) "Y" else "N"), bearer = account.accessToken)
    }

    suspend fun favoriteMovies(page: Int = 0): JsonObject {
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        return execute("GET", "3/2/user/favorite/movie", mapOf("page" to page.toString()), null, ensureGuestToken(), bearer = account.accessToken)
    }

    suspend fun favoriteAnimeItems(page: Int = 0): List<Anime> {
        val root = favoriteMovies(page)
        val data = root.obj("data") ?: root
        val items = (root["data"] as? JsonArray)
            ?: data.array("movie") ?: data.array("list") ?: data.array("data") ?: data.array("items")
            ?: root.array("list") ?: root.array("movie")
            ?: return emptyList()
        return items.mapNotNull { (it as? JsonObject)?.toAnimeXItem()?.compatibilityAnime }
            .distinctBy { it.sourceId ?: it.malId.toString() }
    }

    suspend fun historyMovies(): JsonObject {
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        return execute("GET", "3/2/user/history/movie", emptyMap(), null, ensureGuestToken(), bearer = account.accessToken)
    }

    suspend fun historyEpisodes(): JsonObject {
        val account = currentAccount() ?: throw IOException("Masuk terlebih dahulu.")
        return execute("GET", "3/2/user/history/episode", emptyMap(), null, ensureGuestToken(), bearer = account.accessToken)
    }

    suspend fun historyRecords(): List<AnimeXHistoryRecord> {
        val movieRoot = historyMovies()
        val episodeRoot = historyEpisodes()
        fun rows(root: JsonObject): List<JsonObject> {
            val data = root.obj("data")
            val array = (root["data"] as? JsonArray)
                ?: data?.array("list") ?: data?.array("data") ?: data?.array("items") ?: data?.array("movie")
                ?: data?.array("episode") ?: root.array("list") ?: root.array("movie")
                ?: root.array("episode") ?: return emptyList()
            return array.mapNotNull { it as? JsonObject }
        }
        val episodeByMovie = rows(episodeRoot).mapNotNull { row ->
            val movieId = row.str("id_movie") ?: return@mapNotNull null
            val index = row.str("index")?.toIntOrNull() ?: return@mapNotNull null
            movieId to index
        }.groupBy({ it.first }, { it.second })
        return rows(movieRoot).mapNotNull { row ->
            val anime = row.toAnimeXItem()?.compatibilityAnime ?: return@mapNotNull null
            val movieId = row.str("id") ?: anime.sourceId ?: return@mapNotNull null
            val episode = episodeByMovie[movieId]?.maxOrNull()
                ?: row.str("index", "episode_index")?.toIntOrNull()
                ?: 1
            AnimeXHistoryRecord(anime, episode.coerceAtLeast(1))
        }
    }

    suspend fun recordHistory(episodeId: String, movieId: String) {
        requireSafeId(episodeId); requireSafeId(movieId)
        val account = currentAccount() ?: return
        execute("POST", "3/2/user/history/do", emptyMap(), null, ensureGuestToken(),
            form = mapOf("id_episode" to episodeId, "id_movie" to movieId), bearer = account.accessToken)
    }

    suspend fun removeAllHistory() {
        val account = currentAccount() ?: return
        val root = historyEpisodes()
        val data = root.obj("data")
        val rows = (root["data"] as? JsonArray)
            ?: data?.array("list") ?: data?.array("data") ?: data?.array("episode")
            ?: root.array("list") ?: root.array("episode") ?: return
        rows.mapNotNull { (it as? JsonObject)?.str("id_history") }
            .distinct()
            .forEach { historyId ->
                execute("POST", "3/2/user/history/remove", emptyMap(), null, ensureGuestToken(),
                    form = mapOf("id" to historyId), bearer = account.accessToken, allowNonJsonSuccess = true)
            }
    }

    suspend fun removeHistoryForLocal(localId: Int) {
        val account = currentAccount() ?: return
        val movieId = sourceIdForLocal(localId) ?: return
        val root = historyEpisodes()
        val data = root.obj("data")
        val rows = (root["data"] as? JsonArray)
            ?: data?.array("list") ?: data?.array("data") ?: data?.array("episode")
            ?: root.array("list") ?: root.array("episode") ?: return
        rows.mapNotNull { it as? JsonObject }
            .filter { it.str("id_movie") == movieId }
            .mapNotNull { it.str("id_history") }
            .distinct()
            .forEach { historyId ->
                execute("POST", "3/2/user/history/remove", emptyMap(), null, ensureGuestToken(),
                    form = mapOf("id" to historyId), bearer = account.accessToken, allowNonJsonSuccess = true)
            }
    }

    suspend fun removeHistoryEpisodeForLocal(localId: Int, episodeNumber: Int) {
        val account = currentAccount() ?: return
        val movieId = sourceIdForLocal(localId) ?: return
        val root = historyEpisodes()
        val data = root.obj("data")
        val rows = (root["data"] as? JsonArray)
            ?: data?.array("list") ?: data?.array("data") ?: data?.array("episode")
            ?: root.array("list") ?: root.array("episode") ?: return
        rows.mapNotNull { it as? JsonObject }
            .filter { it.str("id_movie") == movieId && it.str("index")?.toIntOrNull() == episodeNumber }
            .mapNotNull { it.str("id_history") }
            .distinct()
            .forEach { historyId ->
                execute("POST", "3/2/user/history/remove", emptyMap(), null, ensureGuestToken(),
                    form = mapOf("id" to historyId), bearer = account.accessToken, allowNonJsonSuccess = true)
            }
    }

    suspend fun recordHistoryForLocal(localId: Int, episodeNumber: Int) {
        val movieId = sourceIdForLocal(localId) ?: return
        val account = currentAccount() ?: return
        val episodeList = episodes(movieId)
        val target = episodeList.firstOrNull { it.index?.toIntOrNull() == episodeNumber }
            ?: episodeList.getOrNull((episodeNumber - 1).coerceAtLeast(0))
            ?: return
        val episodeId = target.id
        if (episodeId.isNotBlank()) recordHistory(episodeId, movieId)
    }

    private fun saveAccount(root: JsonObject, previous: AccountSession? = null): AccountSession {
        val data = root.obj("data") ?: root
        val tokens = data.obj("tokens") ?: root.obj("tokens") ?: data
        val user = data.obj("user") ?: root.obj("user") ?: JsonObject(emptyMap())
        val access = tokens.str("access_token", "accessToken", "token")
            ?: data.str("access_token", "accessToken")
            ?: root.str("access_token", "accessToken")
            ?: throw IOException(root.str("message") ?: "Login AnimeX gagal.")
        val refresh = tokens.str("refresh_token", "refreshToken")
            ?: data.str("refresh_token", "refreshToken")
            ?: root.str("refresh_token", "refreshToken")
            ?: previous?.refreshToken
        val tokenExpiry = tokens.str("expires_at", "expiresAt", "exp")?.toLongOrNull()
            ?.let { if (it > 10_000_000_000L) it else it * 1_000L }
            ?: accessTokenExpiry(access)
        val expiresIn = tokens.str("expires_in", "expiresIn")?.toLongOrNull()?.takeIf { it > 0L }
            ?: tokenExpiry?.let { ((it - System.currentTimeMillis()) / 1_000L).coerceAtLeast(60L) }
            ?: 3_600L
        val refreshAfter = tokens.str("refresh_after", "refreshAfter")?.toLongOrNull()?.takeIf { it > 0L }
            ?: (expiresIn - 60L).coerceAtLeast(expiresIn / 2L).coerceAtLeast(30L)
        val userId = user.str("id") ?: previous?.userId ?: throw IOException("Respons login AnimeX tidak memiliki ID akun.")
        val username = user.str("username") ?: previous?.username
        val email = user.str("email") ?: previous?.email
        val now = System.currentTimeMillis()
        val expiry = tokenExpiry?.takeIf { it > now } ?: now + expiresIn * 1_000L
        val refreshAt = minOf(now + refreshAfter * 1_000L, expiry - 30_000L).coerceAtLeast(now)
        tokens.str("guest_token")?.let { guest ->
            val guestExpiresIn = tokens.str("guest_expires_in")?.toLongOrNull()?.takeIf { it > 0L } ?: 600L
            val guestRefreshAfter = tokens.str("guest_refresh_after")?.toLongOrNull()?.takeIf { it > 0L }
                ?: (guestExpiresIn - 60L).coerceAtLeast(guestExpiresIn / 2L).coerceAtLeast(30L)
            guestToken = guest
            guestRefreshAtMs = now + guestRefreshAfter * 1_000L
        }
        val saved = accountPrefs.edit().putString("access_token", access).putString("refresh_token", refresh)
            .putString("user_id", userId).putString("username", username).putString("email", email)
            .putLong("expires_at", expiry).putLong("refresh_at", refreshAt).commit()
        if (!saved) throw IOException("Sesi akun gagal disimpan ke perangkat.")
        return AccountSession(userId, username, email, access, refresh, expiry, refreshAt)
    }

    private fun accessTokenExpiry(token: String): Long? = runCatching {
        val payload = token.split(".").getOrNull(1) ?: return@runCatching null
        val decoded = android.util.Base64.decode(
            payload + "=".repeat((4 - payload.length % 4) % 4),
            android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING,
        )
        val claims = json.parseToJsonElement(decoded.toString(Charsets.UTF_8)).jsonObject
        claims["exp"]?.jsonPrimitive?.content?.toLongOrNull()?.times(1_000L)
    }.getOrNull()

    private fun androidDeviceName(): String =
        listOfNotNull(android.os.Build.MANUFACTURER?.trim(), android.os.Build.MODEL?.trim())
            .filter { it.isNotEmpty() }.distinct().joinToString(" ").ifBlank { "Android" }

    private fun requireSafeId(id: String) {
        require(id.isNotBlank() && id.all { it.isLetterOrDigit() || it == '_' || it == '-' || it == '.' } && !id.contains("..")) {
            "ID AnimeX tidak valid."
        }
    }

    private suspend fun requestList(
        path: String,
        params: Map<String, String>,
        scheduleDay: String? = null,
    ): PagedResult<Anime> {
        val root = get(path, params)
        val data = root["data"]
        val dataObj = data as? JsonObject
        val candidates = listOf("movie", "list", "data", "items", "schedule", "update", "hot", "popular", "new", "today", "result", "results")
        val nestedData = dataObj?.obj("data")
        val array = when (data) {
            is JsonArray -> data
            is JsonObject -> candidates.firstNotNullOfOrNull { key -> data[key] as? JsonArray }
                ?: nestedData?.let { nested -> candidates.firstNotNullOfOrNull { key -> nested[key] as? JsonArray } }
            else -> null
        } ?: candidates.firstNotNullOfOrNull { key -> root[key] as? JsonArray }
        val items = array?.mapNotNull { (it as? JsonObject)?.toAnime(scheduleDay) }.orEmpty()
        val pagination = dataObj?.obj("pagination") ?: nestedData?.obj("pagination") ?: root.obj("pagination")
        val hasNext = pagination?.bool("has_next_page")
            ?: pagination?.bool("hasNextPage")
            ?: (items.size >= 24)
        return PagedResult(items.distinctBy { it.sourceId ?: it.malId.toString() }, hasNext)
    }

    private suspend fun ensureGuestToken(force: Boolean = false): String? {
        val now = System.currentTimeMillis()
        guestToken?.takeIf { !force && now < guestRefreshAtMs }?.let { return it }
        return guestMutex.withLock {
            val lockedNow = System.currentTimeMillis()
            guestToken?.takeIf { !force && lockedNow < guestRefreshAtMs }?.let { return@withLock it }

            val payload = buildJsonObject {
                put("app_id", GUEST_APP_ID)
                put("package_name", GUEST_PACKAGE_NAME)
                put("timestamp", lockedNow / 1_000L)
            }.toString()
            val root = runCatching {
                execute("POST", "auth/guest", emptyMap(), payload, guest = null)
            }.getOrNull() ?: return@withLock guestToken

            val data = root.obj("data") ?: return@withLock guestToken
            val tokens = data.obj("tokens") ?: data
            val token = tokens.str("guest_token") ?: return@withLock guestToken
            val expiresIn = tokens.str("expires_in")?.toLongOrNull()?.takeIf { it > 0L } ?: 600L
            val refreshAfter = tokens.str("refresh_after")?.toLongOrNull()?.takeIf { it > 0L }
                ?: (expiresIn - 60L).coerceAtLeast(expiresIn / 2L).coerceAtLeast(30L)
            guestToken = token
            guestRefreshAtMs = lockedNow + refreshAfter * 1_000L
            token
        }
    }

    private suspend fun get(path: String, params: Map<String, String>): JsonObject {
        var token = ensureGuestToken()
        return try {
            execute("GET", path, params, body = null, guest = token)
        } catch (first: IOException) {
            if (!first.message.orEmpty().contains("401")) throw first
            token = ensureGuestToken(force = true)
            execute("GET", path, params, body = null, guest = token)
        }
    }

    private suspend fun execute(
        method: String,
        path: String,
        params: Map<String, String>,
        body: String?,
        guest: String?,
        form: Map<String, String>? = null,
        bearer: String? = null,
        includeGuest: Boolean = true,
        multipartForm: Boolean = false,
        allowNonJsonSuccess: Boolean = false,
        allowAuthRetry: Boolean = true,
    ): JsonObject = withContext(Dispatchers.IO) {
        val activeAccount = currentAccount()
        val refreshAt = activeAccount?.refreshAtMs?.takeIf { it > 0L }
            ?: activeAccount?.expiresAtMs?.minus(60_000L)
            ?: Long.MAX_VALUE
        val effectiveBearer = if (!bearer.isNullOrBlank() && refreshAt <= System.currentTimeMillis()) {
            runCatching { refreshAccount()?.accessToken }.getOrNull() ?: bearer
        } else bearer
        val readOnly = method == "GET" || method == "DELETE"
        val finalParams = if (readOnly) params + ("apk_ver" to APK_VERSION) else params
        val finalForm = when {
            readOnly || body != null -> form
            includeGuest && !effectiveBearer.isNullOrBlank() -> form.orEmpty() + ("apk_ver" to APK_VERSION)
            else -> form
        }
        val url = (BASE_URL + path.trimStart('/')).toHttpUrl().newBuilder().apply {
            finalParams.forEach { (key, value) -> addQueryParameter(key, value) }
        }.build()
        val formBody = finalForm?.let { fields ->
            if (multipartForm) {
                MultipartBody.Builder().setType(MultipartBody.FORM).apply {
                    fields.forEach { (k, v) -> addFormDataPart(k, null, v.toRequestBody("text/plain".toMediaType())) }
                }.build()
            } else {
                FormBody.Builder().apply { fields.forEach { (k, v) -> add(k, v) } }.build()
            }
        }
        val requestBody = formBody ?: body?.toRequestBody(JSON_MEDIA)
            ?: if (method == "POST" || method == "PUT") ByteArray(0).toRequestBody(null) else null
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "KairoPlay/1.0 (Android)")
            .apply {
                if (includeGuest && !guest.isNullOrBlank()) header("X-Guest-Token", guest)
                if (!effectiveBearer.isNullOrBlank()) header("Authorization", "Bearer $effectiveBearer")
            }
            .method(method, if (method == "GET") null else requestBody)
            .build()
        http.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val error = IOException("Alpha API HTTP ${response.code}: ${text.take(180)}")
                // Token bisa ditolak server sebelum waktu refresh lokal. Perbarui sesi sekali,
                // lalu ulangi permintaan yang sama agar pengguna tidak perlu login ulang.
                if (
                    response.code == 401 &&
                    allowAuthRetry &&
                    !effectiveBearer.isNullOrBlank() &&
                    path != "auth/refresh"
                ) {
                    val refreshed = runCatching { refreshAccount() }.getOrNull()
                    if (refreshed != null) {
                        return@withContext execute(
                            method = method,
                            path = path,
                            params = params,
                            body = body,
                            guest = guest,
                            form = form,
                            bearer = refreshed.accessToken,
                            includeGuest = includeGuest,
                            multipartForm = multipartForm,
                            allowNonJsonSuccess = allowNonJsonSuccess,
                            allowAuthRetry = false,
                        )
                    }
                }
                throw error
            }
            val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrElse {
                if (allowNonJsonSuccess) JsonObject(emptyMap()) else throw IOException("Respons Alpha API tidak valid.")
            }
            val error = root["error"]?.primitiveText()
            if (error.equals("true", true) || error == "1") {
                val message = root["message"]?.primitiveText() ?: "Alpha API menolak permintaan."
                throw IOException(message)
            }
            root
        }
    }

    private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
    private fun JsonObject.str(vararg keys: String): String? =
        keys.firstNotNullOfOrNull { key -> this[key]?.primitiveText()?.takeIf { it.isNotBlank() } }
    private fun JsonObject.bool(key: String): Boolean? =
        this[key]?.primitiveText()?.let { it.equals("true", true) || it == "1" }

    private fun JsonElement.primitiveText(): String? = (this as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.toAnimeXItem(): AnimeXItem? {
        val id = str("id") ?: return null
        val title = str("title", "name", "title_english")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return AnimeXItem(id, title, toAnime())
    }

    private fun JsonObject.toKairoAnime(): Anime? = toAnime()?.copy(sourceId = str("id"))

    private fun JsonObject.toAnime(scheduleDay: String? = null): Anime? {
        val sourceId = str("id", "mal_id") ?: return null
        val id = sourceId.toIntOrNull() ?: (sourceId.hashCode() and Int.MAX_VALUE).takeIf { it != 0 } ?: return null
        val title = str("title", "name", "title_english")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val genres = listOf("genre", "genres").firstNotNullOfOrNull { key ->
            when (val value = this[key]) {
                is JsonPrimitive -> value.contentOrNull?.split(",", "|")?.map(String::trim)?.filter(String::isNotEmpty)
                is JsonArray -> value.mapNotNull { item ->
                    when (item) {
                        is JsonPrimitive -> item.contentOrNull?.trim()?.takeIf(String::isNotEmpty)
                        is JsonObject -> item.str("name", "title", "label")
                        else -> null
                    }
                }.takeIf { it.isNotEmpty() }
                else -> null
            }
        }.orEmpty()
        idPrefs.edit().putString(id.toString(), sourceId).apply()
        return Anime(
            malId = id,
            title = title,
            sourceId = sourceId,
            imageUrl = absoluteImage(str("image_poster", "poster", "image", "image_url", "thumbnail", "cover")),
            bannerUrl = absoluteImage(str("image_cover", "banner", "cover", "backdrop")),
            type = str("type", "format"),
            episodes = str("episode", "episodes", "episode_count")?.toIntOrNull(),
            status = str("status"),
            score = str("score", "rating")?.toDoubleOrNull(),
            synopsis = str("synopsis", "description", "overview"),
            year = str("year", "aired_start")?.take(4)?.toIntOrNull(),
            season = str("season"),
            duration = str("duration"),
            genres = genres,
            latestEpisode = str("episode_index", "latest_episode", "last_episode")?.toIntOrNull(),
            popularity = str("views", "popularity", "favorites")?.toIntOrNull(),
            airingAt = parseAiringTimestamp(str("key_time_update", "key_time", "airing_at", "airingAt"))
                ?: parseWeeklyScheduleTime(str("day") ?: scheduleDay, str("time")),
        )
    }

    private fun parseAiringTimestamp(raw: String?): Long? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        value.toLongOrNull()?.let { numeric ->
            return if (numeric > 10_000_000_000L) numeric / 1_000L else numeric
        }
        return runCatching { java.time.Instant.parse(value).epochSecond }.getOrNull()
            ?: runCatching { java.time.OffsetDateTime.parse(value).toInstant().epochSecond }.getOrNull()
            ?: runCatching {
                java.time.LocalDateTime.parse(value, java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                    .atZone(java.time.ZoneId.systemDefault()).toEpochSecond()
            }.getOrNull()
    }

    private fun parseWeeklyScheduleTime(dayRaw: String?, timeRaw: String?): Long? {
        val day = dayRaw?.trim()?.uppercase(java.util.Locale.ROOT) ?: return null
        val time = timeRaw?.trim()?.let { Regex("""(\d{1,2}:\d{2})""").find(it)?.value } ?: return null
        val dayOfWeek = when (day) {
            "MONDAY", "MON", "SENIN" -> java.time.DayOfWeek.MONDAY
            "TUESDAY", "TUE", "SELASA" -> java.time.DayOfWeek.TUESDAY
            "WEDNESDAY", "WED", "RABU" -> java.time.DayOfWeek.WEDNESDAY
            "THURSDAY", "THU", "KAMIS" -> java.time.DayOfWeek.THURSDAY
            "FRIDAY", "FRI", "JUMAT", "JUM'AT" -> java.time.DayOfWeek.FRIDAY
            "SATURDAY", "SAT", "SABTU" -> java.time.DayOfWeek.SATURDAY
            "SUNDAY", "SUN", "MINGGU" -> java.time.DayOfWeek.SUNDAY
            else -> return null
        }
        val parts = time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: return null
        val localTime = runCatching { java.time.LocalTime.of(hour, minute) }.getOrNull() ?: return null
        val today = java.time.LocalDate.now()
        val date = today.with(java.time.temporal.TemporalAdjusters.nextOrSame(dayOfWeek))
        return date.atTime(localTime).atZone(java.time.ZoneId.systemDefault()).toEpochSecond()
    }

    private fun JsonObject.toAnimeXEpisode(): AnimeXEpisode? {
        val id = str("id") ?: return null
        return AnimeXEpisode(
            id = id,
            index = str("index", "episode_index"),
            title = str("title", "episode_title"),
            overview = str("overview", "summary", "synopsis", "description"),
            image = absoluteImage(str("image", "thumbnail", "image_episode")),
            movieId = str("id_movie"),
        )
    }

    private fun JsonObject.toAnimeXServer(): AnimeXServer? {
        val url = str("link", "url") ?: return null
        return AnimeXServer(
            id = str("id"),
            name = str("name", "server_name") ?: "AnimeX",
            quality = str("quality"),
            url = url,
            type = str("type"),
            referer = str("referer"),
            headers = (this["headers"] as? JsonObject)?.mapNotNull { (k, v) ->
                v.primitiveText()?.let { k to it }
            }?.toMap().orEmpty(),
        )
    }

    private fun JsonObject.array(key: String): JsonArray? = this[key] as? JsonArray

    private fun absoluteImage(raw: String?): String? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return when {
            value.startsWith("http://", true) || value.startsWith("https://", true) -> value
            value.startsWith("//") -> "https:$value"
            else -> BASE_URL + value.trimStart('/')
        }
    }

    companion object {
        const val BASE_URL = "https://alpha-api.animein.net/"
        const val APK_VERSION = "5.3.1"
        private const val GUEST_APP_ID = "animein-apk"
        private const val GUEST_PACKAGE_NAME = "okeko.animein.stream"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }
}
