package com.kairoplay.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.kairoGlow

/** Tombol ikon bulat datar. [active] = aksen biru. */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    blur: Boolean = false,
    active: Boolean = false,
    iconTint: Color? = null,
) {
    GlassSurface(
        modifier = modifier
            .size(size),
        shape = CircleShape,
        blur = blur,
        onClick = onClick,
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint ?: if (active) KairoColors.IceCyanSoft else KairoColors.TextPrimary,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

/** Tombol utama (putih) atau sekunder (abu gelap) gaya Wibuku. */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = true,
    enabled: Boolean = true,
    height: Dp = 52.dp,
) {
    val contentColor = if (primary) Color(0xFF111214) else KairoColors.TextPrimary
    GlassSurface(
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.45f),
        shape = CircleShape,
        tint = Color.White,
        tintAlpha = 0.09f,
        fillBrush = if (primary) {
            SolidColor(Color.White)
        } else {
            null
        },
        borderAlpha = if (primary) 0f else 0.10f,
        onClick = if (enabled) onClick else null,
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Chip filter cepat: aktif = putih dengan teks gelap, nonaktif = abu gelap. */
@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val textColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF111214) else KairoColors.TextPrimary,
        animationSpec = tween(250),
        label = "chipText",
    )
    GlassSurface(
        modifier = modifier
            .height(36.dp),
        shape = CircleShape,
        fillBrush = if (selected) SolidColor(Color.White) else null,
        borderAlpha = if (selected) 0f else 0.10f,
        onClick = onClick,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

/** Lencana skor gelap dengan ikon bintang kuning, gaya Wibuku. */
@Composable
fun ScoreBadge(score: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xB8000000))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = KairoIcons.Star,
            contentDescription = null,
            tint = Color(0xFFFFC107),
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = score,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
        )
    }
}

/** Pil informasi kecil (tipe, jumlah episode, status). */
@Composable
fun InfoPill(text: String, modifier: Modifier = Modifier) {
    GlassSurface(
        modifier = modifier,
        shape = CircleShape,
        tintAlpha = 0.08f,
        borderAlpha = 0.3f,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = KairoColors.TextSecondary,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

/** Kolom input: dipakai untuk pencarian, URL stream manual, dan template sumber. */
@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    imeAction: ImeAction = ImeAction.Done,
    keyboardType: KeyboardType = KeyboardType.Text,
    onImeAction: () -> Unit = {},
    height: Dp = 52.dp,
    flatStyle: Boolean = false,
) {
    val focusManager = LocalFocusManager.current
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(height / 2),
        tint = if (flatStyle) Color(0xFF222224) else KairoColors.GlassTint,
        tintAlpha = if (flatStyle) 1f else 0.07f,
        fillBrush = if (flatStyle) Brush.linearGradient(listOf(Color(0xFF222224), Color(0xFF222224))) else null,
        borderAlpha = if (flatStyle) 0f else 0.35f,
        specular = !flatStyle,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = KairoColors.TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (flatStyle) Color(0xFFCECED0) else KairoColors.TextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = if (flatStyle) Color(0xFFCECED0) else KairoColors.TextPrimary),
                    cursorBrush = SolidColor(KairoColors.IceCyan),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            onImeAction()
                        },
                        onSearch = {
                            focusManager.clearFocus()
                            onImeAction()
                        },
                        onGo = {
                            focusManager.clearFocus()
                            onImeAction()
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            AnimatedVisibility(visible = value.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .kairoClickable { onValueChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KairoIcons.Close,
                        contentDescription = "Hapus teks",
                        tint = KairoColors.TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * Slider kustom (0f..1f) untuk seek bar dan volume. Mendukung ketuk & seret.
 * [secondaryValue] menampilkan area ter-buffer di belakang progres. Progres merah gaya Wibuku.
 */
@Composable
fun GlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryValue: Float = 0f,
) {
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)

    Canvas(
        modifier = modifier
            .height(32.dp)
            .padding(horizontal = 10.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    currentOnChange((offset.x / size.width).coerceIn(0f, 1f))
                    currentOnFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        currentOnChange((offset.x / size.width).coerceIn(0f, 1f))
                    },
                    onDragEnd = { currentOnFinished() },
                    onDragCancel = { currentOnFinished() },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        currentOnChange((change.position.x / size.width).coerceIn(0f, 1f))
                    },
                )
            },
    ) {
        val trackHeight = 4.dp.toPx()
        val radius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
        val top = (size.height - trackHeight) / 2f
        val centerY = size.height / 2f
        val progressX = size.width * value.coerceIn(0f, 1f)

        // Jalur dasar
        drawRoundRect(
            color = Color.White.copy(alpha = 0.18f),
            topLeft = Offset(0f, top),
            size = Size(size.width, trackHeight),
            cornerRadius = radius,
        )
        // Buffer
        if (secondaryValue > 0f) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.30f),
                topLeft = Offset(0f, top),
                size = Size(size.width * secondaryValue.coerceIn(0f, 1f), trackHeight),
                cornerRadius = radius,
            )
        }
        // Progres merah gaya Wibuku
        if (progressX > 0f) {
            drawRoundRect(
                color = KairoColors.Progress,
                topLeft = Offset(0f, top),
                size = Size(progressX, trackHeight),
                cornerRadius = radius,
            )
        }
        // Thumb: halo + cincin putih + inti merah
        val center = Offset(progressX, centerY)
        drawCircle(color = KairoColors.Progress.copy(alpha = 0.25f), radius = 12.dp.toPx(), center = center)
        drawCircle(color = Color.White, radius = 6.dp.toPx(), center = center)
        drawCircle(color = KairoColors.Progress, radius = 3.5.dp.toPx(), center = center)
    }
}
