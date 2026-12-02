import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;

/**
 * The TCP server side of ClipSync.
 *
 * A ServerSocket "listens" on a port (default 5000). Every time another computer
 * connects, accept() returns a new Socket for that client, and we hand it to the
 * NetworkManager. The accept loop runs on a background thread so the GUI never freezes.
 */
public class Server {

    /** Called (on the accept thread) whenever a client connects. */
    public interface ClientHandler {
        void onClientConnected(Socket socket);
    }

    private final int port;
    private final ExecutorService executor;
    private final ClientHandler handler;
    private ServerSocket serverSocket;
    private volatile boolean running = false;

    public Server(int port, ExecutorService executor, ClientHandler handler) {
        this.port = port;
        this.executor = executor;
        this.handler = handler;
    }

    /**
     * Opens the port and starts accepting connections.
     * Throws an exception if the port is already used by another program.
     */
    public void start() throws IOException {
        serverSocket = new ServerSocket(port); // listens on all network interfaces
        running = true;
        executor.submit(this::acceptLoop);
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket client = serverSocket.accept(); // waits here until someone connects
                handler.onClientConnected(client);
            } catch (IOException e) {
                if (!running) {
                    break; // stop() closed the ServerSocket, so accept() was interrupted
                }
                pause(); // a temporary error: wait a moment and keep listening
            }
        }
    }

    /** Stops listening. Connections that are already open are not affected. */
    public void stop() {
        running = false;
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
            // already closed
        }
    }

    public boolean isRunning() {
        return running;
    }

    public int getPort() {
        return port;
    }

    private static void pause() {
        try {
            Thread.sleep(200);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
