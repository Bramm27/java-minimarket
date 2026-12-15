package minimarket.util;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import minimarket.model.Transaksi;

/** Menyusun teks struk (lebar 40 karakter, cocok untuk printer thermal 58 mm). */
public final class Struk {

    /** Lebar struk dalam karakter; semua perataan mengikuti angka ini. */
    public static final int LEBAR = 40;
    private static final DateTimeFormatter TGL =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Struk() {
    }

    /**
     * Susun teks struk lengkap dari satu transaksi: header toko, identitas
     * struk, daftar item, ringkasan pembayaran, dan penutup.
     * Hasilnya teks monospasi 40 kolom (bisa disimpan .txt atau dijadikan PDF).
     */
    public static String susun(Transaksi t) {
        StringBuilder sb = new StringBuilder();
        // --- Header toko (tiga baris di tengah) ---
        sb.append(tengah("TOKO KITA MINIMARKET")).append('\n');
        sb.append(tengah("Jl. Merdeka No. 17, Jakarta Pusat")).append('\n');
        sb.append(tengah("Telp. 021-555-0177")).append('\n');
        sb.append("=".repeat(LEBAR)).append('\n');

        // --- Identitas transaksi: label kiri, nilai kanan ---
        sb.append(kiriKanan("No. Struk", t.noStruk())).append('\n');
        sb.append(kiriKanan("Tanggal", t.waktu().format(TGL))).append('\n');
        sb.append(kiriKanan("Kasir", t.kasir())).append('\n');
        sb.append("-".repeat(LEBAR)).append('\n');

        // --- Daftar item: nama (dipotong per 40 char) lalu baris qty x harga ---
        for (Transaksi.ItemStruk it : t.items()) {
            for (String baris : potong(it.nama())) {
                sb.append(baris).append('\n');
            }
            String kiri = "  " + it.qty() + " x " + Rupiah.angka(it.harga());
            sb.append(kiriKanan(kiri, Rupiah.angka(it.subtotal()))).append('\n');
        }

        // --- Ringkasan pembayaran ---
        sb.append("-".repeat(LEBAR)).append('\n');
        sb.append(kiriKanan("Subtotal", Rupiah.angka(t.subtotal()))).append('\n');
        if (t.diskon() > 0) {
            sb.append(kiriKanan("Diskon", "-" + Rupiah.angka(t.diskon()))).append('\n');
        }
        sb.append(kiriKanan("TOTAL", Rupiah.angka(t.total()))).append('\n');
        sb.append(kiriKanan(t.metodeBayar(), Rupiah.angka(t.bayar()))).append('\n');
        sb.append(kiriKanan("Kembali", Rupiah.angka(t.kembali()))).append('\n');
        sb.append("=".repeat(LEBAR)).append('\n');

        // --- Penutup ---
        sb.append(tengah("Terima kasih, selamat belanja")).append('\n');
        sb.append(tengah("Barang yang sudah dibeli")).append('\n');
        sb.append(tengah("tidak dapat ditukar/dikembalikan")).append('\n');
        sb.append('\n');
        sb.append(tengah("*** TOKO KITA ***"));
        return sb.toString();
    }

    /** Taruh teks di tengah baris. Teks yang kepanjangan dipotong ke LEBAR. */
    static String tengah(String teks) {
        String t = teks == null ? "" : teks;
        if (t.length() >= LEBAR) {
            return t.substring(0, LEBAR);
        }
        int pad = (LEBAR - t.length()) / 2;
        return " ".repeat(pad) + t;
    }

    /**
     * Susun dua teks dalam satu baris: kiri rata kiri, kanan rata kanan,
     * diisi spasi sampai tepat LEBAR karakter. (label ....... nilai)
     */
    static String kiriKanan(String kiri, String kanan) {
        String k = kiri == null ? "" : kiri;
        String n = kanan == null ? "" : kanan;
        if (n.length() >= LEBAR) {
            return n.substring(0, LEBAR);
        }
        int maksKiri = LEBAR - n.length() - 1;
        if (k.length() > maksKiri) {
            k = k.substring(0, maksKiri);
        }
        return k + " ".repeat(LEBAR - k.length() - n.length()) + n;
    }

    /** Pecah nama panjang menjadi beberapa baris, tiap baris maksimal LEBAR karakter. */
    static List<String> potong(String teks) {
        String t = teks == null ? "" : teks;
        List<String> hasil = new ArrayList<>();
        if (t.isEmpty()) {
            hasil.add("");
            return hasil;
        }
        for (int i = 0; i < t.length(); i += LEBAR) {
            hasil.add(t.substring(i, Math.min(t.length(), i + LEBAR)));
        }
        return hasil;
    }
}
