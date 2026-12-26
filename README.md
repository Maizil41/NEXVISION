# Cek Paket TV (Android)

Aplikasi Android modern berbasis **Jetpack Compose + Material 3** untuk mengecek status & paket aktif **Nex Parabola** dan **K-Vision**.

## Fitur Utama
- **Deteksi Otomatis (Auto)**: ID 16 digit angka dicek ke Nex Parabola terlebih dahulu, lalu otomatis fallback ke K-Vision jika tidak ditemukan.
- **Mode Manual**: Pilih langsung **Nex Parabola** atau **K-Vision**.
- **Integrasi K-Vision Bot**: Otomatis mengambil CSRF token, mengirim `CEKPAKET <ID>`, dan melakukan polling `/api/chat/history` hingga 10× (20 detik) dengan indikator progres langsung di tombol.
- **Salin Hasil**: Satu ketuk untuk menyalin ringkasan nama, saldo, tanggal aktivasi, dan daftar paket aktif.
- **Riwayat Lokal**: Menyimpan 15 pengecekan terakhir untuk pengecekan ulang cepat.
