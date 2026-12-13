package com.camprent.controller;
import com.camprent.dao.*;
import java.time.LocalDate;
import java.util.*;
import javax.swing.table.DefaultTableModel;

public class AkunController {
    private final CampDao dao = new CampDao();
    private final QueryDao query = new QueryDao();
    public DefaultTableModel cariPengguna(Object... a) throws Exception { return query.cariPengguna(a); }
    public Integer login(String user, String pass) throws Exception { return dao.login(user, pass); }
    public void daftar(String nama, String hp, String email, String alamat, String pass) throws Exception { dao.daftar(nama, hp, email, alamat, pass); }
    public Integer loginPelanggan(String email, String pass) throws Exception { return dao.loginPelanggan(email, pass); }
    public void simpanPengguna(Integer id, String nama, String user, String pass, boolean aktif) throws Exception { dao.simpanPengguna(id, nama, user, pass, aktif); }
}
