package minimarket.util;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Format angka rupiah gaya Indonesia (pemisah ribuan titik).
 * Dipakai di semua tempat yang menampilkan harga: kasir, riwayat, struk.
 */
public final class Rupiah {

    /** Formatter locale id-ID, mis. 82000 -> "82.000". */
    private static final NumberFormat ANGKA = NumberFormat.getInstance(Locale.of("id", "ID"));

    private Rupiah() {
    }

    /** Angka polos berformat: 82000 -> "82.000". */
    public static String angka(long nilai) {
        return ANGKA.format(nilai);
    }

    /** Angka dengan awalan Rp: 82000 -> "Rp 82.000". */
    public static String rp(long nilai) {
        return "Rp " + ANGKA.format(nilai);
    }

    /**
     * Baca teks nominal jadi int: "82.000" / "Rp 82.000" / "82000" -> 82000.
     * Semua karakter selain angka dibuang dulu. Teks kosong -> 0; nominal
     * kelewat besar (di atas {@link Hitung#MAKS_NOMINAL}) dibatasi ke batas itu.
     */
    public static int parse(String teks) {
        String bersih = teks == null ? "" : teks.replaceAll("[^0-9]", "");
        if (bersih.isEmpty()) {
            return 0;
        }
        try {
            long nilai = Long.parseLong(bersih);
            return (int) Math.min(nilai, Hitung.MAKS_NOMINAL);
        } catch (NumberFormatException ex) {
            return Hitung.MAKS_NOMINAL;
        }
    }
}
