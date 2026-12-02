import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Send page: text area, character counter, Read Clipboard, Clear and Send Text. */
public class SendPanel extends JPanel {

    private final AppContext ctx;
    private final UiKit.HintTextArea input =
            new UiKit.HintTextArea("Type or paste text here, or click “Read Clipboard” to load what you copied…");
    private final JLabel counter = UiKit.small("0 characters");
    private final JLabel target = UiKit.label("", Theme.font(Font.PLAIN, 12.5f), Theme.TEXT_2);
    private final ModernButton connectLink =
            new ModernButton("Connect", Icons.Name.WIFI, ModernButton.Style.GHOST);
    private final ModernButton sendButton =
            new ModernButton("Send Text", Icons.Name.SEND, ModernButton.Style.PRIMARY);

    public SendPanel(AppContext ctx) {
        super(new BorderLayout(0, 14));
        this.ctx = ctx;
        setOpaque(false);
        setBorder(new EmptyBorder(4, 28, 24, 28));

        ModernButton readButton = new ModernButton("Read Clipboard", Icons.Name.CLIPBOARD, ModernButton.Style.SECONDARY);
        ModernButton clearButton = new ModernButton("Clear", Icons.Name.TRASH, ModernButton.Style.GHOST);
        readButton.setToolTipText("Load the text that is currently on this computer's clipboard");
        clearButton.setToolTipText("Empty the text box");
        sendButton.setToolTipText("Send this text to the connected computer (Ctrl+Enter)");
        connectLink.setToolTipText("Open the Connection page");

        readButton.addActionListener(e -> readClipboard());
        clearButton.addActionListener(e -> {
            input.setText("");
            input.requestFocusInWindow();
        });
        sendButton.addActionListener(e -> ctx.sendText(input.getText(), sendButton));
        connectLink.addActionListener(e -> ctx.navigate(AppContext.CONNECTION));

        // Ctrl+Enter sends from inside the text area
        input.getInputMap(JComponent.WHEN_FOCUSED)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.CTRL_DOWN_MASK), "send");
        input.getActionMap().put("send", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!sendButton.isLoading()) {
                    sendButton.doClick();
                }
            }
        });
        input.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateCounter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateCounter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateCounter();
            }
        });

        // ---- card ----
        RoundedPanel card = UiKit.card();
        card.add(UiKit.cardHeader(new UiKit.IconTile(Icons.Name.SEND, Theme.PURPLE, 42), "Compose message",
                "Type, paste or read your clipboard, then send it to the connected computer.", counter),
                BorderLayout.NORTH);
        card.add(UiKit.inputBox(UiKit.scroll(input), input), BorderLayout.CENTER);

        JPanel toolbar = UiKit.transparent(new BorderLayout());
        toolbar.add(UiKit.hbox(10, readButton, clearButton), BorderLayout.WEST);
        toolbar.add(UiKit.hbox(12, target, connectLink, sendButton), BorderLayout.EAST);
        card.add(toolbar, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);

        // ---- tips ----
        add(UiKit.hbox(26,
                tip(Icons.Name.KEYBOARD, "Ctrl + Enter to send"),
                tip(Icons.Name.SHIELD, "Text only · up to 5 MB per message"),
                tip(Icons.Name.WIFI, "Travels directly between the two computers over TCP")), BorderLayout.SOUTH);

        ctx.getNetwork().addListener(new NetworkManager.Listener() {
            @Override
            public void onConnectionStateChanged(NetworkManager.ConnectionState state, String peer) {
                updateTarget();
            }
        });
        updateTarget();
        updateCounter();
    }

    private void readClipboard() {
        try {
            String text = ClipboardManager.readText();
            if (text == null || text.isEmpty()) {
                ctx.toast(Toast.Type.INFO, "No text on the clipboard",
                        "Copy some text first (Ctrl+C), then click Read Clipboard again.");
                return;
            }
            input.setText(text);
            input.setCaretPosition(0);
            ctx.toast(Toast.Type.SUCCESS, "Clipboard loaded",
                    String.format("%,d characters are ready to send.", text.length()));
        } catch (Exception e) {
            ctx.toast(Toast.Type.ERROR, "Could not read the clipboard", e.getMessage());
        }
    }

    private void updateCounter() {
        String text = input.getText();
        int lines = text.isEmpty() ? 0 : text.split("\n", -1).length;
        int bytes = Protocol.utf8Length(text);
        String size = bytes < 1024 ? bytes + " B" : String.format("%.1f KB", bytes / 1024.0);
        counter.setText(String.format("%,d characters  ·  %,d lines  ·  %s", text.length(), lines, size));
        counter.setForeground(bytes > Protocol.MAX_MESSAGE_BYTES ? Theme.RED : Theme.MUTED);
    }

    private void updateTarget() {
        NetworkManager network = ctx.getNetwork();
        boolean connected = network.getState() == NetworkManager.ConnectionState.CONNECTED;
        Color dot = connected ? Theme.GREEN
                : network.getState() == NetworkManager.ConnectionState.CONNECTING ? Theme.YELLOW : Theme.RED;
        target.setIcon(new ImageIcon(dotImage(dot)));
        target.setIconTextGap(8);
        target.setText(connected ? "Sending to " + network.getPeerLabel() : "No device connected");
        connectLink.setVisible(!connected);
    }

    /** Small coloured status dot used next to the "Sending to …" label. */
    private static BufferedImage dotImage(Color c) {
        BufferedImage img = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Theme.antialias(g);
        g.setColor(c);
        g.fillOval(1, 1, 8, 8);
        g.dispose();
        return img;
    }

    private static JComponent tip(Icons.Name icon, String text) {
        JLabel l = UiKit.small(text);
        l.setIcon(Icons.of(icon, 15, Theme.MUTED));
        l.setIconTextGap(7);
        return l;
    }
}
