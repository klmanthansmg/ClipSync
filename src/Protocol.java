import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.ProtocolException;
import java.nio.charset.StandardCharsets;

/**
 * Protocol = the small set of rules both ClipSync computers follow on the TCP socket.
 *
 * TCP gives us a reliable, ordered STREAM of bytes, but it does not know where one
 * message ends and the next one begins. If we simply wrote "hello" and then "world",
 * the receiver could read "hellowor" + "ld". To solve this, every message is sent as
 * a "frame" with a fixed-size header (length-prefix framing):
 *
 *   +-------------+-------------------+------------------------------+
 *   | type 1 byte | length 4 bytes    | payload = UTF-8 text bytes   |
 *   +-------------+-------------------+------------------------------+
 *
 * The receiver reads the 1-byte type, then the 4-byte length, and then reads exactly
 * "length" bytes. That way many messages can travel safely on one connection.
 */
public final class Protocol {

    /** First message after connecting. Payload = the sender's device name. */
    public static final byte HELLO = 1;
    /** Clipboard text. Payload = the text. */
    public static final byte TEXT = 2;
    /** Sent by a server that already has a client. Payload = the server's device name. */
    public static final byte BUSY = 3;

    /** Largest payload we accept (5 MB). Protects against corrupt or hostile lengths. */
    public static final int MAX_MESSAGE_BYTES = 5 * 1024 * 1024;

    private Protocol() { }

    /** One decoded message. */
    public static final class Frame {
        public final byte type;
        public final String text;

        Frame(byte type, String text) {
            this.type = type;
            this.text = text;
        }
    }

    /** Writes one frame and flushes it so it is sent immediately. */
    public static void writeFrame(DataOutputStream out, byte type, String text) throws IOException {
        byte[] payload = text.getBytes(StandardCharsets.UTF_8);
        if (payload.length > MAX_MESSAGE_BYTES) {
            throw new IOException("Message is larger than 5 MB.");
        }
        out.writeByte(type);           // 1 byte  : message type
        out.writeInt(payload.length);  // 4 bytes : payload length
        out.write(payload);            // n bytes : the text itself
        out.flush();
    }

    /**
     * Reads one frame. Blocks until a full frame has arrived.
     *
     * @return the frame, or null if the other side closed the connection normally.
     */
    public static Frame readFrame(DataInputStream in) throws IOException {
        int type = in.read();          // -1 means the stream ended (peer closed the socket)
        if (type == -1) {
            return null;
        }
        int length;
        try {
            length = in.readInt();
        } catch (EOFException e) {
            throw new ProtocolException("Connection closed in the middle of a message.");
        }
        if (length < 0 || length > MAX_MESSAGE_BYTES) {
            throw new ProtocolException("Invalid message length: " + length);
        }
        byte[] payload = new byte[length];
        in.readFully(payload);         // keeps reading until all bytes have arrived
        return new Frame((byte) type, new String(payload, StandardCharsets.UTF_8));
    }

    /** Number of bytes the text will use on the network. */
    public static int utf8Length(String text) {
        return text.getBytes(StandardCharsets.UTF_8).length;
    }
}
