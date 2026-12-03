# PRODUCT REQUIREMENTS DOCUMENT (PRD)
# SMART GPS TRACKER

Developer: Morepp
Platform: Android
Product: Free GPS Journey Tracker
Language: Indonesian and English
Storage: Local device storage
Distance: Kilometer (km)
Speed: Kilometer per hour (km/h)
Monetization: Free, no advertisements

---

# 1. PRODUCT OVERVIEW

Smart GPS Tracker adalah aplikasi Android untuk memantau dan merekam perjalanan menggunakan GPS secara real-time.

Aplikasi mendukung semua jenis perjalanan, termasuk berjalan kaki, berlari, bersepeda, sepeda motor, mobil, bus, kereta, dan moda transportasi lainnya.

Aplikasi harus mampu:
- Menghitung total jarak perjalanan.
- Menghitung total waktu perjalanan.
- Menghitung waktu aktif bergerak.
- Menghitung waktu berhenti.
- Menghitung kecepatan perjalanan.
- Merekam rute GPS.
- Menampilkan statistik perjalanan.
- Memberikan notifikasi tracking dengan interval yang dapat dipilih: 1, 5, 10, 30, atau 60 menit.
- Membacakan informasi perjalanan menggunakan Text-to-Speech (TTS).
- Tetap melakukan tracking ketika aplikasi berada di background dan layar HP mati.

Aplikasi harus offline-first. GPS tracking, stopwatch, kalkulasi jarak, penyimpanan, dan statistik harus bekerja tanpa internet. Internet hanya diperlukan untuk fitur yang memang membutuhkannya, seperti pemuatan peta online.

# 2. SUPPORTED JOURNEY MODES

Pengguna wajib memilih moda transportasi sebelum memulai perjalanan.

Moda yang tersedia:
1. Walking.
2. Running.
3. Bicycle.
4. Motorcycle.
5. Car.
6. Bus.
7. Train.
8. Other / Custom.

## 2.1 Multi-mode Journey

Satu perjalanan dapat menggunakan beberapa moda transportasi.

Contoh:
- Berjalan kaki menuju halte.
- Naik bus.
- Berjalan kaki menuju tujuan.

Semua aktivitas tetap menjadi satu perjalanan dengan segmen moda transportasi masing-masing.

Pengguna dapat mengganti moda transportasi tanpa menghentikan tracking.

# 3. GPS TRACKING ENGINE

GPS merupakan komponen utama aplikasi.

## 3.1 GPS Functionality

- Mengambil koordinat lokasi secara berkala.
- Menghitung jarak berdasarkan perubahan koordinat.
- Menghitung kecepatan berdasarkan GPS.
- Merekam jalur perjalanan.
- Merekam timestamp setiap titik lokasi.
- Merekam tingkat akurasi GPS.
- Menyimpan data lokasi secara berkala.
- Berfungsi tanpa koneksi internet.

## 3.2 GPS Accuracy

Sediakan dua pengaturan:

- Balanced: keseimbangan akurasi dan konsumsi baterai.
- High Accuracy: mengutamakan akurasi dengan konsumsi baterai lebih tinggi.

Default: Balanced.

## 3.3 GPS Filtering

Implementasikan:
- GPS drift detection.
- Penyaringan koordinat tidak akurat.
- Deteksi perpindahan lokasi yang tidak masuk akal.
- Pencegahan lonjakan jarak akibat GPS error.
- Pencegahan penghitungan titik duplikat.
- Validasi timestamp.
- Deteksi GPS lemah.

Filter harus mempertimbangkan moda transportasi. Jangan menggunakan satu batas kecepatan universal yang salah menganggap perjalanan kereta atau kendaraan cepat sebagai GPS error.

## 3.4 GPS Status

Tampilkan status:
- Acquiring GPS.
- GPS Good.
- GPS Weak.
- GPS Unavailable.

# 4. JOURNEY STOPWATCH

Stopwatch merupakan fitur inti aplikasi.

## 4.1 Controls

- Start.
- Pause.
- Resume.
- Stop.
- Auto Pause.
- Auto Resume.

## 4.2 Time Calculation

Aplikasi harus membedakan:

1. Total Time: seluruh durasi sejak perjalanan dimulai.
2. Moving Time: durasi ketika bergerak.
3. Stopped Time: durasi berhenti ketika perjalanan tetap aktif.
4. Paused Time: durasi ketika pengguna melakukan manual pause.

Gunakan monotonic clock untuk penghitungan waktu aktif agar perubahan jam sistem tidak merusak stopwatch.

Stopwatch tidak boleh bergantung pada lifecycle halaman aplikasi.

# 5. BACKGROUND TRACKING

Background tracking merupakan persyaratan wajib.

Tracking harus tetap berjalan ketika:
- Pengguna membuka aplikasi lain.
- Layar HP dimatikan.
- HP dikunci.
- Pengguna membuka home screen.
- Pengguna membuka browser.
- Pengguna tidak membuka aplikasi selama perjalanan.

## 5.1 Technical Implementation

Gunakan Android Foreground Service dengan tipe location.

Service bertanggung jawab atas:
- GPS tracking.
- Penghitungan jarak.
- Penghitungan waktu.
- Penyimpanan lokasi.
- Notifikasi.
- TTS.

Tracking tidak boleh bergantung pada UI.

## 5.2 Recovery After Device Restart

- Simpan status perjalanan secara berkala.
- Simpan titik GPS yang sudah diterima.
- Deteksi sesi yang terputus.
- Periksa sesi ketika aplikasi dibuka kembali.
- Tampilkan informasi perjalanan terakhir.
- Sediakan Recover, Finish, dan Discard.

Implementasikan pemulihan otomatis setelah reboot jika diizinkan Android.

Jangan menjanjikan tracking terus berjalan ketika HP mati atau ketika Android melarang service dimulai kembali setelah reboot. Jika diperlukan, pengguna harus membuka aplikasi dan memulihkan sesi.

## 5.3 Device Compatibility

Uji kompatibilitas pada berbagai perangkat Android, termasuk Infinix/XOS yang dapat menerapkan pembatasan background service dan battery optimization.

# 6. LIVE MAP

Aplikasi wajib menyediakan peta perjalanan secara langsung.

Fitur:
- Menampilkan posisi saat ini.
- Menampilkan jalur perjalanan.
- Menampilkan titik awal.
- Menampilkan posisi terakhir.
- Menampilkan titik akhir.
- Menyesuaikan zoom dengan jalur perjalanan.
- Menampilkan rute pada halaman riwayat.

Internet digunakan untuk memuat peta online.

GPS tracking, penghitungan jarak, stopwatch, dan penyimpanan titik lokasi harus tetap berjalan tanpa internet.

Offline map download tidak termasuk rilis pertama.

# 7. LIVE DASHBOARD

Dashboard tracking menampilkan:

1. Total durasi.
2. Total jarak.
3. Kecepatan saat ini.
4. Kecepatan rata-rata.
5. Kecepatan maksimum.
6. Moving Time.
7. Stopped Time.
8. GPS Status.
9. Moda transportasi.
10. Peta perjalanan.

Kontrol:
- Pause.
- Resume.
- Stop.

Stop harus menampilkan konfirmasi sebelum mengakhiri perjalanan.

Jangan menampilkan nilai kecepatan palsu ketika GPS tidak memiliki data yang cukup.

# 8. NOTIFICATION SYSTEM

Aplikasi wajib membuat ongoing notification selama tracking aktif.

Notifikasi diperbarui sesuai interval pilihan pengguna: 1 menit (default), 5 menit, 10 menit, 30 menit, atau 1 jam. Gunakan satu notifikasi ongoing yang sama, bukan membuat notifikasi baru pada setiap pembaruan. Perubahan status tracking tetap memperbarui notifikasi secara langsung.

Informasi:
- Total durasi.
- Total jarak.
- Kecepatan saat ini.
- Kecepatan rata-rata.
- Status tracking.

Kontrol:
- Pause / Resume.
- Stop.
- Buka aplikasi.

Notifikasi harus menampilkan status paused dengan jelas.

# 9. TEXT-TO-SPEECH (TTS)

TTS merupakan fitur wajib yang dapat diaktifkan atau dinonaktifkan pengguna.

## 9.1 Mechanism

TTS membacakan informasi perjalanan setiap satu menit.

Contoh bahasa Indonesia:

"Perjalanan sudah berlangsung selama satu jam dua puluh menit. Total jarak empat puluh dua koma delapan kilometer. Kecepatan saat ini empat puluh delapan kilometer per jam."

Contoh bahasa Inggris:

"Journey duration is one hour and twenty minutes. Total distance is forty-two point eight kilometers. Current speed is forty-eight kilometers per hour."

## 9.2 Spoken Information

- Total durasi.
- Total jarak.
- Kecepatan saat ini.
- Kecepatan rata-rata.
- Informasi pause atau berhenti jika diperlukan.

## 9.3 TTS Settings

- Enable / Disable TTS.
- Bahasa Indonesia.
- Bahasa Inggris.
- Test Voice.
- Pilihan informasi yang dibacakan.
- Pengaturan pengumuman saat pause.

## 9.4 TTS Behavior

- Gunakan Android TextToSpeech.
- Hindari suara bertumpuk.
- Jangan sengaja mengganggu panggilan telepon.
- Ikuti ketersediaan engine dan voice.
- TTS dapat dimatikan tanpa mematikan notifikasi visual.
- Jangan membacakan update saat manual pause kecuali pengguna mengaktifkan pengumuman pause.

TTS tidak dijamin terdengar ketika perangkat mute, DND aktif, atau voice tidak tersedia.

# 10. AUTO PAUSE AND AUTO RESUME

Fitur dapat diaktifkan atau dinonaktifkan pengguna.

Auto Pause:
- Mendeteksi kondisi tidak bergerak selama periode tertentu.
- Mengubah status menjadi paused secara otomatis.

Auto Resume:
- Mendeteksi pergerakan yang konsisten.
- Melanjutkan tracking secara otomatis.

Ketentuan:
- Gunakan validasi beberapa sampel GPS.
- Hindari reaksi terhadap satu titik GPS.
- Hindari pause/resume berulang akibat GPS drift.
- Pisahkan manual pause dan auto pause.
- Simpan waktu berhenti secara terpisah.

# 11. JOURNEY STATISTICS

Setiap perjalanan memiliki statistik:

- Total Distance.
- Total Duration.
- Moving Time.
- Stopped Time.
- Paused Time.
- Average Speed.
- Maximum Speed.
- Speed Graph.
- Elevation Graph.
- Calories Estimate.
- Start Location.
- End Location.
- Start Timestamp.
- End Timestamp.

## 11.1 Speed Graph

Grafik kecepatan berdasarkan waktu perjalanan.

## 11.2 Elevation Graph

Grafik perubahan elevasi berdasarkan data lokasi yang tersedia.

## 11.3 Calories

Estimasi kalori berdasarkan aktivitas dan durasi. Tampilkan sebagai perkiraan, bukan pengukuran medis.

## 11.4 Average Speed

Tampilkan dua perhitungan:
- Average Speed (Moving Time).
- Average Speed (Total Duration).

Maximum Speed harus melewati filter GPS agar lonjakan GPS tidak menghasilkan nilai palsu.

Jika statistik tidak dapat dihitung dengan baik, tampilkan Unavailable.

# 12. JOURNEY HISTORY

Semua perjalanan selesai disimpan otomatis secara lokal.

Fitur:
- Daftar perjalanan.
- Urutan terbaru ke terlama.
- Detail perjalanan.
- Peta rute.
- Statistik lengkap.
- Mengubah nama perjalanan.
- Menambahkan catatan.
- Mengedit catatan.
- Menghapus perjalanan.
- Membandingkan perjalanan.
- Membagikan ringkasan perjalanan.

## 12.1 Journey Comparison

Pengguna dapat membandingkan:
- Total jarak.
- Total durasi.
- Moving Time.
- Average Speed.
- Maximum Speed.
- Moda transportasi.
- Tanggal perjalanan.

# 13. EXPORT AND SHARING

Semua ekspor dilakukan secara lokal.

Format yang wajib didukung:

1. GPX Export:
   - Koordinat GPS.
   - Timestamp.
   - Data rute.

2. CSV Export:
   - Data statistik.
   - Sampel lokasi.
   - Struktur kolom terdokumentasi.

3. PDF Export:
   - Ringkasan perjalanan.
   - Statistik.
   - Peta jika tersedia.
   - Catatan perjalanan.

4. Share Image:
   - Gambar ringkasan perjalanan.
   - Statistik utama.
   - Jarak dan durasi.
   - Tampilan rute jika tersedia.

Gunakan Android Storage Access Framework dan Share Sheet. Jangan meminta broad storage permission jika tidak diperlukan.

Tidak boleh ada pengunggahan otomatis ke server.

# 14. HOME SCREEN WIDGET

Aplikasi menyediakan widget Android.

## 14.1 Small Widget

- Status tracking.
- Stopwatch.
- Total jarak.

## 14.2 Large Widget

- Stopwatch.
- Total jarak.
- Kecepatan saat ini.
- Kecepatan rata-rata.
- Akses cepat ke aplikasi.

Widget harus menampilkan data aktual berdasarkan sesi tracking.

Interaksi widget harus mengikuti pembatasan Android untuk memulai foreground service.

# 15. APPLICATION DESIGN

Arah desain merupakan perpaduan:

- Dark Minimalist.
- Light Minimalist.
- Sporty Black-Red.
- Liquid Glass.

## 15.1 Theme

- Light Mode.
- Dark Mode.
- System Default.

## 15.2 Visual Identity

- Hitam dan abu-abu sebagai warna dasar.
- Merah sebagai aksen utama.
- Putih untuk keterbacaan.
- Glass effect pada komponen tertentu.
- Tidak menggunakan neon berlebihan.

## 15.3 Navigation

Navigasi utama:
1. Home.
2. History.
3. Statistics.
4. Settings.

## 15.4 Language

Dua bahasa:
- Bahasa Indonesia.
- English.

Bahasa dapat diubah melalui Settings.

# 16. TECHNICAL ARCHITECTURE

Teknologi yang direkomendasikan:

- Programming: Kotlin.
- UI: Jetpack Compose.
- Architecture: MVVM / Modular Architecture.
- GPS: Fused Location Provider.
- Background: Android Foreground Service.
- Database: Room.
- Preferences: DataStore.
- TTS: Android TextToSpeech.
- Widget: Jetpack Glance.
- Async: Kotlin Coroutines.
- Map: Map SDK dengan provider abstraction.
- Export: GPX, CSV, PDF, PNG.

## 16.1 Modules

Pisahkan implementasi menjadi:

- tracking: GPS engine dan lifecycle tracking.
- location: pengambilan dan validasi koordinat.
- distance: kalkulasi jarak.
- timer: kalkulasi waktu.
- notification: notifikasi aktif.
- speech: TTS.
- map: tampilan peta.
- history: riwayat perjalanan.
- statistics: statistik.
- export: ekspor data.
- widget: home screen widget.
- database: Room database.
- settings: konfigurasi.
- ui: antarmuka.

Tracking engine harus independen dari UI.

# 17. DATABASE DESIGN

Seluruh data disimpan secara lokal menggunakan Room.

## 17.1 Journey

Field:
- ID.
- Nama perjalanan.
- Moda transportasi.
- Waktu mulai.
- Waktu selesai.
- Status.
- Total jarak.
- Total durasi.
- Moving Time.
- Stopped Time.
- Paused Time.
- Average Speed.
- Maximum Speed.
- Elevation.
- Calories Estimate.
- Koordinat awal.
- Koordinat akhir.
- Catatan.

## 17.2 Location Samples

Field:
- ID.
- Journey ID.
- Latitude.
- Longitude.
- Timestamp.
- Horizontal Accuracy.
- Altitude.
- Vertical Accuracy.
- Speed.
- Bearing.
- Status validasi GPS.
- Alasan penolakan titik jika ada.

## 17.3 Journey Segments

Field:
- ID.
- Journey ID.
- Jenis segmen.
- Moda transportasi.
- Waktu mulai.
- Waktu selesai.

## 17.4 Preferences

Simpan:
- Bahasa.
- Tema.
- Satuan.
- GPS Profile.
- TTS Settings.
- Notification Settings.
- Auto Pause.
- Auto Resume.
- Widget Preferences.

Gunakan database migration agar pembaruan aplikasi tidak menghilangkan data lama.

# 18. PRIVACY AND SECURITY

- Tidak memerlukan akun.
- Tidak memerlukan login.
- Tidak mengunggah lokasi ke server.
- Tidak menggunakan cloud storage.
- Tidak menggunakan iklan.
- Tidak mengumpulkan riwayat lokasi untuk kepentingan pihak ketiga.
- Pengguna dapat menghapus seluruh data.
- Pengguna dapat mengekspor datanya sendiri.
- Lokasi hanya direkam setelah pengguna memulai perjalanan secara eksplisit.

# 19. ANDROID PERMISSIONS

Permission yang diperlukan sesuai versi Android dan implementasi:

- ACCESS_FINE_LOCATION.
- ACCESS_COARSE_LOCATION.
- ACCESS_BACKGROUND_LOCATION jika diperlukan.
- FOREGROUND_SERVICE.
- FOREGROUND_SERVICE_LOCATION.
- POST_NOTIFICATIONS.
- RECEIVE_BOOT_COMPLETED jika recovery setelah reboot diimplementasikan melalui mekanisme yang diizinkan.

Permission harus diminta secara bertahap dengan penjelasan yang jelas.

Jangan meminta semua permission sekaligus tanpa konteks.

# 20. ERROR HANDLING

Aplikasi harus menangani:

- GPS tidak aktif.
- GPS tidak tersedia.
- GPS lemah.
- Internet tidak tersedia.
- Peta gagal dimuat.
- Permission dicabut.
- Notification permission ditolak.
- TTS tidak tersedia.
- Bahasa TTS tidak tersedia.
- Battery Saver aktif.
- Aplikasi crash.
- Service dihentikan Android.
- HP restart.
- Penyimpanan hampir penuh.
- Data perjalanan rusak.
- Koordinat GPS tidak masuk akal.

Setiap error harus memberikan pesan yang jelas dan solusi yang relevan.

# 21. BATTERY OPTIMIZATION

Target: tracking stabil dengan konsumsi baterai yang wajar.

Implementasi:
- Balanced GPS sebagai default.
- High Accuracy sebagai pilihan.
- Sampling adaptif.
- Mengurangi pemrosesan yang tidak diperlukan.
- Penyimpanan data secara efisien.
- Menghindari pembaruan UI berlebihan.
- Tidak menggunakan WorkManager sebagai pengganti GPS Foreground Service.

Konsumsi baterai harus diuji pada perangkat fisik.

# 22. TESTING AND QA

## 22.1 Functional Testing

Uji:
- Start.
- Pause.
- Resume.
- Stop.
- Auto Pause.
- Auto Resume.
- TTS.
- Notification.
- Widget.
- History.
- Export.
- Theme.
- Language.

## 22.2 GPS Testing

Uji:
- Jalan kaki.
- Lari.
- Sepeda.
- Motor.
- Mobil.
- Bus.
- Kereta.

Kondisi:
- Area terbuka.
- Area perkotaan.
- Area gedung tinggi.
- GPS lemah.
- Berhenti lama.
- Pergerakan cepat.
- Perubahan moda.
- Perjalanan panjang.

## 22.3 Background Testing

Uji:
- Layar mati.
- Aplikasi berpindah ke background.
- HP terkunci.
- Battery Saver.
- App Process Termination.
- Reboot.
- Force Stop.
- Permission dicabut.

## 22.4 Export Testing

- GPX dapat dibaca aplikasi kompatibel.
- CSV dapat dibuka spreadsheet.
- PDF memiliki layout benar.
- Share Image terbaca dan tidak terpotong.

# 23. INITIAL RELEASE SCOPE

Seluruh fitur berikut masuk rilis pertama:

- GPS tracking semua moda.
- Multi-mode journey.
- Background tracking.
- Stopwatch.
- Manual Pause / Resume / Stop.
- Auto Pause / Auto Resume.
- Live Map.
- Live Dashboard.
- Notification dengan pilihan interval 1, 5, 10, 30, dan 60 menit.
- TTS setiap menit.
- Journey Statistics.
- Speed Graph.
- Elevation Graph.
- Calories Estimate.
- Journey History.
- Journey Comparison.
- GPX Export.
- CSV Export.
- PDF Export.
- Share Image.
- Android Widget.
- Indonesian & English.
- Light / Dark / System Theme.
- Local Database.
- Recovery setelah restart.
- Offline-first functionality.

# 24. EXPLICITLY EXCLUDED FEATURES

Tidak termasuk rilis pertama:

- Login dan registrasi.
- Cloud synchronization.
- Social media.
- Leaderboard.
- Sistem langganan.
- Iklan.
- Turn-by-turn navigation.
- Cloud route processing.
- Server-side location storage.
- Offline map download packs.

Fitur tambahan tidak boleh dimasukkan tanpa persetujuan.

# 25. ACCEPTANCE CRITERIA

Aplikasi dinyatakan memenuhi persyaratan apabila:

1. Semua moda perjalanan dapat dipilih.
2. Multi-mode journey berfungsi.
3. GPS dapat menghitung jarak secara wajar.
4. GPS filtering mencegah lonjakan jarak yang tidak masuk akal.
5. Stopwatch tetap berjalan di background.
6. Tracking tetap berlangsung saat layar mati selama Android mengizinkan service berjalan.
7. Notifikasi diperbarui sesuai interval pilihan (1, 5, 10, 30, atau 60 menit) menggunakan satu notifikasi ongoing.
8. Notification actions berfungsi.
9. TTS berfungsi dalam bahasa Indonesia dan Inggris jika voice tersedia.
10. TTS dapat dimatikan tanpa mematikan notifikasi visual.
11. Auto Pause dan Auto Resume berfungsi.
12. Total Time, Moving Time, Stopped Time, dan Paused Time dibedakan.
13. Riwayat bertahan setelah aplikasi ditutup dan HP restart.
14. Sesi terputus dapat dipulihkan.
15. Data perjalanan tetap dapat dilihat offline.
16. GPX, CSV, PDF, dan Share Image berfungsi.
17. Rename, Notes, Delete, Compare, dan Share berfungsi.
18. Bahasa Indonesia dan Inggris tersedia.
19. Light, Dark, dan System Theme berfungsi.
20. Widget menampilkan informasi aktual.
21. Tidak ada data lokasi yang diunggah ke server.
22. Pembatasan Android dijelaskan secara transparan.

# 26. DEVELOPER INSTRUCTIONS

Developer: Morepp.

Ketentuan:
1. Gunakan Kotlin native Android.
2. Gunakan Jetpack Compose.
3. Prioritaskan stabilitas GPS dan background service.
4. Jangan mengorbankan tracking demi animasi atau desain.
5. Pisahkan tracking engine dari UI.
6. Gunakan database lokal.
7. Jangan membuat fitur login atau cloud.
8. Jangan memasukkan iklan.
9. Jangan mengubah spesifikasi produk tanpa persetujuan.
10. Semua tombol harus memiliki fungsi nyata.
11. Semua statistik harus berasal dari data yang valid.
12. Jangan menggunakan data dummy sebagai data perjalanan pengguna.
13. Lakukan pengujian pada perangkat Android asli.
14. Optimalkan aplikasi untuk penggunaan melalui smartphone Android.
15. Pastikan seluruh fitur rilis pertama selesai sebelum menyatakan proyek selesai.

# 27. DEFINITION OF DONE

Smart GPS Tracker dinyatakan selesai apabila:
- Seluruh fitur initial release telah diimplementasikan.
- GPS telah diuji pada perangkat fisik.
- Background tracking telah diuji.
- Stopwatch telah diuji.
- Notification dan TTS telah diuji.
- Auto Pause dan Auto Resume telah diuji.
- Semua statistik telah diverifikasi.
- Database lokal berfungsi.
- Recovery sesi berfungsi.
- Widget berfungsi.
- Semua format ekspor berfungsi.
- Bahasa dan tema berfungsi.
- Tidak ada data lokasi yang dikirim ke server.
- Tidak ada fitur inti yang hanya berupa UI tanpa implementasi.
- APK release berhasil dibangun dan diuji.


# 28. APPROVED REQUIREMENT CHANGE — CONFIGURABLE NOTIFICATION CADENCE

Perubahan ini disetujui oleh pemilik produk setelah PRD awal dibuat dan menjadi bagian dari source of truth repository.

- Pilihan interval notifikasi ongoing: setiap 1 menit, 5 menit, 10 menit, 30 menit, atau 1 jam.
- Default: setiap 1 menit agar tetap kompatibel dengan perilaku PRD awal dan instalasi yang sudah ada.
- Preferensi disimpan secara lokal menggunakan DataStore.
- Aplikasi memperbarui satu notifikasi ongoing yang sama; jangan membuat notifikasi baru pada setiap interval.
- Perubahan status seperti pause, resume, stop, dan perubahan status GPS tetap memperbarui notifikasi secara langsung tanpa menunggu interval berikutnya.
- Interval ini hanya mengatur pembaruan notifikasi visual. TTS tetap membacakan informasi setiap satu menit sesuai Section 9.
- Pengaturan interval harus tetap berlaku saat aplikasi berada di background dan layar perangkat mati selama Android mengizinkan foreground service berjalan.

END OF PRD
