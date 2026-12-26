# KairoPlay — AnimeX Edition (Android)

KairoPlay adalah aplikasi Android berbasis Kotlin, Jetpack Compose, Room, DataStore, OkHttp, dan Media3 ExoPlayer. Katalog anime, akun, favorit, riwayat akun, komentar, chat global, serta server pemutaran terhubung ke **AnimeX API**.

## Fitur utama

- Beranda, pencarian, jelajah, kategori, anime populer, pembaruan terbaru, dan jadwal AnimeX.
- Halaman detail memakai ID sumber AnimeX asli; ID lokal hanya dipakai untuk kompatibilitas penyimpanan perangkat.
- Daftar episode dan server video diperoleh dari AnimeX.
- Pemutar Media3 untuk stream HLS dan video progresif, kontrol kualitas, kecepatan, fullscreen, picture-in-picture, dan putar otomatis.
- Akun AnimeX: masuk dengan username/email, daftar, pemulihan kata sandi, profil, ubah username, dan keluar.
- Komentar anime dan balasan yang didukung endpoint AnimeX.
- Chat Global AnimeX: memuat, mengirim, menghapus, dan melaporkan pesan.
- Favorit akun AnimeX disinkronkan ke watchlist lokal.
- Riwayat akun AnimeX diimpor ke riwayat lokal; progres pemutaran per episode tetap tersimpan di perangkat.
- Riwayat dan watchlist lokal memakai Room sehingga tetap tersedia setelah aplikasi ditutup.
- Pengaturan pemutar, sumber stream alternatif milik pengguna, dan daftar pengguna yang diblokir secara lokal.

## Integrasi akun dan sosial

Seluruh autentikasi aplikasi menggunakan endpoint akun AnimeX. Token akses dan refresh disimpan di penyimpanan privat aplikasi.

Komentar anime dan Chat Global menggunakan endpoint sosial AnimeX. Favorit dan riwayat akun disinkronkan dengan AnimeX. Fitur komunitas KairoPlay yang tidak memiliki padanan API AnimeX tidak diperlakukan sebagai data akun AnimeX; profil berisi informasi akun AnimeX dan statistik tontonan lokal.

## Sumber katalog dan pemutaran

- **AnimeX API** — katalog, detail, episode, server video, akun, favorit, riwayat, komentar, dan Chat Global.
- **AnimeXStreamSource** — mengambil server untuk anime dan episode berdasarkan ID AnimeX yang tersimpan.
- **TemplateStreamSource** — alternatif URL yang dikonfigurasi pengguna sendiri.
- **URL manual** — alternatif untuk memasukkan URL stream yang memang boleh digunakan.

KairoPlay tidak menyediakan file video sendiri. Gunakan hanya sumber video yang kamu berhak akses dan putar.

## Build APK

Workflow GitHub Actions tersedia di `.github/workflows/build-apk.yml`. Workflow dikonfigurasi untuk membangun APK release saat ada push ke `main` atau ketika dijalankan manual melalui tab Actions.

Hasil build diunggah sebagai artifact `KairoPlay-apk` dan diterbitkan pada GitHub Releases dengan nama `KairoPlay.apk`. APK release ditandatangani menggunakan keystore tetap di repo untuk memudahkan pemasangan pembaruan pada perangkat yang sama. Untuk distribusi publik, gunakan keystore rilis milik sendiri.

> Catatan: commit yang dibuat oleh integrasi GitHub tertentu dapat tidak memicu workflow push secara otomatis. Periksa tab Actions untuk memastikan ada run dan hasil build sebelum menganggap APK terbaru sudah tersedia.

## Struktur proyek

```
KairoPlay/
├── .github/workflows/build-apk.yml
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── res/
│       └── java/com/kairoplay/app/
│           ├── data/
│           │   ├── remote/AnimeXApi.kt
│           │   ├── local/              (Room dan DataStore)
│           │   ├── model/
│           │   ├── repository/
│           │   ├── social/             (adapter akun dan sosial AnimeX)
│           │   └── stream/             (AnimeXStreamSource dan template)
│           ├── ui/
│           └── di/AppContainer.kt
└── gradle/
```

## Teknologi

- Kotlin dan Jetpack Compose
- AndroidX Navigation dan Lifecycle
- Media3 ExoPlayer
- OkHttp dan kotlinx.serialization
- Room dan DataStore
- WorkManager untuk tugas latar belakang
