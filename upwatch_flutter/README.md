# UpWatch Flutter — shell Liquid Glass

Slice eksperimen UpWatch versi Flutter: shell 4 halaman (Home, Grup, Statistik, Pengaturan)
plus halaman turunan Tema & Warna yang mengikuti desain Stitch UpWatch mode gelap, dengan
Liquid Glass yang bisa dikustomisasi penuh dan cakupannya bisa diatur. App native
Kotlin/Compose (v1.4.0) tidak disentuh dan tetap jadi rilis utama. Application ID
`com.skyvee.upwatch_flutter`, jadi bisa terpasang berdampingan dengan app native.

## Isi slice

- Tampilan mengikuti layar Stitch `docs/design` (dark): token warna gelap, Inter + JetBrains
  Mono, top bar wordmark UpWatch, ikon Material Symbols outlined, kartu datar ber-hairline,
  chip filter, kartu monitor, kartu grup, chart/heatmap statistik, layar Pengaturan, dan
  halaman turunan Tema & Warna bergaya Stitch.
- Latar default **Polos** (`#0B0B0C`) agar sama dengan Stitch; Taman dan Aurora tetap bisa
  dipilih di Tema & Warna. Scrim hanya muncul di atas latar non-Polos.
- Empat halaman contoh (data dummy Stitch, fitur monitor belum diport): Home, Grup, Statistik,
  Pengaturan.
  - **Pengaturan** memuat seksi Tampilan (baris Tema & Warna), Notifikasi & Pengecekan
    (switch Down/Pulih/Lambat/SSL, Live mode, kartu info baterai), Data & Aplikasi (retensi
    riwayat 7/14/30/90 hari, dialog konfirmasi hapus riwayat), Debug, dan footer.
    Baris Tema & Warna membuka halaman turunan **Tema & Warna** (tanpa dock, dengan tombol
    kembali).
- Dock kaca selebar layar di tepi bawah (gaya bottom nav Stitch, ikon + label, aktif merah):
  - **ketuk** item untuk pindah halaman,
  - **geser** di atas dock untuk berpindah item mengikuti jari,
  - konten halaman juga bisa di-*swipe* kiri/kanan (PageView).
- Cakupan efek kaca di Tema & Warna (default **Navbar saja** agar kartu tetap datar seperti
  Stitch): **Seluruh aplikasi**, **Navbar saja** (dock), **Kartu saja** (kartu ringkasan/kaca
  di tiap halaman: 4 kartu stat Home, 3 kartu grup, 4 kartu stat Statistik, kartu pratinjau
  Tema & Warna), atau **Tanpa kaca** (semua padat). Permukaan yang dikecualikan tampil sebagai
  kartu gelap solid ber-hairline. Tiap lapisan (`GlassLayer`) maksimal 4 bentuk kaca sesuai
  batas `oc_liquid_glass`.
- Kustomisasi penuh di halaman Tema & Warna: refraksi, blur, specular, blend, tint + opasitas,
  light band (warna/kekuatan/lebar/offset), jarak falloff, eksponen distorsi,
  ketajaman/lebar/sudut specular. Halaman memakai struktur Stitch: app bar kembali + judul,
  kartu pratinjau langsung, seksi berlabel, kartu gaya kaca, panel "Pengaturan lanjutan",
  kartu status, dan tombol "Kembalikan ke default". Perubahan langsung dipakai semua kaca di
  shell, tersimpan otomatis ke `SharedPreferences` (JSON divalidasi + di-clamp saat dibaca).
- Jujur soal dukungan: kalau `ImageFilter.isShaderFilterSupported` false (butuh Impeller), semua
  bentuk kaca memakai `BackdropFilter` blur biasa dan kartu status di Tema menjelaskan bahwa
  refraksi/specular/blend tidak tampil.

## Batasan slice ini

- Halaman masih data contoh; monitor HTTP/TCP, notifikasi, riwayat, statistik nyata, DNS, dll. belum diport.
- Pengaturan menyimpan status switch/retensi di memori layar saja (belum tersambung ke
  worker latar belakang); aksi Ekspor Data, Pembaruan Aplikasi, Tentang, dan Debug masih
  menampilkan pesan "Belum tersedia di slice Flutter ini".
- Kontrol tema di Tema & Warna hanya kustomisasi Liquid Glass; Mode tema, AMOLED, Warna
  dinamis, dan Warna aksen Stitch belum diimplementasikan.
- Kartu daftar monitor dan kartu chart statistik tetap solid; cakupan "Kartu saja/Seluruh
  aplikasi" hanya mengenai kartu ringkasan yang didaftarkan sebagai kaca (batas 4 bentuk/lapisan).
- Efek kaca penuh butuh Impeller; tanpa itu hanya blur biasa.
- `oc_liquid_glass` membatasi satu grup maksimal 4 bentuk kaca; tiap halaman/dock punya grup sendiri.
- Kustomisasi baru mencakup permukaan kaca; pilihan latar kustom belum ada.
- Paket `liquid_glass_easy` 5.2.0 sudah ditambahkan ke dependensi (MIT), tetapi shell masih memakai `oc_liquid_glass`; belum ada permukaan yang memakai `liquid_glass_easy`.

## Jalan

```powershell
# dari folder ini, dengan Flutter 3.50.4 di ..\flutter
..\flutter\bin\flutter.bat pub get
..\flutter\bin\flutter.bat test
..\flutter\bin\flutter.bat run
..\flutter\bin\flutter.bat build apk --debug
```

Min SDK 26, compileSdk 37.1 (platform yang sama dengan app native), NDK 30.0.16248370
(`android/app/build.gradle.kts`); `oc_liquid_glass` 0.3.0 (salinan lokal ber-patch shader di
`packages/oc_liquid_glass`) dan `liquid_glass_easy` 5.2.0 (MIT, lihat `THIRD_PARTY_NOTICES.md`
di root repo).
