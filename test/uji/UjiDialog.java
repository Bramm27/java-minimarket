package uji;

import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.swing.AbstractButton;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import minimarket.dao.TransaksiDAO;
import minimarket.model.Transaksi;
import minimarket.ui.StrukDialog;
import minimarket.util.Struk;

/**
 * Uji GUI: dialog struk punya tombol "Cetak PDF" dan tombol itu benar-benar
 * menulis berkas .pdf.
 *
 * Jalankan: java -cp "lib/*:out" uji.UjiDialog
 * Butuh lingkungan bergrafis dan minimal 1 transaksi di database.
 * Kotak pesan sukses ditutup otomatis oleh Timer supaya skrip tidak menggantung.
 */
public final class UjiDialog {

    public static void main(String[] args) throws Exception {
        // Siapkan data: ambil transaksi terbaru + teks struknya.
        TransaksiDAO dao = new TransaksiDAO();
        List<Transaksi> daftar = dao.riwayat(LocalDate.now().minusYears(5), LocalDate.now().plusDays(1), "");
        Transaksi t = dao.detail(daftar.get(0).id());
        String teks = Struk.susun(t);

        // Hapus dulu PDF-nya supaya benar-benar membuktikan tombol membuat berkas.
        Path harap = Path.of("struk", t.noStruk() + ".pdf").toAbsolutePath();
        Files.deleteIfExists(harap);

        // Buka dialog struk di event-thread Swing.
        final StrukDialog[] dlg = new StrukDialog[1];
        SwingUtilities.invokeAndWait(() -> dlg[0] = new StrukDialog(null, t, teks));

        // Daftar label/tombol di dialog, untuk verifikasi.
        List<String> label = new ArrayList<>();
        kumpulkan(dlg[0], label);
        System.out.println("Tombol di dialog: " + label);

        AbstractButton pdf = cari(dlg[0], "Cetak PDF");
        System.out.println("Tombol 'Cetak PDF' ditemukan: " + (pdf != null));

        // Tutup otomatis kotak pesan sukses supaya tidak menggantung.
        Timer timer = new Timer(300, e -> {
            for (Window w : Window.getWindows()) {
                if (w instanceof JDialog jd && jd != dlg[0] && jd.isShowing()) {
                    System.out.println("Pesan: " + judulPesan(jd));
                    jd.dispose();
                }
            }
        });
        timer.start();
        SwingUtilities.invokeLater(pdf::doClick);   // klik tombol "Cetak PDF"
        Thread.sleep(2000);
        timer.stop();

        System.out.println("PDF dibuat: " + Files.exists(harap)
                + (Files.exists(harap) ? " (" + Files.size(harap) + " B)" : "")
                + " -> " + harap);
        SwingUtilities.invokeAndWait(dlg[0]::dispose);
        System.exit(0);
    }

    /** Ambil judul kotak pesan (atau teks isinya) untuk dicetak. */
    private static String judulPesan(JDialog jd) {
        List<String> teks = new ArrayList<>();
        kumpulkan(jd, teks);
        return teks.isEmpty() ? jd.getTitle() : String.join(" | ", teks);
    }

    /** Kumpulkan semua teks tombol & label di dalam sebuah kontainer (rekursif). */
    private static void kumpulkan(Container c, List<String> keluar) {
        for (Component k : c.getComponents()) {
            if (k instanceof AbstractButton b && b.getText() != null && !b.getText().isBlank()) {
                keluar.add(b.getText());
            }
            if (k instanceof javax.swing.JLabel l && l.getText() != null && !l.getText().isBlank()) {
                keluar.add("label:" + l.getText());
            }
            if (k instanceof Container anak) {
                kumpulkan(anak, keluar);
            }
        }
    }

    /** Cari tombol berdasarkan teksnya di dalam kontainer (rekursif). */
    private static AbstractButton cari(Container c, String teks) {
        for (Component k : c.getComponents()) {
            if (k instanceof AbstractButton b && teks.equals(b.getText())) {
                return b;
            }
            if (k instanceof Container anak) {
                AbstractButton hasil = cari(anak, teks);
                if (hasil != null) {
                    return hasil;
                }
            }
        }
        return null;
    }
}
