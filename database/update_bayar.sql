USE db_camprent;
CREATE TABLE pembayaran(
  id_pembayaran INT AUTO_INCREMENT PRIMARY KEY,
  id_penyewaan INT NOT NULL UNIQUE,
  metode VARCHAR(20) NOT NULL,
  jumlah DECIMAL(14,2) NOT NULL,
  status_bayar ENUM('Menunggu Verifikasi','Lunas','Ditolak') NOT NULL,
  id_pengguna INT NULL,
  tgl_bayar DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY(id_penyewaan) REFERENCES penyewaan(id_penyewaan),
  FOREIGN KEY(id_pengguna) REFERENCES pengguna(id_pengguna)
)ENGINE=InnoDB;
