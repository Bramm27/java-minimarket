package minimarket.report;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import minimarket.db.Database;

import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.export.JRPdfExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;

/**
 * Pembuat laporan PDF memakai JasperReports.
 *
 * Alur tiap laporan:
 *   1. kompilasi template .jrxml (dari folder laporan/) jadi JasperReport,
 *   2. isi (fill) dengan koneksi database aplikasi + parameter,
 *   3. ekspor ke berkas PDF di folder laporan/.
 *
 * Laporan yang tersedia:
 *   - cetakPenjualan(dari, sampai) : daftar transaksi + total omzet per periode
 *   - cetakStok()                  : daftar produk + nilai stok
 */
public final class Laporan {

    /** Folder template .jrxml dan tempat hasil PDF disimpan. */
    private static final Path FOLDER = Path.of("laporan");

    private Laporan() {
    }

    /**
     * Cetak laporan penjualan untuk rentang tanggal (inklusif di kedua ujung).
     *
     * @return path PDF hasil
     */
    public static Path cetakPenjualan(LocalDate dari, LocalDate sampai) throws Exception {
        JasperReport rep = muatTemplate("laporan-penjualan");

        Map<String, Object> param = new HashMap<>();
        // Query memakai batas [dari 00:00, sampai+1hari 00:00) supaya hari "sampai" ikut.
        param.put("dari", Timestamp.valueOf(dari.atStartOfDay()));
        param.put("sampai", Timestamp.valueOf(sampai.plusDays(1).atStartOfDay()));
        param.put("REPORT_LOCALE", Locale.of("id", "ID"));   // format angka gaya Indonesia

        return ekspor(rep, param, "laporan-penjualan");
    }

    /** Cetak laporan stok seluruh produk (nilai stok pakai harga beli & harga jual). */
    public static Path cetakStok() throws Exception {
        JasperReport rep = muatTemplate("laporan-stok");
        Map<String, Object> param = new HashMap<>();
        param.put("REPORT_LOCALE", Locale.of("id", "ID"));
        return ekspor(rep, param, "laporan-stok");
    }

    /** Isi template dengan data dari database lalu tulis ke laporan/&lt;nama&gt;.pdf. */
    private static Path ekspor(JasperReport rep, Map<String, Object> param, String nama) throws Exception {
        Files.createDirectories(FOLDER);
        Path keluar = FOLDER.resolve(nama + ".pdf");
        try (Connection c = Database.connect()) {
            JasperPrint cetak = JasperFillManager.fillReport(rep, param, c);
            JRPdfExporter ex = new JRPdfExporter();
            ex.setExporterInput(new SimpleExporterInput(cetak));
            ex.setExporterOutput(new SimpleOutputStreamExporterOutput(keluar.toFile()));
            ex.exportReport();
        }
        return keluar.toAbsolutePath();
    }

    /**
     * Kompilasi template dari laporan/&lt;nama&gt;.jrxml. Hasilnya di-cache supaya
     * laporan kedua tidak mengompilasi ulang.
     */
    private static JasperReport muatTemplate(String nama) throws Exception {
        if (CACHE.containsKey(nama)) {
            return CACHE.get(nama);
        }
        Path jrxml = FOLDER.resolve(nama + ".jrxml");
        if (!Files.exists(jrxml)) {
            throw new IllegalStateException("Template laporan tidak ada: " + jrxml.toAbsolutePath());
        }
        JasperReport rep = JasperCompileManager.compileReport(jrxml.toString());
        CACHE.put(nama, rep);
        return rep;
    }

    /** Cache template yang sudah dikompilasi (nama -> JasperReport). */
    private static final Map<String, JasperReport> CACHE = new HashMap<>();

    /**
     * Jalankan dari terminal untuk membuat kedua laporan tanpa membuka GUI:
     *
     *   java -cp "lib/*:out" minimarket.report.Laporan [jumlah-hari]
     *
     * Argumen opsional = jumlah hari ke belakang (default 30).
     */
    public static void main(String[] args) throws Exception {
        int hari = args.length > 0 ? Integer.parseInt(args[0]) : 30;
        LocalDate sampai = LocalDate.now();
        LocalDate dari = sampai.minusDays(hari - 1L);

        Path a = cetakPenjualan(dari, sampai);
        Path b = cetakStok();
        System.out.println("laporan penjualan : " + a + " (" + Files.size(a) + " B)");
        System.out.println("laporan stok      : " + b + " (" + Files.size(b) + " B)");
        System.out.println("periode           : " + dari + " s/d " + sampai);
    }
}
