package minimarket.ui;

import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Rectangle;

import javax.swing.JPanel;
import javax.swing.Scrollable;

/**
 * Panel satu kolom yang lebarnya selalu mengikuti viewport JScrollPane,
 * jadi isi tidak terpotong di sisi kanan saat muncul scrollbar vertikal.
 */
public class PanelGulir extends JPanel implements Scrollable {

    public PanelGulir(int jarakBaris) {
        super(new GridLayout(0, 1, 0, jarakBaris));
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle r, int orientasi, int arah) {
        return 16;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle r, int orientasi, int arah) {
        return r.height;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
