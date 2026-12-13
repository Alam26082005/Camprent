package com.camprent.controller;
import com.camprent.dao.*;
import java.time.LocalDate;
import java.util.*;
import javax.swing.table.DefaultTableModel;

public class BarangController {
    private final CampDao dao = new CampDao();
    private final QueryDao query = new QueryDao();
    public DefaultTableModel cariBarang(Object... a) throws Exception { return query.cariBarang(a); }
    public DefaultTableModel daftarKategori(Object... a) throws Exception { return query.daftarKategori(a); }
    public DefaultTableModel cariData(String n, String id, String[] k, String q) throws Exception { return query.cariData(n, id, k, q); }
    public void simpanBarang(Integer id, String kode, String nama, int kategori, int jumlah, java.math.BigDecimal tarif, String kondisi, boolean aktif) throws Exception { dao.simpanBarang(id, kode, nama, kategori, jumlah, tarif, kondisi, aktif); }
    public void hapusBarang(int id) throws Exception { dao.hapusBarang(id); }
    public void simpanData(String tabel, String kolomId, String[] kolom, Integer id, String[] nilai) throws Exception { dao.simpanData(tabel, kolomId, kolom, id, nilai); }
    public void hapusData(String tabel, String kolomId, int id) throws Exception { dao.hapusData(tabel, kolomId, id); }
    public void simpanFoto(int id, java.io.File asal) throws Exception { dao.simpanFoto(id, asal); }
}
