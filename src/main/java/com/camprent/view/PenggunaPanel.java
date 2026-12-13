package com.camprent.view;
import static com.camprent.view.App.*;
import java.awt.*;
import javax.swing.*;

class PenggunaPanel extends JPanel {
    private final JTable tabel = new JTable();
    private final JTextField cari = new JTextField(20);
    private final int saya;

    PenggunaPanel(int saya) {
        super(new BorderLayout(8, 8));
        this.saya = saya;
        tabel.setRowHeight(26); rapikan(tabel);
        add(baris(new JLabel("Cari:"), cari, tombol("Cari", this::muat)), BorderLayout.NORTH);
        add(new JScrollPane(tabel));
        add(baris(tombol("Tambah", () -> form(-1)),
                tombol("Ubah", () -> { if (tabel.getSelectedRow() >= 0) form(tabel.getSelectedRow()); }),
                tombol("Hapus", this::hapus)), BorderLayout.SOUTH);
    }
    void muat() {
        String q = "%" + cari.getText().trim() + "%";
        kerja(() -> akunC.cariPengguna(q, q),
                tabel::setModel);
    }
    private void form(int r) {
        Integer id = r < 0 ? null : Integer.valueOf(tabel.getValueAt(r, 0).toString());
        var nama = new JTextField(r < 0 ? "" : tabel.getValueAt(r, 1).toString());
        var user = new JTextField(r < 0 ? "" : tabel.getValueAt(r, 2).toString());
        var pass = new JPasswordField();
        var aktif = new JCheckBox("Akun aktif", r < 0 || tabel.getValueAt(r, 3).equals("Ya"));
        Object[] isi = {"Nama lengkap", nama, "Username", user, id == null ? "Password" : "Password baru (kosongkan jika tetap)", pass, aktif};
        if (JOptionPane.showConfirmDialog(this, isi, "Pengguna", JOptionPane.OK_CANCEL_OPTION) != 0) return;
        if (id != null && id == saya && !aktif.isSelected()) { pesan("Tidak bisa menonaktifkan akun sendiri."); return; }
        String n = nama.getText().trim(), u = user.getText().trim(), p = new String(pass.getPassword());
        boolean on = aktif.isSelected();
        kerja(() -> { akunC.simpanPengguna(id, n, u, p, on); return true; }, ok -> muat());
    }
    private void hapus() {
        int r = tabel.getSelectedRow();
        if (r < 0) return;
        int id = Integer.parseInt(tabel.getValueAt(r, 0).toString());
        if (id == saya) { pesan("Tidak bisa menghapus akun sendiri."); return; }
        if (JOptionPane.showConfirmDialog(this, "Hapus pengguna ini?", "Konfirmasi", JOptionPane.YES_NO_OPTION) != 0) return;
        kerja(() -> { barangC.hapusData("pengguna", "id_pengguna", id); return true; }, ok -> muat());
    }
}
