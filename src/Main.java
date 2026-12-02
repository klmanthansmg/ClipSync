import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * ClipSync – A Modern Java-Based Network Clipboard Sharing Application
 * Using TCP Socket Programming.
 *
 * Entry point. Sets up the look-and-feel and opens the main window
 * on the Swing Event Dispatch Thread.
 */
public class Main {

    public static void main(String[] args) {
        // Smoother text on Linux
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        SwingUtilities.invokeLater(() -> {
            installLookAndFeel();
            new MainFrame().setVisible(true);
        });
    }

    /**
     * Uses FlatLaf (modern dark look) when flatlaf.jar is on the classpath.
     * If it is missing, ClipSync still runs with the built-in look-and-feel,
     * because every important component is painted by ClipSync itself.
     */
    static void installLookAndFeel() {
        try {
            Class<?> flatDark = Class.forName("com.formdev.flatlaf.FlatDarkLaf");
            flatDark.getMethod("setup").invoke(null);
            System.out.println("ClipSync: using FlatLaf look-and-feel");
        } catch (Exception notAvailable) {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
                // keep the default
            }
            System.out.println("ClipSync: FlatLaf not found, using built-in look-and-feel");
        }
        Theme.installDefaults();
    }
}
