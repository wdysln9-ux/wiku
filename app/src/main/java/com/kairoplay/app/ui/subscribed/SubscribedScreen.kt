package com.kairoplay.app.ui.subscribed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kairoplay.app.ui.components.AnimeCard
import com.kairoplay.app.ui.components.ShimmerBox
import com.kairoplay.app.ui.components.StateMessage
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons

private const val COLUMNS = 3

/** Tab Subscribed gaya Wibuku: judul "Subscribed Anime" + grid 3 kolom dengan badge New, rating, episode, gembok, dan progres merah. */
@Composable
fun SubscribedContent(
    viewModel: SubscribedViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenAnime: (Int) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val all = state.ongoing + state.completed

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = KairoIcons.Subscribed,
                    contentDescription = null,
                    tint = KairoColors.TextPrimary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Subscribed Anime",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = KairoColors.TextPrimary,
                )
            }
        }

        when {
            state.loading -> items(count = 2, key = { "skeleton-$it" }) { SkeletonRow() }

            state.total == 0 -> item(key = "empty") {
                StateMessage(
                    icon = KairoIcons.Subscribed,
                    title = "Belum ada anime tersimpan",
                    message = "Buka halaman detail anime lalu ketuk ikon bookmark atau lonceng. " +
                        "Anime yang Anda simpan muncul di sini beserta episode barunya.",
                    modifier = Modifier.padding(top = 24.dp),
                )
            }

            else -> {
                itemsIndexed(items = all.chunked(COLUMNS), key = { index, _ -> "row-$index" }) { _, row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { anime ->
                            AnimeCard(
                                anime = anime,
                                inWatchlist = false,
                                hasHistory = false,
                                onClick = { onOpenAnime(anime.malId) },
                                modifier = Modifier.weight(1f),
                                locked = true,
                                progress = state.progressByAnime[anime.malId],
                            )
                        }
                        repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkeletonRow() {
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
