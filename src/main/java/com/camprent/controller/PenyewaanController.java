package com.camprent.controller;
import com.camprent.dao.*;
import java.time.LocalDate;
import java.util.*;
import javax.swing.table.DefaultTableModel;

public class PenyewaanController {
    private final CampDao dao = new CampDao();
    private final QueryDao query = new QueryDao();
    public DefaultTableModel daftarPenyewaan(Object... a) throws Exception { return query.daftarPenyewaan(a); }
    public DefaultTableModel itemSewa(Object... a) throws Exception { return query.itemSewa(a); }
    public DefaultTableModel ringkasan(Object... a) throws Exception { return query.ringkasan(a); }
    public DefaultTableModel grafikBulanan(Object... a) throws Exception { return query.grafikBulanan(a); }
    public DefaultTableModel laporanStok(Object... a) throws Exception { return query.laporanStok(a); }
    public DefaultTableModel laporanSewa(Object... a) throws Exception { return query.laporanSewa(a); }
    public DefaultTableModel laporanPendapatan(Object... a) throws Exception { return query.laporanPendapatan(a); }
    public DefaultTableModel katalog(Object... a) throws Exception { return query.katalog(a); }
    public DefaultTableModel riwayat(Object... a) throws Exception { return query.riwayat(a); }
    public DefaultTableModel pilihanPelanggan(Object... a) throws Exception { return query.pilihanPelanggan(a); }
    public DefaultTableModel stokTersedia(Object... a) throws Exception { return query.stokTersedia(a); }
    public void ajukan(int pel, LocalDate sewa, LocalDate kembali, String catatan, Map<Integer, Integer> item) throws Exception { dao.ajukan(pel, sewa, kembali, catatan, item); }
    public void putuskan(int id, int admin, boolean setuju, String jaminan) throws Exception { dao.putuskan(id, admin, setuju, jaminan); }
    public void kembalikan(int id, int admin, LocalDate tgl, String kondisi, double denda, double rusak, Map<Integer, Integer> hilang) throws Exception { dao.kembalikan(id, admin, tgl, kondisi, denda, rusak, hilang); }
    public String transaksi(int pelanggan, int admin, LocalDate sewa, LocalDate kembali, String metode, String jaminan, String catatan, Map<Integer, Integer> item) throws Exception { return dao.transaksi(pelanggan, admin, sewa, kembali, metode, jaminan, catatan, item); }
    public void tolak(int id, int admin, String alasan, String catatan) throws Exception { dao.tolak(id, admin, alasan, catatan); }
    public void bayar(String nomor, int pelanggan, String metode) throws Exception { dao.bayar(nomor, pelanggan, metode); }
    public void verifikasi(int id, int admin, boolean sah) throws Exception { dao.verifikasi(id, admin, sah); }
    public void bayarTunai(int id, int admin) throws Exception { dao.bayarTunai(id, admin); }
}
