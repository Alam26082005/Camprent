package com.camprent.dao;
import java.time.LocalDate;
import java.util.*;
import javax.swing.table.DefaultTableModel;

/** Semua query SELECT untuk tampilan. */
public class QueryDao {
    private final CampDao db = new CampDao();
    public DefaultTableModel daftarPenyewaan(Object... a) throws Exception {
        return db.query("SELECT p.id_penyewaan ID,p.no_transaksi Nomor,c.nama_pelanggan Pelanggan,c.no_telp Telepon,(SELECT GROUP_CONCAT(CONCAT(b.nama_barang,' x',d.jumlah) SEPARATOR ', ') FROM detail_penyewaan d JOIN barang b USING(id_barang) WHERE d.id_penyewaan=p.id_penyewaan) Barang,DATE_FORMAT(p.tgl_sewa,'%d-%m-%Y') Sewa,DATE_FORMAT(p.tgl_kembali_rencana,'%d-%m-%Y') Kembali,t.total Total,p.jaminan Jaminan,CASE p.status WHEN 'diajukan' THEN 'Menunggu Konfirmasi' WHEN 'berjalan' THEN 'Disetujui' WHEN 'batal' THEN 'Ditolak' ELSE 'Selesai' END Status,IF(p.status='berjalan' AND p.tgl_kembali_rencana<CURDATE(),'TERLAMBAT','') Ket,k.total_tambahan Tambahan,COALESCE((SELECT status_bayar FROM pembayaran y WHERE y.id_penyewaan=p.id_penyewaan),'Belum bayar') Bayar FROM penyewaan p JOIN pelanggan c USING(id_pelanggan) JOIN v_total_penyewaan t USING(id_penyewaan) LEFT JOIN v_pengembalian_total k USING(id_penyewaan) ORDER BY p.id_penyewaan DESC", a);
    }
    public DefaultTableModel itemSewa(Object... a) throws Exception {
        return db.query("SELECT d.id_barang,b.nama_barang,SUM(d.jumlah) FROM detail_penyewaan d JOIN barang b USING(id_barang) WHERE d.id_penyewaan=? GROUP BY d.id_barang,b.nama_barang", a);
    }
    public DefaultTableModel cariBarang(Object... a) throws Exception {
        return db.query("SELECT b.id_barang ID,b.kode_barang Kode,b.nama_barang Nama,k.nama_kategori Kategori,b.jumlah_total Jumlah,b.tarif_per_hari Tarif,b.kondisi Kondisi,IF(b.aktif,'Ya','Tidak') Aktif FROM barang b JOIN kategori_barang k USING(id_kategori) WHERE b.kode_barang LIKE ? OR b.nama_barang LIKE ? OR k.nama_kategori LIKE ? ORDER BY b.kode_barang", a);
    }
    public DefaultTableModel daftarKategori(Object... a) throws Exception {
        return db.query("SELECT id_kategori,nama_kategori FROM kategori_barang ORDER BY nama_kategori", a);
    }
    public DefaultTableModel ringkasan(Object... a) throws Exception {
        return db.query("SELECT (SELECT COUNT(*) FROM barang) `Jenis barang`,(SELECT COALESCE(SUM(jumlah_total),0) FROM barang) `Total stok`,"
                + "(SELECT COALESCE(SUM(d.jumlah),0) FROM detail_penyewaan d JOIN penyewaan p USING(id_penyewaan) WHERE p.status='berjalan') `Sedang disewa`,"
                + "(SELECT COUNT(*) FROM penyewaan WHERE status='berjalan') `Penyewaan berjalan`,(SELECT COUNT(*) FROM penyewaan WHERE status='diajukan') `Pengajuan baru`,"
                + "(SELECT COUNT(*) FROM penyewaan WHERE status='berjalan' AND tgl_kembali_rencana<CURDATE()) `Terlambat`,"
                + "(SELECT COALESCE(SUM(t.total),0) FROM v_total_penyewaan t JOIN penyewaan p USING(id_penyewaan) WHERE p.status IN('berjalan','selesai')) `Nilai sewa (Rp)`,"
                + "(SELECT COALESCE(SUM(denda),0) FROM v_pengembalian_total) `Total denda (Rp)`", a);
    }
    public DefaultTableModel grafikBulanan(Object... a) throws Exception {
        return db.query("SELECT DATE_FORMAT(p.tgl_sewa,'%Y-%m') bln,SUM(t.total),COUNT(*) FROM penyewaan p JOIN v_total_penyewaan t USING(id_penyewaan) WHERE p.status IN('berjalan','selesai') GROUP BY bln ORDER BY bln DESC LIMIT 6", a);
    }
    public DefaultTableModel laporanStok(Object... a) throws Exception {
        return db.query("SELECT b.kode_barang Kode,b.nama_barang Nama,k.nama_kategori Kategori,b.jumlah_total Jumlah,s.tersedia Tersedia,b.tarif_per_hari Tarif,b.kondisi Kondisi,IF(b.aktif,'Ya','Tidak') Aktif FROM barang b JOIN kategori_barang k USING(id_kategori) JOIN v_stok_barang s USING(id_barang) WHERE k.nama_kategori LIKE ? ORDER BY 1", a);
    }
    public DefaultTableModel laporanSewa(Object... a) throws Exception {
        return db.query("SELECT p.no_transaksi Nomor,c.nama_pelanggan Pelanggan,p.tgl_sewa Sewa,p.tgl_kembali_rencana Rencana,k.tgl_kembali_aktual Aktual,(SELECT GROUP_CONCAT(CONCAT(x.nama_barang,' x',d.jumlah) SEPARATOR ', ') FROM detail_penyewaan d JOIN barang x USING(id_barang) WHERE d.id_penyewaan=p.id_penyewaan) Barang,p.status Status,k.kondisi_kembali Kondisi FROM penyewaan p JOIN pelanggan c USING(id_pelanggan) LEFT JOIN pengembalian k USING(id_penyewaan) WHERE p.tgl_sewa BETWEEN ? AND ? ORDER BY p.tgl_sewa", a);
    }
    public DefaultTableModel laporanPendapatan(Object... a) throws Exception {
        return db.query("SELECT DATE_FORMAT(p.tgl_sewa,'%Y-%m') Bulan,COUNT(*) Transaksi,SUM(t.total) `Nilai sewa`,SUM(COALESCE(r.denda,0)) Denda,SUM(COALESCE(k.biaya_kerusakan,0)) Kerusakan,SUM(t.total+COALESCE(r.total_tambahan,0)) Total FROM penyewaan p JOIN v_total_penyewaan t USING(id_penyewaan) LEFT JOIN pengembalian k USING(id_penyewaan) LEFT JOIN v_pengembalian_total r USING(id_penyewaan) WHERE p.status IN('berjalan','selesai') AND p.tgl_sewa BETWEEN ? AND ? GROUP BY Bulan ORDER BY Bulan", a);
    }
    public DefaultTableModel katalog(Object... a) throws Exception {
        return db.query("SELECT b.id_barang,b.nama_barang,b.tarif_per_hari,b.kondisi,s.tersedia,b.foto FROM barang b JOIN v_stok_barang s USING(id_barang) WHERE b.aktif=1", a);
    }
    public DefaultTableModel riwayat(Object... a) throws Exception {
        return db.query("SELECT p.no_transaksi Kode,GROUP_CONCAT(CONCAT(b.nama_barang,' x',d.jumlah) SEPARATOR ', ') Peralatan,p.tgl_sewa Mulai,p.tgl_kembali_rencana Kembali,t.total Total,CASE p.status WHEN 'diajukan' THEN 'Menunggu Konfirmasi' WHEN 'berjalan' THEN 'Disetujui' WHEN 'batal' THEN 'Ditolak' ELSE 'Selesai' END Status,CONCAT_WS(' - ',p.alasan_penolakan,NULLIF(p.catatan_admin,'')) Alasan,COALESCE((SELECT status_bayar FROM pembayaran y WHERE y.id_penyewaan=p.id_penyewaan),'Belum bayar') Bayar FROM penyewaan p JOIN detail_penyewaan d USING(id_penyewaan) JOIN barang b USING(id_barang) JOIN v_total_penyewaan t USING(id_penyewaan) WHERE p.id_pelanggan=? GROUP BY p.id_penyewaan,t.total ORDER BY p.id_penyewaan DESC", a);
    }
    public DefaultTableModel cariPengguna(Object... a) throws Exception {
        return db.query("SELECT id_pengguna ID,nama_lengkap Nama,username Username,IF(aktif,'Ya','Tidak') Aktif FROM pengguna WHERE nama_lengkap LIKE ? OR username LIKE ?", a);
    }
    public DefaultTableModel pilihanPelanggan(Object... a) throws Exception {
        return db.query("SELECT id_pelanggan,CONCAT(nama_pelanggan,' - ',no_telp) FROM pelanggan ORDER BY nama_pelanggan", a);
    }
    public DefaultTableModel stokTersedia(Object... a) throws Exception {
        return db.query("SELECT b.id_barang,b.nama_barang,b.tarif_per_hari,s.tersedia,0 FROM barang b JOIN v_stok_barang s USING(id_barang) WHERE s.tersedia>0", a);
    }
    /** nama tabel dan kolom berasal dari kode program. */
    public DefaultTableModel cariData(String nama, String kolomId, String[] kolom, String q) throws Exception {
        String gabung = String.join(",", kolom);
        return db.query("SELECT " + kolomId + " ID," + gabung + " FROM " + nama + " WHERE CONCAT_WS(' '," + gabung + ") LIKE ?", q);
    }
}
