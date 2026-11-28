#!/usr/bin/env python3
"""Bangun laporan biasa (bukan akademik) untuk program Java minimarket.

Jalankan: /home/Bram/agent-lab/venv-docx/bin/python docs/build_laporan.py
Hasil: docs/laporan.docx  (PDF opsional lewat soffice)
"""
from pathlib import Path

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.shared import Cm, Pt, RGBColor

HERE = Path(__file__).resolve().parent
HIJAU = RGBColor(0x1F, 0x6F, 0x3C)
ABU = RGBColor(0x44, 0x44, 0x44)


def dasar(doc: Document) -> None:
    st = doc.styles["Normal"]
    st.font.name = "Calibri"
    st.font.size = Pt(11)
    st.paragraph_format.space_after = Pt(6)
    st.paragraph_format.line_spacing = 1.15
    for sec in doc.sections:
        sec.top_margin = Cm(2.2)
        sec.bottom_margin = Cm(2.2)
        sec.left_margin = Cm(2.4)
        sec.right_margin = Cm(2.2)


def judul(doc, teks, level=1):
    h = doc.add_heading(teks, level=level)
    for r in h.runs:
        r.font.color.rgb = HIJAU
        r.font.name = "Calibri"
    h.paragraph_format.space_before = Pt(14)
    h.paragraph_format.space_after = Pt(6)
    return h


def para(doc, teks, tebal=False, miring=False):
    p = doc.add_paragraph()
    r = p.add_run(teks)
    r.bold = tebal
    r.italic = miring
    return p


def bulet(doc, teks):
    p = doc.add_paragraph(teks, style="List Bullet")
    p.paragraph_format.space_after = Pt(2)
    return p


def tabel(doc, header, baris, lebar=None):
    t = doc.add_table(rows=1, cols=len(header))
    t.style = "Light Grid Accent 1"
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    for i, h in enumerate(header):
        sel = t.rows[0].cells[i]
        sel.text = ""
        r = sel.paragraphs[0].add_run(h)
        r.bold = True
        r.font.size = Pt(10)
    for b in baris:
        cells = t.add_row().cells
        for i, v in enumerate(b):
            cells[i].text = ""
            r = cells[i].paragraphs[0].add_run(str(v))
            r.font.size = Pt(10)
    if lebar:
        for row in t.rows:
            for i, w in enumerate(lebar):
                row.cells[i].width = Cm(w)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)
    return t


def kode(doc, teks):
    p = doc.add_paragraph()
    p.paragraph_format.left_indent = Cm(0.6)
    p.paragraph_format.space_after = Pt(8)
    r = p.add_run(teks)
    r.font.name = "Consolas"
    r.font.size = Pt(9.5)
    r.font.color.rgb = ABU
    return p


def bangun() -> Path:
    doc = Document()
    dasar(doc)

    # ---- Sampul ringkas ----
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("TOKO KITA")
    r.bold = True
    r.font.size = Pt(26)
    r.font.color.rgb = HIJAU

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("Aplikasi Kasir Minimarket Berbasis Java GUI")
    r.font.size = Pt(14)

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("Laporan pembuatan program\n18 November 2026")
    r.font.size = Pt(11)
    r.font.color.rgb = ABU
    doc.add_paragraph()

    # ---- 1 ----
    judul(doc, "1. Ringkasan")
    para(doc, "Program yang dibuat adalah aplikasi desktop kasir minimarket bernama "
              "TOKO KITA. Aplikasi punya form input transaksi, menampilkan struk "
              "belanja, menyimpan transaksi ke database, dan menampilkan riwayat "
              "transaksi yang sudah tersimpan.")
    para(doc, "Teknologi: Java Swing untuk antarmuka, JDBC dengan database H2 "
              "embedded untuk penyimpanan, dan dataset 140 produk sebagai isi awal "
              "tabel produk. Aplikasi berjalan tanpa server database dan tanpa "
              "Maven/Gradle - cukup JDK dan satu berkas jar driver H2.")

    # ---- 2 ----
    judul(doc, "2. Fitur")
    tabel(doc,
          ["Fitur", "Keterangan"],
          [
              ["Form input transaksi", "Cari barang lewat kode atau nama, masukkan ke keranjang, "
                                       "atur jumlah (+1 / -1 / hapus), pilih metode bayar "
                                       "(TUNAI / QRIS / DEBIT), isi uang diterima dengan bantuan "
                                       "tombol cepat (Uang pas, 50rb, 100rb)."],
              ["Diskon member", "Centang \"Member\" memberi diskon 5% dari subtotal, dibulatkan ke "
                                "ratusan rupiah."],
              ["Struk", "Struk teks 40 kolom (printer thermal 58 mm) berisi header toko, nomor "
                        "struk, waktu, kasir, daftar item, subtotal, total, bayar, dan kembalian. "
                        "Bisa dicetak langsung ke printer atau disimpan sebagai berkas .txt."],
              ["Database", "Setiap transaksi disimpan ke tabel transaksi dan transaksi_detail, "
                           "sekaligus memotong stok produk dalam satu transaksi database. Kalau "
                           "ada langkah gagal, seluruh penyimpanan dibatalkan."],
              ["Riwayat transaksi", "Daftar transaksi dengan filter rentang tanggal dan pencarian "
                                    "nomor struk atau nama kasir. Menampilkan ringkasan jumlah "
                                    "transaksi dan total omzet. Klik dua kali satu baris untuk "
                                    "membuka dan mencetak ulang struk."],
              ["Data produk", "Tabel 140 produk dengan pencarian kode/nama dan informasi total stok."],
          ],
          lebar=[4.0, 11.6])

    # ---- 3 ----
    judul(doc, "3. Cara Menjalankan")
    para(doc, "Prasyarat: JDK 17 atau lebih baru (diuji pada OpenJDK 25.0.3 di Fedora). "
              "Tidak perlu memasang database.")
    kode(doc,
         "cd java-minimarket\n"
         "./build.sh      # kompilasi sumber ke folder out/\n"
         "./jalankan.sh   # buka aplikasi")
    para(doc, "Kalau database masih kosong, aplikasi otomatis mengimpor dataset/produk.csv "
              "saat pertama kali dijalankan. Untuk mengisi 30 transaksi contoh (14 hari "
              "terakhir) supaya tab riwayat langsung berisi data:")
    kode(doc, "java -cp lib/h2-2.3.232.jar:out uji.DemoData")
    para(doc, "Uji alur tanpa GUI:")
    kode(doc, "java -cp lib/h2-2.3.232.jar:out uji.UjiAlur")

    # ---- 4 ----
    judul(doc, "4. Struktur Program")
    tabel(doc,
          ["Berkas / folder", "Isi"],
          [
              ["src/minimarket/Main.java", "Titik masuk: memasang look-and-feel Nimbus, tema warna, "
                                           "menyiapkan database, lalu membuka jendela utama."],
              ["db/Database.java", "URL koneksi H2, pembuatan skema (3 tabel + 1 indeks), dan impor "
                                   "dataset CSV saat tabel produk kosong."],
              ["model/", "Produk (record), ItemKeranjang (barang + qty + subtotal), Transaksi "
                         "(header transaksi, rincian ItemStruk, jumlah item dan qty)."],
              ["dao/ProdukDAO.java", "Cari produk per kode / nama, ambil semua produk, potong stok."],
              ["dao/TransaksiDAO.java", "Nomor struk baru, simpan transaksi atomik, baca riwayat "
                                        "dengan filter, baca detail transaksi."],
              ["ui/MainFrame.java", "Jendela utama: header toko + jam berjalan, tiga tab."],
              ["ui/KasirPanel.java", "Form transaksi dan panel ringkasan pembayaran."],
              ["ui/RiwayatPanel.java", "Tabel riwayat, filter tanggal, pencarian, ringkasan omzet."],
              ["ui/ProdukPanel.java", "Tabel produk dan pencarian."],
              ["ui/StrukDialog.java", "Dialog struk dengan tombol Simpan .txt, Cetak, Tutup."],
              ["ui/Theme.java, PanelGulir.java", "Warna, font, tombol seragam; panel yang lebarnya "
                                                 "mengikuti viewport scroll."],
              ["util/Rupiah.java", "Format angka rupiah (Locale id-ID) dan parser input uang."],
              ["util/Struk.java", "Penyusun teks struk lebar 40 karakter, rata tengah dan rata kanan."],
              ["util/StrukPrinter.java", "Kirim struk ke PrinterJob atau simpan sebagai .txt."],
              ["dataset/produk.csv", "140 produk: kode, nama, kategori, satuan, harga beli, harga "
                                     "jual, stok."],
              ["scripts/ambil_dataset.py", "Pembuat dataset dari Open Food Facts."],
              ["test/uji/", "UjiAlur (uji alur tanpa GUI), DemoData (30 transaksi contoh), "
                            "UjiTangkap (tangkapan layar tiap tab)."],
          ],
          lebar=[5.0, 10.6])
    para(doc, "Jumlah berkas sumber: 17 berkas di src/ (menghasilkan 25 berkas .class karena "
              "adanya kelas dalam), ditambah 3 kelas uji di test/uji/.")

    # ---- 5 ----
    judul(doc, "5. Database")
    para(doc, "Database memakai H2 versi 2.3.232 dalam mode embedded, tersimpan sebagai berkas "
              "data/minimarket.mv.db. Konfigurasi koneksi:")
    kode(doc, "jdbc:h2:./data/minimarket;AUTO_SERVER=TRUE   (user: sa, tanpa password)")
    para(doc, "Skema yang dibuat otomatis saat program pertama kali jalan:")
    tabel(doc,
          ["Tabel", "Kolom"],
          [
              ["produk", "kode (PK), nama, kategori, satuan, harga_beli, harga_jual, stok"],
              ["transaksi", "id (PK), no_struk (unik), waktu, kasir, metode_bayar, subtotal, "
                            "diskon, total, bayar, kembali"],
              ["transaksi_detail", "id (PK), transaksi_id (FK ke transaksi, cascade delete), kode, "
                                   "nama, harga, qty, subtotal"],
          ],
          lebar=[4.0, 11.6])
    para(doc, "Ada indeks idx_trx_waktu pada kolom waktu supaya filter tanggal tetap cepat. "
              "Penyimpanan transaksi memakai satu koneksi dengan autocommit dimatikan: insert "
              "header, insert semua detail secara batch, potong stok tiap barang, lalu commit. "
              "Bila salah satu langkah melempar SQLException, seluruh perubahan di-rollback "
              "sehingga tidak ada transaksi setengah jadi atau stok yang terpotong tanpa struk.")
    para(doc, "Karena memakai JDBC standar, database bisa dipindah ke MySQL atau PostgreSQL "
              "hanya dengan mengganti URL koneksi dan driver.")

    # ---- 6 ----
    judul(doc, "6. Dataset Produk")
    para(doc, "Dataset berisi 140 produk dalam 10 kategori. Nama produk pangan diambil dari "
              "Open Food Facts (lisensi ODbL) untuk produk yang beredar di Indonesia, lalu "
              "dibersihkan dan dipetakan ke kategori toko. Karena Open Food Facts hanya memuat "
              "bahan pangan, 12 barang non-pangan (sabun, sampo, deterjen, pasta gigi, tisu, "
              "popok, pembersih lantai) ditambahkan manual dengan kategori KEBERSIHAN.")
    tabel(doc,
          ["Kategori", "Jumlah", "Kategori", "Jumlah"],
          [
              ["MINUMAN", "42", "GULA", "4"],
              ["MAKANAN RINGAN", "37", "MINYAK", "4"],
              ["MAKANAN INSTAN", "21", "BERAS", "3"],
              ["BUMBU", "13", "TEPUNG", "3"],
              ["KEBERSIHAN", "12", "SEMBAKO", "1"],
          ],
          lebar=[4.6, 3.0, 4.6, 3.0])
    para(doc, "Total stok awal 14.711 pcs (menjadi 14.568 pcs setelah 30 transaksi contoh). "
              "Rentang harga jual Rp 2.300 sampai Rp 145.000. Harga beli, harga jual, dan stok "
              "merupakan angka simulasi yang dibangkitkan secara deterministik, bukan harga toko "
              "nyata - yang diambil dari sumber publik hanyalah nama dan kategori produk.")
    para(doc, "Pembuatan ulang dataset (butuh internet):")
    kode(doc, "python3 scripts/ambil_dataset.py")

    # ---- 7 ----
    judul(doc, "7. Alur Pemakaian")
    for t in [
        "Kasir mengisi nama kasir, lalu mengetik kode barang atau potongan nama pada kolom cari "
        "dan menekan Tambah. Barang masuk ke keranjang.",
        "Jumlah barang diatur lewat tombol +1 / -1, atau baris dihapus dengan Hapus Item. "
        "Tombol Kosongkan mengosongkan seluruh keranjang.",
        "Kalau pembeli member, centang Member (diskon 5%). Panel kanan langsung menampilkan "
        "subtotal, diskon, total, dan kembalian.",
        "Metode bayar dipilih: TUNAI, QRIS, atau DEBIT. Untuk QRIS dan DEBIT, jumlah bayar "
        "otomatis disamakan dengan total.",
        "Tombol BAYAR & CETAK STRUK memvalidasi uang diterima (tidak boleh kurang dari total), "
        "menyimpan transaksi ke database, memotong stok, lalu membuka dialog struk.",
        "Di dialog struk, struk bisa dicetak ke printer thermal atau disimpan sebagai .txt. "
        "Setelah dialog ditutup, keranjang dikosongkan dan siap untuk transaksi berikutnya.",
        "Transaksi yang sudah tersimpan muncul di tab Riwayat Transaksi. Filter tanggal dan "
        "kolom cari membantu menelusuri transaksi lama; klik dua kali untuk mencetak ulang struk.",
    ]:
        bulet(doc, t)

    # ---- 8 ----
    judul(doc, "8. Pengujian")
    para(doc, "Pengujian dilakukan dengan dua cara: uji alur tanpa antarmuka (uji.UjiAlur) dan "
              "pemeriksaan tampilan tiap tab secara manual pada aplikasi yang berjalan.")
    tabel(doc,
          ["Yang diuji", "Hasil"],
          [
              ["Kompilasi seluruh sumber", "Berhasil, 17 berkas sumber menjadi 25 berkas .class "
                                           "(termasuk kelas dalam) tanpa error."],
              ["Impor dataset ke database", "140 produk masuk ke tabel produk."],
              ["Simpan transaksi", "Transaksi tersimpan dengan id otomatis, nomor struk unik, "
                                   "2 baris detail."],
              ["Potong stok", "Stok barang berkurang sesuai qty yang dibeli."],
              ["Baca riwayat", "Transaksi yang baru disimpan langsung muncul pada pencarian nomor struk."],
              ["Susun struk", "Semua baris <= 40 karakter, nominal rata kanan konsisten."],
              ["Uang bayar kurang", "Ditolak dengan pesan \"Uang bayar kurang dari total\"."],
              ["Keranjang kosong", "Ditolak, tidak ada transaksi tanpa item yang tersimpan."],
              ["Data contoh", "30 transaksi pada 5-18 November 2026, total omzet Rp 2.037.200."],
          ],
          lebar=[5.2, 10.4])
    para(doc, "Pengujian tampilan memastikan ketiga tab tampil utuh pada jendela 1180x760: "
              "form kasir beserta tombol BAYAR & CETAK STRUK terlihat tanpa terpotong, tabel "
              "riwayat berisi 30 baris dengan kolom item berbentuk \"N item / M pcs\", dan "
              "dialog struk menampilkan teks struk lengkap dengan tombol Simpan .txt, Cetak, "
              "dan Tutup.")

    # ---- 9 ----
    judul(doc, "9. Batasan dan Rencana Pengembangan")
    for t in [
        "Program berjalan lokal dengan satu pengguna; belum ada login, hak akses, atau multi-kasir "
        "yang benar-benar terpisah.",
        "Database H2 embedded dipilih agar mudah dijalankan tanpa instalasi. Untuk pemakaian "
        "banyak komputer, perlu pindah ke MySQL/PostgreSQL dengan server.",
        "Belum ada modul pembelian (barang masuk), laporan laba, dan cetak laporan periodik; "
        "saat ini laporan hanya ringkasan omzet pada tab riwayat.",
        "Harga dan stok pada dataset adalah simulasi, sehingga laporan penjualan hanya berlaku "
        "untuk data contoh.",
        "Struk memakai teks 40 kolom untuk printer thermal 58 mm; printer 80 mm perlu penyesuaian "
        "konstanta lebar.",
    ]:
        bulet(doc, t)

    doc.add_paragraph()
    p = doc.add_paragraph()
    r = p.add_run("Berkas program: /home/Bram/agent-lab/workspace/01-proyek/java-minimarket")
    r.font.size = Pt(9.5)
    r.font.color.rgb = ABU

    out = HERE / "laporan.docx"
    doc.save(out)
    return out


if __name__ == "__main__":
    hasil = bangun()
    print("docx:", hasil, hasil.stat().st_size, "byte")
