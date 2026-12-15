package uji;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import minimarket.dao.ProdukDAO;
import minimarket.dao.TransaksiDAO;
import minimarket.db.Database;
import minimarket.model.ItemKeranjang;
import minimarket.model.Produk;
import minimarket.model.Transaksi;
import minimarket.util.Rupiah;
import minimarket.util.Struk;

/**
 * Uji alur utama TANPA GUI (smoke test):
 * init database -> cek dataset -> simpan transaksi -> potong stok ->
 * baca riwayat -> susun struk -> uji penolakan input salah.
 *
 * Jalankan: java -cp "lib/*:out" uji.UjiAlur
 * Menulis 1 transaksi nyata ke database (nomor struk hari ini).
 */
public final class UjiAlur {

    public static void main(String[] args) throws Exception {
        Database.init();

        // --- 1. Baca data master & tampilkan ringkasan dataset ---
        ProdukDAO produkDAO = new ProdukDAO();
        List<Produk> semua = produkDAO.semua();
        System.out.println("produk di DB      : " + semua.size());
        System.out.println("total stok        : " + semua.stream().mapToInt(Produk::stok).sum());
        System.out.println("kategori          : " + semua.stream()
                .map(Produk::kategori).distinct().sorted().toList());

        // Ambil dua contoh produk: pertama dan tengah daftar.
        Produk p1 = semua.get(0);
        Produk p2 = semua.get(semua.size() / 2);
        System.out.println("contoh 1          : " + p1.kode() + " " + p1.nama()
                + " @ " + Rupiah.rp(p1.hargaJual()) + " stok " + p1.stok());
        System.out.println("contoh 2          : " + p2.kode() + " " + p2.nama()
                + " @ " + Rupiah.rp(p2.hargaJual()) + " stok " + p2.stok());

        int stokAwal = p1.stok();       // untuk verifikasi stok berkurang

        // --- 2. Susun keranjang uji: p1 x2 + p2 x1 ---
        List<ItemKeranjang> items = new ArrayList<>();
        items.add(new ItemKeranjang(p1, 2));
        items.add(new ItemKeranjang(p2, 1));

        int subtotal = items.stream().mapToInt(ItemKeranjang::subtotal).sum();
        int diskon = 0;
        int total = subtotal - diskon;

        // --- 3. Simpan transaksi; uang dibulatkan ke atas per 50rb ---
        TransaksiDAO dao = new TransaksiDAO();
        LocalDateTime now = LocalDateTime.now();
        int bayar = (int) (Math.ceil(total / 50000.0) * 50000);
        Transaksi t = new Transaksi();
        t.setNoStruk(dao.nomorStrukBaru(now));
        t.setWaktu(now);
        t.setKasir("Uji Otomatis");
        t.setMetodeBayar("TUNAI");
        t.setSubtotal(subtotal);
        t.setDiskon(diskon);
        t.setTotal(total);
        t.setBayar(bayar);
        t.setKembali(bayar - total);
        List<Transaksi.ItemStruk> is = new ArrayList<>();
        for (ItemKeranjang it : items) {
            is.add(new Transaksi.ItemStruk(it.kode(), it.nama(), it.harga(), it.qty(), it.subtotal()));
        }
        t.setItems(is);

        long id = dao.simpan(t, items);
        System.out.println("transaksi tersimpan: id=" + id + " no=" + t.noStruk()
                + " total=" + Rupiah.rp(total) + " kembali=" + Rupiah.rp(t.kembali()));

        // --- 4. Cek stok berkurang tepat 2 ---
        int stokAkhir = produkDAO.cariKode(p1.kode()).stok();
        System.out.println("stok " + p1.kode() + "  : " + stokAwal + " -> " + stokAkhir
                + (stokAkhir == stokAwal - 2 ? "  OK" : "  SALAH"));

        // --- 5. Baca balik transaksi (detail + riwayat) ---
        Transaksi balik = dao.detail(id);
        System.out.println("detail item       : " + balik.items().size() + " baris");
        System.out.println("riwayat terakhir  : " + dao.riwayat(null, null, t.noStruk()).size() + " transaksi");

        // --- 6. Susun struk & pastikan tak ada baris > 40 kolom ---
        System.out.println("---- STRUK ----");
        System.out.println(Struk.susun(balik));
        System.out.println("---- LEBAR BARIS ----");
        for (String line : Struk.susun(balik).split("\n")) {
            if (line.length() > Struk.LEBAR) {
                System.out.println("TERLALU PANJANG (" + line.length() + "): " + line);
            }
        }

        // --- 7. Uji penolakan input tidak valid (harus IllegalArgumentException) ---
        System.out.println("---- UJI PENOLAKAN ----");
        Transaksi kurang = new Transaksi();
        kurang.setNoStruk(dao.nomorStrukBaru(now));
        kurang.setWaktu(now);
        kurang.setKasir("Uji Otomatis");
        kurang.setMetodeBayar("TUNAI");
        kurang.setSubtotal(subtotal);
        kurang.setDiskon(0);
        kurang.setTotal(total);
        kurang.setBayar(total - 1000);      // sengaja kurang 1000
        kurang.setKembali(-1000);
        try {
            dao.simpan(kurang, items);
            System.out.println("uang kurang       : TIDAK DITOLAK (SALAH)");
        } catch (IllegalArgumentException e) {
            System.out.println("uang kurang       : ditolak  OK  (" + e.getMessage() + ")");
        }
        try {
            dao.simpan(t, List.of());       // keranjang kosong
            System.out.println("keranjang kosong  : TIDAK DITOLAK (SALAH)");
        } catch (IllegalArgumentException e) {
            System.out.println("keranjang kosong  : ditolak  OK");
        }

        System.out.println("selesai");
    }
}
