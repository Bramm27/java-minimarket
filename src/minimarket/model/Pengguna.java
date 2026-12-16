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

    /**
     * Aturan username: 3-40 karakter, tanpa spasi, dan TANPA ANGKA (permintaan
     * pemilik: username hanya huruf/tanda baca). Dipakai form Data User dan
     * juga PenggunaDAO, supaya aturannya tidak bisa dilewati dari jalur lain.
     *
     * @return null kalau sah, atau teks alasan kalau tidak sah
     */
    public static String periksaUsername(String username) {
        String u = username == null ? "" : username.strip();
        if (u.length() < 3 || u.length() > 40) {
            return "Username harus 3-40 karakter.";
        }
        if (u.contains(" ")) {
            return "Username tidak boleh mengandung spasi.";
        }
        if (mengandungAngka(u)) {
            return "Username tidak boleh mengandung angka.";
        }
        return null;
    }

    /**
     * Aturan nama lengkap: wajib, maksimal 80 karakter, dan TANPA ANGKA.
     *
     * @return null kalau sah, atau teks alasan kalau tidak sah
     */
    public static String periksaNama(String nama) {
        String n = nama == null ? "" : nama.strip();
        if (n.isEmpty()) {
            return "Nama lengkap wajib diisi.";
        }
        if (n.length() > 80) {
            return "Nama lengkap maksimal 80 karakter.";
        }
        if (mengandungAngka(n)) {
            return "Nama lengkap tidak boleh mengandung angka.";
        }
        return null;
    }

    /**
     * Cek apakah teks memuat angka. {@code \p{Nd}} dipakai supaya angka
     * non-Latin (mis. ٠١٢) juga terhitung, bukan hanya 0-9.
     */
    private static boolean mengandungAngka(String teks) {
        return teks.matches(".*\\p{Nd}.*");
    }

    /** Teks bantuan saat akun dicetak di log, mis. "owner - Pemilik Toko". */
    @Override
    public String toString() {
        return username + " (" + labelPeran() + (aktif ? "" : ", nonaktif") + ")";
    }
}