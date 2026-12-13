package com.camprent.view;
import static com.camprent.view.App.*;
import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

class TransaksiPanel extends JPanel {
    private record Pelanggan(int id, String nama) {
        @Override public String toString() { return nama; }
    }
    private final int admin;
    private final JTable tabel = new JTable();
    private final JComboBox<Pelanggan> pelanggan = new JComboBox<>();
    private final JTextField sewa = new JTextField(), kembali = new JTextField(), catatan = new JTextField();
    private final JComboBox<String> metode = new JComboBox<>(new String[]{"Tunai", "Transfer", "QRIS"});
    private final JComboBox<String> jaminan = new JComboBox<>(JAMINAN);
    private final JLabel total = new JLabel();

    TransaksiPanel(int admin) {
        super(new BorderLayout(8, 8));
        this.admin = admin;
        tabel.setRowHeight(26); rapikan(tabel);
        tabel.putClientProperty("terminateEditOnFocusLost", true);
        add(new JLabel("Isi kolom Sewa dengan jumlah barang (tekan Enter)."), BorderLayout.NORTH);
        add(new JScrollPane(tabel));
        var form = new JPanel(new GridLayout(0, 2, 5, 5));
        String[] label = {"Pelanggan", "Tanggal sewa (hh-bb-tttt)", "Tanggal kembali", "Metode bayar", "Jaminan (wajib)", "Catatan"};
        JComponent[] isian = {pelanggan, sewa, kembali, metode, jaminan, catatan};
        for (int i = 0; i < label.length; i++) { form.add(new JLabel(label[i])); form.add(isian[i]); }
        var bawah = new JPanel(new BorderLayout(5, 5));
        bawah.add(form);
        bawah.add(baris(total, tombol("Hitung Total", this::hitung), tombol("Simpan", this::simpan)), BorderLayout.SOUTH);
        add(bawah, BorderLayout.SOUTH);
    }
    void muat() {
        sewa.setText(LocalDate.now().format(TGL));
        kembali.setText(LocalDate.now().plusDays(1).format(TGL));
        jaminan.setSelectedIndex(0); catatan.setText(""); total.setText("");
        kerja(() -> sewaC.pilihanPelanggan(), m -> {
            pelanggan.removeAllItems();
            for (int i = 0; i < m.getRowCount(); i++)
                pelanggan.addItem(new Pelanggan(((Number) m.getValueAt(i, 0)).intValue(), m.getValueAt(i, 1).toString()));
        });
        kerja(() -> sewaC.stokTersedia(), m -> {
            var edit = new DefaultTableModel(new String[]{"ID", "Barang", "Tarif/hari", "Stok", "Sewa", "Subtotal/hari"}, 0) {
                @Override public boolean isCellEditable(int r, int c) { return c == 4; }
            };
            for (int i = 0; i < m.getRowCount(); i++)
                edit.addRow(new Object[]{m.getValueAt(i, 0), m.getValueAt(i, 1), m.getValueAt(i, 2), m.getValueAt(i, 3), 0, BigDecimal.ZERO});
            tabel.setModel(edit);
        });
    }
    private Map<Integer, Integer> item() {
        if (tabel.isEditing()) tabel.getCellEditor().stopCellEditing();
        var item = new TreeMap<Integer, Integer>();
        for (int i = 0; i < tabel.getRowCount(); i++) {
            int n = Integer.parseInt(tabel.getValueAt(i, 4).toString().trim());
            if (n < 0 || n > ((Number) tabel.getValueAt(i, 3)).intValue())
                throw new IllegalArgumentException("jumlah " + tabel.getValueAt(i, 1) + " melebihi stok atau negatif");
            tabel.setValueAt(((BigDecimal) tabel.getValueAt(i, 2)).multiply(BigDecimal.valueOf(n)), i, 5);
            if (n > 0) item.put(((Number) tabel.getValueAt(i, 0)).intValue(), n);
        }
        return item;
    }
    private void hitung() {
        item();
        var a = LocalDate.parse(sewa.getText(), TGL);
        var b = LocalDate.parse(kembali.getText(), TGL);
        if (b.isBefore(a)) throw new IllegalArgumentException("tanggal kembali lebih awal dari tanggal sewa");
        long lama = Math.max(ChronoUnit.DAYS.between(a, b), 1);
        var harian = BigDecimal.ZERO;
        for (int i = 0; i < tabel.getRowCount(); i++) harian = harian.add((BigDecimal) tabel.getValueAt(i, 5));
        total.setText("Lama " + lama + " hari, total "
                + NumberFormat.getCurrencyInstance(new Locale("id", "ID")).format(harian.multiply(BigDecimal.valueOf(lama))));
    }
    private void simpan() {
        var item = item();
        hitung();
        var p = (Pelanggan) pelanggan.getSelectedItem();
        if (p == null || item.isEmpty()) { pesan("Pilih pelanggan dan isi jumlah barang."); return; }
        if (jaminan.getSelectedIndex() == 0) { pesan("Jaminan wajib dipilih."); return; }
        var a = LocalDate.parse(sewa.getText(), TGL);
        var b = LocalDate.parse(kembali.getText(), TGL);
        if (JOptionPane.showConfirmDialog(this, total.getText() + "\nSimpan transaksi?", "Konfirmasi",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        String m = (String) metode.getSelectedItem(), j = (String) jaminan.getSelectedItem(), c = catatan.getText();
        kerja(() -> sewaC.transaksi(p.id(), admin, a, b, m, j, c, item),
                nomor -> { pesan("Transaksi " + nomor + " tersimpan."); muat(); });
    }
}
