package minimarket.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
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
 *   - TAMBAH (produk awal = null) : kode TIDAK diisi pengguna. Sistem yang
 *     membuatnya (P0001, P0002, ...) dari nomor id otomatis database.
 *   - UBAH   (produk awal != null): kolom kode ditampilkan terkunci, karena
 *     kode adalah penanda produk dan tidak ikut diubah ProdukDAO.ubah().
 *
 * Kolom kategori berupa dropdown berisi kategori yang SUDAH ADA di database
 * (dikirim pemanggil lewat konstruktor), jadi pengguna memilih - tidak mengetik.
 *
 * Hasil dibaca lewat {@link #hasil()} setelah dialog ditutup dengan Simpan.
 * Null berarti dibatalkan atau validasi gagal.
 */
public class ProdukDialog extends JDialog {

    /** Teks pilihan di dropdown kategori untuk "tidak memakai kategori". */
    public static final String KATEGORI_KOSONG = "(tanpa kategori)";

    /** Teks pilihan di dropdown satuan untuk "tidak memakai satuan". */
    public static final String SATUAN_KOSONG = "(tanpa satuan)";

    // ------- Kolom isian -------
    private final JTextField kodeField = new JTextField();
    private final JTextField namaField = new JTextField();
    private final JComboBox<String> kategoriCombo = new JComboBox<>();
    private final JComboBox<String> satuanCombo = new JComboBox<>();
    private final JTextField hargaBeliField = new JTextField();
    private final JTextField hargaJualField = new JTextField();
    private final JTextField stokField = new JTextField();

    /** True kalau sedang mengubah produk yang sudah ada. */
    private final boolean modeUbah;

    /** Produk hasil isian; null selama belum disimpan. */
    private Produk hasil;

    /**
     * Buka form. Kirim {@code awal = null} untuk menambah produk baru, atau
     * objek produk yang mau diubah. {@code daftarKategori} dan
     * {@code daftarSatuan} berisi nilai yang sudah ada di database (boleh
     * kosong) supaya pengguna memilih, tidak mengetik.
     */
    public ProdukDialog(Frame owner, Produk awal,
                        List<String> daftarKategori, List<String> daftarSatuan) {
        super(owner, awal == null ? "Tambah Produk" : "Ubah Produk - " + awal.kode(), true);
        this.modeUbah = awal != null;

        setLayout(new BorderLayout(0, 10));
        getRootPane().setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        add(buatIsian(awal, daftarKategori, daftarSatuan), BorderLayout.CENTER);
        add(buatTombol(), BorderLayout.SOUTH);

        pack();
        setMinimumSize(new Dimension(420, getHeight()));
        setLocationRelativeTo(owner);
    }

    /** Susun baris-baris isian; kalau mode ubah, isi nilainya dari produk awal. */
    private JPanel buatIsian(Produk awal, List<String> daftarKategori, List<String> daftarSatuan) {
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.setBackground(Color.WHITE);

        // Baris kode: mode ubah menampilkan kode terkunci, mode tambah cukup
        // memberi tahu bahwa kode dibuat sistem.
        if (modeUbah) {
            form.add(label("Kode barang (tetap)"));
            kodeField.setToolTipText("Kode produk, tidak bisa diubah");
            kodeField.setText(awal.kode());
            // Nimbus mengabaikan warna latar JTextField yang tidak opaque, jadi
            // setOpaque dulu supaya kolom terkunci benar-benar terlihat abu-abu.
            kodeField.setEditable(false);
            kodeField.setOpaque(true);
            kodeField.setBackground(new Color(0xE4E8E6));
            kodeField.setForeground(new Color(0x5A6B60));
            form.add(kodeField);
        } else {
            form.add(label("Kode barang"));
            JLabel otomatis = Theme.label("otomatis (dibuat sistem)", Theme.BODY,
                    new Color(0x5A6B60));
            otomatis.setToolTipText("Kode dibuat dari nomor id otomatis database, mis. P0142");
            form.add(otomatis);
        }

        form.add(label("Nama barang*"));
        form.add(namaField);

        // Kategori dan satuan sama-sama dropdown berisi nilai yang sudah ada.
        form.add(label("Kategori"));
        isiDropdown(kategoriCombo, daftarKategori, KATEGORI_KOSONG,
                awal == null ? "" : awal.kategori(), "Pilih kategori yang sudah ada");
        form.add(kategoriCombo);

        form.add(label("Satuan"));
        isiDropdown(satuanCombo, daftarSatuan, SATUAN_KOSONG,
                awal == null ? "" : awal.satuan(), "Pilih satuan: pcs, botol, kg, ...");
        form.add(satuanCombo);

        form.add(label("Harga beli"));
        hargaBeliField.setToolTipText("Boleh ditulis 12.500");
        form.add(hargaBeliField);

        form.add(label("Harga jual*"));
        hargaJualField.setToolTipText("Harga yang dibayar pelanggan");
        form.add(hargaJualField);

        form.add(label("Stok"));
        stokField.setToolTipText("Jumlah barang tersedia");
        form.add(stokField);

        // Mode ubah: nilai lain diisikan dari data lama.
        if (modeUbah) {
            namaField.setText(awal.nama());
            hargaBeliField.setText(String.valueOf(awal.hargaBeli()));
            hargaJualField.setText(String.valueOf(awal.hargaJual()));
            stokField.setText(String.valueOf(awal.stok()));
        }

        JPanel bungkus = new JPanel(new BorderLayout(0, 8));
        bungkus.setBackground(Color.WHITE);
        bungkus.add(form, BorderLayout.CENTER);
        bungkus.add(Theme.label("* wajib diisi; kode barang dibuat sistem", Theme.BODY,
                new Color(0x5A6B60)), BorderLayout.SOUTH);
        return bungkus;
    }

    /**
     * Isi sebuah dropdown dengan nilai yang sudah ada di database, diawali satu
     * pilihan "kosong" (mis. "(tanpa satuan)"). Nilai produk yang sedang
     * diubah selalu ikut dimasukkan walau belum ada di daftar, supaya tidak
     * hilang saat disimpan.
     *
     * @param combo    dropdown yang diisi
     * @param daftar   nilai yang dibaca dari database (boleh null/kosong)
     * @param kosong   teks pilihan untuk nilai kosong
     * @param pilihan  nilai yang harus terpilih (dari produk lama / kosong)
     * @param petunjuk tooltip singkat
     */
    private void isiDropdown(JComboBox<String> combo, List<String> daftar,
                             String kosong, String pilihan, String petunjuk) {
        combo.setEditable(false);                  // pengguna memilih, bukan mengetik
        combo.setToolTipText(petunjuk);
        combo.addItem(kosong);
        if (daftar != null) {
            for (String nilai : daftar) {
                if (nilai != null && !nilai.isBlank() && !sudahAda(combo, nilai)) {
                    combo.addItem(nilai);
                }
            }
        }
        String awal = pilihan == null ? "" : pilihan.strip();
        if (!awal.isEmpty() && !sudahAda(combo, awal)) {
            combo.addItem(awal);
        }
        combo.setSelectedItem(awal.isEmpty() ? kosong : awal);
    }

    /** Cek apakah teks sudah ada sebagai pilihan di dropdown. */
    private boolean sudahAda(JComboBox<String> combo, String nilai) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).equals(nilai)) {
                return true;
            }
        }
        return false;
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
     *
     * Kode barang tidak divalidasi lagi di mode tambah: nilainya kosong dan
     * diisi ProdukDAO setelah database menerbitkan nomor id.
     */
    private void simpan() {
        String kode = modeUbah ? kodeField.getText().strip() : "";
        String nama = namaField.getText().strip();

        // 1) Wajib isi.
        if (nama.isEmpty()) {
            pesan("Nama barang wajib diisi.");
            return;
        }
        if (modeUbah && kode.isEmpty()) {
            pesan("Kode barang tidak boleh kosong.");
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

        // 3) Kategori & satuan diambil dari dropdown; pilihan "kosong" = nilai kosong.
        String kategori = nilaiPilihan(kategoriCombo, KATEGORI_KOSONG);
        String satuan = nilaiPilihan(satuanCombo, SATUAN_KOSONG);

        // 4) Bentuk objek Produk (record immutable, jadi dibuat baru).
        hasil = new Produk(kode, nama,
                kategori,
                satuan,
                hargaBeli, hargaJual, stok);
        dispose();
    }

    /**
     * Baca nilai dropdown; pilihan "kosong" (mis. "(tanpa satuan)") diterjemahkan
     * menjadi teks kosong supaya tersimpan sebagai kolom kosong, bukan tanda itu.
     */
    private String nilaiPilihan(JComboBox<String> combo, String kosong) {
        Object pilihan = combo.getSelectedItem();
        String nilai = pilihan == null ? "" : pilihan.toString().strip();
        return kosong.equals(nilai) ? "" : nilai;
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