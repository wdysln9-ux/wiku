package com.kairoplay.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.kairoDataStore: DataStore<Preferences> by preferencesDataStore(name = "kairoplay_settings")

/** Pengaturan ringan pengguna (DataStore): template sumber stream, URL manual terakhir, kecepatan putar. */
class SettingsStore(context: Context) {

    private val store = context.applicationContext.kairoDataStore

    private val prefs: Flow<Preferences> = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    /** Template URL stream milik pengguna, mis. https://server-saya.example/{slug}/ep{episode2}/index.m3u8 */
    val streamTemplate: Flow<String> = prefs.map { it[KEY_TEMPLATE].orEmpty() }.distinctUntilChanged()

    val lastManualUrl: Flow<String> = prefs.map { it[KEY_MANUAL_URL].orEmpty() }.distinctUntilChanged()

    /** Pilihan keluarga font aplikasi (default mempertahankan sans-serif Android). */
    val fontFamilyChoice: Flow<String> = prefs.map { it[KEY_FONT_FAMILY] ?: "sans_serif_fallback" }.distinctUntilChanged()

    suspend fun setFontFamilyChoice(value: String) {
        val allowed = setOf("san_francisco", "blink_mac", "segoe_ui", "roboto", "sans_serif_fallback", "sans_serif")
        store.edit { it[KEY_FONT_FAMILY] = value.takeIf(allowed::contains) ?: "sans_serif_fallback" }
    }

    val playbackSpeed: Flow<Float> = prefs.map { it[KEY_SPEED] ?: 1f }.distinctUntilChanged()

    /** Putar otomatis episode berikutnya setelah episode selesai (default aktif). */
    val autoPlayNext: Flow<Boolean> = prefs.map { it[KEY_AUTO_NEXT] ?: true }.distinctUntilChanged()

    /** Tinggi video maksimum pilihan pengguna dalam piksel (0 = otomatis). */
    val maxVideoHeight: Flow<Int> = prefs.map { it[KEY_MAX_HEIGHT] ?: 0 }.distinctUntilChanged()

    /** Tampilkan strip Global Chat di Beranda (default aktif). */
    val showGlobalChat: Flow<Boolean> = prefs.map { it[KEY_SHOW_GLOBAL_CHAT] ?: true }.distinctUntilChanged()

    /** Persentase tinggi poster sebelum gradient mulai menyatu dengan background. */
    val posterGradientStart: Flow<Float> = prefs.map { it[KEY_POSTER_GRADIENT_START] ?: 0.80f }.distinctUntilChanged()

    suspend fun setPosterGradientStart(value: Float) { store.edit { it[KEY_POSTER_GRADIENT_START] = value.coerceIn(0f, 0.99f) } }

    /** Intensitas gelap gradasi di bawah judul carousel (default 40%). */
    val carouselTitleShade: Flow<Float> = prefs.map { it[KEY_CAROUSEL_TITLE_SHADE] ?: 0.40f }.distinctUntilChanged()
    suspend fun setCarouselTitleShade(value: Float) { store.edit { it[KEY_CAROUSEL_TITLE_SHADE] = value.coerceIn(0f, 0.9f) } }

    /** Tinggi area gradasi judul carousel (default 28%). */
    val carouselTitleShadeHeight: Flow<Float> = prefs.map { it[KEY_CAROUSEL_TITLE_SHADE_HEIGHT] ?: 0.28f }.distinctUntilChanged()
    suspend fun setCarouselTitleShadeHeight(value: Float) { store.edit { it[KEY_CAROUSEL_TITLE_SHADE_HEIGHT] = value.coerceIn(0.15f, 0.5f) } }

    /** Tampilkan latar ImageColor dari anime carousel (default aktif). */
    val showCarouselImageColor: Flow<Boolean> = prefs.map { it[KEY_SHOW_CAROUSEL_IMAGE_COLOR] ?: true }.distinctUntilChanged()

    suspend fun setShowCarouselImageColor(value: Boolean) { store.edit { it[KEY_SHOW_CAROUSEL_IMAGE_COLOR] = value } }

    /** Tampilkan indikator titik carousel (default aktif). */
    val showCarouselIndicators: Flow<Boolean> = prefs.map { it[KEY_SHOW_CAROUSEL_INDICATORS] ?: true }.distinctUntilChanged()

    suspend fun setShowGlobalChat(value: Boolean) { store.edit { it[KEY_SHOW_GLOBAL_CHAT] = value } }

    suspend fun setShowCarouselIndicators(value: Boolean) { store.edit { it[KEY_SHOW_CAROUSEL_INDICATORS] = value } }

    /** Animasi gerak (efek tekan, transisi layar). Default aktif. */
    val animationsEnabled: Flow<Boolean> = prefs.map { it[KEY_ANIM] ?: true }.distinctUntilChanged()

    suspend fun setAnimationsEnabled(value: Boolean) {
        store.edit { it[KEY_ANIM] = value }
    }

    suspend fun setAutoPlayNext(value: Boolean) {
        store.edit { it[KEY_AUTO_NEXT] = value }
    }

    suspend fun setMaxVideoHeight(value: Int) {
        store.edit { it[KEY_MAX_HEIGHT] = value }
    }

    suspend fun setStreamTemplate(value: String) {
        store.edit { it[KEY_TEMPLATE] = value.trim() }
    }

    suspend fun setLastManualUrl(value: String) {
        store.edit { it[KEY_MANUAL_URL] = value.trim() }
    }

    suspend fun setPlaybackSpeed(value: Float) {
        store.edit { it[KEY_SPEED] = value }
    }

    private companion object {
        val KEY_TEMPLATE = stringPreferencesKey("stream_template")
        val KEY_FONT_FAMILY = stringPreferencesKey("font_family_choice")
        val KEY_MANUAL_URL = stringPreferencesKey("last_manual_url")
        val KEY_SPEED = floatPreferencesKey("playback_speed")
        val KEY_AUTO_NEXT = booleanPreferencesKey("auto_play_next")
        val KEY_ANIM = booleanPreferencesKey("animations_enabled")
        val KEY_MAX_HEIGHT = intPreferencesKey("max_video_height")
        val KEY_SHOW_GLOBAL_CHAT = booleanPreferencesKey("show_global_chat")
        val KEY_SHOW_CAROUSEL_INDICATORS = booleanPreferencesKey("show_carousel_indicators")
        val KEY_SHOW_CAROUSEL_IMAGE_COLOR = booleanPreferencesKey("show_carousel_image_color")
        val KEY_CAROUSEL_TITLE_SHADE = floatPreferencesKey("carousel_title_shade")
        val KEY_CAROUSEL_TITLE_SHADE_HEIGHT = floatPreferencesKey("carousel_title_shade_height")
        val KEY_POSTER_GRADIENT_START = floatPreferencesKey("poster_gradient_start")
    }
}
