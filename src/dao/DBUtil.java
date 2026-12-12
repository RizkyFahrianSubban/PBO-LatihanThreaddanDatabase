package dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// Class untuk membuat koneksi ke database MySQL
public class DBUtil {
    private static final String URL = "jdbc:mysql://localhost:3306/toko_db";
    private static final String USER = "root";
    private static final String PASSWORD = ""; // sesuaikan dengan MySQL Anda

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
