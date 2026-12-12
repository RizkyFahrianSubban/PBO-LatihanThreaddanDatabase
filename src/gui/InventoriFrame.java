package gui;

import dao.BarangDAO;
import model.Barang;
import worker.StokMonitorWorker;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class InventoriFrame extends JFrame {

    private static final int BATAS_STOK = 5;

    // Objek DAO dan thread pool
    private final BarangDAO dao = new BarangDAO();
    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor();
    private final ScheduledExecutorService monitorExecutor = Executors.newSingleThreadScheduledExecutor();

    // Komponen GUI
    private DefaultTableModel model;
    private JTable tabel;
    private JTextField txtKode, txtNama, txtHarga, txtStok;
    private JButton btnTambah, btnUbah, btnHapus, btnRefresh;
    private JLabel lblStatus, lblMonitor;

    // id barang yang sedang dipilih di tabel (0 = tidak ada)
    private int idTerpilih = 0;

    // Interface kecil agar satu aksi database bisa dikirim ke method jalankanDB()
    private interface AksiDB {
        void jalankan() throws SQLException;
    }

    public InventoriFrame() {
        super("Aplikasi Inventori Toko");
        setSize(820, 440);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // ===== NORTH : judul + monitor stok =====
        JPanel panelAtas = new JPanel(new BorderLayout());
        panelAtas.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        JLabel lblJudul = new JLabel("INVENTORI TOKO KELONTONG", SwingConstants.CENTER);
        lblJudul.setFont(new Font("Arial", Font.BOLD, 18));
        lblMonitor = new JLabel("Monitor stok: memeriksa...", SwingConstants.CENTER);
        panelAtas.add(lblJudul, BorderLayout.NORTH);
        panelAtas.add(lblMonitor, BorderLayout.SOUTH);

        // ===== CENTER : tabel =====
        model = new DefaultTableModel(new String[]{"ID", "Kode", "Nama", "Harga", "Stok"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tabel = new JTable(model);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariTabel();
            }
        });

        // ===== EAST : form isian =====
        txtKode = new JTextField(10);
        txtNama = new JTextField(10);
        txtHarga = new JTextField(10);
        txtStok = new JTextField(10);

        JPanel panelForm = new JPanel(new GridLayout(4, 2, 5, 5));
        panelForm.add(new JLabel("Kode"));
        panelForm.add(txtKode);
        panelForm.add(new JLabel("Nama"));
        panelForm.add(txtNama);
        panelForm.add(new JLabel("Harga"));
        panelForm.add(txtHarga);
        panelForm.add(new JLabel("Stok"));
        panelForm.add(txtStok);

        JPanel panelKanan = new JPanel(new BorderLayout());
        panelKanan.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 10));
        panelKanan.add(panelForm, BorderLayout.NORTH);

        // ===== SOUTH : tombol + status =====
        btnTambah = new JButton("Tambah");
        btnUbah = new JButton("Ubah");
        btnHapus = new JButton("Hapus");
        btnRefresh = new JButton("Refresh");

        JPanel panelTombol = new JPanel(new FlowLayout());
        panelTombol.add(btnTambah);
        panelTombol.add(btnUbah);
        panelTombol.add(btnHapus);
        panelTombol.add(btnRefresh);

        lblStatus = new JLabel("Siap.");
        lblStatus.setBorder(BorderFactory.createEmptyBorder(0, 10, 5, 10));

        JPanel panelBawah = new JPanel(new BorderLayout());
        panelBawah.add(panelTombol, BorderLayout.CENTER);
        panelBawah.add(lblStatus, BorderLayout.SOUTH);

        add(panelAtas, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);
        add(panelKanan, BorderLayout.EAST);
        add(panelBawah, BorderLayout.SOUTH);

        // ===== Event tombol =====
        btnTambah.addActionListener(e -> tambah());
        btnUbah.addActionListener(e -> ubah());
        btnHapus.addActionListener(e -> hapus());
        btnRefresh.addActionListener(e -> jalankanDB("Memuat data...", "Data dimuat.", null));

        // ===== Hentikan thread saat jendela ditutup =====
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                monitorExecutor.shutdownNow();
                dbExecutor.shutdownNow();
            }
        });
    }

    // Dipanggil setelah jendela tampil: muat data + jalankan monitor
    public void mulai() {
        jalankanDB("Memuat data...", "Siap.", null);
        monitorExecutor.scheduleAtFixedRate(
                new StokMonitorWorker(lblMonitor, BATAS_STOK), 0, 5, TimeUnit.SECONDS);
    }

    // =====================================================
    //  POLA UTAMA:
    //  klik > disable tombol > label "Menyimpan..." >
    //  DB di thread > invokeLater > update GUI
    // =====================================================
    private void jalankanDB(String pesanProses, String pesanSukses, AksiDB aksi) {
        // 1. Masih di EDT: nonaktifkan tombol & tampilkan label proses
        setSibuk(true, pesanProses);

        // 2. Pindah ke background thread untuk akses database
        dbExecutor.submit(() -> {
            try {
                Thread.sleep(700); // simulasi proses lama agar label proses terlihat

                if (aksi != null) {
                    aksi.jalankan();
                }
                List<Barang> data = dao.getAll();

                // 3. Kembali ke EDT untuk mengubah GUI
                SwingUtilities.invokeLater(() -> {
                    isiTabel(data);
                    bersihkanForm();
                    setSibuk(false, pesanSukses);
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() -> {
                    setSibuk(false, "Gagal.");
                    JOptionPane.showMessageDialog(this,
                            "Error database:\n" + ex.getMessage(),
                            "Kesalahan", JOptionPane.ERROR_MESSAGE);
                });
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt(); // aplikasi sedang ditutup
            }
        });
    }

    // ---------- Aksi tombol ----------
    private void tambah() {
        Barang b = bacaForm();
        if (b == null) {
            return;
        }
        jalankanDB("Menyimpan...", "Data berhasil ditambahkan.", () -> dao.insert(b));
    }

    private void ubah() {
        if (idTerpilih == 0) {
            JOptionPane.showMessageDialog(this, "Pilih data di tabel terlebih dahulu.");
            return;
        }
        Barang b = bacaForm();
        if (b == null) {
            return;
        }
        b.setId(idTerpilih);
        jalankanDB("Menyimpan perubahan...", "Data berhasil diubah.", () -> dao.update(b));
    }

    private void hapus() {
        if (idTerpilih == 0) {
            JOptionPane.showMessageDialog(this, "Pilih data di tabel terlebih dahulu.");
            return;
        }
        int pilihan = JOptionPane.showConfirmDialog(this,
                "Yakin ingin menghapus data ini?", "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (pilihan != JOptionPane.YES_OPTION) {
            return;
        }
        final int id = idTerpilih;
        jalankanDB("Menghapus...", "Data berhasil dihapus.", () -> dao.delete(id));
    }

    // ---------- Method bantu GUI ----------
    private void setSibuk(boolean sibuk, String pesan) {
        btnTambah.setEnabled(!sibuk);
        btnUbah.setEnabled(!sibuk);
        btnHapus.setEnabled(!sibuk);
        btnRefresh.setEnabled(!sibuk);
        lblStatus.setText(pesan);
    }

    private Barang bacaForm() {
        String kode = txtKode.getText().trim();
        String nama = txtNama.getText().trim();

        if (kode.isEmpty() || nama.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Kode dan nama wajib diisi.");
            return null;
        }
        try {
            int harga = Integer.parseInt(txtHarga.getText().trim());
            int stok = Integer.parseInt(txtStok.getText().trim());
            if (harga < 0 || stok < 0) {
                JOptionPane.showMessageDialog(this, "Harga dan stok tidak boleh negatif.");
                return null;
            }
            return new Barang(0, kode, nama, harga, stok);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Harga dan stok harus berupa angka.");
            return null;
        }
    }

    private void isiTabel(List<Barang> data) {
        model.setRowCount(0);
        for (Barang b : data) {
            model.addRow(new Object[]{b.getId(), b.getKode(), b.getNama(), b.getHarga(), b.getStok()});
        }
    }

    private void isiFormDariTabel() {
        int baris = tabel.getSelectedRow();
        if (baris < 0) {
            idTerpilih = 0;
            return;
        }
        idTerpilih = (Integer) model.getValueAt(baris, 0);
        txtKode.setText(String.valueOf(model.getValueAt(baris, 1)));
        txtNama.setText(String.valueOf(model.getValueAt(baris, 2)));
        txtHarga.setText(String.valueOf(model.getValueAt(baris, 3)));
        txtStok.setText(String.valueOf(model.getValueAt(baris, 4)));
    }

    private void bersihkanForm() {
        txtKode.setText("");
        txtNama.setText("");
        txtHarga.setText("");
        txtStok.setText("");
        idTerpilih = 0;
        tabel.clearSelection();
    }
}
