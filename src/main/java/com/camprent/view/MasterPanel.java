package com.camprent.view;
import static com.camprent.view.App.*;
import java.awt.*;
import javax.swing.*;

/** Satu panel CRUD yang dipakai untuk Kategori dan Pelanggan. */
class MasterPanel extends JPanel {
    private final JTable tabel = new JTable();
    private final JTextField cari = new JTextField(20);
    private final String nama, kolomId;
    private final String[] kolom, label;
    private final int wajib;

    /** wajib: jumlah kolom pertama yang tidak boleh kosong. */
    MasterPanel(String nama, String kolomId, String[] kolom, String[] label, int wajib) {
        super(new BorderLayout(8, 8));
        this.nama = nama; this.kolomId = kolomId; this.kolom = kolom; this.label = label; this.wajib = wajib;
        tabel.setRowHeight(26); rapikan(tabel);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(baris(new JLabel("Cari:"), cari, tombol("Cari", this::muat)), BorderLayout.NORTH);
        add(new JScrollPane(tabel));
        add(baris(tombol("Tambah", () -> form(-1)),
                tombol("Ubah", () -> { if (terpilih()) form(tabel.getSelectedRow()); }),
                tombol("Hapus", this::hapus)), BorderLayout.SOUTH);
        cari.addActionListener(e -> muat());
    }
    void muat() {
        String q = "%" + cari.getText().trim() + "%";
        kerja(() -> barangC.cariData(nama, kolomId, kolom, q), m -> {
            var judul = new java.util.Vector<String>();
            judul.add("ID");
            for (String l : label) judul.add(l);
            m.setColumnIdentifiers(judul);
            tabel.setModel(m);
        });
    }
    private boolean terpilih() {
        if (tabel.getSelectedRow() >= 0) return true;
        pesan("Klik dulu salah satu baris di tabel.");
        return false;
    }
    private void form(int r) {
        Integer id = r < 0 ? null : Integer.valueOf(tabel.getValueAt(r, 0).toString());
        var isian = new JTextField[kolom.length];
        var isi = new Object[kolom.length * 2];
        for (int i = 0; i < kolom.length; i++) {
            Object lama = r < 0 ? null : tabel.getValueAt(r, i + 1);
            isian[i] = new JTextField(lama == null ? "" : lama.toString(), 25);
            isi[i * 2] = label[i];
            isi[i * 2 + 1] = isian[i];
        }
        if (JOptionPane.showConfirmDialog(this, isi, id == null ? "Tambah" : "Ubah",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        var nilai = new String[kolom.length];
        for (int i = 0; i < kolom.length; i++) {
            nilai[i] = isian[i].getText().trim();
            if (i < wajib && nilai[i].isEmpty()) { pesan(label[i] + " wajib diisi."); return; }
        }
        kerja(() -> { barangC.simpanData(nama, kolomId, kolom, id, nilai); return true; }, ok -> muat());
    }
    private void hapus() {
        if (!terpilih()) return;
        int id = Integer.parseInt(tabel.getValueAt(tabel.getSelectedRow(), 0).toString());
        if (JOptionPane.showConfirmDialog(this, "Hapus data ini?", "Konfirmasi",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        kerja(() -> { barangC.hapusData(nama, kolomId, id); return true; }, ok -> muat());
    }
}
