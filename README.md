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

| Driver H2 sudah ikut di dalam repo: `lib/h2-2.3.232.jar` (2,6 MB). Driver
MariaDB/MySQL (`lib/mariadb-java-client-3.5.3.jar`, `lib/mysql-connector-j-9.1.0.jar`)
dan seluruh pustaka JasperReports juga sudah ikut di `lib/`, jadi tidak perlu
mengunduh apa pun lagi.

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
- **Muat Ulang** membaca kembali daftar transaksi dari database dengan filter
  yang sedang aktif (tidak mengubah tanggal/no. struk), lalu menempelkan jam
  pembacaan di footer - berguna kalau ada transaksi baru dari sesi lain.
- Cari berdasarkan nomor struk atau nama kasir.
- Footer menampilkan jumlah transaksi dan total omzet sesuai filter.
- Klik 2x satu baris untuk membuka struk lama (bisa disimpan ulang ke PDF).
- Tombol **Cetak Laporan PDF** membuat laporan penjualan (daftar transaksi +
  total omzet) untuk rentang tanggal yang sedang dipilih, lihat bagian 5.

### Tab Data Produk

Daftar 140 produk: kode, nama, kategori, satuan, harga beli, harga jual, stok.
Ada kolom pencarian dan **dropdown saring Kategori** di baris atas: pilih satu
kategori untuk menampilkan produk kategori itu saja (pilihan "(semua kategori)"
untuk kembali ke semuanya). Penyaringan dilakukan di memori atas data yang sudah
dimuat, jadi tidak query ulang ke database; angka di bawah ikut menyesuaikan
(`3 produk kategori BERAS | total stok 68 pcs`). Tombol **Muat Ulang**
mengembalikan pencarian dan kategori ke keadaan awal.

Ada total nilai stok. Tombol **Cetak Laporan Stok** membuat
laporan PDF berisi daftar produk dan nilai stoknya.

Data master di sini **bisa diubah (CRUD)**:

- **+ Tambah** membuka form produk baru (nama, kategori, satuan, harga beli,
  harga jual, stok). **Kode produk tidak diisi** - sistem yang membuatnya
  (P0001, P0002, ...) dari nomor id otomatis database, jadi tidak ada kode
  kembar yang perlu ditangani.
- **Kategori** dan **Satuan** dipilih dari dropdown berisi nilai yang sudah ada
  di database; tinggal pilih, tidak mengetik. Pilihan "(tanpa kategori)" /
  "(tanpa satuan)" menyimpan kolom kosong.
- **Ubah** (atau klik 2x satu baris) membuka form yang sudah terisi. Kolom kode
  ditampilkan terkunci karena kode adalah penanda produk.
- **Hapus** meminta konfirmasi dulu. Riwayat penjualan lama tidak ikut terhapus
  karena struk menyimpan salinan nama & harga saat transaksi dibuat.

Validasi form: nama wajib, maksimal 120 karakter, harga jual > 0, harga beli
dan stok tidak boleh negatif. Harga boleh ditulis `12.500`.

### Tab Laporan (JasperReports di dalam aplikasi)

Tab khusus laporan: hasil JasperReports **ditampilkan langsung di jendela
aplikasi** (memakai `JRViewer` bawaan JasperReports), jadi tidak perlu membuka
PDF dulu untuk melihat isinya.

- Pilih **Jenis laporan**: `Laporan Penjualan` (per periode) atau
  `Laporan Stok Produk` (seluruh produk). Pemilih tanggal hanya aktif untuk
  laporan penjualan.
- **Tampilkan** — isi laporan dari database lalu gambar halamannya di panel.
  Bilah alat di atas halaman punya navigasi halaman, zoom, dan tombol cetak.
- **Simpan PDF** — simpan laporan yang sedang tampil sebagai berkas PDF
  (bawaan `laporan/laporan-penjualan-<tanggal>.pdf` atau
  `laporan/laporan-stok-<tanggal>.pdf`; lokasi boleh diubah).
- **Buka PDF** — buka berkas PDF terakhir dengan aplikasi PDF bawaan sistem.

Tombol **Cetak Laporan PDF** di tab Riwayat dan **Cetak Laporan Stok** di tab
Data Produk tetap ada dan tetap menulis PDF seperti sebelumnya; keduanya kini
memakai jalur isi yang sama (`Laporan.isiPenjualan` / `Laporan.isiStok`).

### Login & hak akses (owner / kasir)

Aplikasi meminta login sebelum jendela utama terbuka. Akun disimpan di tabel
`pengguna`; **sandi tidak disimpan apa adanya** — yang tersimpan hanya hash
PBKDF2 + garam acak per akun (`util/Sandi.java`), jadi isi tabel tidak
membocorkan sandi.

Akun owner pertama dibuat otomatis saat pertama kali dijalankan (tabel pengguna
masih kosong):

```
username : owner
sandi    : owner123
```

Sandi itu **wajib diganti**: tab Data User → pilih akun `owner` → **Ubah** →
isi kolom sandi baru.

Tab yang terbuka mengikuti peran:

| Tab | Kasir | Owner |
|---|---|---|
| Kasir | ✅ | ❌ (sengaja tidak diberi) |
| Riwayat Transaksi | ✅ | ✅ |
| Data Produk | ✅ | ✅ |
| Laporan | ❌ | ✅ |
| Data User | ❌ | ✅ |
| Tombol **Cetak Laporan PDF** (Riwayat) & **Cetak Laporan Stok** (Data Produk) | ❌ | ✅ |

Kasir tetap bisa melihat riwayat transaksi, membuka/mencetak ulang **struk**
satu transaksi, dan mengelola data produk; yang tidak diberikan adalah cetak
**laporan** (rekap omzet / nilai stok). Tombolnya tidak dibangun untuk kasir,
dan method cetaknya juga menolak kalau dipanggil dari peran kasir.

Tombol **Logout** di header (tersedia untuk kedua peran) menutup jendela lalu
memunculkan form login lagi, jadi pergantian kasir tidak perlu menutup
aplikasi. Nama kasir pada tab Kasir diisi otomatis dari akun yang login dan
kolomnya dikunci.

Di form login ada centang **Tampilkan sandi** untuk melihat sandi yang sedang
diketik (bawaan tetap tersamar; centang tidak tersimpan setelah dialog ditutup).

### Tab Data User (khusus owner)

- **+ Tambah Kasir** — membuat akun baru; peran selalu **kasir**. Aplikasi tidak
  punya jalan membuat owner kedua (akun owner hanya ditanam sekali oleh
  `Database` saat tabel masih kosong).
- **Ubah** — mengubah username/nama, dan mereset sandi kalau kolom sandi diisi
  (kosongkan kalau tidak diganti). Owner boleh mengubah akunnya sendiri.
- **Aktif / Nonaktif** — menonaktifkan kasir yang berhenti. Tiga penjagaan:
  akun sendiri tidak bisa dinonaktifkan, owner aktif terakhir tidak bisa
  dinonaktifkan, dan selalu lewat konfirmasi.
- Akun **tidak bisa dihapus** (tidak ada tombol Hapus): riwayat transaksi lama
  tetap butuh nama kasirnya.

Aturan isian akun: **username** 3-40 karakter, tanpa spasi, dan **tidak boleh
mengandung angka**; **nama lengkap** wajib, maksimal 80 karakter, dan **tidak
boleh mengandung angka** (angka non-Latin seperti ٠١٢ juga ditolak); **sandi**
minimal 6 karakter. Aturan ini diperiksa di form *dan* di `PenggunaDAO`, jadi
tidak bisa dilewati lewat jalur lain.

Kalau sandi owner lupa: hash tidak bisa dibalik. Reset dengan menghentikan
aplikasi lalu menjalankan `DELETE FROM pengguna WHERE peran = 'owner';` —
saat aplikasi dijalankan lagi, akun `owner/owner123` ditanam ulang. Sebaiknya
buat kasir baru dan simpan sandinya di tempat aman setelah itu.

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

## 5. Laporan PDF (JasperReports)

Selain struk, aplikasi bisa membuat laporan PDF memakai **JasperReports 6.21.3**
(sudah tersedia di `lib/`), lewat dua tombol di GUI:

| Tombol | Letak | Isi laporan |
|---|---|---|
| **Cetak Laporan PDF** | tab Riwayat | daftar transaksi + jumlah transaksi & TOTAL OMZET, sesuai rentang tanggal di filter |
| **Cetak Laporan Stok** | tab Data Produk | daftar 140 produk + total stok & total nilai stok (harga beli dan harga jual) |

Hasilnya disimpan sebagai `laporan/laporan-penjualan.pdf` dan
`laporan/laporan-stok.pdf`; lokasinya ditampilkan lewat kotak pesan.

Tanpa membuka GUI (mis. untuk menguji):

```bash
java -cp "lib/*:out" minimarket.report.Laporan 30      # 30 hari terakhir
```

Template laporan ada di `laporan/*.jrxml` (JasperReports XML) dan dikompilasi
otomatis saat aplikasi dijalankan - tidak perlu Jaspersoft Studio. Ubah tata
letak cukup dengan menyunting `.jrxml` tersebut. Kode pembuatnya:
`src/minimarket/report/Laporan.java`.

---

## 6. Menjalankan uji

Semua uji memakai kelas biasa dengan `main`, tanpa JUnit.

```bash
# kompilasi dulu
./build.sh
javac -d out -cp "lib/*:out" $(find test -name '*.java')

# uji alur transaksi (tanpa GUI) - exit 0 kalau lulus
java -cp "lib/*:out" uji.UjiAlur

# uji kasus tepi: stok minus, nominal raksasa, diskon, riwayat >500, qty 0
java -cp "lib/*:out" uji.UjiTepi

# uji jalur PDF (menulis struk/<no_struk>.pdf)
java -cp "lib/*:out" uji.UjiPdf

# uji CRUD data master produk (tambah/ubah/hapus, bersih-bersih sendiri)
java -cp "lib/*:out" uji.UjiCrud

# uji akun & login: hash sandi, role, akun nonaktif, larangan tambah owner
java -cp "lib/*:out" uji.UjiAkun
```

Catatan: `uji.UjiTepi` menulis data uji ke database yang sedang dipakai.
Jalankan di salinan DB kalau tidak ingin database asli terisi:

```bash
mkdir -p /tmp/coba/data && cp data/minimarket.mv.db /tmp/coba/data/
cd /tmp/coba && java -cp "/path/ke/java-minimarket/lib/h2-2.3.232.jar:/path/ke/java-minimarket/out" uji.UjiTepi
```

Isi data contoh (30 transaksi dalam 14 hari terakhir) untuk demo:

```bash
java -cp "lib/*:out" uji.DemoData
```

---

## 7. Struktur folder

```
build.sh                 kompilasi ke out/
jalankan.sh              jalankan aplikasi
src/minimarket/
  Main.java              titik masuk (Nimbus LAF + Theme)
  db/DbConfig.java       konfigurasi koneksi (H2/MySQL/MariaDB/PostgreSQL)
  db/Sql.java            SEMUA perintah SQL + penanganan eror database
  db/Database.java       koneksi, skema, impor dataset
  model/                 Produk, ItemKeranjang, Transaksi
  dao/                   ProdukDAO, TransaksiDAO (simpan atomik + potong stok)
  ui/                    MainFrame, KasirPanel, RiwayatPanel, ProdukPanel,
                         ProdukDialog (form CRUD produk), StrukDialog,
                         Theme, PanelGulir
  util/                  Rupiah, Hitung, Struk (layout 40 kolom),
                         StrukPdf (PDF manual), StrukPrinter
  report/Laporan.java    laporan PDF via JasperReports
test/uji/                UjiAlur, UjiTepi, UjiCrud, UjiPdf, UjiDialog,
                         DemoData, UjiTangkap, UjiUkuran
dataset/produk.csv       140 produk (kode, nama, kategori, satuan, harga, stok)
scripts/ambil_dataset.py generator dataset (Open Food Facts)
laporan/                 template .jrxml + hasil laporan PDF
db.properties.example    contoh konfigurasi DB (salin jadi db.properties)
docs/                    laporan.docx + laporan.pdf
lib/                     driver H2/MariaDB/MySQL + pustaka JasperReports
data/                    database H2 (dibuat otomatis, tidak masuk repo)
struk/                   hasil struk PDF/TXT (tidak masuk repo)
```

---

## 8. Database

Aplikasi mendukung dua jenis backend, dan pilihannya **otomatis** lewat berkas
`db.properties` (berkas ini tidak ikut repo karena berisi password):

| Isi direktori kerja | Backend yang dipakai |
|---|---|
| hanya repo hasil clone (tanpa `db.properties`) | **H2** - database satu berkas `data/minimarket.mv.db`, tanpa server |
| ada `db.properties` | sesuai isi `db.properties` (MariaDB/MySQL/PostgreSQL) |

Karena itu orang yang baru clone tetap bisa langsung menjalankan aplikasi tanpa
memasang database apa pun. Untuk memakai MariaDB/MySQL, ikuti 8b.

### 8a. Tanpa konfigurasi - H2 (paling cepat)

```bash
./build.sh && ./jalankan.sh
```

- URL: `jdbc:h2:./data/minimarket;AUTO_SERVER=TRUE`
- User: `sa`, password kosong (khusus aplikasi lokal, bukan untuk produksi)
- Berkas: `data/minimarket.mv.db` (dibuat otomatis, tidak masuk repo)

### 8b. Menyambung ke MariaDB / MySQL (dari clone baru)

1. Pasang server database.
   - Fedora: `sudo dnf install mariadb-server && sudo systemctl enable --now mariadb`
   - Debian/Ubuntu: `sudo apt install mariadb-server`
2. Buat database dan user aplikasi (sekali saja, sebagai admin):

   ```sql
   CREATE DATABASE minimarket CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
   CREATE USER 'minimarket'@'localhost' IDENTIFIED BY 'ubah-saya';
   GRANT ALL PRIVILEGES ON minimarket.* TO 'minimarket'@'localhost';
   FLUSH PRIVILEGES;
   ```

3. Salin contoh konfigurasi, lalu isi password yang tadi dipilih:

   ```bash
   cp db.properties.example db.properties
   ```

   ```properties
   db.dialect  = mariadb
   db.driver   = org.mariadb.jdbc.Driver
   db.url      = jdbc:mariadb://127.0.0.1:3306/minimarket
   db.user     = minimarket
   db.password = ubah-saya
   ```

   Untuk MySQL asli, ganti tiga baris itu menjadi:

   ```properties
   db.dialect  = mysql
   db.driver   = com.mysql.cj.jdbc.Driver
   db.url      = jdbc:mysql://127.0.0.1:3306/minimarket?useSSL=false&serverTimezone=Asia/Jakarta
   ```

4. Driver sudah ada di repo (`lib/mariadb-java-client-3.5.3.jar`,
   `lib/mysql-connector-j-9.1.0.jar`) - tidak perlu unduh apa pun.
5. Jalankan aplikasi: `./build.sh && ./jalankan.sh`.
   Tabel dan 140 produk dibuat otomatis pada run pertama.
6. Pastikan benar tersambung:

   ```bash
   mysql -u minimarket -p -h 127.0.0.1 minimarket -e "SELECT COUNT(*) FROM produk;"
   # harus keluar 140
   ```

Tanpa `db.properties` pun masih bisa memaksa lewat system property:

```bash
java -Ddb.url="jdbc:mariadb://127.0.0.1:3306/minimarket" \
     -Ddb.user=minimarket -Ddb.password=ubah-saya \
     -cp "lib/*:out" minimarket.Main
```

`db.dialect` yang dikenal: `h2`, `mariadb`, `mysql`, `postgresql` - kalau
dikosongkan, dialek ditebak otomatis dari awalan URL.

### 8c. Tabel

- `produk(id PK otomatis, kode UNIQUE, nama, kategori, satuan, harga_beli, harga_jual, stok)`
- `transaksi(id PK, no_struk UNIQUE, waktu, kasir, metode_bayar, subtotal, diskon, total, bayar, kembali)`
- `transaksi_detail(id PK, transaksi_id FK, kode, nama, harga, qty, subtotal)`
- `pengguna(id PK, username UNIQUE, nama, peran, sandi_hash, aktif, dibuat)` — akun login; `peran` = `owner`/`kasir`, sandi disimpan sebagai hash PBKDF2

Header + detail + potong stok disimpan dalam satu transaksi database; kalau
salah satu gagal, semuanya di-rollback.

**Kode produk dibuat sistem, bukan diketik.** Kolom `id` adalah nomor urut
otomatis dari database (kunci utama). Saat menambah produk, form tidak meminta
kode: baris disisipkan dulu, database menerbitkan `id`, lalu aplikasi menulis
kode final dari nomor itu - `P0001`, `P0002`, dan seterusnya. Produk yang sudah
ada tetap memakai kodenya yang lama (mis. barcode 13 digit).

Migrasi tabel produk lama (yang masih memakai `kode` sebagai kunci utama)
dijalankan otomatis saat aplikasi dibuka: `Database.migrasiProdukId()` mengecek
`information_schema.columns`, dan kalau kolom `id` belum ada menjalankan
`ALTER TABLE` sesuai dialek (`Sql.MIGRASI_PRODUK_MYSQL` / `_H2` / `_PG`).
Jadi cukup buka aplikasi sekali - tidak perlu menjalankan SQL manual.

Kolom **kategori** dan **satuan** di form berupa dropdown berisi nilai yang
sudah ada di tabel produk (`SELECT DISTINCT kategori/satuan ...`), jadi datanya
konsisten dan tidak perlu mengetik. Pilihan "(tanpa kategori)"/"(tanpa satuan)"
menyimpan kolom kosong.

### 8d. Melihat isi database tanpa aplikasi

H2:

```bash
java -cp "lib/*" org.h2.tools.Shell -url "jdbc:h2:./data/minimarket;AUTO_SERVER=TRUE" \
  -user sa -password "" -sql "SELECT no_struk, waktu, total FROM transaksi ORDER BY id DESC LIMIT 10"
```

MariaDB/MySQL:

```bash
mysql -u minimarket -p -h 127.0.0.1 minimarket \
  -e "SELECT no_struk, waktu, total FROM transaksi ORDER BY id DESC LIMIT 10"
```

Mulai dari database H2 kosong: hentikan aplikasi, hapus `data/`, jalankan lagi
(dataset diimpor ulang otomatis). Untuk MariaDB, hapus isi database
(`DROP DATABASE minimarket;` lalu buat ulang) dengan langkah 8b nomor 2.

---

## 9. Dataset

140 produk, 10 kategori. Nama produk berasal dari Open Food Facts (ODbL) untuk
barang pangan Indonesia; 12 barang non-pangan ditambahkan manual. Harga beli,
harga jual, dan stok adalah angka simulasi deterministik - bukan harga toko
nyata. Regenerasi (butuh internet): `python3 scripts/ambil_dataset.py`.

---

## 10. Kalau ada masalah

| Gejala | Penyebab & solusi |
|---|---|
| `./build.sh: Permission denied` | `chmod +x build.sh jalankan.sh` |
| `Belum dikompilasi` | jalankan `./build.sh` dulu |
| `javac: command not found` | yang terpasang JRE saja; pasang JDK 17+ |
| `Driver H2 tidak ada` | `lib/h2-2.3.232.jar` hilang; clone ulang repo |
| Aplikasi jalan tapi daftar produk kosong | `dataset/produk.csv` tidak ada, atau DB rusak: hapus `data/` lalu jalankan ulang |
| `Database may be already in use` | aplikasi masih terbuka di proses lain; tutup dulu |
| Tampilan huruf beda dari screenshot | normal, aplikasi memakai font sistem (fallback) |
| `Gagal membuat laporan: Template laporan tidak ada` | jalankan aplikasi dari folder repo (folder `laporan/` harus ada di direktori kerja) |
| Laporan PDF kosong / tanpa baris | tidak ada transaksi pada rentang tanggal; lebarkan filter tanggal di tab Riwayat |
| `Communications link failure` / `Connection refused` | server database belum jalan, atau `db.url` di db.properties salah |

---

## 11. Lisensi & kredit

Kode aplikasi: bebas dipakai untuk belajar. Dataset nama produk dari
[Open Food Facts](https://world.openfoodfacts.org) (lisensi ODbL).
Laporan lengkap: `docs/laporan.docx` / `docs/laporan.pdf`.
