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
import javax.swing.JTextField;

import minimarket.model.Produk;
import minimarket.util.Rupiah;

/**
 * Form input data produk (dialog modal) untuk tambah maupun ubah.
 *
 * Dua mode:
 *   - TAMBAH (produk awal = null) : kode boleh diisi bebas
 *   - UBAH   (produk awal != null): kolom kode dikunci, karena kode adalah
 *     kunci utama dan tidak ikut diubah oleh ProdukDAO.ubah()
 *
 * Hasil dibaca lewat {@link #hasil()} setelah dialog ditutup dengan Simpan.
 * Null berarti dibatalkan atau validasi gagal.
 */
public class ProdukDialog extends JDialog {

    // ------- Kolom isian -------
    private final JTextField kodeField = new JTextField();
    private final JTextField namaField = new JTextField();
    private final JTextField kategoriField = new JTextField();
    private final JTextField satuanField = new JTextField();
    private final JTextField hargaBeliField = new JTextField();
    private final JTextField hargaJualField = new JTextField();
    private final JTextField stokField = new JTextField();

    /** True kalau sedang mengubah produk yang sudah ada. */
    private final boolean modeUbah;

    /** Produk hasil isian; null selama belum disimpan. */
    private Produk hasil;

    /**
     * Buka form. Kirim {@code awal = null} untuk menambah produk baru, atau
     * objek produk yang mau diubah.
     */
    public ProdukDialog(Frame owner, Produk awal) {
        super(owner, awal == null ? "Tambah Produk" : "Ubah Produk - " + awal.kode(), true);
        this.modeUbah = awal != null;

        setLayout(new BorderLayout(0, 10));
        getRootPane().setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        add(buatIsian(awal), BorderLayout.CENTER);
        add(buatTombol(), BorderLayout.SOUTH);

        pack();
        setMinimumSize(new Dimension(420, getHeight()));
        setLocationRelativeTo(owner);
    }

    /** Susun baris-baris isian; kalau mode ubah, isi nilainya dari produk awal. */
    private JPanel buatIsian(Produk awal) {
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.setBackground(Color.WHITE);

        form.add(label(modeUbah ? "Kode barang (tetap)" : "Kode barang*"));
        kodeField.setToolTipText("Kunci utama, tidak bisa diubah setelah tersimpan");
        form.add(kodeField);

        form.add(label("Nama barang*"));
        form.add(namaField);

        form.add(label("Kategori"));
        form.add(kategoriField);

        form.add(label("Satuan"));
        satuanField.setToolTipText("mis. pcs, botol, kg");
        form.add(satuanField);

        form.add(label("Harga beli"));
        hargaBeliField.setToolTipText("Boleh ditulis 12.500");
        form.add(hargaBeliField);

        form.add(label("Harga jual*"));
        hargaJualField.setToolTipText("Harga yang dibayar pelanggan");
        form.add(hargaJualField);

        form.add(label("Stok"));
        stokField.setToolTipText("Jumlah barang tersedia");
        form.add(stokField);

        // Mode ubah: kode dikunci + semua nilai diisikan dari data lama.
        if (modeUbah) {
            kodeField.setText(awal.kode());
            // Nimbus mengabaikan warna latar JTextField yang tidak opaque, jadi
            // setOpaque dulu supaya kolom terkunci benar-benar terlihat abu-abu.
            kodeField.setEditable(false);
            kodeField.setOpaque(true);
            kodeField.setBackground(new Color(0xE4E8E6));
            kodeField.setForeground(new Color(0x5A6B60));
            namaField.setText(awal.nama());
            kategoriField.setText(awal.kategori() == null ? "" : awal.kategori());
            satuanField.setText(awal.satuan() == null ? "" : awal.satuan());
            hargaBeliField.setText(String.valueOf(awal.hargaBeli()));
            hargaJualField.setText(String.valueOf(awal.hargaJual()));
            stokField.setText(String.valueOf(awal.stok()));
        }

        JPanel bungkus = new JPanel(new BorderLayout(0, 8));
        bungkus.setBackground(Color.WHITE);
        bungkus.add(form, BorderLayout.CENTER);
        bungkus.add(Theme.label("* wajib diisi", Theme.BODY, new Color(0x5A6B60)),
                BorderLayout.SOUTH);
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

    /** Label kiri pada form. */
    private JLabel label(String teks) {
        return Theme.label(teks, Theme.BODY, Theme.TEKS);
    }

    /**
     * Validasi isian lalu bentuk objek Produk.
     * Kalau ada yang salah, tampilkan pesan dan dialog tetap terbuka.
     */
    private void simpan() {
        String kode = kodeField.getText().strip();
        String nama = namaField.getText().strip();

        // 1) Wajib isi.
        if (kode.isEmpty()) {
            pesan("Kode barang wajib diisi.");
            return;
        }
        if (nama.isEmpty()) {
            pesan("Nama barang wajib diisi.");
            return;
        }
        if (kode.length() > 20) {
            pesan("Kode barang maksimal 20 karakter.");
            return;
        }
        if (nama.length() > 120) {
            pesan("Nama barang maksimal 120 karakter.");
            return;
        }

        // 2) Angka: harga jual harus > 0, harga beli & stok tidak boleh negatif.
        int hargaBeli = Rupiah.parse(hargaBeliField.getText());
        int hargaJual = Rupiah.parse(hargaJualField.getText());
        int stok = Rupiah.parse(stokField.getText());
        if (hargaJual <= 0) {
            pesan("Harga jual harus lebih dari 0.");
            return;
        }
        if (hargaBeli < 0 || stok < 0) {
            pesan("Harga beli dan stok tidak boleh negatif.");
            return;
        }

        // 3) Bentuk objek Produk (record immutable, jadi dibuat baru).
        hasil = new Produk(kode, nama,
                kategoriField.getText().strip(),
                satuanField.getText().strip(),
                hargaBeli, hargaJual, stok);
        dispose();
    }

    /** Tampilkan pesan kesalahan validasi tanpa menutup form. */
    private void pesan(String teks) {
        JOptionPane.showMessageDialog(this, teks, "Isian belum benar", JOptionPane.WARNING_MESSAGE);
    }

    /** Produk hasil isian (null kalau dibatalkan). */
    public Produk hasil() {
        return hasil;
    }

    /** Apakah dialog sedang mengubah produk lama (bukan menambah). */
    public boolean modeUbah() {
        return modeUbah;
    }
}