package minimarket.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/**
 * Jendela utama aplikasi kasir minimarket.
 *
 * Berisi header (nama toko + jam berjalan) di atas, lalu tiga tab:
 * Kasir, Riwayat Transaksi, dan Data Produk.
 */
public class MainFrame extends JFrame {

    /** Format tampilan jam di header. */
    private static final DateTimeFormatter JAM = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy  HH:mm:ss");

    /** Rakit jendela: header + tiga tab, lalu atur ukuran dan posisi. */
    public MainFrame() {
        super("Toko Kita - Kasir Minimarket");
        setDefaultCloseOperation(EXIT_ON_CLOSE);       // tutup jendela = keluar aplikasi
        setMinimumSize(new Dimension(1100, 700));
        setLayout(new BorderLayout());

        add(buatHeader(), BorderLayout.NORTH);

        // Empat tab utama aplikasi.
        JTabbedPane tab = new JTabbedPane();
        tab.addTab("  Kasir  ", new KasirPanel());
        tab.addTab("  Riwayat Transaksi  ", new RiwayatPanel());
        tab.addTab("  Data Produk  ", new ProdukPanel());
        // Tab khusus JasperReports: laporan tampil di jendela aplikasi, PDF tetap bisa disimpan.
        tab.addTab("  Laporan  ", new LaporanPanel());
        add(tab, BorderLayout.CENTER);

        setSize(1280, 880);
        setLocationRelativeTo(null);                   // tampilkan di tengah layar
    }

    /** Bangun header: nama toko (kiri) dan jam berjalan (kanan). */
    private JPanel buatHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.HIJAU);
        header.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        // Bagian kiri: nama toko + alamat.
        JLabel nama = new JLabel("TOKO KITA");
        nama.setFont(Theme.JUDUL);
        nama.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Minimarket - Jl. Merdeka No. 17, Jakarta Pusat");
        sub.setFont(Theme.BODY);
        sub.setForeground(new Color(0xDDEFE3));

        JPanel kiri = new JPanel();
        kiri.setOpaque(false);
        kiri.setLayout(new javax.swing.BoxLayout(kiri, javax.swing.BoxLayout.Y_AXIS));
        kiri.add(nama);
        kiri.add(sub);
        header.add(kiri, BorderLayout.WEST);

        // Bagian kanan: jam berjalan, diperbarui tiap 1 detik oleh Timer.
        JLabel jam = new JLabel("", SwingConstants.RIGHT);
        jam.setFont(Theme.SUBJUDUL);
        jam.setForeground(Theme.KUNING);
        Timer t = new Timer(1000, e -> jam.setText(LocalDateTime.now().format(JAM)));
        t.start();
        jam.setText(LocalDateTime.now().format(JAM));

        JPanel kanan = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        kanan.setOpaque(false);
        kanan.add(jam);
        header.add(kanan, BorderLayout.EAST);

        return header;
    }
}
