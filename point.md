# SMART GPS TRACKER — POINT PERBAIKAN & PENGEMBANGAN

**Project:** Smart GPS Tracker  
**Developer:** Morepp  
**Repository:** https://github.com/Morepp461/Smart-GPS-Tracker-  
**Target branch:** `main`  
**Product baseline:** `public/assets/aistudio/Smart_GPS_Tracker_PRD_06ce8e98.md` dan PRD Smart GPS Tracker yang disepakati  
**Dokumen ini:** Master backlog, audit gap, implementation roadmap, QA checklist, dan acceptance criteria.

> Dokumen ini menjadi sumber kerja utama untuk seluruh perbaikan dan pengembangan Smart GPS Tracker. Semua pekerjaan harus mengikuti PRD. Jangan mengubah keputusan produk, mengurangi fitur yang diwajibkan, atau menambahkan fitur di luar scope tanpa persetujuan pemilik proyek.

---

## 0. Cara menggunakan dokumen ini

### Status pekerjaan

Gunakan status berikut pada setiap task:

- [ ] **TODO** — belum dikerjakan.
- [x] **DONE** — sudah diimplementasikan dan diverifikasi sesuai acceptance criteria.
- [~] **IN PROGRESS** — sedang dikerjakan.
- [!] **BLOCKED** — terhambat dependensi, akses, atau keterbatasan platform.
- [?] **NEEDS DEVICE QA** — implementasi ada, tetapi perlu pengujian perangkat Android fisik.

Jangan menandai task DONE hanya karena:
- file atau class sudah dibuat;
- UI sudah terlihat;
- Gemini/AI menyatakan implementasi selesai;
- kode berhasil dikompilasi tanpa pengujian perilaku;
- unit test hanya menguji helper, bukan integrasi yang dimaksud.

Setiap task DONE harus memiliki bukti berupa kode yang relevan, test yang dijalankan, hasil build, atau hasil pengujian perangkat. Catat keterbatasan yang belum dapat diuji.

### Aturan kerja wajib

1. Baca PRD dan dokumen ini sebelum mengubah kode.
2. Audit implementasi yang sudah ada sebelum menulis ulang.
3. Pertahankan fitur yang sudah benar dan bekerja. Hindari rewrite besar tanpa alasan teknis.
4. Jangan menghapus, mereset, atau merusak data perjalanan pengguna.
5. Jangan membuat data GPS, statistik, atau hasil pengujian palsu.
6. Jangan membuat tombol atau menu yang hanya tampak berfungsi.
7. Jangan menambahkan backend, login, analytics, iklan, cloud sync, subscription, atau fitur di luar PRD.
8. Jangan mengirim koordinat, riwayat, maupun statistik perjalanan ke server.
9. Semua perubahan harus disertai test yang relevan.
10. Build dan test harus benar-benar dijalankan. Laporkan hasil aktual, bukan asumsi.
11. Perubahan database harus memakai migration yang benar dan diuji dari schema lama.
12. Jangan menyatakan siap produksi sebelum seluruh gate pada bagian 13 terpenuhi.
13. Gunakan branch kerja untuk perubahan kode. Merge ke `main` hanya setelah review dan QA. Dokumen ini sendiri diminta dibuat langsung di `main`.
14. Jika environment tidak menyediakan Android SDK, emulator, perangkat fisik, atau signing credentials, jelaskan dengan tegas apa yang belum dapat diverifikasi.

---

# 1. Arah produk yang tidak boleh berubah

Smart GPS Tracker adalah aplikasi Android native untuk merekam perjalanan dengan GPS secara real-time, menghitung durasi dan jarak, menyimpan riwayat secara lokal, serta menyediakan statistik dan ekspor.

## 1.1 Identitas dan batas produk

- Nama aplikasi: **Smart GPS Tracker**
- Developer: **Morepp**
- Platform: Android native
- Bahasa aplikasi: Kotlin
- UI: Jetpack Compose
- Arsitektur: MVVM / modular separation yang proporsional
- Database: Room lokal
- Preferensi: DataStore
- Monetisasi: gratis sepenuhnya
- Iklan: tidak ada
- Akun/login: tidak ada
- Penyimpanan: lokal di perangkat
- Satuan jarak: km
- Satuan kecepatan: km/h
- Bahasa UI: Indonesia dan English
- Tema: Light, Dark, System
- Internet: hanya untuk fungsi yang memang membutuhkannya, terutama tile peta online
- GPS tracking, timer, perhitungan jarak, penyimpanan, dan statistik harus tetap berfungsi offline.

## 1.2 Moda perjalanan

Wajib tersedia:
1. Walking
2. Running
3. Bicycle
4. Motorcycle
5. Car
6. Bus
7. Train
8. Other / Custom

Pengguna memilih moda sebelum memulai. Moda dapat diganti selama satu perjalanan berjalan. Pergantian moda membuat segmen baru di dalam Journey yang sama, bukan membuat Journey baru.

## 1.3 Fitur wajib PRD

- GPS tracking dan route recording.
- Balanced dan High Accuracy GPS profile.
- GPS filtering dan status.
- Stopwatch Start, Pause, Resume, Stop.
- Total Time, Moving Time, Stopped Time, Manual Paused Time.
- Auto Pause dan Auto Resume yang dapat diatur.
- Background tracking menggunakan Android location Foreground Service.
- Recovery sesi terputus dan pilihan Recover / Finish / Discard.
- Live Map dan route map pada history.
- Live dashboard.
- Ongoing notification yang diperbarui setiap menit dengan actions.
- TTS setiap menit, Bahasa Indonesia dan English, pengaturan dan test voice.
- Statistik lengkap, speed graph, elevation graph, estimated calories.
- Journey History, detail, rename, notes, delete, compare, share.
- GPX, CSV, PDF, dan Share Image export.
- Small dan Large Android home-screen widget.
- Tema Light / Dark / System.
- Bahasa Indonesia / English.
- Semua data perjalanan tersimpan lokal dan tidak diunggah ke server.

## 1.4 Fitur yang tetap di luar scope

Jangan menambahkan fitur berikut ke rilis ini:
- Login dan registrasi.
- Cloud synchronization.
- Cloud storage / server-side journey history.
- Social media.
- Leaderboard.
- Subscription atau monetisasi.
- Iklan.
- Turn-by-turn navigation.
- Cloud route processing.
- Offline map download packs.

Fitur lain yang tidak tercantum dalam PRD juga tidak otomatis disetujui.

---

# 2. Ringkasan audit kondisi repository

Audit awal dilakukan terhadap source repository pada branch `main`, termasuk struktur project, manifest, konfigurasi Gradle, GPS/location, tracking coordinator/service, timer, database, UI, export, widget, dan test files.

**Penting:** hasil di bawah adalah temuan dari pemeriksaan source code. Ini bukan pengganti pengujian pada perangkat Android fisik.

## 2.1 Fondasi yang sudah ditemukan

Bagian berikut sudah memiliki implementasi/source file dan harus dipertahankan sambil diverifikasi lebih lanjut:

- [x] Android project Kotlin + Jetpack Compose tersedia.
- [x] Struktur package untuk database, distance, export, location, map, model, notification, settings, speech, timer, tracking, UI, dan widget tersedia.
- [x] Pilihan delapan moda perjalanan tersedia.
- [x] Model multi-mode / JourneySegment tersedia.
- [x] Fused Location Provider tersedia.
- [x] Location validator tersedia.
- [x] Balanced dan High Accuracy profile tersedia.
- [x] Timer monotonic tersedia.
- [x] Tracking Foreground Service tersedia.
- [x] Auto Pause controller tersedia.
- [x] Boot recovery receiver tersedia.
- [x] Room entities, DAO, repository, dan database tersedia.
- [x] Notification manager tersedia.
- [x] TTS manager tersedia.
- [x] Map provider / OSMDroid implementation tersedia.
- [x] History, Journey Detail, Comparison, Statistics, Settings, dan Home screen tersedia.
- [x] Export manager untuk GPX, CSV, PDF, dan Share Image tersedia.
- [x] Small dan Large widget tersedia.
- [x] Resource string Indonesia dan English tersedia.
- [x] Unit/Robolectric/instrumented test files tersedia.

Tanda [x] pada daftar ini hanya menyatakan file/implementasi ditemukan saat audit awal. Itu bukan klaim bahwa semua perilakunya sudah lulus QA.

## 2.2 Gap dan ketidaksesuaian yang ditemukan

Temuan berikut wajib ditangani atau diverifikasi ulang. Jika source sudah berubah setelah audit, periksa ulang dan update status berdasarkan kode terbaru.

### GAP-01 — Kebijakan backup data perjalanan

**Temuan audit:** Manifest menggunakan `android:allowBackup="true"`. File `backup_rules.xml` dan `data_extraction_rules.xml` tersedia, tetapi aturan pengecualian data perjalanan perlu diverifikasi dan belum membuktikan kebijakan local-only.

**Mengapa belum sesuai PRD:** data perjalanan dan koordinat harus tetap lokal dan tidak diunggah otomatis ke cloud backup.

**Target yang seharusnya:**
- Tetapkan kebijakan backup eksplisit untuk Android versi yang didukung.
- Kecualikan database Room, file lokasi, DataStore yang memuat status sensitif, file sementara ekspor, dan data perjalanan dari cloud backup.
- Tentukan perilaku device-to-device transfer secara eksplisit; jangan mengaktifkan transfer riwayat tanpa keputusan produk.
- Pastikan export yang diminta pengguna tetap dapat dilakukan melalui SAF/share sheet.
- Tambahkan test/inspection terhadap konfigurasi backup.

**Prioritas:** P0 — privacy blocker.

### GAP-02 — Precise location vs approximate location

**Temuan audit:** pengecekan permission pada FusedLocationTracker menerima FINE atau COARSE sebagai kondisi permission tersedia.

**Mengapa belum sesuai PRD:** approximate location tidak selalu memadai untuk menghitung rute dan jarak secara andal. Pengguna dapat dianggap siap tracking padahal hanya memberikan approximate location.

**Target yang seharusnya:**
- Bedakan status precise dan approximate.
- Jelaskan bahwa precise location dibutuhkan untuk GPS journey tracking.
- Jika hanya approximate diberikan, jangan diam-diam menganggap tracking akurat.
- Berikan arahan untuk mengubah permission melalui system settings.
- Tetap tampilkan status dan keterbatasan dengan jujur.
- Jangan melakukan bypass permission Android.

**Prioritas:** P1 — tracking reliability.

### GAP-03 — Validasi kesiapan GPS sebelum Start

**Temuan audit:** alur start perlu memastikan provider/location services aktif, bukan hanya memeriksa permission.

**Target yang seharusnya:**
- Periksa permission, precise/approximate state, dan Location Services.
- Jika GPS/location services mati, tampilkan penjelasan dan tindakan menuju system settings.
- Jangan membuat sesi tracking seolah-olah berjalan normal jika lokasi tidak dapat diperoleh.
- Jika sesi boleh dibuat dalam status menunggu GPS, status tersebut harus eksplisit dan waktu/jarak tidak boleh salah dihitung.
- Uji saat GPS mati, permission dicabut, dan permission berubah ketika aplikasi berjalan.

**Prioritas:** P1.

### GAP-04 — Room database migration

**Temuan audit:** database saat audit masih menggunakan schema version 1, sementara terdapat deklarasi migration 1 ke 2 yang belum menjadi migration aktif dan implementasinya perlu diperiksa karena belum berisi perubahan schema yang nyata.

**Target yang seharusnya:**
- Tentukan schema version yang benar.
- Hapus migration placeholder yang tidak digunakan atau implementasikan migration sebenarnya.
- Export Room schemas ke version control.
- Setiap perubahan entity/DAO/schema harus memiliki migration.
- Dilarang memakai destructive migration untuk data perjalanan pengguna.
- Buat migration test dari database versi sebelumnya ke versi terbaru.
- Verifikasi Journey, LocationSample, dan JourneySegment lama tetap utuh.

**Prioritas:** P1 — data integrity.

### GAP-05 — Delete All Data saat sesi aktif

**Temuan audit:** alur delete-all pada HistoryStatisticsViewModel menghapus data repository; alur harus dipastikan juga menangani service dan active journey state.

**Target yang seharusnya:**
- Tampilkan konfirmasi destruktif.
- Jika ada sesi aktif, minta pengguna menghentikan/mengakhiri sesi terlebih dahulu atau jalankan alur penghentian aman yang jelas.
- Hentikan Foreground Service dan location updates.
- Pastikan notification dan widget tidak lagi menunjukkan tracking aktif.
- Bersihkan active journey ID / persisted active state setelah service berhenti.
- Hapus data lokal dalam transaksi/urutan yang aman.
- Pastikan tidak ada orphan service, orphan location samples, atau active session yang mengarah ke record terhapus.
- Test skenario delete-all saat idle, paused, dan tracking aktif.

**Prioritas:** P1 — data integrity.

### GAP-06 — Estimasi kalori pada multi-mode journey

**Temuan audit:** estimasi kalori di TrackingCoordinator menggunakan current transport mode untuk keseluruhan perjalanan.

**Mengapa belum sesuai PRD:** satu perjalanan dapat memiliki beberapa moda. Menggunakan moda terakhir untuk semua durasi membuat estimasi tidak merepresentasikan segmen perjalanan.

**Target yang seharusnya:**
- Hitung estimasi per JourneySegment berdasarkan mode dan durasi segmen.
- Jumlahkan hasil segmen menjadi estimasi perjalanan.
- Jangan menghitung kalori untuk manual paused time.
- Jelaskan bahwa kalori hanya estimasi.
- Jika input yang dibutuhkan tidak tersedia, gunakan metode estimasi yang terdokumentasi atau tampilkan Unavailable; jangan mengarang nilai.
- Tambahkan unit test untuk perjalanan satu moda dan multi-mode.

**Prioritas:** P1.

### GAP-07 — Statistik berdasarkan moda

**Temuan audit:** agregasi tertentu menggunakan JourneyEntity.transportMode (moda utama/awal) dan bukan seluruh JourneySegment.

**Target yang seharusnya:**
- Statistik perjalanan total dihitung dari keseluruhan journey.
- Statistik per moda dihitung dari segmen moda yang relevan.
- Pergantian moda tidak boleh membuat seluruh journey diklasifikasikan hanya berdasarkan moda pertama atau terakhir.
- Comparison harus konsisten terhadap definisi metrik.
- Tambahkan test untuk multi-mode dengan beberapa segmen.

**Prioritas:** P1/P2 sesuai dampak tampilan.

### GAP-08 — GPS fallback callback

**Temuan audit:** jalur fallback GPS pada FusedLocationTracker memiliki kondisi callback yang perlu diperiksa ulang; callback aktif dapat membuat kondisi fallback tidak pernah tercapai. Bagian fallback yang dikomentari tidak boleh dianggap sebagai implementasi.

**Target yang seharusnya:**
- Tentukan apakah fallback GPS diperlukan di samping Fused Location Provider.
- Jika diperlukan, implementasikan callback registration/removal lifecycle yang benar.
- Jika tidak diperlukan, hapus dead code dan dokumentasikan strategi provider.
- Pastikan tidak ada dua provider yang menghitung titik sama dua kali.
- Uji provider availability dan recovery setelah sinyal hilang.

**Prioritas:** P2.

### GAP-09 — PDF report

**Temuan audit:** implementasi PDF yang diperiksa membuat report satu halaman dan catatan dibatasi dalam jumlah/baris tertentu.

**Target yang seharusnya:**
- PDF harus memuat seluruh ringkasan dan statistik yang relevan.
- Catatan tidak boleh terpotong diam-diam.
- Jika konten melebihi satu halaman, buat multi-page layout.
- Route image ditampilkan jika tersedia; jika tidak, report tetap valid.
- Tangani journey tanpa koordinat, catatan panjang, dan banyak statistik.
- Pastikan layout tidak terpotong di berbagai ukuran halaman.
- Tambahkan test PDF yang benar-benar memanggil generator, memeriksa file non-empty, header PDF, dan konten penting.

**Prioritas:** P2.

### GAP-10 — WakeLock dan ketahanan background

**Temuan audit:** penggunaan Partial WakeLock memiliki batas durasi; perlu dipastikan perilaku setelah timeout dan lifecycle service.

**Target yang seharusnya:**
- Jangan mengandalkan WakeLock sebagai satu-satunya mekanisme background tracking.
- Gunakan Foreground Service sesuai aturan Android.
- Release WakeLock pada seluruh jalur stop/error.
- Jika WakeLock diperlukan, kelola timeout dan reacquisition secara aman serta hemat baterai.
- Jangan mempertahankan WakeLock saat tidak diperlukan.
- Uji layar mati dalam durasi panjang pada perangkat nyata.
- Dokumentasikan batasan OEM battery management.

**Prioritas:** P1/P2.

### GAP-11 — Build reproducibility / Gradle Wrapper

**Temuan audit:** `gradle/wrapper/gradle-wrapper.properties` tersedia, tetapi script `gradlew`, `gradlew.bat`, dan wrapper JAR tidak ditemukan pada tree yang diperiksa.

**Target yang seharusnya:**
- Commit Gradle Wrapper lengkap yang cocok dengan Gradle distribution project.
- Pastikan build dapat dijalankan dengan `./gradlew` pada environment Linux/macOS dan `gradlew.bat` pada Windows.
- Dokumentasikan JDK dan Android SDK requirement.
- Jangan meminta pengguna mengandalkan Gradle global yang versinya tidak diketahui.
- Verifikasi clean build dari clone baru.

**Prioritas:** P1 untuk reproducible release.

### GAP-12 — Package/application identity

**Temuan audit:** application ID masih memakai namespace sementara `com.aistudio.smartgpstracker...`.

**Target yang seharusnya:**
- Tentukan package ID final sebelum rilis publik.
- Periksa namespace, applicationId, manifest, deep links, widget receiver, FileProvider authority, dan test references secara konsisten.
- Jangan mengubah applicationId setelah rilis publik tanpa strategi migrasi aplikasi.
- Jangan memilih package ID final secara asal; gunakan keputusan pemilik proyek.

**Prioritas:** P2 sebelum release.

### GAP-13 — Test coverage belum membuktikan perangkat nyata

**Temuan audit:** test files tersedia dan beberapa unit/Robolectric tests menguji helper, timer, filtering, database, serta sebagian export. Instrumented test yang diperiksa belum membuktikan perilaku GPS/background pada perangkat fisik. PDF generator juga belum terbukti dipanggil oleh test export yang diperiksa.

**Target yang seharusnya:**
- Tambahkan unit, integration, Robolectric, dan instrumented tests sesuai jenis fitur.
- Pisahkan bukti automated test dengan bukti device QA.
- Jangan mengklaim GPS fisik, TTS hardware, widget launcher, battery, atau OEM behavior telah diuji jika belum dilakukan.
- Tambahkan test PDF aktual.
- Tambahkan CI build/test workflow.
- Simpan hasil test dan build pada laporan kerja.

**Prioritas:** P1.

### GAP-14 — UI/UX belum diaudit seluruh state

**Temuan audit:** screenshot yang tersedia hanya menunjukkan Home/permission/transport selection. Source untuk layar lain tersedia, tetapi semua state belum tervalidasi visual dan fungsional pada perangkat.

**Target yang seharusnya:**
- Audit Home idle, permission denied, GPS acquiring, GPS weak, tracking, manual pause, auto pause, resume, stop confirmation, dan interrupted recovery.
- Audit History empty/non-empty, Journey Detail, Comparison, Statistics, Settings, export progress/error, dan widget.
- Pastikan seluruh teks memiliki terjemahan Indonesia/English.
- Pastikan Light/Dark/System konsisten.
- Periksa ukuran layar kecil, font scaling, dan accessibility.
- Pertahankan arah desain PRD: Dark/Light Minimalist, Sporty Black-Red, liquid glass secukupnya, tanpa neon berlebihan.
- Jangan mengubah desain besar-besaran tanpa alasan usability.

**Prioritas:** P2.

---

# 3. Roadmap implementasi

Urutan berikut adalah urutan kerja. Selesaikan blocker dan dependensi lebih dahulu. Jangan mengerjakan kosmetik sebelum integritas data dan tracking aman.

## PHASE 0 — Baseline, inventory, dan reproducible build

**Tujuan:** mengetahui kondisi source terkini dan memastikan project dapat dibangun secara konsisten.

- [ ] Baca PRD dan seluruh bagian dokumen ini.
- [ ] Periksa branch, commit, working tree, dan file yang berubah.
- [ ] Buat inventory package, class, service, receiver, provider, database, dan test.
- [ ] Cocokkan source terkini dengan temuan audit di bagian 2.
- [ ] Catat setiap temuan yang sudah berubah atau tidak lagi berlaku.
- [ ] Tambahkan Gradle Wrapper lengkap.
- [ ] Pastikan JDK, Android Gradle Plugin, Kotlin, compileSdk, targetSdk, dan minSdk kompatibel.
- [ ] Jalankan clean build debug.
- [ ] Jalankan seluruh unit test.
- [ ] Jalankan lint/static checks yang tersedia.
- [ ] Tambahkan GitHub Actions workflow untuk build dan unit tests.
- [ ] Pastikan CI menggunakan dependency/cache yang aman dan tidak memerlukan secret yang tidak ada.
- [ ] Dokumentasikan perintah build/test pada README.

**Acceptance criteria:**
- Clone baru dapat menjalankan build menggunakan Gradle Wrapper.
- Build dan test result tercatat.
- Tidak ada klaim test yang tidak benar-benar dijalankan.
- Baseline error dan warning terdokumentasi.

## PHASE 1 — Privacy, permission, dan data safety (P0/P1)

**Tujuan:** menjamin perilaku aplikasi sesuai prinsip local-only dan permission Android.

- [ ] Audit `AndroidManifest.xml`.
- [ ] Audit `backup_rules.xml`.
- [ ] Audit `data_extraction_rules.xml`.
- [ ] Terapkan kebijakan backup eksplisit untuk data perjalanan.
- [ ] Pastikan database perjalanan tidak dicadangkan ke cloud secara otomatis.
- [ ] Tetapkan perilaku device-to-device transfer secara eksplisit.
- [ ] Audit semua permission lokasi dan foreground service sesuai Android SDK yang ditargetkan.
- [ ] Bedakan precise dan approximate location.
- [ ] Jelaskan kebutuhan precise location sebelum meminta permission.
- [ ] Tangani pengguna yang menolak permission.
- [ ] Tangani pengguna yang hanya memberi approximate permission.
- [ ] Tangani permission yang dicabut saat aplikasi aktif.
- [ ] Tangani Location Services/GPS yang dimatikan.
- [ ] Tangani notification permission denied sesuai aturan Android.
- [ ] Audit FileProvider paths dan exported components.
- [ ] Audit seluruh dependency dan permission yang tidak dibutuhkan.
- [ ] Pastikan tidak ada analytics/network upload untuk data lokasi.
- [ ] Tambahkan pemeriksaan network/data flow yang membuktikan journey data tidak dikirim ke server.

**Acceptance criteria:**
- Journey database dan location samples tidak masuk cloud backup otomatis.
- Tracking tidak dimulai seolah-olah normal ketika permission atau GPS tidak memadai.
- Pengguna mendapat pesan yang jelas untuk setiap kondisi permission.
- Tidak ada lokasi yang dikirim keluar aplikasi.
- Ekspor manual tetap dapat dilakukan oleh pengguna.

## PHASE 2 — Database integrity dan session lifecycle

**Tujuan:** melindungi data perjalanan dan membuat lifecycle session konsisten.

- [ ] Audit schema Journey, LocationSample, JourneySegment, DAO, repository.
- [ ] Tetapkan database schema version.
- [ ] Hapus/implementasikan migration placeholder.
- [ ] Aktifkan Room schema export.
- [ ] Buat migration test dari schema lama.
- [ ] Pastikan tidak menggunakan destructive migration.
- [ ] Audit foreign key dan cascade delete.
- [ ] Pastikan query history mengurutkan terbaru ke terlama.
- [ ] Pastikan update name/notes tidak mengubah statistik.
- [ ] Pastikan delete satu journey juga menghapus child samples/segments sesuai relasi.
- [ ] Audit penyimpanan active journey ID dan tracking state di DataStore.
- [ ] Definisikan state machine sesi: IDLE, STARTING/ACQUIRING, TRACKING, MANUAL_PAUSED, AUTO_PAUSED, STOPPING, COMPLETED, INTERRUPTED/RECOVERY_REQUIRED.
- [ ] Pastikan state machine menjadi sumber kebenaran; hindari state service, database, dan UI saling bertentangan.
- [ ] Audit periodic persistence dan crash recovery.
- [ ] Perbaiki Delete All Data agar menangani sesi aktif dengan urutan aman.
- [ ] Pastikan stop, crash, process death, dan reboot tidak membuat orphan record/service/notification.
- [ ] Pastikan tidak ada duplicate journey saat recovery.
- [ ] Tambahkan test untuk semua state transition penting.

**Acceptance criteria:**
- Data lama bertahan setelah upgrade.
- Tidak ada destructive migration.
- Tidak ada sesi aktif yang menunjuk record terhapus.
- Stop/recovery/delete menghasilkan state service, database, notification, dan widget yang konsisten.

## PHASE 3 — GPS engine dan distance accuracy

**Tujuan:** menghasilkan route dan jarak yang masuk akal tanpa mengarang data.

- [ ] Audit FusedLocationTracker request configuration.
- [ ] Audit interval, fastest interval, priority, batching, dan cancellation.
- [ ] Audit LocationValidator.
- [ ] Audit DistanceCalculator.
- [ ] Perbaiki GPS fallback callback atau hapus dead code yang tidak digunakan.
- [ ] Pastikan satu sampel hanya diproses sekali.
- [ ] Pastikan timestamp monotonic/chronological validation.
- [ ] Filter accuracy buruk sesuai profile dan kondisi.
- [ ] Deteksi duplicate coordinate/time.
- [ ] Deteksi GPS drift ketika stationary.
- [ ] Deteksi teleport/jump yang tidak masuk akal.
- [ ] Jangan menghapus rute valid hanya karena satu sampel anomali.
- [ ] Gunakan mode-aware plausibility rules.
- [ ] Jangan memakai satu batas kecepatan universal untuk Walking sampai Train.
- [ ] Pastikan missing sample tidak diinterpolasi menjadi jarak palsu.
- [ ] Pastikan gap GPS dicatat sebagai gap/uncertainty, bukan garis jarak yang dianggap akurat.
- [ ] Pastikan GPS signal recovery tidak menambahkan jarak ganda.
- [ ] Tampilkan GPS status: Acquiring GPS, GPS Good, GPS Weak, GPS Unavailable.
- [ ] Tampilkan indikasi bahwa akurasi/jarak dapat tidak pasti saat sinyal buruk.
- [ ] Uji balanced dan high accuracy.
- [ ] Uji offline tanpa map tiles.

**Acceptance criteria:**
- Distance berasal dari koordinat valid.
- GPS spike tidak menyebabkan jarak/kecepatan ekstrem palsu.
- GPS loss dan recovery tidak merusak session.
- Tracking dan perhitungan tetap berjalan tanpa internet/map.
- Semua keputusan filtering dapat diuji dengan deterministic test data.

## PHASE 4 — Stopwatch, movement classification, Auto Pause/Resume

**Tujuan:** memastikan seluruh kategori waktu benar dan tidak bergantung pada UI.

- [ ] Audit JourneyTimer.
- [ ] Gunakan monotonic clock untuk elapsed time aktif.
- [ ] Gunakan timestamp persisten untuk riwayat dan recovery.
- [ ] Pastikan Total Time mencakup waktu sejak journey dimulai sesuai definisi PRD.
- [ ] Moving Time hanya menghitung durasi bergerak.
- [ ] Stopped Time menghitung berhenti saat journey tetap aktif.
- [ ] Manual Paused Time dihitung terpisah.
- [ ] Jangan menghitung manual paused time sebagai moving/stopped time.
- [ ] Definisikan secara eksplisit bagaimana Auto Pause memengaruhi Total Time dan Stopped Time agar konsisten di seluruh UI/statistik/export.
- [ ] Bedakan manual pause dan auto pause dalam state/event record.
- [ ] Audit AutoPauseController.
- [ ] Gunakan beberapa sampel valid sebelum mengubah status.
- [ ] Cegah pause/resume berulang akibat GPS drift.
- [ ] Sediakan pengaturan Auto Pause dan Auto Resume secara independen.
- [ ] Pastikan resume memulai perhitungan moving time dengan benar.
- [ ] Pastikan pergantian moda tidak mereset stopwatch.
- [ ] Tambahkan deterministic tests untuk pause/resume, mode switch, clock discontinuity, process recovery, dan GPS gap.

**Acceptance criteria:**
- Seluruh komponen waktu terpisah dan konsisten.
- Timer terus berjalan ketika UI ditutup/recreated.
- Manual pause tidak salah dianggap stopped time.
- Auto Pause/Resume tidak berosilasi akibat satu titik GPS.

## PHASE 5 — Background service, notification, boot recovery, battery

**Tujuan:** tracking bertahan dalam batas Android tanpa mengklaim jaminan yang tidak ada.

- [ ] Audit TrackingService lifecycle.
- [ ] Pastikan service menggunakan location foreground service type yang benar.
- [ ] Pastikan notification dibuat sesuai tenggat platform sebelum service berjalan.
- [ ] Pastikan service tidak bergantung pada Activity/ViewModel yang hidup.
- [ ] Pastikan start/stop command idempotent.
- [ ] Pastikan duplicate start tidak membuat service/session ganda.
- [ ] Pastikan location callback dilepas saat stop/error.
- [ ] Pastikan service cleanup berjalan di seluruh jalur.
- [ ] Audit notification channel dan permission.
- [ ] Perbarui satu ongoing notification yang sama setiap menit.
- [ ] Pastikan informasi notification: duration, distance, current speed, average speed, status.
- [ ] Pastikan actions Pause/Resume, Stop, Open App berfungsi dan idempotent.
- [ ] Pastikan status paused jelas.
- [ ] Audit WakeLock; release saat tidak diperlukan dan tangani timeout.
- [ ] Hindari WakeLock sebagai pengganti Foreground Service.
- [ ] Audit BootRecoveryReceiver dan batasan Android terbaru.
- [ ] Setelah reboot, deteksi sesi interrupted dan tampilkan Recover / Finish / Discard.
- [ ] Jangan mengklaim tracking terus berjalan saat perangkat mati/force-stop/permission dicabut.
- [ ] Audit OEM battery optimization behavior.
- [ ] Tambahkan petunjuk battery settings yang tidak memaksa pengguna memberi izin berlebihan.
- [ ] Uji layar mati dan background dalam durasi panjang.
- [ ] Uji service stop oleh OS, process death, reboot, force-stop, dan battery saver.

**Acceptance criteria:**
- Service memiliki lifecycle konsisten.
- Notification action benar-benar mengubah state.
- Sesi interrupted dapat dipulihkan tanpa duplikasi.
- Limitasi Android/OEM dijelaskan dengan jujur.
- Tidak ada klaim background reliability tanpa device QA.

## PHASE 6 — Multi-mode journey dan segment-based calculations

**Tujuan:** satu journey tetap satu journey meski moda berubah.

- [ ] Audit JourneySegment creation/closure.
- [ ] Pastikan mode awal tersimpan.
- [ ] Saat mode diganti, tutup segmen lama dan mulai segmen baru secara atomik.
- [ ] Cegah segmen overlap atau gap waktu yang tidak disengaja.
- [ ] Pastikan pergantian mode tidak menghentikan GPS/timer.
- [ ] Pastikan segmen terakhir ditutup saat journey Stop.
- [ ] Hitung durasi per mode dari segmen.
- [ ] Hitung statistik per mode dari segmen dan sampel terkait.
- [ ] Perbaiki calories estimate agar dihitung per segmen, bukan memakai mode terakhir untuk seluruh perjalanan.
- [ ] Pastikan kalori tidak dihitung untuk manual paused time.
- [ ] Total distance/time harus tetap konsisten dengan total journey.
- [ ] JourneyEntity.transportMode tidak boleh dipakai sebagai satu-satunya sumber statistik perjalanan multi-mode.
- [ ] Tambahkan tests untuk Walking → Bus → Walking, beberapa pergantian, stop saat segmen berjalan, dan recovery di tengah segmen.

**Acceptance criteria:**
- Semua segmen berada pada Journey ID yang sama.
- Tidak ada segmen overlap.
- Statistik dan estimasi per moda benar-benar berdasarkan segmen.
- Perjalanan multi-mode tidak salah diklasifikasikan sebagai moda pertama/terakhir saja.

## PHASE 7 — TTS, Live Map, dashboard, widget

**Tujuan:** menyelesaikan pengalaman live tanpa menjadikan UI sumber data utama.

### TTS
- [ ] Audit JourneyTtsManager.
- [ ] Pengumuman setiap menit saat sesi tracking aktif.
- [ ] Bahasa Indonesia dan English.
- [ ] Isi pengumuman: duration, distance, current speed, average speed sesuai setting.
- [ ] Hindari speech overlap.
- [ ] Sediakan Enable/Disable, bahasa, pilihan konten, Test Voice.
- [ ] Jangan mengumumkan saat manual pause kecuali pengguna mengaktifkan pengumuman pause.
- [ ] TTS tidak boleh mengganggu panggilan secara sengaja.
- [ ] Tangani engine/voice tidak tersedia, audio mute, dan DND.
- [ ] TTS tidak boleh mematikan notification visual.

### Live Map
- [ ] Posisi saat ini.
- [ ] Route polyline.
- [ ] Start marker.
- [ ] Current/last marker.
- [ ] End marker setelah Stop.
- [ ] Auto-fit route bounds.
- [ ] History route map.
- [ ] Map tile failure tidak boleh menghentikan tracking.
- [ ] Tidak ada kewajiban offline map packs.

### Dashboard
- [ ] Total duration.
- [ ] Total distance.
- [ ] Current speed.
- [ ] Average speed.
- [ ] Maximum speed.
- [ ] Moving time.
- [ ] Stopped time.
- [ ] GPS status.
- [ ] Current transport mode.
- [ ] Live map.
- [ ] Pause/Resume/Stop.
- [ ] Stop confirmation.
- [ ] Unavailable/uncertain state ketika data belum cukup.

### Widget
- [ ] Small widget: status, stopwatch, distance.
- [ ] Large widget: stopwatch, distance, current speed, average speed, app access.
- [ ] Data widget mengikuti state service/database aktual.
- [ ] Widget diperbarui saat start, pause, resume, mode change, stop, recovery.
- [ ] Widget tidak menampilkan sesi yang sudah selesai/dihapus.
- [ ] Ikuti pembatasan Android saat action widget mencoba memulai service.

**Acceptance criteria:**
- TTS dan notification independen.
- Map tidak menjadi dependency GPS.
- Dashboard dan widget tidak menampilkan state basi atau nilai palsu.

## PHASE 8 — History, statistics, comparison, export

**Tujuan:** semua data historis akurat, dapat diperiksa, dan dapat diekspor.

### History
- [ ] History newest-first.
- [ ] Empty state dan non-empty state.
- [ ] Detail journey.
- [ ] Route map.
- [ ] Rename.
- [ ] Add/edit notes.
- [ ] Delete satu journey dengan konfirmasi.
- [ ] Delete All Data dengan safe active-session handling.
- [ ] Share summary.
- [ ] Tidak ada kehilangan data setelah app restart.

### Statistics
- [ ] Total Distance.
- [ ] Total Duration.
- [ ] Moving Time.
- [ ] Stopped Time.
- [ ] Paused Time.
- [ ] Average Speed based on Moving Time.
- [ ] Average Speed based on Total Duration.
- [ ] Filtered Maximum Speed.
- [ ] Speed Graph.
- [ ] Elevation Graph jika data tersedia.
- [ ] Calories Estimate yang jelas sebagai perkiraan.
- [ ] Start/End coordinates dan timestamps.
- [ ] Unavailable ketika data tidak cukup.
- [ ] Perjalanan multi-mode dihitung dari segmen.

### Comparison
- [ ] Compare dua journey sesuai PRD.
- [ ] Distance.
- [ ] Duration.
- [ ] Moving Time.
- [ ] Average Speed.
- [ ] Maximum Speed.
- [ ] Transport mode/segment summary.
- [ ] Date.
- [ ] Metrik yang tidak tersedia tidak diisi angka rekaan.

### GPX
- [ ] Export koordinat valid dan timestamp.
- [ ] Valid XML/GPX structure.
- [ ] Tangani journey tanpa sample.
- [ ] Jangan menambahkan titik buatan.
- [ ] Uji dengan parser/validator GPX.

### CSV
- [ ] Export journey statistics.
- [ ] Export location samples bila dipilih.
- [ ] Header dan unit jelas.
- [ ] Escaping comma, quote, newline, dan locale.
- [ ] Timestamp format konsisten.
- [ ] File dapat dibuka spreadsheet.

### PDF
- [ ] Journey summary.
- [ ] Statistik.
- [ ] Route image jika tersedia.
- [ ] Notes tanpa silent truncation.
- [ ] Multi-page jika konten panjang.
- [ ] Layout tidak terpotong.
- [ ] Test generator PDF aktual dan file hasilnya.

### Share Image
- [ ] Ringkasan perjalanan.
- [ ] Statistik utama.
- [ ] Distance dan duration.
- [ ] Route preview jika tersedia.
- [ ] Ukuran gambar konsisten.
- [ ] Tidak ada text clipping.
- [ ] Share Sheet bekerja.

### File handling
- [ ] Gunakan Storage Access Framework.
- [ ] Gunakan Android Share Sheet.
- [ ] Tidak meminta broad storage permission tanpa kebutuhan.
- [ ] File sementara dibersihkan dengan aman.
- [ ] Ekspor dilakukan lokal; tidak ada upload.

**Acceptance criteria:**
- History dan statistik konsisten dengan database.
- GPX/CSV/PDF/PNG dapat dibuka dan kontennya benar.
- Tidak ada data yang dipalsukan atau diam-diam dipotong.

## PHASE 9 — UI/UX, accessibility, localization, release identity

**Tujuan:** menyelesaikan antarmuka sesuai arah PRD dan siap dipakai pada berbagai perangkat.

- [ ] Audit seluruh screen dan state, bukan hanya Home.
- [ ] Pertahankan black/gray foundation dan red accent.
- [ ] Pertahankan kombinasi Dark Minimalist, Light Minimalist, Sporty Black-Red, liquid glass secukupnya.
- [ ] Tidak memakai neon berlebihan.
- [ ] Light theme.
- [ ] Dark theme.
- [ ] System theme.
- [ ] Bahasa Indonesia.
- [ ] English.
- [ ] Tidak ada UI string utama yang hardcoded di composable.
- [ ] Permission rationale dan error messages terlokalisasi.
- [ ] Loading, empty, error, unavailable, GPS weak, offline, paused, dan interrupted states tersedia.
- [ ] Ukuran tap target memadai.
- [ ] Font scaling/accessibility diperiksa.
- [ ] Layout diuji pada ukuran layar berbeda.
- [ ] Audit contrast dan readability.
- [ ] Audit app icon dan launcher resources.
- [ ] Tentukan applicationId/package identity final sebelum rilis publik.
- [ ] Periksa FileProvider authority, widget receivers, manifest references, dan test package setelah identitas ditetapkan.

**Acceptance criteria:**
- Tidak ada layar inti yang hanya placeholder.
- Semua string utama tersedia dalam dua bahasa.
- Tema dan layout konsisten.
- Identitas package final terdokumentasi sebelum release.

## PHASE 10 — Full QA, security review, release

**Tujuan:** membuktikan seluruh fitur utama bekerja melalui automated tests dan pengujian Android fisik.

- [ ] Jalankan clean build debug.
- [ ] Jalankan seluruh unit tests.
- [ ] Jalankan Robolectric tests.
- [ ] Jalankan instrumented tests pada emulator/device jika tersedia.
- [ ] Jalankan lint/static analysis.
- [ ] Periksa dependency vulnerabilities dan permission berlebih.
- [ ] Uji semua journey modes.
- [ ] Uji multi-mode journey.
- [ ] Uji GPS di area terbuka.
- [ ] Uji GPS di area gedung/urban.
- [ ] Uji GPS lemah dan recovery.
- [ ] Uji berhenti lama dan stationary drift.
- [ ] Uji perjalanan cepat dan mode Train.
- [ ] Uji screen off/background/locked.
- [ ] Uji notification actions.
- [ ] Uji TTS pada perangkat nyata.
- [ ] Uji widget pada launcher nyata.
- [ ] Uji reboot recovery sesuai kemampuan Android.
- [ ] Uji force-stop dan dokumentasikan batasan.
- [ ] Uji battery saver dan OEM battery restrictions.
- [ ] Uji database upgrade dan recovery.
- [ ] Uji GPX/CSV/PDF/Share Image.
- [ ] Uji offline: tracking, timer, calculations, storage, history.
- [ ] Uji map offline behavior: tile gagal tetapi tracking tetap berjalan.
- [ ] Uji Indonesian/English dan Light/Dark/System.
- [ ] Uji delete data saat idle dan saat sesi aktif.
- [ ] Uji long-running session dan penyimpanan berkala.
- [ ] Buat release build.
- [ ] Verifikasi APK dapat diinstal.
- [ ] Verifikasi signature dan package identity.
- [ ] Siapkan signing credentials secara aman; jangan commit ke repository.
- [ ] Catat ukuran APK, versionName/versionCode, minSdk/targetSdk, dan build result.
- [ ] Update README dengan build/install/privacy/limitations.
- [ ] Buat laporan QA final dengan hasil PASS/FAIL/BLOCKED.

**Acceptance criteria:**
- Tidak ada blocker P0/P1 terbuka.
- Build release berhasil.
- Automated test yang diklaim lulus benar-benar dijalankan.
- Pengujian fisik yang belum dilakukan ditandai secara jujur.
- Tidak ada data journey yang dikirim ke server.
- Semua fitur rilis pertama memenuhi PRD.

---

# 4. Spesifikasi teknis dan aturan domain yang harus konsisten

Bagian ini mencegah implementasi berbeda-beda antar layar atau antar developer.

## 4.1 Sumber kebenaran tracking

- TrackingService/engine menjadi pemilik lifecycle tracking.
- UI hanya mengirim command dan mengamati state.
- Widget dan notification membaca state yang sama.
- Database menyimpan state/data yang diperlukan untuk recovery.
- Jangan membuat timer terpisah yang berjalan sendiri di UI.
- Jangan membuat beberapa GPS listener yang memproses sampel yang sama.

## 4.2 Journey state

Definisikan state secara eksplisit dan transisinya tervalidasi:
- IDLE
- STARTING / ACQUIRING_GPS
- TRACKING
- MANUAL_PAUSED
- AUTO_PAUSED
- STOPPING
- COMPLETED
- INTERRUPTED / RECOVERY_REQUIRED

Tentukan command yang valid untuk setiap state. Command yang tidak valid harus ditolak secara aman dan tidak merusak database.

## 4.3 Definisi waktu

Tampilkan terpisah:
- Total Time
- Moving Time
- Stopped Time
- Manual Paused Time

Definisi Auto Pause harus konsisten. Jangan menjumlahkan waktu yang sama ke dua kategori. Dokumentasikan rumus dan gunakan fungsi perhitungan yang sama di dashboard, history, statistics, comparison, notification, widget, dan export.

## 4.4 Definisi jarak dan kecepatan

- Jarak hanya berasal dari sampel GPS yang lolos validasi.
- Current speed hanya ditampilkan jika tersedia dan cukup valid.
- Average speed Moving Time = total distance / moving time yang valid.
- Average speed Total Duration = total distance / total duration sesuai definisi yang disepakati.
- Maximum speed harus difilter dari GPS spikes.
- Unit internal harus konsisten; konversi ke km/km/h dilakukan pada boundary tampilan/export.
- Jika denominator nol atau data tidak cukup, tampilkan Unavailable.

## 4.5 Multi-mode

- Journey adalah satu perjalanan.
- JourneySegment merekam interval dan moda.
- Pergantian mode menutup segmen aktif dan membuka segmen baru.
- Semua segmen satu journey tidak boleh overlap.
- Durasi dan statistik per moda berasal dari segmen.
- Estimasi kalori dihitung per segmen dan ditandai sebagai perkiraan.
- Jangan gunakan moda awal/akhir untuk menyimpulkan seluruh aktivitas multi-mode.

## 4.6 GPS uncertainty

- Simpan accuracy dan timestamp.
- Jangan menyamarkan sampel buruk sebagai sampel akurat.
- Jangan membuat koordinat sintetis.
- Saat GPS lemah, tampilkan status yang benar.
- Jika data tidak cukup, statistik harus Unavailable, bukan angka default.
- Map tile availability tidak menentukan apakah GPS tracking dapat berjalan.

## 4.7 Recovery

- Persist state dan samples secara berkala.
- Gunakan monotonic clock untuk waktu dalam proses aktif.
- Gunakan wall-clock timestamps untuk catatan historis/recovery.
- Saat recovery, periksa konsistensi database dan persisted state.
- Jangan mengasumsikan waktu ketika perangkat mati sebagai moving time.
- Berikan Recover / Finish / Discard.
- Jangan menjanjikan service otomatis hidup setelah force-stop atau shutdown.

---

# 5. Struktur test yang wajib dikembangkan

Buat test sesuai lapisan, bukan satu test besar yang sulit didiagnosis.

## 5.1 Unit tests

- Distance calculation.
- Location validation.
- Accuracy thresholds.
- Duplicate sample handling.
- Timestamp ordering.
- GPS jump/drift.
- Mode-aware plausibility.
- Timer calculations.
- Manual pause/resume.
- Auto pause/resume hysteresis.
- Multi-mode segment accounting.
- Average/max speed.
- Calories estimate per segment.
- GPX serialization.
- CSV serialization.
- PDF report data preparation.
- Localization formatting.

## 5.2 Database/integration tests

- Insert journey.
- Insert location samples.
- Insert segments.
- Update journey.
- Rename/notes.
- Delete journey and children.
- Delete all while idle.
- Delete all with active session.
- Database migration.
- Recovery state restoration.
- Duplicate recovery prevention.
- Query newest-first.
- Multi-mode statistics.

## 5.3 Service/Android integration tests

- Foreground service start.
- Foreground notification creation.
- Pause/resume actions.
- Stop action.
- Service cleanup.
- Location callback lifecycle.
- Permission denied.
- GPS disabled.
- Notification permission denied.
- Process recreation.
- Widget update.
- Boot receiver behavior sesuai aturan platform.

## 5.4 Export tests

- GPX valid and parseable.
- CSV valid and escaped.
- PDF generator actually invoked.
- PDF multi-page behavior.
- Long notes.
- Journey without GPS points.
- Share image render dimensions and clipping.
- SAF output URI and write failure handling.

## 5.5 Device QA matrix

Catat perangkat, Android version, build version, tanggal, skenario, hasil, dan bukti.

| Skenario | Expected result | Evidence |
|---|---|---|
| Precise location granted | GPS tracking dapat dimulai | Device test |
| Approximate only | App menjelaskan keterbatasan dan tidak mengklaim akurat | Device test |
| Location Services off | Start ditahan/menunggu dengan pesan jelas | Device test |
| Internet off | GPS, timer, distance, local storage tetap berjalan | Device test |
| Map tiles unavailable | Map error tidak menghentikan tracking | Device test |
| Screen off | Service tracking berjalan sesuai batas Android | Device test |
| App background | Tracking tetap berjalan sesuai batas Android | Device test |
| Notification Pause | State berubah menjadi paused | Device test |
| Notification Resume | Tracking dilanjutkan | Device test |
| Notification Stop | Journey diselesaikan dan service berhenti | Device test |
| GPS signal lost | Status weak/unavailable, tidak membuat jarak palsu | Device test |
| GPS signal restored | Tracking pulih tanpa duplicate distance | Device test |
| Mode change | Segment baru, journey sama | Device test |
| Reboot | Interrupted session dapat ditangani | Device test |
| Force-stop | Limitasi dijelaskan; tidak ada klaim auto-restart | Device test |
| Battery saver/OEM control | Perilaku dicatat | Device test |
| TTS Indonesian/English | Announcement benar jika voice tersedia | Device test |
| Widget | Data mengikuti state aktual | Device test |
| Export formats | File valid dan dapat dibuka | File verification |

---

# 6. Prioritas backlog

Urutan prioritas kerja:

## P0 — Privacy/data safety blocker
- [~] GAP-01: Backup policy untuk data perjalanan. Source policy updated; awaiting automated and device verification.
- [ ] Verifikasi tidak ada network transmission data journey.
- [ ] Pastikan export manual tidak mengunggah data.

## P1 — Core reliability dan data integrity
- [~] GAP-02: Precise vs approximate permission. Precise permission is now required in UI and tracker preflight.
- [~] GAP-03: GPS readiness sebelum Start. Start is guarded by precise permission and enabled location services.
- [~] GAP-04: Room migration. Removed the empty migration placeholder and enabled schema export; migration QA remains.
- [~] GAP-05: Delete All Data dan active session. Delete-all now stops service and clears session, notification, widget and local data state.
- [~] GAP-06: Calories per segment. Added active-segment estimate and tests; validation pending.
- [~] GAP-07: Statistik per moda. Filters/counts use active journey segments; distance per mode now uses consecutive valid GPS sample pairs within the same active segment and skips pause, mode-change, recovery, and long-GPS-gap boundaries. Automated tests added; validation pending.
- [~] GAP-10: WakeLock/service lifecycle. Partial WakeLock is renewed at six-hour intervals and released on service destruction; physical battery/service QA remains.
- [~] GAP-11: Gradle Wrapper/reproducible build. CI now generates and commits the canonical wrapper; awaiting workflow result.
- [~] GAP-13: Test coverage dan CI. Added timestamp, mode, calories, delete-all, PDF instrumentation tests and Android CI. All 16 unit/Robolectric tests passed; lint permission findings have been guarded/suppressed with runtime checks; final CI pending.
- [ ] Seluruh PHASE 2 sampai PHASE 5.

## P2 — Feature correctness, usability, dan release quality
- [~] GAP-08: GPS fallback/dead code. Removed the duplicate direct GPS listener; Fused Location Provider is the sole sample source.
- [~] GAP-09: PDF multi-page dan test aktual. Added paginated report layout and Android instrumentation test for long notes; emulator boot requires software-CPU fallback on hosted CI.
- [ ] GAP-12: Final application identity.
- [ ] GAP-14: Full UI/UX audit.
- [ ] Seluruh PHASE 6 sampai PHASE 10.

Prioritas dapat dinaikkan jika ditemukan bug yang menyebabkan kehilangan data, jarak palsu, atau service tidak berhenti dengan benar.

---

# 7. Definition of Done per perubahan

Satu task baru boleh ditandai DONE apabila:

1. Kode implementasi sudah ada dan terhubung ke alur aplikasi.
2. Tidak ada placeholder untuk fungsi yang diklaim selesai.
3. Error dan permission state ditangani.
4. Test relevan dibuat atau diperbarui.
5. Test benar-benar dijalankan dan hasil dicatat.
6. Build terkait berhasil.
7. Tidak merusak data lama.
8. Tidak mengubah scope PRD.
9. Dokumentasi diperbarui jika perilaku/konfigurasi berubah.
10. Jika membutuhkan perangkat fisik, tandai NEEDS DEVICE QA sampai diuji.

---

# 8. Release acceptance checklist

Rilis pertama belum boleh disebut production-ready sampai semua poin berikut terpenuhi.

Status: [x] terverifikasi otomatis / [~] sudah diimplementasikan tetapi belum lolos QA perangkat fisik / [ ] belum selesai atau belum diverifikasi.

- [~] Semua fitur wajib PRD tersedia dan berfungsi; implementasi inti tersedia, final device QA masih pending.
- [~] Semua delapan moda perjalanan tersedia.
- [~] Multi-mode journey bekerja dan statistik berdasarkan segmen.
- [~] GPS filtering mencegah lonjakan jarak palsu; perlu uji GPS nyata.
- [~] Precise/approximate permission ditangani dengan benar.
- [~] GPS offline tracking berjalan melalui foreground service; perlu uji screen-off dan OEM battery management.
- [~] Stopwatch dan empat kategori waktu konsisten.
- [~] Auto Pause/Resume stabil; multi-sample freshness guard dan timer persistence sudah diperbaiki, perlu uji lapangan.
- [~] Background Foreground Service tersedia; perlu uji perangkat fisik.
- [~] Notification update dan actions diimplementasikan; perlu uji permission/channel dan action di perangkat.
- [~] TTS Indonesia/English diimplementasikan; pause policy, mute, DND, audio usage, dan phone-call suppression diperkuat, perlu uji engine nyata.
- [~] Recovery sesi terputus memiliki UI preflight; perlu uji process death/reboot.
- [~] Database memakai schema version 1, schema export, foreign keys, dan tanpa destructive fallback; belum ada migrasi legacy yang perlu dijalankan.
- [~] Local-only backup policy dikonfigurasi dengan backup dinonaktifkan; perlu verifikasi pada perangkat.
- [~] History, notes, rename, delete, compare tersedia; perlu regression QA.
- [~] Statistics, graph, elevation, calories estimate tersedia; perlu regression QA.
- [~] GPX, CSV, PDF multi-page, Share Image tersedia; PDF instrumentation lulus di Android emulator, physical-device export QA tetap pending.
- [~] Small dan Large widget tersedia; perlu uji launcher perangkat.
- [~] Light, Dark, System tersedia; perlu visual QA.
- [~] Indonesian dan English resource keys seimbang (188 string key per locale); perlu proofreading UI.
- [~] Journey GPS samples, route, dan notes tidak diunggah. Permintaan tile OpenStreetMap tetap mengirim koordinat tile dan metadata jaringan yang dapat mengungkap perkiraan area peta.
- [x] Build reproducible dari clean checkout pada commit `78b251b1e7dc1613668cfc6d3a05ad75c1e3e09a` melalui GitHub Actions.
- [x] CI build/test lulus pada commit final: 35 unit/Robolectric tests + 3 Android instrumentation tests, 0 failures; lint dan debug APK assembly lulus.
- [~] Debug APK berhasil dibangun dan diarsipkan; instalasi serta verifikasi pada perangkat fisik belum dilakukan. Signed release APK menunggu package identity dan credentials owner.
- [ ] Signing dan package identity final disetujui owner.
- [ ] Device QA report tersedia.
- [x] README dan known limitations diperbarui.

---

# 9. Format laporan setiap fase

Setelah menyelesaikan setiap fase, tulis laporan dengan format berikut:

## Phase [nomor] — [nama]
**Status:** DONE / IN PROGRESS / BLOCKED

### Perubahan
- File yang diubah.
- Perilaku yang diperbaiki.
- Migration/configuration yang ditambahkan.

### Temuan
- Bug yang ditemukan.
- Risiko yang masih ada.
- Perbedaan dari PRD.

### Verifikasi
- Build command dan hasil.
- Test command dan hasil.
- Device test dan hasil, jika ada.

### Sisa pekerjaan
- Checklist task yang belum selesai.
- Blocker/dependency.
- Apakah perlu persetujuan pemilik proyek.

Jangan menyatakan fase selesai jika acceptance criteria fase tersebut belum terpenuhi.

---

# 10. Keputusan produk yang tidak boleh diasumsikan

Jika menemukan detail teknis yang belum ditentukan, pilih implementasi paling aman dan paling dekat dengan PRD. Jika pilihan tersebut mengubah perilaku produk, minta persetujuan sebelum mengubahnya.

Jangan mengasumsikan:
- cloud backup diizinkan;
- data lokasi boleh dikirim ke pihak ketiga;
- approximate location setara dengan precise GPS;
- Auto Pause harus menghentikan Total Time;
- waktu perangkat mati boleh dihitung sebagai waktu perjalanan;
- kalori adalah nilai akurat;
- elevasi selalu tersedia;
- mode awal mewakili seluruh perjalanan multi-mode;
- offline map download termasuk scope;
- fitur baru boleh ditambahkan hanya karena mudah dibuat.

---

# 11. Catatan status awal

Status awal dokumen ini:

- Fondasi aplikasi sudah tersedia di repository.
- Banyak fitur PRD sudah memiliki implementasi awal.
- Temuan GAP-01 sampai GAP-14 harus diverifikasi dan ditangani sesuai prioritas.
- Automated tests tersedia, tetapi belum membuktikan seluruh perilaku aplikasi.
- Pengujian GPS/background/TTS/widget/battery pada perangkat Android fisik belum dapat dianggap selesai hanya dari source repository.
- Build release dan instalasi APK harus diverifikasi di environment Android yang sesuai.

**Status keseluruhan awal: IMPLEMENTATION EXISTS — VALIDATION AND HARDENING REQUIRED.**

---

# 12. Instruksi akhir untuk developer/AI agent

Baca file PRD dan `point.md` ini sebelum setiap sesi kerja. Lanjutkan dari status checklist yang tercatat; jangan mengulang dari nol dan jangan menganggap task yang belum memiliki bukti sebagai selesai.

Kerjakan secara berurutan:
1. P0 privacy/data safety.
2. P1 reliability, permissions, database, session lifecycle, GPS, timer, background service.
3. Multi-mode correctness.
4. TTS, map, dashboard, widget.
5. History, statistics, comparison, export.
6. UI/UX, localization, accessibility.
7. Full QA, CI, release.

Jaga agar implementasi tetap sesuai PRD. Jangan mengurangi fitur, jangan menambah scope tanpa persetujuan, jangan membuat data palsu, dan jangan mengklaim pengujian yang belum dilakukan.

**Tujuan akhir: Smart GPS Tracker yang benar-benar berfungsi sebagai GPS journey tracker Android, akurat sejauh data dan perangkat memungkinkan, stabil dalam batasan Android, menjaga privasi data perjalanan, dan memenuhi seluruh PRD.**


---

# 13. Execution checkpoint — 2026-12-03

**Active work branch:** `fix/smart-gps-final-ci`  
**Product source of truth:** `public/assets/aistudio/Smart_GPS_Tracker_PRD_06ce8e98.md`  
**Backlog:** this `point.md`

## Source changes applied in this execution

- Disabled Android automatic backup and added explicit exclusions for cloud backup and device-to-device transfer of app data.
- Changed location readiness to require precise location; approximate-only permission no longer qualifies as ready for GPS route tracking.
- Added a GPS/location-services preflight before a new journey can be created.
- Removed the parallel direct GPS listener to prevent duplicate location samples; Fused Location Provider remains the single location sample source.
- Added future-timestamp rejection and a GPS-unavailable state after prolonged acquisition without a fix.
- Removed the empty Room migration placeholder and enabled Room schema export configuration.
- Added safe Delete All Data orchestration that stops tracking, clears notifications and widgets, clears the active journey pointer, then deletes local journey records.
- Added segment-based calorie estimation and mode-aware filtering/aggregate statistics.
- Corrected mode-distance aggregation to calculate actual distance from valid GPS sample pairs inside each ACTIVE segment; no duration-based distance apportionment is used. Completed-journey samples are fetched on demand so live GPS sampling does not trigger a full history aggregate refresh.
- Reworked PDF export to paginate long notes instead of silently truncating them.
- Added unit/Robolectric tests for multi-mode calories, mode aggregates, future timestamps, PDF generation, and journey delete cascade.
- Added Android CI for JDK/SDK setup, Gradle Wrapper generation, Room schema snapshot persistence, unit/Robolectric tests, lint, debug APK build, and artifact upload.

**Latest source update:** service wake-lock renewal is implemented; a shared development-only debug keystore is committed for consistent debug APK updates.  
**Latest automated results:** 16 unit/Robolectric tests passed. A debug APK was assembled and uploaded successfully. The PDF instrumentation step reached the emulator setup but the hosted runner lacked KVM hardware acceleration; CI now opts into the emulator's software CPU mode. Lint reported two guarded notification-permission warnings; runtime permission/system-toggle checks and targeted lint annotations have been added.  

**Latest CI finding:** compilation passed after lifecycle imports were added. Robolectric tests then failed because API 36 requires Java 21, so CI has been moved to JDK 21. The debug build also found the repository's expected `debug.keystore` missing; a shared development-only key has now been added. The next CI run must verify tests, lint, APK and wrapper/schema generation.  

**Latest CI finding:** Kotlin compilation reported missing imports for the lifecycle resume effect; imports have now been added. The next CI run must confirm the fix before test/build status can advance.

## Verification status

- [~] Source edits are committed to the working branch.
- [~] Automated tests have been added but are not marked DONE until CI actually executes them successfully.
- [~] CI workflow has been added; current workflow execution must complete before build/test/lint can be marked DONE.
- [ ] Verify generated `gradlew`, `gradlew.bat`, and `gradle-wrapper.jar` are committed.
- [ ] Verify generated Room schema JSON is committed.
- [ ] Verify clean debug build, unit/Robolectric tests, lint, and APK artifact.
- [ ] Review and resolve every compile/test/lint finding.
- [ ] Complete the remaining Phase 0–10 tasks.
- [ ] Perform physical Android QA for GPS, background service, notifications, TTS, widgets, reboot recovery, battery behavior, and exports.
- [ ] Finalize applicationId/package identity only after the project owner chooses the public identity; the temporary current ID has intentionally not been changed without approval.
- [ ] Build and verify a signed release APK using valid release signing credentials.

**Do not mark this project production-ready from this checkpoint.** The source changes above are implementation progress, not proof of a fully validated release. Continue from this checkpoint and preserve the PRD scope.

## 14. Latest continuation — 2026-12-04

- Opened draft pull request #1: https://github.com/Morepp461/Smart-GPS-Tracker-/pull/1
- Replaced the duration-apportioned transport-mode distance calculation with GPS-sample-based segment distance. Pairs are counted only when both valid samples lie within the same ACTIVE segment and the sample gap is at most 30 seconds; pause, mode-change, and recovery boundaries are not bridged.
- Added DAO/repository retrieval of completed-journey GPS samples on demand. Aggregate statistics do not subscribe to every live GPS sample insertion.
- Added tests for per-mode GPS distance, pause exclusion, long GPS gaps, and legacy journeys without segment records.
- CI for the current pull request is queued and has not yet produced a result. Do not mark this work verified until the current branch SHA passes tests, lint, emulator PDF test, and APK assembly.


---

## 15. Continuation checkpoint — 2026-12-04

### Verified against the current PR branch

- PR #1 remains open as a draft; its head is `fix/smart-gps-final-ci`.
- The current source tree includes Kotlin/Compose screens, local Room persistence, Fused Location Provider, foreground tracking service, TTS, OpenStreetMap tile rendering, history, statistics, comparison, GPX/CSV/PDF/share-image export, and small/large Glance widgets.
- The current CI run passed the unit/Robolectric test step.
- The prior CI run failed in the emulator-runner step: the emulator repeatedly reported `adb: device offline`, eventually booted, then Android system services returned broken-pipe errors and the runner exited with code 224. Lint, APK assembly, and wrapper/schema verification were skipped because they were in the same sequential job.
- This was an emulator infrastructure/boot failure, not evidence that the PDF instrumentation test passed or failed at the assertion level.

### CI reliability change applied

- Split Android CI into independent `verify` and `instrumentation` jobs.
- The `verify` job now runs unit/Robolectric tests, lint, debug APK assembly, Gradle Wrapper/Room schema checks, and uploads the debug APK independently of emulator availability.
- The instrumentation job now has its own timeout and emulator setup, explicitly requests software CPU emulation, and uploads instrumentation reports even when the test step fails.
- The new workflow run must still complete before these checks can be marked DONE.

### Remaining validation

- [ ] Confirm the new CI run completes both jobs.
- [ ] Review lint output and fix all actionable findings.
- [ ] Verify the debug APK artifact can be downloaded and installed.
- [ ] Confirm PDF instrumentation assertions execute and pass on the emulator.
- [ ] Continue Phase 0–10 implementation and acceptance audit.
- [ ] Perform physical-device QA for GPS accuracy, screen-off/background tracking, notification actions, TTS, widget refresh, reboot recovery, OEM battery restrictions, and export/share behavior.
- [ ] Finalize public application identity only after the owner confirms the intended package identity; do not replace the current AI Studio package ID by assumption.
- [ ] Build a signed release only with valid owner-controlled release signing credentials.

**Current status remains: IMPLEMENTATION IN PROGRESS — AUTOMATED AND DEVICE VALIDATION REQUIRED.**


---

# 16. Execution checkpoint — 2026-12-04

## Source of truth
- PRD utama tetap menjadi source of truth: `public/assets/aistudio/Smart_GPS_Tracker_PRD_06ce8e98.md`.
- File PRD di repo berawal identik dengan upload sumber proyek `Smart_GPS_Tracker_PRD.md`. Setelah persetujuan eksplisit pemilik produk, Section 28 repo PRD mencatat perubahan resmi configurable notification cadence; file upload proyek tetap menjadi baseline awal.
- `point.md` adalah backlog dan acceptance tracker. Status checklist di Section 8 memakai [x] untuk terverifikasi, [~] untuk sudah diimplementasikan tetapi belum lolos device QA, dan [ ] untuk belum selesai.

## Implementasi terbaru pada branch `fix/smart-gps-final-ci`
- Auto Pause memakai minimal tiga sampel stationary yang masih segar; stale GPS sample tidak dapat memicu pause. Auto-pause checkpoint disimpan setelah timer snapshot diperbarui.
- Notification permission banner tetap tersedia saat tracking aktif jika izin/channel dimatikan. Recovery action dinonaktifkan sampai precise location dan GPS siap.
- Notification action pause/resume/stop/profile-refresh memastikan tracking service kembali berada di foreground sebelum diproses.
- Map lifecycle OSMDroid mengikuti lifecycle Compose; redraw yang tidak perlu dikurangi, rute panjang disederhanakan untuk display, dan fallback offline memiliki aksi retry.
- TTS menggunakan navigation-guidance audio attributes, tidak mengumumkan saat media volume mute, saat panggilan aktif, atau ketika Android mengungkap DND aktif. Preferensi `ttsSpeakOnPause` berlaku untuk manual dan auto pause. Aplikasi tidak meminta izin untuk melewati DND.
- Launcher icon raster lama diganti dengan vector adaptive icon, fallback vector untuk Android lama, dan monochrome icon Android 13+.
- Dependency template Firebase/Secrets/cloud yang tidak digunakan dihapus. Kotlin Serialization dipertahankan karena dipakai typed navigation.
- Resource string tidak terpakai dibersihkan; kedua locale memiliki 180 string key yang seimbang.
- README menjelaskan schema Room version 1, backup policy, TTS audio behavior, icon resources, dan signing alias.

## Verification
- Branch aktif: `fix/smart-gps-final-ci`; pull request aktif: #3. PR #1 dan #2 ditutup sebagai percobaan CI sebelumnya.
- Latest commit `78b251b1e7dc1613668cfc6d3a05ad75c1e3e09a` passed 35 unit/Robolectric tests with 0 failures, Android lint, debug APK assembly, Gradle Wrapper verification, and Room schema verification.
- Lint menghasilkan 78 warning non-blocking, terutama KTX style suggestions dan rekomendasi versi dependency/toolchain; tidak ada lint error yang menggagalkan build.
- Tiga Android instrumentation tests lulus pada emulator API 35 dengan 0 failures: application context, MainActivity startup, dan PDF multi-page export (`writesMultiPagePdfForLongJourneyNotes`).
- GitHub Actions run `47223257119` berstatus `success` untuk kedua job: Unit tests/lint/debug APK dan PDF export instrumentation.
- Debug APK final berasal dari workflow run yang sama dan tersedia sebagai artifact `smart-gps-tracker-debug`.
- Automated CI selesai. Physical-device QA, public applicationId approval, dan release signing credentials tetap menjadi acceptance gate.

## Remaining acceptance gates
1. CI final: unit/Robolectric, lint, assembleDebug, dan PDF instrumentation pada emulator TCG.
2. QA perangkat fisik: GPS accuracy/drift, screen-off tracking, OEM battery restriction, notification actions/permission, TTS Indonesian/English, mute/DND/call suppression, auto/manual pause-resume, process death/reboot recovery, widgets, serta GPX/CSV/PDF/share.
3. Owner menetapkan applicationId final dan menyediakan release keystore beserta credentials. Tidak ada package identity atau signing key yang ditebak.
4. Jangan merge ke `main` sebelum CI final dan acceptance QA yang diwajibkan selesai.


---

# 17. User-requested refinement — notification cadence and Liquid Glass

## Notification cadence
- Added five persistent DataStore options: every 1 minute, 5 minutes, 10 minutes, 30 minutes, and 1 hour. The approved change is documented in repository PRD Section 28.
- The ongoing notification is still a single notification ID; periodic refreshes update the existing notification rather than posting new notifications.
- Periodic refresh cadence is calculated from journey elapsed duration and the selected interval. Changing the interval during an active journey immediately refreshes the current notification and starts the next interval from the current elapsed-time bucket.
- State transitions (pause, resume, stop, GPS/provider changes) continue to refresh the notification immediately, independent of the selected periodic cadence.
- TTS remains independently scheduled every minute as specified by PRD; notification interval selection does not change TTS cadence.
- Default remains every 1 minute for compatibility with the PRD and existing users.
- Indonesian and English settings labels are provided.

## Liquid Glass UI refinement
- Existing glass cards were too opaque and had weak contrast/highlight, making them look like ordinary gradient cards.
- Increased translucency, layered gradient treatment, specular top reflection, brighter fine border, and elevation on the shared `LiquidGlassCard` component.
- Applied a matching glass treatment to the bottom navigation bar.
- Existing shared glass cards continue to be used across Home, History, Statistics, Journey Detail, Comparison, and Settings. No GPS/tracking behavior is coupled to UI effects; expensive real-time backdrop blur is intentionally avoided to protect tracking performance.

## New automated coverage
- Added interval-boundary unit tests for all five choices, including just-before, exact-boundary, and after-boundary cases, plus zero/negative elapsed-time handling.
- CI on the latest commit must pass unit/Robolectric tests, lint, debug APK assembly, Room/Gradle verification, and PDF instrumentation before this refinement is marked verified.

## Remaining acceptance gates
- [x] Latest CI run `47223257119` passes all jobs, including PDF instrumentation.
- [ ] Install and inspect the latest debug APK on a physical Android device for glass appearance, settings persistence, notification cadence, and background behavior.
- [ ] Physical-device QA from the prior checkpoint remains required.
- [ ] Release package identity and owner-controlled signing credentials remain to be finalized.


---

# 18. Final automated verification — 2026-12-04

- **Branch:** `fix/smart-gps-final-ci`
- **PR:** https://github.com/Morepp461/Smart-GPS-Tracker-/pull/3
- **Verified commit:** `78b251b1e7dc1613668cfc6d3a05ad75c1e3e09a`
- **GitHub Actions run:** `47223257119` — both jobs succeeded.
- **Unit/Robolectric:** 35 tests, 0 failures, 0 skipped.
- **Android instrumentation:** 3 tests, 0 failures, 0 skipped. PDF multi-page export assertion passed.
- **Lint:** 78 warnings, 0 build-blocking lint errors.
- **Debug APK:** assembled and uploaded as `smart-gps-tracker-debug`.
- **Resource parity:** 188 string keys in English and 188 in Indonesian.
- **Notification settings:** five persistent options (1, 5, 10, 30, 60 minutes); immediate state-transition updates remain independent of periodic interval; TTS remains one-minute cadence.
- **Liquid Glass:** shared cards enhanced with translucent layered surfaces, specular highlights, borders and elevation; ambient gradient and glass bottom navigation added.

## Remaining owner/device acceptance
1. Install APK on the target Android phone and verify visual Liquid Glass appearance.
2. Test each notification interval during a real journey, including background/screen-off operation and immediate pause/resume updates.
3. Verify GPS accuracy, Auto Pause/Resume, TTS, widgets, recovery, battery restrictions, and export/share on physical hardware.
4. Owner approves final `applicationId` and supplies release signing credentials before signed production release.

**Do not mark production-ready or merge to `main` until the physical-device QA and owner-controlled release identity/signing gates are complete.**


---

# 19. Regression audit — 2026-12-04

## User-reported release-blocking defects

1. Dark theme rendered default text in black on dark surfaces.
2. App crashed after changing theme and language, then navigating from Settings back to Home.

## Source-level root cause and fixes

- **Confirmed dark-theme defect:** the root app content had no theme-aware LocalContentColor owner. The top-level Scaffold used a transparent container, so Text composables without an explicit color could inherit Compose's default black content color. SmartGpsTrackerTheme now wraps its entire content in a full-size Material 3 Surface with colorScheme.background and colorScheme.onBackground. Nested Material components continue to provide their own semantic content colors.
- **Locale configuration hardening:** MainActivity now provides both the localized Context and its matching LocalConfiguration. This keeps Compose resource resolution synchronized with the selected in-app language rather than changing only the context.
- **Map context lifecycle hardening:** RouteMapView now keys its remembered OSMDroid MapView to the localized Context, so a language/configuration change cannot retain a view constructed from an obsolete configuration context. Existing lifecycle observer cleanup remains in place.
- **Regression tests added:** Separate Robolectric tests verify default content color is light in Dark mode and dark in Light mode. Android instrumentation test exercises Settings → Dark/English → Home → Light/Indonesian → Home → System defaults, and asserts the actual localized section title changes.

## Full source audit performed

Reviewed the PRD and current point.md, enumerated all 39 Kotlin production source files, and performed a source scan for unfinished markers (TODO, FIXME, NotImplemented, and empty catch blocks). No such unfinished markers were found in the scanned source files. This is a source audit only, not proof that every feature passes device QA.

The critical implementation areas were rechecked at source level:
- Tracking coordinator: start/recovery, pause/resume, mode boundaries, stop/save, GPS sample processing, one-second timer/checkpoint, notification cadence, TTS cadence, provider changes, and delete-all orchestration.
- Foreground service: foreground promotion, GPS callbacks, timer loop, wake-lock renewal/release, and service destruction.
- GPS: precise permission, provider readiness, adaptive sampling, request failure handling, and callback cleanup.
- Timer: monotonic accumulation and separate moving/stopped/manual-pause/auto-pause accounting.
- Local storage: Room schema version 1, foreign-key/cascade schema, repository transactions, and local-only data handling.
- UI: shared theme, glass cards, all primary screens, navigation, locale resources, and route-map lifecycle.
- Export: GPX, CSV, multi-page PDF, and share image implementations.
- Widgets: small/large Glance widget implementations and update path.

## Verification state after this audit

- [x] Confirmed and fixed root default-content-color inheritance for Dark and Light themes.
- [x] Added matching Compose LocalConfiguration for the selected in-app locale.
- [x] Keyed OSMDroid MapView lifetime to the active localized Context.
- [x] Added separate Robolectric theme contrast regression tests for Dark and Light modes.
- [x] Added Android instrumentation regression test for repeated theme/language changes and navigation back to Home, including assertions that UI strings actually switch language.
- [ ] Current-head CI must pass unit/Robolectric, lint, APK assembly, wrapper/schema checks, and Android instrumentation before the new build is accepted.
- [ ] Emulator infrastructure failure from run 47227210810 must be distinguished from an assertion failure; that run's emulator reached boot-complete but Android system services returned Broken pipe and adb exited 224 before test execution.
- [ ] Inspect all newly generated test reports and lint findings from the latest commit.
- [ ] Install the new APK on the target physical Android device and verify Dark/Light/System contrast, language switching, Settings-to-Home navigation, and repeated app relaunch.
- [ ] If the navigation crash remains on-device, capture the Android crash stack trace (exception + Caused by chain) and fix the exact runtime failure; the supplied screen recording shows the system crash dialog but not its stack trace.
- [ ] Complete all existing physical-device acceptance gates from Sections 16–18: GPS accuracy/drift, screen-off/background tracking, OEM battery behavior, notification interval timing/actions, TTS, auto/manual pause-resume, process death/reboot recovery, widgets, and export/share.
- [ ] Owner package identity and release signing credentials remain release gates.

**Status:** SOURCE FIXES IMPLEMENTED — CURRENT-HEAD CI AND DEVICE REGRESSION QA PENDING. Do not mark the app production-ready or merge to main until the remaining acceptance gates are satisfied.

- [x] Diagnosed Robolectric CI failure from downloaded HTML report: Maven Central returned HTTP 429 at repo1.maven.org for `android-all-instrumented` before Robolectric test class setup. Configured Robolectric test runtime to use `https://repo.maven.apache.org/maven2` instead.
- [ ] Re-run current-head CI after Maven endpoint change; verify all Robolectric test methods execute and pass.

- [x] Current-head unit/Robolectric suite passed: 37 tests, 0 failures, 0 skipped (CI run `47255752185`, code commit `34de1142ce36245347bca7133a3b391379550184`).
- [x] Android lint completed without build-blocking errors; report contains 78 non-blocking warnings (mostly KTX style suggestions and dependency/SDK version notices).
- [x] Debug APK assembled and uploaded as workflow artifact `smart-gps-tracker-debug` (artifact ID `15804880385`).
- [x] Gradle Wrapper and Room schema checks passed.
- [ ] Android emulator instrumentation remains in progress in CI run `47255752185`; do not mark automated verification complete until it passes.
- [ ] Physical-device QA and release signing/owner identity gates remain open.


---

# 5. Revalidation checkpoint — 2026-12-04

Bagian ini memperbarui temuan audit awal berdasarkan source pada branch `fix/smart-gps-final-ci`. Temuan lama yang sudah berubah tidak boleh diperlakukan sebagai kondisi terkini.

## 5.1 Temuan yang sudah diperbaiki / diverifikasi pada source

- [x] **GAP-01 — Backup/privacy policy:** manifest sekarang memakai `android:allowBackup="false"`; `backup_rules.xml` mengecualikan root, files, database, shared preferences, dan external; `data_extraction_rules.xml` mengecualikan data tersebut untuk cloud backup dan device transfer.
- [x] **GAP-02 — Precise location:** `FusedLocationTracker.hasLocationPermission()` hanya menerima `ACCESS_FINE_LOCATION`. Approximate-only tidak memenuhi syarat tracking.
- [x] **GAP-03 — GPS preflight:** `startNewJourney()` memeriksa precise permission dan GPS provider aktif sebelum membuat Journey. Recovery/resume juga memeriksa keduanya.
- [x] **GAP-04 — Room baseline:** schema aktif adalah version 1 dengan `exportSchema = true`; schema JSON dikontrol versi dan diverifikasi CI. Belum ada perubahan schema yang membutuhkan migration. Jangan menambahkan migration kosong atau destructive migration.
- [~] **GAP-05 — Delete All Data:** `TrackingCoordinator.deleteAllDataSafely()` menghentikan timer aktif, location updates, foreground service, active journey pointer, tracking/recovery notifications, menghapus data repository, mereset state, dan memperbarui widget. Foreign key child records memakai `ON DELETE CASCADE`.
- [x] **GAP-06 — Segment calories:** kalkulasi menggunakan `estimateCaloriesBySegments()`, mengalokasikan moving time ke segmen ACTIVE dan mengabaikan segmen pause. Unit tests tersedia. Nilai tetap estimasi, bukan pengukuran.
- [x] **GAP-07 — Mode statistics:** `JourneyModeStatistics` menghitung jumlah/distance berdasarkan ACTIVE segments dan pasangan sampel GPS valid, dengan pengujian mode-switch, pause, long gap, recovery boundary, dan legacy journey.
- [~] **GAP-08 — GPS provider strategy:** implementasi menggunakan Fused Location Provider sebagai satu-satunya provider sampel; `LocationManager` hanya memeriksa status GPS provider. Tidak ada fallback listener kedua yang dapat menggandakan sampel. Recovery provider tetap perlu device QA.
- [~] **GAP-09 — PDF pagination:** generator PDF memiliki pagination dan test instrumentasi yang membuat catatan panjang, memeriksa header PDF, dan memastikan jumlah halaman lebih dari satu. Test ini belum dapat dinyatakan lulus sampai job emulator CI sukses.
- [~] **GAP-10 — WakeLock/background:** service memperbarui WakeLock sebelum timeout dan melepaskannya pada `onDestroy()`. Perilaku background jangka panjang tetap NEEDS DEVICE QA pada perangkat OEM.
- [x] **GAP-11 — Gradle Wrapper:** wrapper scripts, wrapper JAR, dan properties tersedia; CI memeriksa keberadaannya.
- [~] **GAP-12 — Application identity:** pemilik proyek menyetujui `id.morepp.smartgpstracker`; applicationId telah diperbarui di Gradle. FileProvider authority memakai `${applicationId}` secara dinamis.

## 5.2 CI dan release checkpoint

- Automated run sebelumnya pada commit `34de1142ce36245347bca7133a3b391379550184` mencatat 37 unit/Robolectric tests lulus, lint sukses, dan debug APK berhasil dibuat.
- Run `47256718106` kemudian gagal pada instrumentation karena emulator API 35 tidak merespons perintah ADB, dilaporkan sebagai `Unknown API Level` dan `No compatible devices connected`. Ini kegagalan emulator CI, bukan bukti test PDF lulus atau gagal pada assertion.
- Opsi emulator CI telah diubah dengan menghapus `-accel off` agar runner dapat memakai akselerasi yang tersedia. Run pada head terbaru wajib diperiksa sebelum merge.
- Panduan signing permanen tersedia di `RELEASE_SIGNING.md`. Workflow signed-release belum diaktifkan pada branch ini; penambahannya ditunda sampai physical-device QA selesai dan PR masuk ke default branch, agar tidak menambah workflow check yang belum dapat dijalankan pada branch kerja.
- **Belum ada release APK signed yang dapat didistribusikan.** Signing key harus dibuat dan disimpan oleh pemilik proyek melalui GitHub repository secrets; jangan pernah commit ke repository atau mengirim password/key lewat chat.

## 5.3 Gate yang masih terbuka

- [ ] CI pada head terbaru: unit/Robolectric, lint, debug APK, dan emulator instrumentation semuanya sukses.
- [ ] Periksa semua layar dan state UI pada perangkat nyata.
- [ ] Uji GPS fisik, kualitas sinyal, drift, akurasi, multi-mode, dan jarak pada rute nyata.
- [ ] Uji screen-off/background, notification actions, TTS, widget, reboot recovery, battery saver, dan pembatasan OEM.
- [ ] Uji seluruh export pada perangkat nyata dan aplikasi pembaca file.
- [ ] Setelah physical-device QA dan workflow release tersedia di default branch, pemilik proyek menambahkan signing secrets dan menjalankan workflow release.
- [ ] Instal dan verifikasi signed release APK pada perangkat nyata.
- [ ] Tutup PR setelah seluruh gate yang dapat diuji lulus; jangan merge hanya karena debug APK berhasil dibuat.

Status ini tidak menyatakan aplikasi sudah siap produksi. Semua hasil yang memerlukan perangkat fisik atau signing key tetap terbuka sampai ada bukti aktual.


## 5.4 Strict PRD alignment update

- Configurable ongoing-notification cadence (1, 5, 10, 30, or 60 minutes) is retained because it is an owner-approved requirement in repository PRD Section 28. Default remains one minute; TTS remains independently scheduled every minute.
- Share Image failures now surface an error toast instead of silently swallowing the error. The ViewModel also catches failures from both image generation and launching the Android share sheet.
- Android CI runs on pull requests and pushes to `main`; feature-branch push runs are intentionally disabled to avoid duplicate CI executions for each PR commit. Documentation-only updates to README, point.md, DEVICE_QA.md, and RELEASE_SIGNING.md do not trigger Android builds.


## 5.5 Current-head CI dependency throttling — 2026-12-04

- CI run `47267137393` compiled Kotlin successfully, but the Robolectric suite reported 30 tests completed and two class setup failures before assertions. The downloaded verification report identifies HTTP 429 while fetching `org.robolectric:android-all-instrumented:16-robolectric-13921718-i7` from `repo.maven.apache.org`.
- The configured Robolectric runtime repository is being moved to the Google Cloud Storage Maven Central mirror to avoid the current Central rate limit. This is a CI dependency-resolution change, not a test assertion fix.
- [ ] Re-run current-head CI and verify all unit/Robolectric tests execute and pass; inspect reports for any remaining assertion failures.
- [ ] Confirm the independent PDF instrumentation job completes and its assertions pass.


## 5.6 Current release checkpoint — 2026-12-04 (owner request: complete remaining work)

- Current PR: #3, branch `fix/smart-gps-final-ci`, target `main`. The PR remains open and unmerged.
- Latest verified successful automated stage on the preceding commit: 37 unit/Robolectric tests passed; Android Lint passed; debug APK assembled and uploaded; Gradle Wrapper and Room schema checks passed.
- Run `47267865410` on commit `a389a7e3de7e268036ba6bf40e183afa7820a3c8`: the PDF instrumentation job did **not** execute its assertions. Android emulator package installation failed with `INSTALL_FAILED_VERIFICATION_FAILURE` because integrity verification timed out. UTP then reported zero tests and AGP failed while trying to parse the malformed/empty test-result XML. The resulting Gradle report `NullPointerException` is secondary to the failed APK installation; it is not evidence of a PDF generator assertion failure.
- CI workflow change on `dd53e3da1b355728146bafc91c8bfefb20c4d7aa`: disable Android package verification on the disposable CI emulator before installing instrumentation APKs. This must be confirmed by the next run; do not mark emulator tests passed based on the configuration change alone.
- Added `.github/workflows/android-release.yml` on `07b11ff526e8bf0b7450430913f88318b4c5332d`. It is a manual, owner-controlled release workflow. It requires repository Actions secrets `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`, and `KEY_ALIAS`; it decodes the owner-provided permanent key only into the runner temp directory, builds `assembleRelease`, verifies APK signature and application ID, and uploads the signed APK. No temporary signing key is generated.
- The release workflow is present on the PR branch and becomes manually runnable from the Actions tab after it is merged to the default branch. It cannot produce a signed release until the owner has created/backed up the permanent keystore and configured all four secrets.
- Physical-device QA remains owner/device-dependent. The repository contains `DEVICE_QA.md`; none of its physical-device checkboxes may be marked complete without actual evidence from the Android handset. In particular, GPS accuracy, screen-off/background operation, OEM battery restrictions, TTS, notification cadence/actions, widgets, recovery, and export/share still require physical verification.
- [ ] Current-head CI must pass both jobs, including actual PDF instrumentation assertions.
- [ ] Physical-device QA must be executed and recorded on the target handset.
- [ ] Owner must configure permanent signing secrets; run the release workflow; verify signature and package identity; install and test the release APK.
- [ ] Final code review, merge PR #3, then verify the default-branch CI result.
- Production-ready status remains **BLOCKED** until every applicable gate above has evidence.


## 5.7 Release workflow sequencing clarification — 2026-12-04

- A manual-only workflow cannot be manually dispatched until its workflow definition exists on the default branch. To avoid a circular dependency between "signed release before PR #3 merge" and "release workflow only available after merge", the release workflow has been split into a workflow-only PR: [PR #4](https://github.com/Morepp461/Smart-GPS-Tracker-/pull/4).
- PR #4 contains only `.github/workflows/android-release.yml`; it does not include application source changes. After the owner reviews and merges PR #4, configure the four permanent signing secrets and run **Actions → Android Release**, selecting branch `fix/smart-gps-final-ci`.
- Install and test the resulting signed APK on the physical Android device. Only after that, physical-device QA, and current-head CI pass should PR #3 be merged.
- PR #3 also contains the same release workflow file so the branch remains self-contained. Once PR #4 is merged, the identical file in PR #3 should produce no additional effective workflow change against the updated base.


## 5.8 Owner decision — direct APK distribution, no private keystore — 2026-12-04

- Owner confirmed the app will not be published to Google Play and does not require a private upload keystore.
- Release variant signing is therefore configured to use the repository's existing stable `debug.keystore` via `debugConfig`. This produces an installable sideload APK without private signing secrets. Keep that exact key unchanged for future updates; changing it causes Android signature mismatch on update.
- Android CI now assembles both debug and release variants and uploads `smart-gps-tracker-debug` and `smart-gps-tracker-release` artifacts after all preceding verification steps succeed.
- Removed the private-keystore-only `android-release.yml` workflow. The separate workflow-only PR #4 is obsolete and should be closed.
- Remaining gates are current-head automated CI (including PDF instrumentation assertions) and physical-device QA. The release APK must be delivered only after CI succeeds; do not claim device-only GPS/background behavior verified without handset evidence.
