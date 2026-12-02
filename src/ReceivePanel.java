import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.time.format.DateTimeFormatter;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/**
 * Receive page: shows the latest incoming text with sender and time.
 * The system clipboard is changed ONLY when the user clicks "Copy to Clipboard".
 */
public class ReceivePanel extends JPanel {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss, dd MMM yyyy");

    private final AppContext ctx;
    private final JTextArea output = new JTextArea();
    private final CardLayout bodyCards = new CardLayout();
    private final JPanel body = UiKit.transparent(bodyCards);
    private final JLabel sender = UiKit.small("");
    private final JLabel time = UiKit.small("");
    private final JLabel size = UiKit.small("");
    private final ModernButton copyButton =
            new ModernButton("Copy to Clipboard", Icons.Name.COPY, ModernButton.Style.PRIMARY);
    private final ModernButton clearButton =
            new ModernButton("Clear", Icons.Name.TRASH, ModernButton.Style.GHOST);
    private final JPanel metaRow;

    public ReceivePanel(AppContext ctx) {
        super(new BorderLayout(0, 14));
        this.ctx = ctx;
        setOpaque(false);
        setBorder(new EmptyBorder(4, 28, 24, 28));

        UiKit.styleText(output);
        output.setEditable(false); // read-only, but text can still be selected
        output.setLineWrap(true);
        output.setWrapStyleWord(true);
        output.setBorder(new EmptyBorder(14, 16, 14, 16));

        sender.setIcon(Icons.of(Icons.Name.MONITOR, 14, Theme.MUTED));
        time.setIcon(Icons.of(Icons.Name.CLOCK, 14, Theme.MUTED));
        size.setIcon(Icons.of(Icons.Name.CLIPBOARD, 14, Theme.MUTED));
        for (JLabel l : new JLabel[] {sender, time, size}) {
            l.setIconTextGap(6);
        }
        metaRow = UiKit.hbox(18, sender, time, size);

        copyButton.setToolTipText("Put the received text on this computer's clipboard");
        clearButton.setToolTipText("Remove the received text from this screen");
        copyButton.addActionListener(e -> {
            if (ctx.copyLatestToClipboard()) {
                copyButton.setText("Copied");
                copyButton.setIconName(Icons.Name.CHECK);
                Timer reset = new Timer(1600, ev -> {
                    copyButton.setText("Copy to Clipboard");
                    copyButton.setIconName(Icons.Name.COPY);
                });
                reset.setRepeats(false);
                reset.start();
            }
        });
        clearButton.addActionListener(e -> ctx.clearLatestReceived());

        RoundedPanel card = UiKit.card();
        card.add(UiKit.cardHeader(new UiKit.IconTile(Icons.Name.RECEIVE, Theme.BLUE, 42), "Received text",
                "Incoming text from the connected computer appears here.", null), BorderLayout.NORTH);

        JPanel content = UiKit.transparent(new BorderLayout(0, 12));
        content.add(metaRow, BorderLayout.NORTH);
        content.add(UiKit.inputBox(UiKit.scroll(output), output), BorderLayout.CENTER);
        body.add(content, "content");
        RoundedPanel emptyBox = new RoundedPanel(new BorderLayout(), Theme.INPUT, 12);
        emptyBox.add(UiKit.emptyState(Icons.Name.RECEIVE, "No clipboard received yet",
                "When the connected computer sends text, it will appear here.<br>"
                        + "Nothing is copied to your clipboard until you click Copy."), BorderLayout.CENTER);
        body.add(emptyBox, "empty");
        card.add(body, BorderLayout.CENTER);

        JPanel toolbar = UiKit.transparent(new BorderLayout());
        JLabel note = UiKit.small("Your clipboard is changed only when you click Copy.");
        note.setIcon(Icons.of(Icons.Name.SHIELD, 15, Theme.MUTED));
        note.setIconTextGap(7);
        toolbar.add(note, BorderLayout.WEST);
        toolbar.add(UiKit.hbox(10, clearButton, copyButton), BorderLayout.EAST);
        card.add(toolbar, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);

        ctx.addReceivedListener(this::refresh);
        refresh();
    }

    private void refresh() {
        String text = ctx.getLatestText();
        boolean has = text != null;
        if (has) {
            output.setText(text);
            output.setCaretPosition(0);
            sender.setText("From " + ctx.getLatestSender());
            time.setText(ctx.getLatestTime().format(TIME));
            size.setText(String.format("%,d characters", text.length()));
        } else {
            output.setText("");
        }
        bodyCards.show(body, has ? "content" : "empty");
        copyButton.setEnabled(has);
        clearButton.setEnabled(has);
    }
}
