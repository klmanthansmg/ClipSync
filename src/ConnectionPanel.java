import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/**
 * Connection page.
 * Left card  = Server ("Host a connection"): choose a port and start/stop listening.
 * Right card = Client ("Connect to a device"): enter the other computer's IP and connect.
 */
public class ConnectionPanel extends JPanel {

    private final AppContext ctx;
    private final NetworkManager network;

    // server side
    private final UiKit.HintTextField serverPortField =
            new UiKit.HintTextField(String.valueOf(NetworkManager.DEFAULT_PORT), "5000");
    private final ModernButton serverButton = new ModernButton("Start Server", Icons.Name.POWER,
            ModernButton.Style.PRIMARY);
    private final StatusBadge serverBadge = new StatusBadge("Stopped", Theme.GRAY, true);
    private final JLabel serverInfo = UiKit.small("");
    private final JPanel addressList = UiKit.vstack(8);
    private boolean serverPending;

    // client side
    private final UiKit.HintTextField hostField = new UiKit.HintTextField("", "e.g. 192.168.1.10");
    private final UiKit.HintTextField portField =
            new UiKit.HintTextField(String.valueOf(NetworkManager.DEFAULT_PORT), "5000");
    private final ModernButton connectButton = new ModernButton("Connect", Icons.Name.LINK,
            ModernButton.Style.PRIMARY);
    private final ModernButton disconnectButton = new ModernButton("Disconnect", Icons.Name.UNLINK,
            ModernButton.Style.DANGER);
    private final StatusBadge connectionBadge = new StatusBadge("Disconnected", Theme.RED, true);
    private final JLabel connectionInfo = UiKit.small("");

    public ConnectionPanel(AppContext ctx) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.network = ctx.getNetwork();
        setOpaque(false);

        JPanel cards = UiKit.row(18, buildServerCard(), buildClientCard());
        add(UiKit.page(UiKit.vstack(18, cards, buildGuideCard())), BorderLayout.CENTER);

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
                serverPending = false; // e.g. "port already in use"
                refresh();
            }
        });
        refreshAddresses();
        refresh();
    }

    // ------------------------------------------------------------------ server card

    private JComponent buildServerCard() {
        RoundedPanel card = UiKit.card();
        card.add(UiKit.cardHeader(new UiKit.IconTile(Icons.Name.SERVER, Theme.PURPLE, 42),
                "Host a connection", "Let another computer connect to this one.", serverBadge),
                BorderLayout.NORTH);

        serverButton.setToolTipText("Start or stop listening for incoming TCP connections");
        serverButton.addActionListener(e -> toggleServer());
        serverPortField.addActionListener(e -> toggleServer());

        JPanel portRow = UiKit.transparent(new BorderLayout(12, 0));
        portRow.add(UiKit.formField("Listening port", serverPortField), BorderLayout.CENTER);
        JPanel buttonHolder = UiKit.transparent(new BorderLayout());
        buttonHolder.add(serverButton, BorderLayout.SOUTH);
        portRow.add(buttonHolder, BorderLayout.EAST);

        ModernButton refresh = new ModernButton("", Icons.Name.REFRESH, ModernButton.Style.GHOST);
        refresh.setToolTipText("Detect IP addresses again (e.g. after changing Wi-Fi)");
        refresh.addActionListener(e -> {
            network.refreshLocalAddresses();
            refreshAddresses();
            ctx.toast(Toast.Type.INFO, "Addresses refreshed", "Found " + network.getLocalAddresses().size()
                    + " IPv4 address(es) on this computer.");
        });
        JPanel addrHeader = UiKit.transparent(new BorderLayout());
        addrHeader.add(UiKit.label("Your IP addresses", Theme.font(Font.BOLD, 12), Theme.TEXT_2), BorderLayout.WEST);
        addrHeader.add(refresh, BorderLayout.EAST);

        card.add(UiKit.vstack(16, portRow, serverInfo, UiKit.vstack(6, addrHeader, addressList)), BorderLayout.CENTER);
        return card;
    }

    private void toggleServer() {
        if (serverPending) {
            return;
        }
        if (network.isServerRunning()) {
            serverPending = true;
            serverButton.setLoading(true, "Stopping…");
            network.stopServer();
            return;
        }
        int port = parsePort(serverPortField.getText());
        if (port < 0) {
            ctx.toast(Toast.Type.WARNING, "Invalid port", "Enter a port number between 1024 and 65535 (default 5000).");
            return;
        }
        serverPending = true;
        serverButton.setLoading(true, "Starting…");
        network.startServer(port);
    }

    private void refreshAddresses() {
        addressList.removeAll();
        List<String> addresses = network.getLocalAddresses();
        for (int i = 0; i < addresses.size(); i++) {
            addressList.add(addressRow(addresses.get(i), i == 0));
        }
        addressList.revalidate();
        addressList.repaint();
    }

    private JComponent addressRow(String ip, boolean recommended) {
        RoundedPanel row = new RoundedPanel(new BorderLayout(10, 0), Theme.INPUT, 12);
        row.setBorder(new EmptyBorder(4, 12, 4, 4));
        JLabel ipLabel = UiKit.label(ip, Theme.mono(Font.BOLD, 14), Theme.TEXT);
        row.add(ipLabel, BorderLayout.WEST);
        if (recommended) {
            row.add(UiKit.centerV(new StatusBadge("Recommended", Theme.GREEN, false)), BorderLayout.CENTER);
        }
        ModernButton copy = new ModernButton("", Icons.Name.COPY, ModernButton.Style.GHOST);
        copy.setToolTipText("Copy " + ip + " to the clipboard");
        copy.addActionListener(e -> {
            try {
                ClipboardManager.writeText(ip);
                ctx.toast(Toast.Type.SUCCESS, "IP address copied", ip + " is on your clipboard.");
            } catch (Exception ex) {
                ctx.toast(Toast.Type.ERROR, "Could not copy", ex.getMessage());
            }
        });
        row.add(copy, BorderLayout.EAST);
        return row;
    }

    // ------------------------------------------------------------------ client card

    private JComponent buildClientCard() {
        RoundedPanel card = UiKit.card();
        card.add(UiKit.cardHeader(new UiKit.IconTile(Icons.Name.LINK, Theme.BLUE, 42),
                "Connect to a device", "Type the IP shown on the other computer.", connectionBadge),
                BorderLayout.NORTH);

        connectButton.setToolTipText("Open a TCP connection to the server");
        disconnectButton.setToolTipText("Close the current connection");
        connectButton.addActionListener(e -> connect());
        hostField.addActionListener(e -> connect());
        portField.addActionListener(e -> connect());
        disconnectButton.addActionListener(e -> disconnect());

        JPanel portBox = UiKit.formField("Port", portField);
        portBox.setPreferredSize(new Dimension(110, portBox.getPreferredSize().height));
        JPanel fields = UiKit.transparent(new BorderLayout(12, 0));
        fields.add(UiKit.formField("Server IP address", hostField), BorderLayout.CENTER);
        fields.add(portBox, BorderLayout.EAST);

        JPanel buttons = UiKit.transparent(new BorderLayout());
        buttons.add(UiKit.hbox(10, connectButton, disconnectButton), BorderLayout.WEST);

        JLabel help = UiKit.small("Testing on one computer? Run ClipSync twice and connect to 127.0.0.1");
        help.setIcon(Icons.of(Icons.Name.INFO, 14, Theme.MUTED));
        help.setIconTextGap(7);

        card.add(UiKit.vstack(16, fields, buttons, connectionInfo, help), BorderLayout.CENTER);
        return card;
    }

    private void connect() {
        if (network.getState() != NetworkManager.ConnectionState.DISCONNECTED) {
            return;
        }
        String host = hostField.getText().trim();
        if (host.isEmpty()) {
            ctx.toast(Toast.Type.WARNING, "Enter an IP address",
                    "Type the IP address of the computer running the ClipSync server.");
            hostField.requestFocusInWindow();
            return;
        }
        int port = parsePort(portField.getText());
        if (port < 0) {
            ctx.toast(Toast.Type.WARNING, "Invalid port", "Enter a port number between 1024 and 65535 (default 5000).");
            portField.requestFocusInWindow();
            return;
        }
        network.connect(host, port);
    }

    private void disconnect() {
        NetworkManager.ConnectionState state = network.getState();
        if (state == NetworkManager.ConnectionState.CONNECTING) {
            network.disconnect(); // cancel – nothing to confirm
            return;
        }
        if (state == NetworkManager.ConnectionState.CONNECTED
                && Dialogs.confirm(this, "Disconnect?",
                "End the connection with " + network.getPeerLabel()
                        + "? You can reconnect at any time.", "Disconnect", true)) {
            network.disconnect();
        }
    }

    // ------------------------------------------------------------------ guide card

    private JComponent buildGuideCard() {
        RoundedPanel card = UiKit.card();
        card.add(UiKit.cardHeader(new UiKit.IconTile(Icons.Name.INFO, Theme.CYAN, 42),
                "How to connect two computers", "Both computers must be on the same Wi-Fi network or LAN.", null),
                BorderLayout.NORTH);
        JPanel steps = UiKit.row(14,
                step(1, "Start the server", "Click Start Server on A"),
                step(2, "Share the address", "Note A's IP address"),
                step(3, "Connect", "Enter it on B, click Connect"),
                step(4, "Share text", "Send text either way"));
        JLabel firewall = UiKit.small("Can't connect? Allow Java/ClipSync through the firewall on Computer A "
                + "(Private networks) and check that both use the same Wi-Fi.");
        firewall.setIcon(Icons.of(Icons.Name.WARNING, 14, Theme.YELLOW));
        firewall.setIconTextGap(7);
        card.add(UiKit.vstack(14, steps, firewall), BorderLayout.CENTER);
        return card;
    }

    private static JComponent step(int number, String title, String text) {
        RoundedPanel box = new RoundedPanel(new BorderLayout(12, 0), Theme.INPUT, 14);
        box.setBorder(new EmptyBorder(14, 14, 14, 12));
        JComponent badge = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.antialias(g2);
                g2.setPaint(new GradientPaint(0, 0, Theme.PURPLE, 28, 28, Theme.BLUE));
                g2.fill(new Ellipse2D.Double(0, 0, 28, 28));
                g2.setColor(Color.WHITE);
                g2.setFont(Theme.font(Font.BOLD, 13));
                String s = String.valueOf(number);
                int sw = g2.getFontMetrics().stringWidth(s);
                g2.drawString(s, 14 - sw / 2, 19);
                g2.dispose();
            }
        };
        badge.setPreferredSize(new Dimension(28, 28));
        JPanel badgeHolder = UiKit.transparent(new BorderLayout());
        badgeHolder.add(badge, BorderLayout.NORTH);
        box.add(badgeHolder, BorderLayout.WEST);
        JPanel textPanel = UiKit.vstack(3, UiKit.label(title, Theme.font(Font.BOLD, 13), Theme.TEXT),
                UiKit.label(text, Theme.font(Font.PLAIN, 12), Theme.TEXT_2));
        box.add(textPanel, BorderLayout.CENTER);
        return box;
    }

    // ------------------------------------------------------------------ state

    private void refresh() {
        boolean running = network.isServerRunning();
        if (!serverPending) {
            serverButton.setLoading(false, null);
            serverButton.setText(running ? "Stop Server" : "Start Server");
            serverButton.setStyle(running ? ModernButton.Style.DANGER : ModernButton.Style.PRIMARY);
        }
        serverPortField.setEnabled(!running && !serverPending);
        if (running) {
            serverBadge.setStatus("Listening", Theme.GREEN, true);
            serverInfo.setText("Waiting for connections on " + network.getPrimaryAddress() + " : "
                    + network.getServerPort());
            serverInfo.setForeground(Theme.TEXT_2);
        } else {
            serverBadge.setStatus("Stopped", Theme.GRAY, false);
            serverInfo.setText("The server is off. Start it so others can connect to this computer.");
            serverInfo.setForeground(Theme.MUTED);
        }

        NetworkManager.ConnectionState state = network.getState();
        boolean idle = state == NetworkManager.ConnectionState.DISCONNECTED;
        hostField.setEnabled(idle);
        portField.setEnabled(idle);
        connectButton.setLoading(state == NetworkManager.ConnectionState.CONNECTING, "Connecting…");
        connectButton.setEnabled(idle);
        disconnectButton.setEnabled(!idle);
        disconnectButton.setText(state == NetworkManager.ConnectionState.CONNECTING ? "Cancel" : "Disconnect");
        switch (state) {
            case CONNECTED:
                connectionBadge.setStatus("Connected", Theme.GREEN, false);
                connectionInfo.setText("Connected to " + network.getPeerLabel() + ". You can now send text both ways.");
                connectionInfo.setForeground(Theme.TEXT_2);
                break;
            case CONNECTING:
                connectionBadge.setStatus("Connecting", Theme.YELLOW, true);
                connectionInfo.setText("Opening a TCP connection to " + network.getPeerName() + "…");
                connectionInfo.setForeground(Theme.YELLOW);
                break;
            default:
                connectionBadge.setStatus("Disconnected", Theme.RED, false);
                connectionInfo.setText("Not connected to any device.");
                connectionInfo.setForeground(Theme.MUTED);
                break;
        }
    }

    /** @return the port, or -1 if the text is not a valid port number. */
    static int parsePort(String text) {
        try {
            int port = Integer.parseInt(text.trim());
            return (port >= 1024 && port <= 65535) ? port : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
