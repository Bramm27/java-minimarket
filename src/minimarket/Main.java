package minimarket;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import minimarket.db.Database;
import minimarket.ui.MainFrame;
import minimarket.ui.Theme;

/** Titik masuk aplikasi kasir minimarket. */
public final class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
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

            try {
                Database.init();
            } catch (RuntimeException e) {
                JOptionPane.showMessageDialog(null,
                        "Database gagal disiapkan:\n" + e.getMessage()
                        + "\n\nPastikan lib/h2-2.3.232.jar ada di classpath.",
                        "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }

            new MainFrame().setVisible(true);
        });
    }
}
