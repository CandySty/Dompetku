# DompetKu — Aplikasi Pengelola Keuangan Pribadi Android

DompetKu adalah aplikasi pengelola keuangan pribadi Android yang ringan, modern, **offline-first**, dan dibangun menggunakan Kotlin, Jetpack Compose, Material 3, serta Room Database. Aplikasi ini dapat dikompilasi menjadi APK secara otomatis melalui **GitHub Actions** tanpa memerlukan instalasi Android Studio atau Android SDK di komputer lokal.

## Fitur Utama

- **Dashboard / Beranda**: Total saldo seluruh dompet, pemasukan & pengeluaran bulan aktif, daftar dompet, ringkasan anggaran, target tabungan, transaksi terbaru, serta tombol aksi cepat.
- **Manajemen Multi-Dompet**: Tambah, edit, dan hapus dompet dengan aman (validasi integritas transaksi).
- **Pencatatan Transaksi**: Pemasukan, pengeluaran, dan transfer antar-dompet dengan pencarian, filter tanggal, kategori, dompet, serta pagination.
- **Anggaran (Budgeting)**: Batas pengeluaran per kategori dengan progress bar dan indikator visual (Aman, Mendekati Batas, Mencapai Batas, Melebihi Batas).
- **Target Tabungan**: Kelola target tabungan dan catat kontribusi secara konsisten terhadap saldo dompet.
- **Transaksi Rutin**: Jadwal harian, mingguan, bulanan, dan tahunan yang diproses lokal tanpa pencatatan ganda.
- **Laporan Keuangan**: Filter periode (Hari Ini, Minggu Ini, Bulan Ini, Tahun Ini, Rentang Khusus), grafik pemasukan vs pengeluaran, rincian kategori, dan ringkasan dompet.
- **Export Excel (.xlsx) & PDF**: Generator XLSX murni Kotlin yang ringan (6 sheet: Ringkasan Keuangan, Pemasukan, Pengeluaran, Transfer, Detail Transaksi, Anggaran) serta export & cetak PDF melalui Android Print Framework.
- **Pengaturan & Keamanan**: Dark Mode (default navy gelap & ungu/violet) dan Light Mode, format Rupiah, format tanggal, PIN aplikasi opsional, serta Backup & Restore database JSON melalui Storage Access Framework (SAF).
