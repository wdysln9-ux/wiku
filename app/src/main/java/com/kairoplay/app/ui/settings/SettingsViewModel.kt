package com.kairoplay.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kairoplay.app.data.local.SettingsStore
import com.kairoplay.app.data.social.BlockedUser
import com.kairoplay.app.data.social.BlockedUsersStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Pengaturan pemutar dan sumber video (disimpan di DataStore). */
class SettingsViewModel(
    private val settings: SettingsStore,
    private val blocked: BlockedUsersStore,
) : ViewModel() {

    val blockedUsers: StateFlow<List<BlockedUser>> = blocked.users
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun unblock(userId: String) {
        viewModelScope.launch { blocked.unblock(userId) }
    }

    val fontFamilyChoice: StateFlow<String> = settings.fontFamilyChoice
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "sans_serif_fallback")

    val streamTemplate: StateFlow<String?> = settings.streamTemplate
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val autoPlayNext: StateFlow<Boolean> = settings.autoPlayNext
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val animationsEnabled: StateFlow<Boolean> = settings.animationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val showGlobalChat: StateFlow<Boolean> = settings.showGlobalChat
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val carouselTitleShade: StateFlow<Float> = settings.carouselTitleShade
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.40f)
    val carouselTitleShadeHeight: StateFlow<Float> = settings.carouselTitleShadeHeight
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.28f)

    val showCarouselImageColor: StateFlow<Boolean> = settings.showCarouselImageColor
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val showCarouselIndicators: StateFlow<Boolean> = settings.showCarouselIndicators
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val posterGradientStart: StateFlow<Float> = settings.posterGradientStart
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.80f)

    val maxVideoHeight: StateFlow<Int> = settings.maxVideoHeight
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun setFontFamilyChoice(value: String) {
        viewModelScope.launch { settings.setFontFamilyChoice(value) }
    }

    fun saveTemplate(value: String) {
        viewModelScope.launch { settings.setStreamTemplate(value) }
    }

    fun setAutoPlayNext(value: Boolean) {
        viewModelScope.launch { settings.setAutoPlayNext(value) }
    }

    fun setAnimationsEnabled(value: Boolean) {
        viewModelScope.launch { settings.setAnimationsEnabled(value) }
    }

    fun setShowGlobalChat(value: Boolean) { viewModelScope.launch { settings.setShowGlobalChat(value) } }

    fun setCarouselTitleShade(value: Float) { viewModelScope.launch { settings.setCarouselTitleShade(value) } }
    fun setCarouselTitleShadeHeight(value: Float) { viewModelScope.launch { settings.setCarouselTitleShadeHeight(value) } }

    fun setShowCarouselImageColor(value: Boolean) { viewModelScope.launch { settings.setShowCarouselImageColor(value) } }

    fun setShowCarouselIndicators(value: Boolean) { viewModelScope.launch { settings.setShowCarouselIndicators(value) } }

    fun setPosterGradientStart(value: Float) {
        viewModelScope.launch { settings.setPosterGradientStart(value) }
    }

    fun setMaxVideoHeight(value: Int) {
        viewModelScope.launch { settings.setMaxVideoHeight(value) }
    }
}
