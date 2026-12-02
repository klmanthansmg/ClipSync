import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * The TCP client side of ClipSync.
 *
 * The client creates a Socket and connects it to the server's IP address and port.
 * When connect() returns, the TCP three-way handshake has completed and the socket
 * is ready to send and receive data.
 */
public final class Client {

    private Client() { }

    /**
     * Connects to a ClipSync server.
     *
     * @param host      IP address (for example 192.168.1.10) or host name of the server
     * @param port      TCP port the server is listening on (default 5000)
     * @param timeoutMs give up if the server does not answer within this time
     */
    public static Socket connect(String host, int port, int timeoutMs) throws IOException {
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            socket.setTcpNoDelay(true); // send small messages immediately (no Nagle delay)
            return socket;
        } catch (IOException e) {
            socket.close();
            throw e;
        }
    }
}
