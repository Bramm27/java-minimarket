package minimarket.db;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import minimarket.dao.PenggunaDAO;

/**
 * Koneksi database + inisialisasi skema + impor dataset.
 *
 * Backend ditentukan oleh {@link DbConfig}: bawaan H2 embedded (file
 * ./data/minimarket.mv.db, tanpa server). Untuk memakai MySQL/PostgreSQL,
 * isi db.properties atau lewat system property (-Ddb.url=... dst) - lihat
 * konfigurasi di db.properties.example.
 *
 * Semua perintah SQL-nya diambil dari {@link Sql}; berkas ini hanya mengurus
 * kapan perintah itu dijalankan.
 */
public final class Database {

    /** Penanda apakah inisialisasi sudah selesai (biar tidak diulang). */
    private static boolean siap;

    private Database() {
    }

    /**
     * Siapkan database sekali saja: muat driver, buat tabel kalau belum ada,
     * lalu impor dataset produk kalau tabel produk masih kosong.
     * Gagal di sini dilempar sebagai IllegalStateException (ditangani Main).
     */
    public static synchronized void init() {
        if (siap) {
            return;                          // sudah pernah disiapkan
        }
        try {
            if (DbConfig.fileBased()) {
                Files.createDirectories(Path.of("data"));   // H2 perlu folder data/
            }
            Class.forName(DbConfig.driver());               // muat driver JDBC
            try (Connection c = connect(); Statement st = c.createStatement()) {
                st.execute(Sql.DDL_PRODUK);                 // tabel produk
                st.execute(Sql.DDL_TRANSAKSI);              // tabel transaksi
                st.execute(Sql.DDL_TRANSAKSI_DETAIL);       // tabel rincian
                st.execute(Sql.DDL_PENGGUNA);                // tabel akun login
                migrasiProdukId(st);                        // produk lama -> kolom id
                buatIndeks(st);                             // indeks pencarian
            }
            importDatasetBilaKosong();
            tanamOwnerBilaKosong();
            siap = true;
            // Tampilkan backend yang benar-benar dipakai - memudahkan memastikan
            // aplikasi tersambung ke H2 atau ke server MariaDB/MySQL.
            System.out.println("Database: " + DbConfig.dialect() + " -> " + DbConfig.url()
                    + " (user " + DbConfig.user() + ")");
        } catch (Exception e) {
            throw new IllegalStateException("Gagal menyiapkan database: " + Sql.pesanRamah(e), e);
        }
    }

    /**
     * Tanam akun owner pertama kalau tabel pengguna masih kosong.
     *
     * Ini SATU-SATUNYA jalan membuat akun owner: aplikasi (tab Data User)
     * hanya boleh menambah akun kasir. Tanpa akun owner, tidak ada yang bisa
     * mengelola akun, jadi akun awal ini wajib ada. Sandi bawaannya diminta
     * segera diganti lewat tab Data User (Ubah akun sendiri).
     */
    private static void tanamOwnerBilaKosong() throws SQLException {
        PenggunaDAO dao = new PenggunaDAO();
        if (dao.hitungSemua() > 0) {
            return;                              // sudah ada akun, tidak perlu apa-apa
        }
        dao.tanamOwnerAwal("owner", "Pemilik Toko", "owner123");
        System.out.println("Akun owner awal dibuat: username 'owner', sandi 'owner123'"
                + " - segera ganti lewat tab Data User.");
    }

    /**
     * Migrasi tabel produk lama: dulu kode barang dipakai sebagai kunci utama
     * sehingga harus diketik manual. Versi sekarang memakai kolom id otomatis,
     * dan kode diisi sistem.
     *
     * Dicek dulu lewat INFORMATION_SCHEMA supaya ALTER hanya jalan sekali;
     * perintah ALTER-nya berbeda per dialek (lihat konstanta MIGRASI_PRODUK_*).
     */
    private static void migrasiProdukId(Statement st) throws SQLException {
        try (ResultSet rs = st.executeQuery(Sql.PRODUK_ADA_KOLOM_ID)) {
            rs.next();
            if (rs.getInt(1) > 0) {
                return;                          // sudah punya kolom id
            }
        }
        String dialek = DbConfig.dialect();
        String[] langkah = switch (dialek) {
            case "mysql", "mariadb" -> Sql.MIGRASI_PRODUK_MYSQL;
            case "postgresql" -> Sql.MIGRASI_PRODUK_PG;
            default -> Sql.MIGRASI_PRODUK_H2;
        };
        for (String sql : langkah) {
            st.execute(sql);
        }
        System.out.println("Migrasi tabel produk: kode -> id otomatis (" + dialek + ")");
    }

    /**
     * Buat indeks transaksi(waktu). Beda dialek SQL: H2/PostgreSQL kenal
     * "CREATE INDEX IF NOT EXISTS", MySQL tidak - di MySQL indeks yang sudah
     * ada memunculkan kode error 1061 yang sengaja diabaikan.
     */
    private static void buatIndeks(Statement st) throws SQLException {
        if ("mysql".equals(DbConfig.dialect())) {
            try {
                st.execute(Sql.DDL_INDEKS_WAKTU);
            } catch (SQLException e) {
                // kode error 1061 = nama indeks sudah ada; aman diabaikan
                if (e.getErrorCode() != 1061) {
                    throw e;
                }
            }
        } else {
            st.execute(Sql.DDL_INDEKS_WAKTU_IF_NOT_EXISTS);
        }
    }

    /** Buka koneksi baru ke database memakai pengaturan dari {@link DbConfig}. */
    public static Connection connect() throws SQLException {
        return DriverManager.getConnection(DbConfig.url(), DbConfig.user(), DbConfig.pass());
    }

    /**
     * Impor dataset/produk.csv HANYA kalau tabel produk masih kosong.
     * Alurnya: cek jumlah produk -> kalau ada isinya berhenti; kalau kosong,
     * baca CSV, lewati baris rusak (< 7 kolom), lalu simpan massal (batch)
     * dalam satu transaksi.
     */
    private static void importDatasetBilaKosong() throws SQLException, IOException {
        // Cek dulu: kalau sudah ada produk, tidak perlu impor.
        try (Connection c = connect(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(Sql.HITUNG_PRODUK)) {
            rs.next();
            if (rs.getInt(1) > 0) {
                return;
            }
        }

        Path csv = Path.of("dataset", "produk.csv");
        if (!Files.exists(csv)) {
            System.out.println("Dataset tidak ditemukan: " + csv.toAbsolutePath());
            return;
        }

        // Baca CSV (lewati baris judul, abaikan baris kosong/rusak).
        List<String[]> baris = new ArrayList<>();
        List<String> lines = Files.readAllLines(csv, StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).strip();
            if (line.isEmpty()) {
                continue;
            }
            String[] f = line.split(",");
            if (f.length < 7) {
                continue;
            }
            baris.add(f);
        }

        // Simpan semuanya sekaligus dalam satu transaksi (batch + commit).
        String sql = Sql.IMPOR_PRODUK;
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            c.setAutoCommit(false);
            for (String[] f : baris) {
                ps.setString(1, f[0].strip());
                ps.setString(2, f[1].strip());
                ps.setString(3, f[2].strip());
                ps.setString(4, f[3].strip());
                ps.setInt(5, angka(f[4]));
                ps.setInt(6, angka(f[5]));
                ps.setInt(7, angka(f[6]));
                ps.addBatch();
            }
            ps.executeBatch();
            c.commit();
        }
        System.out.println("Impor dataset: " + baris.size() + " produk");
    }

    /** Baca angka dari teks CSV; karakter selain digit/tanda minus dibuang. */
    private static int angka(String s) {
        String bersih = s.strip().replaceAll("[^0-9-]", "");
        return bersih.isEmpty() ? 0 : Integer.parseInt(bersih);
    }
}
