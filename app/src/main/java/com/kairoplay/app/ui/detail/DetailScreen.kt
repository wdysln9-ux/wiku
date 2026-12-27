package com.kairoplay.app.ui.detail

import android.Manifest
import android.net.Uri
import android.content.Intent
import android.content.ActivityNotFoundException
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.EpisodeProgress
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.data.model.WatchLink
import com.kairoplay.app.ui.premium.openExternalUrl
import com.kairoplay.app.notify.EpisodeCheckScheduler
import com.kairoplay.app.notify.EpisodeNotifier
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.comments.CommentsViewModel
import com.kairoplay.app.ui.comments.commentsSection
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassChip
import com.kairoplay.app.ui.components.GlassIconButton
import com.kairoplay.app.ui.components.InfoPill
import com.kairoplay.app.ui.components.LocalHazeState
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.components.ScoreBadge
import com.kairoplay.app.ui.components.ShimmerBox
import com.kairoplay.app.ui.components.StateMessage
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.kairoClickable
import com.kairoplay.app.ui.theme.KairoIcons
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze

/**
 * Halaman detail: hero poster kaca, tombol Lanjutkan/Mulai, sinopsis, grid episode
 * (episode yang sudah dibuka/selesai ditandai), serta alat uji stream manual.
 */
@Composable
fun DetailScreen(
    onBack: () -> Unit,
    onPlay: (malId: Int, title: String, episode: Int, total: Int, manualUrl: String) -> Unit,
    onOpenAuth: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: DetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
    commentsViewModel: CommentsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val commentsState by commentsViewModel.state.collectAsStateWithLifecycle()
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val inWatchlist by viewModel.inWatchlist.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val template by viewModel.streamTemplate.collectAsStateWithLifecycle()
    val lastManualUrl by viewModel.lastManualUrl.collectAsStateWithLifecycle()
    val subscribed by viewModel.isSubscribed.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val subscribeAndCheck: () -> Unit = {
        viewModel.toggleSubscribe {
            Toast.makeText(
                context,
                "Anda akan diberi tahu saat episode baru tayang.",
                Toast.LENGTH_SHORT,
            ).show()
            EpisodeCheckScheduler.checkNow(context)
        }
    }
    // Android 13+: izin notifikasi diminta saat pertama kali subscribe. Subscribe tetap tersimpan jika ditolak.
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            Toast.makeText(
                context,
                "Izin notifikasi ditolak. Aktifkan di Pengaturan agar pemberitahuan muncul.",
                Toast.LENGTH_LONG,
            ).show()
        }
        subscribeAndCheck()
    }
    val onToggleSubscribe: () -> Unit = {
        if (!subscribed && !EpisodeNotifier.hasPermission(context)) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            subscribeAndCheck()
        }
    }

    val hazeState = remember { HazeState() }
    val anime = ui.anime

    CompositionLocalProvider(LocalHazeState provides hazeState) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .haze(state = hazeState),
            ) {
                AuroraBackground()
                when {
                    ui.loading -> DetailSkeleton()

                    anime == null -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        StateMessage(
                            icon = KairoIcons.Offline,
                            title = "Gagal memuat detail",
                            message = ui.error ?: "Terjadi kesalahan.",
                            actionLabel = "Coba lagi",
                            onAction = viewModel::load,
                        )
                    }

                    else -> {
                        val total = if (ui.episodeCount > 0) ui.episodeCount else anime.episodes ?: 0
                        LaunchedEffect(anime.malId, anime.title) {
                            commentsViewModel.bind(anime.title, anime.imageUrl)
                        }
                        DetailBody(
                            anime = anime,
                            subscribed = subscribed,
                            onToggleSubscribe = onToggleSubscribe,
                            episodeCount = ui.episodeCount,
                            episodesLoading = ui.episodesLoading,
                            history = history,
                            progress = progress,
                            template = template,
                            lastManualUrl = lastManualUrl,
                            onPlayEpisode = { episode ->
                                viewModel.onEpisodeOpened(episode)
                                onPlay(anime.malId, anime.title, episode, total, "")
                            },
                            onPlayManual = { url, episode ->
                                viewModel.rememberManualUrl(url)
                                viewModel.onEpisodeOpened(episode)
                                onPlay(anime.malId, anime.title, episode, total, url)
                            },
                            validateUrl = viewModel::validateManualUrl,
                            onSaveTemplate = viewModel::saveStreamTemplate,
                            commentsContent = {
                                commentsSection(
                                    state = commentsState,
                                    viewModel = commentsViewModel,
                                    onLogin = onOpenAuth,
                                    onOpenSettings = onOpenSettings,
                                )
                            },
                            onOpenExternal = { url -> openExternalUrl(context, url) },
                            onOpenTrailer = { url ->
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                } catch (e: ActivityNotFoundException) {
                                    Toast.makeText(context, "Tidak ada aplikasi untuk membuka trailer.", Toast.LENGTH_SHORT).show()
                                }
                            },
                        )
                    }
                }
            }

            // Tombol melayang (kaca + backdrop blur) di atas konten yang ter-scroll.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                GlassIconButton(
                    icon = KairoIcons.Back,
                    contentDescription = "Kembali",
                    onClick = onBack,
                    blur = true,
                )
                if (anime != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Film dan anime yang sudah tamat tidak akan punya episode baru.
                        GlassIconButton(
                            icon = if (inWatchlist) KairoIcons.Watchlist else KairoIcons.WatchlistOutline,
                            contentDescription = if (inWatchlist) "Hapus dari Watchlist" else "Tambah ke Watchlist",
                            onClick = viewModel::toggleWatchlist,
                            blur = true,
                            active = inWatchlist,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailBody(
    anime: Anime,
    subscribed: Boolean,
    onToggleSubscribe: () -> Unit,
    episodeCount: Int,
    episodesLoading: Boolean,
    history: HistoryItem?,
    progress: Map<Int, EpisodeProgress>,
    template: String,
    lastManualUrl: String,
    onPlayEpisode: (Int) -> Unit,
    onPlayManual: (url: String, episode: Int) -> Unit,
    validateUrl: (String) -> String?,
    onSaveTemplate: (String) -> Unit,
    commentsContent: LazyListScope.() -> Unit,
    onOpenTrailer: (String) -> Unit,
    onOpenExternal: (String) -> Unit,
) {
    val continueEpisode = resolveContinueEpisode(history, progress, episodeCount)
    val finishedAll = history != null && episodeCount > 0 &&
        history.lastEpisode >= episodeCount && progress[history.lastEpisode]?.completed == true
    val actionLabel = when {
        history == null && anime.isMovie -> "Tonton Movie"
        history == null -> "Mulai Episode 1"
        finishedAll -> "Tonton lagi Episode $continueEpisode"
        else -> "Lanjutkan Episode $continueEpisode"
    }
    // Judul panjang (>100 episode) dibagi per rentang agar daftar tetap rapi.
    val rangeCount = if (episodeCount > RANGE_SIZE) (episodeCount + RANGE_SIZE - 1) / RANGE_SIZE else 1
    var chosenRange by rememberSaveable { mutableStateOf<Int?>(null) }
    val rangeIndex = (chosenRange ?: ((continueEpisode - 1) / RANGE_SIZE)).coerceIn(0, rangeCount - 1)
    val rangeStart = rangeIndex * RANGE_SIZE + 1
    val rangeEnd = if (rangeCount > 1) minOf(rangeStart + RANGE_SIZE - 1, episodeCount) else episodeCount
    val episodeRows = remember(episodeCount, rangeStart, rangeEnd) {
        (rangeStart..rangeEnd).chunked(EPISODE_COLUMNS)
    }
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var episodeLayout by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = navInset + 32.dp),
    ) {
        item(key = "hero") { Hero(anime) }

        item(key = "genres") {
            if (anime.genres.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    anime.genres.forEach { genre -> InfoPill(genre) }
                }
            }
        }

        item(key = "action") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassButton(
                    text = actionLabel,
                    onClick = { onPlayEpisode(continueEpisode) },
                    icon = KairoIcons.Play,
                    modifier = Modifier.weight(1.4f),
                    height = 52.dp,
                )
                if (!anime.isMovie && anime.statusShort != "Tamat") {
                    GlassButton(
                        text = if (subscribed) "Subscribed" else "Subscribe",
                        onClick = onToggleSubscribe,
                        icon = if (subscribed) KairoIcons.BellActive else KairoIcons.Bell,
                        primary = false,
                        modifier = Modifier.weight(1f),
                        height = 52.dp,
                    )
                }
            }
        }

        anime.trailerUrl?.let { trailer ->
            item(key = "trailer") {
                GlassButton(
                    text = "Tonton Trailer Resmi",
                    onClick = { onOpenTrailer(trailer) },
                    icon = KairoIcons.Movie,
                    primary = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 10.dp),
                )
            }
        }

        if (anime.watchLinks.isNotEmpty()) {
            item(key = "watch-links") {
                WatchLinksRow(anime.watchLinks, onOpen = onOpenExternal)
            }
        }

        item(key = "synopsis") { SynopsisCard(anime) }

        if (anime.cast.isNotEmpty()) {
            item(key = "cast") { CastRow(anime.cast) }
        }

        item(key = "episodes-header") {
            Column {
                EpisodesHeader(episodeCount = episodeCount, loading = episodesLoading, movie = anime.isMovie)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    GlassChip(label = "Daftar", selected = !episodeLayout, onClick = { episodeLayout = false })
                    Spacer(Modifier.width(8.dp))
                    GlassChip(label = "Grid", selected = episodeLayout, onClick = { episodeLayout = true })
                }
            }
        }

        if (episodesLoading) {
            item(key = "episodes-loading") {
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(120.dp),
                    shape = RoundedCornerShape(20.dp),
                )
            }
        } else if (episodeCount == 0) {
            item(key = "episodes-empty") {
                Text(
                    text = "Data episode belum tersedia. Gunakan tombol di atas atau URL manual di bawah.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.TextTertiary,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        } else {
            if (rangeCount > 1) {
                item(key = "episode-ranges") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 12.dp),
                    ) {
                        items(count = rangeCount, key = { it }) { index ->
                            val start = index * RANGE_SIZE + 1
                            val end = minOf(start + RANGE_SIZE - 1, episodeCount)
                            GlassChip(
                                label = "$start\u2013$end",
                                selected = index == rangeIndex,
                                onClick = { chosenRange = index },
                            )
                        }
                    }
                }
            }
            if (episodeLayout) {
                items(items = episodeRows, key = { it.first() }) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { number ->
                            EpisodeButton(number, progress[number], number == continueEpisode, { onPlayEpisode(number) }, Modifier.weight(1f))
                        }
                        repeat(EPISODE_COLUMNS - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            } else {
                items(items = (rangeStart..rangeEnd).toList(), key = { "episode-list-$it" }) { number ->
                    EpisodeListItem(anime, number, progress[number], number == continueEpisode) { onPlayEpisode(number) }
                }
            }
        }

        item(key = "stream-tools") {
            StreamToolsCard(
                continueEpisode = continueEpisode,
                lastManualUrl = lastManualUrl,
                template = template,
                validateUrl = validateUrl,
                onPlayManual = onPlayManual,
                onSaveTemplate = onSaveTemplate,
            )
        }

        commentsContent()
    }
}

/** Episode yang akan diputar tombol utama: lanjutan dari riwayat (atau berikutnya jika sudah selesai). */
private fun resolveContinueEpisode(
    history: HistoryItem?,
    progress: Map<Int, EpisodeProgress>,
    episodeCount: Int,
): Int {
    if (history == null) return 1
    val last = history.lastEpisode
    val finished = progress[last]?.completed == true
    val hasNext = episodeCount == 0 || last < episodeCount
    return if (finished && hasNext) last + 1 else last
}

@Composable
private fun Hero(anime: Anime) {
    val heroImage = anime.bannerUrl?.takeIf { it.isNotBlank() } ?: anime.imageUrl
    Box(modifier = Modifier.fillMaxWidth().height(430.dp)) {
        PosterImage(url = heroImage, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                0f to Color(0x33000000),
                0.34f to Color(0x66000000),
                0.68f to Color(0xCC080A10),
                1f to KairoColors.BgTop,
            ),
        ))
        Column(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text(text = anime.title, style = MaterialTheme.typography.headlineMedium, color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                anime.scoreLabel?.let { ScoreBadge(score = it) }
                InfoPill(text = anime.type ?: "Anime")
                anime.year?.let { InfoPill(text = it.toString()) }
                InfoPill(text = anime.statusLabel)
            }
            if (anime.genres.isNotEmpty()) {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    anime.genres.take(5).forEach { InfoPill(it) }
                }
            }
            val meta = listOfNotNull(anime.studios.firstOrNull(), anime.episodeLabel, anime.duration?.substringBefore(" per")).joinToString("  •  ")
            if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.82f), maxLines = 2)
        }
    }
}

@Composable
private fun EpisodeListItem(
    anime: Anime,
    number: Int,
    progress: EpisodeProgress?,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    val done = progress?.completed == true
    val shape = RoundedCornerShape(15.dp)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 10.dp)
            .clip(shape)
            .background(if (isCurrent) KairoColors.IceCyan.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.045f))
            .border(1.dp, if (isCurrent) KairoColors.IceCyan.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.07f), shape)
            .kairoClickable(onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(modifier = Modifier.width(112.dp).height(66.dp).clip(RoundedCornerShape(10.dp))) {
            PosterImage(url = anime.imageUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                Text(number.toString(), style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Episode $number", style = MaterialTheme.typography.titleSmall, color = KairoColors.TextPrimary, maxLines = 1)
            Text(
                when { done -> "Selesai ditonton"; isCurrent -> "Lanjutkan menonton"; progress != null -> "Sudah dibuka"; else -> "Belum ditonton" },
                style = MaterialTheme.typography.bodySmall,
                color = if (done || isCurrent) KairoColors.IceCyan else KairoColors.TextTertiary,
            )
            if (progress != null && progress.durationMs > 0L) {
                Box(modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))) {
                    Box(
                        modifier = Modifier.fillMaxWidth((progress.positionMs.toFloat() / progress.durationMs).coerceIn(0f, 1f))
                            .height(3.dp).clip(CircleShape).background(KairoColors.IceCyan),
                    )
                }
            }
        }
        Text(if (done) "✓" else "›", style = MaterialTheme.typography.titleLarge, color = if (done) KairoColors.IceCyan else KairoColors.TextSecondary)
    }
}

@Composable
private fun DetailSkeleton() {
    Column(modifier = Modifier.fillMaxSize()) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp),
            shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
        )
        Spacer(Modifier.height(20.dp))
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(52.dp),
            shape = RoundedCornerShape(26.dp),
        )
        Spacer(Modifier.height(16.dp))
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(140.dp),
            shape = RoundedCornerShape(24.dp),
        )
    }
}

private const val EPISODE_COLUMNS = 5

/** Jumlah episode per rentang pada chip rentang episode. */
private const val RANGE_SIZE = 100

/** Baris tombol "Tonton di platform resmi": tautan streaming berlisensi dari AniList. */
@Composable
private fun WatchLinksRow(links: List<WatchLink>, onOpen: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Tonton di platform resmi",
            style = MaterialTheme.typography.labelLarge,
            color = KairoColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            links.forEach { link ->
                GlassChip(label = link.site, selected = false, onClick = { onOpen(link.url) })
            }
        }
    }
}
