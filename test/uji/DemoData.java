package uji;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import minimarket.dao.ProdukDAO;
import minimarket.dao.TransaksiDAO;
import minimarket.db.Database;
import minimarket.model.ItemKeranjang;
import minimarket.model.Produk;
import minimarket.model.Transaksi;

/**
 * Isi riwayat transaksi contoh (30 transaksi dalam 14 hari terakhir) supaya
 * tab Riwayat tidak kosong saat program pertama kali didemokan.
 * Jalankan: java -cp lib/h2-2.3.232.jar:out uji.DemoData
 */
public final class DemoData {

    public static void main(String[] args) throws Exception {
        Database.init();
        ProdukDAO produkDAO = new ProdukDAO();
        TransaksiDAO dao = new TransaksiDAO();
        List<Produk> semua = produkDAO.semua();
        Random rnd = new Random(20261118L);

        String[] kasir = {"Siti", "Budi", "Rina"};
        String[] metode = {"TUNAI", "TUNAI", "QRIS", "DEBIT"};

        int dibuat = 0;
        for (int i = 0; i < 30; i++) {
            LocalDateTime waktu = LocalDateTime.now()
                    .minusDays(rnd.nextInt(14))
                    .withHour(8 + rnd.nextInt(12))
                    .withMinute(rnd.nextInt(60))
                    .withSecond(rnd.nextInt(60));

            int jmlItem = 1 + rnd.nextInt(4);
            List<ItemKeranjang> items = new ArrayList<>();
            for (int j = 0; j < jmlItem; j++) {
                Produk p = semua.get(rnd.nextInt(semua.size()));
                if (p.stok() < 3) {
                    continue;
                }
                int qty = 1 + rnd.nextInt(Math.min(3, p.stok() - 1));
                items.add(new ItemKeranjang(p, qty));
            }
            if (items.isEmpty()) {
                continue;
            }

            int subtotal = items.stream().mapToInt(ItemKeranjang::subtotal).sum();
            boolean member = rnd.nextInt(4) == 0;
            int diskon = member ? (int) (Math.round(subtotal * 0.05 / 100.0) * 100) : 0;
            int total = subtotal - diskon;
            String mtd = metode[rnd.nextInt(metode.length)];
            int bayar = "TUNAI".equals(mtd) ? ((total + 4999) / 5000) * 5000 : total;

            Transaksi t = new Transaksi();
            t.setNoStruk(dao.nomorStrukBaru(waktu));
            t.setWaktu(waktu);
            t.setKasir(kasir[rnd.nextInt(kasir.length)]);
            t.setMetodeBayar(mtd);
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
            dao.simpan(t, items);
            dibuat++;
        }
        System.out.println("transaksi contoh dibuat: " + dibuat);
        System.out.println("total transaksi di DB   : " + dao.riwayat(null, null, null).size());
    }
}
