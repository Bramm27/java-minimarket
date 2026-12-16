package minimarket.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

import minimarket.dao.TransaksiDAO;
import minimarket.db.Sql;
import minimarket.model.Transaksi;
import minimarket.report.Laporan;
import minimarket.util.Rupiah;
import minimarket.util.Struk;

/**
 * Panel riwayat transaksi: filter rentang tanggal + kata kunci, daftar
 * transaksi, ringkasan omzet, dan cetak ulang struk (klik 2x).
 */
public class RiwayatPanel extends JPanel {

    /** Format waktu pada kolom tabel. */
    private static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /** Format jam untuk penanda "dimuat ulang HH:mm:ss". */
    private static final DateTimeFormatter JAM = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final TransaksiDAO dao = new TransaksiDAO();

    // ------- Komponen filter -------
    private final JSpinner spDari = spinnerTanggal(LocalDate.now().minusDays(30)); // default 30 hari
    private final JSpinner spSampai = spinnerTanggal(LocalDate.now());
    private final JTextField cariField = new JTextField();                          // kata kunci
    private final JLabel lblRingkas = Theme.label("", Theme.SUBJUDUL, Theme.HIJAU_TUA);

    /** Model tabel riwayat; sel tidak boleh diedit. */
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"No. Struk", "Waktu", "Kasir", "Metode", "Item", "Total"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable tabel = new JTable(model);

    /** Hasil query terakhir; dipakai untuk memetakan baris tabel ke transaksi. */
    private List<Transaksi> data = List.of();

    /** Rakit panel (filter di atas, tabel di tengah, ringkasan di bawah) lalu muat data. */
    /**
     * True kalau akun yang login boleh mencetak laporan penjualan (owner).
     * Kasir tidak diberi tombolnya, karena laporan berisi rekap omzet.
     */
    private final boolean bolehLaporan;

    /** Panel untuk pengguna yang boleh mencetak laporan (dipakai uji/harness). */
    public RiwayatPanel() {
        this(true);
    }

    /**
     * @param bolehLaporan true hanya untuk owner; kasir tetap bisa melihat
     *                     riwayat dan membuka struk, tetapi tanpa cetak laporan
     */
    public RiwayatPanel(boolean bolehLaporan) {
        this.bolehLaporan = bolehLaporan;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setBackground(Theme.ABU_MUDA);

        add(buatFilter(), BorderLayout.NORTH);

        // Tabel riwayat + lebar kolom.
        tabel.setRowHeight(26);
        tabel.getTableHeader().setBackground(Theme.HIJAU);
        tabel.getTableHeader().setForeground(Color.WHITE);
        tabel.getColumnModel().getColumn(0).setPreferredWidth(150);
        tabel.getColumnModel().getColumn(1).setPreferredWidth(130);
        tabel.getColumnModel().getColumn(2).setPreferredWidth(90);
        tabel.getColumnModel().getColumn(3).setPreferredWidth(80);
        tabel.getColumnModel().getColumn(4).setPreferredWidth(60);
        tabel.getColumnModel().getColumn(5).setPreferredWidth(110);
        JScrollPane sp = new JScrollPane(tabel);
        sp.setBorder(Theme.garis());
        add(sp, BorderLayout.CENTER);

        // Baris bawah: ringkasan + petunjuk.
        JPanel bawah = new JPanel(new BorderLayout());
        bawah.setBackground(Theme.ABU_MUDA);
        bawah.add(lblRingkas, BorderLayout.WEST);
        JLabel petunjuk = Theme.label("Klik dua kali baris untuk lihat / cetak ulang struk.",
                Theme.BODY, new Color(0x5A6B60));
        bawah.add(petunjuk, BorderLayout.EAST);
        add(bawah, BorderLayout.SOUTH);

        // Klik 2x baris = buka struk.
        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    bukaStruk();
                }
            }
        });

        muat();      // isi tabel saat panel pertama dibuka
    }

    /** Bangun baris filter: rentang tanggal, no struk, tombol Cari/Semua/Lihat Struk. */
    private JPanel buatFilter() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(Theme.garis(),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));

        p.add(Theme.label("Dari", Theme.BODY, Theme.TEKS));
        p.add(spDari);
        p.add(Theme.label("Sampai", Theme.BODY, Theme.TEKS));
        p.add(spSampai);

        cariField.setPreferredSize(new Dimension(160, 28));
        cariField.setToolTipText("Cari nomor struk");
        p.add(Theme.label("No. struk", Theme.BODY, Theme.TEKS));
        p.add(cariField);

        JButton btnCari = Theme.tombolUtama("Cari");
        btnCari.addActionListener(e -> muat());
        p.add(btnCari);

        // "Muat Ulang": baca lagi tabel transaksi dari database tanpa mengubah
        // filter. Berguna kalau ada transaksi baru dari kasir lain / sesi lain.
        JButton btnMuatUlang = Theme.tombolBiasa("Muat Ulang");
        btnMuatUlang.setToolTipText("Baca ulang daftar transaksi terbaru dari database");
        btnMuatUlang.addActionListener(e -> muatUlang());
        p.add(btnMuatUlang);

        // "Semua":reset filter -> tampilkan seluruh transaksi (5 tahun terakhir).
        JButton btnSemua = Theme.tombolBiasa("Semua");
        btnSemua.addActionListener(e -> {
            cariField.setText("");
            spDari.setValue(Date.from(LocalDate.now().minusYears(5)
                    .atStartOfDay(ZoneId.systemDefault()).toInstant()));
            muat();
        });
        p.add(btnSemua);

        JButton btnStruk = Theme.tombolBiasa("Lihat Struk");
        btnStruk.addActionListener(e -> bukaStruk());
        p.add(btnStruk);

        // Cetak laporan penjualan PDF sesuai rentang tanggal yang aktif.
        // Tombol ini HANYA untuk owner: kasir tidak boleh mencetak laporan.
        if (bolehLaporan) {
            JButton btnLaporan = Theme.tombolUtama("Cetak Laporan PDF");
            btnLaporan.setToolTipText("Cetak laporan penjualan (khusus owner)");
            btnLaporan.addActionListener(e -> cetakLaporan());
            p.add(btnLaporan);
        }

        return p;
    }

    /** Buat JSpinner pemilih tanggal dengan editor format dd/MM/yyyy. */
    private JSpinner spinnerTanggal(LocalDate awal) {
        SpinnerDateModel m = new SpinnerDateModel(
                Date.from(awal.atStartOfDay(ZoneId.systemDefault()).toInstant()),
                null, null, java.util.Calendar.DAY_OF_MONTH);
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

    /**
     * Muat riwayat sesuai filter yang aktif ke tabel, sekaligus menghitung
     * total omzet untuk ringkasan di bawah.
     */
    private boolean muat() {
        try {
            data = dao.riwayat(tanggal(spDari), tanggal(spSampai), cariField.getText());
            model.setRowCount(0);
            int total = 0;
            for (Transaksi t : data) {
                model.addRow(new Object[]{
                        t.noStruk(), t.waktu().format(TGL), t.kasir(), t.metodeBayar(),
                        t.jmlItem() + " item / " + t.jmlQty() + " pcs",
                        Rupiah.rp(t.total())});
                total += t.total();
            }
            lblRingkas.setText(data.size() + " transaksi   |   omzet " + Rupiah.rp(total));
            return true;
        } catch (SQLException ex) {
            gagalMuatRiwayat(ex);
            return false;
        }
    }

    /**
     * Tombol "Muat Ulang": baca kembali daftar transaksi dari database dengan
     * filter yang sedang aktif (tanpa mengubah tanggal / no. struk), lalu
     * tempelkan jam pembacaan di baris ringkasan sebagai bukti data terbaru.
     */
    private void muatUlang() {
        if (muat()) {
            lblRingkas.setText(lblRingkas.getText() + "   |   dimuat ulang "
                    + LocalTime.now().format(JAM));
        }
    }

    /** Penanganan eror untuk muat(). */
    private void gagalMuatRiwayat(SQLException ex) {
        JOptionPane.showMessageDialog(this, "Gagal memuat riwayat: " + Sql.pesanRamah(ex),
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Buka struk transaksi yang dipilih: ambil data lengkap (termasuk rincian
     * item) dari database, susun teks struk, lalu tampilkan dialog struk.
     */
    private void bukaStruk() {
        int row = tabel.getSelectedRow();
        if (row < 0 || row >= data.size()) {
            JOptionPane.showMessageDialog(this, "Pilih satu transaksi dulu.",
                    "Informasi", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Transaksi ringkas = data.get(row);
        try {
            Transaksi lengkap = dao.detail(ringkas.id());   // ambil + rincian item
            if (lengkap == null) {
                JOptionPane.showMessageDialog(this, "Transaksi tidak ditemukan.",
                        "Informasi", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            new StrukDialog(javax.swing.SwingUtilities.getWindowAncestor(this) instanceof java.awt.Frame f
                    ? f : null, lengkap, Struk.susun(lengkap)).setVisible(true);
        } catch (SQLException ex) {
            gagalBukaStruk(ex);
        }
    }

    /** Penanganan eror untuk bukaStruk(). */
    private void gagalBukaStruk(SQLException ex) {
        JOptionPane.showMessageDialog(this, "Gagal membuka struk: " + Sql.pesanRamah(ex),
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Cetak laporan penjualan (PDF, JasperReports) untuk rentang tanggal yang
     * sedang dipakai di filter, lalu tampilkan lokasi berkasnya.
     */
    private void cetakLaporan() {
        if (!bolehLaporan) {                       // penjagaan kedua: kasir tidak boleh
            JOptionPane.showMessageDialog(this,
                    "Cetak laporan hanya untuk akun owner.",
                    "Tidak diizinkan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            java.nio.file.Path pdf = Laporan.cetakPenjualan(tanggal(spDari), tanggal(spSampai));
            JOptionPane.showMessageDialog(this, "Laporan PDF dibuat:\n" + pdf,
                    "Laporan Penjualan", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            gagalLaporan(ex);
        }
    }

    /** Penanganan eror untuk cetakLaporan(). */
    private void gagalLaporan(Exception ex) {
        JOptionPane.showMessageDialog(this,
                "Gagal membuat laporan: " + Sql.pesanRamah(ex)
                + "\n\nPastikan template laporan/*.jrxml ada.",
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }
}
