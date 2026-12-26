package com.kairoplay.app.data.social

import com.kairoplay.app.data.remote.AnimeXApi
import com.kairoplay.app.data.repository.LibraryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

enum class SignUpResult { SIGNED_IN, CONFIRM_EMAIL }
data class AccountConfig(val isConfigured: Boolean = true)

/** Akun KairoPlay yang seluruh sesi dan profilnya bersumber dari AnimeX. */
class AuthRepository(
    private val api: AnimeXApi,
    private val scope: CoroutineScope,
    private val library: LibraryRepository,
) {
    private val _session = MutableStateFlow<StoredSession?>(api.currentAccount()?.toStored())
    val session: StateFlow<StoredSession?> = _session.asStateFlow()
    val configFlow: Flow<AccountConfig> = flowOf(AccountConfig(true))

    private val _profile = MutableStateFlow<Profile?>(null)
    val profile: StateFlow<Profile?> = _profile.asStateFlow()

    init {
        if (_session.value != null) scope.launch {
            refreshProfile()
            runCatching { library.syncAnimeXFavorites() }
        }
    }

    suspend fun isConfigured(): Boolean = true

    /**
     * Periksa sesi saat aplikasi kembali ke foreground. Refresh hanya dilakukan
     * ketika waktunya sudah tiba; kegagalan jaringan tidak menghapus sesi lokal.
     */
    suspend fun refreshSessionIfNeeded() {
        val account = api.currentAccount() ?: return
        val now = System.currentTimeMillis()
        val refreshAt = account.refreshAtMs.takeIf { it > 0L }
            ?: account.expiresAtMs.takeIf { it > 0L }?.minus(60_000L)
            ?: Long.MAX_VALUE
        if (refreshAt <= now) {
            val refreshed = runCatching { api.refreshAccount() }.getOrNull()
            if (refreshed != null) syncSession()
        }
    }

    suspend fun signIn(email: String, password: String): Result<Unit> = runCatching {
        api.signIn(email.trim(), password)
        syncSession()
        refreshProfile()
        runCatching { library.syncAnimeXFavorites() }
        Unit
    }

    suspend fun signUp(email: String, password: String, username: String): Result<SignUpResult> = runCatching {
        api.register(username.trim(), email.trim(), password)
        SignUpResult.CONFIRM_EMAIL
    }

    suspend fun recover(email: String): Result<Unit> = runCatching {
        api.recoverAccount(email.trim())
        Unit
    }

    suspend fun signOut() {
        runCatching { api.signOut() }
        _session.value = null
        _profile.value = null
    }

    suspend fun refreshProfile(): Result<Profile> = runCatching {
        val account = api.currentAccount() ?: error("Masuk terlebih dahulu.")
        val root = api.accountProfile()
        val data = root["data"] as? JsonObject ?: root
        val user = data["user"] as? JsonObject ?: data
        fun value(key: String): String? = user[key]?.jsonPrimitive?.contentOrNullSafe()
        val activePokemon = (user["pokemon_active"] as? JsonObject)?.let { active ->
            active["no"]?.jsonPrimitive?.contentOrNullSafe()
                ?: active["pokemon"]?.jsonPrimitive?.contentOrNullSafe()
                ?: active["id"]?.jsonPrimitive?.contentOrNullSafe()
        }
        val avatar = activePokemon ?: value("user_pokemon") ?: value("pokemon")
            ?: value("avatar") ?: value("image") ?: value("avatar_url") ?: value("image_url")
        val profile = Profile(
            id = account.userId,
            username = value("username") ?: account.username.orEmpty(),
            avatarUrl = api.imageUrl(avatar),
            xp = value("xp")?.toLongOrNull() ?: 0L,
            watchMinutes = value("watch_minutes")?.toLongOrNull() ?: 0L,
            checkinStreak = value("checkin_streak")?.toIntOrNull() ?: 0,
            createdAt = value("date_join") ?: value("created_at"),
        )
        _profile.value = profile
        syncSession()
        profile
    }

    suspend fun updateUsername(name: String): Result<Profile> = runCatching {
        api.updateUsername(name.trim())
        refreshProfile().getOrThrow()
    }

    /** AnimeX tidak menyediakan endpoint bio; jangan menyimpan data profil palsu secara lokal. */
    suspend fun updateBio(bio: String): Result<Profile> =
        Result.failure(UnsupportedOperationException("AnimeX belum menyediakan pengubahan bio."))

    fun startXpSync(xp: Flow<Long>) = Unit
    fun startWatchMinutesSync(minutes: Flow<Long>) = Unit

    private fun syncSession() {
        _session.value = api.currentAccount()?.toStored()
    }

    private fun AnimeXApi.AccountSession.toStored() = StoredSession(
        accessToken = accessToken,
        refreshToken = refreshToken.orEmpty(),
        expiresAt = expiresAtMs / 1_000L,
        userId = userId,
        email = email.orEmpty(),
    )
}

private fun kotlinx.serialization.json.JsonPrimitive.contentOrNullSafe(): String? =
    runCatching { content }.getOrNull()
