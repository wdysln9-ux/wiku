package com.kairoplay.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.kairoClickable
import com.kairoplay.app.util.formatTime

/**
 * Bar kontrol gaya Wibuku di bawah video (mode portrait): navigasi episode, ulang/maju 10 detik,
 * tombol putar/jeda bulat putih, label episode, pilihan kualitas/kecepatan, tombol fullscreen,
 * lalu bilah cari merah dengan waktu putar.
 */
@Composable
fun PlayerControlBar(
    episode: Int,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    speed: Float,
    maxHeight: Int,
    qualityOptions: List<Int>,
    hasPrevious: Boolean,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onQualityChange: (Int) -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var speedMenu by remember { mutableStateOf(false) }
    var qualityMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(KairoColors.BgTop)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = KairoIcons.SkipPrevious,
                        contentDescription = "Episode sebelumnya",
                        tint = if (hasPrevious) Color.White else KairoColors.TextTertiary,
                        modifier = Modifier
                            .size(30.dp)
                            .kairoClickable(enabled = hasPrevious, onClick = onPrevious),
                    )
                    Spacer(Modifier.width(18.dp))
                    Icon(
                        imageVector = KairoIcons.Replay10,
                        contentDescription = "Mundur 10 detik",
                        tint = Color.White,
                        modifier = Modifier
                            .size(30.dp)
                            .kairoClickable(onClick = onSeekBack),
                    )
                    Spacer(Modifier.width(18.dp))
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .kairoClickable(onClick = onTogglePlay),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) KairoIcons.Pause else KairoIcons.Play,
                            contentDescription = if (isPlaying) "Jeda" else "Putar",
                            tint = Color(0xFF111214),
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Spacer(Modifier.width(18.dp))
                    Icon(
                        imageVector = KairoIcons.Forward10,
                        contentDescription = "Maju 10 detik",
                        tint = Color.White,
                        modifier = Modifier
                            .size(30.dp)
                            .kairoClickable(onClick = onSeekForward),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Episode $episode",
                    style = MaterialTheme.typography.labelMedium,
                    color = KairoColors.TextPrimary,
                )
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    Text(
                        text = if (maxHeight > 0) "${maxHeight}p" else "Auto",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier
                            .kairoClickable { qualityMenu = true }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                    )
                    DropdownMenu(
                        expanded = qualityMenu,
                        onDismissRequest = { qualityMenu = false },
                        containerColor = KairoColors.SurfaceHigh,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Otomatis", color = if (maxHeight == 0) KairoColors.IceCyan else KairoColors.TextPrimary) },
                            onClick = {
                                onQualityChange(0)
                                qualityMenu = false
                            },
                        )
                        qualityOptions.forEach { height ->
                            DropdownMenuItem(
                                text = { Text("${height}p", color = if (maxHeight == height) KairoColors.IceCyan else KairoColors.TextPrimary) },
                                onClick = {
                                    onQualityChange(height)
                                    qualityMenu = false
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box {
                    Text(
                        text = formatSpeed(speed),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier
                            .kairoClickable { speedMenu = true }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                    )
                    DropdownMenu(
                        expanded = speedMenu,
                        onDismissRequest = { speedMenu = false },
                        containerColor = KairoColors.SurfaceHigh,
                    ) {
                        PlaybackSpeeds.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(formatSpeed(option), color = if (option == speed) KairoColors.IceCyan else KairoColors.TextPrimary) },
                                onClick = {
                                    onSpeedChange(option)
                                    speedMenu = false
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = KairoIcons.Fullscreen,
                    contentDescription = "Layar penuh",
                    tint = Color.White,
                    modifier = Modifier
                        .size(26.dp)
                        .kairoClickable(onClick = onToggleFullscreen),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Slider(
            value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat().coerceAtLeast(1f)),
            onValueChange = { onSeekTo(it.toLong()) },
            valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
            enabled = durationMs > 0L,
            colors = SliderDefaults.colors(
                thumbColor = KairoColors.Progress,
                activeTrackColor = KairoColors.Progress,
                inactiveTrackColor = Color.White.copy(alpha = 0.24f),
                disabledThumbColor = KairoColors.Progress,
                disabledActiveTrackColor = KairoColors.Progress,
                disabledInactiveTrackColor = Color.White.copy(alpha = 0.24f),
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = "${formatTime(positionMs)} / ${formatTime(durationMs)}",
            style = MaterialTheme.typography.labelSmall,
            color = KairoColors.TextSecondary,
        )
    }
}
