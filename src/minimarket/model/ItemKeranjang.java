package minimarket.model;

/** Item di keranjang belanja (sebelum dibayar). */
public class ItemKeranjang {

    private final Produk produk;
    private int qty;

    public ItemKeranjang(Produk produk, int qty) {
        this.produk = produk;
        this.qty = Math.max(1, qty);
    }

    public Produk produk() {
        return produk;
    }

    public String kode() {
        return produk.kode();
    }

    public String nama() {
        return produk.nama();
    }

    public int harga() {
        return produk.hargaJual();
    }

    public int qty() {
        return qty;
    }

    public void setQty(int qty) {
        this.qty = Math.max(1, qty);
    }

    public void tambahQty(int delta) {
        this.qty = Math.max(1, this.qty + delta);
    }

    public int subtotal() {
        return harga() * qty;
    }
}
