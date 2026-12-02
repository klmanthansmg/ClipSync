import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * Keeps the Recent Activity history in memory only (nothing is saved to disk).
 * Only a short preview of each message is stored, never the full clipboard text.
 * All methods are called on the Swing Event Dispatch Thread.
 */
public class ActivityManager {

    public enum Type { SENT, RECEIVED, SYSTEM }

    public enum Status { SENT, RECEIVED, FAILED, CONNECTED, DISCONNECTED, INFO }

    /** One row in the activity list. */
    public static final class Entry {
        public final Type type;
        public final Status status;
        public final String title;
        public final String detail;   // preview of the text, or event description
        public final int length;      // number of characters (0 for system events)
        public final LocalDateTime time;

        Entry(Type type, Status status, String title, String detail, int length) {
            this.type = type;
            this.status = status;
            this.title = title;
            this.detail = detail;
            this.length = length;
            this.time = LocalDateTime.now();
        }
    }

    private static final int MAX_ENTRIES = 100;
    private static final int PREVIEW_CHARS = 90;

    private final LinkedList<Entry> entries = new LinkedList<>();
    private final List<Runnable> listeners = new ArrayList<>();
    private int sentCount;
    private int receivedCount;

    public void logSent(String text, String peer, boolean success) {
        if (success) {
            sentCount++;
        }
        add(new Entry(Type.SENT, success ? Status.SENT : Status.FAILED,
                (success ? "Sent to " : "Could not send to ") + peer, preview(text), text.length()));
    }

    public void logReceived(String text, String peer) {
        receivedCount++;
        add(new Entry(Type.RECEIVED, Status.RECEIVED, "Received from " + peer, preview(text), text.length()));
    }

    public void logEvent(Status status, String title, String detail) {
        add(new Entry(Type.SYSTEM, status, title, detail, 0));
    }

    private void add(Entry entry) {
        entries.addFirst(entry);               // newest first
        while (entries.size() > MAX_ENTRIES) {
            entries.removeLast();
        }
        fireChanged();
    }

    public void clear() {
        entries.clear();
        sentCount = 0;
        receivedCount = 0;
        fireChanged();
    }

    public List<Entry> getEntries() {
        return new ArrayList<>(entries);
    }

    public int getSentCount() {
        return sentCount;
    }

    public int getReceivedCount() {
        return receivedCount;
    }

    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    private void fireChanged() {
        for (Runnable r : listeners) {
            r.run();
        }
    }

    /** First few words of the text on one line, e.g. "Meeting notes: bring the…". */
    static String preview(String text) {
        String oneLine = text.replaceAll("\\s+", " ").trim();
        if (oneLine.length() > PREVIEW_CHARS) {
            return oneLine.substring(0, PREVIEW_CHARS) + "…";
        }
        return oneLine;
    }
}
