import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashMap;
import java.util.Map;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;

/**
 * The main window: sidebar on the left, a top bar with the page title and
 * live status, and the five pages in a CardLayout.
 *
 * It also listens to the network once, centrally, to write the activity
 * history and show toast notifications.
 */
public class MainFrame extends JFrame {

    private final NetworkManager network = new NetworkManager();
    private final ActivityManager activity = new ActivityManager();
    private final AppContext ctx;

    private final CardLayout cards = new CardLayout();
    private final JPanel pageHost = new JPanel(cards);
    private final Sidebar sidebar;
    private final JLabel pageTitle = UiKit.label("", Theme.font(Font.BOLD, 23), Theme.TEXT);
    private final JLabel pageSubtitle = UiKit.body("");
    private final StatusBadge serverBadge = new StatusBadge("Server off", Theme.GRAY, true);
    private final StatusBadge connectionBadge = new StatusBadge("Disconnected", Theme.RED, true);

    private final Map<String, String[]> pageInfo = new HashMap<>();
    private String currentPage = "";
    private int unreadReceived = 0;
    private NetworkManager.ConnectionState lastState = NetworkManager.ConnectionState.DISCONNECTED;

    public MainFrame() {
        super("ClipSync – Network Clipboard");
        ctx = new AppContext(this, network, activity);
        ctx.setNavigator(this::showPage);

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1020, 680));
        setSize(1240, 800);
        setLocationRelativeTo(null);
        setIconImages(Icons.appIcons());
        // FlatLaf only: dark title bar on Windows (ignored by other look-and-feels)
        getRootPane().putClientProperty("JRootPane.titleBarBackground", Theme.SIDEBAR);
        getRootPane().putClientProperty("JRootPane.titleBarForeground", Theme.TEXT);

        pageInfo.put(AppContext.DASHBOARD, new String[] {"Dashboard",
                "Overview of this device, your connection and recent clipboard activity"});
        pageInfo.put(AppContext.SEND, new String[] {"Send Clipboard",
                "Compose text or read your clipboard, then send it over TCP"});
        pageInfo.put(AppContext.RECEIVE, new String[] {"Receive Clipboard",
                "Text received from the connected device"});
        pageInfo.put(AppContext.CONNECTION, new String[] {"Network Connection",
                "Host a server or connect to another computer on your LAN"});
        pageInfo.put(AppContext.ACTIVITY, new String[] {"Recent Activity",
                "Messages and connection events from this session (kept in memory only)"});

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        sidebar = new Sidebar(ctx);
        root.add(sidebar, BorderLayout.WEST);

        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(Theme.BG);
        main.add(buildTopBar(), BorderLayout.NORTH);
        pageHost.setOpaque(false);
        pageHost.add(new DashboardPanel(ctx), AppContext.DASHBOARD);
        pageHost.add(new SendPanel(ctx), AppContext.SEND);
        pageHost.add(new ReceivePanel(ctx), AppContext.RECEIVE);
        pageHost.add(new ConnectionPanel(ctx), AppContext.CONNECTION);
        pageHost.add(new ActivityPanel(ctx), AppContext.ACTIVITY);
        main.add(pageHost, BorderLayout.CENTER);
        root.add(main, BorderLayout.CENTER);
        setContentPane(root);

        network.addListener(new CentralListener());
        installShortcuts();
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApplication();
            }
        });

        activity.logEvent(ActivityManager.Status.INFO, "ClipSync started",
                "This device: " + network.getDeviceName() + " · " + network.getPrimaryAddress());
        updateBadges();
        showPage(AppContext.DASHBOARD);
        root.setFocusable(true);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                root.requestFocusInWindow(); // no button looks "focused" at start-up
            }
        });
    }

    public AppContext getContext() {
        return ctx;
    }

    private JComponent buildTopBar() {
        JPanel bar = UiKit.transparent(new BorderLayout());
        bar.setBorder(new EmptyBorder(26, 28, 20, 28));
        JPanel titles = UiKit.transparent(new GridLayout(2, 1, 0, 4));
        titles.add(pageTitle);
        titles.add(pageSubtitle);
        bar.add(titles, BorderLayout.CENTER);
        serverBadge.setToolTipText("TCP server state on this computer");
        connectionBadge.setToolTipText("Connection to the other computer");
        bar.add(UiKit.centerV(UiKit.hbox(10, serverBadge, connectionBadge)), BorderLayout.EAST);
        return bar;
    }

    /** Switches to another page. */
    public void showPage(String id) {
        currentPage = id;
        cards.show(pageHost, id);
        String[] info = pageInfo.get(id);
        pageTitle.setText(info[0]);
        pageSubtitle.setText(info[1]);
        sidebar.setSelected(id);
        if (AppContext.RECEIVE.equals(id)) {
            unreadReceived = 0;
            sidebar.setBadge(AppContext.RECEIVE, 0);
        }
    }

    private void updateBadges() {
        if (network.isServerRunning()) {
            serverBadge.setStatus("Server :" + network.getServerPort(), Theme.GREEN, false);
        } else {
            serverBadge.setStatus("Server off", Theme.GRAY, false);
        }
        switch (network.getState()) {
            case CONNECTED:
                connectionBadge.setStatus("Connected · " + network.getPeerName(), Theme.GREEN, false);
                break;
            case CONNECTING:
                connectionBadge.setStatus("Connecting…", Theme.YELLOW, true);
                break;
            default:
                connectionBadge.setStatus("Disconnected", Theme.RED, false);
                break;
        }
    }

    /** Ctrl+1 … Ctrl+5 switch pages. */
    private void installShortcuts() {
        String[] ids = {AppContext.DASHBOARD, AppContext.SEND, AppContext.RECEIVE,
                AppContext.CONNECTION, AppContext.ACTIVITY};
        JComponent rootPane = getRootPane();
        for (int i = 0; i < ids.length; i++) {
            final String id = ids[i];
            String key = "page-" + id;
            rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                    .put(KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, InputEvent.CTRL_DOWN_MASK), key);
            rootPane.getActionMap().put(key, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    showPage(id);
                }
            });
        }
    }

    private void exitApplication() {
        if (network.getState() == NetworkManager.ConnectionState.CONNECTED) {
            boolean ok = Dialogs.confirm(this, "Close ClipSync?",
                    "You are connected to " + network.getPeerLabel()
                            + ". Closing the app will end the connection.", "Close", true);
            if (!ok) {
                return;
            }
        }
        network.shutdown();
        dispose();
        System.exit(0);
    }

    /** One place that turns network events into activity entries and toasts. */
    private class CentralListener implements NetworkManager.Listener {

        @Override
        public void onServerStateChanged(boolean running, int port) {
            updateBadges();
            if (running) {
                activity.logEvent(ActivityManager.Status.INFO, "Server started",
                        "Listening for connections on TCP port " + port);
                ctx.toast(Toast.Type.SUCCESS, "Server started",
                        "Other computers can now connect to " + network.getPrimaryAddress() + " : " + port + ".");
            } else {
                activity.logEvent(ActivityManager.Status.INFO, "Server stopped",
                        "No longer accepting new connections on port " + port);
                ctx.toast(Toast.Type.INFO, "Server stopped", "New connections will not be accepted.");
            }
        }

        @Override
        public void onConnectionStateChanged(NetworkManager.ConnectionState state, String peer) {
            updateBadges();
            if (state == NetworkManager.ConnectionState.CONNECTED
                    && lastState != NetworkManager.ConnectionState.CONNECTED) {
                activity.logEvent(ActivityManager.Status.CONNECTED, "Connected", "TCP connection with " + peer);
                ctx.toast(Toast.Type.SUCCESS, "Connected", "You can now send and receive text with " + peer + ".");
            }
            lastState = state;
        }

        @Override
        public void onTextReceived(String text, String sender) {
            ctx.setLatestReceived(text, sender);
            activity.logReceived(text, sender);
            if (!AppContext.RECEIVE.equals(currentPage)) {
                unreadReceived++;
                sidebar.setBadge(AppContext.RECEIVE, unreadReceived);
                ctx.toast(Toast.Type.INFO, "New text received",
                        String.format("%,d characters from %s. Click to view.", text.length(), sender),
                        () -> showPage(AppContext.RECEIVE));
            }
        }

        @Override
        public void onDisconnected(String peer, boolean byUser, String reason) {
            activity.logEvent(ActivityManager.Status.DISCONNECTED, "Disconnected", reason);
            ctx.toast(byUser ? Toast.Type.INFO : Toast.Type.WARNING, "Disconnected", reason);
        }

        @Override
        public void onError(String title, String message) {
            activity.logEvent(ActivityManager.Status.FAILED, title, message);
            ctx.toast(Toast.Type.ERROR, title, message);
        }
    }
}
