package com.camprent.view;
import static com.camprent.view.App.*;
import java.awt.*;
import java.text.MessageFormat;
import java.time.LocalDate;
import javax.swing.*;

class LaporanPanel extends JPanel {
    private final JComboBox<String> jenis = new JComboBox<>(new String[]{"Barang dan Stok", "Penyewaan dan Pengembalian", "Pendapatan dan Denda"});
    private final JTextField dari = new JTextField(LocalDate.now().withDayOfMonth(1).format(TGL), 9),
            sampai = new JTextField(LocalDate.now().format(TGL), 9), kategori = new JTextField(10);
    private final JTable tabel = new JTable();

    LaporanPanel() {
        super(new BorderLayout(8, 8));
        tabel.setRowHeight(24); rapikan(tabel);
        add(baris(jenis, new JLabel("Dari"), dari, new JLabel("Sampai"), sampai, new JLabel("Kategori (stok)"), kategori,
                tombol("Tampilkan", this::muat), tombol("Cetak / PDF", this::cetak)), BorderLayout.NORTH);
        add(new JScrollPane(tabel));
    }
    void muat() {
        var a = LocalDate.parse(dari.getText(), TGL);
        var b = LocalDate.parse(sampai.getText(), TGL);
        String kat = "%" + kategori.getText().trim() + "%";
        int j = jenis.getSelectedIndex();
        kerja(() -> {
            if (j == 0) return sewaC.laporanStok(kat);
            if (j == 1) return sewaC.laporanSewa(a, b);
            return sewaC.laporanPendapatan(a, b);
        }, tabel::setModel);
    }
    /** Pilih printer "Microsoft Print to PDF" untuk menyimpan sebagai PDF. */
    private void cetak() {
        try {
            String judul = "HEMPAS ANGIN - " + jenis.getSelectedItem();
            if (jenis.getSelectedIndex() > 0) judul += " (" + dari.getText() + " s.d. " + sampai.getText() + ")";
            tabel.print(JTable.PrintMode.FIT_WIDTH, new MessageFormat(judul), new MessageFormat("Halaman {0}"));
        } catch (java.awt.print.PrinterException e) { pesan("Gagal mencetak: " + e.getMessage()); }
    }
}
