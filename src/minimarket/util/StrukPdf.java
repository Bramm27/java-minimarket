package minimarket.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Menyimpan teks struk menjadi berkas PDF (teks monospasi Courier).
 *
 * PDF ditulis langsung byte per byte (format PDF 1.4) supaya tidak butuh
 * pustaka eksternal. Halaman berukuran lebar struk thermal; tingginya mengikuti
 * jumlah baris teks.
 *
 * Struktur objek PDF yang dibuat (dalam kurung siku = nomor objek):
 *   [1] Catalog -> halaman utama
 *   [2] Pages   -> daftar halaman (di sini cuma 1 halaman)
 *   [3] Page    -> ukuran halaman + isi (Contents) + font (F1)
 *   [4] Contents-> perintah gambar teks (BT ... Tj ... ET)
 *   [5] Font    -> Courier standar
 *   xref + trailer menutup berkas.
 */
public final class StrukPdf {

    private static final float UKURAN = 8.5f;    // ukuran font (pt)
    private static final float LEADING = 10f;    // jarak antar baris (pt)
    private static final float MARGIN = 12f;     // tepi kiri/atas/bawah (pt)

    private StrukPdf() {
    }

    /** Simpan struk ke struk/&lt;noStruk&gt;.pdf dan kembalikan path-nya. */
    public static Path simpan(String noStruk, String teks) throws IOException {
        Path dir = Path.of("struk");
        Files.createDirectories(dir);           // buat folder struk/ kalau belum ada
        Path file = dir.resolve(noStruk + ".pdf");
        Files.write(file, buat(teks));
        return file.toAbsolutePath();
    }

    /** Rakit seluruh byte berkas PDF dari teks struk. */
    static byte[] buat(String teks) {
        // 1) Pecah teks jadi baris; buang baris kosong di akhir.
        List<String> baris = new ArrayList<>(List.of((teks == null ? "" : teks).split("\n", -1)));
        while (!baris.isEmpty() && baris.get(baris.size() - 1).isEmpty()) {
            baris.remove(baris.size() - 1);
        }

        // 2) Hitung ukuran halaman: lebar tetap, tinggi ikut jumlah baris.
        float lebar = MARGIN * 2 + Struk.LEBAR * UKURAN * 0.6f;   // 0.6 = lebar rata-rata huruf Courier
        float tinggi = MARGIN * 2 + Math.max(1, baris.size()) * LEADING;

        // 3) Bangun isi halaman: perintah teks PDF, satu Tj per baris.
        StringBuilder isi = new StringBuilder();
        isi.append("BT\n/F1 ").append(UKURAN).append(" Tf\n")
                .append(angka(MARGIN)).append(' ').append(angka(tinggi - MARGIN - UKURAN))
                .append(" Td\n");
        for (String b : baris) {
            isi.append('(').append(escape(b)).append(") Tj\n0 ")
                    .append(angka(-LEADING)).append(" Td\n");
        }
        isi.append("ET\n");
        byte[] stream = isi.toString().getBytes(StandardCharsets.ISO_8859_1);

        // 4) Tulis objek PDF satu per satu; catat posisi tiap objek untuk xref.
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offset = new ArrayList<>();
        tulis(out, "%PDF-1.4\n");
        offset.add(out.size());
        tulis(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");
        offset.add(out.size());
        tulis(out, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");
        offset.add(out.size());
        tulis(out, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 "
                + angka(lebar) + " " + angka(tinggi)
                + "] /Resources << /Font << /F1 5 0 R >> >> /Contents 4 0 R >>\nendobj\n");
        offset.add(out.size());
        tulis(out, "4 0 obj\n<< /Length " + stream.length + " >>\nstream\n");
        out.writeBytes(stream);
        tulis(out, "endstream\nendobj\n");
        offset.add(out.size());
        tulis(out, "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier"
                + " /Encoding /WinAnsiEncoding >>\nendobj\n");

        // 5) Tabel xref (daftar posisi objek) + trailer penutup.
        int xref = out.size();
        StringBuilder x = new StringBuilder();
        x.append("xref\n0 ").append(offset.size() + 1).append('\n')
                .append("0000000000 65535 f \n");
        for (int off : offset) {
            x.append(String.format("%010d 00000 n \n", off));
        }
        x.append("trailer\n<< /Size ").append(offset.size() + 1)
                .append(" /Root 1 0 R >>\nstartxref\n").append(xref).append("\n%%EOF\n");
        tulis(out, x.toString());
        return out.toByteArray();
    }

    /** Format angka PDF: dua desimal dengan titik (locale netral). */
    private static String angka(float nilai) {
        return String.format(Locale.ROOT, "%.2f", nilai);
    }

    /** Escape karakter yang punya arti khusus di string PDF: ( ) \ . */
    private static String escape(String teks) {
        StringBuilder sb = new StringBuilder();
        for (char ch : teks.toCharArray()) {
            if (ch == '(' || ch == ')' || ch == '\\') {
                sb.append('\\');
            }
            sb.append(ch);
        }
        return sb.toString();
    }

    /** Tulis teks ke buffer keluaran memakai charset yang dipakai PDF ini. */
    private static void tulis(ByteArrayOutputStream out, String teks) {
        out.writeBytes(teks.getBytes(StandardCharsets.ISO_8859_1));
    }
}
