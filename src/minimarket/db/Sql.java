package minimarket.db;

import java.sql.SQLException;

/**
 * Pusat semua SQL aplikasi + penanganan eror database.
 *
 * Berkas ini SENGAJA dipisah supaya query tidak tersebar di banyak DAO:
 *
 *   1. BAGIAN QUERY  - seluruh perintah SQL (DDL, DML, SELECT) sebagai
 *                      konstanta teks. DAO cukup memanggil konstanta ini.
 *   2. BAGIAN EROR   - di bawahnya: penerjemah SQLException menjadi pesan
 *                      ramah berbahasa Indonesia untuk ditampilkan ke kasir.
 *
 * Catatan: semua nilai dinamis tetap lewat PreparedStatement (?), konstanta
 * di sini hanya kerangka perintah - tidak ada nilai yang ditempel ke SQL.
 */
public final class Sql {

    private Sql() {
    }

    // =====================================================================
    // ============================ QUERY ==================================
    // =====================================================================

    // ---- DDL: skema tabel (kompatibel H2, MySQL, PostgreSQL) ----

    public static final String DDL_PRODUK = """
        CREATE TABLE IF NOT EXISTS produk (
            kode       VARCHAR(20) PRIMARY KEY,
            nama       VARCHAR(120) NOT NULL,
            kategori   VARCHAR(40),
            satuan     VARCHAR(20),
            harga_beli INT NOT NULL DEFAULT 0,
            harga_jual INT NOT NULL,
            stok       INT NOT NULL DEFAULT 0
        )
        """;

    public static final String DDL_TRANSAKSI = """
        CREATE TABLE IF NOT EXISTS transaksi (
            id          BIGINT AUTO_INCREMENT PRIMARY KEY,
            no_struk    VARCHAR(30) NOT NULL UNIQUE,
            waktu       TIMESTAMP NOT NULL,
            kasir       VARCHAR(40),
            metode_bayar VARCHAR(20),
            subtotal    INT NOT NULL,
            diskon      INT NOT NULL DEFAULT 0,
            total       INT NOT NULL,
            bayar       INT NOT NULL,
            kembali     INT NOT NULL
        )
        """;

    public static final String DDL_TRANSAKSI_DETAIL = """
        CREATE TABLE IF NOT EXISTS transaksi_detail (
            id           BIGINT AUTO_INCREMENT PRIMARY KEY,
            transaksi_id BIGINT NOT NULL,
            kode         VARCHAR(20),
            nama         VARCHAR(120) NOT NULL,
            harga        INT NOT NULL,
            qty          INT NOT NULL,
            subtotal     INT NOT NULL,
            CONSTRAINT fk_detail_trx FOREIGN KEY (transaksi_id)
                REFERENCES transaksi(id) ON DELETE CASCADE
        )
        """;

    /** Indeks pencarian riwayat, bentuk yang mendukung "IF NOT EXISTS" (H2, PostgreSQL). */
    public static final String DDL_INDEKS_WAKTU_IF_NOT_EXISTS =
            "CREATE INDEX IF NOT EXISTS idx_trx_waktu ON transaksi(waktu)";

    /** Indeks pencarian riwayat, bentuk polos (MySQL - tak ada IF NOT EXISTS). */
    public static final String DDL_INDEKS_WAKTU =
            "CREATE INDEX idx_trx_waktu ON transaksi(waktu)";

    // ---- DML: impor dataset produk ----

    public static final String HITUNG_PRODUK = "SELECT COUNT(*) FROM produk";

    public static final String IMPOR_PRODUK = """
        INSERT INTO produk (kode, nama, kategori, satuan, harga_beli, harga_jual, stok)
        VALUES (?,?,?,?,?,?,?)
        """;

    // ---- DML: tabel produk ----

    /** Daftar kolom produk, dipakai berulang di SELECT supaya konsisten. */
    public static final String PRODUK_KOLOM =
            "kode, nama, kategori, satuan, harga_beli, harga_jual, stok";

    public static final String PRODUK_CARI_KODE =
            "SELECT " + PRODUK_KOLOM + " FROM produk WHERE kode = ?";

    public static final String PRODUK_CARI_NAMA =
            "SELECT " + PRODUK_KOLOM + " FROM produk WHERE LOWER(nama) LIKE ? ORDER BY nama LIMIT ?";

    public static final String PRODUK_SEMUA =
            "SELECT " + PRODUK_KOLOM + " FROM produk ORDER BY kategori, nama";

    public static final String PRODUK_KURANGI_STOK =
            "UPDATE produk SET stok = stok - ? WHERE kode = ? AND stok >= ?";

    // ---- DML: CRUD data master produk (dipakai ProdukPanel/ProdukDialog) ----

    /** Tambah produk baru. Kode harus unik (kalau kembar -> pelanggaran kunci utama). */
    public static final String PRODUK_TAMBAH = """
        INSERT INTO produk (kode, nama, kategori, satuan, harga_beli, harga_jual, stok)
        VALUES (?,?,?,?,?,?,?)
        """;

    /**
     * Ubah data produk berdasarkan kode. Kode sendiri tidak diubah (dipakai
     * sebagai kunci pencarian), jadi kolom kode tidak ikut di-SET.
     */
    public static final String PRODUK_UBAH = """
        UPDATE produk
           SET nama = ?, kategori = ?, satuan = ?, harga_beli = ?, harga_jual = ?, stok = ?
         WHERE kode = ?
        """;

    /**
     * Hapus produk berdasarkan kode. Aman terhadap riwayat: tabel
     * transaksi_detail menyimpan salinan kode/nama/harga, bukan foreign key ke
     * produk, sehingga struk lama tetap utuh walau produknya dihapus.
     */
    public static final String PRODUK_HAPUS = "DELETE FROM produk WHERE kode = ?";

    // ---- DML: tabel transaksi ----

    public static final String TRX_SIMPAN = """
        INSERT INTO transaksi
            (no_struk, waktu, kasir, metode_bayar, subtotal, diskon, total, bayar, kembali)
        VALUES (?,?,?,?,?,?,?,?,?)
        """;

    public static final String TRX_DETAIL_SIMPAN =
            "INSERT INTO transaksi_detail (transaksi_id, kode, nama, harga, qty, subtotal) "
            + "VALUES (?,?,?,?,?,?)";

    /** Daftar kolom transaksi yang dipakai di SELECT. */
    public static final String TRX_KOLOM =
            "id, no_struk, waktu, kasir, metode_bayar, subtotal, diskon, total, bayar, kembali";

    /** Kerangka riwayat; klausa filter ditambahkan dinamis oleh DAO. */
    public static final String TRX_RIWAYAT_DASAR = """
        SELECT t.id, t.no_struk, t.waktu, t.kasir, t.metode_bayar, t.subtotal, t.diskon,
               t.total, t.bayar, t.kembali,
               (SELECT COUNT(*) FROM transaksi_detail d WHERE d.transaksi_id = t.id) AS jml_item,
               (SELECT COALESCE(SUM(d.qty),0) FROM transaksi_detail d WHERE d.transaksi_id = t.id) AS jml_qty
        FROM transaksi t WHERE 1 = 1
        """;

    public static final String TRX_RIWAYAT_FILTER_DARI = " AND t.waktu >= ?";
    public static final String TRX_RIWAYAT_FILTER_SAMPAI = " AND t.waktu < ?";
    public static final String TRX_RIWAYAT_FILTER_CARI =
            " AND (LOWER(t.no_struk) LIKE ? OR LOWER(t.kasir) LIKE ?)";
    public static final String TRX_RIWAYAT_URUT = " ORDER BY t.waktu DESC, t.id DESC";

    public static final String TRX_DETAIL_BY_ID =
            "SELECT " + TRX_KOLOM + " FROM transaksi WHERE id = ?";

    public static final String TRX_ITEM_BY_ID =
            "SELECT kode, nama, harga, qty, subtotal FROM transaksi_detail "
            + "WHERE transaksi_id = ? ORDER BY id";

    public static final String TRX_HITUNG_NOMOR =
            "SELECT COUNT(*) FROM transaksi WHERE no_struk LIKE ?";

    // ---- DML khusus uji (test/uji) ----
    // Dipakai berkas uji untuk menyuntik/membersihkan baris percobaan; tetap
    // dikumpulkan di sini supaya tidak ada SQL mentah tersebar di luar Sql.java.

    /** Insert transaksi minimal (header saja) untuk keperluan uji. */
    public static final String UJI_TRX_INSERT =
            "INSERT INTO transaksi (no_struk, waktu, kasir, metode_bayar, subtotal, diskon,"
            + " total, bayar, kembali) VALUES (?,?,?,?,?,?,?,?,?)";

    /** Hapus transaksi berdasarkan nomor struk persis. */
    public static final String UJI_TRX_HAPUS_NOMOR =
            "DELETE FROM transaksi WHERE no_struk = ?";

    /** Hapus transaksi berdasarkan awalan nomor struk (bersih-bersih data uji). */
    public static final String UJI_TRX_HAPUS_AWALAN =
            "DELETE FROM transaksi WHERE no_struk LIKE ?";

    // =====================================================================
    // ========================= ERROR HANDLING ============================
    // =====================================================================
    //
    // Dipakai UI: error("Gagal menyimpan transaksi: " + Sql.pesanRamah(ex))
    // sehingga kasir membaca penyebab yang jelas, bukan stacktrace JDBC mentah.

    /**
     * Terjemahkan {@link SQLException} menjadi pesan singkat berbahasa Indonesia.
     * Mengembalikan pesan asli kalau kode/keadaan tidak dikenali (agar info
     * tidak hilang).
     */
    public static String pesanRamah(SQLException e) {
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        int kode = e.getErrorCode();
        String asli = e.getMessage() == null ? "" : e.getMessage();
        String cari = asli.toLowerCase();

        // Nomor indeks sudah ada saat menyiapkan skema - bukan kesalahan.
        if (kode == 1061) {
            return "Objek database sudah ada.";
        }
        // Pelanggaran keunikan / kunci utama (H2 23505, MySQL 1062, PostgreSQL 23505).
        if (state.equals("23505") || kode == 1062) {
            return "Data sudah ada (nomor struk atau kode produk kembar).";
        }
        // Pelanggaran foreign key.
        if (state.equals("23506") || kode == 1452) {
            return "Data terkait tidak ditemukan (rincian tanpa transaksi induk).";
        }
        // Hak akses.
        if (state.equals("28000") || kode == 1045) {
            return "Akses database ditolak - periksa user/password di db.properties.";
        }
        if (kode == 1049) {
            return "Database belum dibuat di server. Jalankan CREATE DATABASE dulu.";
        }
        // Tabel/kolom tak ada - biasanya skema belum disiapkan.
        if (state.startsWith("42") || kode == 1146 || kode == 42) {
            return "Tabel belum ada. Hapus folder data/ (H2) atau jalankan skema MySQL, lalu buka ulang.";
        }
        // Tidak bisa menyambung ke server database.
        if (cari.contains("connection refused") || cari.contains("communications link failure")
                || cari.contains("connect") && cari.contains("refused")) {
            return "Tidak bisa menyambung ke server database. Pastikan server hidup dan URL di db.properties benar.";
        }
        if (cari.contains("database may be already in use") || cari.contains("locked")) {
            return "Database sedang dipakai proses lain. Tutup aplikasi yang masih terbuka.";
        }
        // Waktu habis.
        if (cari.contains("timeout") || cari.contains("timed out")) {
            return "Koneksi database kehabisan waktu. Coba lagi.";
        }
        // Stok tidak cukup - dilempar sendiri oleh ProdukDAO, sudah berbahasa Indonesia.
        if (asli.startsWith("Stok tidak cukup")) {
            return asli;
        }
        // Tak dikenali: kembalikan apa adanya supaya detail teknis tidak hilang.
        return asli.isBlank() ? "Kesalahan database tak dikenal." : asli;
    }

    /**
     * Versi umum untuk menangani eror dari UI (I/O struk, PDF, dll.).
     * SQL diarahkan ke {@link #pesanRamah(SQLException)}, sisanya pakai pesan asli.
     */
    public static String pesanRamah(Throwable e) {
        if (e instanceof SQLException se) {
            return pesanRamah(se);
        }
        String m = e.getMessage();
        if (m == null || m.isBlank()) {
            return e.getClass().getSimpleName();
        }
        if (m.toLowerCase().contains("access denied")
                || m.toLowerCase().contains("permission denied")) {
            return "Tidak diizinkan menulis berkas. Periksa hak akses folder struk/.";
        }
        return m;
    }
}
