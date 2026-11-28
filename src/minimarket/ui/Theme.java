package minimarket.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.UIManager;
import javax.swing.border.Border;

/** Warna, font, dan komponen dasar bergaya minimarket. */
public final class Theme {

    public static final Color HIJAU = new Color(0x1B7F3B);
    public static final Color HIJAU_TUA = new Color(0x14602C);
    public static final Color KUNING = new Color(0xF5B700);
    public static final Color ABU_MUDA = new Color(0xF2F4F3);
    public static final Color ABU_GARIS = new Color(0xD8DEDB);
    public static final Color TEKS = new Color(0x1E2A22);
    public static final Color MERAH = new Color(0xB3261E);

    public static final Font JUDUL = new Font("SansSerif", Font.BOLD, 20);
    public static final Font SUBJUDUL = new Font("SansSerif", Font.BOLD, 14);
    public static final Font BODY = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font TOTAL = new Font("SansSerif", Font.BOLD, 28);
    public static final Font MONO = new Font(Font.MONOSPACED, Font.PLAIN, 13);

    private Theme() {
    }

    public static void pasang() {
        UIManager.put("defaultFont", BODY);
        UIManager.put("Panel.background", ABU_MUDA);
        UIManager.put("OptionPane.messageFont", BODY);
        UIManager.put("Table.font", BODY);
        UIManager.put("Table.rowHeight", 26);
        UIManager.put("TableHeader.font", SUBJUDUL);
        UIManager.put("TabbedPane.font", SUBJUDUL);
        UIManager.put("Label.font", BODY);
        UIManager.put("Button.font", BODY);
        UIManager.put("TextField.font", BODY);
        UIManager.put("ComboBox.font", BODY);
    }

    public static JButton tombolUtama(String teks) {
        JButton b = new JButton(teks);
        b.setBackground(HIJAU);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFont(SUBJUDUL);
        return b;
    }

    public static JButton tombolBiasa(String teks) {
        JButton b = new JButton(teks);
        b.setFocusPainted(false);
        b.setBackground(Color.WHITE);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static JLabel label(String teks, Font font, Color warna) {
        JLabel l = new JLabel(teks);
        l.setFont(font);
        l.setForeground(warna);
        return l;
    }

    public static Border garis() {
        return BorderFactory.createLineBorder(ABU_GARIS);
    }
}
