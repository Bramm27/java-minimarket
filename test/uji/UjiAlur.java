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

/** Uji alur tanpa GUI: init DB, cek dataset, simpan transaksi, baca riwayat, susun struk. */
public final class UjiAlur {

    public static void main(String[] args) throws Exception {
        Database.init();

        ProdukDAO produkDAO = new ProdukDAO();
        List<Produk> semua = produkDAO.semua();
        System.out.println("produk di DB      : " + semua.size());
        System.out.println("total stok        : " + semua.stream().mapToInt(Produk::stok).sum());
        System.out.println("kategori          : " + semua.stream()
                .map(Produk::kategori).distinct().sorted().toList());

        Produk p1 = semua.get(0);
        Produk p2 = semua.get(semua.size() / 2);
        System.out.println("contoh 1          : " + p1.kode() + " " + p1.nama()
                + " @ " + Rupiah.rp(p1.hargaJual()) + " stok " + p1.stok());
        System.out.println("contoh 2          : " + p2.kode() + " " + p2.nama()
                + " @ " + Rupiah.rp(p2.hargaJual()) + " stok " + p2.stok());

        int stokAwal = p1.stok();

        List<ItemKeranjang> items = new ArrayList<>();
        items.add(new ItemKeranjang(p1, 2));
        items.add(new ItemKeranjang(p2, 1));

        int subtotal = items.stream().mapToInt(ItemKeranjang::subtotal).sum();
        int diskon = 0;
        int total = subtotal - diskon;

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

        int stokAkhir = produkDAO.cariKode(p1.kode()).stok();
        System.out.println("stok " + p1.kode() + "  : " + stokAwal + " -> " + stokAkhir
                + (stokAkhir == stokAwal - 2 ? "  OK" : "  SALAH"));

        Transaksi balik = dao.detail(id);
        System.out.println("detail item       : " + balik.items().size() + " baris");
        System.out.println("riwayat terakhir  : " + dao.riwayat(null, null, t.noStruk()).size() + " transaksi");

        System.out.println("---- STRUK ----");
        System.out.println(Struk.susun(balik));
        System.out.println("---- LEBAR BARIS ----");
        for (String line : Struk.susun(balik).split("\n")) {
            if (line.length() > Struk.LEBAR) {
                System.out.println("TERLALU PANJANG (" + line.length() + "): " + line);
            }
        }
        System.out.println("---- UJI PENOLAKAN ----");
        Transaksi kurang = new Transaksi();
        kurang.setNoStruk(dao.nomorStrukBaru(now));
        kurang.setWaktu(now);
        kurang.setKasir("Uji Otomatis");
        kurang.setMetodeBayar("TUNAI");
        kurang.setSubtotal(subtotal);
        kurang.setDiskon(0);
        kurang.setTotal(total);
        kurang.setBayar(total - 1000);
        kurang.setKembali(-1000);
        try {
            dao.simpan(kurang, items);
            System.out.println("uang kurang       : TIDAK DITOLAK (SALAH)");
        } catch (IllegalArgumentException e) {
            System.out.println("uang kurang       : ditolak  OK  (" + e.getMessage() + ")");
        }
        try {
            dao.simpan(t, List.of());
            System.out.println("keranjang kosong  : TIDAK DITOLAK (SALAH)");
        } catch (IllegalArgumentException e) {
            System.out.println("keranjang kosong  : ditolak  OK");
        }

        System.out.println("selesai");
    }
}
