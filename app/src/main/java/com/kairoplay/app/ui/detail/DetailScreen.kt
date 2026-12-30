package com.kairoplay.app.ui.detail

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.EpisodeProgress
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.components.ShimmerBox
import com.kairoplay.app.ui.components.StateMessage
import com.kairoplay.app.notify.EpisodeCheckScheduler
import com.kairoplay.app.notify.EpisodeNotifier
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.kairoClickable
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PageBg = Color(0xFF161719)
private val CardBg = Color(0xFF20252B)
private val MutedText = Color(0xFF9B9DA3)
private val AccentBlue = Color(0xFF2996EA)
private val AccentGold = Color(0xFFFFC928)

@Composable
fun DetailScreen(
    onBack: () -> Unit,
    onPlay: (malId: Int, title: String, episode: Int, total: Int, manualUrl: String) -> Unit,
    onOpenAnime: (Int) -> Unit,
    onOpenAuth: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    viewModel: DetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val subscribed by viewModel.isSubscribed.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val subscribe = {
        viewModel.toggleSubscribe {
            Toast.makeText(context, "Notifikasi episode baru diaktifkan.", Toast.LENGTH_SHORT).show()
            EpisodeCheckScheduler.checkNow(context)
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) Toast.makeText(context, "Izin notifikasi belum diberikan.", Toast.LENGTH_LONG).show()
        subscribe()
    }
    val toggleSubscribe = {
        if (!subscribed && !EpisodeNotifier.hasPermission(context)) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else subscribe()
    }

    Box(Modifier.fillMaxSize().background(PageBg)) {
        when {
            ui.loading -> DetailSkeleton()
            ui.anime == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                StateMessage(
                    icon = com.kairoplay.app.ui.theme.KairoIcons.Offline,
                    title = "Gagal memuat detail",
                    message = ui.error ?: "Terjadi kesalahan.",
                    actionLabel = "Coba lagi",
                    onAction = viewModel::load,
                )
            }
            else -> DetailBody(
                anime = ui.anime!!,
                relatedAnime = ui.relatedAnime,
                subscribed = subscribed,
                onToggleSubscribe = toggleSubscribe,
                episodeCount = ui.episodeCount,
                episodesLoading = ui.episodesLoading,
                history = history,
                progress = progress,
                onPlayEpisode = { episode ->
                    viewModel.onEpisodeOpened(episode)
                    val anime = ui.anime!!
                    onPlay(anime.malId, anime.title, episode, ui.episodeCount.takeIf { it > 0 } ?: (anime.episodes ?: 0), "")
                },
                onOpenAnime = onOpenAnime,
                onOpenAuth = onOpenAuth,
                onOpenSettings = onOpenSettings,
            )
        }

        Box(
            Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 16.dp, top = 8.dp)
                .size(42.dp)
                .clip(CircleShape)
                .background(Color(0x66000000))
                .kairoClickable { onBack() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = Color.White)
        }
    }
}

@Composable
private fun DetailBody(
    anime: Anime,
    relatedAnime: List<Anime>,
    subscribed: Boolean,
    onToggleSubscribe: () -> Unit,
    episodeCount: Int,
    episodesLoading: Boolean,
    history: HistoryItem?,
    progress: Map<Int, EpisodeProgress>,
    onPlayEpisode: (Int) -> Unit,
    onOpenAnime: (Int) -> Unit,
    onOpenAuth: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val continueEpisode = resolveContinueEpisode(history, progress, episodeCount)
    val count = episodeCount.takeIf { it > 0 } ?: (anime.episodes ?: 0)
    var gridMode by rememberSaveable { mutableStateOf(false) }
    var descending by rememberSaveable { mutableStateOf(false) }
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val numbers = if (count > 0) (1..count).toList().let { if (descending) it.reversed() else it } else emptyList()
    val commentsVm: com.kairoplay.app.ui.comments.CommentsViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val commentsState by commentsVm.state.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(anime.malId) { commentsVm.bind(anime.title, anime.imageUrl) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = navInset + 28.dp),
    ) {
        item(key = "hero") {
            DetailHero(anime)
        }

        item(key = "actions") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ActionButton(
                    text = if (history == null) "Lanjut Eps $continueEpisode" else "Lanjut Eps $continueEpisode",
                    icon = { Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White) },
                    modifier = Modifier.weight(1.18f),
                    primary = true,
                    onClick = { onPlayEpisode(continueEpisode) },
                )
                if (!anime.isMovie && anime.statusShort != "Tamat") {
                    ActionButton(
                        text = if (subscribed) "Subscribed" else "Subscribe",
                        icon = { Icon(Icons.Default.Notifications, contentDescription = null, tint = Color.White) },
                        modifier = Modifier.weight(0.82f),
                        primary = false,
                        onClick = onToggleSubscribe,
                    )
                }
            }
         }

        item(key = "synopsis") {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 28.dp)) {
                Text("Synopsis", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(9.dp))
                Text(
                    anime.synopsis?.takeIf { it.isNotBlank() } ?: "Sinopsis belum tersedia.",
                    color = MutedText,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                )
            }
        }

        if (relatedAnime.isNotEmpty()) {
            item(key = "related-header") {
                Text(
                    "Anime Terkait",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 16.dp, top = 30.dp, bottom = 10.dp),
                )
            }
            item(key = "related-list") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(relatedAnime, key = { it.malId }) { related ->
                        RelatedAnimeCard(related) { onOpenAnime(related.malId) }
                    }
                }
            }
        }

        item(key = "episodes-header") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 34.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Episodes (${if (episodesLoading && count == 0) "…" else count})",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                SmallControl(
                    text = if (gridMode) "List" else "Grid",
                    icon = { Icon(Icons.Default.GridView, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp)) },
                    onClick = { gridMode = !gridMode },
                )
                Spacer(Modifier.width(8.dp))
                SmallControl(
                    text = if (descending) "Sort: ${count} ▼ 1" else "Sort: 1 ▲ ${count}",
                    onClick = { descending = !descending },
                )
            }
        }

        if (episodesLoading && count == 0) {
            item(key = "episode-loading") {
                ShimmerBox(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(88.dp),
                    shape = RoundedCornerShape(20.dp),
                )
            }
        } else if (count == 0) {
            item(key = "episode-empty") {
                Text("Data episode belum tersedia.", color = MutedText, modifier = Modifier.padding(horizontal = 16.dp))
            }
        } else if (gridMode) {
            items(numbers.chunked(3), key = { it.first() }) { group ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    group.forEach { number ->
                        EpisodeGridCard(number, progress[number], number == continueEpisode, Modifier.weight(1f)) {
                            onPlayEpisode(number)
                        }
                    }
                    repeat(3 - group.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        } else {
            items(numbers, key = { "episode-$it" }) { number ->
                EpisodeRowCard(number, progress[number], number == continueEpisode) { onPlayEpisode(number) }
            }
        }

        com.kairoplay.app.ui.comments.commentsSection(
            state = commentsState,
            viewModel = commentsVm,
            onLogin = onOpenAuth,
            onOpenSettings = onOpenSettings,
        )
    }
}

@Composable
private fun DetailHero(anime: Anime) {
    val image = anime.bannerUrl?.takeIf { it.isNotBlank() } ?: anime.imageUrl
    Column(Modifier.fillMaxWidth().background(PageBg)) {
        Box(Modifier.fillMaxWidth().height(390.dp)) {
            PosterImage(
                url = image,
                contentDescription = anime.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color(0x16000000),
                        0.38f to Color(0x4A000000),
                        0.72f to Color(0xD90C0D0F),
                        1f to PageBg,
                    ),
                ),
            )
            Column(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                anime.airingAt?.let { timestamp ->
                    val date = runCatching {
                        Instant.ofEpochSecond(timestamp).atZone(ZoneId.systemDefault())
                            .format(DateTimeFormatter.ofPattern("EEEE 'Jam' HH:mm", Locale("id")))
                    }.getOrNull()
                    if (date != null) {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp))
                                .background(Color(0xCC151719)).border(1.dp, Color(0x557C692F), RoundedCornerShape(17.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.CalendarMonth, tint = AccentGold, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Update episode berikutnya", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text(date, color = MutedText, fontSize = 11.sp)
                            }
                        }
                    }
                }
                Text(
                    anime.title,
                    color = Color.White,
                    fontSize = 29.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                anime.englishTitle?.let {
                    Text(it, color = Color(0xFFC2C2C7), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    anime.score?.let { score ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, tint = AccentGold, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(String.format(Locale.US, "%.2f", score), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    anime.studios.firstOrNull()?.let { MetaPill(it) }
                    val release = listOfNotNull(anime.premiereDay, anime.premiereMonth, anime.premiereYear)
                    if (release.size == 3) {
                        val date = runCatching {
                            java.time.LocalDate.of(release[2], release[1], release[0])
                                .format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale("id")))
                        }.getOrNull()
                        date?.let { MetaPill(it) }
                    } else anime.year?.let { MetaPill(it.toString()) }
                    anime.type?.let { MetaPill(it) }
                    // Views are intentionally hidden until a reliable source is available.
                }
                if (anime.genres.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        anime.genres.take(5).forEach { genre ->
                            Box(
                                Modifier.clip(RoundedCornerShape(18.dp)).border(1.dp, Color(0xFF65502D), RoundedCornerShape(18.dp))
                                    .background(Color(0xFF242322)).padding(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Text(genre, color = Color(0xFFD0C9BC), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RelatedAnimeCard(anime: Anime, onClick: () -> Unit) {
    Column(
        Modifier.width(180.dp).kairoClickable { onClick() },
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(135.dp).clip(RoundedCornerShape(12.dp))) {
            PosterImage(anime.imageUrl, anime.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            anime.score?.let { score ->
                Row(
                    Modifier.align(Alignment.TopEnd).clip(RoundedCornerShape(bottomStart = 9.dp))
                        .background(Color(0xCC25251F)).padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = AccentGold, modifier = Modifier.size(12.dp))
                    Text(String.format(Locale.US, "%.2f", score), color = Color.White, fontSize = 11.sp)
                }
            }
            anime.episodeBadge?.let {
                Text(it, Modifier.align(Alignment.BottomStart).padding(7.dp), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
         Text(anime.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun EpisodeRowCard(number: Int, progress: EpisodeProgress?, current: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp, topStart = 0.dp, bottomStart = 0.dp)
    val ratio = if (progress != null && progress.durationMs > 0L) {
        (progress.positionMs.toFloat() / progress.durationMs).coerceIn(0f, 1f)
    } else if (progress?.completed == true) 1f else 0f
    val opened = progress != null

    Row(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 16.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            Modifier.weight(1f).height(68.dp)
                .clip(shape)
                .background(if (current) Color(0xFF242529) else CardBg)
                .kairoClickable { onClick() }
                .padding(start = 15.dp, end = 13.dp, top = 12.dp, bottom = 9.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Episode $number",
                    color = Color(0xFFE2E3E6),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                if (opened && (progress?.durationMs ?: 0L) > 0L) {
                    val elapsed = (progress!!.positionMs / 1000L).coerceAtLeast(0L)
                    val duration = (progress.durationMs / 1000L).coerceAtLeast(0L)
                    Text(
                        "${elapsed / 60}:${(elapsed % 60).toString().padStart(2, '0')} / ${duration / 60}:${(duration % 60).toString().padStart(2, '0')}",
                        color = Color(0xFFB9BBC0),
                        fontSize = 11.sp,
                    )
                } else if (!opened) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.Lock,
                        contentDescription = "Belum pernah dibuka",
                        tint = Color(0xFF9DA2A8),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            if (opened) {
                Text(
                    if (progress?.completed == true) "Selesai ditonton" else "Pernah dibuka",
                    color = MutedText,
                    fontSize = 11.sp,
                )
            } else {
                Text(" ", fontSize = 11.sp)
            }
            if (opened && (ratio > 0f || progress?.completed == true)) {
                Box(Modifier.fillMaxWidth().height(2.dp).clip(CircleShape).background(Color(0xFF45464B))) {
                    Box(Modifier.fillMaxWidth(ratio).height(2.dp).background(Color(0xFFE33B35)))
                }
            }
        }
        if (!opened) {
            Row(
                Modifier.height(68.dp).kairoClickable { onClick() }.padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Buka", color = Color(0xFFE0E1E4), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.Key,
                    contentDescription = null,
                    tint = AccentGold,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun EpisodeGridCard(number: Int, progress: EpisodeProgress?, current: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(76.dp).clip(RoundedCornerShape(13.dp))
            .background(if (current) Color(0xFF29333C) else CardBg)
            .border(1.dp, if (current) AccentBlue else Color(0xFF2B3036), RoundedCornerShape(13.dp))
            .kairoClickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text("Episode $number", color = Color.White, fontSize = 12.sp)
    }
}

@Composable
private fun ActionButton(
    text: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier.height(46.dp).clip(CircleShape)
            .background(if (primary) Brush.horizontalGradient(listOf(Color(0xFF39A8F5), Color(0xFF1685DE))) else Brush.horizontalGradient(listOf(Color(0xFF303236), Color(0xFF292B2F))))
            .kairoClickable { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        icon()
        Spacer(Modifier.width(7.dp))
        Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MetaPill(text: String) {
    Box(Modifier.clip(CircleShape).background(Color(0xFF303236)).padding(horizontal = 10.dp, vertical = 6.dp)) {
        Text(text, color = Color(0xFFE0E1E4), fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun SmallControl(text: String, icon: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(Color(0xFF292B2F)).kairoClickable { onClick() }.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        icon?.invoke()
        Text(text, color = Color.White, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun DetailSkeleton() {
    Column(Modifier.fillMaxSize().background(PageBg)) {
        ShimmerBox(Modifier.fillMaxWidth().height(390.dp), shape = RoundedCornerShape(0.dp))
        Spacer(Modifier.height(18.dp))
        ShimmerBox(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(48.dp), shape = RoundedCornerShape(24.dp))
        Spacer(Modifier.height(24.dp))
        ShimmerBox(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(120.dp), shape = RoundedCornerShape(16.dp))
    }
}

private fun resolveContinueEpisode(history: HistoryItem?, progress: Map<Int, EpisodeProgress>, episodeCount: Int): Int {
    if (history == null) return 1
    val last = history.lastEpisode
    val finished = progress[last]?.completed == true
    val hasNext = episodeCount == 0 || last < episodeCount
    return if (finished && hasNext) last + 1 else last
}

private fun formatCount(value: Int): String = when {
    value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
    value >= 1_000 -> String.format(Locale.US, "%.1fK", value / 1_000.0)
    else -> value.toString()
}
