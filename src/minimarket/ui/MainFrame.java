package minimarket.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import javax.swing.Timer;

import minimarket.model.Pengguna;

/**
 * Jendela utama aplikasi kasir minimarket.
 *
 * Isi tab ditentukan oleh PERAN akun yang login:
 *   - kasir : Kasir, Riwayat Transaksi, Data Produk
 *   - owner : Riwayat Transaksi, Data Produk, Laporan, Data User
 *             (owner sengaja TIDAK diberi tab Kasir)
 *
 * Tombol "Keluar" di header menutup jendela ini lalu memunculkan form login
 * lagi (lihat Main), jadi pergantian kasir tidak perlu menutup aplikasi.
 */
public class MainFrame extends JFrame {

    /** Format tampilan jam di header. */
    private static final DateTimeFormatter JAM = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy  HH:mm:ss");

    /** Akun yang sedang login; bisa berubah kalau owner mengubah namanya sendiri. */
    private Pengguna pengguna;

    /** Label "Masuk sebagai ..." di header, diperbarui saat akun sendiri diubah. */
    private JLabel lblMasuk;

    /** Dijalankan saat tombol Keluar ditekan (disediakan Main). */
    private final Runnable saatKeluar;

    /**
     * @param pengguna  akun hasil login (menentukan tab yang dibangun)
     * @param saatKeluar aksi setelah jendela ditutup untuk ganti akun
     */
    public MainFrame(Pengguna pengguna, Runnable saatKeluar) {
        super("Toko Kita - Kasir Minimarket");
        this.pengguna = pengguna;
        this.saatKeluar = saatKeluar;
        // Tutup jendela = keluar aplikasi; tombol Keluar = logout (lihat buatHeader).
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 700));
        setLayout(new BorderLayout());

        add(buatHeader(), BorderLayout.NORTH);
        add(buatTab(), BorderLayout.CENTER);

        setSize(1280, 880);
        setLocationRelativeTo(null);                   // tampilkan di tengah layar
    }

    /**
     * Bangun tab sesuai peran. Dibuat sebagai method terpisah supaya aturan
     * akses terkumpul di satu tempat dan mudah diperiksa.
     */
    private JTabbedPane buatTab() {
        JTabbedPane tab = new JTabbedPane();
        if (pengguna.owner()) {
            // Owner: semua tab kecuali Kasir.
            tab.addTab("  Riwayat Transaksi  ", new RiwayatPanel(true));
            tab.addTab("  Data Produk  ", new ProdukPanel(true));
            tab.addTab("  Laporan  ", new LaporanPanel());
            tab.addTab("  Data User  ", new UserPanel(pengguna, this::akunSayaBerubah));
        } else {
            // Kasir: hanya transaksi penjualan + riwayat + data produk.
            // Argumen false = tanpa tombol cetak laporan (laporan khusus owner).
            tab.addTab("  Kasir  ", new KasirPanel(pengguna.nama()));
            tab.addTab("  Riwayat Transaksi  ", new RiwayatPanel(false));
            tab.addTab("  Data Produk  ", new ProdukPanel(false));
        }
        return tab;
    }

    /** Bangun header: nama toko, info akun yang login, jam berjalan, dan tombol Keluar. */
    private JPanel buatHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.HIJAU);
        header.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        // Bagian kiri: nama toko + alamat + siapa yang sedang masuk.
        JLabel nama = new JLabel("TOKO KITA");
        nama.setFont(Theme.JUDUL);
        nama.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Minimarket - Jl. Merdeka No. 17, Jakarta Pusat");
        sub.setFont(Theme.BODY);
        sub.setForeground(new Color(0xDDEFE3));

        lblMasuk = new JLabel(teksMasuk());
        lblMasuk.setFont(Theme.BODY);
        lblMasuk.setForeground(Theme.KUNING);

        JPanel kiri = new JPanel();
        kiri.setOpaque(false);
        kiri.setLayout(new javax.swing.BoxLayout(kiri, javax.swing.BoxLayout.Y_AXIS));
        kiri.add(nama);
        kiri.add(sub);
        kiri.add(lblMasuk);
        header.add(kiri, BorderLayout.WEST);

        // Bagian kanan: jam berjalan (Timer 1 detik) + tombol Keluar.
        JLabel jam = new JLabel("", SwingConstants.RIGHT);
        jam.setFont(Theme.SUBJUDUL);
        jam.setForeground(Theme.KUNING);
        Timer t = new Timer(1000, e -> jam.setText(LocalDateTime.now().format(JAM)));
        t.start();
        jam.setText(LocalDateTime.now().format(JAM));

        JButton keluar = Theme.tombolBiasa("Logout");
        keluar.setToolTipText("Keluar dari akun ini dan kembali ke form login");
        keluar.addActionListener(e -> keluar());

        JPanel kanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        kanan.setOpaque(false);
        kanan.add(jam);
        kanan.add(keluar);
        header.add(kanan, BorderLayout.EAST);

        return header;
    }

    /** Teks info akun di header, mis. "Masuk sebagai: Siti (Kasir)". */
    private String teksMasuk() {
        return "Masuk sebagai: " + pengguna.nama() + " (" + pengguna.labelPeran() + ")";
    }

    /**
     * Dipanggil UserPanel kalau owner mengubah akunnya sendiri, supaya header
     * langsung menampilkan nama/username yang baru.
     */
    private void akunSayaBerubah(Pengguna baru) {
        pengguna = baru;
        lblMasuk.setText(teksMasuk());
    }

    /** Konfirmasi lalu tutup jendela dan jalankan aksi ganti akun. */
    private void keluar() {
        int jawab = JOptionPane.showConfirmDialog(this,
                "Keluar dari akun " + pengguna.nama() + "?", "Konfirmasi Keluar",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (jawab != JOptionPane.YES_OPTION) {
            return;
        }
        dispose();
        if (saatKeluar != null) {
            saatKeluar.run();                  // Main menampilkan login lagi
        }
    }
}