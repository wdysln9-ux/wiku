package com.kairoplay.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import com.kairoplay.app.ui.theme.kairoClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.data.model.EpisodeLogItem
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.GlassIconButton
import com.kairoplay.app.ui.components.PosterImage
import com.kairoplay.app.ui.components.StateMessage
import com.kairoplay.app.ui.main.ProgressTrack
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.clockLabelMs
import com.kairoplay.app.util.epochMsToDate
import com.kairoplay.app.util.formatTime
import android.widget.Toast
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Riwayat sebagai layar tersendiri (dibuka dari tautan "Lihat History" di Home atau dari Profil),
 * membungkus [HistoryContent] dengan tombol kembali mengambang di pojok kiri atas.
 */
@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    onOpenAnime: (Int) -> Unit,
    onPlayEpisode: (malId: Int, title: String, episode: Int, total: Int) -> Unit,
) {
    val viewModel: HistoryViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val listState = rememberLazyListState()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        HistoryContent(
            viewModel = viewModel,
            listState = listState,
            contentPadding = PaddingValues(top = statusTop + 44.dp, bottom = 24.dp),
            onOpenAnime = onOpenAnime,
            onPlayEpisode = onPlayEpisode,
        )
        GlassIconButton(
            icon = KairoIcons.Back,
            contentDescription = "Kembali",
            onClick = onBack,
            size = 38.dp,
            modifier = Modifier
                .statusBarsPadding()
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 3.dp),
        )
    }
}

/** Satu entri episode dalam riwayat (mode Multi). */
private data class LogRow(
    val malId: Int,
    val title: String,
    val imageUrl: String?,
    val episode: Int,
    val positionMs: Long,
    val durationMs: Long,
    val progress: Float,
    val updatedAt: Long,
)

/** Blok satu anime: poster + judul, lalu daftar episode yang pernah ditonton. */
private data class AnimeBlock(
    val malId: Int,
    val title: String,
    val imageUrl: String?,
    val episodes: List<LogRow>,
    val latest: Long,
)

/**
 * Tab Riwayat gaya Wibuku: judul "History" dengan ikon jam, kelompok tanggal relatif
 * ("Hari Ini", "Kemarin", "3 hari lalu"), lalu blok anime dengan entri episode + progres.
 * Tekan lama blok anime untuk menu ekspor/impor riwayat.
 */
@Composable
fun HistoryContent(
    viewModel: HistoryViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenAnime: (Int) -> Unit,
    onPlayEpisode: (malId: Int, title: String, episode: Int, total: Int) -> Unit,
) {
    val multi by viewModel.multi.collectAsStateWithLifecycle()

    var showBackupMenu by remember { mutableStateOf(false) }
    var pendingBackup by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                    writer.write(pendingBackup ?: error("Data backup tidak tersedia"))
                } ?: error("Tidak dapat membuka file tujuan")
            }.onSuccess {
                Toast.makeText(context, "Backup seluruh riwayat berhasil diekspor", Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(context, "Gagal mengekspor: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
        pendingBackup = null
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Tidak dapat membaca file backup")
                    viewModel.importBackup(json)
                }.onSuccess {
                    Toast.makeText(context, "Seluruh riwayat berhasil dipulihkan", Toast.LENGTH_LONG).show()
                }.onFailure {
                    Toast.makeText(context, "Gagal mengimpor: ${it.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val rows: List<LogRow>? = multi?.map { it.toRow() }
    val blocks = remember(rows) {
        rows.orEmpty()
            .groupBy { it.malId }
            .values
            .map { eps ->
                AnimeBlock(
                    malId = eps.first().malId,
                    title = eps.first().title,
                    imageUrl = eps.first().imageUrl,
                    episodes = eps.sortedByDescending { it.episode },
                    latest = eps.maxOf { it.updatedAt },
                )
            }
            .sortedByDescending { it.latest }
    }
    val dateGroups = remember(blocks) { blocks.groupBy { epochMsToDate(it.latest) } }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = contentPadding.calculateTopPadding())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = KairoIcons.Clock,
                    contentDescription = null,
                    tint = KairoColors.TextPrimary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "History",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = KairoColors.TextPrimary,
                )
            }

            when {
                rows == null -> Box(modifier = Modifier.fillMaxSize())

                rows.isEmpty() -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = contentPadding.calculateBottomPadding()),
                    contentAlignment = Alignment.Center,
                ) {
                    StateMessage(
                        icon = KairoIcons.History,
                        title = "Belum ada riwayat",
                        message = "Episode yang Anda tonton akan muncul di sini lengkap dengan progres tonton.",
                    )
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        dateGroups.forEach { (date, group) ->
                            item(key = "group-$date") {
                                Text(
                                    text = relativeDayLabel(date),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = KairoColors.TextPrimary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                )
                            }
                            items(items = group, key = { "anime-${it.malId}" }) { block ->
                                HistoryAnimeBlock(
                                    block = block,
                                    onOpenAnime = { onOpenAnime(block.malId) },
                                    onPlayEpisode = { row ->
                                        onPlayEpisode(row.malId, row.title, row.episode, 0)
                                    },
                                    onLongClick = { showBackupMenu = true },
                                )
                            }
                        }
                    }
                }
            }
        }

        DropdownMenu(
            expanded = showBackupMenu,
            onDismissRequest = { showBackupMenu = false },
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            DropdownMenuItem(
                text = { Text("Ekspor seluruh riwayat") },
                onClick = {
                    showBackupMenu = false
                    scope.launch {
                        runCatching { viewModel.exportBackup() }
                            .onSuccess { backup ->
                                pendingBackup = backup
                                exportLauncher.launch("wiku-riwayat-${System.currentTimeMillis()}.json")
                            }
                            .onFailure {
                                Toast.makeText(context, "Gagal menyiapkan backup: ${it.message}", Toast.LENGTH_LONG).show()
                            }
                    }
                },
            )
            DropdownMenuItem(
                text = { Text("Impor riwayat") },
                onClick = {
                    showBackupMenu = false
                    importLauncher.launch(arrayOf("application/json", "text/*"))
                },
            )
        }
    }
}

private fun relativeDayLabel(date: LocalDate): String {
    val days = ChronoUnit.DAYS.between(date, LocalDate.now()).toInt()
    return when {
        days <= 0 -> "Hari Ini"
        days == 1 -> "Kemarin"
        else -> "$days hari lalu"
    }
}

private fun EpisodeLogItem.toRow(): LogRow = LogRow(
    malId = malId,
    title = title,
    imageUrl = imageUrl,
    episode = episode,
    positionMs = positionMs,
    durationMs = durationMs,
    progress = progress,
    updatedAt = updatedAt,
)

// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryAnimeBlock(
    block: AnimeBlock,
    onOpenAnime: () -> Unit,
    onPlayEpisode: (LogRow) -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onOpenAnime, onLongClick = onLongClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(78.dp)
                    .clip(RoundedCornerShape(8.dp)),
            ) {
                PosterImage(
                    url = block.imageUrl,
                    contentDescription = block.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 4.dp, bottom = 4.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0x99000000))
                        .padding(3.dp),
                ) {
                    Icon(
                        imageVector = KairoIcons.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = block.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        block.episodes.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .kairoClickable { onPlayEpisode(row) }
                    .padding(start = 68.dp, top = 10.dp, bottom = 4.dp),
            ) {
                Column(
                    modifier = Modifier.width(48.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
                    Icon(
                        imageVector = KairoIcons.Clock,
                        contentDescription = null,
                        tint = KairoColors.TextSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = clockLabelMs(row.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = KairoColors.TextSecondary,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Episode ${row.episode}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = KairoColors.TextPrimary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (row.durationMs > 0L) {
                            "${formatTime(row.positionMs)}/${formatTime(row.durationMs)}"
                        } else {
                            "belum diputar"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = KairoColors.TextTertiary,
                    )
                    Spacer(Modifier.height(6.dp))
                    ProgressTrack(progress = row.progress, color = KairoColors.Progress)
                }
            }
        }
    }
}
