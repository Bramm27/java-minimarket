package minimarket;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import minimarket.db.Database;
import minimarket.ui.MainFrame;
import minimarket.ui.Theme;

/** Titik masuk aplikasi kasir minimarket. */
public final class Main {

    /**
     * Urutan start aplikasi:
     *   1. pasang look-and-feel (Nimbus) dan tema warna/font,
     *   2. siapkan database (buat tabel + impor dataset bila kosong),
     *   3. buka jendela utama.
     * Kalau database gagal disiapkan, tampilkan pesan lalu keluar.
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            // 1) Tampilan: pakai Nimbus kalau tersedia, lalu pasang tema aplikasi.
            try {
                for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        UIManager.setLookAndFeel(info.getClassName());
                        break;
                    }
                }
            } catch (Exception ignored) {
                // pakai look and feel bawaan kalau Nimbus tidak tersedia
            }
            Theme.pasang();

            // 2) Database: kalau gagal, beri tahu kasir lalu hentikan aplikasi.
            try {
                Database.init();
            } catch (RuntimeException e) {
                JOptionPane.showMessageDialog(null,
                        "Database gagal disiapkan:\n" + e.getMessage()
                        + "\n\nPeriksa pengaturan koneksi (db.properties) dan driver JDBC"
                        + " di folder lib/.",
                        "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }

            // 3) Buka jendela utama.
            new MainFrame().setVisible(true);
        });
    }
}
