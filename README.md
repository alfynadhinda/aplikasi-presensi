# Bamper Connect

Aplikasi Android resmi untuk pengelolaan organisasi **Muda-Mudi BAMPER '08 (Brigade Anak Muda Peduli Masyarakat)** yang dibangun menggunakan **Kotlin**, **Jetpack Compose (Material 3)**, dan **Firebase (Authentication & Cloud Firestore)**.

> **Versi Aplikasi:** 1.0 • **Hak Cipta:** © Bamper 08  
> 📖 **Panduan Lengkap Per Role & Ilustrasi Layar:** Lihat [DOKUMENTASI.md](DOKUMENTASI.md)

---

## Fitur Utama

1. **Autentikasi Berbasis Username & Manajemen Akun**
   - Masuk menggunakan `username` + kata sandi tanpa mengetik alamat email.
   - Alur *first-run bootstrap* untuk menginisialisasi akun `SUPER_ADMIN` pertama secara aman (`system_meta/bootstrap`).
   - Fitur **Lupa Password?** di layar login yang mengirim permintaan resmi ke `SUPER_ADMIN`.
   - **Reset Password Sementara di Aplikasi**: `SUPER_ADMIN` dapat mengatur ulang kata sandi sementara akun anggota langsung dari aplikasi (wajib diganti saat login berikutnya), tanpa perlu membuka Firebase Console.
   - **Ubah Username Khusus Super Admin**: Hanya `SUPER_ADMIN` yang dapat mengubah `username` akun anggota maupun `username`-nya sendiri secara atomik (`users` + pemetaan `usernames` tanpa memutus kata sandi); seluruh peran lain melihat `username` dalam keadaan terkunci.
   - **Manajemen Anggota Massal (`SUPER_ADMIN`) & Direktori Anggota (`KETUA`, `WAKIL_KETUA`, `SEKRETARIS`, `BENDAHARA`)**: `SUPER_ADMIN` mengelola pembuatan/perubahan akun, **Template CSV**, **Impor Akun Massal via CSV**, serta **Unduh Daftar Anggota** (**PDF berkop resmi** & **Excel `.xlsx`**). Peran `KETUA`, `WAKIL_KETUA`, `SEKRETARIS`, dan `BENDAHARA` memiliki akses baca-saja melalui sub-tab **Daftar Anggota** di menu **Kelola** serta kartu akses cepat di **Beranda** untuk mencari, menyaring, dan mengunduh daftar anggota ke **PDF** atau **Excel (`.xlsx`)** dengan akun `SUPER_ADMIN` otomatis dikecualikan.
   - **Pembersihan Database / Reset Produksi (`SUPER_ADMIN`)**: Tersedia kartu **Zona Berbahaya • Reset Database** di sub-tab **Kelola Akun** dengan konfirmasi ketik **`BERSIHKAN`** untuk mengosongkan seluruh data uji coba langsung dari server Firestore (seluruh akun lain termasuk Super Admin lama non-aktif, seluruh pemetaan `usernames` yatim, agenda, presensi, transaksi kas & saldo ke `Rp 0`, polling, pengumuman, notifikasi, permintaan reset sandi, dan Audit Log) serta memverifikasi hanya **1 akun Super Admin yang sedang login** yang tersisa, lengkap dengan panduan pembersihan sisa akun di **Firebase Console → Authentication**.
   - **Profil Mandiri & Cek Update Aplikasi**: Setiap pengguna dapat mengubah **nama tampilan** dan memeriksa pembaruan aplikasi (**Cek Update Aplikasi** → unduh APK terbaru via tautan Google Drive yang dipublikasikan `SUPER_ADMIN`) melalui Pengaturan Profil maupun banner pembaruan otomatis di Beranda.

2. **Beranda, Pengumuman & Pusat Notifikasi Interaktif**
   - Ringkasan kas organisasi, agenda rapat mendatang, polling terbuka terbaru, banner pembaruan aplikasi (saat versi baru tersedia), dan akses cepat sesuai peran akun.
   - **Pengumuman Organisasi**: `SUPER_ADMIN`, `KETUA`, `WAKIL_KETUA`, `SEKRETARIS`, `BENDAHARA`, dan `BENDAHARA_RT` dapat membuat dan menyematkan (*Pin*) pengumuman resmi untuk seluruh anggota aktif.
   - **Notifikasi Klik-Langsung ke Detail**: Mengetuk notifikasi di pusat notifikasi maupun notifikasi sistem Android akan mengarahkan pengguna langsung ke tab serta dialog detail terkait (Pengumuman, Agenda, Transaksi Kas, Polling, atau Info Pembaruan Aplikasi), didukung sinkronisasi latar belakang **WorkManager**.

3. **Agenda Rapat & Presensi Kode QR**
   - Pembuatan agenda rapat dengan **pemilihan tanggal kalender bebas** (selain chip *Hari Ini / Besok / Lusa / +7 Hari*) serta **jam mulai fleksibel hingga menit (`HH:mm`, 24 jam)** melalui dial jam atau input ketik angka ditambah chip cepat, lengkap dengan kode QR dinamis (`ZXing`) yang dapat diaktifkan, dinonaktifkan, maupun dibuat ulang (*Regenerate*).
   - Pemindaian QR presensi langsung menggunakan **CameraX** + **ML Kit Barcode Scanning** lengkap dengan kontrol lampu senter.
   - Edit manual status presensi anggota (`Hadir`, `Izin`, `Tidak Hadir`) beserta catatan oleh `SUPER_ADMIN`, `KETUA`, `WAKIL_KETUA`, dan `SEKRETARIS`.
   - Akun `SUPER_ADMIN` dikecualikan dari daftar peserta, rekap ekspor presensi, serta pemindaian QR mandiri, namun tetap memegang penuh kendali administrasi agenda dan koreksi presensi anggota.

4. **Transparansi Keuangan Kas**
   - Ringkasan saldo, total pemasukan, dan total pengeluaran secara atomik (`finance_summary/overview`) beserta grafik tren arus kas.
   - Pemilihan **tanggal transaksi kas** (*Hari Ini*, *Kemarin*, atau kalender hingga tanggal hari ini) agar pemasukan maupun pengeluaran yang terjadi sebelum atau sesudah rapat tercatat urut secara kronologis.
   - Filter transaksi berdasarkan jenis (`Semua`, `Masuk`, `Keluar`) dan periode bulan (12 bulan terakhir plus bulan transaksi lampau yang tercatat), serta tampilan detail transaksi.
   - Pencatatan, penyuntingan, dan penghapusan transaksi oleh `BENDAHARA` dan `SUPER_ADMIN`, serta pencatatan transaksi kas baru (pemasukan/pengeluaran) oleh `BENDAHARA_RT`, lengkap dengan awalan `Rp ` dan pemisah titik ribuan otomatis saat mengetik nominal.

5. **Polling Terbuka**
   - Pembuatan polling dengan 2–8 pilihan jawaban dan opsi komentar anggota oleh `SUPER_ADMIN`, `KETUA`, `WAKIL_KETUA`, dan `SEKRETARIS`.
   - Semua peran dapat memberikan suara, menulis komentar, serta **mengubah pilihan dan komentar** selama polling berstatus **Terbuka**.
   - Transparansi daftar pemilih lengkap dengan peran dan komentar; `SUPER_ADMIN` dapat menghapus polling maupun menghapus suara/komentar pemilih secara individual.

6. **Audit Log & Ekspor Laporan Resmi (PDF, Excel `.xlsx` & CSV)**
   - **Audit Log Khusus Super Admin**: Dilengkapi filter kategori (`Semua`, `Akun & Reset`, `Keuangan`, `Agenda & QR`, `Polling & Info`), ekspor **PDF berkop resmi** mengikuti filter aktif, serta hapus log per item atau **Bersihkan Semua**.
   - Ekspor **Daftar Anggota** (`SUPER_ADMIN`, `KETUA`, `WAKIL_KETUA`, `SEKRETARIS`, `BENDAHARA`) dalam format **PDF (berkop resmi BAMPER '08)** dan **File Excel asli (`.xlsx`)** tanpa menyertakan akun `SUPER_ADMIN`, serta ekspor laporan **Transparansi Kas** dan **Rekap Presensi Rapat** dalam format **PDF** maupun **CSV** (*Simpan ke perangkat* atau *Bagikan*).

7. **Antarmuka Modern, Tema Adaptif & Aksesibilitas**
   - Pilihan tema **Otomatis**, **Mode Gelap**, dan **Mode Terang** tersimpan di **DataStore Preferences**.
   - Navigasi bawah bergaya **Capsule Dock** dengan jarak aman agar tombol aksi mengambang (`+`) tidak tertimpa bilah navigasi.
   - Seluruh kolom isian dilengkapi garis tepi (*outline*) kontras tinggi dengan latar lembut agar mudah dikenali pengguna.

---

## Ringkasan Hak Akses Peran (RBAC)

| Fitur / Akses | `SUPER_ADMIN` | `KETUA` | `WAKIL_KETUA` | `SEKRETARIS` | `BENDAHARA` | `BENDAHARA_RT` | `ANGGOTA` |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| Ubah Nama Tampilan Profil Sendiri | Ya | Ya | Ya | Ya | Ya | Ya | Ya |
| Cek Update Aplikasi & Unduh APK (Google Drive) | Ya | Ya | Ya | Ya | Ya | Ya | Ya |
| Ubah Username Akun (Anggota & Sendiri) | Ya | - | - | - | - | - | - |
| Atur Versi Terbaru & Link Google Drive Update | Ya | - | - | - | - | - | - |
| Kelola Akun, Peran, Reset Password & Impor/Template CSV | Ya | - | - | - | - | - | - |
| Lihat & Unduh Daftar Anggota (PDF / Excel `.xlsx`, tanpa Super Admin) | Ya | Ya | Ya | Ya | Ya | - | - |
| Bersihkan Database Menyeluruh (Sisakan Super Admin) | Ya | - | - | - | - | - | - |
| Lihat, Ekspor PDF & Hapus Audit Log Sistem | Ya | - | - | - | - | - | - |
| Buat & Kelola Pengumuman | Ya | Ya | Ya | Ya | Ya | Ya | - |
| Buat Agenda & Kelola Kode QR Presensi | Ya | Ya | Ya | Ya | - | - | - |
| Edit Manual Presensi Anggota | Ya | Ya | Ya | Ya | - | - | - |
| Hapus Agenda, Polling & Notifikasi Permanen | Ya | - | - | - | - | - | - |
| Scan QR Presensi & Masuk Daftar Hadir | - | Ya | Ya | Ya | Ya | Ya | Ya |
| Catat Transaksi Kas Baru (Masuk / Keluar) | Ya | - | - | - | Ya | Ya | - |
| Edit & Hapus Transaksi Kas | Ya | - | - | - | Ya | - | - |
| Lihat Transparansi Kas & Ekspor PDF/CSV | Ya | Ya | Ya | Ya | Ya | Ya | Ya |
| Buat & Buka/Tutup Polling | Ya | Ya | Ya | Ya | - | - | - |
| Isi & Ubah Suara/Komentar (Saat Terbuka) | Ya | Ya | Ya | Ya | Ya | Ya | Ya |
| Hapus Suara Pemilih pada Polling | Ya | - | - | - | - | - | - |

> Matriks detail beserta langkah penggunaan tiap fitur tersedia di [DOKUMENTASI.md](DOKUMENTASI.md).

---

## Teknologi & Arsitektur

Aplikasi menerapkan arsitektur **MVVM (Model-View-ViewModel)** + **Repository Pattern** dengan aliran data reaktif berbasis Kotlin `StateFlow` dan `Flow`.

- **Platform & Bahasa**: Android 14+ (`minSdk = 34`, `targetSdk = 36`), Kotlin, Jetpack Compose, Material Design 3, Edge-to-Edge.
- **Backend & Keamanan**: Firebase Authentication, Cloud Firestore, serta validasi aturan keamanan zero-trust di `firestore.rules`.
- **QR & Kamera**: CameraX, Google ML Kit Barcode Scanning, ZXing Core.
- **Penyimpanan Lokal & Sinkronisasi**: Jetpack DataStore Preferences, WorkManager.
- **Pengujian**: JUnit, Robolectric, serta uji emulator aturan keamanan Firestore (`firestore.test.js`).

### Struktur Utama Proyek

```text
.
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/
│       │   ├── MainActivity.kt              # Entry point, sesi auth, navigasi tab & deep link notifikasi
│       │   ├── data/                        # Repository Firestore & DataStore
│       │   ├── model/                       # Model domain, enum peran & UI state
│       │   ├── service/                     # Ekspor PDF/Excel (.xlsx)/CSV & sinkronisasi notifikasi
│       │   ├── ui/
│       │   │   ├── components/              # CapsuleDockBar, grafik kas, komponen brand & field
│       │   │   ├── screens/                 # Auth, Home, Agenda (+Daftar Anggota), SuperAdmin (+Reset DB), AppUpdate, CSV Import, ScanQR, Finance, Poll
│       │   │   └── theme/                   # ColorScheme, Typography, Shapes
│       │   ├── util/                        # Helper jadwal, format Rupiah, pembanding versi update, writer XLSX, parser CSV & validasi
│       │   └── viewmodel/                   # AuthViewModel & MainFeatureViewModel
│       └── res/                             # String, tema, ikon adaptif & drawable
├── docs/
│   └── images/                              # Ilustrasi mockup UI per peran untuk dokumentasi
├── DOKUMENTASI.md                           # Panduan pengguna lengkap per role + screenshot
├── firebase-blueprint.json                  # Definisi skema entitas Firestore
├── firestore.rules                          # Aturan keamanan zero-trust Cloud Firestore
├── firestore.indexes.json                   # Indeks komposit Firestore
├── firestore.test.js                        # Uji unit aturan keamanan Firestore
├── metadata.json                            # Identitas proyek AI Studio ("Bamper Connect")
└── settings.gradle.kts                      # Konfigurasi proyek Gradle ("Bamper Connect")
```

---

## Koleksi Cloud Firestore

Definisi lengkap struktur data dan aturan validasinya tersedia pada `firebase-blueprint.json` dan `firestore.rules`:

- `/system_meta/bootstrap` — Pengunci inisialisasi `SUPER_ADMIN` pertama.
- `/system_meta/app_update` — Konfigurasi versi APK terbaru, catatan rilis, dan tautan unduh Google Drive yang dikelola oleh `SUPER_ADMIN`.
- `/users/{userId}` — Profil pengguna, username, peran (`role`), status aktif, dan `mustChangePassword`.
- `/usernames/{username}` — Pemetaan keunikan `username` ke `uid`.
- `/password_reset_requests/{requestId}` — Antrean permintaan reset password dari layar login untuk ditindaklanjuti `SUPER_ADMIN`.
- `/agendas/{agendaId}` & `/agendas/{agendaId}/attendances/{memberUid}` — Daftar agenda, sesi QR, dan catatan kehadiran per anggota.
- `/finance_summary/overview` & `/transactions/{transactionId}` — Ringkasan saldo atomik dan catatan transaksi kas.
- `/polls/{pollId}` & `/polls/{pollId}/votes/{voterUid}` — Polling terbuka dan pilihan suara (1 suara per pengguna, dapat diubah selama status Terbuka).
- `/announcements/{announcementId}` — Pengumuman organisasi untuk seluruh anggota aktif.
- `/notifications/{notificationId}` — Umpan notifikasi aktivitas dengan `referenceId` untuk navigasi detail.
- `/audit_logs/{logId}` — Jejak audit administratif & keuangan (dikelola eksklusif oleh `SUPER_ADMIN`).

---

## Build & Pengujian

### 1. Build APK Debug
```bash
./gradlew assembleDebug
```

### 2. Uji Unit & Aturan Keamanan Firestore
- Uji unit Android (JVM / Robolectric):
```bash
./gradlew :app:testDebugUnitTest
```
- Uji aturan keamanan Firestore (dengan Firebase Firestore Emulator aktif):
```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

### 3. Pembersihan Data Uji Coba (Sisakan Super Admin Aktif)
1. Login ke aplikasi **Bamper Connect** menggunakan akun `SUPER_ADMIN` yang ingin dipertahankan.
2. Buka tab **Kelola** → pilih chip **Kelola Akun**.
3. Gulir ke bagian paling bawah pada kartu **Zona Berbahaya • Reset Database**, lalu ketuk **Bersihkan Database (Sisakan Super Admin)**.
4. Periksa daftar data yang dihapus, ketik **`BERSIHKAN`** pada kolom konfirmasi, lalu ketuk **Hapus & Reset Sekarang**.
5. Aplikasi memverifikasi langsung ke server Firestore bahwa seluruh koleksi operasional, Audit Log, akun lain (termasuk Super Admin lama non-aktif), serta dokumen `usernames` yatim telah bersih dan tepat tersisa **1 akun Super Admin aktif** beserta pengunci `system_meta/bootstrap` (saldo kas kembali `Rp 0`).
6. *(Opsional untuk bersih total di Firebase Authentication)*: Karena SDK klien Android tidak dapat menghapus akun Auth pengguna lain secara langsung, salin **Email Auth** / **UID** Super Admin aktif dari dialog hasil reset, buka **Firebase Console → Authentication → Users**, lalu hapus akun lama selain Email/UID Super Admin tersebut. Meski tidak dihapus manual di Authentication, akun lama sudah tidak dapat mengakses data aplikasi karena profil Firestore-nya telah dihapus.

### 4. Publikasi Pembaruan APK via Google Drive (`SUPER_ADMIN`)
1. Unggah berkas APK rilis terbaru ke Google Drive dan aktifkan akses berbagi (*Anyone with the link can view*).
2. Buka aplikasi sebagai `SUPER_ADMIN`, masuk ke **Kelola → Kelola Akun → Atur Link Update** (atau melalui **Pengaturan Profil → Atur Link Update (Google Drive)**).
3. Isi **Kode Versi (`versionCode`)**, **Nama Versi (`versionName`)**, tempel tautan Google Drive `https://...`, tambahkan catatan rilis, dan centang opsi kirim notifikasi bila ingin langsung memberi tahu seluruh anggota. Untuk mencabut rilis beserta banner, status cek update, dan notifikasi loncengnya sekaligus, tekan **Hapus Info & Notifikasi Update**.
4. Anggota yang masih memakai versi lebih lama akan melihat **Banner Pembaruan** otomatis di **Beranda** (dapat ditutup per versi lewat tombol **`X`** hingga ada versi yang lebih baru) dan dapat mengecek status kapan saja lewat **Pengaturan Profil → Cek Update Aplikasi**.
