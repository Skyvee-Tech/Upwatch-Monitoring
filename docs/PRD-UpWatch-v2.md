# PRD — UpWatch v2 (Redesign)

> Versi 2.0. **Menggantikan PRD v1.** Simpan file ini sebagai `docs/PRD.md` (timpa yang lama).
> Referensi visual: screenshot desain hasil Google Stitch di folder `docs/design/` (satu file per layar, dark dan light).
> Dokumen ini adalah sumber kebenaran utama untuk AI coding agent (OpenCode).

---

## 0. Aturan Kerja untuk Agent (WAJIB DIBACA)

1. Baca seluruh dokumen ini sebelum menulis kode.
2. Kerjakan per **fase** (§19). Satu fase per prompt. Jangan lompat fase, jangan menggabungkan fase.
3. Setelah tiap fase: jalankan verifikasi (§16), update `docs/PROGRESS.md` (selesai, asumsi, TODO, skill yang dipakai), lalu siapkan pesan commit yang jelas.
4. Kalau ada hal ambigu: ambil asumsi paling masuk akal, catat di `docs/PROGRESS.md`, lanjut kerja. Berhenti bertanya hanya kalau benar-benar buntu.
5. **Jangan membangun apa pun yang berstatus Tier 3 (§2 dan §18)**, meskipun ada di screenshot desain. Layar itu adalah referensi untuk masa depan, bukan tugas v1.
6. Versi library: gunakan versi **stabil terbaru** (hindari alpha/beta/rc kecuali tidak ada pilihan lain), kelola lewat `gradle/libs.versions.toml`. **Jangan menebak API library atau API pihak ketiga**: baca dokumentasi resminya. Kalau build gagal, cari akar masalah, jangan tambal asal.
7. Pemilik project **pemula di Kotlin/Android**:
   - Nama class/fungsi/variabel pakai bahasa Inggris.
   - **Komentar kode bahasa Indonesia santai**, jelasin *kenapa*, bukan cuma *apa*. Tiap class diawali KDoc 1-3 baris. Baris tricky (coroutine, Flow, Room, WorkManager, state Compose) diberi komentar per blok.
   - Tiap fase ditutup dengan bagian **"Yang perlu lo pahami"** (maks 10 baris, pakai analogi).
8. **Skill di OpenCode**: sebelum fase UI/chart (5, 6, 7, 8, 10, 13), tampilkan daftar skill yang tersedia, load semua yang relevan (frontend/UI design, Jetpack Compose, data visualization, animasi, aksesibilitas), terapkan, dan catat di `PROGRESS.md`. Kalau skill bertentangan dengan PRD: fungsi dan semantik status (§8) menang; detail visual boleh dioptimalkan, **selama tetap sesuai screenshot di `docs/design/`**.
9. **Desain adalah acuan visual.** Sebelum mengerjakan sebuah layar, buka screenshot-nya di `docs/design/`. Ikuti tata letak, hierarki, dan gaya. Kalau screenshot memperlihatkan fitur Tier 2/3, bangun hanya sesuai tier-nya (§2). **Jangan pernah membuat data atau logika palsu di build rilis** (mis. statistik trafik karangan, node probe palsu). Data palsu hanya lewat Demo Data di debug build.
10. Tiap composable dan layar **wajib punya `@Preview`**, minimal dark dan light (dan AMOLED untuk komponen kunci), dengan data palsu.
11. Semua teks UI ada di `strings.xml` (bahasa Indonesia). **Tidak ada warna hardcode di composable**: semua lewat tema (§11).

---

## 1. Ringkasan Produk

**Masalah:** Orang yang punya website, API, server, router, atau perangkat rumah baru tahu layanannya mati setelah ada yang komplain.

**Solusi:** UpWatch adalah aplikasi Android yang mengecek daftar target secara berkala, memberi peringatan saat ada yang down, menyimpan riwayat dan statistik, serta menyediakan alat diagnostik dasar (DNS, traceroute, cek status dari luar).

**Karakter produk:**
- Uptime monitor **pribadi**, bukan crowd-sourced.
- **Local-only**: data di perangkat (Room). Tidak ada backend milik UpWatch, tidak ada akun.
- Cek dilakukan **dari HP user** (hasil = "bisa diakses dari jaringan user").
- Target: website/API, router/jaringan, perangkat rumah (PC/laptop).
- Platform: Android 8.0+ (minSdk 26), Kotlin, Jetpack Compose.
- Bahasa UI: Indonesia. Tema: Dark, AMOLED (hitam pekat), Light, dengan warna aksen yang bisa diatur bebas.

---

## 2. Scope: Tier 1, 2, 3

| Tier | Arti | Boleh dibangun? |
|---|---|---|
| **Tier 1** | Murni lokal, bisa dihasilkan sendiri oleh app | Ya, wajib |
| **Tier 2** | Eksperimental atau bergantung layanan pihak ketiga | Ya, **setelah Tier 1 stabil**; harus gagal dengan anggun dan disembunyikan kalau tidak tersedia |
| **Tier 3** | Butuh server/agen/akses ke infrastruktur target | **Tidak**. Lihat §18 |

### Tier 1 (dibangun)
Splash, Home (Semua Monitor), Tambah/Ubah Monitor, Notifikasi (feed), Grup (overview + detail), Detail Monitor (3 template: Website/API, Router, Perangkat Rumah), info SSL (masa berlaku + penerbit), Statistik (distribusi status, uptime per monitor, heatmap), Pengaturan (hub), Tema & Warna, Saluran Peringatan (Push, Telegram, Webhook), Interval Default, Ekspor Data (CSV/JSON), Tentang, alat **Cek DNS** (lewat DNS-over-HTTPS).

### Tier 2 (opsional, belakangan)
- **Traceroute**: eksperimental, tergantung ROM/perangkat (§13.2).
- **Cek Status Global** ("Down untuk semua orang"): butuh layanan probe pihak ketiga (§13.3).
- **Pembaruan Aplikasi**: cek rilis terbaru lewat GitHub Releases (§14.5).

### Tier 3 (TIDAK dibangun di v1)
Traffic Analysis (live monitor, klasifikasi Manusia/Bot/AI, globe sebaran pengunjung, top IP), Server Security & WAF (provider switcher, Under Attack, Blokir AI), Log Serangan, Integrasi Keamanan, kartu "Traffic, GeoIP & Bot/AI" di Statistik, grafik **CPU load** PC rumah, saluran peringatan **Email**, event "keamanan" di feed notifikasi. Alasan lengkap di §18.

### Non-goals umum
Backend/akun/sinkronisasi cloud, crowd-sourced report, iOS, ICMP ping (butuh root; pakai TCP connect sebagai pengganti), rilis Play Store.

---

## 3. Peta Layar

Bottom navigation 4 tab: **Home, Grup, Statistik, Pengaturan**. Notifikasi dibuka lewat ikon lonceng (dengan penanda jumlah belum dibaca).

| Route | Layar | Tier |
|---|---|---|
| `splash` | Splash | 1 |
| `home` | Semua Monitor (tab) | 1 |
| `notifications` | Notifikasi | 1 |
| `monitor/add`, `monitor/{id}/edit` | Tambah / Ubah Monitor | 1 |
| `groups` | Grup (tab) | 1 |
| `group/{id}` | Detail Grup | 1 |
| `monitor/{id}` | Detail Monitor (template menurut `deviceKind`) | 1 |
| `tools/dns?host=` | Cek DNS & Resolusi | 1 |
| `tools/traceroute?host=` | Diagnostik Jalur & Traceroute | 2 |
| `tools/global?host=` | Cek Status Website (global) | 2 |
| `stats` | Statistik (tab) | 1 |
| `settings` | Pengaturan (tab) | 1 |
| `settings/theme` | Tema & Warna | 1 |
| `settings/channels` | Saluran Peringatan | 1 |
| sheet | Interval Default (modal) | 1 |
| sheet | Ekspor Data (modal) | 1 |
| `settings/about` | Tentang UpWatch | 1 |
| sheet | Pembaruan Aplikasi (modal) | 2 |

Route string sederhana sudah cukup. Detail isi tiap layar ada di §10.4.

---

## 4. Tech Stack

| Kebutuhan | Pilihan |
|---|---|
| Bahasa | Kotlin |
| UI | Jetpack Compose + Material 3 (Compose BOM terbaru) |
| Arsitektur | MVVM + Repository, `StateFlow`, unidirectional data flow |
| DI | Hilt (KSP) |
| Database | Room (KSP) |
| Settings | DataStore Preferences |
| Rahasia (token Telegram, header webhook) | **Android Keystore** (AES-GCM) lewat `SecretStore`. Jangan pernah plaintext, jangan di-log. Cek rekomendasi library terbaru, jangan pakai API yang sudah deprecated |
| HTTP | OkHttp (satu instance bersama, `newBuilder()` per monitor). Dipakai juga untuk DoH, Telegram, Webhook |
| Async | Coroutines + Flow |
| Background | WorkManager (`PeriodicWorkRequest`) |
| Navigasi | Navigation Compose |
| Grafik garis | **Vico** (Compose) |
| Grafik lain | Custom `Canvas` Compose |
| Test | JUnit4, coroutines-test, MockWebServer |
| Build | Gradle Kotlin DSL, version catalog |

---

## 5. Arsitektur dan Struktur Folder

```
app/src/main/java/<package>/
├── UpWatchApp.kt                 // Application + Hilt + notification channel + schedule worker
├── MainActivity.kt               // edge-to-edge, AppTheme, NavHost
├── core/
│   ├── di/                       // modul Hilt
│   ├── network/ConnectivityObserver.kt
│   └── util/                     // format waktu relatif, angka id-ID, dll
├── data/
│   ├── local/                    // AppDatabase, DAO, Entity, converter
│   ├── remote/                   // HttpChecker, TcpChecker, SslInfoReader, CheckerFactory,
│   │                             // DohClient, TracerouteRunner (T2), GlobalProbeProvider (T2),
│   │                             // TelegramClient, WebhookClient, UpdateChecker (T2)
│   ├── secure/SecretStore.kt
│   ├── prefs/SettingsStore.kt
│   ├── export/ExportWriter.kt    // CSV/JSON streaming
│   └── repository/               // MonitorRepository, GroupRepository, AlertRepository, SettingsRepository
├── domain/
│   ├── model/                    // Monitor, Group, CheckResult, Incident, AlertEvent, MonitorStatus, DeviceKind
│   └── logic/                    // StatusEvaluator, UptimeCalculator, Downsampler, CheckRunner,
│                                 // AlertDispatcher, GlobalVerdict, TracerouteParser, DnsParser
├── work/                         // CheckWorker, WorkScheduler, CleanupLogic
├── notification/                 // NotificationHelper, channel IDs
└── ui/
    ├── theme/                    // tokens, ThemeBuilder, AppTheme, LocalStatusColors
    ├── components/               // Badge, Button, Card, Tab, IconTile, StatCard, charts/, dll
    ├── navigation/
    ├── home/  groups/  editor/  detail/  notifications/
    ├── tools/  stats/  settings/ (hub, theme, channels, export, about)
    └── splash/
```

Aturan lapisan: `ui` hanya bicara ke ViewModel; ViewModel ke Repository/logic; Repository ke DAO/Remote. `domain/logic` itu **pure Kotlin** (tanpa Android) supaya mudah di-unit-test.

---

## 6. Data Model

### MonitorEntity
| Field | Tipe | Default / Catatan |
|---|---|---|
| id | Long | PK auto |
| name | String | wajib, maks 40 |
| type | String | `HTTP` atau `TCP` |
| deviceKind | String | `WEBSITE_API` (default), `ROUTER_NETWORK`, `HOME_DEVICE`, `OTHER`. Menentukan ikon dan template halaman detail |
| groupId | Long? | FK -> Group, `ON DELETE SET NULL` (null = "Tanpa grup") |
| target | String | HTTP: URL lengkap. TCP: `host:port` |
| httpMethod | String | `GET` (default) atau `HEAD`; abaikan untuk TCP |
| intervalMinutes | Int | 15 (pilihan 15, 30, 60, 180) |
| timeoutMs | Int | 10000 |
| expectedStatusMin / Max | Int | 200 / 399 |
| keyword | String? | opsional, HTTP saja |
| slowThresholdMs | Int | 2000 |
| failureThreshold | Int | 1 (opsi 1-3) |
| ignoreSslErrors | Boolean | false (peringatan jelas di UI) |
| checkSsl | Boolean | true untuk HTTPS |
| sslWarnDays | Int | 14 |
| sslNotAfter | Long? | epoch millis kedaluwarsa sertifikat |
| sslIssuer | String? | nama penerbit (CN/O) |
| sslCheckedAt | Long? | |
| isActive | Boolean | true (false = dijeda) |
| currentStatus | String | `UNKNOWN`, `UP`, `DEGRADED`, `DOWN` |
| consecutiveFailures | Int | 0 |
| lastCheckedAt | Long? | |
| lastStatusChangeAt | Long? | |
| lastResponseTimeMs | Int? | |
| sortOrder | Int | |
| createdAt | Long | |

Default `deviceKind` yang disarankan saat membuat: Router -> type TCP; Perangkat rumah -> type TCP; Website/API -> type HTTP.

### GroupEntity
`id`, `name` (maks 30), `iconKey` (kunci ikon dari daftar tetap), `sortOrder`, `isDefault`.
**Seed saat pertama install:** "Website", "Jaringan & Router", "PC & Laptop Rumah". User boleh menambah, mengganti nama, dan menghapus grup (monitor di dalamnya jadi "Tanpa grup").

### CheckResultEntity
`id`, `monitorId` (FK CASCADE, index gabungan `(monitorId, timestamp)`), `timestamp`, `isSuccess`, `statusCode?`, `responseTimeMs?`, `errorType?` (`TIMEOUT`, `DNS`, `CONNECTION`, `SSL`, `HTTP_STATUS`, `KEYWORD`, `UNKNOWN`), `errorMessage?`, `attempts` (1-3).

### IncidentEntity
`id`, `monitorId` (FK CASCADE, index), `startedAt`, `endedAt?` (null = masih berlangsung), `reason`.

### AlertEventEntity (sumber data layar Notifikasi)
| Field | Catatan |
|---|---|
| id | PK auto |
| monitorId | Long?, tanpa FK keras (alert tetap ada walau monitor dihapus) |
| monitorName | snapshot nama saat kejadian |
| type | `DOWN`, `RECOVERED`, `SLOW`, `BACK_TO_NORMAL`, `SSL_EXPIRING`, `SSL_EXPIRED` |
| title, message | teks siap tampil (Indonesia) |
| timestamp | epoch millis, index |
| isRead | Boolean |

### Settings (DataStore)
- Tampilan/tema: `themeMode` (SYSTEM/LIGHT/DARK, default DARK), `amoled` (false), `dynamicColor` (false), `accentArgb` (default merah `#E5333A`), `savedCustomColors` (maks 5), `statusColorOverrides` (opsional per status), `colorBlindSafe` (false).
- Pengecekan: `defaultIntervalMinutes` (15), `liveModeEnabled` (false), `liveModeIntervalSec` (30).
- Notifikasi: `notifyOnDown` (true), `notifyOnRecovery` (true), `notifyOnSlow` (false), `notifyOnSsl` (true).
- Saluran: `telegramEnabled`, `telegramChatId`, `webhookEnabled`, `webhookUrl` (token/header disimpan di `SecretStore`, bukan di sini).
- Data: `retentionDays` (30).
- Lain: `onboardingDone`, `lastUpdateCheckAt`.

### Query agregasi (Repository)
`uptimePercent(monitorId, since)`, `responseStats` (avg, min, max, p95 di Kotlin), `series` (downsample §12), `recentChecks`, `incidents`, `allIncidents(since)`, `failuresByWeekdayHour(since)`, `groupSummary(groupId)` (jumlah normal/lambat/down/dijeda), `unreadAlertCount`, `alerts(grouped)`.

---

## 7. Functional Requirements

Prioritas: P0 wajib, P1 penting. Tier sesuai §2.

- **FR-01 Kelola monitor (P0, T1).** Tambah/ubah/hapus (konfirmasi + undo), pilih jenis perangkat, grup, tipe HTTP/TCP. Validasi: nama wajib; URL diawali `http(s)://` (otomatis tambah `https://`); TCP `host:port` valid; peringatan duplikat. Maks **50** monitor. *Acceptance:* tersimpan dan bertahan setelah app ditutup.
- **FR-02 Tes sebelum simpan (P0, T1).** Tombol "Tes Sekarang" menjalankan satu check tanpa menyimpan dan menampilkan hasil.
- **FR-03 Cek manual (P0, T1).** Per monitor, per grup, dan semua monitor (banner "Cek Sekarang" + pull-to-refresh). Offline -> snackbar, tidak dicatat sebagai down.
- **FR-04 Cek otomatis (P0, T1).** WorkManager 15 menit (§9).
- **FR-05 Live mode (P1, T1).** Foreground saja, tanpa foreground service, penanda "LIVE" statis.
- **FR-06 Status dan insiden (P0, T1).** Mesin status §8.4.
- **FR-07 Notifikasi sistem (P0, T1).** §9.2.
- **FR-08 Home (P0, T1).** §10.4-A.
- **FR-09 Detail Monitor 3 template (P0, T1).** §10.4-F.
- **FR-10 Statistik (P1, T1).** §10.4-I (tanpa kartu Traffic/Bot).
- **FR-11 Pause/Resume (P0, T1).**
- **FR-12 Pengaturan hub (P0, T1).** §10.4-J.
- **FR-13 Retensi data (P0, T1).** Hapus CheckResult, Incident selesai, dan AlertEvent lebih tua dari `retentionDays`; maksimal sekali sehari di worker.
- **FR-14 Data demo (P0, debug saja).** Pengaturan (hanya `BuildConfig.DEBUG`): isi/hapus data demo: 8-10 monitor tersebar di 3 grup default dan 3 jenis perangkat, riwayat 30 hari realistis, beberapa insiden, satu DEGRADED, satu DOWN, satu dijeda, satu sertifikat SSL hampir kedaluwarsa, 15-20 AlertEvent.
- **FR-15 State kosong/loading/error (P0, T1).** Setiap layar punya ketiganya.
- **FR-16 Feed Notifikasi (P0, T1).** §10.4-D dan §9.4.
- **FR-17 Grup (P0, T1).** CRUD grup, agregasi kesehatan, cek per grup.
- **FR-18 Info SSL (P1, T1).** §8.6.
- **FR-19 Tema & Warna (P0, T1).** §11.
- **FR-20 Saluran Peringatan (P1, T1).** Push, Telegram, Webhook (§14).
- **FR-21 Ekspor data (P1, T1).** CSV/JSON (§14.4).
- **FR-22 Cek DNS (P1, T1).** §13.1.
- **FR-23 Traceroute (P2, T2).** §13.2.
- **FR-24 Cek Status Global (P2, T2).** §13.3.
- **FR-25 Pembaruan aplikasi (P2, T2).** §14.5.
- **FR-26 Splash dan Tentang (P1, T1).** Splash pakai SplashScreen API, singkat (tanpa delay buatan). Tentang: versi (dari `BuildConfig`), kredit "Dibuat oleh Skyvee Tech", lisensi library open source.

---
## 8. Check Engine dan Mesin Status

### 8.1 Satu "check" (dijalankan `CheckRunner`)
1. Cek konektivitas. Offline -> **batalkan**, tidak ada rekaman (hasil `SkippedOffline`).
2. Jalankan percobaan sampai maksimal **3 kali** dengan jeda 3 detik antar percobaan; berhenti di percobaan pertama yang sukses.
3. Rekam **satu** `CheckResult` (hasil percobaan terakhir + `attempts`).

Tujuannya mengurangi alarm palsu akibat sinyal sesaat, tanpa harus menunggu interval berikutnya (15 menit).

### 8.2 HTTP checker
- Method sesuai monitor (GET default). Follow redirect. User-Agent `UpWatch/1.0`.
- Ukur waktu dengan `System.nanoTime()`: dari mulai request sampai respons selesai (headers; kalau `keyword` diisi, sampai body terbaca).
- Sukses jika status code dalam `[expectedStatusMin, expectedStatusMax]` **dan** (jika ada `keyword`) body mengandung keyword (baca maksimal 1 MB, case-insensitive).
- Klasifikasi error: `SocketTimeoutException` -> TIMEOUT; `UnknownHostException` -> DNS; `SSLException` -> SSL; `ConnectException`/`IOException` lain -> CONNECTION; status di luar rentang -> HTTP_STATUS; keyword tidak ada -> KEYWORD.
- `ignoreSslErrors=true`: bangun client khusus monitor itu dengan trust manager longgar. Jangan pernah melonggarkan client global.
- Coroutine harus **cancellable** (pakai `suspendCancellableCoroutine` + `call.cancel()` atau `Call.await` yang benar), jalan di `Dispatchers.IO`.

### 8.3 TCP checker
- `Socket.connect(InetSocketAddress, timeoutMs)`. Sukses jika tersambung; tutup socket. Ukur waktu connect. Klasifikasi error sama seperti di atas (tanpa HTTP_STATUS/KEYWORD).

### 8.4 StatusEvaluator (pure Kotlin, wajib di-unit-test)

Input: monitor saat ini + hasil check baru. Output: monitor baru + event (`None`, `WentDown`, `Recovered(downDurationMs)`, `BecameSlow`, `BackToNormal`).

```
jika hasil.sukses:
    consecutiveFailures = 0
    status baru = DEGRADED jika responseTimeMs > slowThresholdMs, selain itu UP
jika hasil.gagal:
    consecutiveFailures += 1
    jika consecutiveFailures >= failureThreshold: status baru = DOWN
    selain itu: status tetap (belum dianggap down)

transisi:
    (apa pun) -> DOWN        : buka Incident, event WentDown
    DOWN -> UP/DEGRADED      : tutup Incident, event Recovered(durasi)
    UP <-> DEGRADED          : event BecameSlow / BackToNormal (hanya dinotifikasi jika notifyOnSlow)
    UNKNOWN -> UP/DEGRADED   : tidak ada event
    DOWN -> DOWN             : tidak ada event (tidak ada notifikasi ulang)
```

`lastStatusChangeAt` hanya berubah saat status berubah.

### 8.5 Status turunan untuk UI
`PAUSED` = `isActive == false` (tidak disimpan di DB, dihitung saat ditampilkan).
### 8.6 Informasi SSL (tambahan v2)

- Untuk monitor HTTPS dengan `checkSsl = true`, setelah handshake TLS berhasil baca sertifikat daun dari `response.handshake?.peerCertificates` (OkHttp). Simpan `sslNotAfter`, `sslIssuer` (CN atau O), `sslCheckedAt` ke monitor.
- `daysLeft = (sslNotAfter - now) / 1 hari` (pure function, wajib di-unit-test, termasuk zona waktu dan sertifikat sudah lewat).
- Jika `daysLeft <= sslWarnDays` dan belum ada alert `SSL_EXPIRING` untuk monitor itu dalam 24 jam terakhir: buat `AlertEvent` `SSL_EXPIRING` (dan notifikasi bila `notifyOnSsl`). Jika `daysLeft < 0`: `SSL_EXPIRED`.
- SSL **bukan** penyebab DOWN: peringatan SSL tidak mengubah `currentStatus`. Kalau handshake gagal karena sertifikat tidak valid, itu tetap check gagal dengan errorType `SSL` (§8.2).
- Monitor `http://` atau TCP: kartu SSL disembunyikan; `http://` menampilkan badge "Tidak terenkripsi".

---

## 9. Background dan Notifikasi

### 9.1 WorkManager
- `PeriodicWorkRequest` 15 menit, unique name `check_all`, policy `KEEP`, constraint network connected. Dijadwalkan di `UpWatchApp.onCreate` (idempotent).
- `CheckWorker` (`@HiltWorker`/`CoroutineWorker`):
  1. Ambil monitor aktif yang jatuh tempo: `now - (lastCheckedAt ?: 0) >= intervalMinutes*60_000 - 60_000` (toleransi 1 menit).
  2. Jalankan paralel dengan batas **4 sekaligus** (`Semaphore`).
  3. Per monitor: `CheckRunner` -> simpan -> `StatusEvaluator` -> update monitor/insiden -> kirim notifikasi sesuai event dan setting.
  4. Sekali sehari: jalankan cleanup retensi (§FR-13).
  5. Selalu `Result.success()` (kegagalan satu monitor tidak boleh menggagalkan semuanya; bungkus try/catch per monitor).
- Worker harus aman kalau tumpang tindih dengan cek manual (cegah double-notify: evaluasi dilakukan di satu fungsi repository yang dijaga `Mutex` per monitor).

### 9.2 Notifikasi
- Channel: `monitor_down` (importance HIGH), `monitor_recovered` (DEFAULT). Dibuat di `UpWatchApp`.
- Izin `POST_NOTIFICATIONS` (Android 13+): minta lewat dialog penjelasan dulu ("Biar kamu tahu langsung kalau ada yang down"), lalu request. Kalau ditolak, app tetap jalan dan tampilkan banner halus di dashboard.
- Notifikasi **per monitor** memakai ID tetap (hash monitorId), jadi update menggantikan, bukan menumpuk. Notifikasi down dibatalkan otomatis saat pulih (diganti notifikasi pulih).
- Teks (tanpa emoji):
  - Down: judul `{nama} sedang down`, isi `Penyebab: {penyebab ramah} • sejak {jam}`.
  - Pulih: judul `{nama} sudah pulih`, isi `Sempat down selama {durasi}`.
- Tap notifikasi membuka halaman detail monitor tersebut (deep link / PendingIntent dengan extra).
- Banyak monitor down sekaligus: gunakan group + summary notification.

### 9.3 Keterbatasan yang harus dijelaskan di UI
- Interval background minimum 15 menit; waktu eksekusi bisa meleset karena Doze/hemat baterai.
- Beberapa merek HP (Xiaomi, Oppo, Vivo, Samsung agresif) bisa mematikan worker. Sediakan kartu "Biar cek tetap jalan" di Pengaturan dengan tombol membuka `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` (tidak butuh izin khusus) dan teks panduan singkat.
- Tampilkan selalu "Terakhir dicek {waktu relatif}" supaya user tahu kapan data terakhir segar.
### 9.4 Feed alert dan pengiriman ke saluran (tambahan v2)

- Setiap event dari `StatusEvaluator` (`WentDown`, `Recovered`, `BecameSlow`, `BackToNormal`) dan event SSL (§8.6) **selalu** membuat satu `AlertEventEntity`, terlepas dari izin notifikasi atau saluran yang aktif. Inilah isi layar Notifikasi.
- Setelah tersimpan, `AlertDispatcher` mengirim ke saluran yang aktif (§14): Push (notifikasi sistem sesuai §9.2 dan toggle `notifyOn*`), Telegram, Webhook. Tiap saluran dibungkus try/catch dengan timeout 10 detik; **kegagalan satu saluran tidak boleh mengganggu saluran lain atau worker**. Satu percobaan ulang setelah 10 detik, lalu menyerah tanpa spam.
- Satu event = maksimal satu pesan per saluran (tidak ada duplikat saat worker dan cek manual berpapasan; dijaga Mutex di §9.1).
- Channel notifikasi sistem tambahan: `monitor_ssl` (importance DEFAULT) untuk peringatan SSL.
- Layar Notifikasi mengelompokkan: **"Hari ini"** (tanggal sama dengan hari ini di zona waktu perangkat) dan **"Sebelumnya"**. Buka layar = tandai terlihat; tombol "Tandai semua dibaca". Ketuk item membuka detail monitor (kalau monitornya masih ada).

---

## 10. UI/UX dan Design System

### 10.1 Arah desain
- **Flat minimalism**: border hairline 1dp, radius kartu 16-20dp, radius input/chip 12dp, tile ikon 44dp (radius 12dp), angka metrik pakai **monospace tabular-nums**.
- **Tanpa**: glow, neon, gradient dekoratif, bayangan tebal, titik status berpendar, animasi denyut. Prinsipnya: **tenang saat sehat, tegas saat bermasalah**. Status selalu berupa **label teks + ikon**, tidak pernah hanya warna.
- **Tiga tema dengan paritas penuh**: Dark (standar), AMOLED (hitam pekat), Light. Setiap layar harus rapi di ketiganya. Warna aksen bisa diganti user (§11).
- Dynamic color **mati** secara default.
- Tipografi: **Inter** (UI) dan **JetBrains Mono** (angka, URL, ms) di `res/font`. Kalau tidak bisa diunduh, fallback font sistem dan catat di PROGRESS.md.

### 10.2 Token warna bawaan (titik awal; screenshot desain menang jika berbeda)

| Token | Dark | AMOLED | Light |
|---|---|---|---|
| background | `#0B0B0C` | `#000000` | `#F6F6F7` |
| surface (kartu) | `#171717` | `#0D0D0D` | `#FFFFFF` |
| surfaceVariant (tile ikon, input) | `#222224` | `#161616` | `#EFEFF1` |
| outline (hairline) | `#2A2A2C` | `#1F1F21` | `#E4E4E7` |
| onSurface | `#F5F5F5` | `#F5F5F5` | `#111113` |
| onSurfaceMuted | `#9A9AA0` | `#8E8E93` | `#6B6B73` |
| accent bawaan (merah) | `#E5333A` | `#E5333A` | `#D42A31` |
| status Normal | `#3FB97A` | `#3FB97A` | `#1E8E5A` |
| status Lambat | `#E0A526` | `#E0A526` | `#B7791F` |
| status DOWN | `#F0434B` | `#F0434B` | `#D92D35` |
| status Dijeda/Unknown | `#8E8E93` | `#8E8E93` | `#6B6B73` |

Palet ramah buta warna (opsi di §11.6): Normal `#4C9BFF` (light `#1F6FD1`), Lambat `#F2C94C` (light `#A67C00`), DOWN `#FF7A45` (light `#D9531E`).

Catatan: aksen bawaan (merah) dan status DOWN memang mirip. Pembedanya adalah **bentuk dan label** (DOWN = pill terisi bertuliskan "DOWN" dengan ikon), dan user bebas mengganti aksen kapan saja. Aksen **tidak** pernah mengubah warna status.

### 10.3 Kit komponen (`ui/components`, dipakai ulang di semua layar)
`Badge` (Normal, Lambat, DOWN, Dijeda, SSL; selalu ikon + teks), `Button` (primary terisi aksen, secondary outline, text, destructive), `Card` (surface + hairline), `Tab` (segmented control dan bottom nav), `IconTile`, `ListRow`, `StatCard` (angka count-up), `SectionHeader`, `Banner`, `ModalSheet` (untuk modal "flying card"), `ToggleRow`, `Chip`, `RangeSelector`, `EmptyState`, `ErrorState`, `ShimmerPlaceholder`, plus chart (§12).

### 10.4 Layar

**A. Home (Semua Monitor)**
- Top bar: wordmark "UpWatch" ("Up" onSurface, "Watch" aksen), ikon "+" (tambah monitor), lonceng + penanda belum dibaca. Judul besar "Semua Monitor".
- Banner status global: datar dengan border hairline ("Semua sistem normal" / "{n} layanan bermasalah", plus "Terakhir dicek ... lalu"). Berubah jadi bar bernuansa merah saat ada DOWN.
- Grid 2x2 `StatCard`: Total, Normal, Bermasalah, Rata-rata (ms). Hanya angka "Bermasalah/Down" yang berwarna saat > 0.
- Chip filter: Semua / Down / Lambat / Normal / Dijeda (P1).
- Daftar kartu monitor: `IconTile` menurut `deviceKind`, nama (mono, tebal), baris muted "Normal · 142 ms", uptime 24 jam di kanan, chevron. DOWN: border bernuansa merah, `Badge` DOWN, "Timeout · sejak 14.32". Tap -> detail. Swipe: jeda/hapus (undo).
- Banner bawah: "Ada yang terasa bermasalah?" + tombol "Cek Sekarang" (cek semua monitor). Pull-to-refresh = cek semua.
- Empty state: ilustrasi Canvas sederhana + CTA "Tambah monitor pertama".

**B. Tambah / Ubah Monitor**
- Segmented `HTTP | TCP`. Pilihan **Jenis perangkat** (Website/API, Router/Jaringan, PC/Perangkat rumah, Lainnya) yang mengatur nilai bawaan.
- Field: Nama, Alamat (URL atau host:port, validasi live), Grup (dropdown + "Grup baru"), Interval (chip 15/30/60/180 menit).
- Bagian "Pengaturan lanjutan" (collapsible): method, timeout, rentang status OK, keyword, batas lambat, ambang gagal, cek SSL + hari peringatan, abaikan error SSL (peringatan merah).
- "Tes Sekarang" + kartu hasil inline. "Simpan" aktif hanya jika valid. State form tahan rotasi (`SavedStateHandle`).

**C. Grup**
- Judul "Grup". Grid 2 kolom kartu grup: `IconTile`, nama, "12 Monitor", ringkasan kesehatan ("2 bermasalah" berwarna hanya bila ada), chevron. Tile "Tambah grup". Banner bawah "Cek Sekarang". Aksi cepat: tombol cek per kartu (atau long-press menu).

**D. Notifikasi**
- Top bar: back, "Notifikasi", aksi "Tandai semua dibaca". Tab filter: Semua / Down / Lambat / SSL.
- Daftar dikelompokkan **Hari ini** dan **Sebelumnya** (§9.4). Item: ikon menurut tipe, judul, pesan, waktu relatif, penanda belum dibaca (garis aksen di tepi kiri + judul tebal; bukan titik berpendar). Empty state "Belum ada peringatan".

**E. Detail Grup**
- Header: nama grup, ringkasan jumlah Normal/Lambat/Down, tombol "Cek Grup". Daftar kartu monitor milik grup (komponen sama seperti Home). Menu: ubah nama/ikon, hapus grup, "Tambah monitor". Satu layar yang sama dipakai semua grup; desain "Website", "Jaringan & Router", "PC & Laptop Rumah" hanya contoh data.

**F. Detail Monitor (tiga template menurut `deviceKind`)**
Bagian umum: app bar (back, nama mono, menu Jeda/Ubah/Hapus), header status (`Badge`, respons terakhir besar, "dicek ... lalu"), `RangeSelector` (1J/24J/7H/30H), tombol "Cek Sekarang" (sticky bawah).
- **Template Website/API:** grafik respons, uptime strip, statistik (Uptime, Rata-rata, Min/Maks, P95), **kartu SSL** (berlaku sampai, sisa hari, penerbit, status; §8.6), baris tautan alat: Cek DNS (T1), Traceroute (T2), Status Global (T2) membuka alat dengan host terisi (tautan T2 disembunyikan bila fiturnya tidak tersedia), daftar insiden, riwayat check terbaru.
- **Template Router/Jaringan:** grafik **Latensi (TCP)** + kartu min/rata-rata/maks dan persen gagal, kartu info perangkat dan jalur (host, port, grup, interval, RTT terakhir, tautan Traceroute T2), riwayat check ("riwayat ping").
- **Template Perangkat Rumah:** **timeline Online/Offline** (blok per bucket waktu), uptime %, kartu info perangkat (host, port, grup, interval), riwayat status daya/online (dari hasil check). **Tidak ada grafik CPU** (Tier 3, §18).

**G. Alat Diagnostik**
- **Cek DNS** (T1): input host, tombol "Cek"; hasil per resolver (Cloudflare, Google), tipe record A/AAAA/CNAME/MX/NS/TXT, TTL, waktu respons; penanda "Hasil berbeda antar resolver". Spesifikasi §13.1.
- **Traceroute** (T2): daftar hop vertikal (nomor, IP, RTT dengan bar tipis, "*" untuk timeout), progres, tombol Batal, label "Eksperimental". §13.2.
- **Cek Status Global** (T2): input host, daftar hasil per lokasi probe (kode negara/kota, status, ms), kartu kesimpulan ("Down untuk semua orang", "Gangguan regional", atau "Normal dari luar, masalahnya mungkin di jaringan kamu"), sumber data ditampilkan. §13.3.

**H. Splash dan Pembaruan**
- Splash: wordmark UpWatch di atas background tema, transisi halus ke Home. Modal Pembaruan Aplikasi (T2): versi baru, catatan rilis, tombol "Unduh" dan "Nanti".

**I. Statistik**
- `RangeSelector` (24J/7H/30H). Kartu ringkas: Uptime keseluruhan, Total insiden, Rata-rata respons, Downtime terlama. Donut distribusi status (Normal/Lambat/Down/Dijeda), bar horizontal uptime per monitor (terendah dulu), heatmap 7x24 kegagalan, ranking "3 paling lambat" dan "3 paling sering down". **Tidak ada** kartu Traffic/GeoIP/Bot (Tier 3).

**J. Pengaturan (hub)**
Tiga grup baris (ikon tile, judul, subjudul, chevron/toggle):
- **Tampilan:** Tema & Warna (subjudul "Gelap · Aksen Merah", swatch aksen kecil di kanan).
- **Notifikasi & Pengecekan:** Saluran Peringatan, Interval Default, toggle Down/Pulih/Lambat/SSL, Live mode (+interval), kartu "Biar cek tetap jalan" (§9.3).
- **Data & Aplikasi:** Ekspor Data, Retensi (7/14/30/90 hari), Hapus semua riwayat (konfirmasi), Pembaruan Aplikasi (T2), Tentang UpWatch. Khusus debug: Isi/Hapus data demo.

**K. Layar pengaturan lainnya**
- **Tema & Warna:** §11.
- **Saluran Peringatan:** kartu per saluran dengan toggle dan status: Push (status izin + tombol buka pengaturan sistem), Telegram (token bot, chat ID, "Tes kirim"), Webhook (URL, header opsional, "Tes kirim"). Rahasia ditampilkan tersamar. Email **tidak ditampilkan** (Tier 3).
- **Interval Default (modal):** chip 15/30/60/180 + catatan batas minimum 15 menit.
- **Ekspor Data (modal):** pilih format (CSV/JSON), isi (riwayat check, konfigurasi monitor, insiden), rentang waktu, lalu "Ekspor" (§14.4).
- **Tentang UpWatch:** versi, "Dibuat oleh Skyvee Tech", lisensi library, ringkasan cara kerja, tombol "Cek pembaruan" (T2).

### 10.5 Motion (tenang)
Count-up angka ringkasan, chart draw-in (±600ms), press feedback kartu (scale 0.98), transisi layar <= 300ms, haptic ringan saat cek manual selesai, `animateItem` di daftar. Penanda LIVE statis. **Tanpa** denyut/pulse. Hormati animator duration scale = 0 (matikan animasi dekoratif).

### 10.6 Aksesibilitas
Target sentuh >= 48dp. Font scale sampai 1.3 tanpa terpotong. Status tidak hanya warna. Tiap chart punya `contentDescription` ringkasan teks. Kontras teks >= 4.5:1 (AA) di semua tema dan aksen (§11.5).

---

## 11. Sistem Tema dan Warna

Layar: Pengaturan > Tampilan > **Tema & Warna**. Perubahan **berlaku instan** (tanpa tombol simpan), dengan pratinjau langsung di bagian atas layar dan tombol "Kembalikan ke default".

### 11.1 Mode
`SYSTEM` / `LIGHT` / `DARK` (segmented). Toggle **"Hitam pekat (AMOLED)"** hanya berlaku saat tema efektif gelap: background `#000000` dan surface lebih gelap (kolom AMOLED di §10.2).

### 11.2 Warna dinamis
Toggle "Ikuti warna wallpaper" hanya muncul di Android 12+ (API 31+). Jika aktif, pakai `dynamicDarkColorScheme`/`dynamicLightColorScheme`, pilihan aksen manual dinonaktifkan (tampak redup). **Warna status tetap tidak ikut berubah.**

### 11.3 Aksen
8 preset: Merah `#E5333A` (bawaan), Cyan `#22D3EE`, Biru `#3B82F6`, Ungu `#8B5CF6`, Hijau `#22C55E`, Oranye `#F97316`, Pink `#EC4899`, Monokrom (putih di tema gelap, hitam di tema terang). Tile **Kustom** membuka pemilih: kotak saturation/brightness + slider hue + input hex (mono) + simpan sampai 5 warna favorit.

### 11.4 Penyimpanan
Kunci di §6 "Settings". `AppTheme(settings)` ada di root `MainActivity` dan membaca `StateFlow` dari `SettingsStore`, sehingga perubahan langsung tampil tanpa me-recreate Activity.

### 11.5 Derivasi palet dan penjaga kontras (`ThemeBuilder`, pure Kotlin, wajib di-unit-test)
- Dari satu warna aksen, hasilkan: `primary`, `onPrimary`, `primaryContainer` (aksen dicampur 14-18% di atas surface), tint tile ikon, warna chart utama, warna tab aktif.
- `onPrimary` dipilih otomatis (putih atau hitam) mana pun yang rasio kontrasnya lebih tinggi; harus **>= 4.5:1**.
- Aksen sebagai elemen UI (ikon, garis, tab aktif) harus **>= 3:1** terhadap background tema aktif. Jika kurang, `ThemeBuilder` menggeser lightness aksen sampai terpenuhi dan UI menampilkan "Kontras: disesuaikan otomatis". Kalau sudah baik: "Kontras: Bagus".
- Boleh memakai generator tonal (mis. material-color-utilities/HCT) kalau tersedia stabil; baca dokumentasinya. Fallback: derivasi manual lewat HSL.

### 11.6 Warna status (terpisah dari aksen)
Normal, Lambat, DOWN, Dijeda punya token sendiri di `LocalStatusColors` (CompositionLocal). Bagian "Warna status (lanjutan)" (collapsible) memungkinkan override per status dengan pemilih warna yang sama, serta toggle **"Palet ramah buta warna"** (§10.2). Teks bantuan: "Disarankan tetap beda dari warna aksen supaya status mudah dibedakan." Override tetap melewati penjaga kontras.

### 11.7 Aturan implementasi
- Tidak ada warna hardcode di composable; ambil dari `MaterialTheme.colorScheme` atau `LocalStatusColors`.
- Pratinjau langsung memakai komponen asli (`Badge`, `Card`, `Button`, item bottom nav), bukan gambar statis.
- `@Preview` untuk kombinasi: 3 tema x 2 aksen (merah dan biru) pada komponen kunci.

---

## 12. Spesifikasi Grafik

Semua warna chart dari tema (§11). Gaya flat: garis tipis, isi sangat halus tanpa gradient neon, animasi draw-in ±600ms, interaktif (tooltip saat disentuh).

| Chart | Implementasi | Detail |
|---|---|---|
| Grafik respons / latensi | Vico | Garis tipis, isi datar halus, garis batas lambat putus-putus, penanda titik gagal, marker interaktif |
| Uptime strip | Canvas | 40-90 segmen tipis; netral saat normal, `degraded` untuk lambat, `down` untuk gagal, abu untuk tanpa data; tooltip |
| Timeline online/offline (perangkat rumah) | Canvas | Blok per bucket; Online = netral, Offline = status DOWN |
| Donut distribusi status | Canvas | Arc animasi, celah kecil, total di tengah |
| Bar horizontal uptime | Canvas | Urut terendah dulu, persen mono di ujung |
| Heatmap 7x24 | Canvas | Sel rounded, satu hue (DOWN), label hari/jam, tooltip |
| Bar hop traceroute (T2) | Canvas | Bar tipis proporsional RTT per hop |

**Downsample:** bagi rentang waktu menjadi N bucket sama panjang (mis. 90). Per bucket: respons = rata-rata check sukses; status = DOWN jika ada gagal, DEGRADED jika ada respons > batas lambat, UP jika semua normal, NODATA jika kosong. Pure Kotlin, wajib di-unit-test.

**Persen uptime:** sukses / total check dalam jendela (check yang di-skip karena offline tidak pernah tercatat). Tampil 2 desimal format id-ID (`99,87%`); tanpa data = "—".

---

## 13. Alat Diagnostik

### 13.1 Cek DNS (Tier 1)
- Pakai **DNS-over-HTTPS** lewat OkHttp ke dua resolver publik (Cloudflare dan Google) dengan format JSON. **Baca dokumentasi resmi tiap resolver** untuk endpoint dan header yang benar; jangan menebak.
- Tipe record: A, AAAA, CNAME, MX, NS, TXT. Tampilkan data, TTL, dan waktu respons per resolver. Beri penanda bila hasil antar resolver berbeda.
- Input divalidasi (hostname atau IP; buang skema dan path). Timeout 8 detik, cancellable. Hasil tidak disimpan. Parser JSON = pure Kotlin + unit test dengan contoh respons.

### 13.2 Traceroute (Tier 2, eksperimental)
- Android tanpa root tidak punya API traceroute resmi. Pendekatan: jalankan biner `ping` sistem per TTL (`ping -c 1 -W <detik> -t <ttl> <host>`) lewat `ProcessBuilder`, berurutan dari TTL 1 sampai maksimum 30, berhenti saat tujuan membalas. Parse alamat router dan waktu dari output (pure Kotlin + unit test dengan contoh output).
- **Deteksi dukungan:** jika proses gagal jalan atau output tidak bisa di-parse pada hop pertama, tampilkan "Perangkat ini belum mendukung traceroute" dan sembunyikan tautannya di tempat lain.
- Cancellable (matikan proses), jalan di `Dispatchers.IO`, 1 percobaan ulang per hop, "*" untuk timeout. Beri label **Eksperimental**; hasil bergantung pada ROM dan jaringan.

### 13.3 Cek Status Global (Tier 2)
- Butuh probe di banyak lokasi, yang tidak bisa dihasilkan app sendiri. Gunakan antarmuka `GlobalProbeProvider` dengan satu implementasi bawaan memakai layanan probe publik **check-host.net** (cek dokumentasi dan syarat penggunaannya sebelum membangun). Jangan menaruh kunci API di source. Kalau layanan tidak tersedia atau kena batas, tampilkan pesan ramah dan sembunyikan fitur.
- Tampilkan sumber data di UI. **Dilarang membuat hasil probe palsu.**
- `GlobalVerdict` (pure Kotlin + unit test): >= 70% lokasi gagal -> "Down untuk semua orang"; sebagian gagal -> "Gangguan regional"; semua sukses tetapi check lokal gagal -> "Normal dari luar, masalahnya mungkin di jaringan kamu"; semua sukses -> "Normal".

---

## 14. Saluran Peringatan, Ekspor, Pembaruan

### 14.1 Telegram (Tier 1)
Pengguna memasukkan token bot dan chat ID sendiri. Kirim teks ringkas lewat Bot API (baca dokumentasi resmi). Tombol "Tes kirim" wajib. Token disimpan di `SecretStore`, tidak pernah di-log atau ikut ekspor.

### 14.2 Webhook (Tier 1)
URL `https://` (izinkan `http://` hanya lewat konfirmasi eksplisit untuk jaringan lokal). `POST` JSON: `{ "app": "UpWatch", "event": "DOWN|RECOVERED|SLOW|SSL_EXPIRING|...", "monitor": { "name", "target", "status" }, "cause", "timestamp" }`. Satu header kustom opsional (nama + nilai, nilai di `SecretStore`). "Tes kirim" wajib.

### 14.3 Pengiriman
Sesuai §9.4. Pengiriman terjadi dari perangkat saat worker atau cek berjalan, jadi tidak real-time bila app dimatikan sistem. Jelaskan di UI.

### 14.4 Ekspor data
- Pakai **Storage Access Framework** (`CreateDocument`), tanpa izin storage.
- CSV (check): `monitor,timestamp_iso8601,sukses,status_code,response_ms,error_type`. JSON: konfigurasi monitor + grup + check + insiden. **Tulis streaming** (jangan memuat semua data ke memori). Rahasia tidak pernah diekspor.

### 14.5 Pembaruan aplikasi (Tier 2)
Cek `releases/latest` GitHub untuk repo yang dikonfigurasi di `BuildConfig` (kosong = fitur disembunyikan). Bandingkan dengan `versionName`. Modal menampilkan catatan rilis dan tombol "Unduh" (buka di browser) dan "Nanti". Tidak ada instalasi otomatis. Cek maksimal sekali per hari, plus manual dari layar Tentang.

---

## 15. Non-Functional, Izin, Edge Case

**NFR**
- Cold start < 2 detik di perangkat menengah; scroll daftar 60 fps (`key` stabil di `LazyColumn`).
- Tidak ada operasi jaringan/DB di main thread.
- Waktu disimpan epoch millis, tampil di zona waktu perangkat; format angka dan tanggal Indonesia; waktu relatif.
- **Tanpa analytics dan tracking.** Jaringan hanya dipakai untuk: target monitor, DoH (Cloudflare, Google), Telegram/Webhook yang diatur user, dan (Tier 2) check-host.net dan GitHub Releases.
- Android 8.0 sampai terbaru; target SDK terbaru yang didukung project. R8 hanya di release.

**Manifest dan izin:** `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS` (runtime, Android 13+). Cleartext HTTP diizinkan lewat `network_security_config.xml` (target `http://` dan IP lokal), dengan badge "Tidak terenkripsi". Tidak ada izin lain (ekspor pakai SAF).

**Edge case**
1. Perangkat offline -> skip, tanpa rekaman dan tanpa notifikasi down palsu.
2. Redirect berlebihan -> error CONNECTION dengan pesan ramah.
3. Body besar -> baca maks 1 MB hanya jika `keyword` diisi.
4. URL dengan port, IPv6, IP lokal -> valid.
5. Sertifikat SSL tidak valid -> DOWN dengan errorType SSL (kecuali `ignoreSslErrors`).
6. Hapus monitor saat sedang dicek -> batalkan job, tidak crash.
7. Worker dan cek manual bersamaan -> tidak ada double notifikasi (Mutex per monitor).
8. Izin notifikasi dicabut -> tidak crash; banner di Home; feed tetap terisi.
9. Process death saat mengisi form -> state terpulihkan.
10. Jam perangkat berubah -> tidak crash.
11. Monitor baru -> UNKNOWN, dicek segera setelah disimpan.
12. Banyak monitor DOWN -> notifikasi digabung (group).
13. Grup dihapus -> monitor jadi "Tanpa grup", tidak hilang.
14. Jenis perangkat diubah -> template detail berganti, data riwayat tetap.
15. Aksen kontras buruk -> disesuaikan otomatis (§11.5); dynamic color tidak didukung (< API 31) -> toggle disembunyikan.
16. Telegram/Webhook gagal atau token salah -> tidak mengganggu worker dan saluran lain.
17. Ekspor data besar -> streaming, tidak OOM.
18. Traceroute tidak didukung / DoH diblokir jaringan -> pesan ramah, tidak crash.
19. Ganti tema saat form terisi -> isian tidak hilang.

---

## 16. Testing dan Verifikasi

**Unit test (wajib):** `StatusEvaluator` (semua transisi §8.4), `UptimeCalculator`, `Downsampler`, `HttpChecker` (MockWebServer: 200, 500, timeout, keyword, redirect), validasi form, logika "jatuh tempo", hitung `daysLeft` SSL, `ThemeBuilder` (kontras onPrimary >= 4.5:1, penyesuaian aksen >= 3:1), pengelompokan "Hari ini/Sebelumnya", penulis CSV ekspor, parser DoH (contoh JSON), parser traceroute (contoh output ping), `GlobalVerdict`.

**Perintah:**
```
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintDebug
```

**Checklist uji manual di HP asli** (agent menyiapkan di PROGRESS.md, pemilik menjalankan):
- `https://google.com` -> UP dengan info SSL. `https://httpbin.org/status/500` -> DOWN (HTTP_STATUS). `https://httpbin.org/delay/15` timeout 5 dtk -> DOWN (TIMEOUT). `https://domain-yang-tidak-ada.invalid` -> DOWN (DNS). (Kalau httpbin tidak tersedia, pakai layanan serupa.)
- Matikan internet lalu cek manual -> snackbar offline, tidak ada rekaman down.
- Tutup app >= 30 menit -> riwayat bertambah; down dan pulih memicu notifikasi dan muncul di layar Notifikasi.
- Telegram dan Webhook: "Tes kirim" berhasil; token salah menampilkan error jelas.
- Ganti aksen ke biru lalu kustom: seluruh app berubah instan, status tetap berwarna sama. Coba AMOLED dan Light.
- Ekspor CSV dan buka di aplikasi lain.
- Rotasi layar saat mengisi form tidak menghapus isian.

---

## 17. Struktur Docs

```
docs/
├── PRD.md                  // dokumen ini
├── PROGRESS.md             // dibuat dan diperbarui agent
└── design/                 // screenshot desain Stitch, satu file per layar
    ├── 01-splash-dark.png
    ├── 02-home-dark.png  / 02-home-amoled.png / 02-home-light.png
    ├── 03-tambah-monitor-dark.png ...
    └── ...                 // pola: NN-nama-layar-(dark|amoled|light).png
```
Agent membaca screenshot yang relevan sebelum mengerjakan tiap layar (§0 poin 9).

---

## 18. Di Luar Scope v1 (Tier 3) dan Alasannya

| Fitur di desain | Kenapa tidak dibangun | Jalan ke depan |
|---|---|---|
| Traffic Analysis (live stream request, Manusia/Bot/AI, top IP, globe asal pengunjung) | Data ini hanya ada di sisi **server target** (log, CDN, atau WAF). Dari HP, app hanya bisa mengecek dari luar | PRD terpisah: integrasi **satu provider** (mis. Cloudflare) lewat API token baca-saja; rincian klasifikasi bot/AI tergantung paket provider |
| Server Security & WAF (Under Attack, Blokir AI, GeoIP block), Log Serangan, Integrasi Keamanan | Butuh kredensial dan hak tulis ke provider (Cloudflare, AWS WAF, Sucuri) atau agen di server (Fail2ban). Risiko keamanan tinggi bila token disimpan di HP | Sama seperti di atas, dengan pertimbangan keamanan khusus |
| Grafik CPU load PC rumah | Dari luar hanya bisa tahu online atau offline. CPU butuh agen yang berjalan di PC | "UpWatch Agent" (program kecil di PC) |
| Saluran peringatan Email | Butuh SMTP atau layanan backend | Webhook ke layanan email milik user |
| Kartu "Traffic, GeoIP & Bot/AI" di Statistik | Bergantung pada Traffic Analysis | Ikut PRD terpisah |

Screenshot layar-layar ini boleh tetap disimpan sebagai referensi, tetapi **jangan dibangun**.

---

## 19. Fase Pengerjaan dan Definition of Done

| Fase | Isi | Selesai jika |
|---|---|---|
| 1. Fondasi + design system | Version catalog, dependensi, Hilt, manifest, network security config, token warna 3 tema (§10.2), font, kit komponen dasar (Badge, Button, Card, Tab, IconTile), `AppTheme` + `LocalStatusColors`, bottom nav 4 tab dengan layar placeholder, `PROGRESS.md` | Build sukses; 4 tab tampil di Dark, AMOLED, Light |
| 2. Data layer | Semua entity §6 (termasuk Group dan AlertEvent), DAO, Database (schema diekspor), DataStore, `SecretStore`, model domain, seed grup default, modul DI | Build sukses; seed grup berjalan |
| 3. Check engine | `HttpChecker`, `TcpChecker`, `SslInfoReader`, `CheckRunner`, `StatusEvaluator`, klasifikasi error | Unit test §16 untuk evaluator, checker, dan hitung SSL lulus |
| 4. Domain + ViewModel + demo | Repository lengkap (CRUD, rekam hasil, insiden, AlertEvent, agregasi, downsample), `GroupRepository`, `DemoDataSeeder`, ViewModel Home | Test uptime/downsample lulus; data demo bisa dibuat |
| 5. UI Home | Layar §10.4-A, komponen (StatCard, MonitorCard, Banner, dll), empty/loading/error | Preview tiga tema rapi; Home menampilkan data demo; filter, refresh, swipe jalan |
| 6. Grup + Tambah/Ubah | §10.4-B, C, E | CRUD monitor dan grup berfungsi dengan data nyata; validasi dan "Tes Sekarang" jalan |
| 7. Detail Monitor | §10.4-F: tiga template, grafik, uptime strip, timeline, kartu SSL | Tiap template tampil benar dengan data demo; range selector jalan |
| 8. Statistik | §10.4-I | Semua chart tampil dengan data demo |
| 9. Background + Notifikasi | `CheckWorker`, scheduler, channel, izin, feed Notifikasi (§10.4-D, §9.4), deep link, group notifikasi, kartu baterai | Worker terjadwal; down/pulih/SSL masuk feed dan notifikasi; tidak ada duplikat |
| 10. Pengaturan + Tema & Warna | Hub §10.4-J, **Tema & Warna lengkap (§11)**, Interval Default, Tentang, Live mode, retensi | Ganti mode, AMOLED, aksen preset dan kustom, warna status berlaku instan dan bertahan setelah restart |
| 11. Saluran + Ekspor | Layar Saluran Peringatan, Telegram, Webhook, `AlertDispatcher`, ekspor CSV/JSON | "Tes kirim" sukses; ekspor terbuka di aplikasi lain |
| 12. Alat | Cek DNS (T1); lalu Traceroute dan Cek Status Global (T2) bila Tier 1 stabil | DNS bekerja; fitur T2 gagal dengan anggun dan tersembunyi bila tak tersedia |
| 13. Splash + Pembaruan + Polish | Splash, modal Pembaruan (T2), animasi §10.5, state, aksesibilitas, ikon adaptif, audit konsistensi dengan `docs/design/` | Tampilan konsisten di tiga tema, tanpa string/warna hardcode |
| 14. QA + debug APK | Test lengkap, lint bersih, checklist manual §16, tabel FR vs status, README | Semua perintah §16 lulus; debug APK terbuat |

---

## 20. Risiko dan Mitigasi

| Risiko | Mitigasi |
|---|---|
| Worker dimatikan OEM | Kartu panduan baterai, "Terakhir dicek" selalu terlihat, Live mode |
| Interval minimum 15 menit | Dijelaskan di UI; retry 3x per check untuk konfirmasi kegagalan |
| Scope melebar (desain jauh lebih besar dari fitur realistis) | Tier 1/2/3 (§2, §18); agent dilarang membangun Tier 3 |
| Fitur T2 bergantung pihak ketiga | Antarmuka provider, gagal anggun, disembunyikan bila tak tersedia |
| API Vico berubah | Baca dokumentasi; fallback Canvas |
| Kebocoran rahasia (token Telegram/Webhook) | Keystore, tidak di-log, tidak di-ekspor |
| Aksen buruk merusak keterbacaan | Penjaga kontras otomatis (§11.5) |
| DB membesar | Retensi harian + downsample |

---

## 21. Tambahan Rilis v1.3 (31 Des 2026)

Perubahan berikut melengkapi PRD v2 tanpa mengubah batasan "jujur soal data" (tanpa data palsu di build rilis):

- **Interval berdetik:** nilai kanonik interval monitor dan interval default adalah detik (1..86400), dengan migrasi Room v3 yang mengisi `intervalSeconds` dari `intervalMinutes * 60`. Input kustom menerima 1 detik; preset default tetap 1/5/15/30 menit. Worker memakai toleransi `min(60 detik, interval)`; monitor berinterval < 15 menit (batas minimum WorkManager) dicek oleh ticker foreground saat aplikasi aktif.
- **Ikon monitor kustom:** gambar dari galeri/file manager disalin dan diperkecil (maks. 256 px, JPEG) ke penyimpanan aplikasi; ikon bawaan tetap tersedia.
- **Riwayat cek:** detail monitor menampilkan maksimal 15 cek terbaru; seluruh riwayat tetap tersimpan di database dan ikut ekspor.
- **Cek Link Website:** pilihan contoh/preset dihapus. Cek Status Website yang dibuka dari detail monitor otomatis mengecek target monitor; dari Home/Notifikasi layar mulai kosong dan idle.
- **Cek DNS:** resolver bawaan diperluas (Cloudflare, Google DNS, Quad9, AdGuard DNS, DNS0.EU, Mullvad DNS; dua aktif default) dan pengguna bisa mengelola resolver aktif serta menambah resolver manual (nama, alamat opsional, endpoint DoH JSON `https://`) yang diuji sebelum disimpan. Maksimal 6 resolver aktif, minimal 1.
- **Keamanan Server:** konfigurasi menyimpan daftar provider yang pernah terhubung (`connectedProviders`) hanya setelah uji koneksi nyata berhasil. Tanpa provider terhubung (dan di luar mode demo), aksi Under Attack, pemblokiran AI, dan pemblokiran negara dinonaktifkan; mengubah zone/token menghapus status terhubung.
- **Notifikasi:** channel berversi dengan suara kustom `res/raw/upwatch_notify.wav`, prioritas HIGH untuk heads-up, dan toggle Tembus Jangan Ganggu (butuh `ACCESS_NOTIFICATION_POLICY`, hanya berlaku pada mode Prioritas). Riwayat peringatan bisa dihapus semua; "Tandai dibaca" hanya menampilkan toast singkat saat berhasil, dan tidak ada pesan permanen "Semua notifikasi sudah dibaca".
- **Tampilan:** Tema & Warna sesuai Stitch dengan pemilih HSV/hex, swatch tersimpan (maks. 5), kartu warna status, 5 latar prosedural, 5 ikon launcher via `activity-alias`, dan toggle "Kurangi efek visual".
- **Navigasi & loading:** 4 tab (Home, Grup, Statistik, Pengaturan) dalam `HorizontalPager` dengan pill kaca melayang (port minimal MaterialGlass, AGSL API 34+, fallback solid API 26-33), transisi fade+slide NavHost, dan skeleton loading yang menghormati "Kurangi efek visual".

**Izin:** `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, dan `ACCESS_NOTIFICATION_POLICY` (opsional).
