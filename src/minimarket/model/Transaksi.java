package minimarket.model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Satu transaksi penjualan beserta rincian itemnya.
 *
 * Dipakai di dua peran:
 *   - saat menyimpan: diisi KasirPanel lalu dikirim ke TransaksiDAO.simpan()
 *   - saat membaca:  hasil query riwayat/detail di TransaksiDAO
 *
 * Kolom `jmlItem`/`jmlQty` hanya terisi pada hasil query riwayat (untuk
 * menampilkan ringkasan), bukan bagian dari data transaksi yang disimpan.
 */
public class Transaksi {

    // ------- Data utama transaksi (sesuai kolom tabel transaksi) -------
    private long id;                 // id baris di database (diisi setelah simpan)
    private String noStruk;          // nomor struk unik, mis. TRX-20261215-0001
    private LocalDateTime waktu;     // waktu transaksi dibuat
    private String kasir;            // nama kasir yang melayani
    private String metodeBayar;      // "TUNAI" atau metode lain
    private int subtotal;            // jumlah harga sebelum diskon
    private int diskon;              // potongan (mis. diskon member 5%)
    private int total;               // subtotal - diskon, yang harus dibayar
    private int bayar;               // uang yang diterima kasir
    private int kembali;             // kembalian = bayar - total
    private List<ItemStruk> items = List.of();  // rincian barang (diisi saat cetak/riwayat)

    // ------- Ringkasan, hanya terisi dari query riwayat -------
    private int jmlItem;
    private int jmlQty;

    /** Id baris transaksi di database. */
    public long id() {
        return id;
    }

    /** Set id setelah transaksi tersimpan (dari kunci auto-increment). */
    public void setId(long id) {
        this.id = id;
    }

    /** Nomor struk unik transaksi ini. */
    public String noStruk() {
        return noStruk;
    }

    /** Set nomor struk (dibuat TransaksiDAO.nomorStrukBaru). */
    public void setNoStruk(String noStruk) {
        this.noStruk = noStruk;
    }

    /** Waktu transaksi. */
    public LocalDateTime waktu() {
        return waktu;
    }

    /** Set waktu transaksi. */
    public void setWaktu(LocalDateTime waktu) {
        this.waktu = waktu;
    }

    /** Nama kasir. */
    public String kasir() {
        return kasir;
    }

    /** Set nama kasir. */
    public void setKasir(String kasir) {
        this.kasir = kasir;
    }

    /** Metode pembayaran (mis. "TUNAI"). */
    public String metodeBayar() {
        return metodeBayar;
    }

    /** Set metode pembayaran. */
    public void setMetodeBayar(String metodeBayar) {
        this.metodeBayar = metodeBayar;
    }

    /** Jumlah harga sebelum diskon. */
    public int subtotal() {
        return subtotal;
    }

    /** Set subtotal. */
    public void setSubtotal(int subtotal) {
        this.subtotal = subtotal;
    }

    /** Nilai diskon. */
    public int diskon() {
        return diskon;
    }

    /** Set diskon. */
    public void setDiskon(int diskon) {
        this.diskon = diskon;
    }

    /** Total yang harus dibayar (subtotal - diskon). */
    public int total() {
        return total;
    }

    /** Set total. */
    public void setTotal(int total) {
        this.total = total;
    }

    /** Uang yang diterima dari pelanggan. */
    public int bayar() {
        return bayar;
    }

    /** Set uang bayar. */
    public void setBayar(int bayar) {
        this.bayar = bayar;
    }

    /** Kembalian (bayar - total). */
    public int kembali() {
        return kembali;
    }

    /** Set kembalian. */
    public void setKembali(int kembali) {
        this.kembali = kembali;
    }

    /** Rincian barang yang dibeli. */
    public List<ItemStruk> items() {
        return items;
    }

    /** Set rincian barang. */
    public void setItems(List<ItemStruk> items) {
        this.items = items;
    }

    /** Jumlah baris item (diisi hanya saat query riwayat). */
    public int jmlItem() {
        return jmlItem;
    }

    /** Set jumlah baris item. */
    public void setJmlItem(int jmlItem) {
        this.jmlItem = jmlItem;
    }

    /** Total qty seluruh item (diisi hanya saat query riwayat). */
    public int jmlQty() {
        return jmlQty;
    }

    /** Set total qty seluruh item. */
    public void setJmlQty(int jmlQty) {
        this.jmlQty = jmlQty;
    }

    /**
     * Rincian satu item yang tersimpan di database (tabel transaksi_detail).
     * Snapshot saat transaksi dibuat: nama & harga disalin, jadi struk lama
     * tetap benar walau data produk berubah kemudian.
     */
    public record ItemStruk(String kode, String nama, int harga, int qty, int subtotal) {
    }
}
