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

    /**
     * Tabel produk dengan id otomatis.
     *
     * id   = nomor urut otomatis dari database (kunci utama). Dipakai sistem
     *        untuk membuat kode produk, jadi kasir tidak perlu mengetik kode.
     * kode = kode barang yang tampil di struk/laporan. Unik, tetapi TIDAK lagi
     *        kunci utama - karena itu bisa diisi belakangan setelah id terbit.
     */
    public static final String DDL_PRODUK = """
        CREATE TABLE IF NOT EXISTS produk (
            id         BIGINT AUTO_INCREMENT PRIMARY KEY,
            kode       VARCHAR(20) NOT NULL UNIQUE,
            nama       VARCHAR(120) NOT NULL,
            kategori   VARCHAR(40),
            satuan     VARCHAR(20),
            harga_beli INT NOT NULL DEFAULT 0,
            harga_jual INT NOT NULL,
            stok       INT NOT NULL DEFAULT 0
        )
        """;

    // ---- Migrasi: tabel produk lama (kode sebagai kunci utama) -> id otomatis ----

    /**
     * Cek apakah kolom id sudah ada. Dipakai sebelum migrasi supaya perintah
     * ALTER hanya dijalankan sekali. INFORMATION_SCHEMA ada di H2, MySQL,
     * MariaDB, dan PostgreSQL, jadi cara ini portabel.
     */
    public static final String PRODUK_ADA_KOLOM_ID = """
        SELECT COUNT(*) FROM information_schema.columns
         WHERE LOWER(table_name) = 'produk' AND LOWER(column_name) = 'id'
        """;

    /** Migrasi untuk MySQL/MariaDB: buang PK lama, pasang id otomatis, kode jadi unik. */
    public static final String[] MIGRASI_PRODUK_MYSQL = {
        "ALTER TABLE produk DROP PRIMARY KEY",
        "ALTER TABLE produk ADD COLUMN id BIGINT NOT NULL AUTO_INCREMENT FIRST,"
                + " ADD PRIMARY KEY (id)",
        "ALTER TABLE produk ADD UNIQUE KEY uk_produk_kode (kode)",
    };

    /** Migrasi untuk H2 (dipakai kalau berkas H2 lama masih memakai kode sebagai PK). */
    public static final String[] MIGRASI_PRODUK_H2 = {
        "ALTER TABLE produk DROP PRIMARY KEY",
        "ALTER TABLE produk ADD COLUMN id BIGINT AUTO_INCREMENT",
        "ALTER TABLE produk ADD PRIMARY KEY (id)",
        "ALTER TABLE produk ADD CONSTRAINT uk_produk_kode UNIQUE (kode)",
    };

    /** Migrasi untuk PostgreSQL (cabang opsional). */
    public static final String[] MIGRASI_PRODUK_PG = {
        "ALTER TABLE produk DROP CONSTRAINT produk_pkey",
        "ALTER TABLE produk ADD COLUMN id BIGSERIAL PRIMARY KEY",
        "ALTER TABLE produk ADD CONSTRAINT uk_produk_kode UNIQUE (kode)",
    };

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

    /**
     * Tambah produk baru. Kolom kode diisi nilai sementara oleh DAO (kode asli
     * baru bisa dibuat setelah database menerbitkan kolom id), lalu diperbarui
     * lewat {@link #PRODUK_SET_KODE}.
     */
    public static final String PRODUK_TAMBAH = """
        INSERT INTO produk (kode, nama, kategori, satuan, harga_beli, harga_jual, stok)
        VALUES (?,?,?,?,?,?,?)
        """;

    /**
     * Pasang kode produk final hasil bentukan sistem (mis. "P0142") berdasarkan
     * id yang baru diterbitkan database.
     */
    public static final String PRODUK_SET_KODE =
            "UPDATE produk SET kode = ? WHERE id = ?";

    /**
     * Daftar kategori yang SUDAH ADA di tabel produk, untuk mengisi dropdown
     * (jadi pengguna memilih, bukan mengetik). Kategori kosong tidak ikut.
     */
    public static final String PRODUK_KATEGORI = """
        SELECT DISTINCT kategori FROM produk
         WHERE kategori IS NOT NULL AND kategori <> ''
         ORDER BY kategori
        """;

    /**
     * Daftar satuan yang SUDAH ADA di tabel produk (mis. pcs, botol, kg),
     * untuk dropdown di form. Satuan kosong tidak ikut.
     */
    public static final String PRODUK_SATUAN = """
        SELECT DISTINCT satuan FROM produk
         WHERE satuan IS NOT NULL AND satuan <> ''
         ORDER BY satuan
        """;

    /** Ambil id baris produk berdasarkan kodenya (dipakai setelah kode final dibuat). */
    public static final String PRODUK_ID_BY_KODE =
            "SELECT id FROM produk WHERE kode = ?";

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

    // ---- DDL: tabel pengguna (akun login aplikasi) ----

    /**
     * Tabel akun login. Sandi TIDAK disimpan apa adanya: yang disimpan hanya
     * hash PBKDF2 (lihat util/Sandi.java), jadi isi tabel ini tidak
     * membocorkan sandi walau database dibaca orang lain.
     *
     * peran = "owner" (akses hampir semua tab) atau "kasir" (hanya tab kasir).
     * aktif = false berarti akun dinonaktifkan owner (tidak bisa login).
     */
    public static final String DDL_PENGGUNA = """
        CREATE TABLE IF NOT EXISTS pengguna (
            id         BIGINT AUTO_INCREMENT PRIMARY KEY,
            username   VARCHAR(40) NOT NULL UNIQUE,
            nama       VARCHAR(80) NOT NULL,
            peran      VARCHAR(10) NOT NULL,
            sandi_hash VARCHAR(200) NOT NULL,
            aktif      BOOLEAN NOT NULL DEFAULT TRUE,
            dibuat     TIMESTAMP NOT NULL
        )
        """;

    /** Jumlah akun; dipakai untuk menanam akun owner pertama kali. */
    public static final String HITUNG_PENGGUNA = "SELECT COUNT(*) FROM pengguna";

    /** Kolom pengguna untuk SELECT (tanpa hash sandi). */
    public static final String PENGGUNA_KOLOM = "id, username, nama, peran, aktif";

    /** Semua akun, diurutkan owner dulu lalu username. */
    public static final String PENGGUNA_SEMUA =
            "SELECT " + PENGGUNA_KOLOM + " FROM pengguna ORDER BY peran, username";

    /** Cari akun berdasarkan username (tanpa beda huruf besar/kecil), termasuk hash sandi. */
    public static final String PENGGUNA_CARI_USERNAME =
            "SELECT " + PENGGUNA_KOLOM + ", sandi_hash FROM pengguna "
            + "WHERE LOWER(username) = LOWER(?)";

    /** Tambah akun baru (dipakai owner dari tab Data User). */
    public static final String PENGGUNA_TAMBAH =
            "INSERT INTO pengguna (username, nama, peran, sandi_hash, aktif, dibuat) "
            + "VALUES (?,?,?,?,?,?)";

    /** Ubah username & nama akun. */
    public static final String PENGGUNA_UBAH =
            "UPDATE pengguna SET username = ?, nama = ? WHERE id = ?";

    /** Ganti sandi (hash baru) untuk satu akun. */
    public static final String PENGGUNA_GANTI_SANDI =
            "UPDATE pengguna SET sandi_hash = ? WHERE id = ?";

    /** Aktifkan / nonaktifkan akun. */
    public static final String PENGGUNA_SET_AKTIF =
            "UPDATE pengguna SET aktif = ? WHERE id = ?";

    /** Hitung owner yang masih aktif; dipakai supaya owner terakhir tidak bisa dinonaktifkan. */
    public static final String PENGGUNA_HITUNG_OWNER_AKTIF =
            "SELECT COUNT(*) FROM pengguna WHERE peran = 'owner' AND aktif = TRUE";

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

    /**
     * Hapus akun berdasarkan awalan username. HANYA untuk berkas uji: aplikasi
     * sendiri tidak punya operasi hapus akun (akun dinonaktifkan, bukan dihapus).
     */
    public static final String UJI_PENGGUNA_HAPUS =
            "DELETE FROM pengguna WHERE username LIKE ?";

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
            return "Data sudah ada (username, nomor struk, atau kode produk kembar).";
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
