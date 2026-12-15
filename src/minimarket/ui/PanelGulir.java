package minimarket.ui;

import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Rectangle;

import javax.swing.JPanel;
import javax.swing.Scrollable;

/**
 * Panel satu kolom yang lebarnya selalu mengikuti viewport JScrollPane,
 * jadi isi tidak terpotong di sisi kanan saat muncul scrollbar vertikal.
 *
 * Dipakai untuk menyusun daftar baris form/komponen yang bisa digulir.
 */
public class PanelGulir extends JPanel implements Scrollable {

    /** Buat panel satu kolom dengan jarak antar baris tertentu (piksel). */
    public PanelGulir(int jarakBaris) {
        super(new GridLayout(0, 1, 0, jarakBaris));   // 0 baris = jumlah mengikuti isi
    }

    /** Ukuran viewport yang disarankan: sama dengan ukuran pilihan panel ini. */
    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    /** Jarak gulir per putaran roda/panah (piksel). */
    @Override
    public int getScrollableUnitIncrement(Rectangle r, int orientasi, int arah) {
        return 16;
    }

    /** Jarak gulir per satu blok (satu layar penuh). */
    @Override
    public int getScrollableBlockIncrement(Rectangle r, int orientasi, int arah) {
        return r.height;
    }

    /** True: lebar panel selalu ditarik mengikuti lebar viewport (biar tidak terpotong). */
    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    /** False: tinggi panel bebas (mengikuti isi) sehingga bisa digulir vertikal. */
    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
