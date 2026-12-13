package com.camprent.dao;
import java.io.FileInputStream;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import javax.swing.table.DefaultTableModel;
import org.mindrot.jbcrypt.BCrypt;

public class CampDao {
    private Connection open() throws Exception {
        Properties p = new Properties();
        try (var in = new FileInputStream("config/database.properties")) { p.load(in); }
        return DriverManager.getConnection(p.getProperty("db.url"), p.getProperty("db.user"), p.getProperty("db.password"));
    }
    private static PreparedStatement ps(Connection c, String sql, Object... a) throws SQLException {
        PreparedStatement s = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        for (int i = 0; i < a.length; i++) s.setObject(i + 1, a[i]);
        return s;
    }
    private static int exec(Connection c, String sql, Object... a) throws SQLException {
        try (var s = ps(c, sql, a)) {
            s.executeUpdate();
            try (var k = s.getGeneratedKeys()) { return k.next() ? k.getInt(1) : 0; }
        }
    }
    private static DefaultTableModel rows(Connection c, String sql, Object... a) throws SQLException {
        try (var s = ps(c, sql, a); var r = s.executeQuery()) {
            var m = r.getMetaData();
            var t = new DefaultTableModel() { public boolean isCellEditable(int y, int x) { return false; } };
            for (int i = 1; i <= m.getColumnCount(); i++) t.addColumn(m.getColumnLabel(i));
            while (r.next()) {
                var row = new Object[m.getColumnCount()];
                for (int i = 0; i < row.length; i++) row[i] = r.getObject(i + 1);
                t.addRow(row);
            }
            return t;
        }
    }
    public DefaultTableModel query(String sql, Object... a) throws Exception {
        try (var c = open()) { return rows(c, sql, a); }
    }
    /** Membuat admin awal jika tabel pengguna kosong, lalu memverifikasi login. */
    public Integer login(String user, String pass) throws Exception {
        try (var c = open()) {
            if (((Number) rows(c, "SELECT COUNT(*) FROM pengguna").getValueAt(0, 0)).intValue() == 0)
                exec(c, "INSERT INTO pengguna(nama_lengkap,username,password_hash) VALUES(?,?,?)",
                        "Administrator", "admin", BCrypt.hashpw("admin123", BCrypt.gensalt()));
            var t = rows(c, "SELECT id_pengguna,password_hash FROM pengguna WHERE username=? AND aktif=1", user);
            return t.getRowCount() == 1 && BCrypt.checkpw(pass, (String) t.getValueAt(0, 1))
                    ? ((Number) t.getValueAt(0, 0)).intValue() : null;
        }
    }
    private interface Tx { void run(Connection c) throws Exception; }
    private void tx(Tx work) throws Exception {
        try (var c = open()) {
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c.setAutoCommit(false);
            try { work.run(c); c.commit(); }
            catch (Exception e) { c.rollback(); throw e; }
        }
    }
    private static void cekStok(Connection c, int barang, int jumlah) throws Exception {
        rows(c, "SELECT id_barang FROM barang WHERE id_barang=? FOR UPDATE", barang);
        var t = rows(c, "SELECT tersedia FROM v_stok_barang WHERE id_barang=?", barang);
        if (jumlah <= 0 || jumlah > ((Number) t.getValueAt(0, 0)).intValue())
            throw new Exception("Jumlah tidak valid atau stok tidak mencukupi.");
    }
    public void ajukan(int pel, LocalDate sewa, LocalDate kembali, String catatan, Map<Integer, Integer> item) throws Exception {
        tx(c -> {
            int id = exec(c, "INSERT INTO penyewaan(no_transaksi,id_pelanggan,tgl_sewa,tgl_kembali_rencana,status,catatan) VALUES(?,?,?,?,'diajukan',?)",
                    "TRX-" + System.currentTimeMillis(), pel, sewa, kembali, catatan);
            for (var e : item.entrySet()) {
                cekStok(c, e.getKey(), e.getValue());
                exec(c, "INSERT INTO detail_penyewaan(id_penyewaan,id_barang,jumlah,tarif_per_hari,subtotal_per_hari) SELECT ?,id_barang,?,tarif_per_hari,tarif_per_hari*? FROM barang WHERE id_barang=?",
                        id, e.getValue(), e.getValue(), e.getKey());
            }
        });
    }
    private static void kunci(Connection c, int id, String status) throws Exception {
        if (rows(c, "SELECT id_penyewaan FROM penyewaan WHERE id_penyewaan=? AND status=? FOR UPDATE", id, status).getRowCount() == 0)
            throw new Exception("Aksi ini hanya untuk transaksi berstatus " + status + ".");
    }
    public void putuskan(int id, int admin, boolean setuju, String jaminan) throws Exception {
        if (setuju && (jaminan == null || jaminan.isBlank())) throw new Exception("Jaminan wajib diterima sebelum disetujui.");
        tx(c -> {
            kunci(c, id, "diajukan");
            if (setuju) {
                var d = rows(c, "SELECT id_barang,SUM(jumlah) FROM detail_penyewaan WHERE id_penyewaan=? GROUP BY id_barang ORDER BY id_barang", id);
                for (int i = 0; i < d.getRowCount(); i++)
                    cekStok(c, ((Number) d.getValueAt(i, 0)).intValue(), ((Number) d.getValueAt(i, 1)).intValue());
            }
            exec(c, "UPDATE penyewaan SET status=?,id_pengguna=?,jaminan=? WHERE id_penyewaan=?", setuju ? "berjalan" : "batal", admin, jaminan, id);
        });
    }
    /** hilang: id_barang -> jumlah unit rusak/hilang (dikeluarkan dari stok). */
    public void kembalikan(int id, int admin, LocalDate tgl, String kondisi, double denda,
                           double rusak, Map<Integer, Integer> hilang) throws Exception {
        if (denda < 0 || rusak < 0) throw new Exception("Biaya tidak boleh negatif.");
        tx(c -> {
            kunci(c, id, "berjalan");
            exec(c, "INSERT INTO pengembalian(id_penyewaan,id_pengguna,tgl_kembali_aktual,kondisi_kembali,tarif_denda_per_hari,biaya_kerusakan) VALUES(?,?,?,?,?,?)",
                    id, admin, tgl, kondisi, denda, rusak);
            for (var e : hilang.entrySet())
                exec(c, "UPDATE barang SET jumlah_total=jumlah_total-? WHERE id_barang=?", e.getValue(), e.getKey());
            exec(c, "UPDATE penyewaan SET status='selesai' WHERE id_penyewaan=?", id);
        });
    }
    /** id null berarti tambah barang baru. */
    public void simpanBarang(Integer id, String kode, String nama, int kategori, int jumlah,
                             java.math.BigDecimal tarif, String kondisi, boolean aktif) throws Exception {
        if (kode.isBlank() || nama.isBlank() || jumlah < 0 || tarif.signum() <= 0)
            throw new Exception("Kode dan nama wajib diisi, jumlah minimal 0, tarif lebih dari 0.");
        tx(c -> {
            if (id == null) {
                exec(c, "INSERT INTO barang(kode_barang,nama_barang,id_kategori,jumlah_total,tarif_per_hari,kondisi,aktif) VALUES(?,?,?,?,?,?,?)",
                        kode, nama, kategori, jumlah, tarif, kondisi, aktif);
                return;
            }
            rows(c, "SELECT id_barang FROM barang WHERE id_barang=? FOR UPDATE", id);
            var t = rows(c, "SELECT COALESCE(SUM(d.jumlah),0) FROM detail_penyewaan d JOIN penyewaan p USING(id_penyewaan) WHERE d.id_barang=? AND p.status='berjalan'", id);
            int disewa = ((Number) t.getValueAt(0, 0)).intValue();
            if (jumlah < disewa) throw new Exception("Jumlah total tidak boleh kurang dari yang sedang disewa (" + disewa + ").");
            exec(c, "UPDATE barang SET kode_barang=?,nama_barang=?,id_kategori=?,jumlah_total=?,tarif_per_hari=?,kondisi=?,aktif=? WHERE id_barang=?",
                    kode, nama, kategori, jumlah, tarif, kondisi, aktif, id);
        });
    }
    public void hapusBarang(int id) throws Exception {
        try (var c = open()) { exec(c, "DELETE FROM barang WHERE id_barang=?", id); }
        catch (SQLIntegrityConstraintViolationException e) {
            throw new Exception("Barang sudah pernah disewa. Nonaktifkan saja, jangan dihapus.");
        }
    }
    /** tabel dan kolom berasal dari kode program, bukan input pengguna. */
    public void simpanData(String tabel, String kolomId, String[] kolom, Integer id, String[] nilai) throws Exception {
        var a = new ArrayList<Object>(Arrays.asList((Object[]) nilai));
        String sql;
        if (id == null) {
            sql = "INSERT INTO " + tabel + "(" + String.join(",", kolom) + ") VALUES("
                    + String.join(",", Collections.nCopies(kolom.length, "?")) + ")";
        } else {
            sql = "UPDATE " + tabel + " SET " + String.join("=?,", kolom) + "=? WHERE " + kolomId + "=?";
            a.add(id);
        }
        try (var c = open()) { exec(c, sql, a.toArray()); }
        catch (SQLIntegrityConstraintViolationException e) { throw new Exception("Data dengan nama tersebut sudah ada."); }
    }
    public void hapusData(String tabel, String kolomId, int id) throws Exception {
        try (var c = open()) { exec(c, "DELETE FROM " + tabel + " WHERE " + kolomId + "=?", id); }
        catch (SQLIntegrityConstraintViolationException e) {
            throw new Exception("Data masih dipakai oleh data lain, tidak bisa dihapus.");
        }
    }
    /** Transaksi langsung oleh admin: semua tersimpan atau semua dibatalkan. */
    public String transaksi(int pelanggan, int admin, LocalDate sewa, LocalDate kembali, String metode,
                            String jaminan, String catatan, Map<Integer, Integer> item) throws Exception {
        if (jaminan == null || jaminan.isBlank()) throw new Exception("Jaminan wajib diisi.");
        if (item.isEmpty() || kembali.isBefore(sewa)) throw new Exception("Pilih barang dan periksa tanggal.");
        String nomor = "TRX-" + System.currentTimeMillis();
        tx(c -> {
            int id = exec(c, "INSERT INTO penyewaan(no_transaksi,id_pelanggan,id_pengguna,tgl_sewa,tgl_kembali_rencana,status,metode_bayar,jaminan,catatan) VALUES(?,?,?,?,?,'berjalan',?,?,?)",
                    nomor, pelanggan, admin, sewa, kembali, metode, jaminan, catatan);
            for (var e : item.entrySet()) {
                cekStok(c, e.getKey(), e.getValue()); // dicek sebelum detail disimpan
                exec(c, "INSERT INTO detail_penyewaan(id_penyewaan,id_barang,jumlah,tarif_per_hari,subtotal_per_hari) SELECT ?,id_barang,?,tarif_per_hari,tarif_per_hari*? FROM barang WHERE id_barang=?",
                        id, e.getValue(), e.getValue(), e.getKey());
            }
        });
        return nomor;
    }
    public void daftar(String nama, String hp, String email, String alamat, String pass) throws Exception {
        if (nama.isBlank() || hp.isBlank() || alamat.isBlank() || !email.contains("@") || pass.length() < 6)
            throw new Exception("Lengkapi data, email harus valid, password minimal 6 karakter.");
        try (var c = open()) {
            exec(c, "INSERT INTO pelanggan(nama_pelanggan,no_telp,email,alamat,password_hash) VALUES(?,?,?,?,?)",
                    nama, hp, email, alamat, BCrypt.hashpw(pass, BCrypt.gensalt()));
        } catch (SQLIntegrityConstraintViolationException e) { throw new Exception("Email sudah terdaftar."); }
    }
    public Integer loginPelanggan(String email, String pass) throws Exception {
        var t = query("SELECT id_pelanggan,password_hash FROM pelanggan WHERE email=?", email);
        return t.getRowCount() == 1 && BCrypt.checkpw(pass, (String) t.getValueAt(0, 1))
                ? ((Number) t.getValueAt(0, 0)).intValue() : null;
    }
    public void tolak(int id, int admin, String alasan, String catatan) throws Exception {
        if (alasan.isBlank()) throw new Exception("Alasan penolakan wajib diisi.");
        tx(c -> {
            kunci(c, id, "diajukan");
            exec(c, "UPDATE penyewaan SET status='batal',id_pengguna=?,alasan_penolakan=?,catatan_admin=? WHERE id_penyewaan=?",
                    admin, alasan, catatan, id);
        });
    }
    /** Pelanggan hanya bisa membayar penyewaan miliknya yang sudah disetujui. */
    public void bayar(String nomor, int pelanggan, String metode) throws Exception {
        tx(c -> {
            var t = rows(c, "SELECT id_penyewaan FROM penyewaan WHERE no_transaksi=? AND id_pelanggan=? AND status='berjalan' FOR UPDATE", nomor, pelanggan);
            if (t.getRowCount() == 0) throw new Exception("Hanya pengajuan yang Disetujui yang bisa dibayar.");
            int id = ((Number) t.getValueAt(0, 0)).intValue();
            var b = rows(c, "SELECT status_bayar FROM pembayaran WHERE id_penyewaan=?", id);
            if (b.getRowCount() > 0 && !b.getValueAt(0, 0).equals("Ditolak"))
                throw new Exception("Pembayaran sudah dikirim.");
            exec(c, "INSERT INTO pembayaran(id_penyewaan,metode,jumlah,status_bayar) SELECT ?,?,total,'Menunggu Verifikasi' FROM v_total_penyewaan WHERE id_penyewaan=? "
                    + "ON DUPLICATE KEY UPDATE metode=VALUES(metode),status_bayar='Menunggu Verifikasi',tgl_bayar=NOW()", id, metode, id);
        });
    }
    public void verifikasi(int id, int admin, boolean sah) throws Exception {
        tx(c -> {
            if (exec0(c, "UPDATE pembayaran SET status_bayar=?,id_pengguna=? WHERE id_penyewaan=? AND status_bayar='Menunggu Verifikasi'",
                    sah ? "Lunas" : "Ditolak", admin, id) == 0) throw new Exception("Tidak ada pembayaran yang menunggu verifikasi.");
        });
    }
    /** Untuk pelanggan yang membayar tunai langsung di tempat. */
    public void bayarTunai(int id, int admin) throws Exception {
        tx(c -> {
            kunci(c, id, "berjalan");
            exec(c, "INSERT INTO pembayaran(id_penyewaan,metode,jumlah,status_bayar,id_pengguna) SELECT ?,'Tunai',total,'Lunas',? FROM v_total_penyewaan WHERE id_penyewaan=? "
                    + "ON DUPLICATE KEY UPDATE metode='Tunai',status_bayar='Lunas',id_pengguna=VALUES(id_pengguna),tgl_bayar=NOW()", id, admin, id);
        });
    }
    private static int exec0(Connection c, String sql, Object... a) throws SQLException {
        try (var s = ps(c, sql, a)) { return s.executeUpdate(); }
    }
    /** id null = tambah. Password kosong saat ubah berarti tidak diganti. */
    public void simpanPengguna(Integer id, String nama, String user, String pass, boolean aktif) throws Exception {
        if (nama.isBlank() || user.isBlank() || ((id == null || !pass.isEmpty()) && pass.length() < 6))
            throw new Exception("Nama dan username wajib, password minimal 6 karakter.");
        String hash = pass.isEmpty() ? null : BCrypt.hashpw(pass, BCrypt.gensalt());
        try (var c = open()) {
            if (id == null) exec(c, "INSERT INTO pengguna(nama_lengkap,username,password_hash,aktif) VALUES(?,?,?,?)", nama, user, hash, aktif);
            else exec(c, "UPDATE pengguna SET nama_lengkap=?,username=?,password_hash=COALESCE(?,password_hash),aktif=? WHERE id_pengguna=?", nama, user, hash, aktif, id);
        } catch (SQLIntegrityConstraintViolationException e) { throw new Exception("Username sudah dipakai."); }
    }
    /** Menyalin foto ke folder "foto" lalu menyimpan lokasinya. */
    public void simpanFoto(int id, java.io.File asal) throws Exception {
        String n = asal.getName().toLowerCase();
        if (!n.matches(".*\\.(jpg|jpeg|png)")) throw new Exception("Pilih file JPG atau PNG.");
        var tujuan = java.nio.file.Path.of("foto", "barang_" + id + n.substring(n.lastIndexOf('.')));
        java.nio.file.Files.createDirectories(tujuan.getParent());
        java.nio.file.Files.copy(asal.toPath(), tujuan, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        try (var c = open()) { exec(c, "UPDATE barang SET foto=? WHERE id_barang=?", tujuan.toString(), id); }
    }
}
