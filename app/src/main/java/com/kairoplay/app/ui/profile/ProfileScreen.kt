package com.kairoplay.app.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.theme.KairoColors

/** Profil berisi data akun AnimeX dan statistik tontonan lokal perangkat. */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory),
    accountViewModel: AccountViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val account by accountViewModel.state.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground()
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(title = "Profil", onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = navInset + 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    AccountSection(
                        state = account,
                        viewModel = accountViewModel,
                        onOpenAuth = onOpenAuth,
                        onOpenSettings = onOpenSettings,
                    )
                }
                item {
                    FlatCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                "Statistik tontonan",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = KairoColors.TextPrimary,
                            )
                            StatLine("Episode selesai", stats.completedEpisodes.toString())
                            StatLine("Anime ditonton", stats.watchedTitles.toString())
                            StatLine("Watchlist", stats.watchlistCount.toString())
                            StatLine("Subscribe jadwal", stats.subscriptionCount.toString())
                            StatLine("Waktu menonton", formatWatchTime(stats.watchedMs))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = KairoColors.TextSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = KairoColors.TextPrimary)
    }
}

private fun formatWatchTime(ms: Long): String {
    val totalMinutes = (ms.coerceAtLeast(0L) / 60_000L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (hours > 0L) "${hours}j ${minutes}m" else "${minutes}m"
}
