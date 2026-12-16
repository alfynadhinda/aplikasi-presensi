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
   - [4.3 Wakil Ketua (`WAKIL_KETUA`)](#43-wakil-ketua-wakil_ketua)
   - [4.4 Sekretaris (`SEKRETARIS`)](#44-sekretaris-sekretaris)
   - [4.5 Bendahara (`BENDAHARA`)](#45-bendahara-bendahara)
   - [4.6 Bendahara RT (`BENDAHARA_RT`)](#46-bendahara-rt-bendahara_rt)
   - [4.7 Anggota (`ANGGOTA`)](#47-anggota-anggota)
5. [Penanganan Kendala Umum (Troubleshooting)](#5-penanganan-kendala-umum-troubleshooting)

---

## 1. Tentang Aplikasi & Navigasi Utama

**Bamper Connect** menyatukan komunikasi pengumuman, agenda rapat dan presensi berbasis QR, transparansi kas organisasi, pemungutan suara terbuka, serta administrasi keanggotaan dalam satu portal Android Material 3 yang real-time.

### Bilah Navigasi *Capsule Dock*
Di bagian bawah layar utama tersedia bilah navigasi **Capsule Dock** dengan 5 menu utama:

| Tombol Dock | Nama Tab | Fungsi Utama |
| :---: | :--- | :--- |
| 🏠 | **Beranda** | Ringkasan akun, banner pembaruan aplikasi (bila ada versi baru), akses cepat sesuai peran, pengumuman, ringkasan kas, agenda aktif, dan polling terbaru. |
| 💳 | **Kas** | Halaman **Transparansi Kas** lengkap dengan grafik arus kas, filter bulan/jenis, riwayat transaksi, dan ekspor laporan. |
| 📷 | **Scan QR** *(Tengah)* | Tombol bulat emas untuk memindai kode QR presensi rapat menggunakan kamera *(tersedia untuk Ketua, Wakil Ketua, Sekretaris, Bendahara, Bendahara RT, dan Anggota)*. |
| 🗳️ | **Polling** | Halaman **Polling Terbuka** untuk memberikan suara, mengubah jawaban saat terbuka, memberi komentar, dan melihat daftar pemilih. |
| 📅 | **Kelola** | Halaman **Agenda & Presensi**. Khusus `SUPER_ADMIN`, tersedia sub-tab tambahan **Kelola Akun** dan **Audit Log**. |

> **Catatan Akses:** Seluruh kolom isian pada aplikasi menggunakan bingkai (*outline*) kontras dengan latar lembut agar mudah dikenali area kliknya, dan tombol aksi mengambang (`+`) ditempatkan aman di atas *Capsule Dock*.

---

## 2. Matriks Hak Akses Lengkap (RBAC)

Tabel berikut merangkum seluruh kewenangan yang diatur oleh aplikasi dan diverifikasi oleh aturan keamanan Cloud Firestore:

| Kategori & Fitur | `SUPER_ADMIN` | `KETUA` | `WAKIL_KETUA` | `SEKRETARIS` | `BENDAHARA` | `BENDAHARA_RT` | `ANGGOTA` |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **Autentikasi, Profil & Pembaruan** | | | | | | | |
| Masuk dengan Username & Password | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Inisialisasi Awal (*First-Run Bootstrap*) | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Kirim Permintaan *Lupa Password?* | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Ubah Nama Tampilan Profil Sendiri | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Ubah Username Sendiri | ✅ | 🔒 Terkunci | 🔒 Terkunci | 🔒 Terkunci | 🔒 Terkunci | 🔒 Terkunci | 🔒 Terkunci |
| Ubah Password Akun Sendiri | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Atur Tema (*Otomatis / Gelap / Terang*) | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Cek Update Aplikasi (Banner & Pengaturan Profil) | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| **Pengumuman & Notifikasi** | | | | | | | |
| Membaca Pengumuman & Detailnya | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Membuat Pengumuman Baru | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ❌ |
| Sematkan (*Pin*) Pengumuman | ✅ | Pengumuman Sendiri | Pengumuman Sendiri | Pengumuman Sendiri | Pengumuman Sendiri | Pengumuman Sendiri | ❌ |
| Hapus Pengumuman | ✅ *(Semua)* | Pengumuman Sendiri | Pengumuman Sendiri | Pengumuman Sendiri | Pengumuman Sendiri | Pengumuman Sendiri | ❌ |
| Klik Notifikasi Langsung ke Halaman Detail | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Hapus Notifikasi Permanen dari Server | ✅ | ❌ *(Sembunyi Lokal)* | ❌ *(Sembunyi Lokal)* | ❌ *(Sembunyi Lokal)* | ❌ *(Sembunyi Lokal)* | ❌ *(Sembunyi Lokal)* | ❌ *(Sembunyi Lokal)* |
| **Agenda Rapat & Presensi** | | | | | | | |
| Melihat Jadwal Agenda & Ekspor Rekap PDF/CSV | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Membuat Agenda Rapat Baru | ✅ | ✅ | ✅ | ✅ | ❌ | ❌ | ❌ |
| Tampilkan, Aktif/Nonaktifkan & Regenerasi QR | ✅ | ✅ | ✅ | ✅ | ❌ | ❌ | ❌ |
| Edit Manual Status Hadir Anggota (`Hadir/Izin/Tidak Hadir`) | ✅ | ✅ | ✅ | ✅ | ❌ | ❌ | ❌ |
| Hapus Agenda Rapat | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Scan QR Presensi & Masuk Daftar Hadir | ❌ *(Dikecualikan)* | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| **Transparansi Keuangan Kas** | | | | | | | |
| Melihat Saldo, Grafik Tren & Riwayat Kas | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Ekspor Laporan Kas (PDF Berkop & CSV) | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Catat Transaksi Kas Baru (Masuk / Keluar) | ✅ | ❌ | ❌ | ❌ | ✅ | ✅ | ❌ |
| Edit & Hapus Transaksi Kas | ✅ | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ |
| **Polling Terbuka** | | | | | | | |
| Buat Polling (2–8 Opsi) & Buka/Tutup Polling | ✅ | ✅ | ✅ | ✅ | ❌ | ❌ | ❌ |
| Isi Suara & Komentar pada Polling Terbuka | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Ubah Jawaban & Komentar Sendiri *(Saat Terbuka)* | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Lihat Daftar Pemilih & Komentar Secara Terbuka | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Hapus Suara/Komentar Pemilih Individual | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Hapus Polling Secara Keseluruhan | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| **Administrasi Super Admin** | | | | | | | |
| Buat Akun Baru, Ubah Role & Aktif/Nonaktif Akun | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Ubah Username Akun Anggota & Sendiri | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Atur Versi Terbaru & Tautan Update Google Drive | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Lihat & Unduh Daftar Anggota (PDF / Excel `.xlsx`, tanpa Super Admin) | ✅ | ✅ *(Baca & Unduh)* | ✅ *(Baca & Unduh)* | ✅ *(Baca & Unduh)* | ✅ *(Baca & Unduh)* | ❌ | ❌ |
| Template CSV & Impor Massal Akun CSV | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Reset Password Sementara Akun Langsung di Aplikasi | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Proses Permintaan *Lupa Password?* Masuk | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Hapus Akun Anggota | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Lihat, Filter, Ekspor PDF & Hapus Audit Log | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Bersihkan Database Menyeluruh (Sisakan Super Admin) | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |

---

## 3. Panduan Fitur Umum (Semua Peran)

### A. Masuk (*Login*), Wajib Ganti Password & Lupa Password
1. Buka aplikasi **Bamper Connect**, masukkan **Username** (huruf/angka/titik/garis bawah) dan **Password** pada kolom beroutline yang tersedia, lalu ketuk **Masuk**.
2. **Wajib Ganti Password Awal:** Jika akun baru dibuat oleh Super Admin atau baru saja di-reset dengan *password sementara*, dialog **Ganti Password Baru** akan muncul secara otomatis setelah login. Buat password baru minimal 6 karakter sebelum melanjutkan.
3. **Lupa Password?:** Jika lupa kata sandi sebelum login, ketuk **Lupa Password?** pada layar masuk, isi username, nama lengkap, dan catatan/kontak, lalu kirim. Permintaan akan masuk langsung ke antrean **Kelola Akun** milik Super Admin.

### B. Beranda, Banner Pembaruan & Notifikasi Interaktif
1. Di bagian atas **Beranda**, pengguna melihat nama tampilan, badge peran, ikon **Lonceng Notifikasi** (dengan badge jumlah notifikasi baru), dan ikon **Pengaturan Profil**.
2. Jika `SUPER_ADMIN` telah merilis versi aplikasi yang lebih baru, muncul **Banner Update Aplikasi** otomatis di Beranda dengan tombol **Unduh APK** serta tombol tutup **`X`** untuk menyembunyikan banner untuk versi tersebut hingga ada versi yang lebih baru.
3. Mengetuk ikon **Lonceng** membuka daftar notifikasi organisasi.
4. **Klik Langsung ke Tujuan:** Mengetuk salah satu notifikasi (atau mengetuk notifikasi sistem di bar status Android) akan otomatis mengarahkan aplikasi ke halaman terkait dan membuka detailnya (detail Pengumuman, detail Agenda, detail Transaksi Kas, rincian Pemilih Polling, atau dialog Cek Update Aplikasi).

### C. Ubah Nama Profil, Tema, Kata Sandi & Cek Update Aplikasi
1. Ketuk ikon **Roda Gigi (⚙️)** di kanan atas Beranda untuk membuka **Pengaturan Profil**.
2. **Ubah Nama Tampilan:** Ketuk ikon pensil di samping nama atau tombol **Ubah Nama Profil**. Masukkan nama tampilan baru lalu simpan. Bagi non-Super Admin, kolom `@username` ditampilkan dalam keadaan terkunci (*read-only*)—hanya **`SUPER_ADMIN`** yang dapat mengubah `@username`.
3. **Tampilan Tema:** Pilih **Otomatis** (mengikuti sistem Android), **Mode Gelap**, atau **Mode Terang**.
4. **Ganti Password Akun:** Ketuk **Ganti Password Akun** untuk memperbarui kata sandi Anda kapan saja.
5. **Cek Update Aplikasi (Google Drive):** Ketuk **Cek Update Aplikasi** untuk memeriksa ke server apakah terdapat versi aplikasi lebih baru. Bila tersedia pembaruan, dialog menampilkan versi terbaru, catatan rilis, dan tombol **Unduh di Google Drive** yang membuka tautan resmi APK di browser/Google Drive. *(Khusus `SUPER_ADMIN`, tersedia pula tombol **Atur Link Update (Google Drive)**).*
6. Di bagian paling bawah sheet profil tertera informasi versi aplikasi terpasang (misalnya **Bamper Connect • Versi 1.0 • © Bamper 08**).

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
   - **Tambah Akun Baru:** Ketuk **Tambah Akun**, isi Nama Lengkap, Username, Password Sementara (minimal 6 karakter), lalu pilih Peran (`KETUA`, `WAKIL_KETUA`, `SEKRETARIS`, `BENDAHARA`, `BENDAHARA_RT`, atau `ANGGOTA`). Akun baru otomatis berstatus wajib ganti password saat login pertama.
   - **Unduh Daftar Anggota (PDF Berkop & Excel `.xlsx`):** Ketuk tombol **Unduh Daftar** untuk menyimpan atau membagikan daftar anggota sesuai pencarian dan filter jabatan yang aktif dalam format **PDF (berkop resmi BAMPER '08)** atau **File Excel (`.xlsx`)**; akun `SUPER_ADMIN` dikecualikan otomatis dari file ekspor.
   - **Unduh Template CSV:** Ketuk tombol **Template CSV** untuk menyimpan atau membagikan berkas contoh berkolom `username,nama_lengkap,role,password_sementara` (`Template_Impor_Anggota_BAMPER08.csv`). Nilai `role` yang valid: `ANGGOTA`, `BENDAHARA_RT`, `BENDAHARA`, `SEKRETARIS`, `WAKIL_KETUA`, `KETUA` (kosong otomatis dianggap `ANGGOTA`; `SUPER_ADMIN` ditolak pada impor massal).
   - **Impor Akun Massal via CSV:** Ketuk **Impor CSV**, pilih berkas `.csv` dari perangkat (mendukung pemisah `,` maupun `;`), lalu periksa **Pratinjau Impor CSV** yang memisahkan baris siap diimpor dan baris yang dilewati beserta alasannya (seperti username duplikat atau format tidak valid). Isi **Password Default Cadangan (min. 6 karakter)** untuk baris CSV yang mengosongkan kolom `password_sementara`, lalu ketuk **Impor Akun**. Setelah selesai, aplikasi menampilkan **Ringkasan Impor CSV** berisi jumlah akun berhasil dibuat dan daftar baris yang dilewati.
   - **Ubah Username, Peran, Status Aktif & Hapus Akun:** Ketuk ikon edit pada kartu akun (termasuk kartu akun Super Admin sendiri) untuk **mengubah `username`** secara atomik (otomatis memindahkan pemetaan login tanpa merusak kata sandi atau riwayat presensi/voting), mengubah nama tampilan, jabatan, mengaktifkan/menonaktifkan akun, mewajibkan ganti password, atau menghapus akun anggota.
   - **Reset Password Sementara di Aplikasi:** Untuk mengganti password anggota tanpa membuka Firebase Console, ketuk **Reset Password** pada kartu permintaan lupa password atau dari dialog edit akun, lalu masukkan **Password Sementara Baru (min. 6 karakter)**. Saat anggota login dengan password sementara tersebut, aplikasi mewajibkan mereka membuat password baru sendiri.
   - **Kelola Permintaan Lupa Password:** Antrean permintaan dari layar login muncul di bagian atas *Kelola Akun* lengkap dengan tombol **Reset Password**, **Tandai Selesai**, dan **Hapus**.
   - **Atur Pembaruan Aplikasi (Google Drive):** Pada kartu **Pembaruan Aplikasi (Google Drive)** di sub-tab *Kelola Akun* (atau dari *Pengaturan Profil*), ketuk **Atur Link Update**, lalu masukkan **Kode Versi (`versionCode`)**, **Nama Versi (`versionName`)**, tautan Google Drive berawalan `https://...`, dan catatan rilis. Opsional, centang kirim notifikasi agar seluruh anggota mendapat pemberitahuan versi terbaru dan banner unduh di Beranda. Jika ingin mencabut notifikasi update yang sudah terpasang, tekan **Hapus Info & Notifikasi Update** untuk menghapus banner, status update server, dan notifikasi lonceng sekaligus.
4. **Audit Log Sistem (Tab Kelola → Chip `Audit Log`):**
   - **Filter Kategori:** Saring catatan berdasarkan **Semua**, **Akun & Reset**, **Keuangan**, **Agenda & QR**, atau **Polling & Info**.
   - **Ekspor PDF Audit Log:** Ketuk **Ekspor PDF** untuk menyimpan atau membagikan PDF berkop resmi BAMPER '08 yang isinya otomatis mengikuti filter kategori Audit Log yang sedang aktif.
   - **Hapus Audit Log:** Ketuk ikon tempat sampah pada satu catatan untuk menghapus per item, atau ketuk **Bersihkan Semua** untuk mengosongkan seluruh catatan Audit Log setelah konfirmasi.
5. **Kendali Penuh & Moderasi Data:**
   - **Agenda & Kas:** Membuat dan menghapus agenda rapat, mengedit manual presensi anggota, serta mencatat/mengedit/menghapus transaksi kas.
   - **Polling & Moderasi Suara:** Membuat polling, menutup/membuka kembali polling, menghapus polling, serta **menghapus jawaban & komentar pemilih secara individual** melalui dialog *Lihat Pemilih* (jumlah suara opsi & total suara otomatis berkurang secara atomik).
   - **Pengumuman & Notifikasi:** Membuat, menyematkan, dan menghapus pengumuman siapa pun serta menghapus notifikasi secara permanen dari server.
6. **Pembersihan Database Menyeluruh (`Zona Berbahaya • Reset Database`):**
   - **Kapan Digunakan:** Saat `SUPER_ADMIN` ingin mengosongkan seluruh data uji coba atau data periode lama sebelum aplikasi dipakai resmi oleh anggota.
   - **Langkah Eksekusi:**
     1. Login menggunakan akun `SUPER_ADMIN` utama yang ingin dipertahankan, lalu buka tab **Kelola** → chip **Kelola Akun**.
     2. Gulir ke kartu merah **Zona Berbahaya • Reset Database** di bagian paling bawah, lalu ketuk **Bersihkan Database (Sisakan Super Admin)**.
     3. Periksa rincian data yang dihapus, ketik kata kunci konfirmasi **`BERSIHKAN`**, lalu ketuk **Hapus & Reset Sekarang**.
   - **Dampak Pembersihan di Cloud Firestore:**
     - **Dihapus permanen dari server:** Seluruh akun anggota & pengurus serta akun Super Admin lain (selain sesi yang sedang login), **seluruh pemetaan `usernames` termasuk dokumen yatim**, seluruh agenda & presensi QR, seluruh transaksi kas (ringkasan kas otomatis disetel ke **`Rp 0`** / `0` transaksi), seluruh polling & voting, pengumuman, notifikasi, permintaan reset password, dan seluruh **Audit Log** (`0` catatan).
     - **Tetap dipertahankan & terverifikasi server:** Hanya **1 akun Super Admin yang sedang login**, pemetaan *username*-nya, dan metadata *bootstrap* aplikasi yang disisakan.
   - **Penanganan Akun Lama di Firebase Console → Authentication:**
     - Secara sistem keamanan Firebase, aplikasi Android tidak diizinkan menghapus kredensial Authentication milik pengguna lain (hanya dapat membersihkan Cloud Firestore). Akun yang dihapus dari Firestore tetap otomatis kehilangan akses membaca/menulis data aplikasi.
     - Setelah reset selesai, dialog hasil menampilkan **Email Auth** dan **UID** milik Super Admin aktif beserta tombol **Salin Email / Salin UID**. Jika ingin daftar di **Firebase Console → Authentication → Users** ikut kosong, hapus seluruh akun lama di sana **kecuali** Email/UID Super Admin tersebut.
     - **Pendaftaran Ulang Username Lama:** Apabila di kemudian hari *username* anggota yang sebelumnya dibersihkan ingin didaftarkan kembali (meskipun akun Auth lamanya belum dihapus dari Firebase Console), `SUPER_ADMIN` tetap dapat membuat ulang atau mengimpor akun lewat CSV seperti biasa—sistem otomatis menyiapkan kredensial baru tanpa bentrok.

> **Catatan Khusus Super Admin:** Akun `SUPER_ADMIN` dikecualikan dari daftar peserta rapat, ekspor rekap kehadiran anggota, daftar anggota pengurus, ekspor daftar anggota (PDF & Excel `.xlsx`), serta fitur Scan QR mandiri agar statistik dan daftar anggota murni mencerminkan pengurus dan anggota.

---

### 4.2 Ketua (`KETUA`)

**Peran:** Pimpinan organisasi yang memantau keseluruhan aktivitas kas, agenda, komunikasi resmi, serta keputusan polling anggota.

<p align="center">
  <img src="docs/images/role_ketua.jpg" alt="Mockup Layar Ketua - Beranda & Pengumuman" width="320" />
</p>

#### Kemampuan & Langkah Penggunaan Utama
1. **Beranda Eksekutif & Akses Cepat Ketua:**
   - Memantau ringkasan kas (saldo, grafik tren, pemasukan & pengeluaran), agenda aktif, serta polling terbaru langsung dari **Beranda**.
   - Tersedia kotak akses cepat 2×2: **Scan QR** (presensi rapat), **QR & Hadir** (kelola agenda), **Pengumuman** (kirim info resmi), dan **Daftar Anggota** (langsung menuju sub-tab lihat & unduh daftar anggota).
2. **Mengirim & Menyematkan Pengumuman:**
   - Ketuk tombol **Buat** di bagian *Pengumuman Organisasi* (atau lewat Akses Cepat), isi judul & isi pengumuman, aktifkan sakelar **Sematkan** bila penting agar tampil di urutan teratas, lalu kirim. Ketua dapat menyematkan atau menghapus pengumuman yang dibuatnya sendiri.
3. **Mengelola Agenda Rapat, QR & Presensi Manual (Tab `Kelola`):**
   - Ketuk tombol `+` di kanan bawah untuk membuat agenda rapat baru (Judul, Agenda Pembahasan, Lokasi, pilihan cepat atau **Kalender** tanggal kegiatan, **Jam Mulai fleksibel** hingga menit melalui chip cepat, dial jam, maupun ketik angka 24 jam, serta status QR aktif).
   - Ketuk **Tampilkan QR** pada agenda untuk memproyeksikan kode QR presensi, mengaktifkan/mematikan sesi QR, atau menekan **Regenerasi Token QR** untuk memperbarui token.
   - Ketuk **Daftar Hadir** untuk melihat daftar anggota dan mengubah status kehadiran secara manual (`Hadir`, `Izin`, `Tidak Hadir`) beserta catatan.
4. **Membuat & Mengelola Polling Terbuka (Tab `Polling`):**
   - Ketuk tombol `+`, tulis pertanyaan, deskripsi, 2–8 pilihan jawaban, dan aktifkan/nonaktifkan izin komentar anggota.
   - Ketua dapat mengubah status polling menjadi **Tutup Polling** atau **Buka Kembali** kapan saja.
5. **Lihat & Unduh Daftar Anggota (Sub-tab `Daftar Anggota` / Akses Cepat Beranda):**
   - Ketuk **Daftar Anggota** di Beranda atau buka tab **Kelola → Daftar Anggota** untuk melihat ringkasan jumlah anggota, mencari nama/`@username`, menyaring per jabatan, serta mengunduh/membagikan **PDF berkop BAMPER '08** atau **File Excel (`.xlsx`)** (akun `SUPER_ADMIN` otomatis dikecualikan).
6. **Presensi Pribadi, Kas & Voting:**
   - Menggunakan tombol **Scan QR** di tengah *Capsule Dock* untuk melakukan presensi pribadi, memantau serta mengekspor laporan **Kas** (tanpa hak mengubah transaksi), dan berpartisipasi mengisi/mengubah suara pada **Polling Terbuka**.

---

### 4.3 Wakil Ketua (`WAKIL_KETUA`)

**Peran:** Pendamping pimpinan organisasi dengan hak akses operasional yang setara dengan Ketua dalam pengelolaan agenda rapat, kode QR presensi, koreksi kehadiran, pengumuman resmi, dan polling terbuka.

#### Kemampuan & Langkah Penggunaan Utama
1. **Beranda & Akses Cepat Wakil Ketua:**
   - Memantau ringkasan kas (saldo, grafik tren, pemasukan & pengeluaran), agenda aktif, serta polling terbaru langsung dari **Beranda**.
   - Tersedia akses cepat utama 2×2: **Scan QR** (presensi rapat pribadi), **QR & Hadir** (kelola agenda & presensi anggota), **Pengumuman** (kirim info resmi), dan **Daftar Anggota** (langsung menuju sub-tab lihat & unduh daftar anggota).
2. **Mengirim & Menyematkan Pengumuman:**
   - Ketuk **Buat** di bagian *Pengumuman Organisasi* (atau lewat Akses Cepat), isi judul dan isi pengumuman, aktifkan sakelar **Sematkan** bila diperlukan, lalu kirim. Wakil Ketua dapat menyematkan atau menghapus pengumuman miliknya sendiri.
3. **Mengelola Agenda Rapat, QR & Presensi Manual (Tab `Kelola`):**
   - Ketuk tombol `+` di kanan bawah untuk membuat agenda rapat baru (Judul, Agenda Pembahasan, Lokasi, tanggal kalender bebas, jam mulai fleksibel hingga menit, serta status QR aktif).
   - Ketuk **Tampilkan QR** untuk menampilkan kode QR presensi, mengaktifkan/mematikan sesi QR, atau menekan **Regenerasi Token QR**.
   - Ketuk **Daftar Hadir** untuk mengedit manual status kehadiran anggota (`Hadir`, `Izin`, `Tidak Hadir`) beserta catatan serta mengekspor rekap PDF/CSV.
4. **Membuat & Mengelola Polling Terbuka (Tab `Polling`):**
   - Ketuk tombol `+`, tulis pertanyaan, deskripsi, 2–8 pilihan jawaban, dan atur izin komentar anggota, serta tutup atau buka kembali polling kapan saja.
5. **Lihat & Unduh Daftar Anggota (Sub-tab `Daftar Anggota` / Akses Cepat Beranda):**
   - Sama seperti Ketua, Wakil Ketua dapat membuka **Kelola → Daftar Anggota** untuk mencari/menyaring anggota dan mengunduh daftar ke **PDF** atau **Excel (`.xlsx`)** tanpa menyertakan `SUPER_ADMIN`.
6. **Presensi Pribadi, Kas & Voting:**
   - Menggunakan tombol **Scan QR** di tengah *Capsule Dock* untuk presensi pribadi, memantau serta mengekspor laporan **Kas** (tanpa hak mengubah transaksi), dan berpartisipasi mengisi/mengubah suara pada **Polling Terbuka**.

---

### 4.4 Sekretaris (`SEKRETARIS`)

**Peran:** Pengelola administrasi rapat, kesekretariatan, kode QR presensi, rekap kehadiran anggota, pengumuman, dan polling.

<p align="center">
  <img src="docs/images/role_sekretaris.jpg" alt="Mockup Layar Sekretaris - Agenda & Presensi" width="320" />
</p>

#### Kemampuan & Langkah Penggunaan Utama
1. **Membuat & Mengelola Agenda Rapat (Tab `Kelola`):**
   - Ketuk tombol `+` untuk menjadwalkan rapat baru, memilih lokasi, menentukan tanggal lewat chip cepat atau **Kalender**, serta mengatur **Jam Mulai** secara fleksibel (chip cepat, dial jam, atau ketik jam & menit 24 jam), lalu langsung menghasilkan kode QR presensi rapat.
2. **Menampilkan & Mengontrol Sesi QR Presensi:**
   - Ketuk **Tampilkan QR** pada kartu agenda untuk memunculkan QR beresolusi tinggi yang siap dipindai anggota.
   - Gunakan sakelar **QR Aktif** untuk membuka atau menutup sesi scan, atau tekan **Regenerasi QR** apabila kode perlu diperbarui demi keamanan.
3. **Koreksi Presensi Manual & Daftar Hadir:**
   - Ketuk **Daftar Hadir** untuk memantau seluruh pengurus dan anggota (`SUPER_ADMIN` otomatis tidak diikutsertakan dalam daftar hadir).
   - Ketuk tombol edit pada baris anggota untuk menetapkan status **Hadir**, **Izin**, atau **Tidak Hadir** beserta keterangan (misalnya alasan izin).
4. **Ekspor Rekap Presensi Resmi (PDF & CSV):**
   - Ketuk **Ekspor** pada kartu agenda atau dari dalam lembar Daftar Hadir untuk menyimpan atau membagikan laporan rekapitulasi kehadiran dalam format **PDF (berkop BAMPER '08)** atau **CSV**.
5. **Daftar Anggota, Pengumuman, Polling & Aktivitas Anggota:**
   - Sekretaris dapat membuka **Kelola → Daftar Anggota** (atau lewat akses cepat **Daftar Anggota** di Beranda) untuk melihat dan mengunduh daftar anggota ke **PDF** atau **Excel (`.xlsx`)** tanpa menyertakan akun `SUPER_ADMIN`.
   - Sekretaris berwenang membuat **Pengumuman** (dan mengelola pengumuman miliknya sendiri), membuat serta membuka/menutup **Polling Terbuka**, memantau serta mengekspor **Transparansi Kas**, dan melakukan **Scan QR** untuk presensi dirinya sendiri.

---

### 4.5 Bendahara (`BENDAHARA`)

**Peran:** Pengelola penuh transparansi keuangan organisasi yang mencatat, menyunting, menghapus, dan melaporkan seluruh mutasi kas.

<p align="center">
  <img src="docs/images/role_bendahara.jpg" alt="Mockup Layar Bendahara - Transparansi Kas" width="320" />
</p>

#### Kemampuan & Langkah Penggunaan Utama
1. **Memantau Ringkasan & Grafik Tren Kas (Tab `Kas`):**
   - Kartu utama menampilkan **Saldo Kas Saat Ini**, grafik gelombang arus kas, total **Pemasukan**, total **Pengeluaran**, serta nama pencatat pembaruan terakhir.
2. **Mencatat Transaksi Pemasukan / Pengeluaran:**
   - Ketuk tombol `+` emas di kanan bawah (yang posisinya aman di atas *Capsule Dock*).
   - Pilih jenis mutasi (**Pemasukan** atau **Pengeluaran**), isi judul transaksi, nominal Rupiah (otomatis terformat awalan `Rp ` dan pemisah titik per tiga digit saat diketik), **Tanggal Transaksi** (*Hari Ini*, *Kemarin*, atau pilih lewat **Kalender** maksimal hari ini agar dana yang masuk sebelum rapat tetap tercatat kronologis), kategori (misalnya *Iuran Anggota*, *Konsumsi Rapat*, *Donasi*), dan catatan tambahan, lalu simpan. Saldo kas akan diperbarui secara atomik di server.
3. **Menyaring, Melihat Detail, Mengedit & Menghapus Mutasi:**
   - Gunakan filter jenis (**Semua**, **Masuk**, **Keluar**) serta filter **Bulan** untuk menelusuri riwayat transaksi.
   - Ketuk kartu transaksi untuk melihat detail lengkap, ketuk ikon **Pensil** untuk mengoreksi data/nominal transaksi, atau ikon **Tempat Sampah** untuk menghapus transaksi beserta penyesuaian saldo otomatis.
4. **Ekspor Laporan Keuangan (PDF & CSV):**
   - Ketuk tombol **Ekspor** di pojok kanan atas tab *Kas* untuk menyimpan atau membagikan laporan keuangan resmi berkop **BAMPER '08** (PDF) maupun tabel **CSV**.
5. **Daftar Anggota, Pengumuman, Presensi & Polling:**
   - Melalui akses cepat **Daftar Anggota** di Beranda maupun tab **Kelola → Daftar Anggota**, Bendahara dapat melihat direktori anggota (tanpa `SUPER_ADMIN`) dan mengunduhnya ke **PDF** atau **Excel (`.xlsx`)**.
   - Melalui Akses Cepat **Pengumuman** di Beranda, Bendahara dapat mengirim pengumuman resmi (seperti informasi iuran/kas). Bendahara juga tetap dapat melakukan **Scan QR** presensi, melihat jadwal **Agenda**, dan mengisi/mengubah suara pada **Polling Terbuka**.

---

### 4.6 Bendahara RT (`BENDAHARA_RT`)

**Peran:** Bendahara tingkat RT yang bertugas mencatat mutasi pemasukan dan pengeluaran kas baru serta menyiarkan pengumuman organisasi, tanpa kewenangan mengubah atau menghapus riwayat transaksi yang sudah tersimpan.

#### Kemampuan & Langkah Penggunaan Utama
1. **Mencatat Pemasukan & Pengeluaran Kas Baru (Tab `Kas`):**
   - Ketuk tombol `+` di kanan bawah (atau Akses Cepat **Kelola Kas** di Beranda) untuk membuka formulir pencatatan transaksi.
   - Pilih jenis mutasi (**Pemasukan** atau **Pengeluaran**), isi judul, nominal Rupiah (otomatis terformat awalan `Rp ` dan pemisah titik ribuan saat diketik), **Tanggal Transaksi** (*Hari Ini*, *Kemarin*, atau pilih lewat **Kalender** maksimal hari ini untuk mencatat pemasukan pra-rapat sesuai urutan tanggal sebenarnya), kategori, dan catatan tambahan, lalu simpan.
   - **Batasan Keamanan:** Demi menjaga integritas pembukuan, tombol **Edit** dan **Hapus** transaksi tidak tersedia bagi `BENDAHARA_RT`—koreksi atau penghapusan transaksi hanya dapat dilakukan oleh **Bendahara** utama atau **Super Admin**.
2. **Memantau & Mengekspor Laporan Kas:**
   - Memantau saldo kas, grafik tren, menyaring riwayat per jenis/bulan, serta mengekspor laporan PDF berkop resmi atau CSV.
3. **Membuat & Mengelola Pengumuman Organisasi:**
   - Sama seperti Bendahara utama, `BENDAHARA_RT` dapat membuat, menyematkan (*Pin*), atau menghapus pengumuman miliknya sendiri di Beranda.
4. **Presensi & Polling Anggota:**
   - Melakukan **Scan QR** untuk presensi kehadiran pribadi, melihat jadwal **Agenda**, dan mengisi/mengubah suara pada **Polling Terbuka**.

---

### 4.7 Anggota (`ANGGOTA`)

**Peran:** Peserta aktif organisasi yang melakukan presensi rapat melalui QR, memantau transparansi kas dan jadwal rapat, serta berpartisipasi aktif dalam polling terbuka.

<p align="center">
  <img src="docs/images/role_anggota.jpg" alt="Mockup Layar Anggota - Polling Terbuka" width="320" />
</p>

#### Kemampuan & Langkah Penggunaan Utama
1. **Presensi Cepat via Scan QR:**
   - Ketuk tombol **Scan QR** emas di tengah *Capsule Dock* (atau dari Akses Cepat di Beranda).
   - Berikan izin kamera saat diminta, lalu arahkan kamera ke kode QR yang ditampilkan oleh Ketua, Wakil Ketua, atau Sekretaris. Gunakan ikon **Senter** di kanan atas bila ruangan redup. Status kehadiran otomatis tercatat **Hadir**.
2. **Berpartisipasi & Mengubah Jawaban di Polling Terbuka (Tab `Polling`):**
   - Ketuk **Pilih / Beri Suara** pada kartu polling berstatus **Terbuka**, pilih opsi jawaban, dan tuliskan komentar bila diizinkan.
   - **Ubah Jawaban & Komentar:** Selama polling masih berstatus **Terbuka**, Anda dapat menekan tombol **Ubah Suara** untuk mengganti pilihan atau memperbarui komentar Anda. Jika polling sudah berstatus **Ditutup**, jawaban terkunci dan tidak dapat diubah lagi.
   - Ketuk **Lihat Pemilih** untuk melihat perolehan suara serta komentar terbuka dari seluruh anggota.
3. **Memantau Kas, Agenda & Pengumuman:**
   - Tab **Kas:** Memantau saldo, grafik arus kas, detail transaksi, serta mengekspor laporan PDF/CSV untuk transparansi bersama.
   - Tab **Kelola:** Melihat jadwal rapat beserta detail lokasi/waktu serta mengekspor rekap presensi.
   - **Beranda & Notifikasi:** Membaca pengumuman penting, melihat banner jika ada pembaruan versi aplikasi, dan mengetuk notifikasi untuk langsung membuka detail informasi terkait.
4. **Pengaturan Profil & Cek Update Aplikasi:**
   - Melalui ikon **Pengaturan (⚙️)** di Beranda, Anggota dapat mengubah **Nama Tampilan** sendiri (dengan `@username` tetap terkunci—hubungi `SUPER_ADMIN` jika perlu ubah username), mengganti **Tema**, memperbarui **Password Akun**, dan menekan **Cek Update Aplikasi** untuk mengunduh versi terbaru lewat Google Drive.

---

## 5. Penanganan Kendala Umum (Troubleshooting)

| Kendala | Penyebab Umum | Solusi |
| :--- | :--- | :--- |
| **Lupa kata sandi saat login** | Kata sandi akun lupa atau belum diganti | Ketuk **Lupa Password?** pada layar masuk untuk mengirim permintaan ke `SUPER_ADMIN`. Setelah `SUPER_ADMIN` menyetel password sementara baru di aplikasi, login lalu buat password baru Anda. |
| **Ingin mengubah `@username` akun** | Hanya `SUPER_ADMIN` yang memiliki izin mengubah username | Hubungi `SUPER_ADMIN` agar mengubahnya lewat tab **Kelola → Kelola Akun → Edit Akun**. Setelah diubah, masuklah menggunakan `username` baru dan kata sandi lama Anda. |
| **Muncul layar gagal memuat profil** | Koneksi internet terputus saat sinkronisasi awal | Periksa koneksi internet lalu ketuk **Muat Ulang Profil**. |
| **Scan QR gagal atau ditolak** | QR sudah dinonaktifkan, token diperbarui, atau akun berstatus nonaktif | Pastikan Ketua/Wakil Ketua/Sekretaris masih mengaktifkan sesi QR dan Anda memindai QR versi terbaru, atau hubungi `SUPER_ADMIN` jika akun dinonaktifkan. |
| **Tombol `Ubah Suara` pada Polling tidak muncul** | Polling sudah ditutup oleh Ketua/Wakil Ketua/Sekretaris/Super Admin | Pengubahan pilihan dan komentar hanya diizinkan selama polling berstatus **Terbuka**. |
| **Menu `Scan QR` tidak muncul di akun Super Admin** | Kebijakan sistem mengecualikan `SUPER_ADMIN` dari daftar hadir | Ini perilaku normal. Gunakan akun peran `KETUA`, `WAKIL_KETUA`, `SEKRETARIS`, `BENDAHARA`, `BENDAHARA_RT`, atau `ANGGOTA` untuk presensi QR mandiri. |
| **Menu `Cek Update Aplikasi` menampilkan belum ada konfigurasi / tautan gagal** | `SUPER_ADMIN` belum mengatur versi dan link Google Drive | Minta `SUPER_ADMIN` membuka **Kelola Akun → Atur Link Update** (atau **Pengaturan Profil → Atur Link Update**) lalu mengisi versi terbaru dan tautan Google Drive `https://...` yang dapat diakses publik (*Anyone with the link*). |
| **Sebagian baris CSV dilewati saat impor akun** | Username duplikat, format tidak valid, atau kolom wajib kosong | Periksa daftar alasan pada dialog **Ringkasan Impor CSV**, perbaiki baris terkait pada berkas CSV Anda (atau unduh ulang **Template CSV**), lalu unggah kembali hanya baris yang diperbaiki. |
| **Ingin mengosongkan seluruh data uji coba agar hanya tersisa Super Admin** | Data uji coba masih tersimpan di Cloud Firestore | Masuk sebagai `SUPER_ADMIN` utama → tab **Kelola** → **Kelola Akun** → ketuk **Bersihkan Database (Sisakan Super Admin)** pada kartu *Zona Berbahaya*, ketik **`BERSIHKAN`**, lalu konfirmasi. Saldo kas otomatis menjadi `Rp 0`, seluruh Audit Log & dokumen `usernames` yatim bersih, dan hanya `SUPER_ADMIN` aktif yang tersisa di Firestore. |
| **Akun user lama masih terlihat di Firebase Console → Authentication setelah reset database** | Firebase Auth SDK klien Android hanya dapat menghapus data Firestore, bukan akun Authentication user lain | Ini normal dan akun lama tersebut sudah tidak memiliki akses data di Firestore. Jika ingin daftar Authentication di Firebase Console juga bersih total, salin **Email Auth / UID** Super Admin aktif pada dialog hasil reset, lalu buka **Firebase Console → Authentication → Users** dan hapus akun lama selain Email/UID tersebut. |
