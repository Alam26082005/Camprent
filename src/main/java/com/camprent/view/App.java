package com.camprent.view;
import com.camprent.controller.*;
import com.formdev.flatlaf.FlatLightLaf;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class App {
    static final AkunController akunC = new AkunController();
    static final BarangController barangC = new BarangController();
    static final PenyewaanController sewaC = new PenyewaanController();
    static final Color HIJAU = new Color(34, 85, 51), KREM = new Color(247, 243, 230);
    static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("dd-MM-uuuu").withResolverStyle(ResolverStyle.STRICT);

    static final String[] JAMINAN = {"- Pilih jaminan -", "KTP", "SIM", "Kartu Mahasiswa/Pelajar"};

    static String rupiah(Object v) {
        var f = java.text.NumberFormat.getIntegerInstance(new Locale("id", "ID"));
        return "Rp" + f.format(v);
    }
    /** Format Rupiah dan tanggal hanya pada tampilan; nilai di tabel tidak berubah. */
    static void rapikan(JTable tabel) {
        tabel.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean fok, int r, int c) {
                String kolom = t.getColumnName(c);
                Object teks = v;
                if (v instanceof Number && kolom.matches("(?i).*(tarif|harga|total|nilai|denda|kerusakan|tambahan).*")) teks = rupiah(v);
                else if (v instanceof java.sql.Date d) teks = d.toLocalDate().format(TGL);
                return super.getTableCellRendererComponent(t, teks, sel, fok, r, c);
            }
        });
    }

    static <T> void kerja(Callable<T> tugas, Consumer<T> selesai) {
        new SwingWorker<T, Void>() {
            protected T doInBackground() throws Exception { return tugas.call(); }
            protected void done() {
                try { selesai.accept(get()); }
                catch (Exception e) { pesan("Gagal: " + (e.getCause() == null ? e : e.getCause()).getMessage()); }
            }
        }.execute();
    }
    static void pesan(String s) { JOptionPane.showMessageDialog(null, s); }
    static JButton tombol(String teks, Runnable aksi) {
        var b = new JButton(teks);
        b.setBackground(HIJAU); b.setForeground(Color.WHITE);
        b.addActionListener(e -> {
            try { aksi.run(); } catch (Exception x) { pesan("Input tidak valid: " + x.getMessage()); }
        });
        return b;
    }
    static JFrame frame(String judul, Component isi, int w, int h) {
        var f = new JFrame("CAMPrent - " + judul);
        f.add(isi); f.setSize(w, h); f.setLocationRelativeTo(null);
        f.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE); f.setVisible(true);
        return f;
    }
    static JPanel baris(Component... c) {
        var p = new JPanel(); p.setBackground(KREM);
        for (var x : c) p.add(x);
        return p;
    }
    public static void login() {
        FlatLightLaf.setup();
        var user = new JTextField(); var pass = new JPasswordField();
        var p = new JPanel(new GridLayout(0, 1, 6, 6));
        p.setBackground(KREM); p.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        var f = new JFrame[1];
        p.add(new JLabel("HEMPAS ANGIN - Sewa Tenda & Outdoor", SwingConstants.CENTER));
        p.add(new JLabel("Username admin / Email pelanggan")); p.add(user);
        p.add(new JLabel("Password")); p.add(pass);
        p.add(tombol("Masuk", () -> {
            String u = user.getText(), w = new String(pass.getPassword());
            kerja(() -> {
                Integer adm = akunC.login(u, w);
                if (adm != null) return new int[]{1, adm};
                Integer pel = akunC.loginPelanggan(u, w);
                return pel == null ? null : new int[]{0, pel};
            }, id -> {
                if (id == null) { pesan("Username/password salah atau akun nonaktif."); return; }
                f[0].dispose();
                if (id[0] == 1) admin(id[1]); else PelangganView.buka(id[1]);
            });
        }));
        p.add(tombol("Daftar Akun Pelanggan", PelangganView::daftar));
        p.add(tombol("Keluar", () -> System.exit(0)));
        f[0] = frame("Login", p, 380, 360);
        f[0].setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }
    static void admin(int idAdmin) {
        var tabel = new JTable(); tabel.setRowHeight(26); rapikan(tabel);
        Runnable muat = () -> kerja(() -> sewaC.daftarPenyewaan(),
            tabel::setModel);
        Consumer<Boolean> putus = setuju -> {
            int r = tabel.getSelectedRow();
            if (r < 0 || JOptionPane.showConfirmDialog(null, "Lanjutkan?", "Konfirmasi", JOptionPane.YES_NO_OPTION) != 0) return;
            int id = ((Number) tabel.getValueAt(r, 0)).intValue();
            String jaminan = null;
            if (setuju) {
                var pilih = new JComboBox<>(JAMINAN);
                Object[] isi = {"Jaminan yang diterima dari pelanggan:", pilih};
                if (JOptionPane.showConfirmDialog(null, isi, "Jaminan", JOptionPane.OK_CANCEL_OPTION) != 0) return;
                if (pilih.getSelectedIndex() == 0) { pesan("Jaminan wajib dipilih."); return; }
                jaminan = (String) pilih.getSelectedItem();
            }
            String j = jaminan;
            kerja(() -> { sewaC.putuskan(id, idAdmin, setuju, j); return true; }, ok -> muat.run());
        };
        var p = new JPanel(new BorderLayout());
        p.add(new JScrollPane(tabel));
        p.add(baris(tombol("Setujui", () -> putus.accept(true)), tombol("Tolak", () -> {
                    int r = tabel.getSelectedRow();
                    if (r < 0) return;
                    int id = ((Number) tabel.getValueAt(r, 0)).intValue();
                    var pilih = new JComboBox<>(new String[]{"- Pilih alasan -", "Stok peralatan tidak tersedia", "Jadwal bentrok dengan pelanggan lain",
                            "Data pelanggan tidak lengkap", "Identitas pelanggan tidak valid", "Peralatan rusak atau dalam perawatan",
                            "Persyaratan penyewaan belum terpenuhi", "Alasan lainnya"});
                    var lain = new JTextField(); var cat = new JTextField();
                    lain.setEnabled(false);
                    pilih.addActionListener(e -> lain.setEnabled(pilih.getSelectedIndex() == 7));
                    Object[] isi = {"Alasan", pilih, "Alasan lainnya", lain, "Catatan admin (opsional)", cat};
                    if (JOptionPane.showConfirmDialog(null, isi, "Konfirmasi Penolakan", JOptionPane.OK_CANCEL_OPTION) != 0) return;
                    String alasan = pilih.getSelectedIndex() == 0 ? "" : pilih.getSelectedIndex() == 7 ? lain.getText().trim() : (String) pilih.getSelectedItem();
                    String ct = cat.getText().trim();
                    kerja(() -> { sewaC.tolak(id, idAdmin, alasan, ct); return true; }, ok -> muat.run());
                }),
                tombol("Pengembalian", () -> {
                    int r = tabel.getSelectedRow();
                    if (r >= 0) kembali(((Number) tabel.getValueAt(r, 0)).intValue(), idAdmin, muat);
                }), tombol("Verifikasi Bayar", () -> {
                    int r = tabel.getSelectedRow();
                    if (r < 0) return;
                    int id = ((Number) tabel.getValueAt(r, 0)).intValue();
                    String bayar = tabel.getValueAt(r, tabel.getColumnCount() - 1).toString();
                    if (bayar.equals("Lunas")) { pesan("Sudah lunas."); return; }
                    boolean tunggu = bayar.equals("Menunggu Verifikasi");
                    String[] opsi = tunggu ? new String[]{"Terima (Lunas)", "Tolak Pembayaran", "Batal"}
                            : new String[]{"Catat Tunai Lunas", "Batal"};
                    int p2 = JOptionPane.showOptionDialog(null, "Total: " + rupiah(tabel.getValueAt(r, 7)) + "\nStatus: " + bayar,
                            "Pembayaran", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, opsi, opsi[opsi.length - 1]);
                    if (p2 < 0 || p2 == opsi.length - 1) return;
                    kerja(() -> {
                        if (tunggu) sewaC.verifikasi(id, idAdmin, p2 == 0); else sewaC.bayarTunai(id, idAdmin);
                        return true;
                    }, ok -> muat.run());
                }), tombol("Muat ulang", muat)), BorderLayout.SOUTH);
        var kartu = new CardLayout();
        var isi = new JPanel(kartu);
        var barang = new BarangPanel();
        isi.add(p, "sewa"); isi.add(barang, "barang");
        var kategori = new MasterPanel("kategori_barang", "id_kategori",
                new String[]{"nama_kategori"}, new String[]{"Nama kategori"}, 1);
        var pelanggan = new MasterPanel("pelanggan", "id_pelanggan",
                new String[]{"nama_pelanggan", "no_telp", "alamat", "akun_instagram"},
                new String[]{"Nama", "No. telepon", "Alamat", "Instagram"}, 3);
        isi.add(kategori, "kategori"); isi.add(pelanggan, "pelanggan");
        var transaksi = new TransaksiPanel(idAdmin);
        isi.add(transaksi, "transaksi");
        var dashboard = new DashboardPanel();
        var laporan = new LaporanPanel();
        var pengguna = new PenggunaPanel(idAdmin);
        isi.add(dashboard, "dashboard"); isi.add(laporan, "laporan"); isi.add(pengguna, "pengguna");
        kartu.show(isi, "dashboard"); dashboard.muat();
        var menu = new JPanel(new GridLayout(0, 1, 0, 8));
        menu.setBackground(HIJAU);
        var judul = new JLabel("CAMPrent", SwingConstants.CENTER);
        judul.setForeground(Color.WHITE);
        menu.add(judul);
        menu.add(tombol("\u2302  Dashboard", () -> { kartu.show(isi, "dashboard"); dashboard.muat(); }));
        menu.add(tombol("\u2630  Penyewaan", () -> { kartu.show(isi, "sewa"); muat.run(); }));
        menu.add(tombol("\u271A  Transaksi Baru", () -> { kartu.show(isi, "transaksi"); transaksi.muat(); }));
        menu.add(tombol("\u25A6  Data Barang", () -> { kartu.show(isi, "barang"); barang.muat(); }));
        menu.add(tombol("\u25C8  Kategori", () -> { kartu.show(isi, "kategori"); kategori.muat(); }));
        menu.add(tombol("\u263A  Pelanggan", () -> { kartu.show(isi, "pelanggan"); pelanggan.muat(); }));
        menu.add(tombol("\u25A4  Laporan", () -> { kartu.show(isi, "laporan"); laporan.muat(); }));
        menu.add(tombol("\u265F  Pengguna", () -> { kartu.show(isi, "pengguna"); pengguna.muat(); }));
        var f = new JFrame[1];
        menu.add(tombol("\u21A9  Keluar Akun", () -> { f[0].dispose(); login(); }));
        var tombolMenu = Arrays.stream(menu.getComponents()).filter(k -> k instanceof JButton).map(k -> (JButton) k).toList();
        for (var b : tombolMenu) {
            b.setHorizontalAlignment(SwingConstants.LEFT);
            b.addActionListener(e -> tombolMenu.forEach(x -> {
                x.setBackground(x == b ? KREM : HIJAU);
                x.setForeground(x == b ? HIJAU : Color.WHITE);
            }));
        }
        tombolMenu.get(0).setBackground(KREM);
        tombolMenu.get(0).setForeground(HIJAU);
        var samping = new JPanel(new BorderLayout());
        samping.setBackground(HIJAU);
        samping.setBorder(BorderFactory.createEmptyBorder(15, 10, 15, 10));
        samping.add(menu, BorderLayout.NORTH);
        var utama = new JPanel(new BorderLayout());
        utama.add(samping, BorderLayout.WEST); utama.add(isi);
        f[0] = frame("Admin", utama, 1100, 600);
        f[0].setExtendedState(JFrame.MAXIMIZED_BOTH);
        muat.run();
    }
    static void kembali(int id, int admin, Runnable muat) {
        kerja(() -> sewaC.itemSewa(id), d -> {
            var tgl = new JTextField(LocalDate.now().format(TGL));
            var kondisi = new JComboBox<>(new String[]{"Baik", "Ada kerusakan", "Hilang"});
            var denda = new JTextField("0"); var biaya = new JTextField("0");
            var isi = new ArrayList<Object>(List.of("Tanggal kembali aktual", tgl, "Kondisi", kondisi, "Denda per hari (Rp)", denda, "Biaya kerusakan (Rp)", biaya));
            var rusak = new ArrayList<JSpinner>();
            for (int i = 0; i < d.getRowCount(); i++) {
                var s = new JSpinner(new SpinnerNumberModel(0, 0, ((Number) d.getValueAt(i, 2)).intValue(), 1));
                rusak.add(s); isi.add("Unit rusak/hilang: " + d.getValueAt(i, 1)); isi.add(s);
            }
            if (JOptionPane.showConfirmDialog(null, isi.toArray(), "Pengembalian", JOptionPane.OK_CANCEL_OPTION) != 0) return;
            try {
                var hilang = new TreeMap<Integer, Integer>();
                for (int i = 0; i < rusak.size(); i++)
                    if ((int) rusak.get(i).getValue() > 0) hilang.put(((Number) d.getValueAt(i, 0)).intValue(), (int) rusak.get(i).getValue());
                String k = (String) kondisi.getSelectedItem();
                if (k.equals("Baik") != hilang.isEmpty()) { pesan("Kondisi dan jumlah unit rusak/hilang tidak sesuai."); return; }
                var t = LocalDate.parse(tgl.getText(), TGL);
                double dn = Double.parseDouble(denda.getText()), by = Double.parseDouble(biaya.getText());
                kerja(() -> { sewaC.kembalikan(id, admin, t, k, dn, by, hilang); return true; },
                    ok -> { pesan("Pengembalian tersimpan. Jangan lupa kembalikan kartu jaminan pelanggan."); muat.run(); });
            } catch (Exception e) { pesan("Input tidak valid: " + e.getMessage()); }
        });
    }
}
