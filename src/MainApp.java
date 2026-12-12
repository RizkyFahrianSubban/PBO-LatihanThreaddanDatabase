import gui.InventoriFrame;

import javax.swing.SwingUtilities;

public class MainApp {
    public static void main(String[] args) {
        // GUI Swing harus dibuat di Event Dispatch Thread (EDT)
        SwingUtilities.invokeLater(() -> {
            InventoriFrame frame = new InventoriFrame();
            frame.setVisible(true);
            frame.mulai();
        });
    }
}
