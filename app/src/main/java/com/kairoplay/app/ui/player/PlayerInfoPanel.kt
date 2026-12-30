package com.kairoplay.app.ui.player

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassTextField
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.ui.theme.kairoClickable
import com.kairoplay.app.util.formatCompact
import com.kairoplay.app.util.formatRelativeTime

/**
 * Panel info pemutar gaya Wibuku (sisipan LazyColumn di bawah bar kontrol):
 * baris info anime + koin, Episode List, baris aksi (suka/tidak suka/unduh/bagikan/laporkan),
 * sinopsis, catatan Aturan Komunitas, lalu pengaturan lanjutan (volume, putar otomatis, URL manual).
 */
fun LazyListScope.playerInfoSection(
    anime: Anime?,
    fallbackTitle: String,
    episode: Int,
    totalEpisodes: Int,
    koin: Long,
    onGoToEpisode: (Int) -> Unit,
    onOpenRules: () -> Unit,
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    autoPlayNext: Boolean,
    onAutoPlayChange: (Boolean) -> Unit,
    validateUrl: (String) -> String?,
    onPlayUrl: (String) -> Unit,
) {
    item(key = "player-info") {
        PlayerInfoRow(
            anime = anime,
            fallbackTitle = fallbackTitle,
            episode = episode,
            koin = koin,
        )
    }
    item(key = "player-episodes") {
        EpisodeList(
            anime = anime,
            episode = episode,
            totalEpisodes = totalEpisodes,
            onGoToEpisode = onGoToEpisode,
        )
    }
    item(key = "player-actions") {
        PlayerActionRow(title = anime?.title ?: fallbackTitle, episode = episode)
    }
    val synopsis = anime?.synopsis
    if (!synopsis.isNullOrBlank()) {
        item(key = "player-synopsis") {
            Text(
                text = synopsis,
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextSecondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
    item(key = "player-community") {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                text = "Jangan lupa untuk membuat komentar yang sopan dan mengikuti ",
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextSecondary,
                modifier = Modifier.weight(1f, fill = false),
            )
            Text(
                text = "Aturan Komunitas",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.IceCyan,
                modifier = Modifier.kairoClickable(onClick = onOpenRules),
            )
            Text(
                text = " kami",
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextSecondary,
            )
        }
    }
    item(key = "player-advanced") {
        AdvancedPlayerSettings(
            volume = volume,
            onVolumeChange = onVolumeChange,
            autoPlayNext = autoPlayNext,
            onAutoPlayChange = onAutoPlayChange,
            validateUrl = validateUrl,
            onPlayUrl = onPlayUrl,
        )
    }
}

@Composable
private fun PlayerInfoRow(anime: Anime?, fallbackTitle: String, episode: Int, koin: Long) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PosterImage(
            url = anime?.imageUrl,
            contentDescription = anime?.title ?: fallbackTitle,
            modifier = Modifier
                .width(48.dp)
                .height(64.dp)
                .clip(RoundedCornerShape(6.dp)),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = anime?.title ?: fallbackTitle.ifBlank { "Pemutar" },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = buildString {
                    append("Episode $episode")
                    anime?.popularity?.let { append(" • ${formatCompact(it)}") }
                    anime?.airingAt?.let { append(" • ${formatRelativeTime(it * 1000L)}") }
                },
                style = MaterialTheme.typography.labelSmall,
                color = KairoColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = KairoIcons.Key,
                contentDescription = "Koin",
                tint = Color(0xFFFFC107),
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = koin.toString(),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
            )
        }
    }
}

@Composable
private fun EpisodeList(anime: Anime?, episode: Int, totalEpisodes: Int, onGoToEpisode: (Int) -> Unit) {
    val total = when {
        totalEpisodes > 0 -> totalEpisodes
        (anime?.episodes ?: 0) > 0 -> anime?.episodes ?: episode
        else -> episode
    }
    val latest = anime?.latestEpisode
    Column(modifier = Modifier.padding(top = 6.dp)) {
        Text(
            text = "Episode List",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = KairoColors.TextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(items = (1..total).toList(), key = { it }) { number ->
                val current = number == episode
                val locked = latest != null && number > latest
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (current) Color.White else KairoColors.Surface)
                        .kairoClickable(enabled = !locked) { onGoToEpisode(number) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (locked) {
                            Icon(
                                imageVector = KairoIcons.Lock,
                                contentDescription = "Belum tayang",
                                tint = KairoColors.TextTertiary,
                                modifier = Modifier.size(12.dp),
                            )
                            Spacer(Modifier.height(2.dp))
                        }
                        Text(
                            text = number.toString(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (current) Color(0xFF111214) else KairoColors.TextPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerActionRow(title: String, episode: Int) {
    val context = LocalContext.current
    var liked by rememberSaveable(episode) { mutableStateOf(false) }
    var disliked by rememberSaveable(episode) { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ActionItem(
            icon = KairoIcons.ThumbUp,
            label = if (liked) "1" else "0",
            active = liked,
            onClick = {
                liked = !liked
                if (liked) disliked = false
            },
        )
        ActionItem(
            icon = KairoIcons.ThumbDown,
            label = if (disliked) "1" else "0",
            active = disliked,
            onClick = {
                disliked = !disliked
                if (disliked) liked = false
            },
        )
        ActionItem(
            icon = KairoIcons.Download,
            label = "Download",
            active = false,
            onClick = {
                Toast.makeText(context, "Fitur unduh belum tersedia di versi ini", Toast.LENGTH_SHORT).show()
            },
        )
        ActionItem(
            icon = KairoIcons.Share,
            label = "Share",
            active = false,
            onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "$title — Episode $episode")
                }
                context.startActivity(Intent.createChooser(intent, "Bagikan episode"))
            },
        )
        ActionItem(
            icon = KairoIcons.Flag,
            label = "Report",
            active = false,
            onClick = { showReport = true },
        )
    }

    if (showReport) {
        AlertDialog(
            onDismissRequest = { showReport = false },
            containerColor = KairoColors.SurfaceHigh,
            title = { Text("Laporkan episode", color = KairoColors.TextPrimary) },
            text = {
                Text(
                    "Laporan episode belum didukung server. Gunakan tombol laporkan pada komentar yang melanggar Aturan Komunitas.",
                    color = KairoColors.TextSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = { showReport = false }) {
                    Text("Mengerti", color = KairoColors.IceCyan)
                }
            },
        )
    }
}

@Composable
private fun ActionItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.kairoClickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) KairoColors.IceCyan else KairoColors.TextSecondary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) KairoColors.IceCyan else KairoColors.TextSecondary,
        )
    }
}

@Composable
private fun AdvancedPlayerSettings(
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    autoPlayNext: Boolean,
    onAutoPlayChange: (Boolean) -> Unit,
    validateUrl: (String) -> String?,
    onPlayUrl: (String) -> Unit,
) {
    var url by rememberSaveable { mutableStateOf("") }
    var urlError by remember { mutableStateOf<String?>(null) }

    val submit: () -> Unit = {
        val error = validateUrl(url)
        if (error != null) {
            urlError = error
        } else {
            urlError = null
            onPlayUrl(url.trim())
        }
    }

    FlatCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Pengaturan pemutar",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
            )
            Text("Volume", style = MaterialTheme.typography.labelMedium, color = KairoColors.TextSecondary)
            VolumeControl(volume = volume, onChange = onVolumeChange)
            AutoNextToggle(enabled = autoPlayNext, onToggle = { onAutoPlayChange(!autoPlayNext) })
            Text(
                text = "Uji URL stream (.m3u8 / .mp4)",
                style = MaterialTheme.typography.labelMedium,
                color = KairoColors.TextSecondary,
            )
            GlassTextField(
                value = url,
                onValueChange = {
                    url = it
                    urlError = null
                },
                placeholder = "https://contoh.com/video.m3u8",
                leadingIcon = KairoIcons.Link,
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Go,
                onImeAction = submit,
            )
            if (urlError != null) {
                Text(
                    text = urlError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.Danger,
                )
            }
            GlassButton(
                text = "Putar URL",
                onClick = submit,
                icon = KairoIcons.Play,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp,
            )
        }
    }
}
