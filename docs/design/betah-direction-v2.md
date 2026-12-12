---
name: "Betah v2 × Warm & Cozy Design Direction"
description: "Arah visual Betah: struktur layar v2 (kartu pencarian gelap, bukti sebagai elemen utama, ilustrasi line-art, peta skematik offline) dengan palet Warm & Cozy."
status: disetujui tim (2 Des 2026) — struktur layar v2 dengan palet Warm & Cozy; lihat "Keputusan palet"
supersedes: tata letak dan komponen di betah_warm_cozy_design_system.md (paletnya tetap dipakai)
---

## Ringkasan

> **Pembaruan 2 Des 2026:** tim memilih struktur v2 dengan palet Warm & Cozy. Ringkasan di bawah
> ditulis saat v2 masih memakai aksen amber; bagian tentang warna sudah diganti oleh "Keputusan palet".
> Yang lain tetap berlaku.

Warm & Cozy sudah benar soal isi: copy santai, bukti "8 dari 10 ulasan positif", kutipan asli, dan label
PRD ("Contoh", "kurang cocok", "data masih sedikit"). Semua itu **dipertahankan**. Yang diganti adalah
lapisan visualnya, karena masih bawaan Stitch: type scale M3 default, tonal palette dari satu seed
cokelat, dan klise kafe (cokelat, krem, serif).

Arah v2 mengambil tiga hal dari referensi yang dipilih tim:

| Referensi | Yang diambil | Yang tidak diambil |
|---|---|---|
| [Worktrus (Dribbble)](https://dribbble.com/shots/18093187-Working-Space-Finder-app-Worktrus) | Kontras tinta gelap + putih, kartu pencarian gelap sebagai hero, pin peta berisi foto, bottom bar gelap | Foto tempat (data kita tidak punya foto berizin), aksen lime sebagai warna utama |
| [Local Coffee Finder, Halo Lab (Dribbble)](https://dribbble.com/shots/6575420-Local-Coffee-Finder-App) | Aksen kuning amber yang berani, ilustrasi line-art hitam-putih, angka besar sebagai elemen visual | Menu harga per minuman (di luar lingkup), tema "coffee lover" |
| [Uber Eats Android, Filtering (Mobbin)](https://mobbin.com/flows/daa4b49c-ca9d-456c-b530-b7df4e64e3ca) | Baris chip filter horizontal di layar Hasil, chip urutan, jumlah hasil, peralihan daftar/peta dengan bottom sheet | Iklan/sponsored, foto makanan besar |

Prinsip: **bukti adalah identitas**. Betah berbeda dari aplikasi tempat lain karena memberi alasan
dari isi ulasan, jadi angka bukti dan kutipan menjadi elemen visual paling kuat di layar, bukan
progress bar kecil.

## Warna

Satu tinta, satu kertas, satu aksen. Amber dipakai sebagai **warna isi** (tombol utama, chip terpilih,
pin terpilih) dengan teks tinta di atasnya, tidak pernah sebagai warna teks atau garis di latar terang
(kontrasnya hanya 1,7:1).

Semua pasangan di bawah sudah dicek: teks ≥ 4,5:1, batas kontrol dan ikon bermakna ≥ 3:1.

| Token | Hex | Pakai untuk | Kontras |
|---|---|---|---|
| `ink` | `#16171A` | Teks utama, ikon, permukaan gelap | 16,6:1 di `paper` |
| `ink-raised` | `#26282D` | Kartu gelap (hero pencarian), bottom bar | Putih di atasnya 14,8:1 |
| `on-ink-muted` | `#B9B5AC` | Teks sekunder di permukaan gelap | 7,2:1 di `ink-raised` |
| `paper` | `#F7F6F2` | Latar layar (netral hangat, bukan krem cokelat) | — |
| `card` | `#FFFFFF` | Kartu dan input | — |
| `muted` | `#5C5850` | Teks sekunder, helper, jarak | 6,6:1 di `paper` |
| `outline` | `#7D786E` | Garis input, chip belum terpilih, slider track | 4,1:1 di `paper` |
| `divider` | `#E4E1D9` | Pemisah dekoratif saja, bukan batas kontrol | — |
| `amber` | `#FFB020` | Isi tombol utama, chip terpilih, pin terpilih, fokus | Tinta di atasnya 9,8:1 |
| `amber-soft` | `#FFF1CC` | Latar label "Contoh", banner Simulasi | Tinta 16:1 |
| `amber-ink` | `#7A4E00` | Teks/ikon aksen di latar terang | 6,7:1 di `paper` |
| `positive` | `#1E7A4C` | Bukti positif (selalu dengan ikon ✓ dan angka) | 5,3:1 di `card` |
| `negative` | `#B3261E` | Bukti negatif, error (selalu dengan ikon dan teks) | 6,5:1 di `card` |

```yaml
colors:
  light:
    primary: "#FFB020"          # amber, fill only
    on-primary: "#16171A"
    primary-container: "#FFF1CC"
    on-primary-container: "#16171A"
    secondary: "#26282D"        # ink-raised
    on-secondary: "#FFFFFF"
    tertiary: "#7A4E00"         # amber-ink
    on-tertiary: "#FFFFFF"
    error: "#B3261E"
    on-error: "#FFFFFF"
    background: "#F7F6F2"
    on-background: "#16171A"
    surface: "#F7F6F2"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#FFFFFF"
    surface-container: "#F0EEE8"
    surface-container-high: "#E9E6DF"
    on-surface: "#16171A"
    on-surface-variant: "#5C5850"
    outline: "#7D786E"
    outline-variant: "#E4E1D9"
    inverse-surface: "#26282D"
    inverse-on-surface: "#FFFFFF"
    inverse-primary: "#FFB020"
  extended:
    positive: "#1E7A4C"
    negative: "#B3261E"
    on-ink-muted: "#B9B5AC"
```

Mode gelap tidak masuk MVP. Karena paletnya sudah berbasis tinta, mode gelap nanti cukup membalik
`paper`/`ink` dan mempertahankan amber.

**Alternatif yang perlu diputuskan tim:** aksen lime `#C9F26B` (dari Worktrus) bisa menggantikan amber
dengan aturan yang sama (isi saja, teks tinta 14:1). Amber dipilih sebagai bawaan karena menjaga
kehangatan "betah" tanpa klise cokelat.

## Tipografi

Satu keluarga: **Plus Jakarta Sans**. Typeface ini dibuat untuk identitas kota Jakarta, cocok dengan
area pilot Tebet dan Rawamangun, bentuknya geometris seperti font di Worktrus, dan tersedia di Google
Fonts (lisensi OFL, aman dibundel di APK). Serif dihapus. Angka bukti memakai tabular figures agar
"8/10" dan "6/9" sejajar.

| Peran | Ukuran / tinggi baris | Berat | Dipakai untuk |
|---|---|---|---|
| `display` | 32 / 40 | 800 | Judul hero Cari ("Mau betah di mana hari ini?") |
| `headline` | 24 / 32 | 700 | Nama tempat di Detail |
| `title` | 18 / 24 | 700 | Nama tempat di kartu, judul layar |
| `body-lg` | 16 / 24 | 500 | Kutipan ulasan, teks input |
| `body` | 14 / 20 | 500 | Isi kartu, helper |
| `label` | 14 / 20 | 700 | Tombol, chip |
| `caption` | 12 / 16 | 600 | Jarak, tanggal harga, label "Contoh" |
| `number-xl` | 40 / 44 | 800, tabular | Angka bukti besar di Detail ("8/10") |

Ukuran terkecil 12px hanya untuk metadata. Semua ukuran dalam `sp` di Compose dan harus tetap terbaca
di font 200% (NFR aksesibilitas): kartu tumbuh ke bawah, tidak memotong teks.

## Bentuk, ruang, dan target sentuh

- **Sudut:** 16px untuk kartu, 12px untuk input, pill untuk tombol dan chip. Satu sistem, tanpa
  kartu di dalam kartu: bagian dalam kartu dipisah dengan `divider` atau ruang kosong.
- **Ruang:** skala 4/8/12/16/24/32, margin halaman 20px.
- **Target sentuh minimal 48dp** untuk semua yang bisa diketuk. Tombol utama 56dp. Chip boleh tampak
  40dp asal area ketuknya 48dp.
- **Bayangan:** hanya untuk elemen yang mengambang di atas peta (bottom sheet, kartu pin). Selain itu
  datar.

```yaml
rounded: { sm: 8px, input: 12px, card: 16px, sheet: 24px, full: 9999px }
spacing: { xs: 4px, sm: 8px, md: 12px, lg: 16px, xl: 24px, section: 32px, page-margin: 20px }
touch: { min: 48dp, primary-button: 56dp }
```

## Ilustrasi (dari Halo Lab)

Line-art hitam di atas lingkaran amber, satu karakter per persona PRD: Nadia nugas dengan laptop,
Raka meeting dengan headset, Sasa nongkrong. Dipakai **hanya** di tempat yang memang kosong atau
emosional, bukan dekorasi di setiap layar:

- Keadaan kosong (tidak ada hasil), gagal (data bundel rusak, model gagal dimuat), offline
- Aspek tidak terbaca ("Coba pilih kebutuhannya di bawah, ya")
- Layar Tentang
- Ruang kosong di bawah layar Cari, sebelum pengguna mengetik

Ilustrasi selalu punya teks pendamping, jadi informasi tidak hanya ada di gambar.

## Ikon dan bukti aspek

- Ikon outline 24dp dengan stroke 2px dari satu set (Material Symbols Rounded, berat 500).
- Setiap aspek punya ikon tetap: colokan `power`, wifi `wifi`, harga `payments`, keramaian
  `volume_off`/`groups`, parkir `local_parking`.
- **Bukti tidak pernah hanya warna.** Format baku: ikon aspek + angka tabular + teks
  ("8 dari 10 positif"). Bar bukti dipecah per ulasan (segmen), sehingga 1/2 terlihat jelas sebagai
  dua segmen, bukan bar setengah penuh. 1–2 ulasan: angka dan segmen tetap tampil, dengan
  catatan "Baru 1 ulasan, belum banyak".

## Komponen yang berubah dari Warm & Cozy

| Komponen | Warm & Cozy | v2 |
|---|---|---|
| Hero Cari | Kartu lokasi krem | Kartu `ink-raised` berisi lokasi, radius, dan kolom teks (dari Worktrus) |
| Kolom teks | Placeholder saja | Label tetap di atas ("Ceritain kebutuhanmu"), placeholder contoh, penghitung 0/200 |
| Chip aspek | Isi warna saja, sekitar 36px | Pill 40dp, area ketuk 48dp, terpilih = isi amber + ikon ✓ |
| Sepi/Rame | Dua chip terpisah | Satu segmented control "Suasana: Sepi · Bebas · Rame" (tidak mungkin aktif bersamaan) |
| Harga | Chip "Harga" + baris "Harga per orang" | Chip "Murah menurut ulasan" dan kontrol terpisah "Budget per orang" dengan rentang rupiah |
| Radius | Bar tanpa thumb | Slider dengan thumb 24dp dan nilai terlihat ("2 km") |
| Tombol utama | Cokelat pill 44px | Amber pill 56dp, teks tinta |
| Kartu hasil | Kartu krem, skor "Cocok 86%" | Kartu putih, peringkat besar (1, 2, 3), bukti aspek yang dicari, kutipan, status buka, "perkiraan jarak" |
| Filter di Hasil | Tidak ada, harus kembali ke Cari | Baris chip horizontal di atas daftar + chip "Urutkan" (dari Uber Eats) |
| Banner Simulasi | Kuning, hanya di layar Simulasi | Pita `amber-soft` di atas **semua** layar saat aktif, dengan tombol "Reset" |

## Peta

Tim tertarik dengan peta dari Worktrus dan Uber Eats. **Peta penuh bertentangan dengan PRD saat ini:**
"Peta dan navigasi internal" ada di Non-Goals (§3), dan pencarian harus jalan di mode pesawat (§13).
Peta ber-tile butuh internet, API key atau server tile sendiri (kebijakan tile OpenStreetMap melarang
pemakaian berat dari server publik), dan menambah ukuran APK.

Usulan bertahap:

1. **MVP: peta skematik, tanpa tile.** Digambar langsung di Compose dari koordinat yang sudah ada:
   titik lokasi pencarian di tengah, cincin radius, dan pin tempat di posisi relatif (jarak dan arah
   asli, tanpa jalan). Jalan di mode pesawat, tanpa API, tanpa biaya. Bonus: pin tempat fiktif bisa
   diberi label "Contoh", jadi syarat PRD §8 "berlabel Contoh di peta" akhirnya bisa dipenuhi.
   Interaksinya meniru Uber Eats: tombol "Daftar / Peta" di layar Hasil, pin terpilih membuka kartu
   di bottom sheet.
2. **v1.0 atau sesudahnya: peta ber-tile** (misalnya MapLibre dengan tile vektor offline untuk area
   pilot) hanya bila tim produk mengubah Non-Goals. Ini keputusan tech lead dan produk, bukan UI.

Rute tetap dibuka di Google Maps. Untuk tempat "Contoh", tombol rute disembunyikan, karena koordinat
fiktif akan membuka lokasi asli tanpa label.

## Layar

| Layar | Isi utama v2 |
|---|---|
| Cari | Pita Simulasi (bila aktif) · sapaan · hero gelap: lokasi, radius, kolom teks · chip kebutuhan · segmented Suasana · Budget · ilustrasi di ruang kosong · tombol "Cari tempat" 56dp · tautan Tentang |
| Hasil | Ringkasan kueri · jumlah hasil · chip filter horizontal + Urutkan · peralihan Daftar/Peta · maksimal 3 kartu berperingkat · notice (cuaca tidak tersedia, belum ada ulasan) |
| Hasil (peta) | Peta skematik penuh · pin bernomor 1–3 · bottom sheet kartu terpilih |
| Detail | Nama, label Contoh, status buka, perkiraan jarak, harga + tanggal cek · angka bukti besar per aspek dengan bar bersegmen · kutipan besar · tombol rute (disembunyikan untuk Contoh) |
| Tulis Ulasan | Dibuka dari tombol "Tulis ulasan" di Detail · catatan privasi (hanya di HP, tidak mengubah skor, bisa diedit/dihapus) · kolom ulasan · "Dibaca AI per kalimat": tiap kalimat dengan label aspeknya · label bisa dikoreksi (contoh: Suasana, tebakan AI "rame", dikoreksi jadi "sepi") · "Tambah aspek yang terlewat" · "Simpan ulasan" (PRD P1-5) |
| Ulasanmu, Edit, Hapus | **Satu ulasan per tempat** (keputusan PM, 2 Des 2026). Detail tanpa ulasan sendiri menampilkan tombol "Tulis ulasan"; setelah disimpan, tombol itu hilang dan Detail menampilkan kartu "Ulasanmu" (tanggal, "cuma di HP ini", teks, label aspek; label yang dikoreksi ditandai "dikoreksi") dengan aksi "Edit" dan "Hapus" · Edit ulasan = layar Tulis Ulasan dengan judul "Edit ulasan", tanggal simpan, "Simpan perubahan", dan "Hapus ulasan" · Hapus selalu lewat dialog "Hapus ulasan ini?" yang menyebut ulasan dan koreksi hilang permanen dan skor tempat tidak berubah |
| Simulasi | Lokasi (preset atau GPS asli), hari & jam, cuaca (cerah, hujan + curah hujan, tak ada), mode offline · "Terapkan" dan "Reset ke kondisi asli" |
| Keadaan | Lihat tabel di bawah. Setiap keadaan: penjelasan singkat + satu aksi utama; tulisan pengguna tidak pernah dihapus |

Selama Simulasi aktif, setiap layar (termasuk semua keadaan) menampilkan pita Simulasi di paling atas
dengan tombol Reset (PRD P0-8). Isi pita meringkas kondisinya, misalnya "Simulasi · Tebet · Sab 14.00 ·
hujan"; bila mode offline disimulasikan, cuaca diganti "offline".

### Keadaan dan sumbernya di kontrak

| Keadaan | Sumber | Isi layar | Aksi |
|---|---|---|---|
| Memuat | sedang menunggu `SearchOutcome` | Ringkasan kueri, indikator + "Lagi baca kebutuhanmu dan nyari tempat…", kerangka 3 kartu seukuran kartu asli | Peralihan Daftar/Peta nonaktif |
| Kosong | `NoResults` | Ilustrasi kaca pembesar, "Belum ada tempat yang cocok" | "Hapus filter harga" · tautan "Ubah pencarian" |
| Gagal | `DataUnavailable` | Ilustrasi kotak data retak, tag "Data rusak", "Data tempat gagal dimuat" | "Muat ulang data" · tautan "Kembali ke Cari" |
| Offline | tanpa jaringan + `WEATHER_UNAVAILABLE` | Layar Hasil biasa dengan banner gelap "Kamu sedang offline" dan notice cuaca | Snackbar saat rute ditekan: "Rute belum bisa dibuka. Sambungkan internet dulu." |
| Kueri terlalu panjang | `QueryTooLong` | Kolom teks bergaris merah, pesan "Terlalu panjang buat dipahami…" + penghitung; teks tidak dipotong | Pengguna meringkas atau memilih chip |
| Aspek tidak terbaca | `NoAspectDetected` | Teks tetap di kolom, notice "Belum ketangkep kebutuhanmu…", grup chip diberi garis putus-putus | "Cari tempat" nonaktif sampai ada chip terpilih |
| Model gagal dimuat | `ClassifierUnavailable` (dan notice `CLASSIFIER_UNAVAILABLE` di Hasil) | Banner merah "Pembaca tulisan gagal dimuat", kolom teks nonaktif tapi isinya tetap | "Cari pakai tombol" |
| Tanpa ulasan | `NO_REVIEWS_NEARBY` | Notice "Di sekitar sini belum ada ulasan", 3 tempat OSM terdekat dengan tag "Belum ada ulasan", tanpa skor dan bukti | "Pindah ke area pilot" |

## Copy

Pertahankan suara Warm & Cozy: santai, kalimat biasa, sentence case. Perbaiki:

- Judul Hasil mengikuti jumlah yang benar-benar cocok: "2 tempat cocok, 1 kurang cocok", bukan
  "3 tempat cocok".
- Ganti "Cocok 86%" dengan peringkat + bukti. Persentase memberi kesan presisi palsu, karena skornya
  juga mencampur risiko perjalanan.
- Jarak selalu "± 0,6 km" atau "perkiraan 0,6 km" (PRD §10).

### Copy yang harus bisa diisi dari kontrak data

Tampilkan hanya yang ada di `PlaceResult` dan `SearchOutcome` (`core/model`). Yang tidak ada di kontrak
tidak boleh muncul di mockup, karena developer tidak punya datanya.

| Data di layar | Sumber | Copy |
|---|---|---|
| Status buka | `openState`: `OPEN`, `CLOSED_NOW`, `UNKNOWN` (tanpa jam) | "Buka sekarang", "Sedang tutup" (istilah PRD §6), "Belum tahu buka". Jangan tulis jam tutup. |
| Jarak | `distanceKm` (garis lurus) | "± 0,6 km" |
| Bukti per aspek | `aspects[aspek].positive` / `.negative` | "8 dari 10 ulasan …". Kalau 1–2 ulasan: angka tetap tampil, ditambah "Baru 2 ulasan, belum banyak". Tanpa ulasan: "Belum ada yang bahas". |
| Kutipan | `quote` (bisa null) | Sembunyikan blok kutipan bila null. |
| Harga | `priceRange` + `priceCheckedAt` | "Rp25.000–Rp40.000 per orang" · "Harga dicek 20 Nov 2026" |
| Label Contoh | `isSample` | Tag "Contoh" di kartu, pin, dan Detail. Tombol rute disembunyikan. |
| Kurang cocok | `isWeakMatch` | Ditaruh di bawah pemisah "Kurang cocok". |
| Notice cuaca | `SearchNotice.WEATHER_UNAVAILABLE` | "Cuaca belum bisa dicek. Peringkat memakai ulasan dan jarak saja." |

Label aspek di Tulis Ulasan memakai `SentimentLabel` per kalimat (`AspectClassifier.predict` dipanggil
per kalimat). Untuk pengguna, labelnya ditulis "positif" / "negatif", kecuali Suasana (`CROWD`) yang
ditulis "sepi" / "rame"; `NONE` = "Tidak dibahas" dan tidak ditampilkan sebagai label. Koreksi disimpan
ke `corrected_label`, terpisah dari prediksi (PRD §12, tabel `review_aspects`). Bila model gagal dimuat,
pengguna memilih label sendiri lewat "Tambah aspek".

Tidak ada di kontrak, jadi **tidak dipakai**: alamat tempat, jam buka/tutup, dan nama jalan lokasi
pengguna (butuh reverse geocoding yang tidak jalan offline). Di layar Cari, nama lokasi hanya muncul
untuk lokasi simulasi (misalnya "Stasiun Tebet"); untuk GPS cukup "Lokasimu sekarang". Peta skematik
hanya menggambar cincin radius, titik pengguna, dan pin dari koordinat; tidak ada gambar jalan.

## Keputusan palet

**Diputuskan tim, 2 Des 2026: struktur v2 dengan palet Warm & Cozy.** Struktur layar, komponen,
copy, dan keadaan di dokumen ini tetap berlaku. Warnanya diambil dari Warm & Cozy, bukan amber v2.
Di Figma, ini halaman "Arah v2 × Warm & Cozy". Halaman "Arah v2" yang memakai amber tetap disimpan
sebagai arsip, bukan acuan.

Caranya: koleksi variabel "Betah v2" punya mode "Warm & Cozy", dan nilai di mode itu adalah alias
ke variabel Warm & Cozy. Kode Compose mengikuti mode ini.

- Aksen Warm & Cozy gelap, jadi teks di atasnya putih. Ini memakai token `on-amber`, sedangkan v2
  memakai teks gelap di atas aksen terang.
- Aksen yang tampil di atas permukaan gelap (kartu pencarian, bottom bar) memakai token
  `accent-on-dark`, supaya kontrasnya cukup.
- Hijau positif tetap #1E7A4C, sama di kedua palet.
- Mode gelap Warm & Cozy sudah ada di koleksinya sendiri. Mode "Warm & Cozy" di "Betah v2" baru
  memetakan mode terang.

## Yang perlu diputuskan tim

1. ~~Aksen amber (bawaan) atau lime.~~ Sudah diputuskan: palet Warm & Cozy (lihat "Keputusan palet").
2. Peta skematik masuk MVP atau tidak, dan apakah Non-Goals peta diubah untuk v1.0.
3. Siapa membuat ilustrasi persona (dibuat tim, atau pakai set berlisensi bebas seperti Open Peeps).
