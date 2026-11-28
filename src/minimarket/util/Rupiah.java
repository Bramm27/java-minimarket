package minimarket.util;

import java.text.NumberFormat;
import java.util.Locale;

/** Format angka rupiah. */
public final class Rupiah {

    private static final NumberFormat ANGKA = NumberFormat.getInstance(Locale.of("id", "ID"));

    private Rupiah() {
    }

    /** 82000 -> "82.000" */
    public static String angka(long nilai) {
        return ANGKA.format(nilai);
    }

    /** 82000 -> "Rp 82.000" */
    public static String rp(long nilai) {
        return "Rp " + ANGKA.format(nilai);
    }

    /** Baca "82.000" / "Rp 82.000" / "82000" -> 82000. Nominal kelewat besar dibatasi. */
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
