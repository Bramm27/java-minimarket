package minimarket.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

import minimarket.dao.ProdukDAO;
import minimarket.model.Produk;
import minimarket.util.Rupiah;

/** Panel daftar produk + stok (data master dari dataset). */
public class ProdukPanel extends JPanel {

    private final ProdukDAO dao = new ProdukDAO();
    private final JTextField cariField = new JTextField();
    private final JLabel lblInfo = Theme.label("", Theme.SUBJUDUL, Theme.HIJAU_TUA);

    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Kode", "Nama Barang", "Kategori", "Satuan", "Harga Beli", "Harga Jual", "Stok"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable tabel = new JTable(model);

    public ProdukPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setBackground(Theme.ABU_MUDA);

        JPanel atas = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        atas.setBackground(Color.WHITE);
        atas.setBorder(BorderFactory.createCompoundBorder(Theme.garis(),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        cariField.setPreferredSize(new Dimension(220, 28));
        cariField.setToolTipText("Kosongkan untuk menampilkan semua produk");
        atas.add(Theme.label("Cari produk", Theme.BODY, Theme.TEKS));
        atas.add(cariField);
        JButton btnCari = Theme.tombolUtama("Cari");
        btnCari.addActionListener(e -> muat());
        atas.add(btnCari);
        JButton btnMuat = Theme.tombolBiasa("Muat Ulang");
        btnMuat.addActionListener(e -> {
            cariField.setText("");
            muat();
        });
        atas.add(btnMuat);
        cariField.addActionListener(e -> muat());
        add(atas, BorderLayout.NORTH);

        tabel.setRowHeight(26);
        tabel.getTableHeader().setBackground(Theme.HIJAU);
        tabel.getTableHeader().setForeground(Color.WHITE);
        int[] lebar = {110, 320, 130, 70, 100, 100, 60};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }
        JScrollPane sp = new JScrollPane(tabel);
        sp.setBorder(Theme.garis());
        add(sp, BorderLayout.CENTER);

        JPanel bawah = new JPanel(new BorderLayout());
        bawah.setBackground(Theme.ABU_MUDA);
        bawah.add(lblInfo, BorderLayout.WEST);
        bawah.add(Theme.label("Stok berkurang otomatis setiap transaksi kasir.",
                Theme.BODY, new Color(0x5A6B60)), BorderLayout.EAST);
        add(bawah, BorderLayout.SOUTH);

        muat();
    }

    private void muat() {
        try {
            String kata = cariField.getText().strip();
            List<Produk> data = kata.isEmpty() ? dao.semua() : dao.cariNama(kata, 500);
            model.setRowCount(0);
            int totalStok = 0;
            for (Produk p : data) {
                model.addRow(new Object[]{
                        p.kode(), p.nama(), p.kategori(), p.satuan(),
                        Rupiah.angka(p.hargaBeli()), Rupiah.angka(p.hargaJual()), p.stok()});
                totalStok += p.stok();
            }
            lblInfo.setText(data.size() + " produk   |   total stok " + Rupiah.angka(totalStok) + " pcs");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Gagal memuat produk: " + ex.getMessage(),
                    "Kesalahan", JOptionPane.ERROR_MESSAGE);
        }
    }
}
