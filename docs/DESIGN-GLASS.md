# Desain Liquid Glass UpWatch (Android 12+ / API 31+)

Status: berlaku 1 Januari 2027. Dokumen ini **menggantikan aturan PRD §10.1 "tanpa gradient" khusus untuk permukaan kaca**. Aturan lain (kontras, status = label + ikon, token warna) tetap berlaku.

## Ringkasan keputusan

- **AGSL/refraksi API 33+ dihapus dari v1.** `GlassPill.kt` (shader `RuntimeShader`, `RenderEffect`, `GraphicsLayer` backdrop) dihapus. Alasan: tidak bisa diuji di perangkat Android 12 pemilik, menambah biaya GPU, dan tidak konsisten dengan target API 31.
- **Blur backdrop aktif mulai API 31** memakai **Haze 2.3.0** (`dev.chrisbanes.haze:haze` + `haze-blur`).
- **Satu komponen permukaan**: `GlassSurface.kt` dengan dua level, `Glass` dan `Solid`.
- **Satu sumber backdrop**: `HazeState` di `V2NavApp`, dipasang pada lapisan latar (`AppBackground`) sebagai sibling di belakang konten. Semua permukaan kaca men-sample sumber yang sama.
- **Latar Polos menonaktifkan kaca**: `Glass` turun ke `Solid`.

## Kenapa Haze cocok

- Haze 2.x menyediakan `Modifier.hazeBlur(HazeInput.Sources(state), style, performanceMode)` yang benar-benar menangkap dan mem-blur isi sumber, bukan `Modifier.blur` pada kartu.
- Mendukung Compose Multiplatform modern yang cocok dengan Compose BOM 2026.12.00 / Kotlin 2.4.21 proyek (terverifikasi lewat resolusi Gradle dan kompilasi).
- Gaya blur (`HazeBlurStyle`) bisa di-`remember` dan dibagi lewat `CompositionLocal`, mendukung `ColorFilter` untuk menaikkan saturasi backdrop, dan punya `HazePerformanceMode.Balanced` untuk perangkat menengah.
- Blur eksplisit `blurEnabled(true)` sehingga tidak bergantung pada nilai default platform.

## Dua level permukaan

| Level | Dipakai oleh | Tampilan |
|---|---|---|
| `Glass` | dock navigasi, tombol top-bar (`IconBoxButton` default, `SecondaryButton` di luar modal), filter chip (`FilterPill`/`ChoicePill` tidak terpilih), container `RangeTabs`/`AccentSegmented`, banner aksi, modal (`V2Modal`) | Backdrop blur (API 31+) + saturasi + tint tipis + rim 1dp kiri-atas → transparan + kilau atas lembut |
| `Solid` | kartu konten (`V2Card`, `V2MonitorCard`, `StatCard`, `V2ListCard`), `InfoNote`, `IconTile`, `MonitorIconTile`, menu dropdown, kontrol di dalam kaca | Isian token opaque (`surfaceContainer`/`surfaceContainerHigh`), border 1dp, garis kilau atas tipis, **tanpa blur** |

Aturan:

1. Semua kartu, chip, banner, modal, dan dock **wajib** lewat `GlassSurface` / `Modifier.glassSurface(level, shape, tint, border)`.
2. **Tidak ada `Brush`/gradien permukaan di luar `GlassSurface.kt`.** Pengecualian yang diizinkan (bukan permukaan): pemilih warna HSV (`V2ThemeScreen.kt`) dan shimmer skeleton (`Skeleton.kt`).
3. **Tidak ada kaca di atas kaca.** `GlassSurface` menyediakan `LocalInGlassSurface`; permukaan `Glass` di dalam permukaan `Glass` otomatis turun ke `Solid` (mis. tombol di dalam modal).
4. Warna hanya dari token tema (`MaterialTheme.upWatchColors`); status Normal/Lambat/DOWN tetap memakai token status dan tidak dipakai sebagai aksen latar. Tidak ada `Color.Black`/`Color.White` hardcoded untuk scrim/tint permukaan.

## Blur dan fallback

Gaya blur bersama (`rememberGlassBlurStyle`): radius 18dp, tanpa noise, `ColorFilter` saturasi 1.18, `HazePerformanceMode.Balanced`.

| Kondisi | Hasil |
|---|---|
| API 31+ + Haze tersedia + efek aktif + latar bukan Polos | `Blur` (Haze) |
| API < 31 (mis. Tinydroid API 30) | `Translucent`: bentuk, tint, rim, kilau sama, tanpa blur |
| "Kurangi efek visual" aktif | `Solid` (opaque) |
| Kontras tinggi sistem (`high_text_contrast_enabled`) | `Solid` |
| Hemat baterai (`PowerManager.isPowerSaveMode`) | `Solid` |
| Latar "Polos" | `Solid` untuk semua level |
| Bersarang di dalam permukaan `Glass` | `Solid` |

Status hemat baterai dan kontras tinggi dipantau di `rememberSystemGlassSuppression()` lewat broadcast `ACTION_POWER_SAVE_MODE_CHANGED` dan `ContentObserver` pada `Settings.Secure`.

Catatan: `V2Modal` berada di jendela dialog terpisah. Haze 2.x mendukung sumber lintas jendela lewat strategi posisi `Screen` secara otomatis; perilaku ini **belum diverifikasi di perangkat** (lihat bagian verifikasi).

## Anggaran performa (Android 12 kelas menengah)

- Maksimal **3–4 permukaan kaca per layar** (dihitung per kelompok visual: dock, top-bar, baris chip/segmented, modal). Tombol dan chip dalam satu kelompok memakai satu sumber backdrop bersama.
- **Tidak ada kaca pada item daftar yang digulir**; item daftar selalu `Solid`.
- Satu `HazeState` dan satu sumber (`AppBackground`), bukan sumber per kartu.
- `HazePerformanceMode.Balanced`; blur tidak memakai `Modifier.blur` pada kartu.

## Lapisan latar (`AppBackground.kt`)

- **Polos**: warna `background`; kaca dimatikan (`Glass` → `Solid`).
- **Aurora**: 2–3 bola aksen lembut statis beropasitas rendah. Hanya warna aksen `primary`; digambar sebagai lingkaran konsentris berlapis (tanpa `Brush`/gradien). Status Normal/Lambat tidak lagi dipakai.
- **Kisi / Ombak / Titik**: pola token statis; Ombak hanya memakai `primary`/`outline`.
- **Foto**: foto pengguna (crop) + scrim solid `background` (alpha 0.58 gelap / 0.46 terang) tanpa gradien, agar teks dan kartu tetap terbaca.

## Tata letak dock

- Dock `GlassSurface(Glass)` setinggi `DockHeight = 64dp`, margin `DockEdgePadding = 12dp`, sudut pill.
- Padding bawah konten tab = `rememberTabContentBottomPadding()` = `DockHeight + 2 × DockEdgePadding + inset navigasi sistem`.
- Snackbar tab memakai padding bawah yang sama; tidak ada lagi angka hardcoded 112dp/96dp.

## Yang perlu lo pahami

- **Kenapa kaca hanya untuk lapisan kontrol, bukan kartu konten:** kernel blur itu mahal di GPU kelas menengah dan bisa ada banyak kartu dalam satu layar; kartu juga harus stabil terbaca di atas foto apa pun. Kontrol (dock, tombol top-bar, chip, modal) jumlahnya sedikit dan letaknya menetap di atas latar, jadi blur di situ memberi kesan kaca tanpa mengorbankan keterbacaan konten.
- **Kenapa wajib satu komponen:** tanpa satu tempat, tiap layar akan membuat gradien/rim/tint sendiri, fallback API < 31 jadi berbeda-beda, dan aturan "tanpa kaca di atas kaca" serta batas performa mustahil ditegakkan. `GlassSurface` adalah satu-satunya tempat aturan blur, fallback, tint, rim, dan nesting diterapkan.

## Verifikasi dan batasan

- Verifikasi statis: grep ulang memastikan tidak ada `liquidGlass`, `GlassPill`, `RuntimeShader`, `RenderEffect`, gerbang blur API 33, atau `Brush` permukaan di luar `GlassSurface.kt` (kecuali pemilih HSV dan shimmer skeleton).
- Unit test: `GlassSurfaceTest` menguji aturan `resolveGlassRendering` (Solid, nested, efek mati, API 31+ blur, fallback tanpa blur).
- Perangkat: Tinydroid API 30 hanya membuktikan fallback `Translucent`/`Solid`; **belum ada perangkat Android 12 (API 31+) fisik atau emulator API 31** untuk membuktikan blur Haze, termasuk modal lintas jendela. Ini risiko yang harus diuji saat perangkat tersedia.
