<p align="center">
  <img src="docs/readme/banner.png" alt="UpWatch — Pantau website, API, dan server Anda" width="100%">
</p>

<p align="center">
  <a href="https://github.com/Skyvee-Tech/Upwatch-Monitoring/releases/latest">
    <img src="docs/readme/badges.png" alt="Rilis v1.4.0 · Android 8.0+ · Kotlin 2.4 · Jetpack Compose · Local-first" height="36">
  </a>
</p>

<p align="center">
  <a href="https://github.com/Skyvee-Tech/Upwatch-Monitoring/releases/latest"><b>Unduh APK</b></a> &nbsp;·&nbsp;
  <a href="#fitur">Fitur</a> &nbsp;·&nbsp;
  <a href="#tangkapan-layar">Tangkapan Layar</a> &nbsp;·&nbsp;
  <a href="#arsitektur">Arsitektur</a> &nbsp;·&nbsp;
  <a href="#mulai">Mulai</a> &nbsp;·&nbsp;
  <a href="#dukungan">Dukungan</a>
</p>

---

**UpWatch** adalah aplikasi pemantau uptime pribadi untuk Android. Pantau website, API, port TCP, router, dan perangkat di jaringanmu langsung dari HP — lengkap dengan riwayat, statistik, peringatan, dan alat diagnostik.

> "Kamu baru tahu layananmu mati setelah ada yang komplain."
> UpWatch mengecek daftar target secara berkala, memberi tahu saat ada yang bermasalah, dan menyimpan bukti buat ditelusuri.

- **Local-first** — semua data tersimpan di perangkat lewat Room. Tanpa akun, tanpa backend, tanpa iklan.
- **Jujur soal data** — kalau sebuah fitur belum didukung, UI mengatakannya. Tidak ada angka karangan di build rilis.
- **Nuansa Indonesia** — antarmuka sepenuhnya berbahasa Indonesia, angka dan waktu mengikuti locale `id-ID`.

---

## Fitur

### Pemantauan dari HP
- **HTTP/HTTPS & TCP** - cek kode status, waktu respons, dan koneksi port langsung dari jaringanmu.
- **Aturan cek yang fleksibel** - interval kustom mulai 1 detik (preset 1/5/15/30 menit, kustom detik/menit/jam hingga 24 jam), rentang status yang diharapkan, kata kunci di body, ambang lambat, batas gagal, metode `GET`/`HEAD`, serta cek & peringatan SSL. Interval di bawah 15 menit dicek oleh ticker foreground saat aplikasi terbuka.
- **Ikon monitor kustom** - pilih ikon dari galeri/file manager untuk tiap monitor.
- **Tiga template perangkat** — Website/API, Router/Jaringan, dan PC/Perangkat Rumah, masing-masing dengan halaman detail sendiri.
- **Grup** — kelompokkan monitor ke grup Website, Jaringan, atau PC dengan ringkasan statistik sendiri.

### Ringkasan, grafik, dan riwayat
- **Home** — ringkasan kesehatan, filter Semua / Bermasalah / Normal, kartu monitor dengan uptime dan bar harian, plus pintasan Cek Link Website.
- **Detail monitor** - grafik waktu respons dengan ambang, uptime, rata-rata, min/maks, insiden, info SSL, dan 15 riwayat pengecekan terbaru (riwayat lengkap tetap tersimpan di database dan ekspor).
- **Statistik** — rentang 24 jam / 7 hari / 30 hari: uptime, jumlah insiden, downtime terlama, distribusi status, uptime per monitor, heatmap, 3 paling lambat, dan 3 paling sering down.

### Peringatan
- **Notifikasi lokal** untuk kejadian DOWN, pulih, dan SSL dengan suara kustom, tampil sebagai heads-up popup (Android 13+ meminta izin notifikasi). Toggle **Tembus Jangan Ganggu** tersedia di Saluran Peringatan (butuh izin akses Jangan Ganggu).
- **Riwayat notifikasi** - tandai semua dibaca (konfirmasi singkat lewat toast) atau hapus seluruh riwayat peringatan tanpa menghapus riwayat cek.
- **Telegram Bot** dan **Webhook kustom** — aktifkan, isi konfigurasi, dan uji dari layar Saluran Peringatan.
- **Token aman** — token Telegram dan header webhook disimpan terenkripsi di Android Keystore lewat `SecretStore`, tidak pernah ditulis plaintext.
- **Anti-spam** — alert dikelompokkan dan dikirim oleh `AlertDispatcher` + `NotificationDecider`.

### Alat diagnostik
- **Cek DNS** - query DoH ke Cloudflare (`1.1.1.1`) dan Google (`8.8.8.8`) untuk tipe `A`, `AAAA`, `CNAME`, `MX`, dan `TXT`, lengkap dengan status DNSSEC. Resolver bawaan lain (Quad9, AdGuard, DNS0.EU, Mullvad) bisa diaktifkan, dan resolver manual bisa ditambahkan lewat URL endpoint DoH JSON yang diuji sebelum disimpan (maks. 6 resolver aktif).
- **Cek Status Website** - verdict "Down untuk semua orang?" dengan membandingkan perangkatmu dan 5 lokasi probe global via `host-check.net`. Dibuka dari detail monitor langsung mengecek URL monitor tersebut; dari Home/Notifikasi dimulai kosong.
- **Traceroute** — diagnostik jalur per-hop bila perangkat menyediakan biner `ping`; jika tidak, layar menampilkan pesan jujur tanpa pura-pura.

### Keamanan & trafik
- **Integrasi Keamanan** - konfigurasi Cloudflare (zone + API token) dengan uji koneksi baca-saja nyata, aturan IP/allowlist, toggle mitigasi lokal, dan preferensi lintas layar. Selama belum ada provider yang terhubung, aksi mitigasi (Under Attack, pemblokiran AI, dan pemblokiran negara) dinonaktifkan sampai provider ditambahkan dan diuji.
- **Keamanan Server, Analisis Trafik, Log Serangan** - kerangka layar lengkap dengan state kosong yang jujur. Dataset contoh hanya muncul lewat "Isi data demo" di build debug.

### Tampilan
- **Tiga mode tema** — Sistem, Terang, dan Gelap; plus **Hitam pekat (AMOLED)** untuk layar OLED.
- **Warna dinamis** — ikuti warna wallpaper di Android 12+.
- **8 aksen bawaan** - Merah, Cyan, Biru, Ungu, Hijau, Oranye, Pink, dan Monokrom; pemilih warna HSV/hex kustom dengan hue slider, input hex, dan maksimal 5 swatch tersimpan.
- **Penjaga kontras** - aksen otomatis disesuaikan bila kontrasnya kurang, dengan pengaturan warna status terpisah.
- **Latar belakang & ikon launcher** - 5 latar prosedural (Polos, Aurora, Kisi, Ombak, Titik) yang mengikuti tema, foto kustom dari galeri dengan scrim agar teks tetap terbaca, dan 5 pilihan ikon launcher (Default, Monokrom, Merah, Sian, Malam).
- **Liquid Glass konsisten (Android 12+)** - permukaan kaca (dock, tombol top-bar, pill, banner, modal) memakai blur backdrop Haze mulai API 31 dengan tint, rim, dan kilau tipis; kartu konten tetap solid. Fallback seragam tanpa blur di bawah API 31; kaca otomatis solid saat latar Polos, "Kurangi efek visual", hemat baterai, atau kontras tinggi.
- **Navigasi & animasi** - dock kaca mengambang yang bisa diketuk maupun digeser, transisi layar halus, dan skeleton loading; toggle "Kurangi efek visual" menonaktifkan animasi/shimmer sekaligus efek kaca.
- **Tipografi** - Inter untuk teks, JetBrains Mono untuk angka, URL, dan data teknis.

### Data milikmu
- **Ekspor** — cadangkan semua data ke **JSON** atau **CSV** lewat Storage Access Framework.
- **Tanpa iklan & analitik** - hanya empat izin: `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, dan `ACCESS_NOTIFICATION_POLICY` (opsional, untuk Tembus Jangan Ganggu). Ikon launcher memakai `activity-alias`, tanpa izin tambahan.
- **Pembaruan via GitHub Releases** — aplikasi memeriksa rilis terbaru di repo ini dan membuka tautan unduhan APK.

> [!IMPORTANT]
> **Batasan yang ditampilkan jujur di UI:** ICMP Ping belum didukung (pakai HTTP/TCP) · metrik agen PC (CPU, suhu, RAM, penyimpanan) dan Wake-on-LAN belum tersedia · Email & Discord belum didukung (Telegram & Webhook sudah) · traceroute bergantung pada perangkat · penyedia keamanan selain uji koneksi baca-saja Cloudflare belum terhubung · bahasa hanya Indonesia.

---

## Tangkapan Layar

<p align="center">
  <i>Tema Gelap / AMOLED dengan data demo dari build debug.</i>
</p>

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/readme/screenshots/01-home.png" width="230" alt="Home — Semua Monitor"><br>
      <sub><b>Home</b> · ringkasan kesehatan & filter</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/readme/screenshots/02-grup.png" width="230" alt="Grup"><br>
      <sub><b>Grup</b> · Website, Jaringan, PC & Laptop</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/readme/screenshots/03-statistik.png" width="230" alt="Statistik"><br>
      <sub><b>Statistik</b> · uptime, distribusi status, heatmap</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/readme/screenshots/04-detail-website.png" width="230" alt="Detail Monitor Website"><br>
      <sub><b>Detail Website</b> · grafik respons & ambang</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/readme/screenshots/05-detail-router.png" width="230" alt="Detail Monitor Router TCP"><br>
      <sub><b>Detail Router</b> · latensi TCP & info perangkat</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/readme/screenshots/07-cek-status.png" width="230" alt="Cek Status Website"><br>
      <sub><b>Cek Status Website</b> · verdict global & probe</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/readme/screenshots/08-cek-dns.png" width="230" alt="Cek DNS"><br>
      <sub><b>Cek DNS</b> · DoH Cloudflare & Google</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/readme/screenshots/09-notifikasi.png" width="230" alt="Notifikasi"><br>
      <sub><b>Notifikasi</b> · feed down/pulih & aksi cepat</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/readme/screenshots/10-saluran-peringatan.png" width="230" alt="Saluran Peringatan"><br>
      <sub><b>Saluran Peringatan</b> · push, Telegram, webhook</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/readme/screenshots/06-tambah-monitor.png" width="230" alt="Tambah Monitor"><br>
      <sub><b>Tambah Monitor</b> · HTTP/TCP, interval, uji koneksi</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/readme/screenshots/11-tema-warna.png" width="230" alt="Tema dan Warna"><br>
      <sub><b>Tema & Warna</b> · aksen, AMOLED, penjaga kontras</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/readme/screenshots/12-detail-pc.png" width="230" alt="Detail Monitor PC"><br>
      <sub><b>Detail PC</b> · aktivitas & info perangkat</sub>
    </td>
  </tr>
</table>

---

## Arsitektur

UpWatch memakai **MVVM + Repository** dengan aliran data satu arah (`StateFlow`). Semua logika bisnis di `domain/logic` adalah **Kotlin murni** tanpa dependensi Android supaya mudah diuji.

```mermaid
%%{init: {"theme":"base","themeVariables":{"primaryColor":"#171717","primaryTextColor":"#F5F5F5","primaryBorderColor":"#3A3A40","lineColor":"#8E8E93","secondaryColor":"#222224","tertiaryColor":"#0B0B0C","clusterBkg":"#0F0F11","clusterBorder":"#2A2A2C","titleColor":"#9A9AA0","fontFamily":"Inter, sans-serif"}}}%%
flowchart TB
  subgraph UI["UI · Jetpack Compose v2"]
    S["Layar & komponen"] --> VM["ViewModel · StateFlow"]
  end
  subgraph CORE["Domain & data"]
    D["Domain logic murni<br/>StatusEvaluator · CheckRunner · parser"]
    R["Repository"]
    DB[("Room")]
    ST["DataStore & SecretStore"]
  end
  subgraph BG["Latar belakang"]
    WM["WorkManager · CheckWorker"] --> AD["AlertDispatcher"]
  end
  NET["OkHttp<br/>HTTPS · TCP · DoH · host-check.net"]
  CH["Notifikasi lokal · Telegram · Webhook"]
  VM --> D
  VM --> R
  WM --> D
  WM --> R
  D --> NET
  D --> AD
  R --> DB
  R --> ST
  AD --> CH

  classDef accent fill:#1F1113,stroke:#E5333A,stroke-width:1.5px,color:#F5F5F5;
  class D,AD accent;
```

**Struktur folder utama:**

```text
app/src/main/java/com/upwatch/app/
├── ui/theme/           Token warna & tipografi, ThemeBuilder (Dark/AMOLED/Light)
├── ui/v2/              NavHost, ViewModel, kit komponen, 18 file layar Stitch
├── domain/model/       Monitor, Group, CheckResult, Incident, AlertEvent, dll.
├── domain/logic/       Logika murni: evaluator status, kalkulator uptime, parser, ekspor
├── data/local/         Room: entity, DAO, mapper
├── data/remote/        HttpChecker, TcpChecker, DohClient, TracerouteRunner, GlobalProbeProvider
├── data/repository/    MonitorRepository, AlertDispatcher, DemoDataController
├── data/prefs/         SettingsStore (DataStore), SecretStore (Android Keystore)
├── data/export/        ExportWriter JSON/CSV
├── worker/             CheckWorker & WorkScheduler
├── notifications/      MonitorNotifier
└── core/               DI Hilt, ConnectivityObserver, formatter

docs/
├── PRD.md              Spesifikasi produk & desain
├── PROGRESS.md         Catatan pengerjaan, verifikasi, dan risiko
├── design/             Referensi tampilan per tema
└── readme/             Banner & tangkapan layar README
```

---

## Tech Stack

| Lapisan | Teknologi |
|---|---|
| Bahasa | Kotlin 2.4 |
| UI | Jetpack Compose + Material 3 (Compose BOM 2026.12) |
| Arsitektur | MVVM + Repository, `StateFlow` |
| DI | Hilt 2.61 (KSP) |
| Database | Room 2.8.5 |
| Preferensi | DataStore Preferences 1.3 |
| Rahasia | Android Keystore (AES-GCM) |
| HTTP | OkHttp 5.5 |
| Latar belakang | WorkManager 2.12 |
| Grafik | Vico 3.4 + Compose `Canvas` |
| Navigasi | Navigation Compose 2.10 |
| Build | Gradle Kotlin DSL, AGP 9.5.3, version catalog |
| Test | JUnit4, coroutines-test, MockWebServer |
| Platform | Android 8.0+ (minSdk 26) · compile/target SDK 37 |

---

## Mulai

**Prasyarat:** JDK 17, Android SDK 37, dan Android Studio yang mendukung AGP 9.5.3 (atau cukup Gradle wrapper untuk build lewat terminal).

```bash
git clone https://github.com/Skyvee-Tech/Upwatch-Monitoring.git
cd Upwatch-Monitoring

# Build APK debug → app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleDebug

# Unit test (38 kelas, 282 test)
./gradlew testDebugUnitTest

# Lint (0 error)
./gradlew lintDebug

# Build APK rilis dengan R8 + resource shrinking
./gradlew assembleRelease
```

Di Windows pakai `gradlew.bat`. Ingin langsung mencoba? Unduh APK dari halaman [Releases](https://github.com/Skyvee-Tech/Upwatch-Monitoring/releases/latest).

**Catatan build:**
- Build **debug** punya tombol **Isi data demo** di Pengaturan untuk eksplorasi. Build **release** tidak menyertakan data demo.
- `UPDATE_REPO` di `app/build.gradle.kts` menentukan repo GitHub untuk pemeriksaan pembaruan (`releases/latest`).
- APK rilis saat ini ditandatangani dengan debug keystore agar bisa di-install untuk pengujian lokal (lihat komentar `shortcut` di `app/build.gradle.kts`). Ganti dengan keystore produksi sebelum distribusi luas.

---

## Dukungan

- **Bug & ide fitur:** buka [Issues](https://github.com/Skyvee-Tech/Upwatch-Monitoring/issues).
- **Saran & dukungan langsung:** tombol **Saran & Dukungan** di Pengaturan membuka chat WhatsApp ke [0856-4138-8709](https://wa.me/6285641388709).
- **Kontribusi:** fork, buat branch, dan pastikan `./gradlew testDebugUnitTest lintDebug` tetap hijau sebelum mengirim pull request.

---

<p align="center">
  <sub>UpWatch · Build by Skyvee Tech · Dibuat dengan Kotlin & Jetpack Compose</sub>
</p>
