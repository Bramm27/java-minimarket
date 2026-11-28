# TOKO KITA - Aplikasi Kasir Minimarket (Java Swing + H2)

Aplikasi desktop kasir minimarket: input transaksi lewat form, cetak struk,
simpan ke database, dan tampilkan riwayat transaksi. Java Swing (GUI),
database H2 embedded, tanpa server terpisah.

## Kebutuhan

- JDK 17 atau lebih baru (diuji di OpenJDK 25.0.3, Fedora)
- Tidak perlu Maven/Gradle, tidak perlu instal database
- Driver H2 sudah disertakan: `lib/h2-2.3.232.jar`

## Cara menjalankan

```bash
cd java-minimarket
./build.sh          # kompilasi ke out/
./jalankan.sh       # buka aplikasi
```

Isi data contoh (30 transaksi dalam 14 hari terakhir) kalau database baru:

```bash
java -cp lib/h2-2.3.232.jar:out uji.DemoData
```

Uji alur tanpa GUI:

```bash
java -cp lib/h2-2.3.232.jar:out uji.UjiAlur
```

## Isi aplikasi

| Tab | Fungsi |
|---|---|
| Kasir | Cari barang (kode/nama), keranjang, diskon member 5%, uang bayar + tombol cepat, BAYAR & CETAK STRUK |
| Riwayat Transaksi | Filter tanggal + cari no. struk/kasir, total omzet & jumlah transaksi, klik 2x untuk lihat/cetak ulang struk |
| Data Produk | Daftar 140 produk, cari kode/nama, info total stok |

Struk lebar 40 karakter (printer thermal 58 mm). Bisa dicetak langsung atau
disimpan sebagai `.txt`.

## Struktur

```
src/minimarket/
  Main.java              titik masuk (Nimbus LAF + Theme)
  db/Database.java       koneksi H2, skema, impor dataset
  model/                 Produk, ItemKeranjang, Transaksi
  dao/                   ProdukDAO, TransaksiDAO (simpan atomik + potong stok)
  ui/                    MainFrame, KasirPanel, RiwayatPanel, ProdukPanel,
                         StrukDialog, Theme, PanelGulir
  util/                  Rupiah, Struk (layout 40 kolom), StrukPrinter
test/uji/                UjiAlur, DemoData, UjiTangkap
dataset/produk.csv       140 produk (kode, nama, kategori, satuan, harga, stok)
scripts/ambil_dataset.py generator dataset (Open Food Facts)
data/minimarket.mv.db    database H2
```

## Database

`jdbc:h2:./data/minimarket;AUTO_SERVER=TRUE`, user `sa`, tanpa password.

- `produk(kode PK, nama, kategori, satuan, harga_beli, harga_jual, stok)`
- `transaksi(id PK, no_struk UNIQUE, waktu, kasir, metode_bayar, subtotal, diskon, total, bayar, kembali)`
- `transaksi_detail(id PK, transaksi_id FK, kode, nama, harga, qty, subtotal)`

Header + detail + potong stok disimpan dalam satu transaksi database; kalau
salah satu gagal, semuanya di-rollback.

## Dataset

140 produk, 10 kategori. Nama produk diambil dari Open Food Facts
(ODbL) untuk barang pangan Indonesia; 12 barang non-pangan (kebersihan)
ditambahkan manual. Harga beli, harga jual, dan stok adalah angka simulasi
yang dibangkitkan deterministik - bukan harga toko nyata.

Regenerasi dataset (butuh internet):

```bash
python3 scripts/ambil_dataset.py
```

## Catatan

- Hapus `data/` untuk memulai database kosong; dataset diimpor ulang otomatis
  saat aplikasi pertama kali jalan.
- Laporan lengkap: `docs/laporan.docx` / `docs/laporan.pdf`
