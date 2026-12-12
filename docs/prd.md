# PRD Geo-Vibe Place Recommender

Nov 26, 2026

Geo-Vibe adalah aplikasi Android yang merekomendasikan tempat nugas dan nongkrong di sekitar lokasi pengguna berdasarkan isi ulasan. Data ulasan versi ini tersedia di area pilot Tebet dan Rawamangun; area lain ditambahkan lewat data tanpa mengubah kode. AI berjalan di perangkat; internet hanya dipakai untuk cuaca dan membuka Google Maps.

Nama produk untuk pengguna adalah Betah. Geo-Vibe adalah nama kode proyek dan repositori.

Angka target, bobot, dan ambang adalah hipotesis awal yang belum diuji.

## 1. Problem Statement

Mahasiswa dan pekerja remote sulit mengetahui apakah sebuah tempat cocok dengan kebutuhannya sebelum berangkat. Rating mencampur rasa, pelayanan, dan fasilitas, sedangkan informasi colokan, wifi, atau keramaian tersebar di teks ulasan yang tidak bisa difilter.

Akibatnya, pengguna membaca ulasan satu per satu, memeriksa cuaca di aplikasi lain, dan tetap berisiko salah tempat. Frekuensi masalah ini belum diukur; validasi kebutuhan menjadi keterbatasan versi ini.

## 2. Goals dan Success Metrics

| Tujuan | Ukuran | Target awal | Dinilai saat |
|---|---|---|---|
| Hasil sesuai kebutuhan | Precision@3 rata-rata pada minimal 30 kueri, dinilai dua orang tanpa melihat skor | Di atas urutan acak dan urutan jarak | MVP, v1.0 |
| Aspek terbaca dengan benar | Macro-F1 lima aspek pada data uji tulisan tim | ≥ 0,70 | v1.0; MVP cukup melaporkan |
| Pencarian terasa cepat | p95 hasil lokal, 100 kueri setelah pemanasan di HP acuan | < 1 detik | MVP |
| Tetap berguna tanpa jaringan | Pencarian dan klasifikasi di mode pesawat | Lulus | MVP |
| Pengguna dapat menyelesaikan tugas | Peserta uji yang memilih tempat tanpa bantuan | ≥ 4 dari 5 | v1.0 |

Indikator jangka panjang, seperti retensi, tidak diukur karena aplikasi tidak memakai analitik.

## 3. Non-Goals

| Tidak dikerjakan | Alasan |
|---|---|
| Server, login, dan sinkronisasi | Data kecil dan pencarian cukup di perangkat |
| iOS dan desktop | Target rilis hanya Android |
| LLM atau API AI eksternal | Model sendiri dan biaya Rp0 menjadi batas proyek |
| Peta dan navigasi internal | Cukup membuka Google Maps |
| Ketersediaan kursi atau colokan saat ini | Ulasan tidak memuat kondisi langsung |
| Scraping Google Maps | Risiko hak pakai data dan rilis publik; lihat bagian 9.2 |

Data lalu lintas dan prediksi macet juga di luar lingkup. Rute dibuka di Google Maps.

## 4. Persona dan User Stories

Persona berikut fiktif dan belum divalidasi lewat wawancara.

| Persona | Konteks | Kebutuhan |
|---|---|---|
| Nadia, 21 | Mahasiswi di Rawamangun, nugas 3–4 jam | Colokan, sepi, murah |
| Raka, 27 | Pekerja remote dekat Tebet, sering meeting | Wifi stabil, colokan, tenang |
| Sasa, 23 | Nongkrong akhir pekan | Rame, parkir mudah, harga pas |

- Sebagai mahasiswi, saya ingin menulis kebutuhan dengan kalimat biasa agar tidak membaca banyak ulasan.
- Sebagai pekerja remote, saya ingin melihat bukti soal wifi dan colokan agar percaya pada rekomendasi.
- Sebagai pengunjung akhir pekan, saya ingin mencari tempat rame agar hasil tidak selalu mengutamakan tempat sepi.
- Sebagai pengguna tanpa jaringan, saya ingin tetap mencari agar bisa memilih di perjalanan.
- Sebagai pengguna yang kalimatnya tidak terbaca, saya ingin memilih aspek manual agar pencarian tetap selesai.
- Sebagai pengguna, saya ingin saran berangkat agar mempertimbangkan jarak dan cuaca.
- Sebagai pengunjung, saya ingin mencatat ulasan pribadi dan mengoreksi hasil AI agar catatan saya akurat.

## 5. Requirements

### 5.1 P0: wajib untuk MVP

| ID | Kebutuhan | Kriteria terima |
|---|---|---|
| P0-1 | Input pencarian | Lokasi pencarian wajib: GPS, area dari daftar, atau Simulasi. Radius dapat diatur. Teks 1–200 karakter atau minimal satu tombol aspek |
| P0-2 | Klasifikasi kueri | Saat pengguna menulis “sepi, banyak colokan”, keramaian dan colokan ditandai sebagai aspek yang dicari. Uji MVP memakai minimal 20 kueri di luar data latih, termasuk negasi dan dua aspek; laporkan hasilnya. Aspek di bawah ambang keyakinan tidak ditandai; ambang ditetapkan dari data validasi |
| P0-3 | Pilihan aspek manual | Colokan, Wifi, Sepi, Rame, Parkir, Harga. Sepi dan Rame tidak aktif bersamaan |
| P0-4 | Filter | Tidak ada hasil di luar radius dan rentang harga pilihan. Tempat lolos bila rentang harganya beririsan. Satuan rupiah per orang; tanggal data harga ditampilkan. Tombol Harga menilai sentimen, bukan rentang |
| P0-5 | Peringkat | Maksimal tiga tempat, skor tertinggi di atas. Skor sama diurutkan menurut jarak |
| P0-6 | Alasan | Menampilkan jumlah positif dari total dan satu kutipan asli bila ada. Tidak membuat kutipan. Di MVP atau tanpa teks, pilih ulasan terbaru yang labelnya cocok dengan aspek yang dicari; bila tidak ada, jangan tampilkan kutipan |
| P0-7 | Detail tempat | Lima aspek, jumlah ulasan pendukung, kutipan, dan tombol rute terlihat |
| P0-8 | Simulasi demo | Lokasi, jam, cuaca, dan mode offline dapat diganti dari aplikasi. Saat aktif, semua layar menampilkan penanda “Simulasi”; ada tombol reset. Di v1.0, simulasi nonaktif secara bawaan |
| P0-9 | Risiko perjalanan (aturan) | Risiko dihitung dengan aturan di bagian 10 dan dipakai pada skor. Saran moda baru tampil di v1.0 (P1-4) |

### 5.2 P1: target v1.0

| ID | Kebutuhan | Kriteria terima |
|---|---|---|
| P1-1 | Pencarian kemiripan | Kutipan berasal dari cosine tertinggi di antara ulasan yang labelnya cocok dengan aspek yang dicari; untuk rame, label keramaian negatif. Tanpa teks, pakai aturan P0-6 |
| P1-2 | GPS | Izin diminta saat dibutuhkan. Penolakan tidak menghentikan pencarian |
| P1-3 | Cuaca | Batas tunggu 2 detik. Cache dipakai bila umurnya ≤ 60 menit |
| P1-4 | Saran berangkat | Menampilkan risiko dan satu saran moda. Tanpa cuaca, risiko 0,5 |
| P1-5 | Tulis ulasan | Hasil AI bisa dikoreksi sebelum disimpan. Teks dipecah per kalimat sebelum diprediksi. Koreksi disimpan terpisah dari prediksi. Ulasan sendiri bisa diedit dan dihapus, serta tidak mengubah skor bundel. Ulasan hanya tersimpan di perangkat |
| P1-6 | Model 2 (MLP) | Memenuhi MAE dan uji hujan di bagian 10. Bila gagal dimuat, aturan P0-9 dipakai |

### 5.3 P2: kemungkinan rilis Play Store

| ID | Kebutuhan | Dampak pada desain sekarang |
|---|---|---|
| P2-1 | Rilis Play Store | Siapkan kebijakan privasi, formulir Data Safety, AAB, dan lisensi data |
| P2-2 | Pembaruan data tanpa rilis aplikasi | Pertahankan versi pada data dan model |

Play Store tidak termasuk v1.0. Pendaftaran akun berbayar dan syaratnya diperiksa lagi sebelum pengajuan.

### 5.4 Aturan aspek

Keramaian positif berarti sepi. Pada kueri, negatif berarti pengguna mencari rame. Pada aspek lain, label negatif tidak dianggap permintaan. Bila teks dan tombol bertentangan, tombol menang.

## 6. Edge Cases

| Kondisi | Perilaku yang diharapkan |
|---|---|
| Tidak ada aspek terbaca | Meminta memilih tombol; teks tidak hilang |
| Kueri lebih dari 32 token | Memberi tahu bahwa kueri terlalu panjang dan meminta diringkas; tidak memotong diam-diam |
| Tidak ada hasil | Menawarkan menghapus filter harga, lalu menandai “kurang cocok” |
| Skor aspek di bawah ambang (usulan 0,5) | Tetap ditampilkan dengan label “kurang cocok”; ambang diuji sebelum MVP |
| Ulasan satu aspek kurang dari 3 | Kesimpulan tetap ditampilkan mulai dari 1 ulasan, dengan label “belum banyak” (keputusan tech lead, Des 2026) |
| GPS ditolak | Meminta memilih area dari daftar atau Simulasi; pencarian tidak berhenti |
| Cuaca gagal dan cache kosong | Risiko 0,5 dan label “cuaca tidak tersedia” |
| Model gagal dimuat | Tombol aspek tetap berfungsi; kesalahan terlihat |
| Tempat tutup permanen atau di luar jam buka | Tutup permanen tidak ditampilkan; di luar jam buka diberi label “sedang tutup”. Jam tidak diketahui ditulis apa adanya |
| Google Maps tidak terpasang | Membuka tautan Maps di browser; bila gagal, tampilkan pesan |
| Lokasi di luar area yang punya data ulasan | Menampilkan tempat dari OpenStreetMap dengan label “belum ada ulasan”, tanpa skor aspek; menawarkan pindah ke area pilot |
| GPS timeout | Memakai lokasi terakhir yang tersimpan; bila tidak ada, meminta memilih area dari daftar |
| Cuaca gagal dan cache lebih dari 60 menit | Diperlakukan sama seperti cache kosong |
| Data bundel rusak | Menampilkan kesalahan dan pilihan muat ulang; aplikasi tidak tertutup |

## 7. Release Scope

| Bagian | MVP | v1.0 |
|---|---|---|
| Korpus tempat | 10 tempat yang dikenal tim, sekitar 210 kalimat | 15 tempat, sekitar 450 kalimat + 100 kalimat kueri |
| Model 1 | 1D-CNN awal di perangkat | Dilatih ulang dan dibandingkan dengan baseline |
| Pencarian | Filter dan skor aspek | Ditambah TF-IDF |
| Perjalanan | Aturan if-else | MLP dari data simulasi |
| Lokasi dan cuaca | Simulasi | GPS dan Open-Meteo |
| Rilis | APK debug, GitHub pre-release | APK release bertanda tangan, GitHub Releases |

## 8. UX Requirements

| Layar | Isi utama | Tujuan berikutnya |
|---|---|---|
| Cari | Lokasi (GPS, daftar area, atau Simulasi), radius, teks, tombol aspek, rentang harga | Hasil, Simulasi |
| Hasil | Tiga kartu: skor, jarak, aspek, alasan | Detail |
| Detail | Aspek, kutipan, saran (v1.0), tombol Maps | Maps, Tulis Ulasan |
| Tulis Ulasan | Teks, hasil AI, koreksi, simpan | Detail |
| Simulasi | Lokasi, jam, cuaca, mode offline | Cari |

Semua layar memiliki keadaan memuat, kosong, dan gagal. Tempat fiktif selalu berlabel “Contoh” di kartu, detail, dan peta. Aspek tidak dibedakan hanya dengan warna.

## 9. Model 1: Aspect Sentiment Classifier

Model membaca satu kalimat dan memberi satu dari tiga label untuk tiap aspek: positif, negatif, atau tidak disebut. Tidak ada base model pre-trained; 1D-CNN dilatih dari awal dengan data tim.

### 9.1 Aturan label

| Aspek | Positif | Negatif |
|---|---|---|
| colokan | “colokan ada di tiap meja” | “colokan rebutan” |
| wifi | “wifi kenceng” | “wifi putus terus” |
| harga | “harga mahasiswa” | “kemahalan” |
| keramaian | “sepi, enak fokus” | “rame banget” |
| parkir | “parkir motor luas” | “parkir mahal” |

- Beri label hanya dari isi kalimat. Jangan menebak dari rating.
- “Parkir mahal” masuk parkir. Harga hanya untuk makanan dan minuman.
- Kalimat netral atau tidak membahas aspek diberi “tidak disebut”.
- Bila satu aspek punya nada campur, pecah kalimatnya. Bila tidak bisa, beri tanda untuk dibahas.
- Dua orang melabeli 50 kalimat yang sama. Bila kecocokan satu aspek di bawah 80%, perbaiki aturan sebelum lanjut.

Format CSV: id, place_id, text, source, colokan, wifi, harga, keramaian, parkir, annotator, license, synthetic. Nilai label: pos, neg, none. Nilai synthetic: true atau false. Nama pengulas tidak disimpan.

### 9.2 Data

Keputusan: tidak memakai form, survei, atau scraping Google Maps. Lokasi asli berasal dari OpenStreetMap. Ulasan sintetis hanya untuk tempat fiktif yang ditandai “Contoh”. Evaluasi akhir memakai tulisan manusia.

| Sumber | Latih | Uji akhir | Tampil di aplikasi | Syarat |
|---|---|---|---|---|
| OpenStreetMap | Tidak | Tidak | Nama, koordinat, jam buka, dan wifi bila ada | Atribusi © OpenStreetMap contributors; data turunan mengikuti ODbL |
| Dataset publik berlisensi | Ya | Hanya teks manusia yang tidak dipakai latih | Hanya bila izin redistribusi jelas | Lisensi, asal teks, dan hak ubah diperiksa; label dibuat ulang |
| Ulasan sintetis LLM | Ya | Tidak | Hanya untuk tempat fiktif | Kolom synthetic=true; prompt dan model dicatat |
| Tulisan tim | Ya | Ya | Tempat asli yang pernah didatangi | Tidak menyalin ulasan orang lain |
| Tulisan teman via chat | Ya | Ya | Ditampilkan anonim | Persetujuan “boleh” disimpan; nama dan nomor dihapus |

- Kandidat: [3.034 ulasan kedai kopi di Zenodo](https://zenodo.org/records/17520431), CC BY 4.0. Aspeknya ambience, packaging, price, service, dan taste, sehingga tidak langsung cocok.
- Asal ulasan dataset itu Google Maps. Keberadaan teks dan hak redistribusi harus diperiksa; jangan menampilkan atau menyertakannya di repo maupun APK.
- Banyak ulasan tidak otomatis menambah kualitas. Pelabelan tetap menjadi batas, dan kalimat tanpa aspek sasaran memberi sedikit informasi.
- Saring kandidat dengan kata seperti colokan, stopkontak, wifi, sepi, rame, parkir, dan mahal. Sertakan sampel acak tanpa kata itu agar label “tidak disebut” tetap wajar.
- Data v1.0: sekitar 450 kalimat tulisan tim + 100 kalimat kueri, ditambah maksimal 500 kalimat publik untuk latih bila syaratnya lolos.
- Target v1.0 minimal 40 positif dan 40 negatif per aspek, termasuk data latih tambahan. MVP cukup melaporkan jumlahnya.
- Cakupan tempat: minimal 5 bukti untuk minimal 3 aspek per tempat. Bila tidak tercapai, kurangi jumlah tempat, bukan bukti. Untuk 15 tempat asli, artinya minimal 225 bukti aspek dari tulisan manusia.
- Hapus duplikat sebelum membagi tulisan tim: 70% latih, 10% validasi, 20% uji. Ulasan satu tempat berada di bagian yang sama. Kueri dibagi acak dengan rasio sama.
- Data uji hanya berasal dari tulisan tim dan kueri, serta hanya dipakai pada penilaian akhir. Simpan seed dan daftar pembagian.
- Tulisan tim mewakili opini beberapa orang, bukan pengunjung umum. F1 dan skor tempat hanya berlaku pada data ini; jumlah penulis ditampilkan.
- Data tempat dan kutipan yang tidak boleh dipublikasikan tidak masuk repo public atau APK.
- Ulasan sintetis tidak boleh ditempel ke tempat asli. Tempat fiktif boleh memakai koordinat di area pilot, tetapi nama dan detailnya fiktif.
- Korpus contoh v1.0: hingga 100 tempat fiktif dengan 10–20 ulasan per tempat. Campur positif, negatif, netral, typo, dan bahasa gaul.
- Generator memakai LLM gratis saat menyiapkan data, bukan di aplikasi. Bila memakai Gemini API: pengguna minimal 18 tahun, jangan mengirim data pribadi karena input tier gratis dapat dipakai Google, dan model yang dilatih tidak boleh bersaing dengan layanan Gemini.
- Periksa manual minimal 10% label sintetis. Kalimat yang salah label diperbaiki atau dibuang.
- Laporkan F1 untuk teks manusia secara terpisah. Bila data sintetis lebih banyak, beri bobot lebih kecil saat latih.

### 9.3 Tokenizer

Python dan Kotlin wajib memakai urutan yang sama:

1. Normalisasi Unicode NFKC, lalu huruf kecil tanpa bergantung bahasa perangkat.
2. Ganti karakter selain a-z dan 0-9 dengan spasi, lalu rapikan spasi.
3. Pecah berdasarkan spasi. Jangan hapus stopword dan jangan stemming, karena “tidak” mengubah makna.
4. Cari nomor kata di vocab.txt. Baris 0 adalah [PAD], baris 1 adalah [UNK].
5. Potong menjadi 32 token, atau isi sisi kanan dengan 0.

Kosakata dibuat hanya dari data latih.

### 9.4 Arsitektur dan kontrak model

| Bagian | Nilai awal |
|---|---|
| Masukan | int32 [1, 32] |
| Embedding | Ukuran kosakata × 32 |
| Conv1D | 64 filter, kernel 3, ReLU |
| GlobalMaxPooling1D | Mengambil sinyal terkuat tiap filter |
| Dropout | 0,3, hanya saat pelatihan |
| Dense + Reshape + Softmax | 15 nilai menjadi 5 × 3, softmax per aspek |
| Keluaran | float32 [1, 5, 3] |

Urutan aspek tetap: colokan, wifi, harga, keramaian, parkir. Urutan label tetap: none, neg, pos. Keduanya juga ditulis di model_meta.json.

### 9.5 Cara menilai

Laporkan precision, recall, dan F1 untuk tiap label dan aspek. Ukuran utama adalah rata-rata macro-F1 tiga label dari lima aspek. Laporkan juga F1 positif dan negatif secara terpisah, karena label “tidak disebut” bisa mendominasi.

Bandingkan dengan dua baseline pada data uji yang sama: tebakan label terbanyak dan TF-IDF + Logistic Regression. Bila baseline lebih baik, catat hasilnya dan putuskan bersama.

Uji khusus wajib: negasi (“nggak banyak colokan”), bahasa gaul (“rame bgt”), dua aspek dalam satu kalimat, dan kata yang tidak dikenal.

Dengan 40 contoh per label, porsi uji 20% berisi sekitar 8 contoh; satu kesalahan menggeser recall sekitar 12 poin. Karena itu, lakukan juga cross-validation per tempat di luar data uji akhir, laporkan rentang nilainya, dan pisahkan F1 kueri dari F1 ulasan.

### 9.6 Ekspor dan serah terima

Paket serah terima berisi aspect_classifier.tflite, vocab.txt, model_meta.json, notebook, laporan evaluasi, dan parity_samples.json berisi 20 teks, token, serta keluaran model.

- Mulai dari TFLite float32. Kuantisasi INT8 hanya bila ukuran atau kecepatan menjadi masalah.
- Selisih keluaran Keras dan TFLite maksimal 0,0001 pada contoh uji.
- Token di Kotlin sama persis. Label sama dan selisih probabilitas terhadap TFLite Python maksimal 0,001.

## 10. Model 2: Route & Weather Risk Predictor

Model 2 adalah MLP yang menghasilkan risiko perjalanan 0 sampai 1. MVP memakai if-else; MLP masuk versi akhir.

| Bagian | Nilai awal |
|---|---|
| Masukan | Jarak (km), jam, libur (0/1), hujan (mm/jam), suhu (°C) |
| Praproses | Standarisasi dengan rata-rata dan simpangan baku data latih |
| Lapisan | Dense 16 ReLU → Dense 8 ReLU → Dense 1 sigmoid |
| Kontrak | float32 [1, 5] menjadi float32 [1, 1] |
| Berkas | route_risk.tflite dan risk_meta.json |

Data awal berupa sekitar 1.000 baris simulasi dari aturan tertulis tim. Hasilnya hanya menunjukkan bahwa MLP mengikuti aturan itu, bukan akurasi risiko nyata.

- MAE terhadap label simulasi pada data uji maksimal 0,10.
- Pada 20 pasang uji, menaikkan hujan dengan masukan lain tetap tidak menurunkan risiko.
- Jarak memakai garis lurus Haversine. Label UI menyebut “perkiraan jarak”.

| Risiko | Saran |
|---|---|
| < 0,35 dan jarak ≤ 1 km | Jalan kaki |
| < 0,35 dan jarak > 1 km | Motor |
| 0,35–0,65 | Transport umum |
| > 0,65 | Tunda atau pilih tempat lebih dekat |

Aturan MVP memberi risiko 0,2 saat cerah dan jarak ≤ 3 km, 0,4 saat cerah dan > 3 km, 0,5 saat hujan dan ≤ 3 km, serta 0,8 saat hujan dan > 3 km.

Ulasan tidak menjadi masukan Model 2. Kecocokan tempat saat hujan, seperti area indoor atau parkir teduh, membutuhkan aspek baru dan berada di luar v1.0.

Definisi masukan: jam memakai waktu perangkat atau Simulasi saat pencarian; libur memakai daftar libur nasional yang dibundel dan diperbarui tiap rilis; hujan berarti curah hujan > 0 mm/jam. Bila cuaca tidak tersedia, risiko 0,5 hanya dipakai pada skor; saran moda memakai jarak saja: ≤ 1 km jalan kaki, selebihnya motor.

## 11. Pencarian dan peringkat

Pencarian menggabungkan filter skor aspek dengan TF-IDF. Alasan disusun dari template dan kutipan asli, tanpa LLM. Dalam presentasi, sebut “hybrid retrieval” atau “RAG sederhana dengan jawaban template”.

1. Saring tempat dalam radius dari lokasi pencarian dan menurut rentang harga.
2. Tentukan aspek yang dicari dari tombol atau Model 1.
3. Hitung skor aspek, lalu ambil rata-rata aspek yang dicari.
4. Hitung TF-IDF pada ulasan yang label aspeknya cocok di tempat yang lolos; bila tidak ada, kemiripan 0. Nilai kemiripan tempat adalah cosine tertinggi dari ulasan tersebut.
5. Hitung risiko perjalanan dan skor akhir.
6. Kembalikan maksimal tiga tempat beserta kutipan.

| Nilai | Rumus |
|---|---|
| Skor aspek untuk peringkat | (positif + 1) / (positif + negatif + 2) |
| Aspek rame | 1 − skor keramaian |
| Skor akhir MVP | 0,7 × aspek + 0,3 × (1 − risiko) |
| Skor akhir | 0,5 × aspek + 0,2 × kemiripan + 0,3 × (1 − risiko) |

Tambahan 1 dan 2 mencegah tempat dengan satu ulasan mendapat skor sempurna. UI tetap menampilkan jumlah asli, misalnya “8 dari 10 ulasan positif”. Tanpa bukti, skor aspek menjadi 0,5.

Contoh versi akhir: aspek 0,7, kemiripan 0,5, risiko 0,2. Skor = 0,35 + 0,10 + 0,24 = 0,69.

IDF memakai ln((1 + N) / (1 + df)) + 1, dihitung dari seluruh ulasan bundel. Tokenizer sama dengan Model 1. Bila teks kosong karena pengguna hanya memakai tombol, kemiripan bernilai 0 untuk semua tempat.

## 12. Arsitektur

Aplikasi Kotlin, tanpa server.

![Arsitektur aplikasi; garis putus-putus memakai internet](prd-architecture.png)

Arsitektur aplikasi; garis putus-putus memakai internet

Ulasan berlabel memakai label manual. Ulasan bundel tanpa label dan korpus contoh diproses Model 1 saat build data, lalu hasilnya disimpan. Di HP, model memproses kueri dan ulasan baru.

| Kebutuhan | Pilihan |
|---|---|
| UI | Jetpack Compose, ViewModel, StateFlow |
| Inferensi | LiteRT, CPU |
| Penyimpanan | Room |
| Jaringan | Retrofit |
| Lokasi | LocationManager |
| Konkurensi | Coroutines; inferensi di Dispatchers.Default |
| Pelatihan | Python, TensorFlow/Keras, scikit-learn, Google Colab |

Versi dependensi dikunci di Gradle version catalog setelah uji satu model di APK release pada HP asli.

### 12.1 Data lokal

| Tabel | Kolom |
|---|---|
| places | id, name, area, lat, lon, price_min, price_max, price_checked_at, opening_hours, status, data_version |
| reviews | id, place_id, text, source, created_at, is_user, consent_ref, license |
| review_aspects | review_id, sentence_id, aspect, label, corrected_label, confidence, model_version |
| place_aspects | place_id, aspect, positive, negative |
| weather_cache | location_key, rain_mm, temp_c, fetched_at |

Area pilot disimpan sebagai data bundel areas (id, name, center_lat, center_lon) dan hanya dipakai sebagai pilihan cepat. Kolom places.area menandai asal data, bukan batas pencarian. location_key adalah koordinat yang dibulatkan ke 2 desimal.

### 12.2 Kontrak antarorang

```kotlin
interface SearchPlaces {
    suspend operator fun invoke(query: SearchQuery): SearchOutcome
}
interface AspectClassifier {
    suspend fun predict(text: String): Map<Aspect, AspectPrediction>
}
interface RiskPredictor {
    suspend fun predict(input: TripInput): Float
}
interface LocationSource {
    suspend fun current(): GeoPoint?
}
```

Frontend memakai FakeSearchPlaces sampai modul pencarian siap. Backend memakai FakeAspectClassifier sampai model asli siap.

Sebelum kerja paralel, kunci field dan kondisi gagal untuk SearchQuery, SearchOutcome, AspectPrediction, TripInput, dan antarmuka sumber cuaca.

### 12.3 Monorepo dan CI

```text
geo-vibe/
  app/            Compose UI, navigasi, layar Simulasi, lokasi, wiring dependency
  core/
    model/        tipe domain dan kontrak antarfungsi, Kotlin murni
    data/         Room, Retrofit, pencarian, TF-IDF, peringkat, data bundel
    ml/           inferensi LiteRT dan aset model
    testing/      fake untuk kerja paralel dan test
  ml/
    data/         data berizin dan aturan label
    notebooks/    pelatihan dan evaluasi
    reports/      hasil F1 dan confusion matrix
  docs/adr/       catatan keputusan arsitektur
  .github/        workflow CI dan template pull request
```

core:model tidak bergantung pada modul lain. core:data dan core:ml hanya bergantung pada core:model, dan core:data tidak bergantung pada core:ml. app merangkai semua modul.

- Pull request menjalankan cek format, lint, unit test, dan build debug. Uji parity token ditambahkan saat model pertama masuk.
- Tag v* membuat APK dan mengunggahnya ke GitHub Releases.
- Keystore release disimpan di GitHub Secrets dan cadangan pribadi. Jangan masuk repo.
- Perubahan model, vocab, metadata, dan contoh parity harus berada di pull request yang sama.

## 13. Kebutuhan nonfungsional

- Gratis: repo public memakai runner standar GitHub Actions; Open-Meteo dipakai nonkomersial dan diberi atribusi.
- Offline: pencarian, klasifikasi, dan ulasan baru berfungsi tanpa jaringan.
- Privasi: teks kueri dan ulasan tidak dikirim ke server. Cuaca memakai koordinat yang dibulatkan ke 2 desimal (sekitar 1 km), bukan lokasi persis pengguna. Database ulasan dikecualikan dari Android Auto Backup.
- Data: ulasan hanya dari sumber yang diizinkan. OpenStreetMap diberi atribusi bila dipakai.
- Stabilitas: kegagalan model, GPS, atau cuaca tidak menutup aplikasi.
- Kinerja: batas ukuran APK, memori, dan waktu mulai ditetapkan di HP acuan setelah uji kelayakan.
- Aksesibilitas: alur pencarian dapat diselesaikan dengan TalkBack dan ukuran font 200%.
- Atribusi: Open-Meteo dan OpenStreetMap ditampilkan di layar Tentang, yang dibuka dari layar Cari.
- Transparansi: README menjelaskan sumber data, porsi data sintetis, tempat fiktif, hasil F1 pada teks manusia, dan keterbatasan model.
- Repo publik tidak memuat ulasan Google, data tanpa izin, kunci API, atau keystore.

## 14. Tanggung jawab fungsi

| Fungsi | Teknologi | Keluaran |
|---|---|---|
| Frontend dan UI/UX | Kotlin, Compose, ViewModel, LocationManager | Layar, navigasi, izin lokasi, simulasi |
| Backend lokal dan RAG | Kotlin, Room, Retrofit, Coroutines, TF-IDF | Data, pencarian, peringkat, alasan, cuaca |
| ML Engineering | Python, TensorFlow/Keras, scikit-learn, Colab | Dataset terverifikasi, model, vocab, metadata, laporan |
| Integrasi dan rilis | LiteRT, JUnit, GitHub Actions | Inferensi di perangkat, parity test, APK |

Backend adalah modul di dalam aplikasi, bukan server.

## 15. Timeline Considerations

Belum ada tanggal. Urutan mengikuti ketergantungan; nomor 3 sampai 5 dapat berjalan paralel.

1. Uji satu model LiteRT di APK release pada HP asli.
2. Tetapkan sumber data, aturan label, dan kontrak kode.
3. ML: baseline, lalu 1D-CNN awal.
4. Backend: Room, filter, peringkat, dan classifier palsu.
5. Frontend: empat layar MVP dengan data palsu.
6. Integrasi model asli, parity test, dan APK pre-release.
7. v1.0: data tambahan, TF-IDF, cuaca, GPS, Tulis Ulasan, lalu MLP.

MVP dapat dirilis bila:

- [ ] P0-1 sampai P0-9 lulus di satu HP Android asli
- [ ] Model 1 asli dipakai, bukan classifier palsu
- [ ] Parity 20 contoh lulus
- [ ] Pencarian berjalan dalam mode pesawat
- [ ] APK dapat diunduh dari GitHub Releases
- [ ] F1 dan keterbatasan model tercatat
- [ ] Semua data bundel memiliki catatan sumber dan izin

Bila lingkup v1.0 harus dikurangi: MLP, Tulis Ulasan, GPS, Open-Meteo, lalu TF-IDF. Model 1, filter, alasan, dan hak data tidak dikurangi.

P1 adalah target v1.0 dan boleh dipotong menurut urutan ini. Bila TF-IDF dipotong, pakai rumus skor MVP.

## 16. Risks dan Mitigations

| Risiko | Penanganan | Fungsi |
|---|---|---|
| Data manusia sedikit atau tidak seimbang | Pantau jumlah label; tambah aspek terlemah | ML |
| Data sintetis membuat F1 tampak tinggi | Uji akhir hanya pada teks manusia; laporkan terpisah | ML |
| Ulasan sintetis dianggap nyata | Hanya untuk tempat fiktif berlabel “Contoh”; dijelaskan di README | Produk |
| Hak pakai dataset publik tidak jelas | Tidak dipakai sampai lisensi dan asal teks diperiksa | ML |
| Data OSM tidak lengkap atau usang | Tampilkan tanggal data; atribut kosong tidak ditebak | Backend |
| Label tidak konsisten | Anotasi ganda 50 kalimat dan aturan tertulis | ML |
| Tokenizer Python dan Kotlin berbeda | Parity test wajib di CI | Backend, ML |
| 1D-CNN kalah dari baseline | Tambah data, catat hasil, tinjau pilihan model | ML |
| LiteRT gagal di APK release | Uji kelayakan sebelum fitur | Integrasi |
| MLP tampak akurat karena data simulasi | Laporkan sebagai simulasi; MVP memakai aturan | ML |

## 17. Open Questions

| Pertanyaan | Keputusan sementara | Menghambat? | Fungsi |
|---|---|---|---|
| HP acuan dan Android minimum | Diputuskan: HP acuan Tecno Pova 6, Android 15 (API 35); minSdk 26. Ditinjau bila HP anggota di bawah Android 8.0 | Tidak | Frontend |
| Berapa tempat asli yang dikenal tim? | Mulai dari 10 tempat | Ya | Produk |
| Siapa menilai relevansi dan dengan pedoman apa? | Dua penilai dari tim; pedoman dibuat sebelum evaluasi MVP | Ya | Produk |
| Dataset publik mana yang lolos lisensi? | Belum ada; tulisan tim tetap dipakai | Tidak | ML |
| LLM gratis mana untuk data sintetis? | Gemini API atau model lokal, sesuai syarat di 9.2 | Tidak | ML |
| Apakah target F1 0,70 realistis? | Tinjau setelah baseline | Tidak | ML |
| Apakah akan rilis Play Store? | GitHub Releases dahulu | Tidak | Produk |

## 18. Sources

- [Dataset ulasan kedai kopi, Zenodo](https://zenodo.org/records/17520431): lisensi, aspek, dan jumlah ulasan.
- [Metadata ulasan Food SMEs, Mendeley](https://data.mendeley.com/datasets/j8tzn2cxvm): tidak dipilih karena deskripsi memuat placeholder dan keberadaan berkas belum terkonfirmasi.
- [OpenStreetMap Copyright and License](https://www.openstreetmap.org/copyright): atribusi dan ODbL.
- [Google Maps Additional Terms](https://www.google.com/intl/en/help/terms_maps/) dan [Places API policies](https://developers.google.com/maps/documentation/places/web-service/policies): alasan tidak memakai ulasan Google.
- [Gemini API Additional Terms](https://aistudio.google.com/docs/terms): batas usia, pemakaian data tier gratis, dan larangan model pesaing.
