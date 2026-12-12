package dao;

import model.Barang;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

// DAO = Data Access Object
// Semua perintah SQL untuk tabel barang ada di class ini.
public class BarangDAO {

    // ---------- READ ----------
    public List<Barang> getAll() throws SQLException {
        List<Barang> daftar = new ArrayList<>();
        String sql = "SELECT id, kode, nama, harga, stok FROM barang ORDER BY id";

        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                daftar.add(new Barang(
                        rs.getInt("id"),
                        rs.getString("kode"),
                        rs.getString("nama"),
                        rs.getInt("harga"),
                        rs.getInt("stok")));
            }
        }
        return daftar;
    }

    // ---------- CREATE (transaction: barang + log) ----------
    public void insert(Barang b) throws SQLException {
        Connection con = null;
        try {
            con = DBUtil.getConnection();
            con.setAutoCommit(false); // mulai transaction

            int idBaru = 0;
            String sql = "INSERT INTO barang (kode, nama, harga, stok) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, b.getKode());
                ps.setString(2, b.getNama());
                ps.setInt(3, b.getHarga());
                ps.setInt(4, b.getStok());
                ps.executeUpdate();

                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        idBaru = rs.getInt(1);
                    }
                }
            }

            tambahLog(con, idBaru, "Barang baru ditambahkan, stok awal " + b.getStok());

            con.commit(); // semua berhasil -> simpan permanen
        } catch (SQLException e) {
            rollback(con); // ada yang gagal -> batalkan semua
            throw e;
        } finally {
            tutup(con);
        }
    }

    // ---------- UPDATE (transaction: barang + log) ----------
    public void update(Barang b) throws SQLException {
        Connection con = null;
        try {
            con = DBUtil.getConnection();
            con.setAutoCommit(false);

            // 1. ambil stok lama
            int stokLama = 0;
            String sqlCek = "SELECT stok FROM barang WHERE id = ?";
            try (PreparedStatement ps = con.prepareStatement(sqlCek)) {
                ps.setInt(1, b.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        stokLama = rs.getInt("stok");
                    } else {
                        throw new SQLException("Data barang tidak ditemukan");
                    }
                }
            }

            // 2. ubah data barang
            String sqlUpdate = "UPDATE barang SET kode = ?, nama = ?, harga = ?, stok = ? WHERE id = ?";
            try (PreparedStatement ps = con.prepareStatement(sqlUpdate)) {
                ps.setString(1, b.getKode());
                ps.setString(2, b.getNama());
                ps.setInt(3, b.getHarga());
                ps.setInt(4, b.getStok());
                ps.setInt(5, b.getId());
                ps.executeUpdate();
            }

            // 3. catat perubahan stok ke log
            tambahLog(con, b.getId(),
                    "Data diubah, stok dari " + stokLama + " menjadi " + b.getStok());

            con.commit();
        } catch (SQLException e) {
            rollback(con);
            throw e;
        } finally {
            tutup(con);
        }
    }

    // ---------- DELETE (transaction: log dulu, baru barang) ----------
    public void delete(int id) throws SQLException {
        Connection con = null;
        try {
            con = DBUtil.getConnection();
            con.setAutoCommit(false);

            try (PreparedStatement ps = con.prepareStatement("DELETE FROM log_stok WHERE id_barang = ?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = con.prepareStatement("DELETE FROM barang WHERE id = ?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }

            con.commit();
        } catch (SQLException e) {
            rollback(con);
            throw e;
        } finally {
            tutup(con);
        }
    }

    // ---------- Untuk monitor stok ----------
    public int hitungStokMenipis(int batas) throws SQLException {
        String sql = "SELECT COUNT(*) FROM barang WHERE stok <= ?";
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, batas);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    // ---------- Method bantu ----------
    private void tambahLog(Connection con, int idBarang, String keterangan) throws SQLException {
        String sql = "INSERT INTO log_stok (id_barang, keterangan) VALUES (?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idBarang);
            ps.setString(2, keterangan);
            ps.executeUpdate();
        }
    }

    private void rollback(Connection con) {
        if (con != null) {
            try {
                con.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        }
    }

    private void tutup(Connection con) {
        if (con != null) {
            try {
                con.setAutoCommit(true);
                con.close();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        }
    }
}
