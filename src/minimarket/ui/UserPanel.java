package minimarket.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import minimarket.dao.PenggunaDAO;
import minimarket.db.Sql;
import minimarket.model.Pengguna;

/**
 * Tab Data User (khusus owner): daftar akun, tambah kasir, ubah akun, dan
 * aktif/nonaktifkan akun.
 *
 * Aturan yang dijaga di sini:
 *   - hanya bisa MENAMBAH akun kasir (tidak ada tombol untuk membuat owner);
 *   - tidak ada tombol Hapus - akun hanya dinonaktifkan, supaya riwayat
 *     transaksi lama tetap punya nama kasir yang jelas;
 *   - akun sendiri tidak bisa dinonaktifkan;
 *   - owner aktif terakhir tidak bisa dinonaktifkan (biar tidak terkunci di luar).
 */
public class UserPanel extends JPanel {

    private final PenggunaDAO dao = new PenggunaDAO();

    /** Akun yang sedang login (owner). Diperbarui kalau owner mengubah akunnya sendiri. */
    private Pengguna saya;

    /** Dipanggil setiap akun yang sedang login berubah, agar header ikut segar. */
    private final Consumer<Pengguna> saatSayaBerubah;

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Username", "Nama", "Peran", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int baris, int kolom) {
            return false;                     // tabel hanya untuk dibaca
        }
    };
    private final JTable tabel = new JTable(model);
    private final JLabel lblInfo = Theme.label(" ", Theme.BODY, Theme.TEKS);

    /** Hasil pembacaan terakhir; dipakai untuk mengambil baris terpilih. */
    private List<Pengguna> data = new ArrayList<>();

    /**
     * @param saya            akun owner yang sedang login
     * @param saatSayaBerubah callback saat akun itu sendiri diubah (header ikut diperbarui)
     */
    public UserPanel(Pengguna saya, Consumer<Pengguna> saatSayaBerubah) {
        this.saya = saya;
        this.saatSayaBerubah = saatSayaBerubah;
        setLayout(new BorderLayout(0, 8));
        setBackground(Theme.ABU_MUDA);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(buatToolbar(), BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);
        add(buatKaki(), BorderLayout.SOUTH);
        aturTabel();
        muat();
    }

    /** Tombol aksi di atas tabel. */
    private JPanel buatToolbar() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(Theme.garis(),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));

        JButton tambah = Theme.tombolUtama("+ Tambah Kasir");
        tambah.addActionListener(e -> tambahAkun());
        p.add(tambah);

        JButton ubah = Theme.tombolBiasa("Ubah");
        ubah.setToolTipText("Ubah username/nama, atau reset sandi akun terpilih");
        ubah.addActionListener(e -> ubahAkun());
        p.add(ubah);

        JButton aktif = Theme.tombolBiasa("Aktif / Nonaktif");
        aktif.setToolTipText("Nonaktifkan kasir yang berhenti, atau aktifkan kembali");
        aktif.addActionListener(e -> ubahStatusAktif());
        p.add(aktif);

        JButton muatUlang = Theme.tombolBiasa("Muat Ulang");
        muatUlang.setToolTipText("Baca ulang daftar akun dari database");
        muatUlang.addActionListener(e -> muat());
        p.add(muatUlang);

        JPanel bungkus = new JPanel(new BorderLayout());
        bungkus.setBackground(Color.WHITE);
        bungkus.add(p, BorderLayout.CENTER);
        return bungkus;
    }

    /** Baris bawah: keterangan jumlah akun dan pengingat aturan. */
    private JPanel buatKaki() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(Theme.garis(),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        p.add(lblInfo, BorderLayout.WEST);
        p.add(Theme.label("Akun tidak bisa dihapus - gunakan Nonaktifkan.",
                Theme.BODY, new Color(0x5A6B60)), BorderLayout.EAST);
        return p;
    }

    /** Pengaturan tampilan tabel: satu baris terpilih, lebar kolom nyaman. */
    private void aturTabel() {
        tabel.setRowHeight(26);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.getTableHeader().setReorderingAllowed(false);
        tabel.getColumnModel().getColumn(0).setPreferredWidth(140);
        tabel.getColumnModel().getColumn(1).setPreferredWidth(220);
        tabel.getColumnModel().getColumn(2).setPreferredWidth(90);
        tabel.getColumnModel().getColumn(3).setPreferredWidth(90);
    }

    /** Baca semua akun dari database lalu isikan ke tabel. */
    private void muat() {
        try {
            data = dao.semua();
            model.setRowCount(0);
            for (Pengguna p : data) {
                model.addRow(new Object[]{p.username(), p.nama(), p.labelPeran(),
                        p.labelStatus()});
            }
            long jumlahOwner = data.stream().filter(Pengguna::owner).count();
            lblInfo.setText(data.size() + " akun   |   " + jumlahOwner + " owner   |   "
                    + (data.size() - jumlahOwner) + " kasir");
        } catch (SQLException ex) {
            gagalMuat(ex);
        }
    }

    /** Penanganan eror untuk muat(). */
    private void gagalMuat(SQLException ex) {
        JOptionPane.showMessageDialog(this, "Gagal memuat daftar akun: " + Sql.pesanRamah(ex),
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    /** Akun pada baris terpilih, atau null kalau belum ada yang dipilih. */
    private Pengguna terpilih() {
        int baris = tabel.getSelectedRow();
        if (baris < 0 || baris >= data.size()) {
            return null;
        }
        return data.get(baris);
    }

    /** Buka form tambah kasir baru lalu simpan ke database. */
    private void tambahAkun() {
        UserDialog dlg = new UserDialog(jendela(), null);
        dlg.setVisible(true);
        UserDialog.Hasil hasil = dlg.hasil();
        if (hasil == null) {
            return;                            // dibatalkan / validasi gagal
        }
        try {
            // Peran dipaksa kasir: aplikasi tidak boleh membuat owner baru.
            dao.tambah(hasil.username(), hasil.nama(), Pengguna.KASIR, hasil.sandi());
            muat();
            lblInfo.setText("Akun kasir " + hasil.username() + " dibuat. "
                    + lblInfo.getText());
        } catch (SQLException ex) {
            gagalTambah(hasil, ex);
        } catch (IllegalArgumentException ex) {
            info(ex.getMessage());              // aturan sandi / peran
        }
    }

    /** Penanganan eror untuk tambahAkun(). */
    private void gagalTambah(UserDialog.Hasil hasil, SQLException ex) {
        JOptionPane.showMessageDialog(this,
                "Gagal menambah akun " + hasil.username() + ": " + Sql.pesanRamah(ex),
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Buka form ubah untuk akun terpilih: username & nama disimpan, sandi hanya
     * diganti kalau kolom sandi diisi.
     */
    private void ubahAkun() {
        Pengguna p = terpilih();
        if (p == null) {
            info("Pilih dulu satu akun di tabel.");
            return;
        }
        UserDialog dlg = new UserDialog(jendela(), p);
        dlg.setVisible(true);
        UserDialog.Hasil hasil = dlg.hasil();
        if (hasil == null) {
            return;
        }
        try {
            boolean terubah = dao.ubah(p.id(), hasil.username(), hasil.nama());
            if (!terubah) {
                info("Akun " + p.username() + " sudah tidak ada di database.");
                muat();
                return;
            }
            if (!hasil.sandi().isEmpty()) {
                dao.gantiSandi(p.id(), hasil.sandi());
            }
            muat();
            lblInfo.setText("Akun " + hasil.username() + " diperbarui. " + lblInfo.getText());

            // Kalau yang diubah adalah akun sendiri, segarkan header aplikasi.
            if (p.id() == saya.id()) {
                saya = new Pengguna(saya.id(), hasil.username(), hasil.nama(),
                        saya.peran(), saya.aktif());
                if (saatSayaBerubah != null) {
                    saatSayaBerubah.accept(saya);
                }
            }
        } catch (SQLException ex) {
            gagalUbah(hasil, ex);
        } catch (IllegalArgumentException ex) {
            info(ex.getMessage());              // aturan sandi
        }
    }

    /** Penanganan eror untuk ubahAkun(). */
    private void gagalUbah(UserDialog.Hasil hasil, SQLException ex) {
        JOptionPane.showMessageDialog(this,
                "Gagal mengubah akun " + hasil.username() + ": " + Sql.pesanRamah(ex),
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Aktifkan / nonaktifkan akun terpilih, dengan tiga penjagaan:
     * tidak boleh akun sendiri, tidak boleh owner aktif terakhir, dan selalu
     * lewat konfirmasi.
     */
    private void ubahStatusAktif() {
        Pengguna p = terpilih();
        if (p == null) {
            info("Pilih dulu satu akun di tabel.");
            return;
        }
        boolean mauAktif = !p.aktif();
        if (p.id() == saya.id()) {
            info("Akun sendiri tidak bisa dinonaktifkan. Minta owner lain, atau ubah sandi.");
            return;
        }
        try {
            if (!mauAktif && p.owner() && dao.hitungOwnerAktif() <= 1) {
                info("Owner aktif terakhir tidak bisa dinonaktifkan - nanti tidak ada yang bisa masuk.");
                return;
            }
            int jawab = JOptionPane.showConfirmDialog(this,
                    (mauAktif ? "Aktifkan" : "Nonaktifkan") + " akun " + p.username()
                    + " (" + p.nama() + ")?"
                    + (mauAktif ? "" : "\n\nAkun nonaktif tidak bisa login, tetapi riwayat "
                    + "transaksinya tetap tersimpan."),
                    "Konfirmasi", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (jawab != JOptionPane.YES_OPTION) {
                return;
            }
            if (!dao.setAktif(p.id(), mauAktif)) {
                info("Akun " + p.username() + " sudah tidak ada di database.");
            }
            muat();
        } catch (SQLException ex) {
            gagalAktif(p, ex);
        }
    }

    /** Penanganan eror untuk ubahStatusAktif(). */
    private void gagalAktif(Pengguna p, SQLException ex) {
        JOptionPane.showMessageDialog(this,
                "Gagal mengubah status akun " + p.username() + ": " + Sql.pesanRamah(ex),
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    /** Jendela induk untuk dialog (boleh null kalau panel belum terpasang). */
    private Frame jendela() {
        java.awt.Window w = SwingUtilities.getWindowAncestor(this);
        return w instanceof Frame f ? f : null;
    }

    /** Pesan informasi singkat. */
    private void info(String teks) {
        JOptionPane.showMessageDialog(this, teks, "Informasi",
                JOptionPane.INFORMATION_MESSAGE);
    }
}