package com.camprent.view;
import static com.camprent.view.App.*;
import java.awt.*;
import java.math.BigDecimal;
import javax.swing.*;
import javax.swing.table.*;

class BarangPanel extends JPanel {
    private final JTable tabel = new JTable();
    private final JTextField cari = new JTextField(20);

    BarangPanel() {
        super(new BorderLayout(8, 8));
        tabel.setRowHeight(26); rapikan(tabel);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(baris(new JLabel("Cari (kode/nama/kategori):"), cari, tombol("Cari", this::muat)), BorderLayout.NORTH);
        add(new JScrollPane(tabel));
        add(baris(tombol("Tambah", () -> form(-1)),
                tombol("Ubah", () -> { if (terpilih()) form(tabel.getSelectedRow()); }),
                tombol("Hapus", this::hapus),
                tombol("Pilih Foto", () -> {
                    if (!terpilih()) return;
                    int id = Integer.parseInt(nilai(tabel.getSelectedRow(), 0));
                    var pilih = new JFileChooser();
                    pilih.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Gambar (JPG, PNG)", "jpg", "jpeg", "png"));
                    if (pilih.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
                    var file = pilih.getSelectedFile();
                    kerja(() -> { barangC.simpanFoto(id, file); return true; }, ok -> pesan("Foto tersimpan."));
                })), BorderLayout.SOUTH);
        cari.addActionListener(e -> muat());
    }
    void muat() {
        String q = "%" + cari.getText().trim() + "%";
        kerja(() -> barangC.cariBarang(q, q, q),
                tabel::setModel);
    }
    private boolean terpilih() {
        if (tabel.getSelectedRow() >= 0) return true;
        pesan("Klik dulu salah satu barang di tabel.");
        return false;
    }
    private String nilai(int baris, int kolom) { return String.valueOf(tabel.getValueAt(baris, kolom)); }

    private record Kategori(int id, String nama) {
        @Override public String toString() { return nama; }
    }
    private void form(int r) {
        Integer id = r < 0 ? null : Integer.valueOf(nilai(r, 0));
        String[] lama = r < 0 ? new String[]{"", "", "", "1", "", "Baik", "Ya"}
                : new String[]{nilai(r, 1), nilai(r, 2), nilai(r, 3), nilai(r, 4), nilai(r, 5), nilai(r, 6), nilai(r, 7)};
        kerja(() -> barangC.daftarKategori(), k -> {
            var kategori = new JComboBox<Kategori>();
            for (int i = 0; i < k.getRowCount(); i++) {
                var item = new Kategori(((Number) k.getValueAt(i, 0)).intValue(), (String) k.getValueAt(i, 1));
                kategori.addItem(item);
                if (item.nama().equals(lama[2])) kategori.setSelectedItem(item);
            }
            var kode = new JTextField(lama[0]); var nama = new JTextField(lama[1]);
            var jumlah = new JTextField(lama[3]); var tarif = new JTextField(lama[4]);
            var kondisi = new JComboBox<>(new String[]{"Baik", "Perlu perbaikan", "Rusak"});
            kondisi.setSelectedItem(lama[5]);
            var aktif = new JCheckBox("Aktif disewakan", lama[6].equals("Ya"));
            Object[] isi = {"Kode", kode, "Nama", nama, "Kategori", kategori, "Jumlah total", jumlah,
                    "Tarif per hari (tanpa titik)", tarif, "Kondisi", kondisi, aktif};
            if (JOptionPane.showConfirmDialog(this, isi, id == null ? "Tambah Barang" : "Ubah Barang",
                    JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
            try {
                String kd = kode.getText().trim(), nm = nama.getText().trim(), kon = (String) kondisi.getSelectedItem();
                int kat = ((Kategori) kategori.getSelectedItem()).id(), jml = Integer.parseInt(jumlah.getText().trim());
                var trf = new BigDecimal(tarif.getText().trim());
                boolean on = aktif.isSelected();
                kerja(() -> { barangC.simpanBarang(id, kd, nm, kat, jml, trf, kon, on); return true; },
                        ok -> { pesan("Barang tersimpan."); muat(); });
            } catch (NumberFormatException e) { pesan("Jumlah dan tarif harus berupa angka."); }
        });
    }
    private void hapus() {
        if (!terpilih()) return;
        int r = tabel.getSelectedRow(), id = Integer.parseInt(nilai(r, 0));
        if (JOptionPane.showConfirmDialog(this, "Hapus " + nilai(r, 2) + "?", "Konfirmasi",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        kerja(() -> { barangC.hapusBarang(id); return true; }, ok -> muat());
    }
}
