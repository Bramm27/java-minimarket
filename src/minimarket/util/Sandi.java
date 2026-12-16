package minimarket.util;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Pengolah sandi akun: hash + pemeriksaan, memakai PBKDF2 (bawaan Java, tanpa
 * pustaka tambahan).
 *
 * Kenapa tidak menyimpan sandi apa adanya: kalau tabel pengguna terbaca orang
 * lain (mis. lewat phpMyAdmin atau dump SQL), sandi kasir tidak langsung
 * ketahuan. Setiap sandi diberi "garam" (salt) acak sendiri, jadi dua akun
 * dengan sandi sama tetap menghasilkan hash berbeda.
 *
 * Bentuk yang disimpan di kolom sandi_hash:
 *
 *   pbkdf2$&lt;iterasi&gt;$&lt;salt base64&gt;$&lt;hash base64&gt;
 *
 * Pemeriksaan sandi memakai {@link java.security.MessageDigest#isEqual} supaya
 * waktu bandingnya tidak membocorkan seberapa mirip tebakan.
 */
public final class Sandi {

    /** Jumlah putaran PBKDF2: makin besar makin lambat ditebak, tapi login tetap cepat. */
    private static final int ITERASI = 120_000;

    /** Panjang hash yang dihasilkan (bit). */
    private static final int PANJANG_BIT = 256;

    /** Awalan penanda format, supaya versi lama/baru bisa dibedakan nanti. */
    private static final String AWALAN = "pbkdf2";

    private Sandi() {
    }

    /**
     * Buat hash sandi baru lengkap dengan garam acak.
     *
     * @param sandi sandi asli yang diketik pengguna
     * @return teks siap disimpan di kolom sandi_hash
     */
    public static String hash(String sandi) {
        byte[] garam = new byte[16];
        new SecureRandom().nextBytes(garam);            // garam unik per akun
        byte[] hasil = hitung(sandi, garam, ITERASI);
        Base64.Encoder b64 = Base64.getEncoder();
        return AWALAN + "$" + ITERASI + "$" + b64.encodeToString(garam) + "$"
                + b64.encodeToString(hasil);
    }

    /**
     * Periksa sandi yang diketik terhadap teks hash tersimpan.
     *
     * @return true kalau cocok; false kalau salah ATAU format tersimpan rusak
     */
    public static boolean cocok(String sandi, String tersimpan) {
        if (sandi == null || tersimpan == null) {
            return false;
        }
        String[] bagian = tersimpan.split("\\$");
        if (bagian.length != 4 || !AWALAN.equals(bagian[0])) {
            return false;                               // format tidak dikenal
        }
        try {
            int iterasi = Integer.parseInt(bagian[1]);
            Base64.Decoder b64 = Base64.getDecoder();
            byte[] garam = b64.decode(bagian[2]);
            byte[] harapan = b64.decode(bagian[3]);
            byte[] hasil = hitung(sandi, garam, iterasi);
            return java.security.MessageDigest.isEqual(harapan, hasil);
        } catch (RuntimeException e) {
            return false;                               // angka/base64 rusak
        }
    }

    /**
     * Hitung PBKDF2 dari sandi + garam. Dipakai {@link #hash} dan {@link #cocok}
     * supaya keduanya pasti memakai parameter yang sama.
     */
    private static byte[] hitung(String sandi, byte[] garam, int iterasi) {
        try {
            KeySpec spec = new PBEKeySpec(sandi.toCharArray(), garam, iterasi, PANJANG_BIT);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (Exception e) {
            // Algoritma standar Java seharusnya selalu ada; kalau tidak, lebih baik
            // gagal keras daripada diam-diam menyimpan sandi tanpa hash.
            throw new IllegalStateException("Gagal mengolah sandi: " + e.getMessage(), e);
        }
    }

    /** Panjang minimum sandi yang diterima aplikasi. */
    public static final int MINIMAL = 6;

    /**
     * Aturan sandi: minimal {@link #MINIMAL} karakter dan tanpa spasi di ujung.
     *
     * @return null kalau sah, atau teks alasan kalau tidak sah
     */
    public static String periksa(String sandi) {
        if (sandi == null || sandi.isBlank()) {
            return "Sandi wajib diisi.";
        }
        if (sandi.strip().length() < MINIMAL) {
            return "Sandi minimal " + MINIMAL + " karakter.";
        }
        if (!sandi.equals(sandi.strip())) {
            return "Sandi tidak boleh diawali/diakhiri spasi.";
        }
        if (sandi.getBytes(StandardCharsets.UTF_8).length > 72) {
            return "Sandi terlalu panjang (maksimal 72 byte).";
        }
        return null;
    }
}