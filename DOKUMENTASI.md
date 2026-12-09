# Dokumentasi Pengguna Lengkap — Bamper Connect

Panduan resmi pengoperasian aplikasi **Bamper Connect** untuk pengurus dan anggota **Muda-Mudi BAMPER '08 (Brigade Anak Muda Peduli Masyarakat)**.

> **Versi Aplikasi:** 1.0 • **Hak Cipta:** © Bamper 08  
> **Kembali ke Ringkasan Proyek:** [README.md](README.md)

---

## Daftar Isi

1. [Tentang Aplikasi & Navigasi Utama](#1-tentang-aplikasi--navigasi-utama)
2. [Matriks Hak Akses Lengkap (RBAC)](#2-matriks-hak-akses-lengkap-rbac)
3. [Panduan Fitur Umum (Semua Peran)](#3-panduan-fitur-umum-semua-peran)
4. [Panduan Lengkap Per Role & Ilustrasi Layar](#4-panduan-lengkap-per-role--ilustrasi-layar)
   - [4.1 Super Admin (`SUPER_ADMIN`)](#41-super-admin-super_admin)
   - [4.2 Ketua (`KETUA`)](#42-ketua-ketua)
   - [4.3 Sekretaris (`SEKRETARIS`)](#43-sekretaris-sekretaris)
   - [4.4 Bendahara (`BENDAHARA`)](#44-bendahara-bendahara)
   - [4.5 Anggota (`ANGGOTA`)](#45-anggota-anggota)
5. [Penanganan Kendala Umum (Troubleshooting)](#5-penanganan-kendala-umum-troubleshooting)

---

## 1. Tentang Aplikasi & Navigasi Utama

**Bamper Connect** menyatukan komunikasi pengumuman, agenda rapat dan presensi berbasis QR, transparansi kas organisasi, pemungutan suara terbuka, serta administrasi keanggotaan dalam satu portal Android Material 3 yang real-time.

### Bilah Navigasi *Capsule Dock*
Di bagian bawah layar utama tersedia bilah navigasi **Capsule Dock** dengan 5 menu utama:

| Tombol Dock | Nama Tab | Fungsi Utama |
| :---: | :--- | :--- |
| 🏠 | **Beranda** | Ringkasan akun, akses cepat sesuai peran, pengumuman, ringkasan kas, agenda aktif, dan polling terbaru. |
| 💳 | **Kas** | Halaman **Transparansi Kas** lengkap dengan grafik arus kas, filter bulan/jenis, riwayat transaksi, dan ekspor laporan. |
| 📷 | **Scan QR** *(Tengah)* | Tombol bulat emas untuk memindai kode QR presensi rapat menggunakan kamera *(tersedia untuk Ketua, Sekretaris, Bendahara, dan Anggota)*. |
| 🗳️ | **Polling** | Halaman **Polling Terbuka** untuk memberikan suara, mengubah jawaban saat terbuka, memberi komentar, dan melihat daftar pemilih. |
| 📅 | **Kelola** | Halaman **Agenda & Presensi**. Khusus `SUPER_ADMIN`, tersedia sub-tab tambahan **Kelola Akun** dan **Audit Log**. |

> **Catatan Akses:** Seluruh kolom isian pada aplikasi menggunakan bingkai (*outline*) kontras dengan latar lembut agar mudah dikenali area kliknya, dan tombol aksi mengambang (`+`) ditempatkan aman di atas *Capsule Dock*.

---

## 2. Matriks Hak Akses Lengkap (RBAC)

Tabel berikut merangkum seluruh kewenangan yang diatur oleh aplikasi dan diverifikasi oleh aturan keamanan Cloud Firestore:

| Kategori & Fitur | `SUPER_ADMIN` | `KETUA` | `SEKRETARIS` | `BENDAHARA` | `ANGGOTA` |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Autentikasi & Profil** | | | | | |
| Masuk dengan Username & Password | ✅ | ✅ | ✅ | ✅ | ✅ |
| Inisialisasi Awal (*First-Run Bootstrap*) | ✅ | ❌ | ❌ | ❌ | ❌ |
| Kirim Permintaan *Lupa Password?* | ✅ | ✅ | ✅ | ✅ | ✅ |
| Ubah Nama Tampilan Profil Sendiri | ✅ | ✅ | ✅ | ✅ | ✅ |
| Ubah Username Sendiri | 🔒 Terkunci | 🔒 Terkunci | 🔒 Terkunci | 🔒 Terkunci | 🔒 Terkunci |
| Ubah Password Akun Sendiri | ✅ | ✅ | ✅ | ✅ | ✅ |
| Atur Tema (*Otomatis / Gelap / Terang*) | ✅ | ✅ | ✅ | ✅ | ✅ |
| **Pengumuman & Notifikasi** | | | | | |
| Membaca Pengumuman & Detailnya | ✅ | ✅ | ✅ | ✅ | ✅ |
| Membuat Pengumuman Baru | ✅ | ✅ | ✅ | ✅ | ❌ |
| Sematkan (*Pin*) Pengumuman | ✅ | Pengumuman Sendiri | Pengumuman Sendiri | Pengumuman Sendiri | ❌ |
| Hapus Pengumuman | ✅ *(Semua)* | Pengumuman Sendiri | Pengumuman Sendiri | Pengumuman Sendiri | ❌ |
| Klik Notifikasi Langsung ke Halaman Detail | ✅ | ✅ | ✅ | ✅ | ✅ |
| Hapus Notifikasi Permanen dari Server | ✅ | ❌ *(Sembunyi Lokal)* | ❌ *(Sembunyi Lokal)* | ❌ *(Sembunyi Lokal)* | ❌ *(Sembunyi Lokal)* |
| **Agenda Rapat & Presensi** | | | | | |
| Melihat Jadwal Agenda & Ekspor Rekap PDF/CSV | ✅ | ✅ | ✅ | ✅ | ✅ |
| Membuat Agenda Rapat Baru | ✅ | ✅ | ✅ | ❌ | ❌ |
| Tampilkan, Aktif/Nonaktifkan & Regenerasi QR | ✅ | ✅ | ✅ | ❌ | ❌ |
| Edit Manual Status Hadir Anggota (`Hadir/Izin/Tidak Hadir`) | ✅ | ✅ | ✅ | ❌ | ❌ |
| Hapus Agenda Rapat | ✅ | ❌ | ❌ | ❌ | ❌ |
| Scan QR Presensi & Masuk Daftar Hadir | ❌ *(Dikecualikan)* | ✅ | ✅ | ✅ | ✅ |
| **Transparansi Keuangan Kas** | | | | | |
| Melihat Saldo, Grafik Tren & Riwayat Kas | ✅ | ✅ | ✅ | ✅ | ✅ |
| Ekspor Laporan Kas (PDF Berkop & CSV) | ✅ | ✅ | ✅ | ✅ | ✅ |
| Tambah, Edit & Hapus Transaksi Kas | ✅ | ❌ | ❌ | ✅ | ❌ |
| **Polling Terbuka** | | | | | |
| Buat Polling (2–8 Opsi) & Buka/Tutup Polling | ✅ | ✅ | ✅ | ❌ | ❌ |
| Isi Suara & Komentar pada Polling Terbuka | ✅ | ✅ | ✅ | ✅ | ✅ |
| Ubah Jawaban & Komentar Sendiri *(Saat Terbuka)* | ✅ | ✅ | ✅ | ✅ | ✅ |
| Lihat Daftar Pemilih & Komentar Secara Terbuka | ✅ | ✅ | ✅ | ✅ | ✅ |
| Hapus Suara/Komentar Pemilih Individual | ✅ | ❌ | ❌ | ❌ | ❌ |
| Hapus Polling Secara Keseluruhan | ✅ | ❌ | ❌ | ❌ | ❌ |
| **Administrasi Super Admin** | | | | | |
| Buat Akun Baru, Ubah Role & Aktif/Nonaktif Akun | ✅ | ❌ | ❌ | ❌ | ❌ |
| Reset Password Sementara Akun Langsung di Aplikasi | ✅ | ❌ | ❌ | ❌ | ❌ |
| Proses Permintaan *Lupa Password?* Masuk | ✅ | ❌ | ❌ | ❌ | ❌ |
| Hapus Akun Anggota | ✅ | ❌ | ❌ | ❌ | ❌ |
| Lihat, Filter, Ekspor PDF & Hapus Audit Log | ✅ | ❌ | ❌ | ❌ | ❌ |

---

## 3. Panduan Fitur Umum (Semua Peran)

### A. Masuk (*Login*), Wajib Ganti Password & Lupa Password
1. Buka aplikasi **Bamper Connect**, masukkan **Username** (huruf/angka/titik/garis bawah) dan **Password** pada kolom beroutline yang tersedia, lalu ketuk **Masuk**.
2. **Wajib Ganti Password Awal:** Jika akun baru dibuat oleh Super Admin atau baru saja di-reset dengan *password sementara*, dialog **Ganti Password Baru** akan muncul secara otomatis setelah login. Buat password baru minimal 6 karakter sebelum melanjutkan.
3. **Lupa Password?:** Jika lupa kata sandi sebelum login, ketuk **Lupa Password?** pada layar masuk, isi username, nama lengkap, dan catatan/kontak, lalu kirim. Permintaan akan masuk langsung ke antrean **Kelola Akun** milik Super Admin.

### B. Beranda & Notifikasi Interaktif
1. Di bagian atas **Beranda**, pengguna melihat nama tampilan, badge peran, ikon **Lonceng Notifikasi** (dengan badge jumlah notifikasi baru), dan ikon **Pengaturan Profil**.
2. Mengetuk ikon **Lonceng** membuka daftar notifikasi organisasi.
3. **Klik Langsung ke Tujuan:** Mengetuk salah satu notifikasi (atau mengetuk notifikasi sistem di bar status Android) akan otomatis mengarahkan aplikasi ke halaman terkait dan membuka detailnya (detail Pengumuman, detail Agenda, detail Transaksi Kas, atau rincian Pemilih Polling).

### C. Ubah Nama Profil, Tema & Kata Sandi
1. Ketuk ikon **Roda Gigi (⚙️)** di kanan atas Beranda untuk membuka **Pengaturan Profil**.
2. **Ubah Nama Tampilan:** Ketuk ikon pensil di samping nama atau tombol **Ubah Nama Profil**. Masukkan nama tampilan baru lalu simpan. Kolom `@username` ditampilkan dalam keadaan terkunci (*read-only*) dan tidak dapat diubah oleh pengguna.
3. **Tampilan Tema:** Pilih **Otomatis** (mengikuti sistem Android), **Mode Gelap**, atau **Mode Terang**.
4. **Ganti Password Akun:** Ketuk **Ganti Password Akun** untuk memperbarui kata sandi Anda kapan saja.
5. Di bagian paling bawah sheet profil tertera informasi resmi **Bamper Connect • Versi 1.0 • © Bamper 08**.

### D. Ekspor Laporan Resmi (PDF & CSV)
- Pada tab **Kas** (tombol **Ekspor**), kartu **Agenda Rapat** (tombol **Ekspor**), maupun **Audit Log** khusus Super Admin (tombol **Ekspor PDF**), pengguna dapat memilih:
  - **Simpan PDF / CSV** — menyimpan berkas ke folder penyimpanan perangkat melalui pemilih dokumen Android.
  - **Bagikan PDF / CSV** — mengirim berkas langsung melalui *Share Sheet* (WhatsApp, Email, Google Drive, dll.).
- Dokumen **PDF** dicetak dengan kop resmi **Muda-Mudi BAMPER '08**.

---

## 4. Panduan Lengkap Per Role & Ilustrasi Layar

### 4.1 Super Admin (`SUPER_ADMIN`)

**Peran:** Pengelola tertinggi dan administrator teknis sistem dengan kendali penuh atas akun, keamanan, moderasi data, dan Audit Log.

<p align="center">
  <img src="docs/images/role_super_admin.jpg" alt="Mockup Layar Super Admin - Kelola Akun & Audit Log" width="320" />
</p>

#### Kemampuan & Langkah Penggunaan Utama
1. **Inisialisasi Awal (*First-Run Bootstrap*):**
   - Pada penggunaan pertama saat belum ada akun `SUPER_ADMIN`, layar login menampilkan formulir aktivasi Super Admin perdana sebelum akun lain dapat dibuat.
2. **Akses Cepat di Beranda:**
   - Beranda Super Admin menampilkan kotak akses cepat 2×2: **Pengumuman**, **QR & Hadir**, **Kelola Kas**, dan **Super Admin** *(tanpa menu Scan QR mandiri)*.
3. **Kelola Akun (Tab Kelola → Chip `Kelola Akun`):**
   - **Lihat Ringkasan & Cari Akun:** Pantau total akun, akun aktif, status wajib ganti password, serta gunakan kolom pencarian dan filter peran.
   - **Tambah Akun Baru:** Ketuk **Tambah Akun**, isi Nama Lengkap, Username, Password Sementara (minimal 6 karakter), lalu pilih Peran (`KETUA`, `SEKRETARIS`, `BENDAHARA`, atau `ANGGOTA`). Akun baru otomatis berstatus wajib ganti password saat login pertama.
   - **Atur Peran, Status Aktif & Hapus Akun:** Ketuk **Atur / Reset** pada kartu anggota untuk mengubah jabatan, mengaktifkan/menonaktifkan akun, mewajibkan ganti password, atau menghapus akun anggota.
   - **Reset Password Sementara di Aplikasi:** Untuk mengganti password anggota tanpa membuka Firebase Console, ketuk **Reset Password** pada kartu permintaan lupa password atau dari dialog edit akun, lalu masukkan **Password Sementara Baru (min. 6 karakter)**. Saat anggota login dengan password sementara tersebut, aplikasi mewajibkan mereka membuat password baru sendiri.
   - **Kelola Permintaan Lupa Password:** Antrean permintaan dari layar login muncul di bagian atas *Kelola Akun* lengkap dengan tombol **Reset Password**, **Tandai Selesai**, dan **Hapus**.
4. **Audit Log Sistem (Tab Kelola → Chip `Audit Log`):**
   - **Filter Kategori:** Saring catatan berdasarkan **Semua**, **Akun & Reset**, **Keuangan**, **Agenda & QR**, atau **Polling & Info**.
   - **Ekspor PDF Audit Log:** Ketuk **Ekspor PDF** untuk menyimpan atau membagikan PDF berkop resmi BAMPER '08 yang isinya otomatis mengikuti filter kategori Audit Log yang sedang aktif.
   - **Hapus Audit Log:** Ketuk ikon tempat sampah pada satu catatan untuk menghapus per item, atau ketuk **Bersihkan Semua** untuk mengosongkan seluruh catatan Audit Log setelah konfirmasi.
5. **Kendali Penuh & Moderasi Data:**
   - **Agenda & Kas:** Membuat dan menghapus agenda rapat, mengedit manual presensi anggota, serta mencatat/mengedit/menghapus transaksi kas.
   - **Polling & Moderasi Suara:** Membuat polling, menutup/membuka kembali polling, menghapus polling, serta **menghapus jawaban & komentar pemilih secara individual** melalui dialog *Lihat Pemilih* (jumlah suara opsi & total suara otomatis berkurang secara atomik).
   - **Pengumuman & Notifikasi:** Membuat, menyematkan, dan menghapus pengumuman siapa pun serta menghapus notifikasi secara permanen dari server.

> **Catatan Khusus Super Admin:** Akun `SUPER_ADMIN` dikecualikan dari daftar peserta rapat, ekspor rekap kehadiran anggota, dan fitur Scan QR mandiri agar statistik kehadiran murni mencerminkan pengurus dan anggota.

---

### 4.2 Ketua (`KETUA`)

**Peran:** Pimpinan organisasi yang memantau keseluruhan aktivitas kas, agenda, komunikasi resmi, serta keputusan polling anggota.

<p align="center">
  <img src="docs/images/role_ketua.jpg" alt="Mockup Layar Ketua - Beranda & Pengumuman" width="320" />
</p>

#### Kemampuan & Langkah Penggunaan Utama
1. **Beranda Eksekutif & Akses Cepat Ketua:**
   - Memantau ringkasan kas (saldo, grafik tren, pemasukan & pengeluaran), agenda aktif, serta polling terbaru langsung dari **Beranda**.
   - Tersedia 3 akses cepat utama: **Scan QR** (presensi rapat), **QR & Hadir** (kelola agenda), dan **Pengumuman** (kirim info resmi).
2. **Mengirim & Menyematkan Pengumuman:**
   - Ketuk tombol **Buat** di bagian *Pengumuman Organisasi* (atau lewat Akses Cepat), isi judul & isi pengumuman, aktifkan sakelar **Sematkan** bila penting agar tampil di urutan teratas, lalu kirim. Ketua dapat menyematkan atau menghapus pengumuman yang dibuatnya sendiri.
3. **Mengelola Agenda Rapat, QR & Presensi Manual (Tab `Kelola`):**
   - Ketuk tombol `+` di kanan bawah untuk membuat agenda rapat baru (Judul, Agenda Pembahasan, Lokasi, Tanggal/Waktu, dan status QR aktif).
   - Ketuk **Tampilkan QR** pada agenda untuk memproyeksikan kode QR presensi, mengaktifkan/mematikan sesi QR, atau menekan **Regenerasi Token QR** untuk memperbarui token.
   - Ketuk **Daftar Hadir** untuk melihat daftar anggota dan mengubah status kehadiran secara manual (`Hadir`, `Izin`, `Tidak Hadir`) beserta catatan.
4. **Membuat & Mengelola Polling Terbuka (Tab `Polling`):**
   - Ketuk tombol `+`, tulis pertanyaan, deskripsi, 2–8 pilihan jawaban, dan aktifkan/nonaktifkan izin komentar anggota.
   - Ketua dapat mengubah status polling menjadi **Tutup Polling** atau **Buka Kembali** kapan saja.
5. **Presensi Pribadi, Kas & Voting:**
   - Menggunakan tombol **Scan QR** di tengah *Capsule Dock* untuk melakukan presensi pribadi, memantau serta mengekspor laporan **Kas** (tanpa hak mengubah transaksi), dan berpartisipasi mengisi/mengubah suara pada **Polling Terbuka**.

---

### 4.3 Sekretaris (`SEKRETARIS`)

**Peran:** Pengelola administrasi rapat, kesekretariatan, kode QR presensi, rekap kehadiran anggota, pengumuman, dan polling.

<p align="center">
  <img src="docs/images/role_sekretaris.jpg" alt="Mockup Layar Sekretaris - Agenda & Presensi" width="320" />
</p>

#### Kemampuan & Langkah Penggunaan Utama
1. **Membuat & Mengelola Agenda Rapat (Tab `Kelola`):**
   - Ketuk tombol `+` untuk menjadwalkan rapat baru, menentukan lokasi dan waktu, serta langsung menghasilkan kode QR presensi rapat.
2. **Menampilkan & Mengontrol Sesi QR Presensi:**
   - Ketuk **Tampilkan QR** pada kartu agenda untuk memunculkan QR beresolusi tinggi yang siap dipindai anggota.
   - Gunakan sakelar **QR Aktif** untuk membuka atau menutup sesi scan, atau tekan **Regenerasi QR** apabila kode perlu diperbarui demi keamanan.
3. **Koreksi Presensi Manual & Daftar Hadir:**
   - Ketuk **Daftar Hadir** untuk memantau seluruh pengurus dan anggota (`SUPER_ADMIN` otomatis tidak diikutsertakan dalam daftar hadir).
   - Ketuk tombol edit pada baris anggota untuk menetapkan status **Hadir**, **Izin**, atau **Tidak Hadir** beserta keterangan (misalnya alasan izin).
4. **Ekspor Rekap Presensi Resmi (PDF & CSV):**
   - Ketuk **Ekspor** pada kartu agenda atau dari dalam lembar Daftar Hadir untuk menyimpan atau membagikan laporan rekapitulasi kehadiran dalam format **PDF (berkop BAMPER '08)** atau **CSV**.
5. **Pengumuman, Polling & Aktivitas Anggota:**
   - Sekretaris berwenang membuat **Pengumuman** (dan mengelola pengumuman miliknya sendiri), membuat serta membuka/menutup **Polling Terbuka**, memantau serta mengekspor **Transparansi Kas**, dan melakukan **Scan QR** untuk presensi dirinya sendiri.

---

### 4.4 Bendahara (`BENDAHARA`)

**Peran:** Pengelola penuh transparansi keuangan organisasi yang mencatat, menyunting, menghapus, dan melaporkan seluruh mutasi kas.

<p align="center">
  <img src="docs/images/role_bendahara.jpg" alt="Mockup Layar Bendahara - Transparansi Kas" width="320" />
</p>

#### Kemampuan & Langkah Penggunaan Utama
1. **Memantau Ringkasan & Grafik Tren Kas (Tab `Kas`):**
   - Kartu utama menampilkan **Saldo Kas Saat Ini**, grafik gelombang arus kas, total **Pemasukan**, total **Pengeluaran**, serta nama pencatat pembaruan terakhir.
2. **Mencatat Transaksi Pemasukan / Pengeluaran:**
   - Ketuk tombol `+` emas di kanan bawah (yang posisinya aman di atas *Capsule Dock*).
   - Pilih jenis mutasi (**Pemasukan** atau **Pengeluaran**), isi judul transaksi, kategori (misalnya *Iuran Anggota*, *Konsumsi Rapat*, *Donasi*), nominal Rupiah, tanggal, dan catatan tambahan, lalu simpan. Saldo kas akan diperbarui secara atomik di server.
3. **Menyaring, Melihat Detail, Mengedit & Menghapus Mutasi:**
   - Gunakan filter jenis (**Semua**, **Masuk**, **Keluar**) serta filter **Bulan** untuk menelusuri riwayat transaksi.
   - Ketuk kartu transaksi untuk melihat detail lengkap, ketuk ikon **Pensil** untuk mengoreksi data/nominal transaksi, atau ikon **Tempat Sampah** untuk menghapus transaksi beserta penyesuaian saldo otomatis.
4. **Ekspor Laporan Keuangan (PDF & CSV):**
   - Ketuk tombol **Ekspor** di pojok kanan atas tab *Kas* untuk menyimpan atau membagikan laporan keuangan resmi berkop **BAMPER '08** (PDF) maupun tabel **CSV**.
5. **Pengumuman, Presensi & Polling:**
   - Melalui Akses Cepat **Pengumuman** di Beranda, Bendahara dapat mengirim pengumuman resmi (seperti informasi iuran/kas). Bendahara juga tetap dapat melakukan **Scan QR** presensi, melihat jadwal **Agenda**, dan mengisi/mengubah suara pada **Polling Terbuka**.

---

### 4.5 Anggota (`ANGGOTA`)

**Peran:** Peserta aktif organisasi yang melakukan presensi rapat melalui QR, memantau transparansi kas dan jadwal rapat, serta berpartisipasi aktif dalam polling terbuka.

<p align="center">
  <img src="docs/images/role_anggota.jpg" alt="Mockup Layar Anggota - Polling Terbuka" width="320" />
</p>

#### Kemampuan & Langkah Penggunaan Utama
1. **Presensi Cepat via Scan QR:**
   - Ketuk tombol **Scan QR** emas di tengah *Capsule Dock* (atau dari Akses Cepat di Beranda).
   - Berikan izin kamera saat diminta, lalu arahkan kamera ke kode QR yang ditampilkan oleh Sekretaris/Ketua. Gunakan ikon **Senter** di kanan atas bila ruangan redup. Status kehadiran otomatis tercatat **Hadir**.
2. **Berpartisipasi & Mengubah Jawaban di Polling Terbuka (Tab `Polling`):**
   - Ketuk **Pilih / Beri Suara** pada kartu polling berstatus **Terbuka**, pilih opsi jawaban, dan tuliskan komentar bila diizinkan.
   - **Ubah Jawaban & Komentar:** Selama polling masih berstatus **Terbuka**, Anda dapat menekan tombol **Ubah Suara** untuk mengganti pilihan atau memperbarui komentar Anda. Jika polling sudah berstatus **Ditutup**, jawaban terkunci dan tidak dapat diubah lagi.
   - Ketuk **Lihat Pemilih** untuk melihat perolehan suara serta komentar terbuka dari seluruh anggota.
3. **Memantau Kas, Agenda & Pengumuman:**
   - Tab **Kas:** Memantau saldo, grafik arus kas, detail transaksi, serta mengekspor laporan PDF/CSV untuk transparansi bersama.
   - Tab **Kelola:** Melihat jadwal rapat beserta detail lokasi/waktu serta mengekspor rekap presensi.
   - **Beranda & Notifikasi:** Membaca pengumuman penting dan mengetuk notifikasi untuk langsung membuka detail informasi terkait.
4. **Pengaturan Profil Sendiri:**
   - Melalui ikon **Pengaturan (⚙️)** di Beranda, Anggota dapat mengubah **Nama Tampilan** sendiri (dengan `@username` tetap terkunci), mengganti **Tema**, dan memperbarui **Password Akun**.

---

## 5. Penanganan Kendala Umum (Troubleshooting)

| Kendala | Penyebab Umum | Solusi |
| :--- | :--- | :--- |
| **Lupa kata sandi saat login** | Kata sandi akun lupa atau belum diganti | Ketuk **Lupa Password?** pada layar masuk untuk mengirim permintaan ke `SUPER_ADMIN`. Setelah `SUPER_ADMIN` menyetel password sementara baru di aplikasi, login lalu buat password baru Anda. |
| **Muncul layar gagal memuat profil** | Koneksi internet terputus saat sinkronisasi awal | Periksa koneksi internet lalu ketuk **Muat Ulang Profil**. |
| **Scan QR gagal atau ditolak** | QR sudah dinonaktifkan, token diperbarui, atau akun berstatus nonaktif | Pastikan Sekretaris/Ketua masih mengaktifkan sesi QR dan Anda memindai QR versi terbaru, atau hubungi `SUPER_ADMIN` jika akun dinonaktifkan. |
| **Tombol `Ubah Suara` pada Polling tidak muncul** | Polling sudah ditutup oleh Ketua/Sekretaris/Super Admin | Pengubahan pilihan dan komentar hanya diizinkan selama polling berstatus **Terbuka**. |
| **Menu `Scan QR` tidak muncul di akun Super Admin** | Kebijakan sistem mengecualikan `SUPER_ADMIN` dari daftar hadir | Ini perilaku normal. Gunakan akun peran `KETUA`, `SEKRETARIS`, `BENDAHARA`, atau `ANGGOTA` untuk presensi QR mandiri. |
