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
 * Pembuat laporan JasperReports.
 *
 * Alur tiap laporan:
 *   1. kompilasi template .jrxml (dari folder laporan/) jadi JasperReport,
 *   2. isi (fill) dengan koneksi database aplikasi + parameter -> JasperPrint,
 *   3. hasil JasperPrint bisa langsung DITAMPILKAN di aplikasi (lihat
 *      ui/LaporanPanel + net.sf.jasperreports.swing.JRViewer) dan/atau
 *      diekspor jadi berkas PDF.
 *
 * Laporan yang tersedia:
 *   - isiPenjualan(dari, sampai) : daftar transaksi + total omzet per periode
 *   - isiStok()                  : daftar produk + nilai stok
 *   - cetakPenjualan/cetakStok   : versi ringkas yang langsung menulis PDF
 */
public final class Laporan {

    /** Folder template .jrxml dan tempat hasil PDF bawaan. */
    private static final Path FOLDER = Path.of("laporan");

    private Laporan() {
    }

    /**
     * Isi laporan penjualan untuk rentang tanggal (inklusif di kedua ujung).
     *
     * @return hasil isi siap ditampilkan atau diekspor
     */
    public static JasperPrint isiPenjualan(LocalDate dari, LocalDate sampai) throws Exception {
        JasperReport rep = muatTemplate("laporan-penjualan");

        Map<String, Object> param = new HashMap<>();
        // Query memakai batas [dari 00:00, sampai+1hari 00:00) supaya hari "sampai" ikut.
        param.put("dari", Timestamp.valueOf(dari.atStartOfDay()));
        param.put("sampai", Timestamp.valueOf(sampai.plusDays(1).atStartOfDay()));
        param.put("REPORT_LOCALE", Locale.of("id", "ID"));   // format angka gaya Indonesia
        return isi(rep, param);
    }

    /** Isi laporan stok seluruh produk (nilai stok pakai harga beli & harga jual). */
    public static JasperPrint isiStok() throws Exception {
        JasperReport rep = muatTemplate("laporan-stok");
        Map<String, Object> param = new HashMap<>();
        param.put("REPORT_LOCALE", Locale.of("id", "ID"));
        return isi(rep, param);
    }

    /**
     * Cetak laporan penjualan langsung ke laporan/laporan-penjualan.pdf.
     *
     * @return path PDF hasil
     */
    public static Path cetakPenjualan(LocalDate dari, LocalDate sampai) throws Exception {
        return eksporPdf(isiPenjualan(dari, sampai), "laporan-penjualan");
    }

    /** Cetak laporan stok langsung ke laporan/laporan-stok.pdf. */
    public static Path cetakStok() throws Exception {
        return eksporPdf(isiStok(), "laporan-stok");
    }

    /**
     * Ekspor hasil isi laporan ke berkas PDF.
     *
     * @param cetak hasil {@link #isiPenjualan} / {@link #isiStok}
     * @param tujuan berkas PDF yang dituju; foldernya dibuat kalau belum ada
     * @return path absolut berkas yang ditulis
     */
    public static Path eksporPdf(JasperPrint cetak, Path tujuan) throws Exception {
        Path induk = tujuan.toAbsolutePath().getParent();
        if (induk != null) {
            Files.createDirectories(induk);
        }
        JRPdfExporter ex = new JRPdfExporter();
        ex.setExporterInput(new SimpleExporterInput(cetak));
        ex.setExporterOutput(new SimpleOutputStreamExporterOutput(tujuan.toFile()));
        ex.exportReport();
        return tujuan.toAbsolutePath();
    }

    /** Ekspor ke nama bawaan di folder laporan/ (mis. "laporan-stok" -> laporan/laporan-stok.pdf). */
    public static Path eksporPdf(JasperPrint cetak, String nama) throws Exception {
        Files.createDirectories(FOLDER);
        return eksporPdf(cetak, FOLDER.resolve(nama + ".pdf"));
    }

    /** Isi template dengan data dari database (koneksi aplikasi) jadi JasperPrint. */
    private static JasperPrint isi(JasperReport rep, Map<String, Object> param) throws Exception {
        try (Connection c = Database.connect()) {
            return JasperFillManager.fillReport(rep, param, c);
        }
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
