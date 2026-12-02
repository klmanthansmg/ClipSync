import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JFrame;

/**
 * Shared objects that every screen needs: the network, the activity history,
 * the latest received text, navigation and toast notifications.
 * Passing one AppContext around avoids repeating the same code in every panel.
 */
public class AppContext {

    // Page ids used by the sidebar and the CardLayout
    public static final String DASHBOARD = "dashboard";
    public static final String SEND = "send";
    public static final String RECEIVE = "receive";
    public static final String CONNECTION = "connection";
    public static final String ACTIVITY = "activity";

    private final JFrame frame;
    private final NetworkManager network;
    private final ActivityManager activity;
    private Consumer<String> navigator = page -> { };

    // Latest received text (memory only)
    private String latestText;
    private String latestSender;
    private LocalDateTime latestTime;
    private final List<Runnable> receivedListeners = new ArrayList<>();

    public AppContext(JFrame frame, NetworkManager network, ActivityManager activity) {
        this.frame = frame;
        this.network = network;
        this.activity = activity;
    }

    public JFrame getFrame() {
        return frame;
    }

    public NetworkManager getNetwork() {
        return network;
    }

    public ActivityManager getActivity() {
        return activity;
    }

    // ---------------------------------------------------------------- navigation

    public void setNavigator(Consumer<String> navigator) {
        this.navigator = navigator;
    }

    public void navigate(String page) {
        navigator.accept(page);
    }

    // ---------------------------------------------------------------- toasts

    public void toast(Toast.Type type, String title, String message) {
        Toast.show(frame, type, title, message);
    }

    public void toast(Toast.Type type, String title, String message, Runnable onClick) {
        Toast.show(frame, type, title, message, onClick);
    }

    // ---------------------------------------------------------------- sending

    /**
     * Checks the text and sends it. Used by both the Send page and the
     * Dashboard's quick-send button, so the logic exists only once.
     */
    public void sendText(String text, ModernButton button) {
        if (text == null || text.trim().isEmpty()) {
            toast(Toast.Type.WARNING, "Nothing to send", "Type some text or read your clipboard first.");
            return;
        }
        if (network.getState() != NetworkManager.ConnectionState.CONNECTED) {
            toast(Toast.Type.WARNING, "Not connected",
                    "Connect to another computer before sending. Click here to open Connection.",
                    () -> navigate(CONNECTION));
            return;
        }
        if (Protocol.utf8Length(text) > Protocol.MAX_MESSAGE_BYTES) {
            toast(Toast.Type.ERROR, "Text is too large", "ClipSync can send up to 5 MB of text at a time.");
            return;
        }
        final String peer = network.getPeerLabel();
        if (button != null) {
            button.setLoading(true, "Sending…");
        }
        network.sendText(text, (success, error) -> {
            if (button != null) {
                button.setLoading(false, null);
            }
            activity.logSent(text, peer, success);
            if (success) {
                toast(Toast.Type.SUCCESS, "Sent successfully",
                        String.format("%,d characters sent to %s.", text.length(), peer));
            } else {
                toast(Toast.Type.ERROR, "Send failed", error);
            }
        });
    }

    // ---------------------------------------------------------------- received text

    public void setLatestReceived(String text, String sender) {
        latestText = text;
        latestSender = sender;
        latestTime = LocalDateTime.now();
        fireReceived();
    }

    public void clearLatestReceived() {
        latestText = null;
        latestSender = null;
        latestTime = null;
        fireReceived();
    }

    public String getLatestText() {
        return latestText;
    }

    public String getLatestSender() {
        return latestSender;
    }

    public LocalDateTime getLatestTime() {
        return latestTime;
    }

    public void addReceivedListener(Runnable r) {
        receivedListeners.add(r);
    }

    private void fireReceived() {
        for (Runnable r : receivedListeners) {
            r.run();
        }
    }

    /** Copies the latest received text to the system clipboard (only on user request). */
    public boolean copyLatestToClipboard() {
        if (latestText == null) {
            toast(Toast.Type.INFO, "Nothing to copy", "No text has been received yet.");
            return false;
        }
        try {
            ClipboardManager.writeText(latestText);
            toast(Toast.Type.SUCCESS, "Copied to clipboard",
                    String.format("%,d characters are ready to paste (Ctrl+V).", latestText.length()));
            return true;
        } catch (Exception e) {
            toast(Toast.Type.ERROR, "Could not copy", e.getMessage());
            return false;
        }
    }
}
