package minimarket.util;

/** Hitungan uang yang dipakai UI, dipisah supaya bisa diuji sendiri. */
public final class Hitung {

    /** Batas nominal masuk akal (di bawah jangkauan int, aman untuk perkalian qty). */
    public static final int MAKS_NOMINAL = 999_999_999;

    private Hitung() {
    }

    /**
     * Diskon member: 5% dari subtotal, dibulatkan ke bawah (pembagian int),
     * supaya nilai diskon tidak pernah melebihi 5%. Subtotal <= 0 -> tanpa diskon.
     */
    public static int diskonMember(int subtotal) {
        return subtotal <= 0 ? 0 : subtotal * 5 / 100;
    }
}
