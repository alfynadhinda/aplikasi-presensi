# BAMPER CONNECT

Aplikasi Android resmi untuk pengelolaan organisasi **Muda-Mudi BAMPER '08 (Brigade Anak Muda Peduli Masyarakat)** yang dibangun dengan **Kotlin**, **Jetpack Compose (Material 3)**, dan **Firebase (Authentication & Cloud Firestore)**.

---

## Fitur Utama

1. **Autentikasi Berbasis Username & RBAC**
   - Masuk menggunakan `username` + kata sandi (tanpa perlu mengetik alamat email) yang dipetakan melalui Firebase Auth.
   - Alur *first-run bootstrap* untuk menginisialisasi akun `SUPER_ADMIN` pertama secara aman (`system_meta/bootstrap`).
   - Pengingat wajib ganti kata sandi pada login pertama (`mustChangePassword`) dan fitur ubah kata sandi mandiri.
   - Proteksi akses berbasis peran (*Role-Based Access Control*) dan pemuatan profil langsung terkonfirmasi dari server dengan tombol **Muat Ulang Profil**.

2. **Beranda, Pengumuman & Notifikasi Real-Time**
   - Ringkasan kondisi kas organisasi, agenda rapat mendatang, dan pengumuman resmi terbaru.
   - **Pengumuman Organisasi**: `SUPER_ADMIN`, `KETUA`, `SEKRETARIS`, dan `BENDAHARA` dapat membuat, menyematkan (*pin*), dan menghapus pengumuman yang diterima seluruh anggota aktif beserta notifikasi lokal otomatis.
   - **Pusat Notifikasi**: Umpan aktivitas real-time untuk agenda baru, pembaruan kas, polling terbuka, dan pengumuman, didukung sinkronisasi latar belakang via WorkManager.

3. **Agenda Rapat & Presensi Kode QR**
   - Pembuatan agenda rapat beserta sesi kode QR dinamis (`ZXing`) yang dapat diaktifkan/nonaktifkan.
   - Pemindaian kode QR presensi langsung menggunakan **CameraX** + **ML Kit Barcode Scanning** (tanpa pelacakan lokasi GPS).
   - Pencatatan dan penyuntingan presensi manual (`HADIR`, `IZIN`, `TIDAK_HADIR`) oleh `SUPER_ADMIN`, `KETUA`, dan `SEKRETARIS`.
   - Akun `SUPER_ADMIN` dikecualikan dari daftar peserta, rekap ekspor presensi, serta pemindaian mandiri, namun tetap dapat mengelola agenda, membuat QR, dan mengedit data presensi anggota.

4. **Transparansi Keuangan Kas**
   - Ringkasan total pemasukan, total pengeluaran, dan saldo kas secara atomik (`finance_summary/overview`).
   - Grafik tren arus kas bulanan dan daftar riwayat transaksi terperinci.
   - Pencatatan, pengeditan, dan penghapusan transaksi pemasukan/pengeluaran oleh `BENDAHARA` dan `SUPER_ADMIN`.

5. **Polling Terbuka**
   - Pembuatan polling dengan 2–8 pilihan jawaban dan opsi komentar anggota.
   - Pemungutan suara transparan (1 suara per akun) dengan tampilan identitas pemilih, pilihan, serta komentar.

6. **Ekspor Laporan Resmi (PDF & CSV)**
   - Ekspor laporan transparansi keuangan kas dan rekap presensi rapat ke format **PDF** (berkop resmi organisasi BAMPER '08) dan **CSV** untuk dibagikan langsung melalui *Share Sheet* Android.

7. **Tema Adaptif (Mode Gelap & Mode Terang) + Capsule Dock**
   - Dukungan Mode Terang, Mode Gelap, maupun mengikuti sistem yang tersimpan di **DataStore Preferences**.
   - Navigasi bawah bergaya *Capsule Dock* yang menyesuaikan tampilan pada mode terang (putih bersih dengan aksen emas perunggu) dan mode gelap.

---

## Matriks Hak Akses Peran (RBAC)

| Fitur / Akses | `SUPER_ADMIN` | `KETUA` | `SEKRETARIS` | `BENDAHARA` | `ANGGOTA` |
| :--- | :---: | :---: | :---: | :---: | :---: |
| Kelola Akun, Peran & Status Aktif | Ya | - | - | - | - |
| Lihat Audit Log Sistem | Ya | - | - | - | - |
| Buat & Kelola Pengumuman | Ya | Ya | Ya | Ya | - |
| Buat Agenda & Kode QR Presensi | Ya | Ya | Ya | - | - |
| Edit Manual Presensi Anggota | Ya | Ya | Ya | - | - |
| Scan QR Presensi & Masuk Daftar Hadir | - | Ya | Ya | Ya | Ya |
| Kelola Transaksi Kas & Saldo | Ya | - | - | Ya | - |
| Lihat Transparansi Kas & Ekspor Laporan | Ya | Ya | Ya | Ya | Ya |
| Buat & Kelola Polling | Ya | Ya | Ya | - | - |
| Ikut Memilih pada Polling Terbuka | Ya | Ya | Ya | Ya | Ya |

---

## Teknologi & Arsitektur

Aplikasi menerapkan pola arsitektur **MVVM (Model-View-ViewModel)** + **Repository Pattern** dengan aliran data reaktif berbasis Kotlin `StateFlow` dan `Flow`.

- **Bahasa & UI**: Kotlin, Jetpack Compose, Material Design 3, Edge-to-Edge (`enableEdgeToEdge`).
- **Backend & Keamanan**: Firebase Authentication, Cloud Firestore (beserta aturan validasi skema dan RBAC di `firestore.rules`).
- **Pemindaian & Pembuatan QR**: CameraX, Google ML Kit Barcode Scanning, ZXing Core.
- **Penyimpanan Lokal & Latar Belakang**: Jetpack DataStore Preferences, WorkManager.
- **Pengujian**: JUnit, Robolectric, serta uji emulator aturan keamanan Firestore (`firestore.test.js`).

### Struktur Utama Proyek

```text
.
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/
│       │   ├── MainActivity.kt              # Entry point, sesi auth, navigasi tab & ekspor
│       │   ├── data/                        # Repository Firestore & DataStore
│       │   │   ├── AuthRepository.kt
│       │   │   ├── AgendaAttendanceRepository.kt
│       │   │   ├── AnnouncementRepository.kt
│       │   │   ├── FinanceRepository.kt
│       │   │   ├── PollNotificationRepository.kt
│       │   │   ├── SuperAdminRepository.kt
│       │   │   ├── PreferencesRepository.kt
│       │   │   └── FirestoreClientProvider.kt
│       │   ├── model/                       # Model domain, enum peran & UI state
│       │   ├── service/                     # Ekspor PDF/CSV & sinkronisasi notifikasi
│       │   ├── ui/
│       │   │   ├── components/              # CapsuleDockBar, grafik kas, komponen brand
│       │   │   ├── screens/                 # Auth, Home, Agenda, ScanQR, Finance, Poll
│       │   │   └── theme/                   # ColorScheme, Typography, Shapes
│       │   ├── util/                        # Helper format tanggal, mata uang, validasi
│       │   └── viewmodel/                   # AuthViewModel & MainFeatureViewModel
│       └── res/                             # String, tema, ikon adaptif & drawable
├── firebase-blueprint.json                  # Definisi skema entitas Firestore
├── firestore.rules                          # Aturan keamanan zero-trust Cloud Firestore
├── firestore.indexes.json                   # Indeks komposit Firestore
├── firestore.test.js                        # Uji unit aturan keamanan Firestore
├── metadata.json                            # Identitas proyek AI Studio
└── settings.gradle.kts                      # Konfigurasi proyek Gradle ("BAMPER CONNECT")
```

---

## Koleksi Cloud Firestore

Definisi lengkap struktur data dan aturan validasinya tersedia pada `firebase-blueprint.json` dan `firestore.rules`:

- `/system_meta/bootstrap` — Pengunci inisialisasi `SUPER_ADMIN` pertama.
- `/users/{userId}` — Profil pengguna, username, peran (`role`), status aktif, dan `mustChangePassword`.
- `/usernames/{username}` — Pemetaan keunikan `username` ke `uid`.
- `/agendas/{agendaId}` & `/agendas/{agendaId}/attendances/{memberUid}` — Daftar agenda, sesi QR, dan catatan kehadiran per anggota.
- `/finance_summary/overview` & `/transactions/{transactionId}` — Ringkasan saldo atomik dan catatan transaksi kas.
- `/polls/{pollId}` & `/polls/{pollId}/votes/{voterUid}` — Polling terbuka dan pilihan suara (1 suara per pengguna).
- `/announcements/{announcementId}` — Pengumuman organisasi untuk seluruh anggota aktif.
- `/notifications/{notificationId}` — Umpan notifikasi aktivitas.
- `/audit_logs/{logId}` — Jejak audit administratif & keuangan (hanya dapat dibaca oleh `SUPER_ADMIN`).

---

## Pengaturan, Build & Pengujian

### 1. Konfigurasi Firebase
- Pastikan berkas konfigurasi Firebase (`app/google-services.json` atau konfigurasi proyek yang terhubung) sesuai dengan proyek Firebase Anda.
- Deploy aturan keamanan dan indeks Firestore jika melakukan perubahan pada `firestore.rules` atau `firestore.indexes.json`.
- Aplikasi ini tidak memerlukan kunci API manual di dalam kode sumber; kredensial tambahan (jika ada) dikelola melalui environment `.env` / AI Studio Secrets.

### 2. Build APK Debug
```bash
./gradlew assembleDebug
```

### 3. Uji Unit & Aturan Keamanan Firestore
- Uji unit Android (JVM / Robolectric):
```bash
./gradlew :app:testDebugUnitTest
```
- Uji aturan keamanan Firestore (memerlukan Firebase Emulator berjalan pada port yang sesuai):
```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```
