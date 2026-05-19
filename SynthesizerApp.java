import javax.swing.*;


public class SynthesizerApp {

    public static void main(String[] args) {
        // Use the system Look-and-Feel as a base, then our dark theme paints over it.
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Falls back to Metal L&F
        }

        // All Swing construction must happen on the EDT.
        SwingUtilities.invokeLater(() -> {
            SynthController controller = new SynthController();
            MainFrame frame = new MainFrame(controller);
            frame.setVisible(true);
        });
    }
}
