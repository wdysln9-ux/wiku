package com.kairoplay.app.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Desain referensi Wibuku bersifat datar tanpa glow, jadi modifier ini sengaja tidak
 * menggambar apa pun. Signature dipertahankan agar seluruh pemanggil tetap kompatibel.
 */
fun Modifier.kairoGlow(
    color: Color = KairoColors.IceCyan,
    shape: Shape = CircleShape,
    alpha: Float = 0f,
    spread: Dp = 0.dp,
    layers: Int = 0,
): Modifier = this
