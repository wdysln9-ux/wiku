package com.kairoplay.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kairoplay.app.ui.theme.KairoColors

/** Latar datar hampir hitam gaya Wibuku; tanpa cahaya aurora agar tampilan tetap flat. */
@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KairoColors.BgTop),
    )
}
