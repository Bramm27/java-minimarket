package minimarket.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.LocalDate;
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
import minimarket.model.Transaksi;
import minimarket.util.Rupiah;
import minimarket.util.Struk;

/** Panel riwayat transaksi: filter tanggal, daftar transaksi, cetak ulang struk. */
public class RiwayatPanel extends JPanel {

    private static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final TransaksiDAO dao = new TransaksiDAO();

    private final JSpinner spDari = spinnerTanggal(LocalDate.now().minusDays(30));
    private final JSpinner spSampai = spinnerTanggal(LocalDate.now());
    private final JTextField cariField = new JTextField();
    private final JLabel lblRingkas = Theme.label("", Theme.SUBJUDUL, Theme.HIJAU_TUA);

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"No. Struk", "Waktu", "Kasir", "Metode", "Item", "Total"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable tabel = new JTable(model);
    private List<Transaksi> data = List.of();

    public RiwayatPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setBackground(Theme.ABU_MUDA);

        add(buatFilter(), BorderLayout.NORTH);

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

        JPanel bawah = new JPanel(new BorderLayout());
        bawah.setBackground(Theme.ABU_MUDA);
        bawah.add(lblRingkas, BorderLayout.WEST);
        JLabel petunjuk = Theme.label("Klik dua kali baris untuk lihat / cetak ulang struk.",
                Theme.BODY, new Color(0x5A6B60));
        bawah.add(petunjuk, BorderLayout.EAST);
        add(bawah, BorderLayout.SOUTH);

        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    bukaStruk();
                }
            }
        });

        muat();
    }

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

        return p;
    }

    private JSpinner spinnerTanggal(LocalDate awal) {
        SpinnerDateModel m = new SpinnerDateModel(
                Date.from(awal.atStartOfDay(ZoneId.systemDefault()).toInstant()),
                null, null, java.util.Calendar.DAY_OF_MONTH);
        JSpinner sp = new JSpinner(m);
        sp.setEditor(new JSpinner.DateEditor(sp, "dd/MM/yyyy"));
        sp.setPreferredSize(new Dimension(110, 28));
        return sp;
    }

    private LocalDate tanggal(JSpinner sp) {
        Date d = (Date) sp.getValue();
        return d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private void muat() {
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
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Gagal memuat riwayat: " + ex.getMessage(),
                    "Kesalahan", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void bukaStruk() {
        int row = tabel.getSelectedRow();
        if (row < 0 || row >= data.size()) {
            JOptionPane.showMessageDialog(this, "Pilih satu transaksi dulu.",
                    "Informasi", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Transaksi ringkas = data.get(row);
        try {
            Transaksi lengkap = dao.detail(ringkas.id());
            if (lengkap == null) {
                JOptionPane.showMessageDialog(this, "Transaksi tidak ditemukan.",
                        "Informasi", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            new StrukDialog(javax.swing.SwingUtilities.getWindowAncestor(this) instanceof java.awt.Frame f
                    ? f : null, lengkap, Struk.susun(lengkap)).setVisible(true);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Gagal membuka struk: " + ex.getMessage(),
                    "Kesalahan", JOptionPane.ERROR_MESSAGE);
        }
    }
}
