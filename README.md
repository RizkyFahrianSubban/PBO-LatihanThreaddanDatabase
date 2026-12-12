# Aplikasi Inventori Toko Kelontong (Java Swing + Thread + MySQL)

Aplikasi desktop sederhana untuk mengelola stok barang toko. Proyek ini dibuat untuk latihan materi **Thread** dan **Database** pada mata kuliah Pemrograman Berorientasi Objek.

## Identitas Pembuat

| Keterangan  | Detail                               |
| ----------- | ------------------------------------ |
| Nama        | Rizky Fahrian Subban                      |
| NIM         | F1D02510090                     |
| Kelas       | INFORMATIKA B                    |
| Mata Kuliah | Pemrograman Berorientasi Objek (PBO) |

## Fitur

- **CRUD barang**: tambah, lihat, ubah, dan hapus data barang (kode, nama, harga, stok).
- **Riwayat stok**: setiap tambah, ubah, dan hapus dicatat di tabel `log_stok` dalam satu *transaction*.
- **Monitor stok otomatis**: thread latar belakang memeriksa setiap 5 detik berapa barang yang stoknya `<= 5`, lalu menampilkan peringatan berwarna di bagian atas jendela.
- **GUI tidak freeze**: semua akses database berjalan di background thread.

## Konsep yang Diterapkan

| Ketentuan tugas | Implementasi | File |
|---|---|---|
| Driver MySQL Connector/J | JAR ditaruh di `lib/` dan didaftarkan lewat *Referenced Libraries* | `lib/`, `.vscode/settings.json` |
| DAO: connection | `DriverManager.getConnection(...)` | `dao/DBUtil.java` |
| DAO: PreparedStatement & ResultSet | Semua query memakai `?` sebagai parameter dan hasil dibaca dengan `ResultSet` | `dao/BarangDAO.java` |
| DAO: transaction | `setAutoCommit(false)`, `commit()`, dan `rollback()` pada `insert`, `update`, `delete` | `dao/BarangDAO.java` |
| Pola DB di thread, lalu `invokeLater`, lalu GUI | `dbExecutor.submit(...)` lalu `SwingUtilities.invokeLater(...)` | `gui/InventoriFrame.java` (`jalankanDB`) |
| Klik, tombol nonaktif, label "Menyimpan..." | Method `setSibuk(true, "Menyimpan...")` | `gui/InventoriFrame.java` |
| Thread berulang | `ScheduledExecutorService` + `Runnable` | `worker/StokMonitorWorker.java` |
| Penanganan `InterruptedException` | `Thread.currentThread().interrupt()` dan `shutdownNow()` saat jendela ditutup | `gui/InventoriFrame.java` |

### Alur Pola Thread

```
Klik tombol (EDT)
   -> tombol dinonaktifkan + label "Menyimpan..."   (EDT)
   -> dbExecutor.submit(...) : query / transaction  (BACKGROUND THREAD)
   -> SwingUtilities.invokeLater(...)               (kembali ke EDT)
   -> tabel diperbarui + tombol aktif lagi + label "Data berhasil ..."
```

## Struktur Proyek

```
InventoriToko/
├── .vscode/settings.json        # konfigurasi referenced libraries
├── docs/                        # tangkapan layar aplikasi
├── lib/                         # taruh mysql-connector-j-x.x.x.jar di sini
├── src/
│   ├── model/Barang.java        # POJO
│   ├── dao/DBUtil.java          # koneksi JDBC
│   ├── dao/BarangDAO.java       # CRUD + transaction
│   ├── worker/StokMonitorWorker.java  # thread monitor stok
│   ├── gui/InventoriFrame.java  # tampilan Swing
│   └── MainApp.java             # titik awal program
├── database_inventori.sql       # skema + data contoh
└── README.md
```

## Skema Database

Database: `toko_db`

**barang**: `id` (PK, auto increment), `kode` (unik), `nama`, `harga`, `stok`

**log_stok**: `id` (PK, auto increment), `id_barang` (FK ke `barang.id`), `keterangan`, `waktu`

## Cara Menjalankan

### 1. Prasyarat
- JDK 11 atau lebih baru
- MySQL Server (XAMPP, Laragon, atau MySQL standalone)
- MySQL Connector/J (unduh dari https://dev.mysql.com/downloads/connector/j/ dengan pilihan *Platform Independent*, lalu ambil file `.jar`-nya)

### 2. Siapkan database
Import `database_inventori.sql` lewat phpMyAdmin (tab Import) atau terminal:

```
mysql -u root -p < database_inventori.sql
```

Jika user atau password MySQL Anda berbeda, ubah di `src/dao/DBUtil.java`.

### 3. Pasang driver
1. Salin `mysql-connector-j-x.x.x.jar` ke folder `lib/`.
2. Di VS Code, buka panel **JAVA PROJECTS**, lalu **Referenced Libraries**, klik tanda **+**, dan pilih file JAR tersebut.

### 4. Jalankan
Buka `src/MainApp.java` di VS Code lalu klik **Run**. Atau lewat terminal (Windows):

```
javac -d bin -cp "lib/*" src/MainApp.java src/model/*.java src/dao/*.java src/worker/*.java src/gui/*.java
java -cp "bin;lib/*" MainApp
```

Untuk Linux/macOS, ganti `;` dengan `:` pada perintah `java`.

## Tangkapan Layar

Simpan gambar di folder `docs/`, lalu ubah nama file di bawah sesuai gambar Anda.

| Tampilan awal | Saat menyimpan (tombol nonaktif) |
|---|---|
| ![Tampilan awal](docs/01-tampilan-awal.png) | ![Menyimpan](docs/02-menyimpan.png) |

| Peringatan stok menipis | Pesan error / rollback |
|---|---|
| ![Monitor stok](docs/03-monitor-stok.png) | ![Error](docs/04-error.png) |

## Catatan

- `Thread.sleep(700)` di method `jalankanDB` sengaja ditambahkan agar label "Menyimpan..." terlihat saat demo. Cukup hapus baris ini jika tidak diperlukan.
