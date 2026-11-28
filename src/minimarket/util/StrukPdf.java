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
 * Ditulis langsung sebagai byte PDF supaya tidak butuh pustaka tambahan.
 */
public final class StrukPdf {

    private static final float UKURAN = 8.5f;
    private static final float LEADING = 10f;
    private static final float MARGIN = 12f;

    private StrukPdf() {
    }

    /** Simpan struk ke struk/&lt;noStruk&gt;.pdf dan kembalikan path-nya. */
    public static Path simpan(String noStruk, String teks) throws IOException {
        Path dir = Path.of("struk");
        Files.createDirectories(dir);
        Path file = dir.resolve(noStruk + ".pdf");
        Files.write(file, buat(teks));
        return file.toAbsolutePath();
    }

    static byte[] buat(String teks) {
        List<String> baris = new ArrayList<>(List.of((teks == null ? "" : teks).split("\n", -1)));
        while (!baris.isEmpty() && baris.get(baris.size() - 1).isEmpty()) {
            baris.remove(baris.size() - 1);
        }

        float lebar = MARGIN * 2 + Struk.LEBAR * UKURAN * 0.6f;
        float tinggi = MARGIN * 2 + Math.max(1, baris.size()) * LEADING;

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

    private static String angka(float nilai) {
        return String.format(Locale.ROOT, "%.2f", nilai);
    }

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

    private static void tulis(ByteArrayOutputStream out, String teks) {
        out.writeBytes(teks.getBytes(StandardCharsets.ISO_8859_1));
    }
}
