import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

/** Recent Activity page: every message and connection event of this session. */
public class ActivityPanel extends JPanel {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final ActivityManager activity;
    private final JPanel list = UiKit.vstack(0);
    private final CardLayout bodyCards = new CardLayout();
    private final JPanel body = UiKit.transparent(bodyCards);
    private final JLabel summary = UiKit.body("");
    private final ModernButton clearButton;

    public ActivityPanel(AppContext ctx) {
        super(new BorderLayout());
        setOpaque(false);
        this.activity = ctx.getActivity();

        clearButton = new ModernButton("Clear History", Icons.Name.TRASH, ModernButton.Style.SECONDARY);
        clearButton.setToolTipText("Remove all entries from this list (memory only)");
        clearButton.addActionListener(e -> {
            if (Dialogs.confirm(this, "Clear activity history?",
                    "All entries in Recent Activity will be removed. Received text on the Receive page is not affected.",
                    "Clear", true)) {
                activity.clear();
                ctx.toast(Toast.Type.INFO, "History cleared", "The activity list is now empty.");
            }
        });

        RoundedPanel card = UiKit.card();
        card.add(UiKit.cardHeader(new UiKit.IconTile(Icons.Name.ACTIVITY, Theme.PURPLE, 42),
                "Session history", "Newest first · up to 100 entries · nothing is saved to disk", clearButton),
                BorderLayout.NORTH);
        body.add(list, "list");
        body.add(UiKit.emptyState(Icons.Name.ACTIVITY, "No activity yet",
                "Start the server or connect to a device.<br>Sent and received messages will be listed here."), "empty");
        card.add(body, BorderLayout.CENTER);
        card.add(summary, BorderLayout.SOUTH);

        add(UiKit.page(card), BorderLayout.CENTER);
        activity.addListener(this::refresh);
        refresh();
    }

    private void refresh() {
        List<ActivityManager.Entry> entries = activity.getEntries();
        list.removeAll();
        for (int i = 0; i < entries.size(); i++) {
            list.add(createRow(entries.get(i), i > 0, false));
        }
        bodyCards.show(body, entries.isEmpty() ? "empty" : "list");
        clearButton.setEnabled(!entries.isEmpty());
        summary.setText(String.format("%d events  ·  %d sent  ·  %d received",
                entries.size(), activity.getSentCount(), activity.getReceivedCount()));
        list.revalidate();
        list.repaint();
    }

    /** Builds one activity row. Shared with the Dashboard's "Recent Activity" card. */
    static JComponent createRow(ActivityManager.Entry e, boolean separatorAbove, boolean compact) {
        Icons.Name icon;
        Color color;
        switch (e.type) {
            case SENT:
                icon = Icons.Name.ARROW_UP;
                color = Theme.PURPLE;
                break;
            case RECEIVED:
                icon = Icons.Name.ARROW_DOWN;
                color = Theme.BLUE;
                break;
            default:
                icon = e.status == ActivityManager.Status.CONNECTED ? Icons.Name.LINK
                        : e.status == ActivityManager.Status.DISCONNECTED ? Icons.Name.UNLINK
                        : e.status == ActivityManager.Status.FAILED ? Icons.Name.WARNING : Icons.Name.INFO;
                color = statusColor(e.status);
                break;
        }
        if (e.status == ActivityManager.Status.FAILED) {
            color = Theme.RED;
        }

        JPanel row = UiKit.transparent(new BorderLayout(14, 0));
        EmptyBorder padding = new EmptyBorder(compact ? 10 : 13, 2, compact ? 10 : 13, 2);
        row.setBorder(separatorAbove
                ? BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER), padding)
                : padding);
        row.add(UiKit.centerV(new UiKit.IconTile(icon, color, compact ? 34 : 38)), BorderLayout.WEST);

        String detail = e.type == ActivityManager.Type.SYSTEM
                ? e.detail
                : String.format("Text · %,d chars  ·  “%s”", e.length, e.detail);
        JPanel text = UiKit.transparent(new GridLayout(2, 1, 0, 3));
        text.add(UiKit.label(e.title, Theme.font(Font.BOLD, 13), Theme.TEXT));
        JLabel detailLabel = UiKit.label(detail, Theme.font(Font.PLAIN, 12), Theme.TEXT_2);
        detailLabel.setToolTipText(detail);
        text.add(detailLabel);
        row.add(text, BorderLayout.CENTER);

        JPanel right = UiKit.transparent(new GridLayout(2, 1, 0, 3));
        JPanel pillRow = UiKit.transparent(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pillRow.add(new StatusBadge(statusLabel(e.status), statusColor(e.status), false));
        right.add(pillRow);
        JLabel time = UiKit.small(compact ? e.time.format(TIME) : e.time.format(TIME) + "  ·  " + e.time.format(DATE));
        time.setHorizontalAlignment(SwingConstants.RIGHT);
        right.add(time);
        row.add(right, BorderLayout.EAST);
        return row;
    }

    static Color statusColor(ActivityManager.Status s) {
        switch (s) {
            case SENT:
            case CONNECTED:
                return Theme.GREEN;
            case RECEIVED:
                return Theme.CYAN;
            case FAILED:
                return Theme.RED;
            case DISCONNECTED:
                return Theme.YELLOW;
            default:
                return Theme.GRAY;
        }
    }

    static String statusLabel(ActivityManager.Status s) {
        switch (s) {
            case SENT:
                return "Sent";
            case RECEIVED:
                return "Received";
            case FAILED:
                return "Failed";
            case CONNECTED:
                return "Connected";
            case DISCONNECTED:
                return "Disconnected";
            default:
                return "Info";
        }
    }
}
