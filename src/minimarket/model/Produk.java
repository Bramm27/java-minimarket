package minimarket.model;

/** Satu baris produk di tabel produk. */
public record Produk(
        String kode,
        String nama,
        String kategori,
        String satuan,
        int hargaBeli,
        int hargaJual,
        int stok) {

    @Override
    public String toString() {
        return kode + " - " + nama;
    }
}
