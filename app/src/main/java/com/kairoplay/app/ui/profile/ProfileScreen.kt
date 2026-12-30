package com.kairoplay.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.data.social.Comment
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.UserAvatar
import com.kairoplay.app.ui.main.ProgressTrack
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.epochMsToDayMonth
import com.kairoplay.app.util.formatRelativeTime
import com.kairoplay.app.util.formatTime
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private const val TAB_ALL = 0
private const val TAB_COMMENTS = 1
private const val TAB_HISTORY = 2

/**
 * Profil gaya Wibuku: tombol kembali + Logout, avatar di tengah, chip peran/level/ID,
 * statistik 3 kolom (menit menonton, jumlah komentar, bulan bergabung),
 * lalu tab All / Comments / History dengan umpan aktivitas.
 */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: PublicProfileViewModel = viewModel(factory = AppViewModelProvider.Factory),
    accountViewModel: AccountViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val me by viewModel.me.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val account by accountViewModel.state.collectAsStateWithLifecycle()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var tab by rememberSaveable { mutableIntStateOf(TAB_ALL) }

    val loggedIn = me != null
    val level = me?.level ?: 1
    val monthsJoined = me?.createdAt?.let { created ->
        runCatching {
            val date = Instant.parse(created).atZone(ZoneId.systemDefault()).toLocalDate()
            ChronoUnit.MONTHS.between(date, LocalDate.now()).toInt().coerceAtLeast(0)
        }.getOrNull()
    } ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KairoColors.BgTop)
            .statusBarsPadding(),
    ) {
        // ---------- Bar atas: kembali, pengaturan, Logout ----------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = KairoIcons.Back,
                    contentDescription = "Kembali",
                    tint = KairoColors.TextPrimary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = KairoIcons.Settings,
                    contentDescription = "Pengaturan",
                    tint = KairoColors.TextSecondary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = if (loggedIn) "Logout" else "Masuk",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        if (loggedIn) accountViewModel.signOut() else onOpenAuth()
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = navInset + 28.dp),
        ) {
            // ---------- Identitas ----------
            item(key = "identity") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    UserAvatar(
                        name = me?.username ?: "Pengguna",
                        avatarUrl = me?.avatarUrl,
                        size = 96.dp,
                        premium = me?.premiumActive == true,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = me?.username ?: "Belum masuk",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = KairoColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProfileChip(
                            text = if (me?.premiumActive == true) "Premium" else "Wibu Biasa",
                            background = KairoColors.Surface,
                            contentColor = if (me?.premiumActive == true) Color(0xFFFFC857) else KairoColors.TextPrimary,
                        )
                        ProfileChip(
                            text = "Lvl. $level",
                            background = KairoColors.Surface,
                            contentColor = KairoColors.TextPrimary,
                        )
                        ProfileChip(
                            text = "#${me?.idNum ?: 0}",
                            background = Color(0xFF1E3A4F),
                            contentColor = Color(0xFF7FD1FF),
                        )
                    }
                }
            }

            // ---------- Statistik 3 kolom ----------
            item(key = "stats") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                ) {
                    StatColumn(
                        value = (me?.watchMinutes ?: 0L).toString(),
                        label = "menit menonton",
                        modifier = Modifier.weight(1f),
                    )
                    StatColumn(
                        value = (if (state.commentsCount > 0) state.commentsCount else account.comments).toString(),
                        label = "jumlah komentar",
                        modifier = Modifier.weight(1f),
                    )
                    StatColumn(
                        value = monthsJoined.toString(),
                        label = "bulan bergabung",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // ---------- Tab ----------
            item(key = "tabs") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    listOf("All" to TAB_ALL, "Comments" to TAB_COMMENTS, "History" to TAB_HISTORY).forEach { (label, index) ->
                        val active = tab == index
                        Column(
                            modifier = Modifier.clickable { tab = index },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (active) KairoColors.TextPrimary else KairoColors.TextTertiary,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .height(2.dp)
                                    .width(28.dp)
                                    .background(if (active) KairoColors.TextPrimary else Color.Transparent),
                            )
                        }
                    }
                }
            }

            // ---------- Umpan aktivitas ----------
            when (tab) {
                TAB_COMMENTS -> {
                    if (state.comments.isEmpty()) {
                        item(key = "comments-empty") { EmptyHint("Belum ada komentar.") }
                    } else {
                        items(items = state.comments, key = { "comment-${it.id}" }) { comment ->
                            ProfileCommentRow(comment)
                        }
                    }
                }

                else -> {
                    if (history.isEmpty()) {
                        item(key = "history-empty") { EmptyHint("Belum ada aktivitas. Mulai nonton untuk melihat riwayat di sini.") }
                    } else {
                        items(items = history, key = { "history-${it.anime.malId}" }) { item ->
                            ProfileActivityRow(item)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileChip(text: String, background: Color, contentColor: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun StatColumn(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = KairoColors.TextPrimary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = KairoColors.TextSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun EmptyHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = KairoColors.TextTertiary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
    )
}

@Composable
private fun ProfileActivityRow(item: HistoryItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        UserAvatar(name = item.anime.title, avatarUrl = item.anime.imageUrl, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.anime.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Episode ${item.lastEpisode} • ${epochMsToDayMonth(item.updatedAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = KairoColors.TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = KairoIcons.PlayCircle,
                    contentDescription = null,
                    tint = KairoColors.TextPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                ProgressTrack(
                    progress = item.progress,
                    color = KairoColors.Progress,
                    thickness = 3.dp,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (item.durationMs > 0L) {
                        "${formatTime(item.positionMs)} / ${formatTime(item.durationMs)}"
                    } else {
                        "belum diputar"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun ProfileCommentRow(comment: Comment) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        UserAvatar(
            name = comment.profiles?.username.orEmpty(),
            avatarUrl = comment.profiles?.avatarUrl,
            size = 40.dp,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = comment.animeTitle.ifBlank { comment.profiles?.username ?: "Komentar" },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = formatRelativeTime(comment.createdMillis),
                style = MaterialTheme.typography.labelSmall,
                color = KairoColors.TextSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = comment.body,
                style = MaterialTheme.typography.bodySmall,
                color = KairoColors.TextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
