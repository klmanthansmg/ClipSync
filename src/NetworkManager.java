import java.io.IOException;
import java.net.BindException;
import java.net.ConnectException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.NoRouteToHostException;
import java.net.ProtocolException;
import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import javax.swing.SwingUtilities;

/**
 * NetworkManager is the bridge between the GUI and the sockets.
 *
 * - It starts/stops the Server and makes Client connections.
 * - It keeps the single active PeerConnection (ClipSync connects two computers).
 * - It runs every blocking network call on a background thread (ExecutorService),
 *   and reports results to the GUI on the Swing Event Dispatch Thread (EDT),
 *   so the window never freezes.
 *
 * Connection handshake (both sides send HELLO with their device name):
 *
 *   Client                          Server
 *     | ---- TCP connect -----------> |   (accept)
 *     | <--- HELLO "Computer-A" ----- |   (or BUSY if it already has a client)
 *     | ---- HELLO "Computer-B" ----> |
 *     | <=== TEXT frames both ways ==> |
 */
public class NetworkManager {

    public enum ConnectionState { DISCONNECTED, CONNECTING, CONNECTED }

    /** GUI classes implement only the methods they need. All calls happen on the EDT. */
    public interface Listener {
        default void onServerStateChanged(boolean running, int port) { }

        default void onConnectionStateChanged(ConnectionState state, String peer) { }

        default void onTextReceived(String text, String sender) { }

        default void onDisconnected(String peer, boolean byUser, String reason) { }

        default void onError(String title, String message) { }
    }

    /** Result of sendText(), delivered on the EDT. */
    public interface SendCallback {
        void done(boolean success, String error);
    }

    public static final int DEFAULT_PORT = 5000;
    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int HANDSHAKE_TIMEOUT_MS = 5000;

    /** Background threads for accepting, connecting, reading and sending. */
    private final ExecutorService executor = Executors.newCachedThreadPool(runnable -> {
        Thread t = new Thread(runnable, "ClipSync-Network");
        t.setDaemon(true); // do not keep the JVM alive when the window closes
        return t;
    });

    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private final String deviceName = detectDeviceName();
    private volatile List<String> localAddresses = findLocalIPv4Addresses();

    // Shared state. Changed only inside synchronized blocks.
    private Server server;
    private PeerConnection connection;
    private volatile ConnectionState state = ConnectionState.DISCONNECTED;
    private volatile String peerName = "";
    private volatile String peerAddress = "";
    private volatile int serverPort = DEFAULT_PORT;

    // =====================================================================
    // Server
    // =====================================================================

    /** Starts the TCP server on the given port (in the background). */
    public void startServer(int port) {
        executor.submit(() -> {
            synchronized (this) {
                if (server != null && server.isRunning()) {
                    return;
                }
            }
            Server newServer = new Server(port, executor, this::handleIncomingClient);
            try {
                newServer.start();
                synchronized (this) {
                    server = newServer;
                    serverPort = port;
                }
                fireServerState(true, port);
            } catch (IOException e) {
                fireError("Could not start server", friendlyMessage(e, "this computer", port));
            }
        });
    }

    /** Stops listening for new clients. An existing connection stays open. */
    public void stopServer() {
        executor.submit(() -> {
            Server old;
            synchronized (this) {
                old = server;
                server = null;
            }
            if (old != null) {
                old.stop();
                fireServerState(false, old.getPort());
            }
        });
    }

    /** Runs on the server's accept thread whenever a client connects. */
    private void handleIncomingClient(Socket socket) {
        PeerConnection conn;
        try {
            socket.setTcpNoDelay(true);
            conn = new PeerConnection(socket, connectionHandler);
        } catch (IOException e) {
            closeQuietly(socket);
            return;
        }
        String address = conn.getRemoteAddress();
        if (attach(conn, false, null)) {
            sendHello(conn);
        } else {
            // We already have a peer: politely refuse this one.
            try {
                conn.send(Protocol.BUSY, deviceName);
            } catch (IOException ignored) {
                // the client will see the socket close anyway
            }
            conn.close(false);
            fireError("Connection refused",
                    address + " tried to connect, but ClipSync is already connected to another device.");
        }
    }

    // =====================================================================
    // Client
    // =====================================================================

    /** Connects to another ClipSync server (in the background). */
    public void connect(String host, int port) {
        synchronized (this) {
            if (state != ConnectionState.DISCONNECTED) {
                fireError("Already connected", "Disconnect from the current device first.");
                return;
            }
            state = ConnectionState.CONNECTING;
            peerName = host;
            peerAddress = host;
        }
        fireConnectionState();

        executor.submit(() -> {
            PeerConnection conn = null;
            try {
                Socket socket = Client.connect(host, port, CONNECT_TIMEOUT_MS);
                conn = new PeerConnection(socket, connectionHandler);

                // Handshake: the server must answer with HELLO (or BUSY) first.
                conn.setReadTimeout(HANDSHAKE_TIMEOUT_MS);
                Protocol.Frame first = conn.readFrame();
                conn.setReadTimeout(0); // 0 = wait forever for later messages

                if (first == null) {
                    throw new ProtocolException("The server closed the connection.");
                }
                if (first.type == Protocol.BUSY) {
                    conn.close(false);
                    failConnecting("Device busy",
                            nameOr(first.text, host) + " is already connected to another device.");
                    return;
                }
                if (first.type != Protocol.HELLO) {
                    throw new ProtocolException("The other program does not speak the ClipSync protocol.");
                }
                if (!attach(conn, true, first.text)) {
                    conn.close(true); // the user pressed Cancel while we were connecting
                    return;
                }
                sendHello(conn);
            } catch (SocketTimeoutException e) {
                if (conn != null) {
                    conn.close(false);
                    failConnecting("Connection failed", "Connected to " + host + ":" + port
                            + " but got no ClipSync reply. Is ClipSync's server running on that port?");
                } else {
                    failConnecting("Connection failed", friendlyMessage(e, host, port));
                }
            } catch (IOException e) {
                if (conn != null) {
                    conn.close(false);
                }
                failConnecting("Connection failed", friendlyMessage(e, host, port));
            }
        });
    }

    /** Called when an outgoing connection attempt fails. */
    private void failConnecting(String title, String message) {
        boolean wasConnecting;
        synchronized (this) {
            wasConnecting = (state == ConnectionState.CONNECTING && connection == null);
            if (wasConnecting) {
                state = ConnectionState.DISCONNECTED;
            }
        }
        if (wasConnecting) { // if the user already cancelled, stay quiet
            fireConnectionState();
            fireError(title, message);
        }
    }

    // =====================================================================
    // Shared connection handling
    // =====================================================================

    /** Makes conn the active connection. Returns false if we are busy. */
    private boolean attach(PeerConnection conn, boolean outgoing, String name) {
        synchronized (this) {
            if (connection != null) {
                return false;
            }
            if (outgoing ? state != ConnectionState.CONNECTING : state != ConnectionState.DISCONNECTED) {
                return false;
            }
            connection = conn;
            state = ConnectionState.CONNECTED;
            peerAddress = conn.getRemoteAddress();
            peerName = nameOr(name, peerAddress);
        }
        fireConnectionState();     // tell the GUI first...
        conn.start(executor);      // ...then start receiving messages
        return true;
    }

    private void sendHello(PeerConnection conn) {
        try {
            conn.send(Protocol.HELLO, deviceName);
        } catch (IOException e) {
            conn.close(false);
        }
    }

    /** Receives events from the active PeerConnection (on its reader thread). */
    private final PeerConnection.Handler connectionHandler = new PeerConnection.Handler() {
        @Override
        public void onFrame(PeerConnection conn, Protocol.Frame frame) {
            if (frame.type == Protocol.HELLO) {
                peerName = nameOr(frame.text, peerAddress); // now we know the device name
                fireConnectionState();
            } else if (frame.type == Protocol.TEXT) {
                final String text = frame.text;
                final String sender = getPeerLabel();
                ui(() -> {
                    for (Listener l : listeners) {
                        l.onTextReceived(text, sender);
                    }
                });
            }
            // Unknown frame types are ignored, so newer versions stay compatible.
        }

        @Override
        public void onClosed(PeerConnection conn, boolean byUser, IOException cause) {
            String peer;
            synchronized (NetworkManager.this) {
                if (connection != conn) {
                    return; // not the active connection (e.g. a refused client)
                }
                peer = getPeerLabel();
                connection = null;
                state = ConnectionState.DISCONNECTED;
            }
            final String reason;
            if (byUser) {
                reason = "You disconnected from " + peer + ".";
            } else if (cause == null) {
                reason = peer + " closed the connection.";
            } else {
                reason = "Connection to " + peer + " was lost (" + cause.getMessage() + ").";
            }
            fireConnectionState();
            ui(() -> {
                for (Listener l : listeners) {
                    l.onDisconnected(peer, byUser, reason);
                }
            });
        }
    };

    /** Sends text to the connected computer (in the background). */
    public void sendText(String text, SendCallback callback) {
        executor.submit(() -> {
            PeerConnection conn;
            synchronized (this) {
                conn = connection;
            }
            if (conn == null) {
                ui(() -> callback.done(false, "Not connected to any device."));
                return;
            }
            try {
                conn.send(Protocol.TEXT, text);
                ui(() -> callback.done(true, null));
            } catch (IOException e) {
                ui(() -> callback.done(false, "The text could not be sent: " + e.getMessage()));
                conn.close(false); // the connection is broken
            }
        });
    }

    /** Disconnects from the peer, or cancels a connection attempt. */
    public void disconnect() {
        PeerConnection conn;
        boolean cancelled = false;
        synchronized (this) {
            conn = connection;
            if (conn == null && state == ConnectionState.CONNECTING) {
                state = ConnectionState.DISCONNECTED;
                cancelled = true;
            }
        }
        if (conn != null) {
            conn.close(true); // the reader thread will report onDisconnected
        } else if (cancelled) {
            fireConnectionState();
        }
    }

    /** Closes everything. Called when the window is closed. */
    public void shutdown() {
        PeerConnection conn;
        Server srv;
        synchronized (this) {
            conn = connection;
            srv = server;
            connection = null;
            server = null;
        }
        if (conn != null) {
            conn.close(true);
        }
        if (srv != null) {
            srv.stop();
        }
        executor.shutdownNow();
        try {
            executor.awaitTermination(500, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // =====================================================================
    // Getters
    // =====================================================================

    public ConnectionState getState() {
        return state;
    }

    public synchronized boolean isServerRunning() {
        return server != null && server.isRunning();
    }

    public int getServerPort() {
        return serverPort;
    }

    public String getDeviceName() {
        return deviceName;
    }

    /** Short name of the peer, e.g. "LAB-PC-07". */
    public String getPeerName() {
        return peerName;
    }

    /** Name plus address, e.g. "LAB-PC-07 (192.168.1.12)". */
    public String getPeerLabel() {
        String name = peerName;
        String address = peerAddress;
        if (name == null || name.isEmpty() || name.equals(address)) {
            return address;
        }
        return name + " (" + address + ")";
    }

    public List<String> getLocalAddresses() {
        return localAddresses;
    }

    public String getPrimaryAddress() {
        return localAddresses.get(0);
    }

    public void refreshLocalAddresses() {
        localAddresses = findLocalIPv4Addresses();
    }

    public void addListener(Listener listener) {
        listeners.add(listener);
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    /** Runs code on the Swing Event Dispatch Thread. */
    private static void ui(Runnable r) {
        SwingUtilities.invokeLater(r);
    }

    private void fireServerState(boolean running, int port) {
        ui(() -> {
            for (Listener l : listeners) {
                l.onServerStateChanged(running, port);
            }
        });
    }

    private void fireConnectionState() {
        final ConnectionState s = state;
        final String peer = getPeerLabel();
        ui(() -> {
            for (Listener l : listeners) {
                l.onConnectionStateChanged(s, peer);
            }
        });
    }

    private void fireError(String title, String message) {
        ui(() -> {
            for (Listener l : listeners) {
                l.onError(title, message);
            }
        });
    }

    /** Turns Java exceptions into messages a normal user can understand. */
    static String friendlyMessage(IOException e, String host, int port) {
        if (e instanceof BindException) {
            return "Port " + port + " is already in use. Close the other program using it, "
                    + "or choose a different port.";
        }
        if (e instanceof UnknownHostException) {
            return "Could not find \"" + host + "\". Check the IP address.";
        }
        if (e instanceof ConnectException) {
            return "No ClipSync server is running at " + host + ":" + port
                    + ". Start the server on the other computer first, and check the firewall.";
        }
        if (e instanceof SocketTimeoutException) {
            return "Connection to " + host + ":" + port + " timed out. Check the IP address, "
                    + "make sure both computers are on the same network, and allow ClipSync in the firewall.";
        }
        if (e instanceof NoRouteToHostException) {
            return "No route to " + host + ". Make sure both computers are on the same Wi-Fi or LAN.";
        }
        if (e instanceof ProtocolException) {
            return e.getMessage();
        }
        String msg = e.getMessage();
        return (msg == null || msg.isEmpty()) ? "A network error occurred." : msg;
    }

    private static String nameOr(String name, String fallback) {
        return (name == null || name.trim().isEmpty()) ? fallback : name.trim();
    }

    private static void closeQuietly(Socket socket) {
        try {
            socket.close();
        } catch (IOException ignored) {
            // nothing to do
        }
    }

    private static String detectDeviceName() {
        String name = System.getenv("COMPUTERNAME");          // Windows
        if (name == null || name.isEmpty()) {
            name = System.getenv("HOSTNAME");                  // many Linux shells
        }
        if (name == null || name.isEmpty()) {
            try {
                name = InetAddress.getLocalHost().getHostName();
            } catch (IOException ignored) {
                name = null;
            }
        }
        return (name == null || name.isEmpty()) ? "ClipSync Device" : name;
    }

    /**
     * Lists this computer's IPv4 addresses. Real Wi-Fi/Ethernet LAN addresses
     * (192.168.x.x, 10.x.x.x, 172.16-31.x.x) come first; virtual adapters last.
     */
    static List<String> findLocalIPv4Addresses() {
        List<String> preferred = new ArrayList<>();
        List<String> others = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            if (interfaces != null) {
                for (NetworkInterface ni : Collections.list(interfaces)) {
                    if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
                        continue;
                    }
                    String label = (ni.getName() + " " + ni.getDisplayName()).toLowerCase();
                    boolean virtualAdapter = label.contains("virtual") || label.contains("vmware")
                            || label.contains("vbox") || label.contains("docker") || label.contains("hyper-v")
                            || label.contains("vethernet") || label.contains("wsl") || label.contains("loopback");
                    for (InetAddress address : Collections.list(ni.getInetAddresses())) {
                        if (address instanceof Inet4Address && !address.isLinkLocalAddress()) {
                            String ip = address.getHostAddress();
                            if (address.isSiteLocalAddress() && !virtualAdapter) {
                                preferred.add(ip);
                            } else {
                                others.add(ip);
                            }
                        }
                    }
                }
            }
        } catch (SocketException ignored) {
            // fall through to localhost
        }
        preferred.addAll(others);
        if (preferred.isEmpty()) {
            preferred.add("127.0.0.1");
        }
        return Collections.unmodifiableList(preferred);
    }
}
