import javax.swing.*;

/** Program entry point: opens the login / sign-up window. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
            UIManager.put("OptionPane.messageFont", Theme.font(java.awt.Font.PLAIN, 14));
            UIManager.put("OptionPane.buttonFont", Theme.font(java.awt.Font.PLAIN, 13));
            new AuthFrame().setVisible(true);
        });
    }
}
