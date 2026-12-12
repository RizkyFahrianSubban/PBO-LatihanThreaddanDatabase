-- Database untuk Aplikasi Inventori Toko Kelontong
CREATE DATABASE IF NOT EXISTS toko_db;
USE toko_db;

DROP TABLE IF EXISTS log_stok;
DROP TABLE IF EXISTS barang;

CREATE TABLE barang (
    id    INT AUTO_INCREMENT PRIMARY KEY,
    kode  VARCHAR(20)  NOT NULL UNIQUE,
    nama  VARCHAR(100) NOT NULL,
    harga INT          NOT NULL,
    stok  INT          NOT NULL DEFAULT 0
);

CREATE TABLE log_stok (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    id_barang  INT NOT NULL,
    keterangan VARCHAR(150),
    waktu      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_barang) REFERENCES barang(id)
);

INSERT INTO barang (kode, nama, harga, stok) VALUES
('BRG-001', 'Beras 5 Kg',        65000, 20),
('BRG-002', 'Minyak Goreng 1 L', 18000, 4),
('BRG-003', 'Gula Pasir 1 Kg',   16000, 12),
('BRG-004', 'Telur Ayam 1 Kg',   30000, 3),
('BRG-005', 'Mie Instan',         3500, 50);

INSERT INTO log_stok (id_barang, keterangan)
SELECT id, CONCAT('Data awal, stok ', stok) FROM barang;
