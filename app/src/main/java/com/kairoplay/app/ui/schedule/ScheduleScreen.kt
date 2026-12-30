package com.kairoplay.app.ui.schedule

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kairoplay.app.data.model.Anime
import com.kairoplay.app.ui.components.MiniScore
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.components.SectionError
import com.kairoplay.app.ui.components.ShimmerBox
import com.kairoplay.app.ui.components.StateMessage
import com.kairoplay.app.ui.components.StatusPill
import com.kairoplay.app.ui.main.PagedState
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.clockLabel
import com.kairoplay.app.util.dayMonthLabel
import com.kairoplay.app.util.dayNameFull
import com.kairoplay.app.util.dayNameShort
import com.kairoplay.app.util.epochMsToDayMonth
import com.kairoplay.app.util.formatCompact
import kotlinx.coroutines.delay
import java.time.LocalDate

private val SidePadding = 16.dp
private const val NEW_WINDOW_SECONDS = 2 * 86_400L

/**
 * Tab Jadwal gaya Wibuku: judul "Jadwal Tayang", strip hari, lalu daftar anime hari terpilih
 * dengan badge episode biru, jumlah views, jam tayang, dan status "New Update"/"Menunggu Update".
 */
@Composable
fun ScheduleContent(
    viewModel: ScheduleViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenAnime: (Int) -> Unit,
) {
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val days by viewModel.days.collectAsStateWithLifecycle()

    val nowSeconds by produceState(initialValue = System.currentTimeMillis() / 1000L) {
        while (true) {
            delay(30_000L)
            value = System.currentTimeMillis() / 1000L
        }
    }

    val state = days[selected] ?: PagedState(loading = true)
    val visible = state.items
    val timed = visible.filter { it.airingAt != null }.sortedBy { it.airingAt }
    val untimed = visible.filter { it.airingAt == null }
    val isToday = selected == viewModel.today

    Column(modifier = Modifier.fillMaxSize()) {
        Header(
            week = viewModel.week,
            today = viewModel.today,
            selected = selected,
            onSelect = viewModel::select,
            modifier = Modifier.padding(top = contentPadding.calculateTopPadding()),
        )

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "day-header") {
                DayHeader(date = selected, isToday = isToday, count = visible.size, showCount = !state.loading && state.error == null)
            }

            when {
                state.loading && state.items.isEmpty() -> items(count = 4, key = { "skeleton-$it" }) { SkeletonRow() }

                state.error != null -> item(key = "error") {
                    Box(modifier = Modifier.padding(top = 16.dp)) {
                        SectionError(message = state.error, onRetry = { viewModel.retry(selected) })
                    }
                }

                visible.isEmpty() -> item(key = "empty") {
                    StateMessage(
                        icon = KairoIcons.Calendar,
                        title = "Tidak ada jadwal",
                        message = "Belum ada episode yang dijadwalkan pada hari ini.",
                        modifier = Modifier.padding(top = 24.dp),
                    )
                }

                else -> {
                    items(items = timed, key = { "t-${it.malId}-${it.airingAt}" }) { anime ->
                        ScheduleRow(anime = anime, nowSeconds = nowSeconds, onClick = { onOpenAnime(anime.malId) })
                    }
                    if (untimed.isNotEmpty()) {
                        item(key = "untimed-label") {
                            Text(
                                text = "JAM TAYANG BELUM DIKETAHUI",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFF59E0B),
                                modifier = Modifier.padding(start = SidePadding, top = 18.dp, bottom = 6.dp),
                            )
                        }
                        items(items = untimed, key = { "u-${it.malId}" }) { anime ->
                            ScheduleRow(anime = anime, nowSeconds = nowSeconds, onClick = { onOpenAnime(anime.malId) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(
    week: List<LocalDate>,
    today: LocalDate,
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SidePadding, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = KairoIcons.Calendar,
                contentDescription = null,
                tint = KairoColors.TextPrimary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Jadwal Tayang",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            week.forEach { date ->
                DayCell(
                    date = date,
                    isToday = date == today,
                    selected = date == selected,
                    onClick = { onSelect(date) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isToday: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) Color.White else Color.Transparent,
        animationSpec = tween(200),
        label = "dayBg",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF111214) else KairoColors.TextTertiary,
        animationSpec = tween(200),
        label = "dayLabel",
    )
    val numberColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF111214) else KairoColors.TextSecondary,
        animationSpec = tween(200),
        label = "dayNumber",
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(bg)
                .kairoClickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = date.dayNameShort(),
                style = MaterialTheme.typography.labelMedium,
                color = labelColor,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = numberColor,
            )
            Spacer(Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            !isToday -> Color.Transparent
                            selected -> KairoColors.Blue
                            else -> KairoColors.Blue
                        },
                    ),
            )
        }
    }
}

@Composable
private fun DayHeader(date: LocalDate, isToday: Boolean, count: Int, showCount: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SidePadding, vertical = 12.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = if (isToday) "${date.dayNameFull()} (Hari Ini)" else "${date.dayNameFull()} (${date.dayMonthLabel()})",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = KairoColors.TextPrimary,
        )
        Spacer(Modifier.width(10.dp))
        if (showCount) {
            Text(
                text = "$count Anime",
                style = MaterialTheme.typography.labelLarge,
                color = KairoColors.TextTertiary,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
    }
}

@Composable
private fun ScheduleRow(anime: Anime, nowSeconds: Long, onClick: () -> Unit) {
    val airingAt = anime.airingAt
    val aired = airingAt != null && airingAt <= nowSeconds
    val isNewUpdate = aired && nowSeconds - (airingAt ?: 0L) <= NEW_WINDOW_SECONDS

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .kairoClickable(onClick = onClick)
            .padding(horizontal = SidePadding, vertical = 9.dp),
    ) {
        Box(
            modifier = Modifier
                .width(64.dp)
                .height(92.dp)
                .clip(RoundedCornerShape(8.dp)),
        ) {
            PosterImage(
                url = anime.imageUrl,
                contentDescription = anime.title,
                modifier = Modifier.fillMaxSize(),
            )
            anime.scoreLabel?.let { score ->
                MiniScore(score, Modifier.align(Alignment.TopStart))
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
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                anime.latestEpisode?.let { episode ->
                    StatusPill(text = "Episode $episode")
                    Spacer(Modifier.width(8.dp))
                }
                anime.popularity?.let { count ->
                    Icon(
                        imageVector = KairoIcons.Eye,
                        contentDescription = null,
                        tint = KairoColors.TextTertiary,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = formatCompact(count),
                        style = MaterialTheme.typography.labelSmall,
                        color = KairoColors.TextSecondary,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                if (airingAt != null) {
                    Icon(
                        imageVector = KairoIcons.Clock,
                        contentDescription = null,
                        tint = KairoColors.TextTertiary,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${epochMsToDayMonth(airingAt * 1000L)} ${clockLabel(airingAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = KairoColors.TextSecondary,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            if (isNewUpdate) {
                StatusPill(text = "New Update")
            } else {
                Text(
                    text = "Menunggu Update",
                    style = MaterialTheme.typography.labelSmall,
                    color = KairoColors.TextTertiary,
                )
            }
        }
    }
}

@Composable
private fun SkeletonRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SidePadding, vertical = 9.dp),
    ) {
        ShimmerBox(
            modifier = Modifier
                .width(64.dp)
                .height(92.dp),
            shape = RoundedCornerShape(8.dp),
        )
        Spacer(Modifier.width(12.dp))
        ShimmerBox(
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .align(Alignment.CenterVertically),
            shape = RoundedCornerShape(10.dp),
        )
    }
}
