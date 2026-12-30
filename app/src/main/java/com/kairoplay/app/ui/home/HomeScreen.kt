package com.kairoplay.app.ui.home

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.data.model.Genres
import com.kairoplay.app.data.model.HistoryItem
import com.kairoplay.app.data.social.ChatMessage
import com.kairoplay.app.data.social.Profile
import com.kairoplay.app.ui.components.AnimeCard
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassTextField
import com.kairoplay.app.ui.components.MiniScore
import com.kairoplay.app.ui.components.NewBadge
import com.kairoplay.app.ui.components.PollWhileStarted
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.components.SectionError
import com.kairoplay.app.ui.components.SectionHeader
import com.kairoplay.app.ui.components.ShimmerBox
import com.kairoplay.app.ui.components.UserAvatar
import com.kairoplay.app.ui.list.ListKind
import com.kairoplay.app.ui.main.CatalogViewModel
import com.kairoplay.app.ui.main.ContinueWatchingRow
import com.kairoplay.app.ui.main.PagedState
import com.kairoplay.app.ui.premium.SocialInfoViewModel
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.formatCompact
import com.kairoplay.app.util.formatThousands
import kotlinx.coroutines.delay

private const val COLUMNS = 3
private const val COMPLETED_COUNT = 33
private const val GENRE_ROW_COUNT = 10
private const val BANNER_COUNT = 5
private const val BANNER_AUTOPLAY_MS = 5_000L
private val GenreCardWidth = 150.dp
private val RecentCardWidth = 172.dp

/** Urutan hasil pencarian, gaya dropdown "Relevant" pada aplikasi referensi. */
private enum class SearchSort(val label: String) {
    RELEVANT("Relevant"),
    POPULAR("Populer"),
    SCORE("Skor Tertinggi"),
}

/**
 * Beranda gaya Wibuku: bar atas (koin, nama + level, avatar, lonceng), banner Premium,
 * carousel anime, kolom cari, Genres, New Update Anime, lalu bagian lanjutan.
 * Saat kolom cari berisi ≥ 2 huruf, isi Beranda diganti hasil pencarian gaya daftar.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun HomeContent(
    viewModel: HomeViewModel,
    catalog: CatalogViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    displayName: String,
    onOpenAnime: (Int) -> Unit,
    onResume: (HistoryItem) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenSubscribed: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenList: (kind: ListKind, genre: String) -> Unit,
    social: SocialInfoViewModel,
    onOpenChat: () -> Unit,
    onOpenPremium: () -> Unit,
) {
    var carouselImageColor by remember { mutableStateOf(Color.Transparent) }
    val animatedCarouselColor by androidx.compose.animation.animateColorAsState(targetValue = carouselImageColor, animationSpec = androidx.compose.animation.core.tween(900), label = "carouselImageColor")
    val softenedCarouselColor = androidx.compose.ui.graphics.lerp(animatedCarouselColor, KairoColors.BgBottom, 0.38f)
    val showCarouselImageColor by viewModel.showCarouselImageColor.collectAsStateWithLifecycle()
    var carouselBackgroundScroll by remember { mutableFloatStateOf(0f) }
    val carouselBackgroundScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                carouselBackgroundScroll += consumed.y
                return Offset.Zero
            }
        }
    }
    val socialState by social.state.collectAsStateWithLifecycle()
    val showGlobalChat by viewModel.showGlobalChat.collectAsStateWithLifecycle()
    val showCarouselIndicators by viewModel.showCarouselIndicators.collectAsStateWithLifecycle()
    val carouselTitleShade by viewModel.carouselTitleShade.collectAsStateWithLifecycle()
    val carouselTitleShadeHeight by viewModel.carouselTitleShadeHeight.collectAsStateWithLifecycle()
    val posterGradientStart by viewModel.posterGradientStart.collectAsStateWithLifecycle()
    val banner by viewModel.banner.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val hot by viewModel.hot.collectAsStateWithLifecycle()
    val completed by viewModel.completed.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val watchlistIds by viewModel.watchlistIds.collectAsStateWithLifecycle()
    val historyIds by viewModel.historyIds.collectAsStateWithLifecycle()
    val query by catalog.query.collectAsStateWithLifecycle()
    val search by catalog.search.collectAsStateWithLifecycle()
    val trimmed = query.trim()
    val searching = trimmed.length >= 2
    var searchSort by rememberSaveable { mutableStateOf(SearchSort.RELEVANT) }

    val visibleGenreChips = Genres.all
    val visibleGenreSections = remember { Genres.all.shuffled().take(3) }

    PollWhileStarted(intervalMs = 30_000L, key = socialState.configured && showGlobalChat) { social.refreshLatest() }

    LaunchedEffect(searching) { listState.scrollToItem(0) }

    Box(modifier = Modifier.fillMaxSize().background(KairoColors.BgBottom)) {
        if (showCarouselImageColor) {
            Box(
                modifier = Modifier.fillMaxWidth().height(820.dp)
                    .graphicsLayer { translationY = carouselBackgroundScroll }
                    .background(Brush.verticalGradient(
                        0.00f to KairoColors.BgBottom,
                        0.12f to KairoColors.BgBottom,
                        0.22f to softenedCarouselColor.copy(alpha = 0.26f),
                        0.48f to softenedCarouselColor.copy(alpha = 0.17f),
                        0.72f to KairoColors.BgBottom,
                        1.00f to KairoColors.BgBottom,
                    )),
            )
        }
        LazyColumn(
            state = listState,
            contentPadding = contentPadding,
            modifier = Modifier.fillMaxSize().nestedScroll(carouselBackgroundScrollConnection),
        ) {
        if (!searching) {
            item(key = "profile") {
                WibukuTopBar(
                    me = socialState.me,
                    displayName = displayName,
                    onOpenProfile = onOpenProfile,
                    onOpenNotifications = onOpenSubscribed,
                )
            }
            item(key = "premium") {
                PremiumBanner(onClick = onOpenPremium)
            }
        }

        if (searching) {
            item(key = "search-bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .kairoClickable { catalog.onQueryChange("") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = KairoIcons.Back,
                            contentDescription = "Kembali ke Beranda",
                            tint = KairoColors.TextPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    GlassTextField(
                        value = query,
                        onValueChange = catalog::onQueryChange,
                        placeholder = "Cari Anime Di Sini",
                        leadingIcon = KairoIcons.Search,
                        imeAction = androidx.compose.ui.text.input.ImeAction.Search,
                        height = 48.dp,
                        modifier = Modifier.weight(1f),
                        flatStyle = true,
                    )
                }
            }
            item(key = "search-caption") {
                SearchCaption(
                    count = search.items.size,
                    sort = searchSort,
                    onSortChange = { searchSort = it },
                )
            }
            val sorted = when (searchSort) {
                SearchSort.RELEVANT -> search.items
                SearchSort.POPULAR -> search.items.sortedByDescending { it.popularity ?: 0 }
                SearchSort.SCORE -> search.items.sortedByDescending { it.score ?: 0.0 }
            }
            when {
                search.items.isEmpty() && search.error != null -> item(key = "search-error") {
                    SectionError(message = search.error.orEmpty(), onRetry = catalog::retrySearch)
                }
                search.items.isEmpty() && search.loading -> items(count = 4, key = { "search-skeleton-$it" }) {
                    SearchSkeletonRow()
                }
                search.items.isEmpty() -> item(key = "search-empty") {
                    Text(
                        text = "Tidak ada anime untuk “$trimmed”. Coba kata kunci lain.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextTertiary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                else -> items(items = sorted, key = { "search-${it.malId}" }) { anime ->
                    SearchResultRow(anime = anime, onClick = { onOpenAnime(anime.malId) })
                }
            }
            if (search.items.isNotEmpty() && (search.hasNext || search.appending || search.appendError != null)) {
                item(key = "search-more") {
                    LaunchedEffect(search.items.size) { catalog.loadMoreSearch() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (search.appendError != null && !search.appending) {
                            GlassButton(
                                text = "Gagal memuat — coba lagi",
                                icon = KairoIcons.Retry,
                                primary = false,
                                height = 44.dp,
                                onClick = catalog::loadMoreSearch,
                            )
                        } else {
                            CircularProgressIndicator(
                                color = KairoColors.IceCyan,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
            }
            return@LazyColumn
        }

        // ---------- Banner carousel ----------
        item(key = "banner") {
            BannerCarousel(
                state = banner,
                onOpenAnime = onOpenAnime,
                onRetry = viewModel::loadBanner,
                showIndicators = showCarouselIndicators,
                titleShade = carouselTitleShade,
                titleShadeHeight = carouselTitleShadeHeight,
                onImageColorChange = { hex -> carouselImageColor = hex?.let { runCatching { Color(AndroidColor.parseColor(it)) }.getOrNull() } ?: Color.Transparent },
            )
        }

        item(key = "search") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                GlassTextField(
                    value = query,
                    onValueChange = catalog::onQueryChange,
                    placeholder = "Cari Anime Di Sini",
                    leadingIcon = KairoIcons.Search,
                    imeAction = androidx.compose.ui.text.input.ImeAction.Search,
                    height = 56.dp,
                    modifier = Modifier.fillMaxWidth(),
                    flatStyle = true,
                )
            }
        }

        // ---------- Strip chat Global ----------
        if (socialState.configured && showGlobalChat) {
            item(key = "global-strip") {
                GlobalChatStrip(message = socialState.latestMessage, onClick = onOpenChat)
            }
        }

        // ---------- Genres ----------
        item(key = "genres-header") { SectionHeader(title = "Genres") }
        item(key = "genres-chips") {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                visibleGenreChips.forEach { spec ->
                    GenreChip(label = spec.label, onClick = { onOpenList(ListKind.GENRE, spec.label) })
                }
            }
        }

        // ---------- New Update Anime (baris horizontal kartu lanskap) ----------
        item(key = "recent-header") {
            SectionHeader(
                title = "New Update Anime",
                actionLabel = "Lihat Jadwal",
                onAction = onOpenSchedule,
                topPadding = 24.dp,
            )
        }
        recentRow(
            state = recent,
            onOpenAnime = onOpenAnime,
            onAppend = { viewModel.loadRecent(append = true) },
            onRetry = { viewModel.loadRecent(append = false) },
        )

        // ---------- Terakhir Ditonton ----------
        if (history.isNotEmpty()) {
            item(key = "continue-header") {
                SectionHeader(
                    title = "Terakhir Ditonton",
                    actionLabel = "Lihat Lainnya",
                    onAction = onOpenHistory,
                    topPadding = 22.dp,
                )
            }
            item(key = "continue-row") {
                ContinueWatchingRow(
                    items = history,
                    title = null,
                    horizontalPadding = 16.dp,
                    onOpen = { onOpenAnime(it.anime.malId) },
                    onResume = onResume,
                )
            }
        }

        // ---------- Hot Anime ----------
        item(key = "hot-header") {
            SectionHeader(
                title = "Hot Anime",
                actionLabel = "Lihat Peringkat",
                onAction = { onOpenList(ListKind.HOT, "") },
            )
        }
        item(key = "hot-body") {
            val error = hot.error
            when {
                hot.items.isEmpty() && error != null -> SectionError(message = error, onRetry = viewModel::loadHot)
                hot.items.isEmpty() -> HotSkeleton()
                else -> HotRanking(items = hot.items.take(3), onOpenAnime = onOpenAnime)
            }
        }

        // ---------- Completed Anime ----------
        item(key = "completed-header") {
            SectionHeader(
                title = "Completed Anime",
                actionLabel = "Lihat Lainnya",
                onAction = { onOpenList(ListKind.COMPLETED, "") },
            )
        }
        posterSection(
            keyPrefix = "completed",
            state = completed,
            maxItems = COMPLETED_COUNT,
            skeletonRows = 2,
            watchlistIds = watchlistIds,
            historyIds = historyIds,
            onOpenAnime = onOpenAnime,
            onRetry = viewModel::loadCompleted,
            gradientStart = posterGradientStart,
        )

        // ---------- Bagian per genre (dimuat saat digulir ke sini) ----------
        visibleGenreSections.forEach { spec ->
            item(key = "genre-header-${spec.label}") {
                LaunchedEffect(spec.label) { viewModel.ensureGenre(spec) }
                SectionHeader(
                    title = "${spec.label} Anime",
                    actionLabel = "Lihat Genre",
                    onAction = { onOpenList(ListKind.GENRE, spec.label) },
                    topPadding = 28.dp,
                )
            }
            item(key = "genre-row-${spec.label}") {
                GenreRow(
                    state = genres[spec.label] ?: PagedState(),
                    watchlistIds = watchlistIds,
                    historyIds = historyIds,
                    onOpenAnime = onOpenAnime,
                    onRetry = { viewModel.loadGenre(spec) },
                    gradientStart = posterGradientStart,
                )
            }
        }
    }
    }
}

// ---------------------------------------------------------------------------------------------
// Bar atas gaya Wibuku: koin di kiri, nama + level di tengah, avatar & lonceng di kanan
// ---------------------------------------------------------------------------------------------

@Composable
private fun WibukuTopBar(
    me: Profile?,
    displayName: String,
    onOpenProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
) {
    val level = me?.level ?: 1
    val xpInto = (me?.xp ?: 0L) - 50L * level * (level - 1)
    val percent = if (level > 0) (xpInto.coerceAtLeast(0L) / level).toInt().coerceIn(0, 100) else 0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.kairoClickable(onClick = onOpenProfile),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = KairoIcons.Key,
                contentDescription = "Koin",
                tint = Color(0xFFFFC107),
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = formatThousands(me?.koin ?: 0L),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .kairoClickable(onClick = onOpenProfile),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = me?.username?.takeIf { it.isNotBlank() } ?: displayName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (me != null) "#${me.idNum} Level $level ( $percent% )" else "Ketuk untuk masuk",
                style = MaterialTheme.typography.labelSmall,
                color = KairoColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(
                name = me?.username ?: displayName,
                avatarUrl = me?.avatarUrl,
                size = 38.dp,
                premium = me?.premiumActive == true,
                modifier = Modifier.kairoClickable(onClick = onOpenProfile),
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.kairoClickable(onClick = onOpenNotifications)) {
                Icon(
                    imageVector = KairoIcons.Bell,
                    contentDescription = "Subscribed dan notifikasi",
                    tint = KairoColors.TextPrimary,
                    modifier = Modifier.size(24.dp),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF3B30)),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Banner Premium gaya Wibuku (maroon, mahkota + harga)
// ---------------------------------------------------------------------------------------------

@Composable
private fun PremiumBanner(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF4A1A20), Color(0xFF2B0F13))))
            .border(1.dp, Color(0xFF6B2A32), RoundedCornerShape(14.dp))
            .kairoClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF1A0B0D))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = KairoIcons.Premium,
                    contentDescription = null,
                    tint = Color(0xFFFFC107),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Premium",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "Harga Mulai Dari Rp. 12.000",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    maxLines = 1,
                )
                Text(
                    text = "Tanpa Iklan Yuk Beli :)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFD8A9AE),
                    maxLines = 1,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Hasil pencarian: judul + jumlah + dropdown urutan, lalu baris daftar
// ---------------------------------------------------------------------------------------------

@Composable
private fun SearchCaption(count: Int, sort: SearchSort, onSortChange: (SearchSort) -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Hasil Pencarian ($count)",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = KairoColors.TextPrimary,
            modifier = Modifier.weight(1f),
        )
        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .kairoClickable { menuOpen = true }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = sort.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = KairoColors.TextPrimary,
                )
                Icon(
                    imageVector = KairoIcons.ExpandMore,
                    contentDescription = "Urutkan hasil",
                    tint = KairoColors.TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                containerColor = KairoColors.SurfaceHigh,
            ) {
                SearchSort.entries.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option.label,
                                color = if (option == sort) KairoColors.IceCyan else KairoColors.TextPrimary,
                            )
                        },
                        onClick = {
                            onSortChange(option)
                            menuOpen = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(anime: Anime, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .kairoClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .width(84.dp)
                .height(118.dp)
                .clip(RoundedCornerShape(8.dp)),
        ) {
            PosterImage(
                url = anime.imageUrl,
                contentDescription = anime.title,
                modifier = Modifier.fillMaxSize(),
            )
            anime.episodeBadge?.let { label ->
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 5.dp, bottom = 4.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = anime.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                anime.popularity?.let { count ->
                    Icon(
                        imageVector = KairoIcons.Eye,
                        contentDescription = null,
                        tint = KairoColors.TextTertiary,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${formatCompact(count)} views",
                        style = MaterialTheme.typography.labelSmall,
                        color = KairoColors.TextSecondary,
                    )
                    Spacer(Modifier.width(10.dp))
                }
                anime.scoreLabel?.let { score ->
                    Icon(
                        imageVector = KairoIcons.Star,
                        contentDescription = null,
                        tint = Color(0xFFFFC107),
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = score,
                        style = MaterialTheme.typography.labelSmall,
                        color = KairoColors.TextSecondary,
                    )
                }
            }
            anime.synopsis?.takeIf { it.isNotBlank() }?.let { synopsis ->
                Spacer(Modifier.height(5.dp))
                Text(
                    text = synopsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.TextTertiary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SearchSkeletonRow() {
    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        ShimmerBox(
            modifier = Modifier.width(84.dp).height(118.dp),
            shape = RoundedCornerShape(8.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ShimmerBox(modifier = Modifier.fillMaxWidth().height(16.dp), shape = RoundedCornerShape(4.dp))
            ShimmerBox(modifier = Modifier.fillMaxWidth(0.6f).height(12.dp), shape = RoundedCornerShape(4.dp))
            ShimmerBox(modifier = Modifier.fillMaxWidth().height(40.dp), shape = RoundedCornerShape(4.dp))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Strip chat Global
// ---------------------------------------------------------------------------------------------

@Composable
private fun GlobalChatStrip(message: ChatMessage?, onClick: () -> Unit) {
    FlatCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp),
        shape = RoundedCornerShape(22.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1B2B45))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = KairoIcons.Chat,
                    contentDescription = null,
                    tint = KairoColors.IceCyanSoft,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Global",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = KairoColors.IceCyanSoft,
                )
            }
            Spacer(Modifier.width(12.dp))
            if (message != null) {
                UserAvatar(
                    name = message.profiles?.username.orEmpty(),
                    avatarUrl = message.profiles?.avatarUrl,
                    size = 30.dp,
                    premium = message.profiles?.premiumActive == true,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = (message.profiles?.username ?: "Pengguna") + ": " + message.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KairoColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Text(
                    text = "Mulai obrolan di chat Global",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KairoColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Icon(
                imageVector = KairoIcons.ChevronRight,
                contentDescription = null,
                tint = KairoColors.TextSecondary,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Banner carousel
// ---------------------------------------------------------------------------------------------

@Composable
private fun BannerCarousel(
    state: PagedState,
    onOpenAnime: (Int) -> Unit,
    onRetry: () -> Unit,
    showIndicators: Boolean,
    titleShade: Float,
    titleShadeHeight: Float,
    onImageColorChange: (String?) -> Unit,
) {
    val ranked = state.items.mapIndexed { index, anime -> (index + 1) to anime }
    val withBanner = ranked.filter { it.second.bannerUrl != null }
    val slides = (if (withBanner.size >= 3) withBanner else ranked).take(BANNER_COUNT)

    when {
        slides.isEmpty() && state.error != null -> {
            Box(modifier = Modifier.padding(top = 8.dp)) {
                SectionError(message = state.error, onRetry = onRetry)
            }
        }

        slides.isEmpty() -> {
            ShimmerBox(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .fillMaxWidth()
                    .aspectRatio(BannerAspect),
                shape = RoundedCornerShape(14.dp),
            )
        }

        else -> {
            val pager = rememberPagerState(pageCount = { slides.size })
            LaunchedEffect(slides.size) {
                if (slides.size > 1) {
                    while (true) {
                        delay(BANNER_AUTOPLAY_MS)
                        pager.animateScrollToPage((pager.currentPage + 1) % slides.size)
                    }
                }
            }
            Column(modifier = Modifier.padding(top = 8.dp)) {
                HorizontalPager(
                    state = pager,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    pageSpacing = 16.dp,
                ) { page ->
                    val (_, anime) = slides[page]
                    LaunchedEffect(anime.malId, anime.imageColor) { onImageColorChange(anime.imageColor) }
                    BannerSlide(anime = anime, titleShade = titleShade, titleShadeHeight = titleShadeHeight, onClick = { onOpenAnime(anime.malId) })
                }
                if (showIndicators) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        repeat(slides.size) { index ->
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 5.dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (index == pager.currentPage) KairoColors.Blue else Color.White.copy(alpha = 0.25f),
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val BannerAspect = 2.1f

@Composable
private fun BannerSlide(anime: Anime, titleShade: Float, titleShadeHeight: Float, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(BannerAspect)
            .clip(shape)
            .kairoClickable(onClick = onClick),
    ) {
        PosterImage(
            url = anime.bannerUrl ?: anime.imageUrl,
            contentDescription = anime.title,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(titleShadeHeight)
                .background(Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0f),
                    1f to Color.Black.copy(alpha = titleShade.coerceIn(0f, 0.9f)),
                )),
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = KairoIcons.Movie,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "ANIME",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
            )
        }
        Text(
            text = anime.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// New Update Anime: baris horizontal kartu lanskap dengan badge New + rating
// ---------------------------------------------------------------------------------------------

private fun LazyListScope.recentRow(
    state: PagedState,
    onOpenAnime: (Int) -> Unit,
    onAppend: () -> Unit,
    onRetry: () -> Unit,
) {
    val error = state.error
    when {
        state.items.isEmpty() && error != null -> item(key = "recent-error") {
            SectionError(message = error, onRetry = onRetry)
        }
        state.items.isEmpty() -> item(key = "recent-skeleton") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                userScrollEnabled = false,
            ) {
                items(count = 3) {
                    ShimmerBox(
                        modifier = Modifier.width(RecentCardWidth).aspectRatio(16f / 9f),
                        shape = RoundedCornerShape(10.dp),
                    )
                }
            }
        }
        else -> item(key = "recent-row") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(items = state.items, key = { _, anime -> anime.malId }) { index, anime ->
                    if (index >= state.items.size - 4 && state.hasNext && !state.appending) {
                        LaunchedEffect(state.items.size) { onAppend() }
                    }
                    RecentCard(anime = anime, onClick = { onOpenAnime(anime.malId) })
                }
                if (state.appending) {
                    item(key = "recent-appending") {
                        Box(
                            modifier = Modifier.width(60.dp).aspectRatio(16f / 9f),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                color = KairoColors.IceCyan,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentCard(anime: Anime, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(RecentCardWidth)
            .kairoClickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp)),
        ) {
            PosterImage(
                url = anime.imageUrl,
                contentDescription = anime.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            if (anime.isNew) {
                NewBadge(Modifier.align(Alignment.TopStart))
            }
            anime.scoreLabel?.let { score ->
                MiniScore(score, Modifier.align(Alignment.TopEnd))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = anime.title,
            style = MaterialTheme.typography.labelMedium,
            color = KairoColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        anime.popularity?.let { count ->
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = KairoIcons.Eye,
                    contentDescription = null,
                    tint = KairoColors.TextTertiary,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${formatCompact(count)} views",
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoColors.TextSecondary,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Baris horizontal per genre
// ---------------------------------------------------------------------------------------------

@Composable
private fun GenreRow(
    state: PagedState,
    gradientStart: Float,
    watchlistIds: Set<Int>,
    historyIds: Set<Int>,
    onOpenAnime: (Int) -> Unit,
    onRetry: () -> Unit,
) {
    val error = state.error
    when {
        state.items.isEmpty() && error != null -> SectionError(message = error, onRetry = onRetry)

        state.items.isEmpty() -> LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            userScrollEnabled = false,
        ) {
            items(count = 3) {
                ShimmerBox(
                    modifier = Modifier
                        .width(GenreCardWidth)
                        .aspectRatio(0.73f),
                    shape = RoundedCornerShape(9.dp),
                )
            }
        }

        else -> LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items = state.items.take(GENRE_ROW_COUNT), key = { it.malId }) { anime ->
                AnimeCard(
                    anime = anime,
                    inWatchlist = anime.malId in watchlistIds,
                    hasHistory = anime.malId in historyIds,
                    onClick = { onOpenAnime(anime.malId) },
                    modifier = Modifier.width(GenreCardWidth),
                    gradientStart = gradientStart,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Bagian grid poster
// ---------------------------------------------------------------------------------------------

private fun LazyListScope.posterSection(
    keyPrefix: String,
    state: PagedState,
    maxItems: Int,
    skeletonRows: Int,
    watchlistIds: Set<Int>,
    historyIds: Set<Int>,
    onOpenAnime: (Int) -> Unit,
    onRetry: () -> Unit,
    gradientStart: Float = 0.80f,
    emptyText: String = "Belum ada anime di bagian ini.",
) {
    val error = state.error
    when {
        state.items.isEmpty() && error != null -> {
            item(key = "$keyPrefix-error") { SectionError(message = error, onRetry = onRetry) }
        }

        state.items.isEmpty() && (state.loading || state.page == 0) -> {
            items(count = skeletonRows, key = { "$keyPrefix-skeleton-$it" }) { PosterSkeletonRow() }
        }

        state.items.isEmpty() -> {
            item(key = "$keyPrefix-empty") {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.TextTertiary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        else -> {
            val rows = state.items.take(maxItems).chunked(COLUMNS)
            itemsIndexed(items = rows, key = { index, _ -> "$keyPrefix-row-$index" }) { _, row ->
                PosterRow(
                    row = row,
                    watchlistIds = watchlistIds,
                    historyIds = historyIds,
                    onOpenAnime = onOpenAnime,
                    gradientStart = gradientStart,
                )
            }
        }
    }
}

@Composable
private fun PosterRow(
    row: List<Anime>,
    gradientStart: Float,
    watchlistIds: Set<Int>,
    historyIds: Set<Int>,
    onOpenAnime: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        row.forEach { anime ->
            AnimeCard(
                anime = anime,
                inWatchlist = anime.malId in watchlistIds,
                hasHistory = anime.malId in historyIds,
                onClick = { onOpenAnime(anime.malId) },
                modifier = Modifier.weight(1f),
                gradientStart = gradientStart,
            )
        }
        repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun PosterSkeletonRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(COLUMNS) {
            ShimmerBox(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(0.56f),
                shape = RoundedCornerShape(16.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Chip genre
// ---------------------------------------------------------------------------------------------

@Composable
private fun GenreChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(KairoColors.Surface)
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
            .kairoClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = KairoColors.TextPrimary,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Hot Anime — peringkat #1 besar, #2 dan #3 bertumpuk di kanan
// ---------------------------------------------------------------------------------------------

private val HotHeight = 300.dp

@Composable
private fun HotRanking(items: List<Anime>, onOpenAnime: (Int) -> Unit) {
    val first = items.getOrNull(0) ?: return
    val second = items.getOrNull(1)
    val third = items.getOrNull(2)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(HotHeight),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HotCard(
            rank = 1,
            anime = first,
            onClick = { onOpenAnime(first.malId) },
            modifier = Modifier
                .weight(1.2f)
                .fillMaxHeight(),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (second != null) {
                HotCard(
                    rank = 2,
                    anime = second,
                    onClick = { onOpenAnime(second.malId) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            }
            if (third != null) {
                HotCard(
                    rank = 3,
                    anime = third,
                    onClick = { onOpenAnime(third.malId) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun HotSkeleton() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(HotHeight),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ShimmerBox(
            modifier = Modifier
                .weight(1.2f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(20.dp),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ShimmerBox(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
            )
            ShimmerBox(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
            )
        }
    }
}

@Composable
private fun HotCard(
    rank: Int,
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    val big = rank == 1
    Box(
        modifier = modifier
            .clip(shape)
            .kairoClickable(onClick = onClick)
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape),
    ) {
        PosterImage(
            url = anime.imageUrl,
            contentDescription = anime.title,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.35f to Color.Transparent,
                        1f to Color(0xEE070A0F),
                    ),
                ),
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFFB300))
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Text(
                text = "#$rank",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color(0xFF1B1300),
            )
        }

        anime.scoreLabel?.let { score ->
            MiniScore(
                score = score,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
            )
        }
        if (anime.isNew) {
            NewBadge(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 34.dp, end = 8.dp),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Text(
                text = anime.title,
                style = if (big) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
                color = Color.White,
                maxLines = if (big) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            anime.episodeBadge?.let { label ->
                Spacer(Modifier.height(3.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }
        }
    }
}
