package uji;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import minimarket.dao.TransaksiDAO;
import minimarket.model.Transaksi;
import minimarket.util.Struk;
import minimarket.util.StrukPrinter;

/**
 * Uji jalur PDF: ambil satu transaksi asli dari database, susun teks struk,
 * lalu simpan sebagai .pdf (dan .txt) di folder struk/.
 *
 * Jalankan: java -cp "lib/*:out" uji.UjiPdf
 * Menulis struk/&lt;noStruk&gt;.pdf dan .txt.
 */
public final class UjiPdf {

    public static void main(String[] args) throws Exception {
        TransaksiDAO dao = new TransaksiDAO();
        // Ambil 1 transaksi terbaru dari DB (rentang 5 tahun terakhir).
        List<Transaksi> daftar = dao.riwayat(LocalDate.now().minusYears(5), LocalDate.now().plusDays(1), "");
        if (daftar.isEmpty()) {
            System.out.println("Tidak ada transaksi di DB ini.");
            return;
        }
        Transaksi t = dao.detail(daftar.get(0).id());     // lengkap dengan rincian item
        String teks = Struk.susun(t);

        // Simpan ke dua format sekaligus.
        Path pdf = StrukPrinter.simpanPdf(t.noStruk(), teks);
        Path txt = StrukPrinter.simpan(t.noStruk(), teks);
        System.out.println("PDF : " + pdf + " (" + Files.size(pdf) + " B)");
        System.out.println("TXT : " + txt + " (" + Files.size(txt) + " B)");
        System.out.println("--- teks struk ---");
        System.out.print(teks);
    }
}
