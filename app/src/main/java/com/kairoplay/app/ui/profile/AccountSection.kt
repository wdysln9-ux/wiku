package com.kairoplay.app.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.kairoplay.app.ui.components.FlatButton
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.FlatTextField
import com.kairoplay.app.ui.components.UserAvatar
import com.kairoplay.app.ui.components.UserNameLine
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import com.kairoplay.app.util.formatThousands

/** Kartu akun AnimeX: status masuk, avatar, username, statistik akun, ubah nama, dan keluar. */
@Composable
fun AccountSection(
    state: AccountUiState,
    viewModel: AccountViewModel,
    onOpenAuth: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    var showRename by remember { mutableStateOf(false) }
    var showLogout by remember { mutableStateOf(false) }

    LaunchedEffect(state.renamed) {
        if (state.renamed) {
            showRename = false
            viewModel.consumeRenamed()
        }
    }

    FlatCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!state.loggedIn) {
                Text(
                    text = "Akun AnimeX",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = KairoColors.TextPrimary,
                )
                Text(
                    text = if (state.configured) {
                        "Masuk untuk menggunakan komentar, chat global, dan sinkronisasi akun AnimeX."
                    } else {
                        "Layanan akun AnimeX sedang tidak tersedia."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = KairoColors.TextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.configured) {
                        FlatButton(text = "Masuk / Daftar", onClick = onOpenAuth)
                    } else {
                        FlatButton(text = "Buka Pengaturan", onClick = onOpenSettings, primary = false)
                    }
                }
            } else {
                val me = state.me
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = me?.username.orEmpty(), avatarUrl = me?.avatarUrl, size = 64.dp, premium = me?.premiumActive == true)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        UserNameLine(profile = me)
                        Spacer(Modifier.height(6.dp))
                        if (state.email.isNotBlank()) {
                            Text(
                                text = state.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = KairoColors.TextTertiary,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    NumberColumn(formatThousands(me?.xp ?: 0L), "XP")
                    NumberColumn(formatThousands(me?.watchMinutes ?: 0L), "menit ditonton")
                    NumberColumn(formatThousands(me?.checkinStreak ?: 0), "streak")
                }

                FlatButton(
                    text = "Ubah Nama",
                    onClick = { showRename = true },
                    primary = false,
                    icon = KairoIcons.Edit,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlatButton(
                    text = "Keluar",
                    onClick = { showLogout = true },
                    danger = true,
                    icon = KairoIcons.Logout,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showRename) {
        var name by remember { mutableStateOf(state.me?.username.orEmpty()) }
        AlertDialog(
            onDismissRequest = { if (!state.renaming) showRename = false },
            containerColor = KairoColors.Surface,
            title = { Text("Ubah Nama", color = KairoColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlatTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "Nama pengguna (2–24 karakter)",
                        maxLength = 24,
                        imeAction = ImeAction.Done,
                        onImeAction = { viewModel.rename(name) },
                    )
                    state.renameError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = KairoColors.Danger)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.rename(name) }, enabled = !state.renaming) {
                    Text(if (state.renaming) "Menyimpan…" else "Simpan", color = KairoColors.IceCyanSoft)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }, enabled = !state.renaming) {
                    Text("Batal", color = KairoColors.TextSecondary)
                }
            },
        )
    }


    if (showLogout) {
        AlertDialog(
            onDismissRequest = { showLogout = false },
            containerColor = KairoColors.Surface,
            title = { Text("Keluar dari akun?", color = KairoColors.TextPrimary) },
            text = {
                Text(
                    "Riwayat tontonan di perangkat ini tetap tersimpan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KairoColors.TextSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogout = false
                        viewModel.signOut()
                    },
                ) { Text("Keluar", color = KairoColors.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { showLogout = false }) { Text("Batal", color = KairoColors.TextSecondary) }
            },
        )
    }
}

@Composable
private fun NumberColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = KairoColors.TextPrimary,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = KairoColors.TextSecondary,
        )
    }
}
