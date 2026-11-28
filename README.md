# TOKO KITA - Aplikasi Kasir Minimarket (Java Swing + H2)

Aplikasi desktop kasir minimarket untuk latihan/tugas: input transaksi lewat
form, simpan ke database, lihat riwayat, dan cetak struk ke PDF.

- GUI: Java Swing (tanpa framework tambahan)
- Database: H2 embedded (tersimpan sebagai satu file, tanpa server)
- Build: `javac` polos lewat `build.sh` - tidak perlu Maven/Gradle
- Struk: PDF dibuat sendiri tanpa library eksternal

---

## 1. Yang perlu dipasang

| Kebutuhan | Keterangan |
|---|---|
| JDK 17 atau lebih baru | Diuji di OpenJDK 25.0.3 (Fedora). Cek: `java -version` dan `javac -version` |
| Git | Untuk mengunduh repo |
| Tidak perlu | Maven, Gradle, MySQL/PostgreSQL, library PDF |

Driver H2 sudah ikut di dalam repo: `lib/h2-2.3.232.jar` (2,6 MB).

Kalau `javac` belum ada:

- Fedora: `sudo dnf install java-17-openjdk-devel`
- Ubuntu/Debian: `sudo apt install openjdk-17-jdk`
- Windows/macOS: pasang JDK 17+ dari <https://adoptium.net>, lalu pastikan
  `java -version` jalan di terminal baru.

---

## 2. Ambil dan jalankan (3 langkah)

```bash
git clone https://github.com/Bramm27/java-minimarket.git
cd java-minimarket
./build.sh        # kompilasi semua source ke out/
./jalankan.sh     # buka aplikasi
```

Saat pertama kali dijalankan, aplikasi otomatis:

1. membuat `data/minimarket.mv.db` (database kosong),
2. membuat tabel `produk`, `transaksi`, `transaksi_detail`,
3. mengimpor 140 produk dari `dataset/produk.csv`.

Jendela aplikasi berukuran 1280x880, minimal 1100x700, berisi 3 tab:
**Kasir**, **Riwayat Transaksi**, **Data Produk**.

### Kalau `./build.sh` ditolak (Permission denied)

File skrip kehilangan bit executable saat diunduh sebagai ZIP:

```bash
chmod +x build.sh jalankan.sh
```

### Kalau memakai Windows (tanpa Git Bash)

Jalankan dua perintah ini dari PowerShell di folder repo:

```powershell
# kompilasi
javac -d out -cp "lib\h2-2.3.232.jar" (Get-ChildItem -Recurse src -Filter *.java).FullName

# jalankan
java -cp "lib\h2-2.3.232.jar;out" minimarket.Main
```

---

## 3. Cara pakai aplikasi

### Tab Kasir

1. Ketik **kode** barang (mis. `K001`) lalu **Enter**, atau ketik nama di kolom
   **Cari nama**.
2. Isi **Qty**, klik **Tambah**. Baris masuk ke keranjang di bawah.
3. Centang **Member** kalau pelanggan member - diskon 5% dihitung otomatis
   (pembulatan ke bawah, tidak pernah melebihi 5%).
4. Isi **Uang bayar** (ada tombol cepat **Uang pas**, **50rb**, **100rb**) lalu
   klik **BAYAR & CETAK STRUK**.
5. Muncul dialog struk: **Cetak PDF** menyimpan `struk/<no_struk>.pdf`,
   **Simpan .txt** menyimpan versi teks, **Tutup** kembali ke kasir.

Stok berkurang otomatis saat transaksi tersimpan. Kalau stok tidak cukup,
transaksi ditolak dan stok tidak berubah.

### Tab Riwayat Transaksi

- Atur rentang tanggal, klik **Cari** untuk memuat sesuai filter; **Semua**
  mereset filter ke seluruh transaksi.
- Cari berdasarkan nomor struk atau nama kasir.
- Footer menampilkan jumlah transaksi dan total omzet sesuai filter.
- Klik 2x satu baris untuk membuka struk lama (bisa disimpan ulang ke PDF).

### Tab Data Produk

Daftar 140 produk: kode, nama, kategori, satuan, harga beli, harga jual, stok.
Ada kolom pencarian dan total nilai stok.

---

## 4. Struk PDF

- Lokasi: `struk/<no_struk>.pdf`, satu halaman seukuran struk thermal
  (lebar 228 pt, tinggi mengikuti jumlah baris, sekitar 240-280 pt), font
  Courier, lebar teks 40 kolom.
- Dibuat langsung oleh `src/minimarket/util/StrukPdf.java` (PDF 1.4 manual,
  tanpa library), jadi tidak ada dependensi tambahan.
- Bisa dibuka di Evince, Okular, Adobe Reader, browser, atau dicetak ke kertas
  A4/struk.
- Folder `struk/` tidak ikut masuk repo (lihat `.gitignore`).

---

## 5. Menjalankan uji

Semua uji memakai kelas biasa dengan `main`, tanpa JUnit.

```bash
# kompilasi dulu
./build.sh
javac -d out -cp "lib/h2-2.3.232.jar:out" $(find test -name '*.java')

# uji alur transaksi (tanpa GUI) - exit 0 kalau lulus
java -cp "lib/h2-2.3.232.jar:out" uji.UjiAlur

# uji kasus tepi: stok minus, nominal raksasa, diskon, riwayat >500, qty 0
java -cp "lib/h2-2.3.232.jar:out" uji.UjiTepi

# uji jalur PDF (menulis struk/<no_struk>.pdf)
java -cp "lib/h2-2.3.232.jar:out" uji.UjiPdf
```

Catatan: `uji.UjiTepi` menulis data uji ke database yang sedang dipakai.
Jalankan di salinan DB kalau tidak ingin database asli terisi:

```bash
mkdir -p /tmp/coba/data && cp data/minimarket.mv.db /tmp/coba/data/
cd /tmp/coba && java -cp "/path/ke/java-minimarket/lib/h2-2.3.232.jar:/path/ke/java-minimarket/out" uji.UjiTepi
```

Isi data contoh (30 transaksi dalam 14 hari terakhir) untuk demo:

```bash
java -cp "lib/h2-2.3.232.jar:out" uji.DemoData
```

---

## 6. Struktur folder

```
build.sh                 kompilasi ke out/
jalankan.sh              jalankan aplikasi
src/minimarket/
  Main.java              titik masuk (Nimbus LAF + Theme)
  db/Database.java       koneksi H2, skema, impor dataset
  model/                 Produk, ItemKeranjang, Transaksi
  dao/                   ProdukDAO, TransaksiDAO (simpan atomik + potong stok)
  ui/                    MainFrame, KasirPanel, RiwayatPanel, ProdukPanel,
                         StrukDialog, Theme, PanelGulir
  util/                  Rupiah, Hitung, Struk (layout 40 kolom),
                         StrukPdf (PDF manual), StrukPrinter
test/uji/                UjiAlur, UjiTepi, UjiPdf, UjiDialog, DemoData,
                         UjiTangkap, UjiUkuran
dataset/produk.csv       140 produk (kode, nama, kategori, satuan, harga, stok)
scripts/ambil_dataset.py generator dataset (Open Food Facts)
docs/                    laporan.docx + laporan.pdf
lib/h2-2.3.232.jar       driver database H2
data/                    database H2 (dibuat otomatis, tidak masuk repo)
struk/                   hasil struk PDF/TXT (tidak masuk repo)
```

---

## 7. Database

- URL: `jdbc:h2:./data/minimarket;AUTO_SERVER=TRUE`
- User: `sa`, password kosong (khusus aplikasi lokal, bukan untuk produksi)
- Tabel:
  - `produk(kode PK, nama, kategori, satuan, harga_beli, harga_jual, stok)`
  - `transaksi(id PK, no_struk UNIQUE, waktu, kasir, metode_bayar, subtotal, diskon, total, bayar, kembali)`
  - `transaksi_detail(id PK, transaksi_id FK, kode, nama, harga, qty, subtotal)`

Header + detail + potong stok disimpan dalam satu transaksi database; kalau
salah satu gagal, semuanya di-rollback.

Melihat isi database tanpa aplikasi:

```bash
java -cp lib/h2-2.3.232.jar org.h2.tools.Shell \
  -url "jdbc:h2:./data/minimarket;AUTO_SERVER=TRUE" -user sa -password "" \
  -sql "SELECT no_struk, waktu, total FROM transaksi ORDER BY id DESC LIMIT 10"
```

Mulai dari database kosong: hentikan aplikasi, hapus `data/`, jalankan lagi
(dataset diimpor ulang otomatis).

---

## 8. Dataset

140 produk, 10 kategori. Nama produk berasal dari Open Food Facts (ODbL) untuk
barang pangan Indonesia; 12 barang non-pangan ditambahkan manual. Harga beli,
harga jual, dan stok adalah angka simulasi deterministik - bukan harga toko
nyata. Regenerasi (butuh internet): `python3 scripts/ambil_dataset.py`.

---

## 9. Kalau ada masalah

| Gejala | Penyebab & solusi |
|---|---|
| `./build.sh: Permission denied` | `chmod +x build.sh jalankan.sh` |
| `Belum dikompilasi` | jalankan `./build.sh` dulu |
| `javac: command not found` | yang terpasang JRE saja; pasang JDK 17+ |
| `Driver H2 tidak ada` | `lib/h2-2.3.232.jar` hilang; clone ulang repo |
| Aplikasi jalan tapi daftar produk kosong | `dataset/produk.csv` tidak ada, atau DB rusak: hapus `data/` lalu jalankan ulang |
| `Database may be already in use` | aplikasi masih terbuka di proses lain; tutup dulu |
| Tampilan huruf beda dari screenshot | normal, aplikasi memakai font sistem (fallback) |

---

## 10. Lisensi & kredit

Kode aplikasi: bebas dipakai untuk belajar. Dataset nama produk dari
[Open Food Facts](https://world.openfoodfacts.org) (lisensi ODbL).
Laporan lengkap: `docs/laporan.docx` / `docs/laporan.pdf`.
