# Third-Party Notices

UpWatch tidak menyertakan file `LICENSE` sendiri; kode aplikasi adalah karya Skyvee Tech.

## Haze

- Proyek: https://github.com/chrisbanes/haze
- Lisensi: Apache License 2.0
- Pemakaian di UpWatch: pustaka `dev.chrisbanes.haze:haze` dan `dev.chrisbanes.haze:haze-blur` dipakai untuk blur backdrop permukaan `GlassSurface` (API 31+). Tidak ada kode sumber Haze yang disalin ke repositori ini.

## oc_liquid_glass

- Proyek: https://github.com/heyarny/oc_liquid_glass
- Lisensi: MIT License, Copyright (c) 2025 Arnold Buchmueller
- Pemakaian di UpWatch: paket Flutter `oc_liquid_glass` 0.3.0 dipakai di slice eksperimen `upwatch_flutter/` untuk efek kaca cair (shader `shaders/liquid_glass.frag`), sebagai salinan lokal di `upwatch_flutter/packages/oc_liquid_glass` dengan patch orientasi backdrop di Impeller OpenGLES. Teks lisensi lengkap ada di `upwatch_flutter/third_party/oc_liquid_glass_LICENSE`.

## liquid_glass_easy

- Proyek: https://github.com/AhmeedGamil/liquid_glass_easy
- Lisensi: MIT License, Copyright (c) 2025 Ahmed Gamil
- Pemakaian di UpWatch: paket Flutter `liquid_glass_easy` 5.2.0 ditambahkan ke dependensi slice eksperimen `upwatch_flutter/`. Teks lisensi lengkap ada di `upwatch_flutter/third_party/liquid_glass_easy_LICENSE`.
