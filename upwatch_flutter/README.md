# UpWatch Flutter — shell Liquid Glass

Slice eksperimen UpWatch versi Flutter: shell 4 halaman (Home, Grup, Statistik, Tema) dengan
Liquid Glass yang bisa dikustomisasi penuh dan diterapkan ke seluruh permukaan kaca shell.
App native Kotlin/Compose (v1.4.0) tidak disentuh dan tetap jadi rilis utama.
Application ID `com.skyvee.upwatch_flutter`, jadi bisa terpasang berdampingan dengan app native.

## Isi slice

- Shell dengan latar Taman (aset prosedural), Aurora, atau Polos; scrim tipis supaya teks terbaca.
- Empat halaman contoh (data dummy, fitur monitor belum diport): Home, Grup, Statistik, Tema.
- Dock kaca mengambang di bawah:
  - **ketuk** item untuk pindah halaman,
  - **geser** di atas dock untuk berpindah item mengikuti jari,
  - konten halaman juga bisa di-*swipe* kiri/kanan (PageView).
- Kaca diterapkan ke seluruh shell: kartu di tiap halaman, tombol kaca (Reset, aksi Home),
  pill "Cek Link Website" yang menimpa tepi atas dock di Home, dan dock itu sendiri.
  Tiap lapisan (`GlassLayer`) maksimal 4 bentuk kaca sesuai batas `oc_liquid_glass`.
- Kustomisasi penuh di tab Tema: refraksi, blur, specular, blend, tint + opasitas, light band
  (warna/kekuatan/lebar/offset), jarak falloff, eksponen distorsi, ketajaman/lebar/sudut specular.
  Perubahan langsung dipakai semua kaca di shell, tombol Reset ke bawaan, simpan otomatis ke
  `SharedPreferences` (JSON divalidasi + di-clamp saat dibaca).
- Jujur soal dukungan: kalau `ImageFilter.isShaderFilterSupported` false (butuh Impeller), semua
  bentuk kaca memakai `BackdropFilter` blur biasa dan kartu status di Tema menjelaskan bahwa
  refraksi/specular/blend tidak tampil.
- Font Inter + JetBrains Mono dan token warna gelap disalin dari app native.

## Batasan slice ini

- Halaman masih data contoh; monitor HTTP/TCP, notifikasi, riwayat, statistik nyata, DNS, dll. belum diport.
- Efek kaca penuh butuh Impeller; tanpa itu hanya blur biasa.
- `oc_liquid_glass` membatasi satu grup maksimal 4 bentuk kaca; tiap halaman/dock punya grup sendiri.
- Kustomisasi baru mencakup permukaan kaca; tema warna terang/AMOLED dan pilihan latar kustom belum ada.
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
(`android/app/build.gradle.kts`); `oc_liquid_glass` 0.3.0 dan `liquid_glass_easy` 5.2.0
(MIT, lihat `THIRD_PARTY_NOTICES.md` di root repo).
