package minimarket.model;

/**
 * Satu item di keranjang belanja - yaitu barang pilihan kasir yang belum dibayar.
 *
 * Membungkus {@link Produk} (data master) + qty yang dipilih. Harga dan subtotal
 * selalu diambil dari produk, jadi keranjang tak bisa menyimpan harga sendiri.
 * Setelah transaksi tersimpan, item keranjang disalin ke Transaksi.ItemStruk lalu
 * keranjang dikosongkan lagi.
 */
public class ItemKeranjang {

    private final Produk produk;
    private int qty;

    /** Buat item keranjang; qty minimal 1 (nilai di bawah itu dinaikkan otomatis). */
    public ItemKeranjang(Produk produk, int qty) {
        this.produk = produk;
        this.qty = Math.max(1, qty);
    }

    /** Data master produk asal item ini. */
    public Produk produk() {
        return produk;
    }

    /** Kode produk (jalan pintas ke produk.kode()). */
    public String kode() {
        return produk.kode();
    }

    /** Nama produk (jalan pintas ke produk.nama()). */
    public String nama() {
        return produk.nama();
    }

    /** Harga jual per satuan (jalan pintas ke produk.hargaJual()). */
    public int harga() {
        return produk.hargaJual();
    }

    /** Jumlah yang dibeli. */
    public int qty() {
        return qty;
    }

    /** Ubah qty; hasil selalu minimal 1. */
    public void setQty(int qty) {
        this.qty = Math.max(1, qty);
    }

    /** Tambah/kurangi qty sebesar delta; hasil selalu minimal 1. */
    public void tambahQty(int delta) {
        this.qty = Math.max(1, this.qty + delta);
    }

    /** Harga x qty untuk baris ini. */
    public int subtotal() {
        return harga() * qty;
    }
}
