package minimarket;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import minimarket.db.Database;
import minimarket.model.Pengguna;
import minimarket.ui.LoginDialog;
import minimarket.ui.MainFrame;
import minimarket.ui.Theme;

/**
 * Titik masuk aplikasi kasir minimarket.
 *
 * Urutan start:
 *   1. pasang look-and-feel (Nimbus) dan tema warna/font,
 *   2. siapkan database (buat tabel, migrasi, impor dataset, tanam owner awal),
 *   3. tampilkan form login; tab yang dibuka mengikuti peran akun.
 *
 * Setelah login, tombol "Keluar" di jendela utama menutup jendela itu lalu
 * memanggil {@link #bukaSesi()} lagi, sehingga pergantian kasir/owner tidak
 * perlu menutup aplikasi.
 */
public final class Main {

    private Main() {
    }

    /** Jalankan aplikasi: tampilan -> database -> sesi login. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            pasangTampilan();
            siapkanDatabase();
            bukaSesi();                 // login -> jendela utama -> (Keluar) login lagi
        });
    }

    /** Pasang Nimbus kalau ada, lalu tema aplikasi (warna & font). */
    private static void pasangTampilan() {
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
    }

    /**
     * Siapkan database. Kalau gagal, beri tahu pengguna lalu hentikan aplikasi -
     * tanpa database, akun login pun tidak bisa diperiksa.
     */
    private static void siapkanDatabase() {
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
    }

    /**
     * Satu sesi pemakaian: minta login, lalu buka jendela utama sesuai peran.
     * Kalau pengguna menutup form login (Batal), aplikasi berhenti.
     */
    private static void bukaSesi() {
        Pengguna pengguna = LoginDialog.tanya(null);
        if (pengguna == null) {
            System.exit(0);                      // login dibatalkan
            return;
        }
        // saatKeluar = keluar dari akun ini lalu minta login lagi.
        MainFrame utama = new MainFrame(pengguna, Main::bukaSesi);
        utama.setVisible(true);
    }
}