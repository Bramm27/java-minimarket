package minimarket.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import minimarket.model.Pengguna;
import minimarket.util.Sandi;

/**
 * Form akun pengguna (tambah kasir baru atau ubah akun yang ada).
 *
 * Dua mode:
 *   - TAMBAH (awal = null): peran selalu Kasir. Owner tidak bisa menambah owner
 *     lain, jadi pilihan peran tidak ditampilkan sebagai dropdown.
 *   - UBAH (awal != null): username & nama boleh diubah; sandi bersifat
 *     opsional (kosongkan kalau tidak diganti). Peran tidak bisa diubah.
 *
 * Hasil dibaca lewat {@link #hasil()} setelah dialog ditutup dengan Simpan:
 * objek {@link Hasil} berisi username, nama, dan sandi baru (string kosong
 * berarti sandi lama dipertahankan). Null berarti dibatalkan / validasi gagal.
 */
public class UserDialog extends JDialog {

    /**
     * Isian yang siap disimpan.
     *
     * @param username username baru
     * @param nama     nama orang
     * @param sandi    sandi baru; string kosong = tidak diganti
     */
    public record Hasil(String username, String nama, String sandi) {
    }

    private final JTextField userField = new JTextField();
    private final JTextField namaField = new JTextField();
    private final JPasswordField sandiField = new JPasswordField();
    private final JPasswordField ulangiField = new JPasswordField();

    private final boolean modeUbah;
    private Hasil hasil;

    /**
     * Buka form. Kirim {@code awal = null} untuk menambah kasir baru, atau akun
     * yang mau diubah.
     */
    public UserDialog(Frame owner, Pengguna awal) {
        super(owner, awal == null ? "Tambah Akun Kasir" : "Ubah Akun - " + awal.username(), true);
        this.modeUbah = awal != null;
        setLayout(new BorderLayout(0, 10));
        getRootPane().setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        add(buatIsian(awal), BorderLayout.CENTER);
        add(buatTombol(), BorderLayout.SOUTH);
        pack();
        setMinimumSize(new Dimension(420, getHeight()));
        setLocationRelativeTo(owner);
    }

    /** Susun baris isian; mode ubah mengisi nilai lama dan membuat sandi opsional. */
    private JPanel buatIsian(Pengguna awal) {
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.setBackground(Color.WHITE);

        form.add(label("Username*"));
        userField.setToolTipText("Dipakai untuk login, 3-40 karakter, tanpa spasi");
        form.add(userField);

        form.add(label("Nama lengkap*"));
        namaField.setToolTipText("Nama yang tampil di header dan struk");
        form.add(namaField);

        // Peran hanya sebagai informasi: tambah = kasir, ubah = tetap.
        form.add(label("Peran"));
        String peran = awal == null ? "Kasir" : awal.labelPeran();
        JLabel lblPeran = Theme.label(peran, Theme.BODY, new Color(0x5A6B60));
        lblPeran.setToolTipText("Peran tidak bisa diubah dari sini");
        form.add(lblPeran);

        form.add(label(modeUbah ? "Sandi baru" : "Sandi*"));
        sandiField.setToolTipText(modeUbah
                ? "Kosongkan kalau sandi tidak diganti (minimal " + Sandi.MINIMAL + " karakter)"
                : "Minimal " + Sandi.MINIMAL + " karakter");
        form.add(sandiField);

        form.add(label("Ulangi sandi"));
        ulangiField.setToolTipText("Ketik ulang sandi baru untuk memastikan tidak salah");
        form.add(ulangiField);

        if (modeUbah) {
            userField.setText(awal.username());
            namaField.setText(awal.nama());
        }

        JPanel bungkus = new JPanel(new BorderLayout(0, 8));
        bungkus.setBackground(Color.WHITE);
        bungkus.add(form, BorderLayout.CENTER);
        bungkus.add(Theme.label(modeUbah
                ? "* wajib diisi; sandi dikosongkan = tidak diubah"
                : "* wajib diisi; akun baru selalu berperan kasir", Theme.BODY,
                new Color(0x5A6B60)), BorderLayout.SOUTH);
        return bungkus;
    }

    /** Tombol Simpan (validasi lalu tutup) dan Batal. */
    private JPanel buatTombol() {
        JButton simpan = Theme.tombolUtama("Simpan");
        JButton batal = Theme.tombolBiasa("Batal");
        simpan.addActionListener(e -> simpan());
        batal.addActionListener(e -> dispose());

        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        p.setBackground(Color.WHITE);
        p.add(batal);
        p.add(simpan);
        getRootPane().setDefaultButton(simpan);
        return p;
    }

    /** Label kiri form. */
    private JLabel label(String teks) {
        return Theme.label(teks, Theme.BODY, Theme.TEKS);
    }

    /**
     * Validasi isian lalu bentuk {@link Hasil}.
     * Kalau ada yang salah, pesan ditampilkan dan dialog tetap terbuka.
     */
    private void simpan() {
        String user = userField.getText().strip();
        String nama = namaField.getText().strip();
        String sandi = new String(sandiField.getPassword());
        String ulangi = new String(ulangiField.getPassword());

        // 1) Username: wajib, 3-40 karakter, tanpa spasi.
        if (user.length() < 3 || user.length() > 40) {
            pesan("Username harus 3-40 karakter.");
            return;
        }
        if (user.contains(" ")) {
            pesan("Username tidak boleh mengandung spasi.");
            return;
        }
        // 2) Nama: wajib, maksimal 80 karakter (panjang kolom).
        if (nama.isEmpty() || nama.length() > 80) {
            pesan("Nama wajib diisi, maksimal 80 karakter.");
            return;
        }
        // 3) Sandi: wajib saat tambah; opsional saat ubah (kosong = tetap).
        if (!modeUbah && sandi.isEmpty()) {
            pesan("Sandi wajib diisi untuk akun baru.");
            return;
        }
        if (!sandi.isEmpty()) {
            String salah = Sandi.periksa(sandi);
            if (salah != null) {
                pesan(salah);
                return;
            }
            if (!sandi.equals(ulangi)) {
                pesan("Sandi dan ulangi sandi tidak sama.");
                return;
            }
        }
        hasil = new Hasil(user, nama, sandi);
        dispose();
    }

    /** Tampilkan pesan kesalahan validasi tanpa menutup form. */
    private void pesan(String teks) {
        JOptionPane.showMessageDialog(this, teks, "Isian belum benar",
                JOptionPane.WARNING_MESSAGE);
    }

    /** Isian hasil (null kalau dibatalkan). */
    public Hasil hasil() {
        return hasil;
    }
}