package uji;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import minimarket.dao.ProdukDAO;
import minimarket.dao.TransaksiDAO;
import minimarket.db.Database;
import minimarket.model.ItemKeranjang;
import minimarket.model.Produk;
import minimarket.model.Transaksi;
import minimarket.util.Hitung;
import minimarket.util.Rupiah;
import minimarket.util.Struk;

/**
 * Uji kasus tepi (edge case) yang tidak dicakup UjiAlur.
 * Jalankan di direktori kerja BERISI SALINAN data/minimarket.mv.db,
 * karena beberapa kasus sengaja merusak data:
 *
 *   cd /tmp/salinan && java -cp lib/h2-2.3.232.jar:/path/project/out uji.UjiTepi
 */
public final class UjiTepi {

    private static int lulus;
    private static final List<String> gagal = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        Database.init();
        ujiLebarStruk();
        ujiRupiahParse();
        ujiStokMinus();
        ujiNomorStrukSetelahHapus();
        ujiBatasRiwayat500();
        ujiDiskonPembulatan();
        ujiQtyNol();

        System.out.println("\n=== RINGKASAN: " + lulus + " lulus, " + gagal.size() + " gagal ===");
        for (String g : gagal) {
            System.out.println("GAGAL: " + g);
        }
        System.exit(gagal.isEmpty() ? 0 : 1);
    }

    private static void cek(String nama, boolean kondisi, String detail) {
        if (kondisi) {
            lulus++;
            System.out.println("[OK]    " + nama);
        } else {
            gagal.add(nama + " -> " + detail);
            System.out.println("[GAGAL] " + nama + " -> " + detail);
        }
    }

    // 1. Nama produk panjang (dataset punya nama 42-45 karakter) harus tetap 40 kolom.
    private static void ujiLebarStruk() throws SQLException {
        ProdukDAO dao = new ProdukDAO();
        String kode = null;
        for (Produk p : dao.semua()) {
            if (p.nama().length() > 40) {
                kode = p.kode();
                break;
            }
        }
        if (kode == null) {
            cek("lebar struk nama panjang", true, "tidak ada nama >40 char, dilewati");
            return;
        }
        Produk p = dao.cariKode(kode);
        Transaksi t = new Transaksi();
        t.setNoStruk("TRX-UJI-LEBAR");
        t.setWaktu(LocalDateTime.now());
        t.setKasir("Uji");
        t.setMetodeBayar("TUNAI");
        t.setSubtotal(p.hargaJual());
        t.setDiskon(0);
        t.setTotal(p.hargaJual());
        t.setBayar(p.hargaJual());
        t.setKembali(0);
        t.setItems(List.of(new Transaksi.ItemStruk(p.kode(), p.nama(), p.hargaJual(), 1, p.hargaJual())));

        String teks = Struk.susun(t);
        int maks = 0;
        String barisPanjang = "";
        for (String b : teks.split("\n")) {
            if (b.length() > maks) {
                maks = b.length();
                barisPanjang = b;
            }
        }
        cek("lebar struk nama panjang (maks 40)", maks <= Struk.LEBAR,
                "baris " + maks + " kolom: '" + barisPanjang + "'");
    }

    // 2. Rupiah.parse harus tahan input di luar jangkauan int (dibatasi, tidak melempar).
    private static void ujiRupiahParse() {
        try {
            int v = Rupiah.parse("99999999999");
            cek("Rupiah.parse angka raksasa dibatasi", v > 0 && v <= Hitung.MAKS_NOMINAL,
                    "tidak melempar, hasil " + v);
        } catch (RuntimeException e) {
            cek("Rupiah.parse angka raksasa dibatasi", false,
                    e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        cek("Rupiah.parse 'Rp 82.000' = 82000", Rupiah.parse("Rp 82.000") == 82000,
                "hasil " + Rupiah.parse("Rp 82.000"));
        cek("Rupiah.parse kosong = 0", Rupiah.parse("") == 0, "hasil " + Rupiah.parse(""));
        cek("Rupiah.parse huruf = 0", Rupiah.parse("abc") == 0, "hasil " + Rupiah.parse("abc"));
    }

    // 3. Stok tidak boleh jadi negatif walau qty melebihi stok (mis. dua kasir bersamaan).
    private static void ujiStokMinus() throws SQLException {
        ProdukDAO dao = new ProdukDAO();
        Produk p = dao.semua().get(0);
        int stokAwal = p.stok();
        int minta = stokAwal + 5;

        Transaksi t = new Transaksi();
        t.setNoStruk("TRX-UJI-STOK-" + System.nanoTime() % 100000);
        t.setWaktu(LocalDateTime.now());
        t.setKasir("Uji");
        t.setMetodeBayar("TUNAI");
        int total = p.hargaJual() * minta;
        t.setSubtotal(total);
        t.setDiskon(0);
        t.setTotal(total);
        t.setBayar(total);
        t.setKembali(0);
        List<ItemKeranjang> items = new ArrayList<>();
        items.add(new ItemKeranjang(p, minta));

        boolean ditolak = false;
        try {
            new TransaksiDAO().simpan(t, items);
        } catch (SQLException | IllegalArgumentException e) {
            ditolak = true;
        }
        Produk sesudah = dao.cariKode(p.kode());
        cek("stok tidak boleh negatif", ditolak && sesudah.stok() >= 0,
                "ditolak=" + ditolak + ", stok " + stokAwal + " -> " + sesudah.stok()
                        + " (minta " + minta + ")");
    }

    // 4. Nomor struk dihitung dari COUNT(*) sehingga bisa bentrok setelah ada baris dihapus.
    private static void ujiNomorStrukSetelahHapus() throws SQLException {
        TransaksiDAO dao = new TransaksiDAO();
        LocalDateTime waktu = LocalDateTime.of(2031, 1, 1, 10, 0);
        String n1 = dao.nomorStrukBaru(waktu);
        String n2 = dao.nomorStrukBaru(waktu);
        cek("nomor struk stabil sebelum insert", n1.equals(n2), n1 + " vs " + n2);

        try (Connection c = Database.connect(); Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO transaksi (no_struk, waktu, kasir, metode_bayar, subtotal,"
                    + " diskon, total, bayar, kembali) VALUES ('" + n1 + "', TIMESTAMP '2031-01-01 10:00:00',"
                    + " 'Uji', 'TUNAI', 0, 0, 0, 0, 0)");
            st.executeUpdate("INSERT INTO transaksi (no_struk, waktu, kasir, metode_bayar, subtotal,"
                    + " diskon, total, bayar, kembali) VALUES ('TRX-20310101-0002', TIMESTAMP '2031-01-01 10:01:00',"
                    + " 'Uji', 'TUNAI', 0, 0, 0, 0, 0)");
            // hapus baris kedua -> COUNT(*) kembali 1, nomor berikutnya jadi 0002 (bentrok)
            st.executeUpdate("DELETE FROM transaksi WHERE no_struk = 'TRX-20310101-0002'");
        }
        String n3 = dao.nomorStrukBaru(waktu);
        cek("nomor struk unik setelah hapus", !n3.equals(n1), "nomor berikutnya " + n3
                + " (sudah dipakai " + n1 + ") -> bentrok UNIQUE saat simpan");
        try (Connection c = Database.connect(); Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM transaksi WHERE no_struk LIKE 'TRX-20310101-%'");
        }
    }

    // 5. riwayat() dibatasi LIMIT 500 tanpa memberi tahu pemanggil.
    private static void ujiBatasRiwayat500() throws SQLException {
        TransaksiDAO dao = new TransaksiDAO();
        try (Connection c = Database.connect()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO transaksi (no_struk, waktu, kasir,"
                    + " metode_bayar, subtotal, diskon, total, bayar, kembali)"
                    + " VALUES (?, TIMESTAMP '2032-02-02 08:00:00', 'Uji', 'TUNAI', 1000, 0, 1000, 1000, 0)")) {
                for (int i = 1; i <= 520; i++) {
                    ps.setString(1, "TRX-UJI-BULK-" + i);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            c.commit();
            c.setAutoCommit(true);
        }
        List<Transaksi> hasil = dao.riwayat(java.time.LocalDate.of(2032, 2, 2),
                java.time.LocalDate.of(2032, 2, 2), null);
        long omzet = 0;
        for (Transaksi t : hasil) {
            omzet += t.total();
        }
        cek("riwayat menampilkan semua 520 baris", hasil.size() == 520,
                "hanya " + hasil.size() + " baris, omzet terbaca " + omzet
                        + " dari seharusnya 520000 (under-report)");
        try (Connection c = Database.connect(); Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM transaksi WHERE no_struk LIKE 'TRX-UJI-BULK-%'");
        }
    }

    // 6. Diskon 5% tidak boleh melebihi 5% (dulu dibulatkan ke ratusan, 1.000 jadi 100).
    private static void ujiDiskonPembulatan() {
        int[][] kasus = {{1000, 50}, {10000, 500}, {2000, 100}};
        for (int[] k : kasus) {
            int subtotal = k[0];
            int harap = k[1];
            int dapat = Hitung.diskonMember(subtotal);
            cek("diskon 5% untuk subtotal " + subtotal, dapat == harap,
                    "dapat " + dapat + ", seharusnya " + harap
                            + (dapat > subtotal * 5 / 100 ? " (lebih besar dari 5%)" : ""));
        }
    }

    // 7. Item dengan qty 0 masih bisa masuk keranjang lewat setQty.
    private static void ujiQtyNol() throws SQLException {
        Produk p = new ProdukDAO().semua().get(0);
        ItemKeranjang it = new ItemKeranjang(p, 1);
        it.setQty(0);
        cek("qty item tidak boleh 0", it.qty() >= 1, "setQty(0) diterima, subtotal " + it.subtotal());
    }
}
