package minimarket.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import javax.swing.filechooser.FileNameExtensionFilter;

import minimarket.db.Sql;
import minimarket.report.Laporan;

import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.swing.JRViewer;

/**
 * Tab laporan khusus JasperReports: laporan ditampilkan LANGSUNG di jendela
 * aplikasi (memakai JRViewer bawaan JasperReports), dan tetap bisa disimpan
 * sebagai PDF.
 *
 * Alur pemakaian:
 *   1. pilih jenis laporan (Penjualan / Stok Produk),
 *   2. untuk penjualan, atur rentang tanggal,
 *   3. klik Tampilkan -> laporan diisi dari database lalu digambar di panel ini,
 *   4. klik Simpan PDF kalau berkas PDF-nya diperlukan (bisa juga dicetak dari
 *      bilah alat JRViewer).
 */
public class LaporanPanel extends JPanel {

    /** Wadah tempat laporan digambar (isi diganti tiap kali "Tampilkan"). */
    private final JPanel wadah = new JPanel(new BorderLayout());

    private final JComboBox<String> jenis =
            new JComboBox<>(new String[]{"Laporan Penjualan", "Laporan Stok Produk"});
    private final JSpinner spDari = spinnerTanggal(LocalDate.now().minusDays(29));
    private final JSpinner spSampai = spinnerTanggal(LocalDate.now());

    private final JLabel lblInfo = Theme.label("Pilih jenis laporan lalu klik Tampilkan.",
            Theme.BODY, Theme.TEKS);

    /** Hasil isi terakhir; dipakai ulang saat menyimpan PDF tanpa mengisi ulang. */
    private JasperPrint cetakTerakhir;

    /** PDF terakhir yang ditulis (untuk tombol Buka PDF). */
    private Path pdfTerakhir;

    public LaporanPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.ABU_MUDA);
        add(buatKepala(), BorderLayout.NORTH);
        add(wadah, BorderLayout.CENTER);
        add(buatKaki(), BorderLayout.SOUTH);
        kosongkanWadah();
        perbaruiAktifTanggal();
    }

    /** Baris kontrol: jenis laporan, rentang tanggal, dan tiga tombol aksi. */
    private JPanel buatKepala() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(Theme.garis(),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));

        jenis.setPreferredSize(new Dimension(180, 28));
        // Tanggal hanya dipakai laporan penjualan; pilihan stok tidak butuh periode.
        jenis.addActionListener(e -> perbaruiAktifTanggal());
        p.add(Theme.label("Jenis laporan", Theme.BODY, Theme.TEKS));
        p.add(jenis);

        p.add(Theme.label("Dari", Theme.BODY, Theme.TEKS));
        p.add(spDari);
        p.add(Theme.label("Sampai", Theme.BODY, Theme.TEKS));
        p.add(spSampai);

        JButton btnTampil = Theme.tombolUtama("Tampilkan");
        btnTampil.setToolTipText("Isi laporan dari database lalu tampilkan di jendela ini");
        btnTampil.addActionListener(e -> tampilkan());
        p.add(btnTampil);

        JButton btnPdf = Theme.tombolBiasa("Simpan PDF");
        btnPdf.setToolTipText("Simpan laporan yang sedang tampil sebagai berkas PDF");
        btnPdf.addActionListener(e -> simpanPdf());
        p.add(btnPdf);

        JButton btnBuka = Theme.tombolBiasa("Buka PDF");
        btnBuka.setToolTipText("Buka berkas PDF terakhir dengan aplikasi PDF bawaan");
        btnBuka.addActionListener(e -> bukaPdf());
        p.add(btnBuka);

        return p;
    }

    /** Baris bawah: keterangan status (jenis, periode, jumlah halaman, berkas PDF). */
    private JPanel buatKaki() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(Theme.garis(),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        p.add(lblInfo, BorderLayout.WEST);
        return p;
    }

    /** Buat JSpinner pemilih tanggal dengan editor format dd/MM/yyyy (sama seperti tab Riwayat). */
    private static JSpinner spinnerTanggal(LocalDate awal) {
        SpinnerDateModel m = new SpinnerDateModel(
                Date.from(awal.atStartOfDay(ZoneId.systemDefault()).toInstant()),
                null, null, Calendar.DAY_OF_MONTH);
        JSpinner sp = new JSpinner(m);
        sp.setEditor(new JSpinner.DateEditor(sp, "dd/MM/yyyy"));
        sp.setPreferredSize(new Dimension(110, 28));
        return sp;
    }

    /** Ambil nilai tanggal dari JSpinner sebagai LocalDate. */
    private LocalDate tanggal(JSpinner sp) {
        Date d = (Date) sp.getValue();
        return d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /** Aktif/non-aktifkan pemilih tanggal mengikuti jenis laporan yang dipilih. */
    private void perbaruiAktifTanggal() {
        boolean penjualan = jenis.getSelectedIndex() == 0;
        spDari.setEnabled(penjualan);
        spSampai.setEnabled(penjualan);
    }

    /** Tampilkan pesan "belum ada laporan" di wadah. */
    private void kosongkanWadah() {
        wadah.removeAll();
        JLabel kosong = Theme.label("Belum ada laporan ditampilkan.", Theme.BODY,
                new Color(0x5A6B60));
        kosong.setHorizontalAlignment(JLabel.CENTER);
        wadah.add(kosong, BorderLayout.CENTER);
        wadah.revalidate();
        wadah.repaint();
    }

    /**
     * Isi laporan sesuai pilihan lalu gambar di panel ini memakai JRViewer
     * (komponen tampilan bawaan JasperReports: ada zoom, cetak, dan simpan).
     */
    private void tampilkan() {
        try {
            LocalDate dari = tanggal(spDari);
            LocalDate sampai = tanggal(spSampai);
            boolean penjualan = jenis.getSelectedIndex() == 0;
            if (penjualan && sampai.isBefore(dari)) {
                JOptionPane.showMessageDialog(this,
                        "Tanggal \"Sampai\" tidak boleh sebelum \"Dari\".",
                        "Periode belum benar", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // 1) Isi laporan dari database.
            cetakTerakhir = penjualan
                    ? Laporan.isiPenjualan(dari, sampai)
                    : Laporan.isiStok();

            // 2) Gambar hasilnya di dalam panel (bukan jendela baru).
            wadah.removeAll();
            wadah.add(new JRViewer(cetakTerakhir), BorderLayout.CENTER);
            wadah.revalidate();
            wadah.repaint();

            lblInfo.setText((penjualan ? "Laporan penjualan " + dari + " s/d " + sampai
                    : "Laporan stok produk")
                    + "   |   " + cetakTerakhir.getPages().size() + " halaman"
                    + (pdfTerakhir == null ? "" : "   |   PDF: " + pdfTerakhir.getFileName()));
        } catch (Exception ex) {
            gagal("Gagal menampilkan laporan", ex);
        }
    }

    /**
     * Simpan laporan yang sedang tampil sebagai PDF. Kalau belum ada laporan,
     * ditampilkan dulu. Berkas bawaan: laporan/laporan-penjualan.pdf atau
     * laporan/laporan-stok.pdf, tetapi pengguna boleh memilih lokasi lain.
     */
    private void simpanPdf() {
        if (cetakTerakhir == null) {
            tampilkan();                     // biar tidak mengekspor laporan kosong
            if (cetakTerakhir == null) {
                return;                      // pengisian gagal, pesan sudah muncul
            }
        }
        boolean penjualan = jenis.getSelectedIndex() == 0;
        String namaBawaan = (penjualan ? "laporan-penjualan" : "laporan-stok")
                + "-" + LocalDate.now() + ".pdf";

        JFileChooser pilih = new JFileChooser();
        pilih.setDialogTitle("Simpan laporan sebagai PDF");
        pilih.setSelectedFile(new java.io.File(namaBawaan));
        pilih.setFileFilter(new FileNameExtensionFilter("Berkas PDF", "pdf"));
        if (pilih.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;                          // dibatalkan pengguna
        }
        Path tujuan = pilih.getSelectedFile().toPath();
        if (!tujuan.toString().toLowerCase().endsWith(".pdf")) {
            tujuan = Path.of(tujuan + ".pdf");   // pastikan berekstensi .pdf
        }
        try {
            pdfTerakhir = Laporan.eksporPdf(cetakTerakhir, tujuan);
            lblInfo.setText(lblInfo.getText().replaceAll("   \\|   PDF: .*$", "")
                    + "   |   PDF: " + pdfTerakhir.getFileName());
            info("PDF tersimpan: " + pdfTerakhir
                    + (Files.exists(pdfTerakhir) ? " (" + amanUkuran(pdfTerakhir) + ")" : ""));
        } catch (Exception ex) {
            gagal("Gagal menyimpan PDF", ex);
        }
    }

    /** Buka PDF terakhir dengan aplikasi bawaan sistem (kalau ada). */
    private void bukaPdf() {
        if (pdfTerakhir == null || !Files.exists(pdfTerakhir)) {
            info("Belum ada PDF tersimpan. Klik \"Simpan PDF\" dulu.");
            return;
        }
        try {
            if (!Desktop.isDesktopSupported()) {
                info("Sistem tidak mendukung pembukaan berkas otomatis. Berkasnya di: " + pdfTerakhir);
                return;
            }
            Desktop.getDesktop().open(pdfTerakhir.toFile());
        } catch (Exception ex) {
            gagal("Gagal membuka PDF", ex);
        }
    }

    /** Ukuran berkas dalam KB/MB untuk pesan status. */
    private String amanUkuran(Path berkas) {
        try {
            long b = Files.size(berkas);
            return b >= 1024 * 1024
                    ? String.format("%.1f MB", b / 1048576.0)
                    : Math.max(1, b / 1024) + " KB";
        } catch (Exception e) {
            return "ukuran tidak terbaca";
        }
    }

    /** Pesan informasi singkat. */
    private void info(String teks) {
        JOptionPane.showMessageDialog(this, teks, "Informasi", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Penanganan eror untuk tampilkan()/simpanPdf()/bukaPdf(). */
    private void gagal(String awalan, Exception ex) {
        JOptionPane.showMessageDialog(this, awalan + ": " + Sql.pesanRamah(ex),
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }
}