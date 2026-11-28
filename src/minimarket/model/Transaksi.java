package minimarket.model;

import java.time.LocalDateTime;
import java.util.List;

/** Satu transaksi penjualan beserta rincian itemnya. */
public class Transaksi {

    private long id;
    private String noStruk;
    private LocalDateTime waktu;
    private String kasir;
    private String metodeBayar;
    private int subtotal;
    private int diskon;
    private int total;
    private int bayar;
    private int kembali;
    private List<ItemStruk> items = List.of();

    public long id() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String noStruk() {
        return noStruk;
    }

    public void setNoStruk(String noStruk) {
        this.noStruk = noStruk;
    }

    public LocalDateTime waktu() {
        return waktu;
    }

    public void setWaktu(LocalDateTime waktu) {
        this.waktu = waktu;
    }

    public String kasir() {
        return kasir;
    }

    public void setKasir(String kasir) {
        this.kasir = kasir;
    }

    public String metodeBayar() {
        return metodeBayar;
    }

    public void setMetodeBayar(String metodeBayar) {
        this.metodeBayar = metodeBayar;
    }

    public int subtotal() {
        return subtotal;
    }

    public void setSubtotal(int subtotal) {
        this.subtotal = subtotal;
    }

    public int diskon() {
        return diskon;
    }

    public void setDiskon(int diskon) {
        this.diskon = diskon;
    }

    public int total() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public int bayar() {
        return bayar;
    }

    public void setBayar(int bayar) {
        this.bayar = bayar;
    }

    public int kembali() {
        return kembali;
    }

    public void setKembali(int kembali) {
        this.kembali = kembali;
    }

    public List<ItemStruk> items() {
        return items;
    }

    public void setItems(List<ItemStruk> items) {
        this.items = items;
    }

    private int jmlItem;
    private int jmlQty;

    /** Jumlah baris item (diisi hanya saat query riwayat). */
    public int jmlItem() {
        return jmlItem;
    }

    public void setJmlItem(int jmlItem) {
        this.jmlItem = jmlItem;
    }

    /** Total qty seluruh item (diisi hanya saat query riwayat). */
    public int jmlQty() {
        return jmlQty;
    }

    public void setJmlQty(int jmlQty) {
        this.jmlQty = jmlQty;
    }

    /** Rincian satu item yang tersimpan di database. */
    public record ItemStruk(String kode, String nama, int harga, int qty, int subtotal) {
    }
}
