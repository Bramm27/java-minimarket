package minimarket.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Konfigurasi koneksi database aplikasi.
 *
 * Urutan prioritas (yang lebih atas menang):
 *   1. System property  : -Ddb.url=... -Ddb.user=... -Ddb.password=...
 *   2. Berkas db.properties di direktori kerja
 *   3. Nilai bawaan (H2 embedded, file ./data/minimarket)
 *
 * Jadi aplikasi tetap jalan tanpa konfigurasi apa pun (H2), dan bisa
 * dipindah ke MySQL/PostgreSQL cukup dengan mengisi db.properties:
 *
 *   db.dialect  = mysql
 *   db.driver   = com.mysql.cj.jdbc.Driver
 *   db.url      = jdbc:mysql://localhost:3306/minimarket?useSSL=false&amp;serverTimezone=Asia/Jakarta
 *   db.user     = minimarket
 *   db.password = rahasia
 */
public final class DbConfig {

    // ------- Nilai bawaan (H2) kalau tidak ada konfigurasi lain -------
    private static final String BAWAAN_DIALEK = "h2";
    private static final String BAWAAN_DRIVER = "org.h2.Driver";
    private static final String BAWAAN_URL = "jdbc:h2:./data/minimarket;AUTO_SERVER=TRUE";
    private static final String BAWAAN_USER = "sa";
    private static final String BAWAAN_PASS = "";

    /** Isi db.properties, dibaca sekali saat kelas ini pertama dipakai. */
    private static final Properties props = muat();

    private DbConfig() {
    }

    /**
     * Dialek SQL: "h2", "mysql", "mariadb", atau "postgresql".
     * Menentukan DDL yang dipakai. Kalau db.dialect tidak diisi, ditebak dari
     * awalan URL (jdbc:mariadb termasuk, karena itu MySQL-compatible).
     */
    public static String dialect() {
        String d = nilai("db.dialect", "").strip().toLowerCase();
        if (!d.isEmpty()) {
            return d;
        }
        String url = url().toLowerCase();
        if (url.startsWith("jdbc:mysql")) {
            return "mysql";
        }
        if (url.startsWith("jdbc:mariadb")) {
            return "mariadb";
        }
        if (url.startsWith("jdbc:postgresql")) {
            return "postgresql";
        }
        return BAWAAN_DIALEK;
    }

    /** URL koneksi JDBC (db.url). */
    public static String url() {
        return nilai("db.url", BAWAAN_URL);
    }

    /** Nama pengguna database (db.user). */
    public static String user() {
        return nilai("db.user", BAWAAN_USER);
    }

    /** Kata sandi database (db.password). */
    public static String pass() {
        return nilai("db.password", BAWAAN_PASS);
    }

    /**
     * Kelas driver JDBC yang dimuat lewat Class.forName.
     * Kalau db.driver kosong, dipilih otomatis sesuai dialek.
     */
    public static String driver() {
        String d = nilai("db.driver", "").strip();
        if (!d.isEmpty()) {
            return d;
        }
        return switch (dialect()) {
            case "mysql" -> "com.mysql.cj.jdbc.Driver";
            case "mariadb" -> "org.mariadb.jdbc.Driver";
            case "postgresql" -> "org.postgresql.Driver";
            default -> BAWAAN_DRIVER;
        };
    }

    /** True kalau database berupa berkas lokal (butuh folder ./data dibuat). */
    public static boolean fileBased() {
        return "h2".equals(dialect()) && url().startsWith("jdbc:h2:");
    }

    /** Ambil satu nilai: system property menang, lalu db.properties, lalu bawaan. */
    private static String nilai(String kunci, String bawaan) {
        String dariProperty = System.getProperty(kunci);
        if (dariProperty != null && !dariProperty.isBlank()) {
            return dariProperty;
        }
        return props.getProperty(kunci, bawaan);
    }

    /** Baca db.properties kalau ada; kalau gagal, pakai nilai bawaan (H2). */
    private static Properties muat() {
        Properties p = new Properties();
        Path berkas = Path.of("db.properties");
        if (Files.exists(berkas)) {
            try (InputStream in = Files.newInputStream(berkas)) {
                p.load(in);
            } catch (IOException e) {
                System.err.println("Gagal membaca db.properties: " + e.getMessage()
                        + " (memakai nilai bawaan H2)");
            }
        }
        return p;
    }
}
