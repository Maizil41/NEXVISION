# Cek Paket TV (Android)

Aplikasi Android modern berbasis **Jetpack Compose + Material 3** untuk mengecek status & paket aktif **Nex Parabola** dan **K-Vision** (diporting langsung dari `main_2.rs`).

## Fitur Utama
- **Deteksi Otomatis (Auto)**: ID 16 digit angka dicek ke Nex Parabola terlebih dahulu, lalu otomatis fallback ke K-Vision jika tidak ditemukan.
- **Mode Manual**: Pilih langsung **Nex Parabola** atau **K-Vision**.
- **Integrasi K-Vision Bot**: Otomatis mengambil CSRF token, mengirim `CEKPAKET <ID>`, dan melakukan polling `/api/chat/history` hingga 10× (20 detik) dengan indikator progres langsung di tombol.
- **Salin Hasil**: Satu ketuk untuk menyalin ringkasan nama, saldo, tanggal aktivasi, dan daftar paket aktif.
- **Riwayat Lokal**: Menyimpan 15 pengecekan terakhir untuk pengecekan ulang cepat.

## Cara Build APK via GitHub Actions
1. Ekstrak file ZIP ini.
2. Buat repositori baru di GitHub, lalu *push* seluruh isi folder ke branch `main`.
3. Buka tab **Actions** — workflow **Build Android APK** akan berjalan otomatis.
4. Setelah selesai, unduh **`cek-paket-tv-debug-apk`** di bagian **Artifacts**.
