package com.kairoplay.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kairoplay.app.ui.theme.KairoColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint

/**
 * HazeState dari layar yang sedang tampil. Dipertahankan untuk kompatibilitas pemanggil,
 * meski permukaan kini datar (tanpa blur) mengikuti gaya Wibuku.
 */
val LocalHazeState = compositionLocalOf<HazeState?> { null }

/** Gaya blur lama; tidak dipakai lagi karena permukaan dibuat datar. */
val KairoHazeStyle = HazeStyle(
    backgroundColor = KairoColors.BgBottom,
    tint = HazeTint(KairoColors.Surface.copy(alpha = 0.9f)),
    blurRadius = 0.dp,
    noiseFactor = 0f,
    fallbackTint = HazeTint(KairoColors.Surface.copy(alpha = 0.96f)),
)

/**
 * Permukaan kartu datar gaya Wibuku: isian abu gelap selapis di atas latar, garis tepi
 * putih tipis, tanpa blur/specular/glow. Signature lama dipertahankan agar semua pemanggil
 * tetap kompatibel; parameter efek kaca diabaikan.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    blur: Boolean = false,
    tint: Color = KairoColors.GlassTint,
    tintAlpha: Float = 0.08f,
    fillBrush: Brush? = null,
    accent: Color = KairoColors.IceCyan,
    borderAlpha: Float = 0.45f,
    shadowElevation: Dp = 0.dp,
    specular: Boolean = true,
    onClick: (() -> Unit)? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush ?: androidx.compose.ui.graphics.SolidColor(KairoColors.Surface))
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            .then(if (onClick != null) Modifier.kairoClickable(onClick = onClick) else Modifier),
        contentAlignment = contentAlignment,
        content = content,
    )
}
