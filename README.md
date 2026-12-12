<div align="center">
  <img src="app/src/main/res/drawable-nodpi/ic_lulumuse.png" width="190" alt="Lulumuse" />

  <h1>Lulumuse</h1>

  <p>
    <strong>Container multi-akun Android untuk muse.ai dengan isolasi sesi penuh, tampilan bersih profesional, dan tata letak tablet otomatis.</strong>
  </p>

  <p>
    <em>Lightweight Android multi-profile container for muse.ai: isolated WebView sessions, clean account list, automatic tablet sidebar layout, live weekly/additional token popup, custom gallery avatars, and in-app unread message badges.</em>
  </p>

  <p>
    <a href="https://github.com/tigatri/Multimuseku/releases/latest">
      <img src="https://img.shields.io/badge/DOWNLOAD_APK_(.APK)-V1.9.0_%E2%80%A2_~16_MB-0B4FD6?style=for-the-badge&labelColor=4A4D55" alt="Download APK v1.9.0" />
    </a>
    &nbsp;
    <a href="https://github.com/tigatri/Multimuseku/releases/latest">
      <img src="https://img.shields.io/badge/HALAMAN_RELEASES-CHANGELOG-1F2328?style=for-the-badge&logo=github&labelColor=555860" alt="Halaman Releases" />
    </a>
  </p>

  <p>
    <img src="https://img.shields.io/badge/OS-Android_8.0%2B_(API_26%2B)-0B4FD6?style=flat-square&labelColor=4A4D55" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Built_with-Kotlin_%2B_Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white&labelColor=4A4D55" alt="Built with Kotlin + Compose" />
    <img src="https://img.shields.io/badge/Install-Direct_APK-189E68?style=flat-square&labelColor=4A4D55" alt="Direct APK" />
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-F2994A?style=flat-square&labelColor=4A4D55" alt="MIT License" /></a>
  </p>

  <p>
    <a href="#download">Download</a> &bull;
    <a href="#fitur-utama">Fitur Utama</a> &bull;
    <a href="#cara-pakai">Cara Pakai</a> &bull;
    <a href="#build-dari-source">Build dari Source</a> &bull;
    <a href="#english-guide">English Guide</a>
  </p>
</div>

---

## Download

Unduh file installer langsung tanpa perlu build ulang:

- **Direct APK**: [Rilis terbaru](https://github.com/tigatri/Multimuseku/releases/latest) (~16 MB)
- **Semua Rilis & Catatan Perubahan**: [GitHub Releases](https://github.com/tigatri/Multimuseku/releases)

### Langkah Pemasangan
1. Unduh file **`Lulumuse-v1.9.0.apk`** di perangkat Android (minimal Android 8.0 / API 26).
2. Buka file APK lalu izinkan pemasangan dari sumber tidak dikenal jika diminta sistem.
3. Jalankan **Lulumuse**, buat kartu akun baru, dan login ke `https://muse.ai` pada masing-masing profil.

---

## Fitur Utama

- **Daftar Akun Bersih**: Profil akun tampil sebagai daftar datar profesional dengan pencarian, status, dan sisa token; tekan lama untuk pilihan dan mode tandai hapus banyak akun.
- **Tata Letak Tablet Otomatis**: Layar lebar memakai menu samping gaya desktop; ponsel memakai navigasi bawah.
- **Popup Sisa Token Weekly & Additional**: Ketuk badan kartu untuk memeriksa sisa kuota Weekly, tanggal reset, dan Additional Tokens beserta tombol kelola cepat. Ketuk ikon panah masuk (`↗`) untuk langsung masuk ke sesi akun.
- **Info Token**: Ketuk ikon info pada baris akun untuk memeriksa sisa kuota Weekly, tanggal reset, dan Additional Tokens.
- **Avatar Galeri & Tema Kartu**: Pilih foto langsung dari galeri HP (tersimpan lokal secara permanen), pakai 7 ikon bawaan, atau ganti 6 tema gradien kartu.
- **Toolbar Navigasi di Atas WebView**: Tombol **Home**, dropdown **Ganti Akun** cepat (beserta avatar dan sisa kuota), **Sync Kuota**, **Reload**, serta pintasan **Chats**, **Search**, dan **Settings** tanpa menutupi layar chat.
- **Badge Pesan Masuk Dalam Aplikasi**: Tab akun yang aktif di RAM tetap memantau balasan baru di latar belakang dan menyalakan ikon pesan merah di kartu akun, grid mini, bottom bar, serta dropdown toolbar. Begitu akun dibuka, badge otomatis hilang.
- **Auto-Update dari GitHub Releases**: Otomatis memeriksa rilis terbaru dari repo GitHub saat aplikasi dibuka, menampilkan banner & popup catatan rilis, mengunduh APK dengan progress bar, dan membuka installer Android langsung dari dalam aplikasi.
- **Grup Chat Multi-Akun**: Buat grup berisi beberapa akun, kirim satu pesan ke semua anggota (atau sebut @nama akun), balasan tiap akun tampil di satu linimasa. Anggota bisa ditambah/dihapus lewat menu Edit anggota tanpa menghapus riwayat.
- **Unduhan & Mode Gelap**: File dari WebView (termasuk blob) tersimpan ke folder Unduhan; mode tampilan Sistem/Terang/Gelap.
- **Monitor & Manajemen Sesi**: Pantau waktu respon `muse.ai`, pemakaian RAM perangkat, heap aplikasi, grafik aktivitas 7 hari, status kuota semua akun dengan tombol `Sync` / `Buka`, serta tombol **Bebaskan** untuk melegakan memori WebView tanpa menghapus login.

---

## Cara Pakai

| Aksi | Cara Melakukan |
| :--- | :--- |
| **Ganti kartu di depan** | Geser kartu ke **atas** atau **bawah**, atau ketuk salah satu kotak di **Grid Mini 3 Kolom** |
| **Cek sisa token Weekly & Additional** | Ketuk **badan kartu** depan untuk membuka popup kuota & menu akun |
| **Masuk ke akun `muse.ai`** | Ketuk tombol lingkaran panah **`↗`** di kartu utama atau di grid mini |
| **Ganti foto avatar / warna kartu** | Ketuk langsung **avatar** pada kartu, atau pilih **Avatar** dari popup kartu |
| **Pindah akun saat sedang chat** | Ketuk **dropdown nama akun** di toolbar atas WebView, atau ketuk **Home** |
| **Hemat RAM tanpa logout** | Buka tab **Sesi**, lalu tekan **Tutup** per akun atau **Bebaskan** |

---

## Build dari Source

### Prasyarat
- JDK 17 atau JDK 21
- Android SDK (`compileSdk 34`, `minSdk 26`, `build-tools 34.0.0`)

### Perintah Build
```bash
# Debug APK
./gradlew assembleDebug

# Release APK (siapkan keystore.properties terlebih dahulu)
./gradlew assembleRelease
```

---

## English Guide

**Lulumuse** is a native Android container (`Kotlin` + `Jetpack Compose` + `androidx.webkit` `ProfileStore`) for running multiple isolated `https://muse.ai` accounts on a single device.

- **Direct Download**: Grab the latest APK from [Releases](https://github.com/tigatri/Multimuseku/releases/latest) (`Android 8.0+ / API 26+`).
- **Isolated Profiles**: Every account keeps separate cookies, localStorage, and WebView data.
- **Card-Stack Switcher**: Swipe up or down to cycle accounts with tactile sound, tap a card to inspect Weekly/Additional token quotas, and tap `↗` to enter the workspace.
- **Direct Connection**: No proxy or third-party server is used; all chats and quotas connect directly to `https://muse.ai` over HTTPS (`usesCleartextTraffic="false"`).

---

## Lisensi

Proyek ini menggunakan lisensi **MIT**. Lihat file [LICENSE](LICENSE) untuk detail lengkap.
