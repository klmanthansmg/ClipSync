import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * One open TCP connection to the other computer.
 *
 * It does not matter who connected to whom: once the socket is open, both sides
 * use a PeerConnection in exactly the same way. A background thread keeps reading
 * frames, and send() can be called at any time to write a frame.
 */
public class PeerConnection {

    /** Receives events from this connection (called on the background reader thread). */
    public interface Handler {
        void onFrame(PeerConnection connection, Protocol.Frame frame);

        void onClosed(PeerConnection connection, boolean closedByUser, IOException cause);
    }

    private final Socket socket;
    private final DataInputStream in;
    private final DataOutputStream out;
    private final Handler handler;
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private volatile boolean closedByUser = false;

    public PeerConnection(Socket socket, Handler handler) throws IOException {
        this.socket = socket;
        this.handler = handler;
        // Wrap the raw socket streams so we can read/write ints and byte arrays easily.
        this.in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
        this.out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
    }

    /** Reads a single frame right now (used for the HELLO handshake before start()). */
    public Protocol.Frame readFrame() throws IOException {
        return Protocol.readFrame(in);
    }

    /** Starts the background thread that keeps receiving messages. */
    public void start(ExecutorService executor) {
        executor.submit(this::readLoop);
    }

    private void readLoop() {
        IOException cause = null;
        try {
            while (true) {
                Protocol.Frame frame = Protocol.readFrame(in); // blocks until a message arrives
                if (frame == null) {
                    break;                                     // peer closed the connection
                }
                handler.onFrame(this, frame);
            }
        } catch (IOException e) {
            cause = e;                                         // network error or socket closed
        } finally {
            close(false);
            handler.onClosed(this, closedByUser, closedByUser ? null : cause);
        }
    }

    /**
     * Sends one frame. "synchronized" makes sure two threads never mix their bytes
     * together on the same socket.
     */
    public void send(byte type, String text) throws IOException {
        synchronized (out) {
            Protocol.writeFrame(out, type, text);
        }
    }

    /** Closes the socket. Safe to call more than once. */
    public void close(boolean byUser) {
        if (byUser) {
            closedByUser = true;
        }
        if (closed.compareAndSet(false, true)) {
            try {
                socket.close(); // also wakes up the reader thread, which then exits
            } catch (IOException ignored) {
                // nothing useful to do here
            }
        }
    }

    public String getRemoteAddress() {
        return socket.getInetAddress().getHostAddress();
    }

    public void setReadTimeout(int millis) throws IOException {
        socket.setSoTimeout(millis);
    }
}
