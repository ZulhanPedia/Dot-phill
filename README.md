# Dot-phill v2.0.0 — Obsidian Dynamic Pill (Android 12+)

Repository GitHub: https://github.com/ZulhanPedia/Dot-phill

## Pembaruan v2.0.0
- **Desain Obsidian OLED Premium**: Tema gelap elegan (#07090D + Emerald #10B981) dengan navigasi 3 tab (**Beranda**, **Ukuran**, **Aplikasi**).
- **Baca Semua Aplikasi Terpasang**: Otomatis memindai aplikasi di HP beserta ikon aslinya, lengkap dengan tombol **ON/OFF** di samping setiap aplikasi, pencarian, filter Aktif/Nonaktif, dan pengaturan Balas / Dibaca / Mute / Ongoing per aplikasi.
- **Ubah Ukuran & Posisi Real-Time**: Geser slider Lebar, Tinggi, Y, X, Lebar Mengembang, Radius Sudut, dan Durasi langsung mengubah overlay pill **pada saat itu juga** dengan garis bantu Emerald.
- **Perbaikan Uji Notif & Izin**: Status izin otomatis diperbarui saat kembali dari Setelan (`ON_RESUME`) dan tombol **Uji Notif** memicu pill langsung (plus notifikasi uji sistem).

## Script Termux
```bash
rm -rf ~/Dot-phill
unzip ~/storage/downloads/dot-phill-android12-project.zip -d ~/Dot-phill
cd ~/Dot-phill
git init
git branch -M main
git add .
git commit -m "Dot-phill v2.0.0: premium obsidian UI, installed apps scanner, live resize, fixed Uji Notif"
git remote remove origin 2>/dev/null || true
git remote add origin https://github.com/ZulhanPedia/Dot-phill.git
git push -u origin main --force
git tag -f v2.0.0
git push origin v2.0.0 --force
```
