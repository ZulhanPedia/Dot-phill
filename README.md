# Dot-phill — Dynamic Pill Kamera Tengah (Android 12+)

Repository GitHub: https://github.com/ZulhanPedia/Dot-phill

## Fitur Utama
- **Overlay Kamera Tengah**: Kapsul hitam OLED pas menutupi kamera depan (`LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS`).
- **Menu Aksi Cepat per Aplikasi**:
  - **Balas Pesan**: Mengetik & mengirim balasan langsung dari pill via Android `RemoteInput`.
  - **Tandai Sudah Dibaca**: Memicu `Notification.Action` baca dari aplikasi pengirim.
  - **Senyapkan**: Membisukan notifikasi aplikasi tersebut selama 1 jam (`ConfigManager.mutePackage`).
- **Spektrum Musik Otomatis**: Ketika lagu diputar (Spotify, YouTube Music, dll.), pill otomatis menampilkan mini spektrum musik animasi (`SpectrumView.kt`). Saat diklik, pill membesar menampilkan judul, artis, spektrum penuh, menit/durasi, progress bar, dan kontrol Prev / Play-Pause / Next.

## Build via Termux & GitHub Actions
```bash
termux-setup-storage
cp /sdcard/Download/build-termux.sh ~/build-termux.sh
chmod +x ~/build-termux.sh
bash ~/build-termux.sh
```
