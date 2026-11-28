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

/**
 * Koneksi database H2 (embedded, file-based) + inisialisasi skema + impor dataset.
 *
 * Database disimpan di ./data/minimarket.mv.db sehingga program bisa dijalankan
 * tanpa server database terpisah. H2 tetap database relasional penuh (SQL, JDBC,
 * transaksi, foreign key), jadi bisa diganti ke MySQL/PostgreSQL hanya dengan
 * mengubah URL + driver.
 */
public final class Database {

    private static final String URL = "jdbc:h2:./data/minimarket;AUTO_SERVER=TRUE";
    private static final String USER = "sa";
    private static final String PASS = "";

    private static boolean siap;

    private Database() {
    }

    public static synchronized void init() {
        if (siap) {
            return;
        }
        try {
            Files.createDirectories(Path.of("data"));
            Class.forName("org.h2.Driver");
            try (Connection c = connect(); Statement st = c.createStatement()) {
                st.execute("""
                    CREATE TABLE IF NOT EXISTS produk (
                        kode       VARCHAR(20) PRIMARY KEY,
                        nama       VARCHAR(120) NOT NULL,
                        kategori   VARCHAR(40),
                        satuan     VARCHAR(20),
                        harga_beli INT NOT NULL DEFAULT 0,
                        harga_jual INT NOT NULL,
                        stok       INT NOT NULL DEFAULT 0
                    )
                    """);
                st.execute("""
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
                    """);
                st.execute("""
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
                    """);
                st.execute("CREATE INDEX IF NOT EXISTS idx_trx_waktu ON transaksi(waktu)");
            }
            importDatasetBilaKosong();
            siap = true;
        } catch (Exception e) {
            throw new IllegalStateException("Gagal menyiapkan database: " + e.getMessage(), e);
        }
    }

    public static Connection connect() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    /** Impor dataset/produk.csv kalau tabel produk masih kosong. */
    private static void importDatasetBilaKosong() throws SQLException, IOException {
        try (Connection c = connect(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM produk")) {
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

        String sql = """
            INSERT INTO produk (kode, nama, kategori, satuan, harga_beli, harga_jual, stok)
            VALUES (?,?,?,?,?,?,?)
            """;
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

    private static int angka(String s) {
        String bersih = s.strip().replaceAll("[^0-9-]", "");
        return bersih.isEmpty() ? 0 : Integer.parseInt(bersih);
    }
}
