package minimarket.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

import minimarket.dao.ProdukDAO;
import minimarket.dao.TransaksiDAO;
import minimarket.model.ItemKeranjang;
import minimarket.model.Produk;
import minimarket.model.Transaksi;
import minimarket.util.Hitung;
import minimarket.util.Rupiah;
import minimarket.util.Struk;

/** Panel kasir: input barang, keranjang, pembayaran, dan cetak struk. */
public class KasirPanel extends JPanel {

    private final ProdukDAO produkDAO = new ProdukDAO();
    private final TransaksiDAO transaksiDAO = new TransaksiDAO();

    private final JTextField kodeField = new JTextField();
    private final JSpinner qtySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
    private final JTextField kasirField = new JTextField("Siti");

    private final DefaultTableModel modelKeranjang = new DefaultTableModel(
            new Object[]{"Kode", "Nama Barang", "Harga", "Qty", "Subtotal"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable tabelKeranjang = new JTable(modelKeranjang);
    private final List<ItemKeranjang> keranjang = new ArrayList<>();

    private final JLabel lblSubtotal = Theme.label("Rp 0", Theme.BODY, Theme.TEKS);
    private final JLabel lblDiskon = Theme.label("Rp 0", Theme.BODY, Theme.MERAH);
    private final JLabel lblTotal = Theme.label("Rp 0", Theme.TOTAL, Theme.HIJAU_TUA);
    private final JLabel lblKembali = Theme.label("Rp 0", Theme.SUBJUDUL, Theme.TEKS);
    private final JLabel lblStatus = Theme.label("Siap menerima transaksi.", Theme.BODY, Theme.HIJAU_TUA);

    private final JCheckBox chkMember = new JCheckBox("Member (diskon 5%)");
    private final JComboBox<String> metode = new JComboBox<>(new String[]{"TUNAI", "QRIS", "DEBIT"});
    private final JTextField bayarField = new JTextField();

    public KasirPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setBackground(Theme.ABU_MUDA);

        add(buatPanelInput(), BorderLayout.NORTH);
        add(buatTengah(), BorderLayout.CENTER);
        add(lblStatus, BorderLayout.SOUTH);

        kodeField.addActionListener(e -> tambahDariInput());
        chkMember.addActionListener(e -> hitungTotal());
        metode.addActionListener(e -> hitungTotal());
        bayarField.addActionListener(e -> bayar());
    }

    private JPanel buatPanelInput() {
        JPanel p = new JPanel(new BorderLayout(8, 6));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(Theme.garis(),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));

        JLabel judul = Theme.label("Input Barang", Theme.SUBJUDUL, Theme.HIJAU_TUA);
        p.add(judul, BorderLayout.NORTH);

        JPanel baris = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        baris.setBackground(Color.WHITE);
        baris.add(Theme.label("Kode / barcode:", Theme.BODY, Theme.TEKS));
        kodeField.setPreferredSize(new Dimension(220, 30));
        kodeField.setToolTipText("Scan barcode atau ketik kode lalu Enter");
        baris.add(kodeField);
        baris.add(Theme.label("Qty:", Theme.BODY, Theme.TEKS));
        qtySpinner.setPreferredSize(new Dimension(60, 30));
        baris.add(qtySpinner);

        JButton tambah = Theme.tombolUtama("Tambah");
        tambah.addActionListener(e -> tambahDariInput());
        baris.add(tambah);

        JButton cari = Theme.tombolBiasa("Cari Nama...");
        cari.addActionListener(e -> cariNama());
        baris.add(cari);

        baris.add(Theme.label("Kasir:", Theme.BODY, Theme.TEKS));
        kasirField.setPreferredSize(new Dimension(120, 30));
        baris.add(kasirField);

        p.add(baris, BorderLayout.CENTER);
        return p;
    }

    private JSplitPane buatTengah() {
        tabelKeranjang.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelKeranjang.setRowHeight(26);
        tabelKeranjang.getTableHeader().setBackground(Theme.HIJAU);
        tabelKeranjang.getTableHeader().setForeground(Color.WHITE);
        JScrollPane spKeranjang = new JScrollPane(tabelKeranjang);
        spKeranjang.setBorder(Theme.garis());

        JPanel kiri = new JPanel(new BorderLayout(0, 6));
        kiri.setBackground(Theme.ABU_MUDA);
        kiri.add(Theme.label("Keranjang Belanja", Theme.SUBJUDUL, Theme.HIJAU_TUA), BorderLayout.NORTH);
        kiri.add(spKeranjang, BorderLayout.CENTER);

        JPanel aksi = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        aksi.setBackground(Theme.ABU_MUDA);
        JButton plus = Theme.tombolBiasa("+1");
        JButton minus = Theme.tombolBiasa("-1");
        JButton hapus = Theme.tombolBiasa("Hapus Item");
        JButton kosong = Theme.tombolBiasa("Kosongkan");
        plus.addActionListener(e -> ubahQty(1));
        minus.addActionListener(e -> ubahQty(-1));
        hapus.addActionListener(e -> hapusItem());
        kosong.addActionListener(e -> {
            if (!keranjang.isEmpty() && JOptionPane.showConfirmDialog(this,
                    "Kosongkan keranjang?", "Konfirmasi",
                    JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                keranjang.clear();
                refresh();
            }
        });
        aksi.add(plus);
        aksi.add(minus);
        aksi.add(hapus);
        aksi.add(kosong);
        kiri.add(aksi, BorderLayout.SOUTH);

        JSplitPane sp = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, kiri, buatPanelBayar());
        sp.setResizeWeight(0.62);
        sp.setBorder(null);
        sp.setDividerSize(8);
        return sp;
    }

    private JPanel buatPanelBayar() {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(Theme.garis(),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        p.setPreferredSize(new Dimension(320, 400));

        JPanel isi = new PanelGulir(4);
        isi.setBackground(Color.WHITE);
        isi.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 4));

        isi.add(Theme.label("RINGKASAN PEMBAYARAN", Theme.SUBJUDUL, Theme.HIJAU_TUA));
        isi.add(barisRingkas("Subtotal", lblSubtotal));
        isi.add(barisRingkas("Diskon", lblDiskon));
        isi.add(chkMember);
        isi.add(Theme.label("TOTAL", Theme.SUBJUDUL, Theme.TEKS));
        isi.add(lblTotal);

        isi.add(Theme.label("Metode bayar", Theme.BODY, Theme.TEKS));
        metode.setBackground(Color.WHITE);
        isi.add(metode);

        isi.add(Theme.label("Uang diterima", Theme.BODY, Theme.TEKS));
        bayarField.setPreferredSize(new Dimension(200, 32));
        bayarField.setHorizontalAlignment(SwingConstants.RIGHT);
        isi.add(bayarField);

        JPanel cepat = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        cepat.setBackground(Color.WHITE);
        JButton pas = Theme.tombolBiasa("Uang pas");
        pas.addActionListener(e -> bayarField.setText(String.valueOf(total())));
        JButton lima = Theme.tombolBiasa("50rb");
        lima.addActionListener(e -> bayarField.setText("50000"));
        JButton seratus = Theme.tombolBiasa("100rb");
        seratus.addActionListener(e -> bayarField.setText("100000"));
        cepat.add(pas);
        cepat.add(lima);
        cepat.add(seratus);
        isi.add(cepat);

        isi.add(barisRingkas("Kembali", lblKembali));

        p.add(buatGulirRingkas(isi), BorderLayout.CENTER);

        JButton btnBayar = Theme.tombolUtama("BAYAR & CETAK STRUK");
        btnBayar.setPreferredSize(new Dimension(280, 48));
        btnBayar.addActionListener(e -> bayar());
        p.add(btnBayar, BorderLayout.SOUTH);
        return p;
    }

    /** Bungkus ringkasan; scrollbar hanya dipasang kalau isinya memang tidak muat. */
    private JScrollPane buatGulirRingkas(JPanel isi) {
        JScrollPane sp = new JScrollPane(isi,
                JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.getViewport().setBackground(Color.WHITE);
        sp.getVerticalScrollBar().setUnitIncrement(16);

        Runnable sesuaikan = () -> {
            int butuh = isi.getPreferredSize().height;
            int ada = sp.getViewport().getExtentSize().height;
            if (ada <= 0) {
                return;
            }
            int kebijakan = butuh > ada
                    ? JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED
                    : JScrollPane.VERTICAL_SCROLLBAR_NEVER;
            if (sp.getVerticalScrollBarPolicy() != kebijakan) {
                sp.setVerticalScrollBarPolicy(kebijakan);
            }
        };
        sp.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                sesuaikan.run();
            }
        });
        javax.swing.SwingUtilities.invokeLater(sesuaikan);
        return sp;
    }

    private JPanel barisRingkas(String label, JLabel nilai) {
        JPanel b = new JPanel(new BorderLayout());
        b.setBackground(Color.WHITE);
        b.add(Theme.label(label, Theme.BODY, Theme.TEKS), BorderLayout.WEST);
        nilai.setHorizontalAlignment(SwingConstants.RIGHT);
        b.add(nilai, BorderLayout.EAST);
        return b;
    }

    // ---------- aksi ----------

    private void tambahDariInput() {
        String kunci = kodeField.getText().strip();
        if (kunci.isEmpty()) {
            return;
        }
        int qty = (Integer) qtySpinner.getValue();
        try {
            Produk p = produkDAO.cariKode(kunci);
            if (p == null) {
                List<Produk> hasil = produkDAO.cariNama(kunci, 40);
                if (hasil.isEmpty()) {
                    info("Produk '" + kunci + "' tidak ditemukan.");
                    return;
                }
                if (hasil.size() == 1) {
                    p = hasil.get(0);
                } else {
                    p = pilihDariDaftar(hasil, kunci);
                    if (p == null) {
                        return;
                    }
                }
            }
            tambah(p, qty);
            kodeField.setText("");
            qtySpinner.setValue(1);
            kodeField.requestFocusInWindow();
        } catch (SQLException ex) {
            error("Gagal membaca produk: " + ex.getMessage());
        }
    }

    private void cariNama() {
        String kata = JOptionPane.showInputDialog(this, "Kata kunci nama barang:", "Cari Barang",
                JOptionPane.PLAIN_MESSAGE);
        if (kata == null || kata.isBlank()) {
            return;
        }
        try {
            List<Produk> hasil = produkDAO.cariNama(kata, 60);
            if (hasil.isEmpty()) {
                info("Tidak ada produk yang cocok dengan '" + kata + "'.");
                return;
            }
            Produk p = pilihDariDaftar(hasil, kata);
            if (p != null) {
                tambah(p, (Integer) qtySpinner.getValue());
            }
        } catch (SQLException ex) {
            error("Gagal mencari produk: " + ex.getMessage());
        }
    }

    private void tambah(Produk p, int qty) {
        ItemKeranjang ada = null;
        for (ItemKeranjang it : keranjang) {
            if (it.kode().equals(p.kode())) {
                ada = it;
                break;
            }
        }
        int qtyTotal = qty + (ada == null ? 0 : ada.qty());
        if (qtyTotal > p.stok()) {
            info("Stok " + p.nama() + " hanya " + p.stok() + " " + p.satuan() + ".");
            return;
        }
        if (ada == null) {
            keranjang.add(new ItemKeranjang(p, qty));
        } else {
            ada.setQty(qtyTotal);
        }
        refresh();
        lblStatus.setText("Ditambahkan: " + p.nama() + " x" + qty);
    }

    private void ubahQty(int delta) {
        int row = tabelKeranjang.getSelectedRow();
        if (row < 0) {
            info("Pilih dulu item di keranjang.");
            return;
        }
        ItemKeranjang it = keranjang.get(row);
        int baru = it.qty() + delta;
        if (baru < 1) {
            hapusItem();
            return;
        }
        if (baru > it.produk().stok()) {
            info("Stok hanya " + it.produk().stok() + ".");
            return;
        }
        it.setQty(baru);
        refresh();
        tabelKeranjang.setRowSelectionInterval(row, row);
    }

    private void hapusItem() {
        int row = tabelKeranjang.getSelectedRow();
        if (row < 0) {
            return;
        }
        keranjang.remove(row);
        refresh();
    }

    private int subtotal() {
        int s = 0;
        for (ItemKeranjang it : keranjang) {
            s += it.subtotal();
        }
        return s;
    }

    private int diskon() {
        return chkMember.isSelected() ? Hitung.diskonMember(subtotal()) : 0;
    }

    private int total() {
        return subtotal() - diskon();
    }

    private void hitungTotal() {
        lblSubtotal.setText(Rupiah.rp(subtotal()));
        lblDiskon.setText("-" + Rupiah.rp(diskon()));
        lblTotal.setText(Rupiah.rp(total()));
        int bayar = Rupiah.parse(bayarField.getText());
        int kembali = bayar - total();
        lblKembali.setText(Rupiah.rp(Math.max(0, kembali)));
        lblKembali.setForeground(kembali < 0 ? Theme.MERAH : Theme.TEKS);
        if ("QRIS".equals(metode.getSelectedItem()) || "DEBIT".equals(metode.getSelectedItem())) {
            bayarField.setText(String.valueOf(total()));
        }
    }

    private void refresh() {
        modelKeranjang.setRowCount(0);
        for (ItemKeranjang it : keranjang) {
            modelKeranjang.addRow(new Object[]{
                    it.kode(), it.nama(), Rupiah.angka(it.harga()),
                    it.qty(), Rupiah.angka(it.subtotal())});
        }
        hitungTotal();
    }

    private void bayar() {
        if (keranjang.isEmpty()) {
            info("Keranjang masih kosong.");
            return;
        }
        int total = total();
        int bayar = "TUNAI".equals(metode.getSelectedItem())
                ? Rupiah.parse(bayarField.getText())
                : total;
        if ("TUNAI".equals(metode.getSelectedItem()) && bayar < total) {
            info("Uang diterima kurang dari total. Kurang " + Rupiah.rp(total - bayar) + ".");
            return;
        }
        try {
            LocalDateTime sekarang = LocalDateTime.now();
            Transaksi t = new Transaksi();
            t.setNoStruk(transaksiDAO.nomorStrukBaru(sekarang));
            t.setWaktu(sekarang);
            t.setKasir(kasirField.getText().isBlank() ? "Kasir" : kasirField.getText().strip());
            t.setMetodeBayar((String) metode.getSelectedItem());
            t.setSubtotal(subtotal());
            t.setDiskon(diskon());
            t.setTotal(total);
            t.setBayar(bayar);
            t.setKembali(bayar - total);

            List<Transaksi.ItemStruk> itemStruk = new ArrayList<>();
            for (ItemKeranjang it : keranjang) {
                itemStruk.add(new Transaksi.ItemStruk(
                        it.kode(), it.nama(), it.harga(), it.qty(), it.subtotal()));
            }
            t.setItems(itemStruk);

            transaksiDAO.simpan(t, keranjang);

            String teks = Struk.susun(t);
            new StrukDialog(javax.swing.SwingUtilities.getWindowAncestor(this) instanceof java.awt.Frame f
                    ? f : null, t, teks).setVisible(true);

            keranjang.clear();
            chkMember.setSelected(false);
            bayarField.setText("");
            refresh();
            lblStatus.setText("Transaksi " + t.noStruk() + " tersimpan. Total " + Rupiah.rp(total) + ".");
        } catch (SQLException ex) {
            error("Gagal menyimpan transaksi: " + ex.getMessage());
        }
    }

    private Produk pilihDariDaftar(List<Produk> daftar, String kata) {
        DefaultTableModel m = new DefaultTableModel(
                new Object[]{"Kode", "Nama", "Kategori", "Harga", "Stok"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        for (Produk p : daftar) {
            m.addRow(new Object[]{p.kode(), p.nama(), p.kategori(),
                    Rupiah.angka(p.hargaJual()), p.stok()});
        }
        JTable tabel = new JTable(m);
        tabel.setRowHeight(24);
        JDialog dlg = new JDialog(javax.swing.SwingUtilities.getWindowAncestor(this),
                "Hasil pencarian: " + kata, JDialog.ModalityType.APPLICATION_MODAL);
        dlg.setLayout(new BorderLayout(0, 8));
        dlg.getRootPane().setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        dlg.add(new JScrollPane(tabel), BorderLayout.CENTER);

        final Produk[] pilihan = new Produk[1];
        JButton pilih = Theme.tombolUtama("Pilih");
        JButton batal = Theme.tombolBiasa("Batal");
        Runnable ambil = () -> {
            int r = tabel.getSelectedRow();
            if (r >= 0) {
                pilihan[0] = daftar.get(r);
                dlg.dispose();
            } else {
                JOptionPane.showMessageDialog(dlg, "Pilih dulu baris produknya.",
                        "Informasi", JOptionPane.INFORMATION_MESSAGE);
            }
        };
        pilih.addActionListener(e -> ambil.run());
        batal.addActionListener(e -> dlg.dispose());
        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    ambil.run();
                }
            }
        });
        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bawah.add(batal);
        bawah.add(pilih);
        dlg.add(bawah, BorderLayout.SOUTH);
        dlg.setSize(680, 420);
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
        return pilihan[0];
    }

    private void info(String pesan) {
        JOptionPane.showMessageDialog(this, pesan, "Informasi", JOptionPane.INFORMATION_MESSAGE);
    }

    private void error(String pesan) {
        JOptionPane.showMessageDialog(this, pesan, "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }
}
