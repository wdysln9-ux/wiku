package com.kairoplay.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.social.AuthRepository
import com.kairoplay.app.data.social.Profile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccountUiState(
    val configured: Boolean = true,
    val loggedIn: Boolean = false,
    val email: String = "",
    val me: Profile? = null,
    val comments: Int = 0,
    val renaming: Boolean = false,
    val renameError: String? = null,
    val renamed: Boolean = false,
    val bioSaving: Boolean = false,
    val bioError: String? = null,
    val bioSaved: Boolean = false,
)

/** Status akun AnimeX, pengubahan username, dan sinkronisasi favorit akun. */
class AccountViewModel(
    private val auth: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AccountUiState())
    val state: StateFlow<AccountUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            auth.configFlow.collect { cfg -> _state.update { it.copy(configured = cfg.isConfigured) } }
        }
        viewModelScope.launch {
            auth.profile.collect { profile -> _state.update { it.copy(me = profile) } }
        }
        viewModelScope.launch {
            auth.session.map { it?.userId to it?.email }.distinctUntilChanged().collect { (userId, email) ->
                _state.update { it.copy(loggedIn = userId != null, email = email.orEmpty()) }
                if (userId != null) {
                    auth.refreshProfile()
                } else {
                    _state.update { it.copy(comments = 0) }
                }
            }
        }
    }

    fun rename(name: String) {
        val clean = name.trim()
        if (clean.length !in 2..24) {
            _state.update { it.copy(renameError = "Nama pengguna 2–24 karakter.") }
            return
        }
        _state.update { it.copy(renaming = true, renameError = null) }
        viewModelScope.launch {
            auth.updateUsername(clean).fold(
                onSuccess = { _state.update { it.copy(renaming = false, renamed = true) } },
                onFailure = { e -> _state.update { it.copy(renaming = false, renameError = e.message ?: "Gagal menyimpan nama.") } },
            )
        }
    }

    fun consumeRenamed() = _state.update { it.copy(renamed = false, renameError = null) }

    /** AnimeX belum menyediakan pengubahan bio melalui endpoint publik. */
    fun updateBio(bio: String) {
        _state.update { it.copy(bioSaving = true, bioError = null) }
        viewModelScope.launch {
            auth.updateBio(bio.trim()).fold(
                onSuccess = { _state.update { it.copy(bioSaving = false, bioSaved = true) } },
                onFailure = { e -> _state.update { it.copy(bioSaving = false, bioError = e.message ?: "Pengubahan bio tidak didukung AnimeX.") } },
            )
        }
    }

    fun consumeBioSaved() = _state.update { it.copy(bioSaved = false, bioError = null) }

    fun signOut() {
        viewModelScope.launch { auth.signOut() }
    }
}
