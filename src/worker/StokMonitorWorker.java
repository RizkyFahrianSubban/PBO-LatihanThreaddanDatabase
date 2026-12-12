package worker;

import dao.BarangDAO;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.sql.SQLException;

// Tugas background: memeriksa jumlah barang yang stoknya menipis.
// Dijalankan berulang oleh ScheduledExecutorService (tiap 5 detik).
public class StokMonitorWorker implements Runnable {

    private final JLabel label;
    private final int batas;
    private final BarangDAO dao = new BarangDAO();

    public StokMonitorWorker(JLabel label, int batas) {
        this.label = label;
        this.batas = batas;
    }

    @Override
    public void run() {
        // Dijalankan di BACKGROUND THREAD (bukan EDT)
        try {
            int jumlah = dao.hitungStokMenipis(batas);

            // Perubahan GUI harus kembali ke EDT
            SwingUtilities.invokeLater(() -> {
                if (jumlah > 0) {
                    label.setText("PERINGATAN: " + jumlah + " barang stoknya menipis (<= " + batas + ")");
                    label.setForeground(Color.RED);
                } else {
                    label.setText("Semua stok barang aman");
                    label.setForeground(new Color(46, 125, 50));
                }
            });
        } catch (SQLException e) {
            SwingUtilities.invokeLater(() -> {
                label.setText("Monitor stok: gagal terhubung ke database");
                label.setForeground(Color.GRAY);
            });
        }
    }
}
