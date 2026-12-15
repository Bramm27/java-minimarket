package minimarket.model;

/**
 * Satu baris produk di tabel produk (data master barang).
 *
 * Record ini hanya wadah data tanpa logika (immutable). Dipakai sebagai nilai
 * balikan dari ProdukDAO saat membaca tabel produk.
 *
 * Arti tiap kolom:
 *   kode       - kode barang, kunci utama (mis. "K001")
 *   nama       - nama barang yang tampil di kasir/struk
 *   kategori   - kelompok barang (mis. Makanan, Minuman)
 *   satuan     - satuan jual (mis. pcs, botol)
 *   hargaBeli  - harga kulakan, hanya untuk data, tidak dipakai hitung kasir
 *   hargaJual  - harga yang dibayar pelanggan; dasar perhitungan total
 *   stok       - sisa barang; berkurang otomatis saat transaksi tersimpan
 */
public record Produk(
        String kode,
        String nama,
        String kategori,
        String satuan,
        int hargaBeli,
        int hargaJual,
        int stok) {

    /** Teks yang tampil saat Produk dicetak di log/dropdown, mis. "K001 - Beras". */
    @Override
    public String toString() {
        return kode + " - " + nama;
    }
}
