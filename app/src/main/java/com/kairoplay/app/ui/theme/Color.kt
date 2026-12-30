package com.kairoplay.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palet datar gaya Wibuku: latar hampir hitam, kartu abu gelap selapis lebih terang,
 * teks putih/abu netral, aksen biru untuk badge/tautan, kuning untuk rating bintang,
 * dan merah untuk progres tonton. Tanpa semburat biru pada latar.
 */
object KairoColors {
    val BgTop = Color(0xFF0E0F10)
    val BgBottom = Color(0xFF0E0F10)

    /** Permukaan kartu datar dan penanda progres tonton. */
    val Surface = Color(0xFF1B1C1E)
    val SurfaceHigh = Color(0xFF2A2B2E)
    val Progress = Color(0xFFFF0000)
    val Blue = Color(0xFF2196F3)

    // Keluarga biru untuk aksen/aktif-state/tautan.
    val IceCyan = Color(0xFF4EA1FF)
    val IceCyanSoft = Color(0xFF90CAF9)
    val IceCyanDeep = Color(0xFF1976D2)
    val OnCyan = Color(0xFF06121F)

    /** Isian permukaan kartu: abu gelap netral, bukan putih kebiruan. */
    val GlassTint = Color(0xFF2A2B2E)

    val Indigo = Color(0xFF6366F1)
    val Teal = Color(0xFF14B8A6)

    val TextPrimary = Color(0xFFF5F5F5)
    val TextSecondary = Color(0xFF9E9E9E)
    val TextTertiary = Color(0xFF757575)

    val Danger = Color(0xFFFB7185)
    val Success = Color(0xFF34D399)

    val PosterPlaceholder = Color(0xFF16171A)
    val Scrim = Color(0xFF000000)
}
