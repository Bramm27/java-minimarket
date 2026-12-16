package minimarket.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.sql.SQLException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import minimarket.dao.PenggunaDAO;
import minimarket.db.Sql;
import minimarket.model.Pengguna;

/**
 * Form login aplikasi (dialog modal).
 *
 * Dipakai sebelum jendela utama dibuka. Hasil dibaca lewat {@link #pengguna()}
 * setelah dialog ditutup: objek akun kalau berhasil masuk, atau null kalau
 * dibatalkan / ditutup.
 *
 * Kesalahan login (username salah, sandi salah, akun nonaktif) ditampilkan di
 * label dalam dialog ini - bukan popup terpisah - supaya pengguna bisa langsung
 * memperbaiki isiannya tanpa menutup form.
 */
public class LoginDialog extends JDialog {

    private final JTextField userField = new JTextField();
    private final JPasswordField sandiField = new JPasswordField();
    private final JLabel lblPesan = Theme.label(" ", Theme.BODY, Theme.MERAH);

    /**
     * Kotak centang "Tampilkan sandi": mengubah kotak sandi antara tersamar
     * dan terlihat. Karakter samaran asli disimpan dulu (biasanya '•') supaya
     * saat dinonaktifkan kembali tampil seperti semula.
     */
    private final javax.swing.JCheckBox lihatSandi =
            new javax.swing.JCheckBox("Tampilkan sandi");
    private final char samaranAsli = sandiField.getEchoChar();

    private final PenggunaDAO dao = new PenggunaDAO();

    /** Akun hasil login; null selama belum berhasil. */
    private Pengguna pengguna;

    public LoginDialog(Frame owner) {
        super(owner, "Masuk - Toko Kita", true);
        setLayout(new BorderLayout(0, 10));
        getRootPane().setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));
        add(buatKepala(), BorderLayout.NORTH);
        add(buatIsian(), BorderLayout.CENTER);
        add(buatTombol(), BorderLayout.SOUTH);
        pack();
        setMinimumSize(new Dimension(400, getHeight()));
        setLocationRelativeTo(owner);
    }

    /** Bagian atas: nama aplikasi + keterangan singkat. */
    private JPanel buatKepala() {
        JPanel p = new JPanel(new GridLayout(0, 1, 0, 4));
        p.setBackground(Color.WHITE);
        p.add(Theme.label("TOKO KITA MINIMARKET", Theme.SUBJUDUL, Theme.HIJAU));
        p.add(Theme.label("Masuk dengan akun kasir atau owner.", Theme.BODY,
                new Color(0x5A6B60)));
        return p;
    }

    /** Dua baris isian: username dan sandi. */
    private JPanel buatIsian() {
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.setBackground(Color.WHITE);
        form.add(Theme.label("Username", Theme.BODY, Theme.TEKS));
        userField.setToolTipText("Username akun yang diberikan owner");
        form.add(userField);
        form.add(Theme.label("Sandi", Theme.BODY, Theme.TEKS));
        sandiField.setToolTipText("Sandi akun");
        form.add(sandiField);

        // Baris tambahan: centang untuk melihat sandi yang sedang diketik
        // (berguna saat mengetik di layar kecil / keyboard kasir).
        lihatSandi.setBackground(Color.WHITE);
        lihatSandi.setFont(Theme.BODY);
        lihatSandi.setToolTipText("Tampilkan sandi yang sedang diketik");
        // Pakai ItemListener (bukan ActionListener) supaya perubahan status ikut
        // tertangkap baik dari klik pengguna maupun dari kode.
        lihatSandi.addItemListener(e ->
                sandiField.setEchoChar(lihatSandi.isSelected() ? (char) 0 : samaranAsli));
        form.add(new JLabel());                 // sel kosong di kolom label
        form.add(lihatSandi);

        JPanel bungkus = new JPanel(new BorderLayout(0, 8));
        bungkus.setBackground(Color.WHITE);
        bungkus.add(form, BorderLayout.CENTER);
        bungkus.add(lblPesan, BorderLayout.SOUTH);
        return bungkus;
    }

    /** Tombol Masuk (memeriksa akun) dan Batal (menutup aplikasi). */
    private JPanel buatTombol() {
        JButton masuk = Theme.tombolUtama("Masuk");
        JButton batal = Theme.tombolBiasa("Batal");
        masuk.addActionListener(e -> masuk());
        batal.addActionListener(e -> dispose());
        // Enter di kolom sandi = klik Masuk.
        sandiField.addActionListener(e -> masuk());

        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        p.setBackground(Color.WHITE);
        p.add(batal);
        p.add(masuk);
        getRootPane().setDefaultButton(masuk);
        return p;
    }

    /** Periksa isian ke database; kalau cocok, simpan akun lalu tutup dialog. */
    private void masuk() {
        String user = userField.getText();
        String sandi = new String(sandiField.getPassword());
        try {
            PenggunaDAO.HasilMasuk hasil = dao.masuk(user, sandi);
            if (hasil.pengguna() == null) {
                lblPesan.setText(hasil.pesan());        // tampil di dialog, tidak popup
                sandiField.setText("");
                sandiField.requestFocusInWindow();
                return;
            }
            pengguna = hasil.pengguna();
            dispose();
        } catch (SQLException ex) {
            gagalLogin(ex);
        }
    }

    /** Penanganan eror untuk masuk(): masalah database, bukan salah sandi. */
    private void gagalLogin(SQLException ex) {
        JOptionPane.showMessageDialog(this,
                "Tidak bisa memeriksa akun: " + Sql.pesanRamah(ex),
                "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
    }

    /** Akun hasil login (null kalau dibatalkan). */
    public Pengguna pengguna() {
        return pengguna;
    }

    /**
     * Buka dialog login dan kembalikan akunnya.
     *
     * @return akun yang berhasil masuk, atau null kalau pengguna membatalkan
     */
    public static Pengguna tanya(Frame owner) {
        LoginDialog d = new LoginDialog(owner);
        d.setVisible(true);
        return d.pengguna();
    }
}