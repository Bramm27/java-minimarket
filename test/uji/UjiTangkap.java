package uji;

import java.awt.Component;
import java.awt.Container;
import java.awt.Frame;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.image.BufferedImage;
import java.io.File;
import java.time.LocalDateTime;

import javax.imageio.ImageIO;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

import minimarket.dao.TransaksiDAO;
import minimarket.db.Database;
import minimarket.model.Transaksi;
import minimarket.ui.MainFrame;
import minimarket.ui.StrukDialog;
import minimarket.util.Struk;

/**
 * Tangkap tampilan tiap tab + dialog struk ke berkas PNG (verifikasi tata letak).
 *
 * Jalankan: java -cp "lib/*:out" uji.UjiTangkap [folder-keluaran]
 * Butuh lingkungan bergrafis (X/Wayland). Butuh satu transaksi di DB untuk
 * menangkap dialog struk; kalau kosong, hanya tab yang diambil.
 */
public final class UjiTangkap {

    public static void main(String[] args) throws Exception {
        Database.init();
        String keluar = args.length > 0 ? args[0] : "/home/Bram/.hermes/cache/scratch";

        // Buka jendela utama di event-thread Swing, lalu tunggu render selesai.
        final MainFrame[] ref = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            // Akun contoh khusus tangkapan layar (owner = semua tab tampil).
            minimarket.model.Pengguna uji = new minimarket.model.Pengguna(
                    0L, "uji-tangkap", "Uji Tangkap", minimarket.model.Pengguna.OWNER, true);
            MainFrame f = new MainFrame(uji, null);
            f.setVisible(true);
            ref[0] = f;
        });
        MainFrame frame = ref[0];
        Thread.sleep(1200);

        JTabbedPane tab = cariTab(frame.getContentPane());
        Robot robot = new Robot();       // Robot = ambil gambar layar

        // Tangkap tiap tab: kasir, riwayat, produk.
        String[] nama = {"kasir", "riwayat", "produk"};
        for (int i = 0; i < nama.length; i++) {
            final int idx = i;
            SwingUtilities.invokeAndWait(() -> tab.setSelectedIndex(idx));
            Thread.sleep(900);
            Rectangle r = frame.getBounds();
            BufferedImage img = robot.createScreenCapture(r);
            File out = new File(keluar, "jm-" + (i + 2) + "-" + nama[i] + ".png");
            ImageIO.write(img, "png", out);
            System.out.println("tersimpan: " + out + " " + out.length() + " B");
        }

        // Tangkap dialog struk dari transaksi terakhir di DB (dibuat modeless
        // supaya tidak memblokir skrip).
        TransaksiDAO dao = new TransaksiDAO();
        var daftar = dao.riwayat(null, null, null);
        if (!daftar.isEmpty()) {
            Transaksi lengkap = dao.detail(daftar.get(0).id());
            final StrukDialog[] dref = new StrukDialog[1];
            SwingUtilities.invokeAndWait(() -> {
                StrukDialog d = new StrukDialog((Frame) null, lengkap, Struk.susun(lengkap));
                d.setModalityType(java.awt.Dialog.ModalityType.MODELESS);
                d.setVisible(true);
                dref[0] = d;
            });
            Thread.sleep(900);
            Rectangle r = dref[0].getBounds();
            BufferedImage img = robot.createScreenCapture(r);
            File out = new File(keluar, "jm-5-struk.png");
            ImageIO.write(img, "png", out);
            System.out.println("tersimpan: " + out + " " + out.length() + " B");
            SwingUtilities.invokeAndWait(() -> dref[0].dispose());
        }

        System.out.println("waktu: " + LocalDateTime.now());
        SwingUtilities.invokeAndWait(() -> frame.dispose());
        System.exit(0);
    }

    /** Cari JTabbedPane di dalam pohon komponen (rekursif). */
    private static JTabbedPane cariTab(Container c) {
        for (Component k : c.getComponents()) {
            if (k instanceof JTabbedPane t) {
                return t;
            }
            if (k instanceof Container anak) {
                JTabbedPane t = cariTab(anak);
                if (t != null) {
                    return t;
                }
            }
        }
        return null;
    }
}
