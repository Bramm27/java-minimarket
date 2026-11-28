package minimarket.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.event.ActionEvent;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;

import minimarket.model.Transaksi;
import minimarket.util.StrukPrinter;

/** Jendela pratinjau struk: disimpan jadi PDF atau .txt. */
public class StrukDialog extends JDialog {

    private final JTextArea area = new JTextArea();
    private final String noStruk;
    private final String teks;

    public StrukDialog(Frame owner, Transaksi trx, String teksStruk) {
        super(owner, "Struk " + trx.noStruk(), true);
        this.noStruk = trx.noStruk();
        this.teks = teksStruk;

        setLayout(new BorderLayout(0, 8));
        getRootPane().setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel judul = new JLabel("STRUK PEMBAYARAN", SwingConstants.CENTER);
        judul.setFont(Theme.SUBJUDUL);
        judul.setForeground(Theme.HIJAU_TUA);
        add(judul, BorderLayout.NORTH);

        area.setText(teksStruk);
        area.setEditable(false);
        area.setCaretPosition(0);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setBackground(Color.WHITE);
        area.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JScrollPane sp = new JScrollPane(area);
        sp.setPreferredSize(new Dimension(430, 460));
        add(sp, BorderLayout.CENTER);

        JButton pdf = Theme.tombolUtama("Cetak PDF");
        JButton simpan = Theme.tombolBiasa("Simpan .txt");
        JButton tutup = Theme.tombolBiasa("Tutup");
        pdf.addActionListener(this::aksiPdf);
        simpan.addActionListener(this::aksiSimpan);
        tutup.addActionListener(e -> dispose());

        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bawah.add(simpan);
        bawah.add(pdf);
        bawah.add(tutup);
        add(bawah, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(tutup);
        pack();
        setLocationRelativeTo(owner);
    }

    private void aksiPdf(ActionEvent e) {
        try {
            var path = StrukPrinter.simpanPdf(noStruk, teks);
            JOptionPane.showMessageDialog(this, "Struk PDF disimpan:\n" + path,
                    "Cetak PDF", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Gagal membuat PDF: " + ex.getMessage(), "Cetak PDF", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void aksiSimpan(ActionEvent e) {
        try {
            var path = StrukPrinter.simpan(noStruk, teks);
            JOptionPane.showMessageDialog(this, "Struk disimpan:\n" + path,
                    "Simpan", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Gagal menyimpan: " + ex.getMessage(), "Simpan", JOptionPane.ERROR_MESSAGE);
        }
    }
}
