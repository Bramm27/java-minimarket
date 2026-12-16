package minimarket.model;

/**
 * Satu akun pengguna aplikasi (tabel pengguna).
 *
 * Record ini hanya wadah data. Hash sandi SENGAJA tidak ikut: nilainya hanya
 * dipakai di dalam PenggunaDAO saat memeriksa login, tidak pernah dibawa ke UI.
 *
 * Arti tiap kolom:
 *   id       - nomor baris di tabel (kunci utama)
 *   username - nama akun untuk login (unik, tanpa beda besar/kecil huruf)
 *   nama     - nama orang yang tampil di header dan pada struk
 *   peran    - OWNER atau KASIR (lihat konstanta di bawah)
 *   aktif    - false berarti akun dinonaktifkan owner dan tidak bisa login
 */
public record Pengguna(
        long id,
        String username,
        String nama,
        String peran,
        boolean aktif) {

    /** Peran pemilik toko: melihat semua tab kecuali Kasir. */
    public static final String OWNER = "owner";

    /** Peran kasir: hanya tab Kasir, Riwayat, dan Data Produk. */
    public static final String KASIR = "kasir";

    /** True kalau akun ini owner. */
    public boolean owner() {
        return OWNER.equals(peran);
    }

    /** Label peran untuk tampilan (Owner / Kasir). */
    public String labelPeran() {
        return owner() ? "Owner" : "Kasir";
    }

    /** Label status untuk tampilan. */
    public String labelStatus() {
        return aktif ? "Aktif" : "Nonaktif";
    }

    /** Teks bantuan saat akun dicetak di log, mis. "owner - Pemilik Toko". */
    @Override
    public String toString() {
        return username + " (" + labelPeran() + (aktif ? "" : ", nonaktif") + ")";
    }
}