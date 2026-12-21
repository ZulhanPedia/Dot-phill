# Dot-phill v2.1.0 — Compact Edition (~2 MB)

Repository GitHub: https://github.com/ZulhanPedia/Dot-phill

## Pembaruan v2.1.0
- **APK Jauh Lebih Kecil (~1.5–3 MB dari sebelumnya 13 MB)**: Menghapus library berat `material-icons-extended` (diganti 12 vector XML ringan), mengaktifkan R8 shrinking (`isMinifyEnabled = true`), `isShrinkResources = true`, dan membuang bahasa tak terpakai.
- **Beranda Lebih Bersih**: Menghapus kartu duplikat *Atur Ukuran* dan *Pilih Aplikasi* karena sudah ada di bilah navigasi bawah.
- **Lebar Pill Bisa Diatur Pendek (20–240 dp)**: Menghapus batas minimum 168 dp saat musik aktif & menurunkan batas bawah slider menjadi `20 dp`.
- **Kolom Balas Lega & Tidak Tertindih Status Bar**: Pill mengembang turun tepat di bawah status bar, dan saat menekan **Balas** tinggi otomatis membesar menjadi `224 dp` dengan kolom input `46 dp`.
- **Pill Musik Responsif Diklik**: Mengganti deteksi sentuh dengan `OnClickListener` terpisah sehingga mengetuk pill spektrum musik selalu langsung membuka pemutar lengkap.
