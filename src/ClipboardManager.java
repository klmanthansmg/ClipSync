import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;

/**
 * Reads and writes plain text on the operating system clipboard
 * using the Java AWT Clipboard API.
 *
 * ClipSync never changes the clipboard by itself: writeText() is only called
 * when the user clicks a "Copy" button.
 */
public final class ClipboardManager {

    private static final int ATTEMPTS = 3;

    private ClipboardManager() { }

    private static Clipboard systemClipboard() {
        return Toolkit.getDefaultToolkit().getSystemClipboard();
    }

    /**
     * @return the text currently on the clipboard, or null if the clipboard
     *         holds something else (an image, files) or is empty.
     */
    public static String readText() throws IOException {
        for (int attempt = 1; ; attempt++) {
            try {
                Clipboard clipboard = systemClipboard();
                if (!clipboard.isDataFlavorAvailable(DataFlavor.stringFlavor)) {
                    return null;
                }
                return (String) clipboard.getData(DataFlavor.stringFlavor);
            } catch (IllegalStateException e) {
                // Another program is using the clipboard right now. Try again shortly.
                if (attempt >= ATTEMPTS) {
                    throw new IOException("The clipboard is busy. Please try again.");
                }
                pause();
            } catch (UnsupportedFlavorException e) {
                return null;
            }
        }
    }

    /** Puts text on the clipboard so the user can paste it anywhere (Ctrl+V). */
    public static void writeText(String text) throws IOException {
        StringSelection selection = new StringSelection(text);
        for (int attempt = 1; ; attempt++) {
            try {
                systemClipboard().setContents(selection, selection);
                return;
            } catch (IllegalStateException e) {
                if (attempt >= ATTEMPTS) {
                    throw new IOException("The clipboard is busy. Please try again.");
                }
                pause();
            }
        }
    }

    private static void pause() {
        try {
            Thread.sleep(80);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
