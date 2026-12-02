import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/**
 * Dashboard: welcome banner, live status cards, quick Send / Receive cards,
 * recent activity and the address to share with the other computer.
 */
public class DashboardPanel extends JPanel {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final AppContext ctx;
    private final NetworkManager network;

    private final ModernButton heroServerButton =
            new ModernButton("Start Server", Icons.Name.POWER, ModernButton.Style.LIGHT);
    private boolean serverPending;

    private final StatCard connectionCard = new StatCard("Connection", Icons.Name.LINK, Theme.RED);
    private final StatCard deviceCard = new StatCard("This device", Icons.Name.MONITOR, Theme.PURPLE);
    private final StatCard portCard = new StatCard("TCP port", Icons.Name.SERVER, Theme.GRAY);
    private final StatCard messagesCard = new StatCard("Messages", Icons.Name.ACTIVITY, Theme.CYAN);

    private final JLabel sendTarget = UiKit.body("");
    private final ModernButton quickSendButton =
            new ModernButton("Send My Clipboard", Icons.Name.SEND, ModernButton.Style.PRIMARY);
    private final JLabel receivePreview = UiKit.label("", Theme.mono(Font.PLAIN, 13), Theme.TEXT);
    private final JLabel receiveMeta = UiKit.small("");
    private final ModernButton copyLatestButton =
            new ModernButton("Copy Latest", Icons.Name.COPY, ModernButton.Style.PRIMARY);

    private final JPanel recentList = UiKit.vstack(0);
    private final JLabel shareAddress = UiKit.label("", Theme.mono(Font.BOLD, 22), Theme.TEXT);
    private final JLabel shareHint = UiKit.small("");

    public DashboardPanel(AppContext ctx) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.network = ctx.getNetwork();
        setOpaque(false);

        JPanel stats = UiKit.row(16, connectionCard, deviceCard, portCard, messagesCard);
        JPanel actions = UiKit.row(16, buildSendCard(), buildReceiveCard());
        JPanel bottom = UiKit.row(16, buildRecentCard(), buildShareCard());
        add(UiKit.page(UiKit.vstack(18, buildHero(), stats, actions, bottom)), BorderLayout.CENTER);

        network.addListener(new NetworkManager.Listener() {
            @Override
            public void onServerStateChanged(boolean running, int port) {
                serverPending = false;
                refresh();
            }

            @Override
            public void onConnectionStateChanged(NetworkManager.ConnectionState state, String peer) {
                refresh();
            }

            @Override
            public void onError(String title, String message) {
                serverPending = false;
                refresh();
            }
        });
        ctx.getActivity().addListener(this::refresh);
        ctx.addReceivedListener(this::refresh);
        refresh();
    }

    // ------------------------------------------------------------------ hero banner

    private JComponent buildHero() {
        RoundedPanel hero = new RoundedPanel(new BorderLayout(24, 0), null, 22) {
            @Override
            protected void paintBackground(Graphics2D g2, Shape shape) {
                int w = getWidth();
                int h = getHeight();
                g2.setPaint(new GradientPaint(0, 0, new Color(0x3A2A97), w, h, new Color(0x0F3E93)));
                g2.fill(shape);
                g2.clip(shape);
                g2.setColor(new Color(255, 255, 255, 14));
                g2.fill(new Ellipse2D.Double(w - 260, -120, 340, 340));
                g2.setColor(new Color(255, 255, 255, 10));
                g2.fill(new Ellipse2D.Double(w - 420, h - 60, 220, 220));
                g2.setColor(new Color(124, 92, 255, 60));
                g2.fill(new Ellipse2D.Double(-80, -90, 220, 220));
            }
        };
        hero.setBorderColor(new Color(255, 255, 255, 30));
        hero.setBorder(new EmptyBorder(26, 30, 26, 30));

        heroServerButton.setToolTipText("Start or stop the TCP server on this computer");
        heroServerButton.addActionListener(e -> toggleServer());
        ModernButton connectButton = new ModernButton("Connect to a Device", Icons.Name.LINK, ModernButton.Style.GLASS);
        connectButton.setToolTipText("Open the Connection page");
        connectButton.addActionListener(e -> ctx.navigate(AppContext.CONNECTION));

        JLabel welcome = UiKit.label("WELCOME TO CLIPSYNC", Theme.font(Font.BOLD, 11), new Color(0xC9C2FF));
        JLabel headline = UiKit.label("Share clipboard text across PCs", Theme.font(Font.BOLD, 25), Color.WHITE);
        JLabel sub = UiKit.label("Send text between computers on the same Wi-Fi or LAN over TCP sockets.",
                Theme.font(Font.PLAIN, 13.5f), new Color(0xD5DAF5));
        JPanel buttons = UiKit.transparent(new BorderLayout());
        buttons.setBorder(new EmptyBorder(10, 0, 0, 0));
        buttons.add(UiKit.hbox(10, heroServerButton, connectButton), BorderLayout.WEST);
        hero.add(UiKit.vstack(8, welcome, headline, sub, buttons), BorderLayout.CENTER);

        RoundedPanel chip = new RoundedPanel(new BorderLayout(12, 0), new Color(255, 255, 255, 20), 16);
        chip.setBorderColor(new Color(255, 255, 255, 45));
        chip.setBorder(new EmptyBorder(14, 16, 14, 18));
        chip.add(UiKit.centerV(new UiKit.IconTile(Icons.Name.MONITOR, new Color(0xD9D2FF), 40)), BorderLayout.WEST);
        JPanel chipText = UiKit.transparent(new GridLayout(3, 1, 0, 2));
        chipText.add(UiKit.label("THIS DEVICE", Theme.font(Font.BOLD, 10), new Color(0xC9C2FF)));
        chipText.add(UiKit.label(network.getDeviceName(), Theme.font(Font.BOLD, 14), Color.WHITE));
        chipText.add(UiKit.label(network.getPrimaryAddress(), Theme.mono(Font.PLAIN, 12.5f), new Color(0xD5DAF5)));
        chip.add(chipText, BorderLayout.CENTER);
        hero.add(UiKit.centerV(chip), BorderLayout.EAST);
        return hero;
    }

    private void toggleServer() {
        if (serverPending) {
            return;
        }
        serverPending = true;
        if (network.isServerRunning()) {
            heroServerButton.setLoading(true, "Stopping…");
            network.stopServer();
        } else {
            heroServerButton.setLoading(true, "Starting…");
            network.startServer(NetworkManager.DEFAULT_PORT);
        }
    }

    // ------------------------------------------------------------------ action cards

    private JComponent buildSendCard() {
        RoundedPanel card = UiKit.card();
        card.add(UiKit.cardHeader(new UiKit.IconTile(Icons.Name.SEND, Theme.PURPLE, 42), "Send Clipboard",
                "Share what you copied with the connected device", null), BorderLayout.NORTH);

        RoundedPanel info = new RoundedPanel(new BorderLayout(0, 4), Theme.INPUT, 12);
        info.setBorder(new EmptyBorder(12, 14, 12, 14));
        info.add(sendTarget, BorderLayout.NORTH);
        info.add(UiKit.small("Reads this computer's clipboard and sends it in one click."), BorderLayout.SOUTH);
        card.add(info, BorderLayout.CENTER);

        quickSendButton.setToolTipText("Read the clipboard and send it immediately");
        quickSendButton.addActionListener(e -> {
            try {
                String text = ClipboardManager.readText();
                if (text == null || text.isEmpty()) {
                    ctx.toast(Toast.Type.INFO, "No text on the clipboard", "Copy some text first (Ctrl+C).");
                    return;
                }
                ctx.sendText(text, quickSendButton);
            } catch (Exception ex) {
                ctx.toast(Toast.Type.ERROR, "Could not read the clipboard", ex.getMessage());
            }
        });
        ModernButton compose = new ModernButton("Compose", Icons.Name.KEYBOARD, ModernButton.Style.SECONDARY);
        compose.setToolTipText("Open the Send page to type or edit text");
        compose.addActionListener(e -> ctx.navigate(AppContext.SEND));
        card.add(UiKit.hbox(10, quickSendButton, compose), BorderLayout.SOUTH);
        return card;
    }

    private JComponent buildReceiveCard() {
        RoundedPanel card = UiKit.card();
        card.add(UiKit.cardHeader(new UiKit.IconTile(Icons.Name.RECEIVE, Theme.BLUE, 42), "Receive Clipboard",
                "Latest text sent to this computer", null), BorderLayout.NORTH);

        RoundedPanel preview = new RoundedPanel(new BorderLayout(0, 4), Theme.INPUT, 12);
        preview.setBorder(new EmptyBorder(12, 14, 12, 14));
        preview.add(receivePreview, BorderLayout.NORTH);
        preview.add(receiveMeta, BorderLayout.SOUTH);
        card.add(preview, BorderLayout.CENTER);

        copyLatestButton.setToolTipText("Copy the latest received text to your clipboard");
        copyLatestButton.addActionListener(e -> ctx.copyLatestToClipboard());
        ModernButton open = new ModernButton("Open", Icons.Name.RECEIVE, ModernButton.Style.SECONDARY);
        open.setToolTipText("Open the Receive page");
        open.addActionListener(e -> ctx.navigate(AppContext.RECEIVE));
        card.add(UiKit.hbox(10, copyLatestButton, open), BorderLayout.SOUTH);
        return card;
    }

    // ------------------------------------------------------------------ bottom cards

    private JComponent buildRecentCard() {
        RoundedPanel card = UiKit.card();
        ModernButton viewAll = new ModernButton("View all", null, ModernButton.Style.GHOST);
        viewAll.setToolTipText("Open the full activity history");
        viewAll.addActionListener(e -> ctx.navigate(AppContext.ACTIVITY));
        card.add(UiKit.cardHeader(null, "Recent Activity", "Last 5 events of this session", viewAll),
                BorderLayout.NORTH);
        card.add(recentList, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildShareCard() {
        RoundedPanel card = UiKit.card();
        card.add(UiKit.cardHeader(new UiKit.IconTile(Icons.Name.WIFI, Theme.CYAN, 42), "Quick connection",
                "Give this address to the other computer", null), BorderLayout.NORTH);

        RoundedPanel box = new RoundedPanel(new BorderLayout(10, 0), Theme.INPUT, 14);
        box.setBorder(new EmptyBorder(14, 16, 14, 12));
        JPanel addr = UiKit.vstack(4, UiKit.caption("IP address : port"), shareAddress);
        box.add(addr, BorderLayout.CENTER);
        ModernButton copy = new ModernButton("Copy", Icons.Name.COPY, ModernButton.Style.SECONDARY);
        copy.setToolTipText("Copy the IP address to the clipboard");
        copy.addActionListener(e -> {
            try {
                ClipboardManager.writeText(network.getPrimaryAddress());
                ctx.toast(Toast.Type.SUCCESS, "IP address copied", network.getPrimaryAddress() + " is on your clipboard.");
            } catch (Exception ex) {
                ctx.toast(Toast.Type.ERROR, "Could not copy", ex.getMessage());
            }
        });
        box.add(UiKit.centerV(copy), BorderLayout.EAST);

        JPanel steps = UiKit.vstack(9,
                stepLine("1", "Click Start Server on this computer"),
                stepLine("2", "On the other computer, open Connection"),
                stepLine("3", "Enter this IP and port, then click Connect"));
        card.add(UiKit.vstack(14, box, shareHint, steps), BorderLayout.CENTER);
        return card;
    }

    private static JComponent stepLine(String number, String text) {
        JLabel n = UiKit.label(number, Theme.font(Font.BOLD, 12), new Color(0xB9AEFF));
        n.setPreferredSize(new Dimension(18, 18));
        JPanel row = UiKit.transparent(new BorderLayout(8, 0));
        row.add(n, BorderLayout.WEST);
        row.add(UiKit.body(text), BorderLayout.CENTER);
        return row;
    }

    // ------------------------------------------------------------------ refresh

    private void refresh() {
        boolean running = network.isServerRunning();
        NetworkManager.ConnectionState state = network.getState();

        // hero button
        if (!serverPending) {
            heroServerButton.setLoading(false, null);
            heroServerButton.setText(running ? "Stop Server" : "Start Server");
        }

        // connection card
        switch (state) {
            case CONNECTED:
                connectionCard.set("Connected", Theme.GREEN, network.getPeerLabel());
                connectionCard.tile.set(Icons.Name.LINK, Theme.GREEN);
                break;
            case CONNECTING:
                connectionCard.set("Connecting…", Theme.YELLOW, "Trying " + network.getPeerName());
                connectionCard.tile.set(Icons.Name.LINK, Theme.YELLOW);
                break;
            default:
                connectionCard.set("Disconnected", Theme.RED, "Not connected to any device");
                connectionCard.tile.set(Icons.Name.UNLINK, Theme.RED);
                break;
        }
        deviceCard.set(network.getPrimaryAddress(), Theme.TEXT, network.getDeviceName());
        portCard.set(String.valueOf(network.getServerPort()), Theme.TEXT,
                running ? "Server listening" : "Server stopped");
        portCard.tile.set(Icons.Name.SERVER, running ? Theme.GREEN : Theme.GRAY);
        ActivityManager activity = ctx.getActivity();
        messagesCard.set(activity.getSentCount() + " / " + activity.getReceivedCount(), Theme.TEXT,
                "sent / received this session");

        // send card
        sendTarget.setText(state == NetworkManager.ConnectionState.CONNECTED
                ? "To: " + network.getPeerLabel() : "No device connected yet");
        sendTarget.setForeground(state == NetworkManager.ConnectionState.CONNECTED ? Theme.TEXT : Theme.TEXT_2);

        // receive card
        String latest = ctx.getLatestText();
        if (latest == null) {
            receivePreview.setText("Nothing received yet");
            receivePreview.setForeground(Theme.MUTED);
            receiveMeta.setText("Incoming text will show up here");
        } else {
            receivePreview.setText(ActivityManager.preview(latest));
            receivePreview.setForeground(Theme.TEXT);
            receiveMeta.setText(String.format("From %s  ·  %s  ·  %,d chars",
                    ctx.getLatestSender(), ctx.getLatestTime().format(TIME), latest.length()));
        }
        copyLatestButton.setEnabled(latest != null);

        // share card
        shareAddress.setText(network.getPrimaryAddress() + " : " + network.getServerPort());
        shareHint.setText(running ? "Server is running. The other computer can connect now."
                : "Start the server first so the other computer can connect.");
        shareHint.setForeground(running ? Theme.GREEN : Theme.MUTED);

        // recent activity (last 5)
        recentList.removeAll();
        List<ActivityManager.Entry> entries = activity.getEntries();
        if (entries.isEmpty()) {
            recentList.add(UiKit.emptyState(Icons.Name.ACTIVITY, "No activity yet", "Events will appear here."));
        } else {
            for (int i = 0; i < Math.min(5, entries.size()); i++) {
                recentList.add(ActivityPanel.createRow(entries.get(i), i > 0, true));
            }
        }
        recentList.revalidate();
        recentList.repaint();
    }

    /** Small card with a caption, a large value and a sub-line. */
    private static class StatCard extends RoundedPanel {
        final UiKit.IconTile tile;
        final JLabel value = UiKit.label("", Theme.font(Font.BOLD, 19), Theme.TEXT);
        final JLabel sub = UiKit.small("");

        StatCard(String caption, Icons.Name icon, Color color) {
            super(new BorderLayout(0, 12), Theme.CARD, 18);
            setBorder(new EmptyBorder(18, 18, 18, 18));
            tile = new UiKit.IconTile(icon, color, 36);
            JPanel top = UiKit.transparent(new BorderLayout());
            top.add(UiKit.caption(caption), BorderLayout.WEST);
            top.add(tile, BorderLayout.EAST);
            add(top, BorderLayout.NORTH);
            add(UiKit.vstack(3, value, sub), BorderLayout.CENTER);
        }

        void set(String valueText, Color valueColor, String subText) {
            value.setText(valueText);
            value.setForeground(valueColor);
            value.setToolTipText(valueText);
            sub.setText(subText);
            sub.setToolTipText(subText);
        }
    }
}
