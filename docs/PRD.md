# PRD — UpWatch v2 (Redesign)

> Versi 2.1. **Menggantikan PRD v1 dan merevisi PRD v2.0.** Simpan file ini sebagai `docs/PRD.md`.
> Referensi visual: project Google Stitch remote `projects/17702973254308658642` (diperbarui 30 Desember 2026: 52 layar = 26 pasang dark/light; snapshot lokal `stitch_upwatch_project/` tertinggal di 29 Desember) dan screenshot di `docs/design/`. Stitch terbaru adalah sumber kebenaran visual; status keselarasan tiap layar dicatat di `docs/PROGRESS.md`.
> Dokumen ini adalah sumber kebenaran utama untuk AI coding agent (OpenCode).

---

## 0. Aturan Kerja untuk Agent (WAJIB DIBACA)

1. Baca seluruh dokumen ini sebelum menulis kode.
2. Kerjakan per **fase** (§19). Satu fase per prompt. Jangan lompat fase, jangan menggabungkan fase.
3. Setelah tiap fase: jalankan verifikasi (§16), update `docs/PROGRESS.md` (selesai, asumsi, TODO, skill yang dipakai), lalu siapkan pesan commit yang jelas.
4. Kalau ada hal ambigu: ambil asumsi paling masuk akal, catat di `docs/PROGRESS.md`, lanjut kerja. Berhenti bertanya hanya kalau benar-benar buntu.
5. **Seluruh layar di project Stitch terbaru adalah target.** Build v2 sebelumnya memakai snapshot lokal 29 Desember dan melewatkan desain ulang 30 Desember untuk layar 01–44 serta 4 Flying Card (Tentang, Ekspor Data, Interval Default, Pembaruan Aplikasi). Sebelum menyatakan sebuah layar selesai, bandingkan dengan HTML project remote terbaru dan catat sisa selisihnya di `docs/PROGRESS.md`. Item yang benar-benar di luar scope hanya yang tercantum di §18.
6. Versi library: gunakan versi **stabil terbaru** (hindari alpha/beta/rc kecuali tidak ada pilihan lain), kelola lewat `gradle/libs.versions.toml`. **Jangan menebak API library atau API pihak ketiga**: baca dokumentasi resminya. Kalau build gagal, cari akar masalah, jangan tambal asal.
7. Pemilik project **pemula di Kotlin/Android**:
   - Nama class/fungsi/variabel pakai bahasa Inggris.
   - **Komentar kode bahasa Indonesia santai**, jelasin *kenapa*, bukan cuma *apa*. Tiap class diawali KDoc 1-3 baris. Baris tricky (coroutine, Flow, Room, WorkManager, state Compose) diberi komentar per blok.
   - Tiap fase ditutup dengan bagian **"Yang perlu lo pahami"** (maks 10 baris, pakai analogi).
8. **Skill di OpenCode**: sebelum fase UI/chart (5, 6, 7, 8, 10, 13), tampilkan daftar skill yang tersedia, load semua yang relevan (frontend/UI design, Jetpack Compose, data visualization, animasi, aksesibilitas), terapkan, dan catat di `PROGRESS.md`. Kalau skill bertentangan dengan PRD: fungsi dan semantik status (§8) menang; detail visual boleh dioptimalkan, **selama tetap sesuai screenshot di `docs/design/`**.
9. **Desain adalah acuan visual.** Sebelum mengerjakan sebuah layar, buka HTML/PNG Stitch terbaru dari project remote (bukan hanya snapshot lokal `stitch_upwatch_project/`) dan screenshot di `docs/design/`. Ikuti tata letak, hierarki, gaya, dan intent navigasi Stitch. **Jangan pernah membuat data atau logika palsu di build rilis** (mis. statistik trafik karangan, angka keamanan karangan, node probe palsu): data contoh hanya lewat "Isi data demo" di build debug; build rilis menampilkan state kosong/jujur sampai penyedia terhubung.
10. Tiap composable dan layar **wajib punya `@Preview`**, minimal dark dan light (dan AMOLED untuk komponen kunci), dengan data palsu.
11. Semua teks UI berbahasa Indonesia (v2 memakai string inline di composable; `strings.xml` untuk nama aplikasi, channel notifikasi, dan label sistem). **Tidak ada warna hardcode di composable**: semua lewat tema (§11).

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

## 2. Scope: Tier 1, Tier 2, dan Layar Keamanan & Trafik

| Kelompok | Arti | Status |
|---|---|---|
| **Tier 1** | Murni lokal, bisa dihasilkan sendiri oleh app | Wajib |
| **Tier 2** | Eksperimental atau bergantung layanan pihak ketiga | Wajib ada; gagal dengan anggun dan disembunyikan kalau tidak tersedia |
| **Keamanan & Trafik** (dulu "Tier 3") | Layar Stitch yang butuh kredensial/API penyedia keamanan | **Dibangun** (fase 15); data contoh hanya di build debug |

### Tier 1 (dibangun)
Splash, Home (Semua Monitor), Tambah/Ubah Monitor, Notifikasi (feed), Grup (overview + detail), Detail Monitor (3 template: Website/API, Router, Perangkat Rumah), info SSL (masa berlaku + penerbit), Statistik (distribusi status, uptime per monitor, heatmap), Pengaturan (hub), Tema & Warna, Saluran Peringatan (Push, Telegram, Webhook), Interval Default, Ekspor Data (CSV/JSON), Tentang, alat **Cek DNS** (lewat DNS-over-HTTPS).

### Tier 2 (dibangun)
- **Traceroute**: eksperimental, tergantung ROM/perangkat (§13.2).
- **Cek Status Global** ("Down untuk semua orang"): butuh layanan probe pihak ketiga (§13.3).
- **Pembaruan Aplikasi**: cek rilis terbaru lewat GitHub Releases (§14.5).

### Keamanan & Trafik (dibangun, fase 15)
Empat layar Stitch yang dulu dikecualikan sekarang wajib ada:
- **Integrasi Keamanan (`integrasi_keamanan`)**: pilih penyedia (Cloudflare, AWS WAF, Sucuri, Fail2ban), kredensial API per penyedia (zone + token; token di `SecretStore`), uji koneksi, toggle Peringatan DDoS, Peringatan Brute-Force, Auto Under Attack Mode, Blokir Akses AI & Scraper, serta aturan IP manual & allowlist (validasi IPv4/CIDR).
- **Keamanan Server (`keamanan_server?host=`)**: tab penyedia, status koneksi + waktu sinkron, kartu perlindungan 24 jam dengan toggle Under Attack & Blokir AI, 2×2 metrik, grafik Aktivitas Serangan (24J), daftar jenis ancaman, blokir negara (GeoIP) dengan siklus Izinkan → Tantangan → Diblokir, log ringkas, tombol "Tarik Data Keamanan".
- **Analisis Trafik (`analisis_trafik?host=`)**: rentang 1J/24J/7H/30H, total permintaan + komposisi Manusia/Bot/AI, monitor langsung (RPS, koneksi aktif, grafik, telemetri rata-rata/puncak/latensi, stream request), klasifikasi pengunjung (dengan status DIBLOKIR untuk AI), globe sebaran asal pengunjung, negara asal IP, deteksi pengunjung terbaru, tombol Blokir Akses AI / Buka Blokir.
- **Log Serangan (`log_serangan?host=`)**: ringkasan 24 jam (Total/Diblokir/Tantangan), pencarian IP/negara/ASN/endpoint, filter Semua/DDoS/Brute/WAF/Bot, daftar kejadian dengan badge, ekspor CSV/JSON via SAF, tombol "Tarik Log Terbaru".

**Aturan data & kejujuran:**
- Satu-satunya panggilan jaringan nyata: uji koneksi Cloudflare `GET https://api.cloudflare.com/client/v4/zones/{zoneId}` dengan Bearer token (baca-saja). Penyedia lain dan aksi mitigasi/tulis belum didukung dan harus dilaporkan jujur di UI.
- Dataset contoh (snapshot 4 penyedia, log, trafik, globe, GeoIP) hanya muncul saat data demo aktif (`DemoDataController.securityDemoActive`, hanya diisi oleh "Isi data demo" build debug).
- Tanpa data demo: layar keamanan menampilkan state kosong/jujur ("Belum terhubung", metrik/grafik/log kosong), tetapi kontrol yang tersimpan lokal (toggle mitigasi, aturan GeoIP, blokir AI, aturan IP) tetap berfungsi.
- Status "Blokir Akses AI" dipakai bersama oleh semua layar lewat `SecurityConfig.blockAiScrapers`.

### Non-goals umum
Backend/akun/sinkronisasi cloud, crowd-sourced report, iOS, ICMP ping (butuh root; pakai TCP connect sebagai pengganti), rilis Play Store. Item desain yang tetap tidak dibangun ada di §18.

---

## 3. Peta Layar

Bottom navigation 4 tab: **Home, Grup, Statistik, Pengaturan**. Notifikasi dibuka lewat ikon lonceng (dengan penanda jumlah belum dibaca).

| Route (v2) | Layar | Kelompok |
|---|---|---|
| `splash` | Splash | 1 |
| `home` | Semua Monitor (tab) | 1 |
| `notifications` | Notifikasi | 1 |
| `monitor_add?groupId=&target=&kind=` | Tambah Monitor | 1 |
| `monitor_edit/{monitorId}?groupId=&target=&kind=` | Ubah Monitor | 1 |
| `groups` | Grup (tab) | 1 |
| `group/{groupId}` | Detail Grup | 1 |
| `detail/{monitorId}` | Detail Monitor (template menurut `deviceKind`) | 1 |
| `dns?host=` | Cek DNS & Resolusi | 1 |
| `traceroute?host=` | Diagnostik Jalur & Traceroute | 2 |
| `global` | Cek Status Global (daftar + input host) | 2 |
| `integrasi_keamanan` | Integrasi Keamanan (WAF) | Keamanan |
| `keamanan_server?host=` | Keamanan Server | Keamanan |
| `analisis_trafik?host=` | Analisis Trafik | Keamanan |
| `log_serangan?host=` | Log Serangan | Keamanan |
| `stats` | Statistik (tab) | 1 |
| `settings` | Pengaturan (tab) | 1 |
| `theme` | Tema & Warna | 1 |
| `channels` | Saluran Peringatan | 1 |
| modal | Interval Default | 1 |
| modal | Ekspor Data | 1 |
| modal | Tentang / Pembaruan Aplikasi | 1 / 2 |

Intent navigasi keamanan mengikuti Stitch:
- **Settings → "Keamanan & WAF"** membuka `integrasi_keamanan` (back kembali ke Settings). Saluran Peringatan tetap bisa dicapai dari layar Notifikasi dan bagian "Pengaturan lanjutan" di Settings.
- **Detail Monitor → "Alat Diagnostik" → "Keamanan Server"** membuka `keamanan_server?host=<host monitor>`.
- `keamanan_server`: ikon tune → `integrasi_keamanan`; "Lihat Semua" → `log_serangan?host=`; baris "AI Scraper & LLM" dan "N dibatasi · Peta" → `analisis_trafik?host=`; back → layar sebelumnya.
- `analisis_trafik`: ikon perisai → `keamanan_server?host=`; "Lihat Log" → `log_serangan?host=`.
- `log_serangan`: ikon tune → `integrasi_keamanan`.

Route string sederhana; argumen `host` di-encode dengan `Uri.encode`. Detail isi tiap layar ada di §10.4.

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
- Keamanan: `securityConfig` disimpan sebagai JSON (`SecurityConfigJson` di DataStore, key `security_config`): `provider` (default CLOUDFLARE), `zones` (Map penyedia → zone/ARN/endpoint), `ddosAlert` (true), `bruteForceAlert` (true), `underAttackMode` (false), `blockAiScrapers` (false), `ipRules` (null = belum pernah diatur; list kosong = sengaja dikosongkan; tiap aturan `cidr`, `action` BLOCK/ALLOW, `note`), `geoRules` (kode negara → ALLOW/CHALLENGE/BLOCK). Data rusak jatuh ke default.
- Token/secret penyedia keamanan **tidak** disimpan di DataStore, melainkan di `SecretStore` dengan key `security_token_<provider>` (mis. `security_token_cloudflare` = `SecretStore.CLOUDFLARE_API_TOKEN`).
- Flag demo keamanan: `demo_data` DataStore key `security_demo_active` (false). Diisi true saat "Isi data demo", direset false saat "Hapus data demo".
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
- **FR-10 Statistik (P1, T1).** §10.4-I (kartu Traffic/GeoIP/Bot/AI tidak ada di layar Statistik; datanya ada di layar Analisis Trafik).
- **FR-11 Pause/Resume (P0, T1).**
- **FR-12 Pengaturan hub (P0, T1).** §10.4-J.
- **FR-13 Retensi data (P0, T1).** Hapus CheckResult, Incident selesai, dan AlertEvent lebih tua dari `retentionDays`; maksimal sekali sehari di worker.
- **FR-14 Data demo (P0, debug saja).** Pengaturan (hanya `BuildConfig.DEBUG`): isi/hapus data demo: 6 monitor (sesuai desain Stitch) tersebar di 3 grup default dan 3 jenis perangkat, riwayat 7 hari realistis, beberapa insiden, satu DEGRADED, satu DOWN, satu dijeda, alert event. "Isi data demo" juga mereset `securityConfig` ke default dan menyalakan flag demo keamanan (`securityDemoActive = true`) sehingga dataset keamanan/trafik Stitch tampil; "Hapus data demo" mereset `securityConfig`, menghapus semua token keamanan di `SecretStore`, dan mematikan flag tersebut. Build rilis: `DemoDataController` no-op, `securityDemoActive` selalu false.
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
- **FR-27 Integrasi Keamanan (P0, Keamanan).** §10.4-L. Pilih penyedia, isi kredensial, uji koneksi (Cloudflare nyata; penyedia lain pesan belum didukung), toggle mitigasi, kelola aturan IP (validasi IPv4/CIDR prefix 0–32, error spesifik), simpan konfigurasi + token (ke `SecretStore`). Fase simpan: `Simpan Konfigurasi` → `Menyimpan...` → `Konfigurasi Tersimpan` → kembali idle. *Acceptance:* konfigurasi bertahan setelah app ditutup; token tidak pernah muncul di log/ekspor.
- **FR-28 Keamanan Server (P0, Keamanan).** §10.4-M. Tab 4 penyedia, ringkasan mitigasi 24 jam, metrik, grafik serangan, vektor ancaman, GeoIP (siklus Izinkan → Tantangan → Diblokir), log ringkas, tarik data. Data metrik/grafik/log hanya saat demo; tanpa demo tampil state "Belum Terhubung" + toggle Under Attack/Blokir AI dan kontrol GeoIP tetap aktif. Ikon tune → Integrasi Keamanan.
- **FR-29 Analisis Trafik (P0, Keamanan).** §10.4-N. Rentang 1J/24J/7H/30H, total permintaan + komposisi Manusia/Bot/AI, monitor langsung (ticker 1,5 dtk saat demo), klasifikasi pengunjung, globe sebaran asal (proyeksi ortografis drag + rotasi otomatis), negara asal IP, deteksi terbaru, tombol Blokir Akses AI ↔ "Akses AI Diblokir · Buka Blokir". Status blokir AI persisten dan sinkron dengan layar keamanan lain. Tanpa demo: state kosong jujur + kontrol rentang & toggle AI tetap ada.
- **FR-30 Log Serangan (P0, Keamanan).** §10.4-O. Ringkasan 24 jam, pencarian lintas field (IP, negara, judul, badge, detail, meta, waktu), filter kategori, daftar kejadian, badge status, ekspor CSV/JSON lewat SAF (`CreateDocument`, isi dari `AttackLogExport`), tarik log (demo: "Menarik log dari ..." → "Log Diperbarui"). Tanpa demo: daftar kosong dengan panduan ke Integrasi Keamanan.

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
- **Tanpa**: glow, neon, gradient dekoratif, bayangan tebal, titik status berpendar, animasi denyut. Prinsipnya: **tenang saat sehat, tegas saat bermasalah**. Status selalu berupa **label teks + ikon**, tidak pernah hanya warna. Pengecualian: permukaan kaca `GlassSurface` (tint tipis, rim/kilau, blur backdrop) mengikuti `docs/DESIGN-GLASS.md`; aturan itu menggantikan larangan gradien khusus untuk permukaan kaca.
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

### 10.3 Kit komponen (`ui/v2/kit`, dipakai ulang di semua layar v2)
`V2Card`, `PrimaryButton`, `SecondaryButton`, `IconBoxButton`, `GhostIconButton`, `IconTile`, `BackTopBar`, `V2Divider`, `SectionLabel`, `RangeTabs`, `FilterPill`, `ChoicePill`, `AccentSegmented`, `V2Switch`, `OutlineBadge`, `ToggleRow`, `SettingRow`, `StatCard`, `InfoNote`, `V2TextField`, `V2ListCard`, `V2Modal`/`ConfirmDialog`, `V2DropdownMenu`, plus chart & globe keamanan (`ui/v2/kit/V2SecurityCharts.kt`, §12) dan helper UI keamanan (`ui/v2/kit/V2SecurityUi.kt`: gaya teks mono, warna tone, ikon log, tombol kecil/tautan 48dp). v1 `ui/components` tetap terkompilasi tetapi tidak direferensikan layar v2.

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
- **Template Website/API:** grafik respons, uptime strip, statistik (Uptime, Rata-rata, Min/Maks, P95), **kartu SSL** (berlaku sampai, sisa hari, penerbit, status; §8.6), baris tautan alat (kartu "Alat Diagnostik"): Cek DNS (T1), Keamanan Server (Keamanan), Traceroute (T2), Status Global (T2) — masing-masing membuka alat dengan host monitor terisi (tautan T2 disembunyikan bila fiturnya tidak tersedia), daftar insiden, riwayat check terbaru.
- **Template Router/Jaringan:** grafik **Latensi (TCP)** + kartu min/rata-rata/maks dan persen gagal, kartu info perangkat dan jalur (host, port, grup, interval, RTT terakhir, tautan Traceroute T2), riwayat check ("riwayat ping").
- **Template Perangkat Rumah:** **timeline Online/Offline** (blok per bucket waktu), uptime %, kartu info perangkat (host, port, grup, interval), riwayat status daya/online (dari hasil check). **Tidak ada grafik CPU** (di luar scope, §18).

**G. Alat Diagnostik**
- **Cek DNS** (T1): input host, tombol "Cek"; hasil per resolver (Cloudflare, Google), tipe record A/AAAA/CNAME/MX/NS/TXT, TTL, waktu respons; penanda "Hasil berbeda antar resolver". Spesifikasi §13.1.
- **Traceroute** (T2): daftar hop vertikal (nomor, IP, RTT dengan bar tipis, "*" untuk timeout), progres, tombol Batal, label "Eksperimental". §13.2.
- **Cek Status Global** (T2): input host, daftar hasil per lokasi probe (kode negara/kota, status, ms), kartu kesimpulan ("Down untuk semua orang", "Gangguan regional", atau "Normal dari luar, masalahnya mungkin di jaringan kamu"), sumber data ditampilkan. §13.3.

**H. Splash dan Pembaruan**
- Splash: wordmark UpWatch di atas background tema, transisi halus ke Home. Modal Pembaruan Aplikasi (T2): versi baru, catatan rilis, tombol "Unduh" dan "Nanti".

**I. Statistik**
- `RangeSelector` (24J/7H/30H). Kartu ringkas: Uptime keseluruhan, Total insiden, Rata-rata respons, Downtime terlama. Donut distribusi status (Normal/Lambat/Down/Dijeda), bar horizontal uptime per monitor (terendah dulu), heatmap 7x24 kegagalan, ranking "3 paling lambat" dan "3 paling sering down". **Tidak ada** kartu Traffic/GeoIP/Bot (datanya ada di layar Analisis Trafik).

**J. Pengaturan (hub)** — desain terbaru 07/14
Tiga grup baris (ikon tile, judul, subjudul, chevron/toggle) + footer "Build by Skyvee Tech":
- **Tampilan:** Tema & Warna (subjudul "Gelap (AMOLED) · Aksen Merah", swatch kotak aksen 20dp di kanan), Bahasa & Paket Bahasa (badge "ID", akordeon kartu bahasa; hanya Bahasa Indonesia terpasang — sumber kebenaran build ini — sedangkan English (US) dan 日本語 berstatus "Tersedia" dengan tombol Unduh yang menampilkan pesan jujur belum tersedia).
- **Notifikasi & Pengecekan:** toggle Notifikasi Push (subjudul "Saat monitor DOWN atau pulih"; menulis keempat flag Down/Pulih/Lambat/SSL sekaligus), Interval Default (subjudul dari nilai tersimpan), Keamanan & WAF (subjudul "Cloudflare, AWS WAF, Sucuri", ikon perisai `statusNormal` → `integrasi_keamanan`).
- **Data & Aplikasi:** Ekspor Data (modal Flying Card), Periksa Pembaruan (subjudul dinamis; cek manual membuka modal bila ada versi baru, atau snackbar jujur "sudah versi terbaru"/"belum dikonfigurasi"), Saran & Dukungan (belum ada backend; snackbar jujur), Tentang UpWatch (modal Flying Card).
- Fitur v2 lain yang tidak muncul di desain terbaru (Saluran Peringatan, toggle per jenis Down/Pulih/Lambat/SSL, Live mode, kartu baterai "Biar cek tetap jalan", Retensi riwayat, Hapus semua riwayat) tetap tersedia di bagian lipat "Pengaturan lanjutan" (tertutup secara default). Isi/Hapus data demo hanya di build debug.

**K. Layar pengaturan lainnya**
- **Tema & Warna:** §11.
- **Saluran Peringatan:** kartu per saluran dengan toggle dan status: Push (status izin + tombol buka pengaturan sistem), Telegram (token bot, chat ID, "Tes kirim"), Webhook (URL, header opsional, "Tes kirim"). Rahasia ditampilkan tersamar. Email **tidak ditampilkan** (di luar scope, §18).
- **Interval Default (modal Flying Card 33/37):** tab Preset | Kustom. Preset 1/5/15/30 menit dengan deskripsi masing-masing; kustom berisi nilai 1–1440 dan unit Dtk/Mnt/Jam, disimpan sebagai menit (detik dibulatkan ke atas), estimasi "N unit · Mx/hari", tombol Simpan nonaktif + pesan error bila melebihi 1.440 menit, catatan batas WorkManager minimum 15 menit.
- **Ekspor Data (modal Flying Card 32/36):** pilih format JSON ("Struktur lengkap") atau CSV ("Spreadsheet tabel"), rentang tetap 30 hari terakhir, panel "CAKUPAN DATA" berisi estimasi ukuran (~KB/MB) + "N Monitor & Riwayat 30H" + baris cakupan sesuai format, tombol "Ekspor JSON/CSV" membuka SAF, lalu berubah "Tersimpan!" ±1,2 detik dan modal tertutup (§14.4).
- **Tentang UpWatch (modal Flying Card 31/35):** ikon heartbeat, wordmark, `v<versi> · Build <code>`, deskripsi singkat, grid 2 kolom (Pengembang "Skyvee Tech", Lisensi, Mesin Cek "HTTP · TCP · DNS" — bukan ICMP karena belum didukung, Pembaruan dari `lastUpdateTime` paket), tombol "Catatan Rilis" dan "Privasi" membuka subhalaman di dalam modal, tombol "Tutup".
- **Pembaruan Aplikasi (modal Flying Card 34/38):** badge "Baru", `v<versi> · <ukuran>`, deskripsi, panel "YANG BARU DI v<versi>" dari `releaseNotes` (catatan rilis nyata; tanpa panel progres unduh/instalasi palsu), tombol "Nanti Saja" dan "Unduh" yang membuka halaman rilis di browser (§14.5).

**L. Integrasi Keamanan (WAF)** — route `integrasi_keamanan`
- Top bar: back, judul "Integrasi Keamanan", subtitle "API Cloudflare, WAF & Peringatan".
- **PENYEDIA KEAMANAN:** grid 2×2 kartu penyedia (Cloudflare, AWS WAF, Sucuri, Fail2ban). Kartu terpilih ber-border `onSurface` + ikon centang; tidak terpilih ikon radio kosong. Isi: nama penyedia + label status singkat (mis. "Terhubung", "Siap diuji", "Agen aktif", "Belum diatur").
- **KREDENSIAL API:** kartu berisi 2 field mono sesuai penyedia (`zoneLabel`/`zonePlaceholder` dan `tokenLabel`/`tokenPlaceholder`), lalu baris status berwarna (`NEUTRAL`/`NORMAL`/`SLOW`/`DOWN`) + tombol "Uji Koneksi" (target 48dp).
- **PERINGATAN & MITIGASI OTOMATIS:** kartu berisi 4 `ToggleRow` + divider: "Peringatan Serangan DDoS" ("Picu jika > 5.000 req/mnt"), "Peringatan Brute-Force" ("Picu jika > 20 gagal login/mnt"), "Auto Under Attack Mode" ("Aktifkan tantangan JS otomatis"), "Blokir Akses AI & Scraper" ("Blokir GPTBot, ClaudeBot, CCBot (WAF)").
- **ATURAN IP MANUAL & ALLOWLIST** + jumlah "N aturan": segmented 2 kolom "Blokir IP | Allowlist" (tinggi 48dp), baris input mono + tombol "Tambah", pesan error validasi inline, lalu daftar aturan (label "Diblokir" merah / "Allowlist" hijau + CIDR mono, catatan muted, tombol hapus 48dp). Kosong: "Belum ada aturan IP."
- Footer sticky: tombol primer "Simpan Konfigurasi" → "Menyimpan..." → "Konfigurasi Tersimpan" → idle; nonaktif saat menguji/menyimpan.
- Perilaku: pilih penyedia mengganti field kredensial; mengubah kredensial mereset status ke "Belum diuji"; tambah aturan tidak butuh jaringan (tersimpan saat "Simpan Konfigurasi"). Validasi CIDR: IPv4 4 oktet 0–255, prefix 0–32, error spesifik ("Masukkan IP atau CIDR", "Format CIDR tidak valid", "Oktet IP harus 0–255", "Prefix CIDR harus 0–32", dll).
- Uji koneksi: Cloudflare nyata (`GET /client/v4/zones/{zoneId}`, Bearer token read-only, timeout 10 dtk); penyedia lain → "Uji koneksi otomatis baru tersedia untuk Cloudflare". Saat demo: 700 ms → "Terhubung · 38 ms".

**M. Keamanan Server** — route `keamanan_server?host={host}`
- Top bar: back, judul "Keamanan Server", subtitle "<host> · <subtitle penyedia>", aksi ikon tune → Integrasi Keamanan.
- Tab 4 penyedia (segmented 1 baris, tinggi 48dp, label di-ellipsis) + baris status: kiri label koneksi mono (demo: `connectionLabel`; tanpa demo: "Belum terhubung"), kanan waktu sinkron ("Sinkron 1 mnt lalu" saat demo, "Sinkron baru saja" setelah tarik data).
- **Kartu perlindungan:** baris atas ikon perisai + "Terlindungi · Mitigasi Aktif" hijau (atau "Belum Terhubung" muted) + "24J terakhir"; angka besar mono ancaman diblokir + "ancaman diblokir" + rasio mitigasi hijau; divider; baris "Mode Under Attack" + deskripsi (`Aktif · Tantangan JS diterapkan ke semua IP` / `Tantangan JS otomatis saat DDoS`) + switch; divider; baris "Blokir Akses AI & Scraper" + deskripsi (`Aktif · GPTBot, ClaudeBot, CCBot diblokir` / `Dipantau · GPTBot, ClaudeBot, CCBot`) + switch. Tanpa demo: deskripsi "Data mitigasi <penyedia> belum tersedia. Lengkapi kredensial di Integrasi Keamanan lalu tarik data." (kontrol tetap aktif).
- **Metrik 2×2** (demo): Percobaan DDoS (angka besar mono merah + unit), Brute-Force Login (kuning + unit), WAF / Bot Diblokir, Rate Limit (angka mono + unit).
- **Aktivitas Serangan (24J)** (demo): kartu grafik batang dengan legenda "Normal" (`outline`) / "Diblokir" (`statusDown`), label waktu 00.00 / 08.00 / 16.00 / Sekarang.
- **JENIS ANCAMAN TERDETEKSI** (demo): HTTP Flood (DDoS L7) — "/api/v1/search · Puncak 12,4 rb req/dtk", Brute-Force Login — "/auth/login & /wp-login.php", SQLi & Path Traversal — "Aturan OWASP CRS 3.3", AI Scraper & LLM — "GPTBot, ClaudeBot · 62,7 rb req" dengan status "Diblokir" (merah) / "Dipantau" (kuning) mengikuti `blockAiScrapers`; baris AI dapat diketuk → Analisis Trafik.
- **BLOKIR NEGARA (GEOIP):** header + tautan "<n> dibatasi · Peta" → Analisis Trafik; daftar 4 negara (RU, CN, US, ID) dengan judul + detail mono + tombol siklus 48dp: "Izinkan" (netral) → "Tantangan" (kuning) → "Diblokir" (merah, `errorContainer`/`errorBorder`). Kontrol ini selalu tampil & tersimpan lokal walau tanpa demo.
- **LOG SERANGAN & MITIGASI** (demo): header + "Lihat Semua" → Log Serangan; 3 baris log ringkas (ikon tone + label tone + IP mono, subjudul muted, waktu mono). Tanpa demo: "Belum ada log serangan untuk ditampilkan."
- Footer sticky: "Tarik Data Keamanan" (sibuk: "Menarik data dari <penyedia>..."). Demo: 900 ms → "Sinkron baru saja". Nyata: validasi kredensial Cloudflare lewat `SecurityConnectionTester`; kosong → snackbar "Lengkapi kredensial <penyedia> di Integrasi Keamanan".

**N. Analisis Trafik** — route `analisis_trafik?host={host}`
- Top bar: back, judul "Analisis Trafik", subtitle "<host> · GeoIP, Bot & AI", aksi ikon perisai → Keamanan Server.
- Range tabs 1J / 24J / 7H / 30H (default 24J).
- **Kartu total permintaan:** ikon + "Total Permintaan" + "Diperbarui 1 mnt lalu"; angka total besar mono + "<n> IP unik"; bar proporsi horizontal Manusia/Bot/AI; legenda 3 kolom (swatch + label + persen mono).
- **MONITOR LANGSUNG:** RPS besar mono + "req/dtk", "<n> koneksi aktif" hijau; grafik batang live dalam frame `background`/`outline` radius 16 (warna batang per jenis: Manusia `statusNormal`, Bot `statusSlow`, AI `statusDown`); bar telemetri 3 kolom RATA-RATA / PUNCAK / LATENSI (ms hijau); stream 3 baris terbaru: label jenis berwarna ("Manusia"/"Bot"/"AI Bot") + "IP · negara" mono, endpoint mono muted; kanan kode status berwarna + umur. Saat demo ticker 1,5 dtk menggeser bar & stream.
- **KLASIFIKASI PENGUNJUNG:** 3 baris (ikon tile 40dp + judul + deskripsi + jumlah mono): "Pengunjung Manusia" ("Browser & aplikasi seluler", hijau), "Bot & Crawler Web" ("Googlebot, Bingbot, skrip", kuning), "AI Scraper & LLM" ("GPTBot, ClaudeBot, CCBot", merah; label "DIBLOKIR" saat `aiBlocked`).
- **SEBARAN ASAL PENGUNJUNG** + "Global · 10 negara aktif": kartu berisi globe ortografis 240dp (Canvas, drag horizontal, rotasi otomatis tenang, bacaan koordinat "08°N · 95°E"), divider, legenda titik "Manusia" / "Bot" / "AI".
- **NEGARA ASAL IP** + "5 teratas": baris kode negara (tile 28×24 radius 8 mono) + nama + nilai mono; progress bar 6dp; warna tile/bar mengikuti Stitch: ID `onSurface`/`onSurface`, SG `onSurface`/`onSurfaceMuted`, US `statusSlow`/`statusSlow`, DE `onSurface`/`onSurfaceMuted`, NL+ `onSurfaceMuted`/`onSurfaceMuted`.
- **DETEKSI PENGUNJUNG TERBARU** + "Lihat Log" → Log Serangan: 3 baris (ikon tone + label tone + agen mono, asal muted, waktu mono).
- Footer sticky: tombol primer "Blokir Akses AI" (ikon blok) → setelah aktif berubah jadi tombol outline "Akses AI Diblokir · Buka Blokir" (ikon verified_user). Status persisten di `SecurityConfig.blockAiScrapers`.
- Tanpa demo: range tabs tetap aktif, kartu "Belum ada data trafik" + panduan ke Integrasi Keamanan, kontrol footer tetap ada.

**O. Log Serangan** — route `log_serangan?host={host}`
- Top bar: back, judul "Log Serangan", subtitle "<host> · <subtitle penyedia>", aksi ikon tune → Integrasi Keamanan.
- Strip ringkasan 3 kolom (Total (24J), Diblokir merah, Tantangan kuning; nilai "—" tanpa demo).
- Pencarian mono "Cari IP, negara, ASN, atau endpoint..." + 5 tab filter (Semua, DDoS, Brute, WAF, Bot; tinggi 48dp, label 12sp).
- Header "RIWAYAT KEJADIAN" + "<n> kejadian" + tombol kecil "CSV" & "JSON" (48dp, mono). Ekspor lewat SAF `CreateDocument` dengan MIME `text/csv` / `application/json`, saran nama `upwatch-log-<epoch>.csv|json`; isi dari `AttackLogExport.csv/json`; footer "Log CSV/JSON siap diekspor" 1,5 dtk; snackbar "Log <format> tersimpan" / "Gagal menyimpan log <format>".
- Baris kejadian: ikon tone + judul tone + "IP · negara" mono (kanan: badge "Diblokir" `errorContainer`/merah atau badge lain `surfaceContainerHigh`/kuning), detail mono muted, baris bawah meta mono + waktu mono.
- Empty: demo → "Tidak ada log yang cocok"; tanpa demo → "Belum ada log serangan" + panduan ke Integrasi Keamanan.
- Footer: "Tarik Log Terbaru" (sibuk: "Menarik log dari <penyedia>..."). Demo: 700 ms → footer "Log Diperbarui" 1,4 dtk. Filter/pencarian mencakup judul, IP, kode negara, badge, detail, meta, waktu (case-insensitive).

### 10.5 Motion (tenang)
Count-up angka ringkasan, chart draw-in (±600ms), press feedback kartu (scale 0.98), transisi layar <= 300ms, haptic ringan saat cek manual selesai, `animateItem` di daftar. Penanda LIVE statis. **Tanpa** denyut/pulse. Globe keamanan berputar tenang (14°/dtk) dan merespons drag; batang live berganti tanpa animasi berdenyut. Hormati animator duration scale = 0 (matikan animasi dekoratif).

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
| Aktivitas serangan 24 jam (Keamanan Server) | Canvas (`ThreatActivityChart`) | 24 batang; normal `outline`, spike (DDoS) `statusDown` + penanda; label 00.00/08.00/16.00/Sekarang |
| Bar proporsi pengunjung (Analisis Trafik) | Canvas (`TrafficProportionBar`) | 3 segmen proporsional: Manusia `statusNormal`, Bot `statusSlow`, AI `statusDown`; radius penuh |
| Trafik live RPS (Analisis Trafik) | Canvas (`TrafficLiveChart`) | 24 batang RPS; warna per jenis pengunjung (`trafficKindColor`: HUMAN normal, BOT slow, AI down), bukan ambang RPS |
| Globe asal pengunjung (Analisis Trafik) | Canvas (`TrafficGlobe`) + `VisitorGlobe` pure Kotlin | Proyeksi ortografis 240dp (radius 104, pusat 120); titik daratan dari `landPoints`; 10 titik asal berwarna jenis + label kode; drag horizontal, rotasi otomatis 14°/dtk, bacaan koordinat `08°N · 95°E`; proyeksi di belakang globe mengembalikan null |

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
- **Ekspor Log Serangan** (layar Log Serangan): tombol "CSV"/"JSON" membuka SAF `CreateDocument` dengan MIME `text/csv` / `application/json` dan saran nama `upwatch-log-<epoch>.csv|json`; isi dari `AttackLogExport.csv/json` (CSV header `id,kategori,judul,ip,negara,badge,jenis_badge,detail,meta,waktu`; JSON array field `id, category, title, ip, countryCode, badge, badgeKind, detail, meta, time`). Field CSV yang mengandung koma, kutip, atau newline dikutip/di-escape. Ditulis lewat `openOutputStream(uri, "wt")`; sukses/gagal dilaporkan lewat snackbar ("Log CSV tersimpan" / "Gagal menyimpan log CSV"). Ekspor hanya mengikuti filter/pencarian yang sedang tampil dan tidak pernah menyertakan token.

### 14.5 Pembaruan aplikasi (Tier 2)
Cek `releases/latest` GitHub untuk repo yang dikonfigurasi di `BuildConfig` (kosong = belum dikonfigurasi; UI menampilkan pesan jujur). Bandingkan dengan `versionName`. Modal Flying Card "Pembaruan Tersedia" menampilkan versi, ukuran, catatan rilis nyata dari rilis GitHub, tombol "Unduh" (membuka halaman rilis di browser) dan "Nanti Saja". Tidak ada panel progres unduh/instalasi palsu dan tidak ada instalasi otomatis. Cek otomatis maksimal sekali per hari, plus manual lewat baris "Periksa Pembaruan" di Pengaturan (bukan di Tentang). Repo `BuildConfig.UPDATE_REPO` masih placeholder `skyvee-tech/upwatch` sampai backend rilis nyata ditentukan.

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
**Unit test keamanan (wajib):** `SecurityLogicTest` — dataset demo (8 baris log, badge AI mengikuti `aiBlocked`, snapshot 4 penyedia), filter log (kategori + query), validasi IPv4/CIDR dan pesan error, tambah/hapus aturan IP, siklus aturan GeoIP + hitungan pembatasan, `initialWorkingConfig` demo vs non-demo, roundtrip/toleransi data rusak `SecurityConfigJson` (termasuk `ipRules` null vs kosong), ekspor CSV/JSON (`AttackLogExport`), snapshot live awal & `advanceLiveSnapshot` (geser bar/stream, rata-rata, puncak), proyeksi globe `VisitorGlobe` (depan/belakang, normalisasi bujur, format koordinat, daratan). `SettingsStoreTest` — `securityConfig` default, roundtrip, data rusak jatuh ke default. `DemoDataSeederTest` — seed menyalakan flag demo keamanan & mereset konfigurasi tanpa menghapus token; hapus data demo mematikan flag, mereset konfigurasi, dan menghapus semua token keamanan.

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
- **Keamanan (dengan data demo):** isi data demo → Integrasi Keamanan menampilkan 4 penyedia + kredensial contoh; "Uji Koneksi" Cloudflare → "Terhubung · 38 ms"; tambah aturan IP valid ("185.220.101.0/24") dan tidak valid ("999.1.1.1") → error yang jelas; "Simpan Konfigurasi" → "Konfigurasi Tersimpan". Buka Keamanan Server dari Detail Monitor → semua metrik/grafik/GeoIP/log tampil sesuai Stitch (dark, light, AMOLED); siklus GeoIP "Izinkan → Tantangan → Diblokir" bertahan setelah kembali. Di Analisis Trafik, geser globe, ubah rentang 1J/24J/7H/30H, tekan "Blokir Akses AI" → tombol berubah "Akses AI Diblokir · Buka Blokir" dan status "Diblokir"/"DIBLOKIR" ikut berubah di Keamanan Server & Log Serangan. Di Log Serangan, cari "185.220", filter "DDoS", ekspor CSV & JSON lalu buka di aplikasi lain. "Hapus data demo" → keempat layar kembali ke state kosong/jujur ("Belum terhubung", "Belum ada data trafik", "Belum ada log serangan").
- **Keamanan (tanpa data demo / build rilis):** isi Zone ID + API Token Cloudflare asli (read-only) → "Uji Koneksi" berhasil dengan latensi; token salah → "Token ditolak (HTTP 403)"; Zone ID salah format → pesan validasi. Token tidak pernah tampil di log, ekspor, atau DataStore. Penyedia non-Cloudflare menampilkan pesan "Uji koneksi otomatis baru tersedia untuk Cloudflare".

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

## 18. Di Luar Scope Setelah Penambahan Layar Keamanan

Empat layar Stitch yang dulu tercantum di sini — Traffic Analysis (`analisis_trafik`), Server Security & WAF (`keamanan_server`), Log Serangan (`log_serangan`), dan Integrasi Keamanan (`integrasi_keamanan`) — **sudah dibangun** (fase 15, §10.4 L–O). Yang tetap di luar scope:

| Fitur di desain | Kenapa tetap tidak dibangun | Jalan ke depan |
|---|---|---|
| Grafik CPU load PC rumah | Dari luar hanya bisa tahu online atau offline. CPU butuh agen yang berjalan di PC | "UpWatch Agent" (program kecil di PC) |
| Saluran peringatan Email | Butuh SMTP atau layanan backend | Webhook ke layanan email milik user |
| Event "keamanan" di feed notifikasi | Belum ada sumber event keamanan nyata (integrasi masih baca-saja) | Tambahkan saat polling/push event penyedia tersedia |
| Kartu "Traffic, GeoIP & Bot/AI" di Statistik | Data trafik sudah punya layar sendiri (Analisis Trafik); Statistik tetap fokus uptime | Ikut PRD berikutnya bila diminta |
| Penerapan aturan ke penyedia (tulis WAF/GeoIP/aturan IP lewat API) | Token read-only dan risiko keamanan bila app menulis konfigurasi infrastruktur; saat ini konfigurasi disimpan lokal dan aksi hanya disimulasikan di data demo | Integrasi tulis bertahap per penyedia dengan izin eksplisit dan audit |
| Polling/streaming trafik & log nyata dari penyedia | Baru tersedia uji koneksi Cloudflare (`GET zones/{zoneId}`); API log/trafik/AI butuh token dengan izin tambahan dan kuota | Tambahkan klien Cloudflare Analytics/Logpush read-only |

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
| 15. Layar Keamanan & Trafik | Integrasi Keamanan, Keamanan Server, Analisis Trafik, Log Serangan sesuai Stitch; wiring Settings (Integrasi Keamanan) & Detail Monitor (Keamanan Server); `SecurityConnectionTester` Cloudflare read-only; persistensi `securityConfig` + token di `SecretStore`; ekspor log CSV/JSON via SAF; unit test keamanan; revisi PRD §2, §3, §10.4 L–O, §18 | Build, seluruh unit test, dan lint lulus; dengan data demo keempat layar tampil sesuai Stitch (dark/light/AMOLED); tanpa data demo tampil jujur kosong dan uji koneksi Cloudflare nyata berfungsi |

---

## 20. Risiko dan Mitigasi

| Risiko | Mitigasi |
|---|---|
| Worker dimatikan OEM | Kartu panduan baterai, "Terakhir dicek" selalu terlihat, Live mode |
| Interval minimum 15 menit | Dijelaskan di UI; retry 3x per check untuk konfirmasi kegagalan |
| Scope melebar (desain jauh lebih besar dari fitur realistis) | Semua layar Stitch dibangun, tetapi data keamanan/trafik nyata dibatasi pada uji koneksi Cloudflare; sisanya dataset demo (debug) atau state kosong jujur; item tersisa di §18 |
| Data keamanan/trafik tidak nyata di build rilis (belum ada polling/tulis penyedia) | Dinyatakan jujur di UI ("Belum terhubung", "Belum ada data trafik"); konfigurasi lokal tetap persisten; roadmap di §18 |
| Token API penyedia bocor | Token di `SecretStore` (Android Keystore AES-256-GCM), tidak di DataStore/ekspor/log; ekspor log tidak menyertakan rahasia; hapus data demo menghapus semua token |
| Fitur T2 bergantung pihak ketiga | Antarmuka provider, gagal anggun, disembunyikan bila tak tersedia |
| API Vico berubah | Baca dokumentasi; fallback Canvas |
| Kebocoran rahasia (token Telegram/Webhook) | Keystore, tidak di-log, tidak di-ekspor |
| Aksen buruk merusak keterbacaan | Penjaga kontras otomatis (§11.5) |
| DB membesar | Retensi harian + downsample |
