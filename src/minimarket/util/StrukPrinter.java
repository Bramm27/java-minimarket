package minimarket.util;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Simpan struk sebagai berkas .txt atau .pdf di folder struk/. */
public final class StrukPrinter {

    private StrukPrinter() {
    }

    /** Simpan struk ke struk/&lt;noStruk&gt;.txt dan kembalikan path-nya. */
    public static Path simpan(String noStruk, String teksStruk) throws Exception {
        Path dir = Path.of("struk");
        Files.createDirectories(dir);           // buat folder struk/ kalau belum ada
        Path file = dir.resolve(noStruk + ".txt");
        Files.writeString(file, teksStruk, StandardCharsets.UTF_8);
        return file.toAbsolutePath();
    }

    /** Simpan struk ke struk/&lt;noStruk&gt;.pdf dan kembalikan path-nya (dibuat oleh StrukPdf). */
    public static Path simpanPdf(String noStruk, String teksStruk) throws Exception {
        return StrukPdf.simpan(noStruk, teksStruk);
    }
}
