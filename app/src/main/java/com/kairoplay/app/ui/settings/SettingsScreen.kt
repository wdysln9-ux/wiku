package com.kairoplay.app.ui.settings

import android.widget.Toast
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import java.io.FileOutputStream
import coil.Coil
import com.kairoplay.app.BuildConfig
import com.kairoplay.app.ui.theme.kairoClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kairoplay.app.ui.AppViewModelProvider
import com.kairoplay.app.ui.components.AuroraBackground
import com.kairoplay.app.ui.components.FlatButton
import com.kairoplay.app.ui.components.FlatCard
import com.kairoplay.app.ui.components.FlatChip
import com.kairoplay.app.ui.components.FlatTextField
import com.kairoplay.app.ui.components.GlassButton
import com.kairoplay.app.ui.components.GlassTextField
import com.kairoplay.app.ui.components.GlassTopBar
import com.kairoplay.app.ui.profile.AccountViewModel
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.KairoIcons
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues

private val QualityChoices = listOf(0 to "Otomatis", 480 to "480p", 720 to "720p", 1080 to "1080p")
/** Pengaturan: mode aplikasi, pengaturan aplikasi, akun, tentang aplikasi, serta konfigurasi lanjutan. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory),
    accountViewModel: AccountViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val context = LocalContext.current
    val template by viewModel.streamTemplate.collectAsStateWithLifecycle()
    val customFontPath by viewModel.customFontPath.collectAsStateWithLifecycle()
    val autoNext by viewModel.autoPlayNext.collectAsStateWithLifecycle()
    val animations by viewModel.animationsEnabled.collectAsStateWithLifecycle()
    val maxHeight by viewModel.maxVideoHeight.collectAsStateWithLifecycle()
    val showGlobalChat by viewModel.showGlobalChat.collectAsStateWithLifecycle()
    val showCarouselIndicators by viewModel.showCarouselIndicators.collectAsStateWithLifecycle()
    val showCarouselImageColor by viewModel.showCarouselImageColor.collectAsStateWithLifecycle()
    val carouselTitleShade by viewModel.carouselTitleShade.collectAsStateWithLifecycle()
    val carouselTitleShadeHeight by viewModel.carouselTitleShadeHeight.collectAsStateWithLifecycle()
    val posterGradientStart by viewModel.posterGradientStart.collectAsStateWithLifecycle()
    val blockedUsers by viewModel.blockedUsers.collectAsStateWithLifecycle()
    val account by accountViewModel.state.collectAsStateWithLifecycle()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var showLegal by remember { mutableStateOf(false) }
    var showLogout by remember { mutableStateOf(false) }
    var cacheBytes by remember { mutableStateOf(-1L) }

    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val displayName = context.contentResolver.query(
                    uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
                )?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }.orEmpty()
                val extension = displayName.substringAfterLast('.', "").lowercase()
                require(extension == "ttf" || extension == "otf") { "Pilih file font .ttf atau .otf." }
                val fontsDir = File(context.filesDir, "fonts").apply { mkdirs() }
                val destination = File(fontsDir, "custom-font.$extension")
                context.contentResolver.openInputStream(uri).use { input ->
                    requireNotNull(input) { "File font tidak bisa dibaca." }
                    FileOutputStream(destination).use { output -> input.copyTo(output) }
                }
                Typeface.createFromFile(destination)
                viewModel.setCustomFontPath(destination.absolutePath)
                Toast.makeText(context, "Font berhasil diimpor.", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, it.message ?: "File font tidak valid.", Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        val loader = Coil.imageLoader(context)
        cacheBytes = loader.diskCache?.size ?: 0L
    }

    if (showLegal) LegalDialog(onDismiss = { showLegal = false })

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
                TextButton(onClick = { showLogout = false; accountViewModel.signOut() }) {
                    Text("Keluar", color = KairoColors.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogout = false }) { Text("Batal", color = KairoColors.TextSecondary) }
            },
        )
    }


    Box(modifier = Modifier.fillMaxSize()) {
        AuroraBackground()
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(title = "Pengaturan", onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = navInset + 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SettingsCard(title = "Mode Aplikasi") {
                    ToggleRow(
                        title = "Animasi gerak",
                        description = "Efek membal saat menekan tombol dan transisi antar layar. " +
                            "Matikan jika HP terasa berat atau kamu tidak suka gerakan.",
                        checked = animations,
                        onCheckedChange = viewModel::setAnimationsEnabled,
                    )
                }

                SettingsCard(title = "Tampilan Beranda") {
                    ToggleRow(
                        title = "Background ImageColor carousel",
                        description = "Tampilkan atau sembunyikan warna latar dari anime yang sedang tampil di carousel.",
                        checked = showCarouselImageColor,
                        onCheckedChange = viewModel::setShowCarouselImageColor,
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Kegelapan gradasi judul carousel: ${(carouselTitleShade * 100).toInt()}%",
                        style = MaterialTheme.typography.titleSmall,
                        color = KairoColors.TextPrimary,
                    )
                    Slider(value = carouselTitleShade, onValueChange = viewModel::setCarouselTitleShade, valueRange = 0f..0.8f, steps = 7)
                    Text(
                        text = "Tinggi gradasi judul carousel: ${(carouselTitleShadeHeight * 100).toInt()}%",
                        style = MaterialTheme.typography.titleSmall,
                        color = KairoColors.TextPrimary,
                    )
                    Slider(value = carouselTitleShadeHeight, onValueChange = viewModel::setCarouselTitleShadeHeight, valueRange = 0.15f..0.5f, steps = 6)
                    Spacer(Modifier.height(14.dp))
                    ToggleRow(
                        title = "Tampilkan Global Chat",
                        description = "Sembunyikan strip Global Chat di halaman Beranda.",
                        checked = showGlobalChat,
                        onCheckedChange = viewModel::setShowGlobalChat,
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Mulai gradient poster: ${(posterGradientStart * 100).toInt()}%",
                        style = MaterialTheme.typography.titleSmall,
                        color = KairoColors.TextPrimary,
                    )
                    Slider(
                        value = posterGradientStart,
                        onValueChange = viewModel::setPosterGradientStart,
                        valueRange = 0.50f..0.95f,
                        steps = 8,
                    )
                    Text(
                        text = "Mengatur dari persentase tinggi poster saat efek mulai menyatu dengan background.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextSecondary,
                    )
                    Spacer(Modifier.height(14.dp))
                    ToggleRow(
                        title = "Tampilkan titik carousel",
                        description = "Sembunyikan indikator titik di bawah carousel.",
                        checked = showCarouselIndicators,
                        onCheckedChange = viewModel::setShowCarouselIndicators,
                    )
                }

                SettingsCard(title = "Tampilan Teks") {
                    Text(
                        text = "Font original digunakan secara default. Kamu bisa mengimpor font sendiri dalam format TTF atau OTF.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextSecondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = customFontPath?.substringAfterLast('/') ?: "Font original (default)",
                        style = MaterialTheme.typography.titleSmall,
                        color = KairoColors.TextPrimary,
                    )
                    TextButton(onClick = { fontPicker.launch(arrayOf("*/*")) }) {
                        Text("Import font (.ttf / .otf)", color = KairoColors.IceCyan)
                    }
                    if (customFontPath != null) {
                        TextButton(onClick = {
                            File(customFontPath!!).delete()
                            viewModel.setCustomFontPath(null)
                            Toast.makeText(context, "Font dikembalikan ke bawaan.", Toast.LENGTH_SHORT).show()
                        }) {
                            Text("Gunakan font original", color = KairoColors.TextSecondary)
                        }
                    }
                }

                SettingsCard(title = "Pengaturan Player") {
                    ToggleRow(
                        title = "Putar episode berikutnya otomatis",
                        description = "Setelah episode selesai, lanjut ke episode berikutnya.",
                        checked = autoNext,
                        onCheckedChange = viewModel::setAutoPlayNext,
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Kualitas video maksimum",
                        style = MaterialTheme.typography.titleSmall,
                        color = KairoColors.TextPrimary,
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        items(QualityChoices) { (height, label) ->
                            FlatChip(
                                label = label,
                                selected = maxHeight == height,
                                onClick = { viewModel.setMaxVideoHeight(height) },
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Hanya berlaku bila sumber video menyediakan beberapa kualitas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextTertiary,
                    )
                }

                SettingsCard(title = "Pengaturan Aplikasi") {
                    Text(
                        text = "Konten & Privasi",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = KairoColors.TextPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Pengguna yang kamu blokir tidak bisa mengirim komentar atau chat yang kamu lihat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    if (blockedUsers.isEmpty()) {
                        Text(
                            text = "Belum ada pengguna yang diblokir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = KairoColors.TextTertiary,
                        )
                    } else {
                        blockedUsers.forEach { user ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = user.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = KairoColors.TextPrimary,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { viewModel.unblock(user.id) }) {
                                    Text("Buka blokir", color = KairoColors.IceCyanSoft)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    ActionRow(
                        icon = KairoIcons.ClearAll,
                        title = "Bersihkan Cache",
                        subtitle = if (cacheBytes < 0) "Menghitung ukuran cache…" else "Cache gambar saat ini: ${formatCacheSize(cacheBytes)}",
                        onClick = {
                            val loader = Coil.imageLoader(context)
                            loader.memoryCache?.clear()
                            loader.diskCache?.clear()
                            cacheBytes = 0L
                            Toast.makeText(context, "Cache gambar dibersihkan.", Toast.LENGTH_SHORT).show()
                        },
                    )
                }

                SettingsCard(title = "Akun") {
                    if (account.loggedIn) {
                        ActionRow(
                            icon = KairoIcons.Logout,
                            title = "Keluar",
                            subtitle = "Keluar dari akun AnimeX yang sedang masuk.",
                            danger = true,
                            onClick = { showLogout = true },
                        )
                    } else {
                        Text(
                            "Belum masuk. Buka Profil untuk masuk atau membuat akun AnimeX.",
                            style = MaterialTheme.typography.bodySmall,
                            color = KairoColors.TextSecondary,
                        )
                    }
                }


                SettingsCard(title = "Tentang Aplikasi") {
                    Text(
                        text = "Data anime (judul, poster, skor, episode, dan informasi akun) berasal dari layanan AnimeX. " +
                            "Pemutar menggunakan sumber stream AnimeX. Template URL dan URL manual tersedia sebagai alternatif, " +
                            "sedangkan tombol Trailer dan \"Tonton di platform resmi\" " +
                            "membuka trailer dan layanan streaming berlisensi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KairoColors.TextSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    ActionRow(icon = KairoIcons.Lock, title = "Kebijakan Privasi", onClick = { showLegal = true })
                    Spacer(Modifier.height(4.dp))
                    ActionRow(icon = KairoIcons.Checklist, title = "Syarat & Ketentuan", onClick = { showLegal = true })
                    Spacer(Modifier.height(4.dp))
                    ActionRow(
                        icon = KairoIcons.Settings,
                        title = "Versi Aplikasi",
                        subtitle = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    )
                }

                Text(
                    text = "Konfigurasi Lanjutan",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = KairoColors.TextSecondary,
                )

                SourceCard(template = template, onSave = viewModel::saveTemplate)

            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    FlatCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = KairoColors.TextPrimary,
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = KairoColors.TextPrimary)
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = KairoColors.TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = KairoColors.Blue,
                checkedThumbColor = Color.White,
            ),
        )
    }
}

/** Baris aksi/navigasi dengan ikon dalam kotak bulat, judul, subjudul opsional, dan chevron bila bisa ditekan. */
@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    danger: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val tint = if (danger) KairoColors.Danger else KairoColors.IceCyan
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .let { if (onClick != null) it.kairoClickable(onClick = onClick) else it }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (danger) KairoColors.Danger else KairoColors.TextPrimary,
            )
            subtitle?.let {
                Text(text = it, style = MaterialTheme.typography.bodySmall, color = KairoColors.TextTertiary)
            }
        }
        if (onClick != null) {
            Icon(
                imageVector = KairoIcons.ChevronRight,
                contentDescription = null,
                tint = KairoColors.TextSecondary,
            )
        }
    }
}

private fun formatCacheSize(bytes: Long): String {
    val mb = bytes / 1024.0 / 1024.0
    return if (mb < 0.1) "< 0.1 MB" else "%.1f MB".format(mb)
}

@Composable
private fun SourceCard(template: String?, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }

    // Isi kolom dari penyimpanan sekali saja, saat nilai tersimpan pertama kali terbaca.
    LaunchedEffect(template) {
        if (template != null && text.isEmpty()) text = template
    }

    SettingsCard(title = "Sumber video") {
        Text(
            text = "Isi template URL milik server atau layanan berlisensi Anda. Placeholder yang tersedia: " +
                "{title}, {slug}, {episode}, {episode2} (2 digit).\n" +
                "Contoh: https://server-saya.example/{slug}/ep{episode2}/index.m3u8",
            style = MaterialTheme.typography.bodySmall,
            color = KairoColors.TextSecondary,
        )
        Spacer(Modifier.height(12.dp))
        GlassTextField(
            value = text,
            onValueChange = {
                text = it
                saved = false
            },
            placeholder = "https://…/{slug}/ep{episode2}/index.m3u8",
        )
        Spacer(Modifier.height(12.dp))
        GlassButton(
            text = if (saved) "Tersimpan ✓" else "Simpan template",
            onClick = {
                onSave(text)
                saved = true
            },
            height = 46.dp,
        )
    }
}

