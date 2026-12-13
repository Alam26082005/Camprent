# CAMPrent (versi inti)
Butuh JDK 17+, Maven, MySQL 8 / MariaDB 10.x.
1. Impor `database/db_camprent.sql` (phpMyAdmin atau Workbench).
2. Sesuaikan `config/database.properties`.
3. Buka folder ini di VS Code, lalu di terminal: `mvn compile exec:java`
4. Login awal: admin / admin123 (dibuat otomatis saat login pertama).

JAR: `mvn package` hanya menghasilkan JAR tanpa dependency; untuk JAR mandiri tambahkan maven-shade-plugin.

Sudah ada: login BCrypt, mode pelanggan (katalog, stok, pengajuan), persetujuan/pembatalan, monitoring + indikator terlambat, pengembalian + denda.
Belum ada: CRUD data master, transaksi oleh admin, dashboard, grafik, laporan PDF, filter/pencarian, foto barang.
