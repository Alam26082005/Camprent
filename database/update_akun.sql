USE db_camprent;
ALTER TABLE pelanggan ADD email VARCHAR(100) NULL UNIQUE, ADD password_hash VARCHAR(100) NULL;
ALTER TABLE penyewaan ADD alasan_penolakan VARCHAR(255) NULL, ADD catatan_admin TEXT NULL;
