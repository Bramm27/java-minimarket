import javax.swing.*;
import java.awt.*;

/**
 * Cetak ukuran panel ringkasan kasir untuk mendiagnosa scrollbar.
 *
 * Jalankan: java -cp "lib/*:out" UjiUkuran
 * (tanpa paket - dijalankan dengan nama kelas polos, bukan uji.UjiUkuran)
 *
 * Berguna memastikan panel ringkasan pembayaran tidak memunculkan scrollbar
 * saat ruang cukup, dan menampilkannya saat isi memang tidak muat.
 */
public class UjiUkuran {
    public static void main(String[] a) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // Akun contoh: kasir (tab Kasir wajib ada untuk uji ukuran panel).
            minimarket.model.Pengguna uji = new minimarket.model.Pengguna(
                    0L, "uji-ukuran", "Uji Ukuran", minimarket.model.Pengguna.KASIR, true);
            JFrame f = new minimarket.ui.MainFrame(uji, null);
            f.setVisible(true);
            // Cari tab pane, lalu telusuri isi tab Kasir.
            JTabbedPane tab = null;
            for (Component c : f.getContentPane().getComponents()) {
                if (c instanceof JTabbedPane) tab = (JTabbedPane) c;
            }
            Component kasir = tab.getComponentAt(0);
            System.out.println("frame " + f.getSize());
            System.out.println("kasir " + kasir.getSize());
            telusur(kasir, 0);
            f.dispose();
        });
        System.exit(0);
    }

    /** Telusuri pohon komponen dan cetak info tiap JScrollPane yang ditemukan. */
    static void telusur(Component c, int d) {
        if (c instanceof JScrollPane) {
            JScrollPane sp = (JScrollPane) c;
            Component view = sp.getViewport().getView();
            System.out.println("  ".repeat(d) + "scrollpane " + sp.getSize()
                    + " viewpref=" + view.getPreferredSize()
                    + " extent=" + sp.getViewport().getExtentSize()
                    + " barVisible=" + sp.getVerticalScrollBar().isVisible());
            telusur(view, d + 1);
            return;
        }
        if (c instanceof Container) {
            for (Component k : ((Container) c).getComponents()) telusur(k, d);
        }
    }
}
