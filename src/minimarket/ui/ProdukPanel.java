package minimarket.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.ArrayList;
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
import minimarket.db.Sql;
import minimarket.model.Produk;
import minimarket.report.Laporan;
import minimarket.util.Rupiah;

/**
 * Panel data master produk: daftar + pencarian + <b>CRUD</b> (tambah, ubah,
 * hapus) + cetak laporan stok.
 *
 * Tabel bersifat read-only (tidak bisa diedit langsung di sel); perubahan
 * dilakukan lewat dialog {@link ProdukDialog} agar validasi terkumpul di satu
 * tempat. Kode produk tidak bisa diubah setelah tersimpan karena dipakai
 * sebagai kunci utama.
 */
public class ProdukPanel extends JPanel {

    private final ProdukDAO dao = new ProdukDAO();
    private final JTextField cariField = new JTextField();                          // kata kunci
    private final JLabel lblInfo = Theme.label("", Theme.SUBJUDUL, Theme.HIJAU_TUA); // ringkasan bawah

    /** Teks pilihan dropdown kategori untuk "tampilkan semua kategori". */
    private static final String SEMUA_KATEGORI = "(semua kategori)";

    /** Dropdown saring kategori: mengubah isi tabel tanpa memuat ulang database. */
    private final javax.swing.JComboBox<String> saringKategori =
            new javax.swing.JComboBox<>();

    /** Model tabel produk; sel tidak boleh diedit (ubah lewat dialog). */
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Kode", "Nama Barang", "Kategori", "Satuan", "Harga Beli", "Harga Jual", "Stok"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable tabel = new JTable(model);

    /** Hasil query terakhir; dipakai memetakan baris tabel ke objek Produk. */
    private List<Produk> data = List.of();

    /**
     * Baris yang SEDANG ditampilkan (hasil saring kategori atas {@link #data}).
     * Terpisah dari {@code data} supaya memilih kategori tidak perlu query ulang.
     */
    private List<Produk> tampil = List.of();

    /** Penjaga saat dropdown kategori sedang diisi ulang (cegah saring berulang). */
    private boolean sedangIsiKategori;

    /**
     * True kalau akun yang login boleh mencetak laporan stok (owner).
     * Kasir tidak diberi tombolnya, karena laporan memuat nilai beli/jual stok.
     */
    private final boolean bolehLaporan;

    /** Rakit panel (baris cari di atas, tabel di tengah, ringkasan di bawah) lalu muat data. */
    public ProdukPanel() {
        this(true);
    }

    /**
     * @param bolehLaporan true hanya untuk owner. Kasir tetap bisa melihat,
     *                     menambah, mengubah, dan menghapus produk, tetapi
     *                     tidak diberi tombol cetak laporan stok.
     */
    public ProdukPanel(boolean bolehLaporan) {
        this.bolehLaporan = bolehLaporan;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setBackground(Theme.ABU_MUDA);

        // Baris atas: kolom cari + tombol Cari & Muat Ulang.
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
            cariField.setText("");       // reset filter -> tampil semua
            saringKategori.setSelectedIndex(0);
            muat();
        });
        atas.add(btnMuat);
        cariField.addActionListener(e -> muat());   // Enter = cari

        // Saring per kategori: mengubah isi tabel seketika, tanpa memuat ulang
        // dari database (data yang sudah dibaca disaring di memori).
        atas.add(Theme.label("Kategori", Theme.BODY, Theme.TEKS));
        saringKategori.setPreferredSize(new Dimension(170, 28));
        saringKategori.setToolTipText("Tampilkan produk dari satu kategori saja");
        saringKategori.addActionListener(e -> terapkanSaring());
        atas.add(saringKategori);

        // Tombol CRUD data master.
        JButton btnTambah = Theme.tombolUtama("+ Tambah");
        btnTambah.addActionListener(e -> tambahProduk());
        atas.add(btnTambah);
        JButton btnUbah = Theme.tombolBiasa("Ubah");
        btnUbah.addActionListener(e -> ubahProduk());
        atas.add(btnUbah);
        JButton btnHapus = Theme.tombolBiasa("Hapus");
        btnHapus.addActionListener(e -> hapusProduk());
        atas.add(btnHapus);

        // Cetak laporan stok (PDF, JasperReports) - hanya untuk owner.
        if (bolehLaporan) {
            JButton btnLaporan = Theme.tombolUtama("Cetak Laporan Stok");
            btnLaporan.setToolTipText("Cetak laporan stok (khusus owner)");
            btnLaporan.addActionListener(e -> cetakLaporan());
            atas.add(btnLaporan);
        }

        add(atas, BorderLayout.NORTH);
        // Tabel produk + lebar kolom.
        tabel.setRowHeight(26);
        tabel.getTableHeader().setBackground(Theme.HIJAU);
        tabel.getTableHeader().setForeground(Color.WHITE);
        int[] lebar = {110, 320, 130, 70, 100, 100, 60};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }
        // Klik 2x satu baris = buka form ubah.
        tabel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    ubahProduk();
                }
            }
        });
        JScrollPane sp = new JScrollPane(tabel);
        sp.setBorder(Theme.garis());
        add(sp, BorderLayout.CENTER);

        // Baris bawah: ringkasan jumlah produk + catatan stok.
        JPanel bawah = new JPanel(new BorderLayout());
        bawah.setBackground(Theme.ABU_MUDA);
        bawah.add(lblInfo, BorderLayout.WEST);
        bawah.add(Theme.label("Stok berkurang otomatis setiap transaksi kasir.",
                Theme.BODY, new Color(0x5A6B60)), BorderLayout.EAST);
        add(bawah, BorderLayout.SOUTH);

        muat();      // isi tabel saat panel pertama dibuka
    }

    /**
     * Muat data produk dari database (semua, atau hasil pencarian nama kalau
     * kolom cari diisi), lalu perbarui pilihan kategori dan isi tabel.
     *
     * Penyaringan kategori TIDAK query ulang: dilakukan di {@link #terapkanSaring()}
     * atas hasil yang sudah dibaca, jadi memilih kategori terasa seketika.
     */
    private void muat() {
        try {
            String kata = cariField.getText().strip();
            data = kata.isEmpty() ? dao.semua() : dao.cariNama(kata, 500);
            isiPilihanKategori();
            terapkanSaring();
        } catch (SQLException ex) {
            gagalMuat(ex);
        }
    }

    /**
     * Isi dropdown saring dengan kategori yang benar-benar ada pada hasil
     * pembacaan terakhir (bukan seluruh isi tabel), supaya tidak ada pilihan
     * kosong. Pilihan yang sedang aktif dipertahankan kalau masih tersedia.
     *
     * Flag {@code sedangIsiKategori} mencegah listener dropdown ikut menyaring
     * di tengah proses pengisian.
     */
    private void isiPilihanKategori() {
        sedangIsiKategori = true;
        try {
            Object dipilih = saringKategori.getSelectedItem();
            saringKategori.removeAllItems();
            saringKategori.addItem(SEMUA_KATEGORI);

            List<String> kategori = new ArrayList<>();
            for (Produk p : data) {
                String k = p.kategori() == null ? "" : p.kategori().strip();
                if (!k.isEmpty() && !kategori.contains(k)) {
                    kategori.add(k);
                }
            }
            kategori.sort(String.CASE_INSENSITIVE_ORDER);   // A-Z biar mudah dicari
            for (String k : kategori) {
                saringKategori.addItem(k);
            }

            // Kembalikan pilihan sebelumnya kalau kategorinya masih ada.
            if (dipilih != null) {
                for (int i = 0; i < saringKategori.getItemCount(); i++) {
                    if (saringKategori.getItemAt(i).equals(dipilih)) {
                        saringKategori.setSelectedIndex(i);
                        return;
                    }
                }
            }
            saringKategori.setSelectedIndex(0);              // "(semua kategori)"
        } finally {
            sedangIsiKategori = false;
        }
    }

    /**
     * Saring {@link #data} menurut kategori terpilih lalu isi tabel + ringkasan
     * bawah. Dipanggil saat dropdown kategori berubah dan setelah data dimuat.
     */
    private void terapkanSaring() {
        if (sedangIsiKategori) {
            return;                                          // sedang mengisi pilihan
        }
        Object pilihan = saringKategori.getSelectedItem();
        String kategori = pilihan == null ? SEMUA_KATEGORI : pilihan.toString();
        boolean semua = SEMUA_KATEGORI.equals(kategori);

        tampil = new ArrayList<>();
        for (Produk p : data) {
            String k = p.kategori() == null ? "" : p.kategori().strip();
            if (semua || k.equalsIgnoreCase(kategori)) {
                tampil.add(p);
            }
        }

        model.setRowCount(0);
        int totalStok = 0;
        for (Produk p : tampil) {
            model.addRow(new Object[]{
                    p.kode(), p.nama(), p.kategori(), p.satuan(),
                    Rupiah.angka(p.hargaBeli()), Rupiah.angka(p.hargaJual()), p.stok()});
            totalStok += p.stok();
        }
        lblInfo.setText(tampil.size() + " produk"
                + (semua ? "" : " kategori " + kategori)
                + "   |   total stok " + Rupiah.angka(totalStok) + " pcs");
    }

    /** Penanganan eror untuk muat(). */
    private void gagalMuat(SQLException ex) {
        JOptionPane.showMessageDialog(this, "Gagal memuat produk: " + Sql.pesanRamah(ex),
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Buka form tambah produk. Kalau disimpan, produk dikirim ke database lalu
     * tabel dimuat ulang dan baris baru disorot. Kode produk dibuat sistem,
     * jadi yang dicatat di pesan info adalah kode hasil dari DAO.
     */
    private void tambahProduk() {
        ProdukDialog dlg = new ProdukDialog(jendela(), null, kategoriTersedia(), satuanTersedia());
        dlg.setVisible(true);
        Produk baru = dlg.hasil();
        if (baru == null) {
            return;                       // dibatalkan / validasi gagal
        }
        try {
            String kodeBaru = dao.tambah(baru);
            muat();
            lblInfo.setText("Produk " + kodeBaru + " ditambahkan. " + lblInfo.getText());
        } catch (SQLException ex) {
            gagalTambah(baru, ex);
        }
    }

    /**
     * Daftar kategori yang sudah ada, untuk isi dropdown di form. Kalau
     * pembacaan gagal (mis. server database mati), dropdown dibuka dengan
     * pilihan "(tanpa kategori)" saja supaya form tetap bisa dipakai.
     */
    private List<String> kategoriTersedia() {
        return amanDibaca(() -> dao.daftarKategori(), "Daftar kategori tidak terbaca: ");
    }

    /**
     * Daftar satuan yang sudah ada (pcs, botol, kg, ...), untuk dropdown satuan.
     * Sama seperti kategori: kalau gagal dibaca, dropdown tetap bisa dibuka.
     */
    private List<String> satuanTersedia() {
        return amanDibaca(() -> dao.daftarSatuan(), "Daftar satuan tidak terbaca: ");
    }

    /**
     * Jalankan pembacaan daftar pilihan dropdown; kalau database bermasalah,
     * tampilkan pesan ramah dan kembalikan daftar kosong (form jangan sampai
     * gagal dibuka hanya karena daftar pilihan tidak terbaca).
     */
    private List<String> amanDibaca(PembacaDaftar baca, String awalanPesan) {
        try {
            return baca.ambil();
        } catch (SQLException ex) {
            info(awalanPesan + Sql.pesanRamah(ex));
            return List.of();
        }
    }

    /** Fungsi kecil untuk membaca daftar pilihan dari DAO (biar try/catch-nya satu). */
    private interface PembacaDaftar {
        List<String> ambil() throws SQLException;
    }

    /** Penanganan eror untuk tambahProduk(). Kode belum tentu ada, jadi sebut namanya. */
    private void gagalTambah(Produk p, SQLException ex) {
        JOptionPane.showMessageDialog(this,
                "Gagal menambah produk " + p.nama() + ": " + Sql.pesanRamah(ex),
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    /** Buka form ubah untuk baris terpilih, simpan perubahan, lalu muat ulang. */
    private void ubahProduk() {
        Produk p = produkTerpilih();
        if (p == null) {
            info("Pilih dulu satu produk di tabel.");
            return;
        }
        ProdukDialog dlg = new ProdukDialog(jendela(), p, kategoriTersedia(), satuanTersedia());
        dlg.setVisible(true);
        Produk hasil = dlg.hasil();
        if (hasil == null) {
            return;
        }
        try {
            if (!dao.ubah(hasil)) {
                info("Produk " + p.kode() + " sudah tidak ada di database.");
            }
            muat();
            lblInfo.setText("Produk " + hasil.kode() + " diperbarui. " + lblInfo.getText());
        } catch (SQLException ex) {
            gagalUbah(hasil, ex);
        }
    }

    /** Penanganan eror untuk ubahProduk(). */
    private void gagalUbah(Produk p, SQLException ex) {
        JOptionPane.showMessageDialog(this,
                "Gagal mengubah produk " + p.kode() + ": " + Sql.pesanRamah(ex),
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    /** Hapus produk terpilih setelah konfirmasi, lalu muat ulang tabel. */
    private void hapusProduk() {
        Produk p = produkTerpilih();
        if (p == null) {
            info("Pilih dulu satu produk yang mau dihapus.");
            return;
        }
        int jawab = JOptionPane.showConfirmDialog(this,
                "Hapus produk " + p.kode() + " - " + p.nama() + "?\n\n"
                + "Riwayat penjualan lama tidak ikut terhapus (struk menyimpan salinan nama & harga).",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (jawab != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (dao.hapus(p.kode())) {
                muat();
                lblInfo.setText("Produk " + p.kode() + " dihapus. " + lblInfo.getText());
            } else {
                info("Produk " + p.kode() + " sudah tidak ada di database.");
            }
        } catch (SQLException ex) {
            gagalHapus(p, ex);
        }
    }

    /** Penanganan eror untuk hapusProduk(). */
    private void gagalHapus(Produk p, SQLException ex) {
        JOptionPane.showMessageDialog(this,
                "Gagal menghapus produk " + p.kode() + ": " + Sql.pesanRamah(ex),
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    /** Produk pada baris yang sedang dipilih; null kalau tidak ada pilihan. */
    private Produk produkTerpilih() {
        int row = tabel.getSelectedRow();
        if (row < 0 || row >= tampil.size()) {
            return null;
        }
        return tampil.get(row);
    }

    /** Ambil Frame induk untuk penempatan dialog; null kalau tidak ada. */
    private java.awt.Frame jendela() {
        return javax.swing.SwingUtilities.getWindowAncestor(this) instanceof java.awt.Frame f ? f : null;
    }

    /** Tampilkan pesan informasi singkat. */
    private void info(String pesan) {
        JOptionPane.showMessageDialog(this, pesan, "Informasi", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Cetak laporan stok seluruh produk (PDF, JasperReports) - khusus owner. */
    private void cetakLaporan() {
        if (!bolehLaporan) {                       // penjagaan kedua: kasir tidak boleh
            JOptionPane.showMessageDialog(this,
                    "Cetak laporan hanya untuk akun owner.",
                    "Tidak diizinkan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            java.nio.file.Path pdf = Laporan.cetakStok();
            JOptionPane.showMessageDialog(this, "Laporan stok PDF dibuat:\n" + pdf,
                    "Laporan Stok", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            gagalLaporan(ex);
        }
    }

    /** Penanganan eror untuk cetakLaporan(). */
    private void gagalLaporan(Exception ex) {
        JOptionPane.showMessageDialog(this,
                "Gagal membuat laporan stok: " + Sql.pesanRamah(ex)
                + "\n\nPastikan template laporan/*.jrxml ada.",
                "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }
}
