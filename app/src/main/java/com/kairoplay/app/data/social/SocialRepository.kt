package com.kairoplay.app.data.social

import com.kairoplay.app.data.remote.AnimeXApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.concurrent.ConcurrentHashMap
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Integrasi sosial AnimeX. Hanya endpoint yang memang tersedia di AnimeX yang diaktifkan;
 * fitur komunitas KairoPlay yang tidak punya padanan server tidak disimpan atau dipalsukan.
 */
class SocialRepository(
    private val api: AnimeXApi,
    private val blocked: BlockedUsersStore,
) {
    private val cachedReplyCounts = ConcurrentHashMap<Long, Int>()
    val blockedUsers: Flow<List<BlockedUser>> = blocked.users
    suspend fun blockUser(userId: String, name: String) = blocked.block(userId, name)
    suspend fun unblockUser(userId: String) = blocked.unblock(userId)

    private fun JsonObject.text(vararg keys: String): String? =
        keys.firstNotNullOfOrNull { key -> this[key]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() && it != "null" } }

    private fun JsonObject.array(vararg keys: String): JsonArray? {
        val data = this["data"] as? JsonObject
        return keys.firstNotNullOfOrNull { key ->
            (this[key] as? JsonArray) ?: (data?.get(key) as? JsonArray)
        } ?: (this["data"] as? JsonArray)
    }

    private fun avatar(row: JsonObject): String? {
        val active = row["pokemon_active"] as? JsonObject
        val pokemon = active?.text("no", "pokemon", "id")
            ?: row.text("user_pokemon", "pokemon")
        return api.imageUrl(pokemon ?: row.text("avatar", "image", "avatar_url", "image_url"))
    }

    private fun discussion(row: JsonObject, animeId: Int, title: String = "", parentId: Long? = null): Comment {
        val userId = row.text("user_id", "id_user", "id") ?: ""
        val username = row.text("username", "user_name") ?: "Pengguna AnimeX"
        val profile = Profile(
            id = userId,
            username = username,
            avatarUrl = avatar(row),
        )
        val id = row.text("id", "id_movie_discussion", "id_comment_replay")?.toLongOrNull() ?: 0L
        return Comment(
            id = id,
            userId = userId,
            animeId = animeId,
            animeTitle = title,
            episode = 0,
            parentId = parentId,
            body = row.text("text", "message", "content") ?: "",
            createdAt = row.text("time_iso", "time_updated", "created_at", "key_time", "time") ?: "",
            profiles = profile,
        )
    }

    private suspend fun sourceId(animeId: Int): String =
        api.sourceIdForLocal(animeId) ?: throw IllegalStateException("ID AnimeX untuk judul ini belum tersedia. Buka detail anime dari katalog AnimeX terlebih dahulu.")

    suspend fun rootComments(animeId: Int, episode: Int = 0, limit: Int = 30): Result<List<Comment>> = runCatching {
        val id = sourceId(animeId)
        val root = api.movieDiscussions(id, 1)
        val hidden = blocked.ids.first()
        root.array("discussion", "discussions", "list", "movie_discussion", "data")
            .orEmpty().mapNotNull { it as? JsonObject }
            .map { row ->
                val comment = discussion(row, animeId)
                cachedReplyCounts[comment.id] = row.text("replay", "reply", "reply_count")?.toIntOrNull() ?: 0
                comment
            }
            .filter { it.userId !in hidden }
            .take(limit)
    }

    suspend fun replies(parentId: Long, limit: Int = 50): Result<List<Comment>> = runCatching {
        val root = api.episodeCommentReplies(parentId.toString(), 1, "new")
        root.array("comment_replay", "replay", "reply", "replies", "list", "data")
            .orEmpty().mapNotNull { it as? JsonObject }
            .map { discussion(it, 0, parentId = parentId) }.take(limit)
    }

    suspend fun replyCounts(parentIds: List<Long>): Map<Long, Int> =
        parentIds.associateWith { cachedReplyCounts[it] ?: 0 }

    suspend fun postComment(
        animeId: Int,
        animeTitle: String,
        animeImage: String?,
        episode: Int,
        body: String,
        parentId: Long? = null,
    ): Result<Comment> = runCatching {
        require(body.isNotBlank()) { "Komentar tidak boleh kosong." }
        require(body.length <= 500) { "Komentar maksimal 500 karakter." }
        if (parentId != null) {
            api.postEpisodeReply(parentId.toString(), body.trim())
            return@runCatching Comment(
                userId = api.currentAccount()?.userId.orEmpty(),
                animeId = animeId,
                animeTitle = animeTitle,
                parentId = parentId,
                body = body.trim(),
                profiles = Profile(
                    id = api.currentAccount()?.userId.orEmpty(),
                    username = api.currentAccount()?.username.orEmpty(),
                ),
            )
        }
        val movieId = sourceId(animeId)
        val posted = api.postMovieDiscussion(movieId, body.trim())
        val row = posted["data"] as? JsonObject ?: posted
        discussion(row, animeId, animeTitle)
    }

    suspend fun deleteComment(id: Long): Result<Unit> = runCatching {
        api.deleteMovieDiscussion(id.toString())
    }

    suspend fun deleteReply(id: Long): Result<Unit> = runCatching {
        api.deleteEpisodeReply(id.toString())
    }

    suspend fun reportReply(id: Long): Result<Unit> = runCatching {
        api.reportEpisodeReply(id.toString())
    }

    suspend fun timeline(limit: Int = 40, offset: Int = 0): Result<List<Comment>> =
        Result.failure(UnsupportedOperationException("Timeline global tidak tersedia di API AnimeX."))

    suspend fun commentsBy(userId: String, limit: Int = 40): Result<List<Comment>> =
        Result.failure(UnsupportedOperationException("Riwayat komentar pengguna tidak tersedia di API AnimeX."))

    suspend fun commentCount(userId: String): Int = 0

    suspend fun myComments(userId: String, limit: Int = 30): Result<List<Comment>> =
        Result.failure(UnsupportedOperationException("Riwayat komentar pengguna tidak tersedia di API AnimeX."))

    private fun chatMessage(row: JsonObject): ChatMessage {
        val profile = Profile(
            id = row.text("user_id", "id_user") ?: "",
            username = row.text("username", "user_name") ?: "Pengguna AnimeX",
            avatarUrl = api.imageUrl(row.text("pokemon", "user_pokemon", "image", "avatar", "avatar_url", "image_url")),
        )
        return ChatMessage(
            id = row.text("id", "id_chat")?.toLongOrNull() ?: 0L,
            room = "global",
            userId = profile.id,
            body = row.text("text", "message", "content") ?: "",
            createdAt = row.text("time_iso", "time_updated", "created_at", "key_time", "time") ?: "",
            profiles = profile,
        )
    }

    suspend fun messages(room: String, limit: Int = 60): Result<List<ChatMessage>> = runCatching {
        require(room == "global") { "AnimeX hanya menyediakan Chat Global, bukan chat clan." }
        val root = api.globalChat()
        val hidden = blocked.ids.first()
        val rows = root.array("chat")?.toList().orEmpty() + root.array("chat_update")?.toList().orEmpty()
        rows.mapNotNull { it as? JsonObject }
            .map(::chatMessage)
            .associateBy { it.id }
            .values
            .filter { it.userId !in hidden }
            .sortedByDescending { it.id }
            .take(limit)
    }

    suspend fun latestMessage(room: String = "global"): ChatMessage? = messages(room, 1).getOrNull()?.firstOrNull()

    suspend fun sendMessage(room: String, body: String): Result<ChatMessage> = runCatching {
        require(room == "global") { "AnimeX hanya menyediakan Chat Global." }
        require(body.isNotBlank()) { "Pesan tidak boleh kosong." }
        require(body.length <= 300) { "Pesan maksimal 300 karakter." }
        api.sendGlobalChat(body.trim())
        val latest = latestMessage("global")
        latest ?: ChatMessage(body = body.trim(), userId = api.currentAccount()?.userId.orEmpty(),
            profiles = Profile(id = api.currentAccount()?.userId.orEmpty(), username = api.currentAccount()?.username.orEmpty()))
    }

    suspend fun deleteMessage(id: Long): Result<Unit> = runCatching { api.deleteGlobalChat(id.toString()) }

    suspend fun report(targetType: String, targetId: Long, reason: String): Result<Unit> = runCatching {
        when (targetType) {
            "message" -> api.reportGlobalChat(targetId.toString())
            "comment" -> api.reportMovieDiscussion(targetId.toString())
            else -> throw UnsupportedOperationException("Jenis laporan ini belum didukung AnimeX.")
        }
    }

    private fun <T> unsupported(feature: String): Result<T> =
        Result.failure(UnsupportedOperationException("$feature tidak tersedia di API AnimeX."))

    suspend fun clans(search: String = "", limit: Int = 40): Result<List<Clan>> = unsupported("Clan")
    suspend fun myMembership(userId: String): Result<ClanMember?> = unsupported("Keanggotaan clan")
    suspend fun clan(id: Long): Result<Clan> = unsupported("Detail clan")
    suspend fun clanMembers(clanId: Long): Result<List<ClanMember>> = unsupported("Anggota clan")
    suspend fun createClan(name: String, tag: String, description: String): Result<Unit> = unsupported("Pembuatan clan")
    suspend fun joinClan(clanId: Long): Result<Unit> = unsupported("Gabung clan")
    suspend fun leaveClan(): Result<Unit> = unsupported("Keluar clan")
    suspend fun topByXp(limit: Int = 3): Result<List<Profile>> = unsupported("Peringkat XP")
    suspend fun leaderboard(kind: String, window: String = "all", limit: Int = 50): Result<List<LeaderboardRow>> = unsupported("Leaderboard")
    suspend fun myRank(kind: String, window: String = "all"): Result<MyRank?> = unsupported("Peringkat akun")
    suspend fun cosmetics(type: String? = null): Result<List<Cosmetic>> = unsupported("Katalog kosmetik")
    suspend fun myCosmetics(userId: String): Result<List<UserCosmetic>> = unsupported("Koleksi kosmetik")
    suspend fun grantGachaCosmetic(cosmeticId: Long): Result<Unit> = unsupported("Gacha kosmetik")
    suspend fun buyCosmetic(cosmeticId: Long): Result<BuyResult> = unsupported("Toko kosmetik")
    suspend fun equipCosmetic(column: String, cosmeticId: Long?): Result<Profile> = unsupported("Kustomisasi profil")
    suspend fun claimCheckin(): Result<CheckinResult> = unsupported("Check-in")
    suspend fun claimAchievement(id: String): Result<AchievementClaimResult> = unsupported("Achievement")
    suspend fun recordPremiumPurchase(months: Int): Result<Unit> = unsupported("Premium akun")
    suspend fun logPointEvent(kind: String, amount: Long): Result<Unit> = unsupported("Pencatatan poin")
    suspend fun submitGameScore(game: String, score: Long): Result<Unit> = unsupported("Skor minigame")
    suspend fun appInfo(): Result<AppInfo> = unsupported("Konfigurasi komunitas")
}
