package com.camprent.view;
import static com.camprent.view.App.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.*;
import javax.swing.*;
import javax.swing.table.*;

class PelangganView {
    private static Icon foto(Object lokasi) {
        if (lokasi == null || !new java.io.File(lokasi.toString()).isFile()) return null;
        var gambar = new ImageIcon(lokasi.toString()).getImage();
        return new ImageIcon(gambar.getScaledInstance(100, 75, Image.SCALE_SMOOTH));
    }
    static void daftar() {
        var nama = new JTextField(); var hp = new JTextField(); var email = new JTextField();
        var alamat = new JTextField(); var pass = new JPasswordField();
        Object[] isi = {"Nama", nama, "No. HP", hp, "Email", email, "Alamat", alamat, "Password (min. 6)", pass};
        if (JOptionPane.showConfirmDialog(null, isi, "Daftar Akun", JOptionPane.OK_CANCEL_OPTION) != 0) return;
        String n = nama.getText().trim(), h = hp.getText().trim(), e = email.getText().trim(),
                a = alamat.getText().trim(), p = new String(pass.getPassword());
        kerja(() -> { akunC.daftar(n, h, e, a, p); return true; }, ok -> pesan("Akun dibuat. Silakan login dengan email."));
    }
    static void buka(int id) {
        var katalog = new JTable(); var riwayat = new JTable();
        katalog.setRowHeight(26); rapikan(katalog); riwayat.setRowHeight(26); rapikan(riwayat);
        Runnable muat = () -> {
            kerja(() -> sewaC.katalog(), m -> {
                var edit = new DefaultTableModel(new String[]{"ID", "Peralatan", "Harga/hari", "Kondisi", "Stok", "Sewa", "Foto"}, 0) {
                    @Override public Class<?> getColumnClass(int c) { return c == 6 ? Icon.class : Object.class; }
                    @Override public boolean isCellEditable(int r, int c) { return c == 5; }
                };
                for (int i = 0; i < m.getRowCount(); i++)
                    edit.addRow(new Object[]{m.getValueAt(i, 0), m.getValueAt(i, 1), m.getValueAt(i, 2), m.getValueAt(i, 3), m.getValueAt(i, 4), 0, foto(m.getValueAt(i, 5))});
                katalog.setModel(edit);
                katalog.setRowHeight(80);
            });
            kerja(() -> sewaC.riwayat(id), m -> {
                riwayat.setModel(m);
                riwayat.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
                    @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean fok, int r, int c) {
                        var x = super.getTableCellRendererComponent(t, v, false, fok, r, c);
                        String st = String.valueOf(v);
                        x.setBackground(st.startsWith("Menunggu") ? Color.YELLOW : st.equals("Disetujui") ? new Color(160, 220, 160)
                                : st.equals("Ditolak") ? new Color(245, 160, 160) : Color.WHITE);
                        return x;
                    }
                });
            });
        };
        var sewa = new JTextField(LocalDate.now().format(TGL), 10);
        var kembali = new JTextField(LocalDate.now().plusDays(1).format(TGL), 10);
        var catatan = new JTextField(20);
        var ajukan = tombol("Ajukan Penyewaan", () -> {
            if (katalog.isEditing()) katalog.getCellEditor().stopCellEditing();
            var item = new TreeMap<Integer, Integer>();
            for (int i = 0; i < katalog.getRowCount(); i++) {
                int n = Integer.parseInt(katalog.getValueAt(i, 5).toString().trim());
                if (n < 0) throw new IllegalArgumentException("jumlah negatif");
                if (n > 0) item.put(((Number) katalog.getValueAt(i, 0)).intValue(), n);
            }
            var a = LocalDate.parse(sewa.getText(), TGL);
            var b = LocalDate.parse(kembali.getText(), TGL);
            if (item.isEmpty()) { pesan("Isi kolom Sewa minimal satu barang."); return; }
            if (b.isBefore(a) || a.isBefore(LocalDate.now())) { pesan("Periksa tanggal sewa dan kembali."); return; }
            String ct = catatan.getText();
            kerja(() -> { sewaC.ajukan(id, a, b, ct, item); return true; },
                    ok -> { pesan("Pengajuan terkirim. Status: Menunggu Konfirmasi."); muat.run(); });
        });
        var form = new JPanel(new BorderLayout());
        form.add(new JScrollPane(katalog));
        form.add(baris(new JLabel("Mulai"), sewa, new JLabel("Kembali"), kembali, new JLabel("Catatan"), catatan, ajukan), BorderLayout.SOUTH);
        var hal = new JPanel(new BorderLayout());
        hal.add(new JScrollPane(riwayat));
        hal.add(baris(tombol("Bayar", () -> {
            int r = riwayat.getSelectedRow();
            if (r < 0) { pesan("Pilih penyewaan yang akan dibayar."); return; }
            String nomor = riwayat.getValueAt(r, 0).toString();
            var metode = new JComboBox<>(new String[]{"Transfer", "QRIS", "Tunai"});
            Object[] isi = {"Total: " + rupiah(riwayat.getValueAt(r, 4)), "Metode pembayaran:", metode};
            if (JOptionPane.showConfirmDialog(null, isi, "Pembayaran", JOptionPane.OK_CANCEL_OPTION) != 0) return;
            String m = (String) metode.getSelectedItem();
            kerja(() -> { sewaC.bayar(nomor, id, m); return true; },
                    ok -> { pesan("Pembayaran dikirim, menunggu verifikasi admin."); muat.run(); });
        })), BorderLayout.SOUTH);
        var tab = new JTabbedPane();
        tab.addTab("Katalog", form);
        tab.addTab("Riwayat Penyewaan", hal);
        var p = new JPanel(new BorderLayout());
        p.add(tab);
        var f = new JFrame[1];
        p.add(baris(new JLabel("Bawa jaminan (KTP/SIM/Kartu Mahasiswa) saat mengambil barang."), tombol("Muat ulang", muat),
                tombol("Keluar Akun", () -> { f[0].dispose(); login(); })), BorderLayout.SOUTH);
        f[0] = frame("Pelanggan", p, 1000, 600);
        muat.run();
    }
}
