# ClipSync

**A Modern Java-Based Network Clipboard Sharing Application Using TCP Socket Programming**

ClipSync lets two computers on the same Wi-Fi network or LAN share clipboard text over a direct TCP socket connection. One computer runs the server and the other connects as a client. After that, either side can send text, and the receiver copies it to its own clipboard with one click.

![Dashboard](screenshots/07-dashboard-connected.png)

---

## Contents

1. [Features](#1-features)
2. [Project architecture](#2-project-architecture)
3. [Folder structure](#3-folder-structure)
4. [Requirements and setup](#4-requirements-and-setup)
5. [How to compile and run](#5-how-to-compile-and-run)
6. [Testing guide](#6-testing-guide)
7. [Troubleshooting](#7-troubleshooting)
8. [How the networking works](#8-how-the-networking-works)
9. [Code explanation, file by file](#9-code-explanation-file-by-file)
10. [Verified test results](#10-verified-test-results)
11. [Known limitations](#11-known-limitations)

---

## 1. Features

| Area | What it does |
|---|---|
| **Dashboard** | Welcome banner, live connection status, this device's IP and name, TCP port, message counters, quick Send and Receive cards, recent activity, and the address to share |
| **Send** | Text area with a character, line and size counter. **Read Clipboard**, **Clear** and **Send Text** buttons. Ctrl+Enter sends |
| **Receive** | Shows the latest received text with the sender, time and size. **Copy to Clipboard** and **Clear**. The clipboard is never overwritten automatically |
| **Connection** | Start/Stop the server on any port (default 5000), lists this PC's IP addresses with copy buttons, connects to a server by IP and port, Disconnect (with confirmation) or Cancel while connecting |
| **Activity** | In-memory history of sent and received messages and connection events: time, date, type and status. Up to 100 entries, never saved to disk |
| **Status** | Real network state everywhere: 🟢 Connected · 🟡 Connecting (pulsing) · 🔴 Disconnected |
| **UX** | Toast notifications, friendly error messages, loading spinners on buttons, hover effects, tooltips, empty states, a confirmation dialog when you disconnect or close while connected, and keyboard shortcuts |

**Keyboard shortcuts:** `Ctrl+1` … `Ctrl+5` switch pages · `Ctrl+Enter` sends from the text box · `Enter` in the IP/port fields connects · `Enter`/`Esc` confirm or cancel in dialogs.

---

## 2. Project architecture

ClipSync is a **single application that can act as server, client, or both.** This avoids duplicating a separate ServerGUI and ClientGUI: the same window runs on both computers.

```
                 ┌──────────────────────────── Swing GUI (Event Dispatch Thread) ───────────────────────────┐
                 │  MainFrame ── Sidebar                                                                     │
                 │     └── DashboardPanel · SendPanel · ReceivePanel · ConnectionPanel · ActivityPanel      │
                 │                 │                 ▲                                                       │
                 │   user actions  │                 │ events (invokeLater)                                 │
                 └─────────────────┼─────────────────┼───────────────────────────────────────────────────────┘
                                   ▼                 │
   ClipboardManager ◄──── AppContext ────►  NetworkManager  (ExecutorService = background threads)
   (AWT Clipboard)        ActivityManager      │        │
                          (memory only)        ▼        ▼
                                            Server    Client
                                       (ServerSocket) (Socket.connect)
                                               │        │
                                               └──┬─────┘
                                                  ▼
                                           PeerConnection  ── reader thread
                                                  │
                                              Protocol (length-prefix frames)
                                                  │
                                    ═════════ TCP socket over Wi-Fi / LAN ═════════
                                                  │
                                       ClipSync on the other computer
```

**Layers:**

1. **GUI layer** (`MainFrame`, `Sidebar` and the five panels) shows the data and reacts to clicks. It never touches a socket directly.
2. **Application layer** (`AppContext`, `ActivityManager`, `ClipboardManager`) holds shared state: the latest received text, the history and clipboard access.
3. **Network layer** (`NetworkManager`, `Server`, `Client`, `PeerConnection`, `Protocol`) handles sockets, threads and message framing.

**Threading rule:** every blocking call (`accept()`, `connect()`, `read`, `write`) runs on a background thread from an `ExecutorService`. Results go back to the GUI with `SwingUtilities.invokeLater(...)`, so the window never freezes.

---

## 3. Folder structure

```
ClipSync/
├── src/
│   ├── Main.java              Entry point, look-and-feel setup
│   ├── MainFrame.java         Main window: sidebar, top bar, pages, central event handling
│   ├── Sidebar.java           Navigation menu + live network status card
│   ├── DashboardPanel.java    Dashboard page
│   ├── SendPanel.java         Send Clipboard page
│   ├── ReceivePanel.java      Receive Clipboard page
│   ├── ConnectionPanel.java   Network Connection page (server + client)
│   ├── ActivityPanel.java     Recent Activity page
│   │
│   ├── NetworkManager.java    Coordinates server, client and the active connection
│   ├── Server.java            ServerSocket accept loop
│   ├── Client.java            Socket connect
│   ├── PeerConnection.java    One open TCP connection: reader thread + send()
│   ├── Protocol.java          Message framing: type + length + UTF-8 text
│   │
│   ├── AppContext.java        Shared objects, navigation, send logic, latest received text
│   ├── ClipboardManager.java  Read/write system clipboard (AWT)
│   ├── ActivityManager.java   In-memory activity history
│   │
│   ├── Theme.java             Colours and fonts
│   ├── Icons.java             Vector icons drawn with Java2D (no image files)
│   ├── UiKit.java             Reusable UI helpers: cards, inputs, layouts, scroll bars, empty states
│   ├── RoundedPanel.java      Rounded "card" panel
│   ├── ModernButton.java      Rounded button with hover effect and loading spinner
│   ├── StatusBadge.java       Coloured status pill (Connected / Connecting / Disconnected)
│   ├── Toast.java             Pop-up notifications
│   └── Dialogs.java           Styled confirmation dialog
│
├── lib/
│   ├── flatlaf-3.5.4.jar      FlatLaf look-and-feel (optional)
│   └── FlatLaf-LICENSE.txt    Apache License 2.0
├── screenshots/               Screenshots of the running application
├── ClipSync.jar               Ready-to-run application
├── manifest.txt               JAR manifest (Main-Class, Class-Path)
├── build.bat / build.sh       Compile + build the JAR
├── run.bat   / run.sh         Start the application
└── README.md
```

The project uses Java's default package (no `package` lines), so it compiles with one `javac` command and opens easily in any IDE.

---

## 4. Requirements and setup

### Software

| Item | Version |
|---|---|
| Java JDK | **11 or newer** (17 or 21 LTS recommended). Check with `java -version` and `javac -version` |
| OS | Windows 10/11, macOS or Linux, on both computers |
| FlatLaf (optional) | 3.5.4, already in `lib/` |
| Network | Both computers on the same Wi-Fi, hotspot or wired LAN |

There are no other dependencies: no database, no Spring, no cloud services.

### Installing the JDK (if `javac` is not found)

Download Eclipse Temurin JDK 17 or 21 from <https://adoptium.net>, install it, and **tick "Add to PATH"** in the installer. Open a new terminal and check:

```
javac -version
```

### About FlatLaf

FlatLaf is a modern look-and-feel for Swing. ClipSync loads it **automatically if `lib/flatlaf-3.5.4.jar` is on the classpath** (see `Main.installLookAndFeel()`). It is optional: every card, button, badge and icon is painted by ClipSync itself, so the app looks almost the same without it. FlatLaf mainly improves tooltips, the text cursor and the dark title bar on Windows.

The `lib/flatlaf-3.5.4.jar` in this folder was compiled from FlatLaf's official 3.5.4 source code. If your faculty prefers the official binary, download the same version from Maven Central and replace the file:

- Direct download: <https://repo1.maven.org/maven2/com/formdev/flatlaf/3.5.4/flatlaf-3.5.4.jar>
- Maven: `com.formdev:flatlaf:3.5.4`
- Gradle: `implementation 'com.formdev:flatlaf:3.5.4'`

If you use a different version, update the file name in `manifest.txt`.

---

## 5. How to compile and run

### Option A: run the ready-made JAR (fastest)

Keep `ClipSync.jar` and the `lib` folder together.

- **Windows:** double-click `run.bat`, or open a terminal in the folder and type `java -jar ClipSync.jar`
- **macOS / Linux:** `./run.sh` or `java -jar ClipSync.jar`

### Option B: build it yourself with the scripts

- **Windows:** double-click `build.bat`, then `run.bat`
- **macOS / Linux:** `./build.sh`, then `./run.sh`

### Option C: manual commands (good for showing in the viva)

Windows (Command Prompt, inside the `ClipSync` folder):

```bat
mkdir out
javac --release 11 -encoding UTF-8 -d out -cp "lib/*" src\*.java
java -cp "out;lib/*" Main
```

macOS / Linux:

```bash
mkdir -p out
javac --release 11 -encoding UTF-8 -d out -cp "lib/*" src/*.java
java -cp "out:lib/*" Main
```

> Windows separates classpath entries with `;`, and macOS and Linux use `:`.
> To run **without FlatLaf**, leave out `lib/*`: `java -cp out Main`

### Option D: in an IDE

| IDE | Steps |
|---|---|
| **IntelliJ IDEA** | File → New → Project from Existing Sources → select `ClipSync`. Mark `src` as *Sources Root*. File → Project Structure → Modules → Dependencies → **+** → JARs → `lib/flatlaf-3.5.4.jar`. Run `Main` |
| **Eclipse** | File → New → Java Project → untick *default location* → choose `ClipSync`. Right-click the project → Build Path → Add External Archives → `lib/flatlaf-3.5.4.jar`. Run `Main.java` |
| **NetBeans** | File → New Project → Java with Ant → *Java Project with Existing Sources* → add `src`. Project Properties → Libraries → Add JAR → `lib/flatlaf-3.5.4.jar`. Run |
| **VS Code** | Install *Extension Pack for Java*, open the `ClipSync` folder, add `lib/**/*.jar` under *Java Projects → Referenced Libraries*, then click **Run** above `main` in `Main.java` |

---

## 6. Testing guide

### 6.1 One computer (localhost)

1. Start ClipSync **twice** (run `run.bat` twice, or `java -jar ClipSync.jar` in two terminals).
2. **Window 1:** open **Connection**, keep port `5000` and click **Start Server**. The badge turns green: *Listening*.
3. **Window 2:** open **Connection**, enter `127.0.0.1` and port `5000`, then click **Connect**. Both windows turn green: *Connected*.
4. **Window 2:** open **Send**, type some text and click **Send Text**. A *Sent successfully* toast appears.
5. **Window 1:** a *New text received* toast appears and the sidebar's **Receive** item shows a badge. Open **Receive** to see the text, the sender and the time.

> Only one window per computer can run the server on port 5000. If you start a second server on the same port, ClipSync shows *"Port 5000 is already in use"*. That is expected.

### 6.2 Two computers on the same Wi-Fi

**Connect both computers to the same network.** Use the same Wi-Fi name (SSID) on both. If you're unsure, turn on a **mobile hotspot** on your phone and connect both laptops to it. This is the most reliable option in a college lab.

**Computer A (server):**

1. Open ClipSync → **Connection** → **Start Server** (port 5000).
2. On Windows, a firewall prompt usually appears the first time. Tick **Private networks** and click **Allow access**.
3. Note the IP address marked **Recommended** under *Your IP addresses*, for example `192.168.1.10`. The Dashboard's *Quick connection* card shows it too.

**Computer B (client):**

4. Open ClipSync → **Connection** → enter Computer A's IP and port `5000` → **Connect**.
5. Both computers show 🟢 **Connected**, with each other's computer name.

### 6.3 Finding the local IP address manually

ClipSync shows it automatically, but you can also check it yourself:

| OS | Command | Look for |
|---|---|---|
| Windows | `ipconfig` | *Wireless LAN adapter Wi-Fi → IPv4 Address*, for example `192.168.1.10` |
| macOS | `ipconfig getifaddr en0` | the printed address |
| Linux | `hostname -I` or `ip addr` | the `192.168.x.x` / `10.x.x.x` address |

Check that the two computers can reach each other: on Computer B, run `ping 192.168.1.10`. Some networks block ping even when ClipSync works, so a failed ping is a hint, not proof.

### 6.4 Testing message transmission

| Test | Steps | Expected result |
|---|---|---|
| Simple message | B sends `Hello from B` | A gets a toast and the text appears on its **Receive** page |
| Multiple messages | Send 3–4 messages one after another | All arrive in order. **Activity** lists each one |
| Reply direction | A sends text back to B | B receives it: one connection works both ways |
| Unicode | Send `नमस्ते ✓ 😀 ₹500` | Arrives unchanged (UTF-8) |
| Multi-line / large | Paste a long paragraph or code | Arrives with its line breaks. The counter shows the size |
| Empty message | Clear the box and click **Send Text** | *Nothing to send* warning, nothing is sent |
| Not connected | Disconnect, then click **Send Text** | *Not connected* warning. Clicking it opens Connection |

### 6.5 Testing clipboard operations

1. On B, copy some text in Notepad or a browser (`Ctrl+C`).
2. In ClipSync on B, open **Send** → **Read Clipboard**. The text appears in the box. Or use the Dashboard's **Send My Clipboard** button to read and send in one step.
3. Send it. On A, open **Receive**. Check that A's clipboard has **not** changed yet: paste into Notepad.
4. Click **Copy to Clipboard** on A. The button briefly shows *Copied*. Paste (`Ctrl+V`) into Notepad: it's the received text.
5. Copy an image (not text) and click **Read Clipboard**. You get a friendly *No text on the clipboard* message.

### 6.6 Testing disconnection and reconnection

| Test | Expected result |
|---|---|
| Click **Disconnect** on B | Confirmation dialog appears. After confirming, both sides turn 🔴 and A shows *"… closed the connection"* |
| Click **Connect** again on B | Reconnects; messages work again |
| Close B's window while connected | B asks for confirmation. A shows the disconnect toast |
| **Stop Server** on A while connected | The current connection **stays open**; only *new* connections are refused |
| Connect to a wrong IP or port | Red error toast explaining what to check; status returns to Disconnected |
| Click **Cancel** while it's still *Connecting…* | The attempt is cancelled |
| A third computer connects while A is already connected | The third computer gets *"Device busy"*. A shows *Connection refused* |
| Close or kill ClipSync on one side | The OS closes the socket, and the other side immediately shows *Disconnected* |
| Turn off Wi-Fi on one side while connected | TCP keeps retrying for a while, so the status may stay *Connected* until TCP gives up. Then it shows *Connection lost*. Reconnect when the network is back |

---

## 7. Troubleshooting

| Problem | Cause and fix |
|---|---|
| `'javac' is not recognized` | The JDK isn't installed or isn't on PATH. Install Temurin JDK and tick *Add to PATH* (see §4) |
| `UnsupportedClassVersionError` | Your Java is older than 11. Install JDK 17/21 |
| **"No ClipSync server is running at …"** | The server isn't started on A, the port is wrong, or the firewall is rejecting the connection |
| **"Connection timed out"** | Usually the **firewall on Computer A**, a wrong IP, or the two computers are on different networks |
| Firewall (Windows) | Windows Security → Firewall & network protection → *Allow an app through firewall* → *Change settings* → find **Java(TM) Platform SE binary** / **OpenJDK Platform binary** → tick **Private**. Also make sure the Wi-Fi network is set to *Private*, not *Public* |
| Firewall (temporary test only) | For testing only, turn the firewall off for Private networks on A. Turn it back on afterwards |
| Firewall (macOS) | System Settings → Network → Firewall → Options → allow incoming connections for `java` |
| Firewall (Linux, ufw) | `sudo ufw allow 5000/tcp` |
| College / public Wi-Fi blocks it | Many campus networks use **client isolation**, which blocks laptop-to-laptop traffic. Use a **phone hotspot** instead |
| **"Port 5000 is already in use"** | Another program (or another ClipSync window) is using it. Close it, or pick another port (e.g. `6000`) on **both** sides. On macOS, AirPlay Receiver may use port 5000: turn it off or use another port |
| Wrong IP shown | If you have VirtualBox, VMware or VPN adapters, use the address that matches your Wi-Fi (`ipconfig`). Click the ↻ refresh button after switching networks |
| `ping` works but ClipSync doesn't | Almost always the firewall on the server computer |
| Looks plain / no FlatLaf | Run with `lib/*` on the classpath, or keep `lib/` next to `ClipSync.jar` |

---

## 8. How the networking works

### 8.1 TCP in this project

- **Transport protocol:** TCP. It is connection-oriented, reliable, delivers bytes in order and checks for errors, so a clipboard text arrives complete and unchanged.
- **Port:** 5000 by default (configurable from 1024 to 65535).
- **Server:** `new ServerSocket(5000)` listens on all network interfaces, and `accept()` waits for a client.
- **Client:** `new Socket()` + `connect(new InetSocketAddress(ip, 5000), 5000 ms)` performs the TCP **three-way handshake** (SYN → SYN-ACK → ACK).
- **Streams:** `DataInputStream` / `DataOutputStream` wrapped around the socket streams (buffered).
- **Bidirectional:** once connected, the single socket carries data both ways (full-duplex). Either side can send.

### 8.2 Message framing (why it matters)

TCP is a **byte stream**: it does not preserve message boundaries. If two messages are sent quickly, the receiver could read them glued together or split. ClipSync solves this with **length-prefix framing** (`Protocol.java`):

```
┌──────────────┬─────────────────────┬──────────────────────────────┐
│ type (1 byte)│ length (4 bytes int)│ payload (length bytes, UTF-8)│
└──────────────┴─────────────────────┴──────────────────────────────┘
```

The receiver reads 1 byte (type), then 4 bytes (length), then `readFully()` exactly *length* bytes. Many messages can safely share one connection, and lengths over 5 MB are rejected.

| Type | Value | Payload | Purpose |
|---|---|---|---|
| `HELLO` | 1 | device name | First message from each side, so the other can display "LAB-PC-07" |
| `TEXT` | 2 | clipboard text | The actual data |
| `BUSY` | 3 | server name | The server already has a client, so this one is refused |

### 8.3 Connection sequence

```
Computer B (client)                         Computer A (server)
        │                                          │  ServerSocket.accept()  (waiting)
        │ ── TCP SYN / SYN-ACK / ACK ────────────► │
        │                                          │  accept() returns a Socket
        │ ◄────────────── HELLO "LAB-PC-A" ─────── │  (or BUSY, then close)
        │ ─────────────── HELLO "LAB-PC-B" ──────► │
        │        both sides now show "Connected"   │
        │ ─────────────── TEXT "meeting notes…" ─► │  → Receive page + toast
        │ ◄────────────── TEXT "got it!" ───────── │
        │ ── close() / FIN ──────────────────────► │  read() returns -1 → "closed the connection"
```

### 8.4 Threads

| Thread | Created by | What it does |
|---|---|---|
| Swing EDT | Java | Draws the window and handles clicks. **Never blocked** |
| Accept thread | `Server.start()` | Loops on `serverSocket.accept()` |
| Connect task | `NetworkManager.connect()` | `socket.connect()` with a 5-second timeout, then the HELLO handshake |
| Reader thread | `PeerConnection.start()` | Loops on `Protocol.readFrame()` and reports each message |
| Send task | `NetworkManager.sendText()` | Writes one frame (synchronized, so frames never mix) |

All of these come from one `ExecutorService` (`Executors.newCachedThreadPool`) using daemon threads. GUI updates are always posted with `SwingUtilities.invokeLater`.

---

## 9. Code explanation, file by file

### Networking

**`Protocol.java`** defines the three message types and the 5 MB limit. `writeFrame()` writes type + length + bytes and flushes. `readFrame()` reads them back, returns `null` on a clean end-of-stream (the peer closed the socket), and throws on an invalid length. This is the key file for explaining framing.

**`Server.java`** wraps `ServerSocket`. `start()` binds the port: it throws `BindException` if the port is used, and that becomes a friendly message. It then submits `acceptLoop()` to the executor. `stop()` closes the `ServerSocket`, which makes `accept()` throw so the loop exits cleanly.

**`Client.java`** has a single static method, `connect(host, port, timeout)`. It creates a `Socket`, connects with a timeout, and turns on `TCP_NODELAY` so small messages go out immediately.

**`PeerConnection.java`** represents one open connection, whichever side opened it. It holds the socket and its data streams. `start()` launches the reader loop. `send()` is `synchronized` on the output stream. `close(byUser)` is safe to call twice (it uses an `AtomicBoolean`) and records whether the user closed the connection, so the GUI can say *"You disconnected"* or *"Peer closed the connection"*.

**`NetworkManager.java`** is the heart of the networking:
- Holds the state `DISCONNECTED / CONNECTING / CONNECTED`, the optional `Server`, and the single active `PeerConnection`.
- `startServer` / `stopServer` / `connect` / `disconnect` / `sendText` all run on the executor.
- `handleIncomingClient()` accepts the first client (and sends `HELLO`), or replies `BUSY` to any other.
- `connect()` performs the handshake. It waits up to 5 s for the server's `HELLO`, which also detects "this port is not ClipSync".
- `attach()` is the single `synchronized` place where a connection becomes active, which prevents race conditions.
- `friendlyMessage()` converts `ConnectException`, `SocketTimeoutException`, `UnknownHostException`, `BindException` and `NoRouteToHostException` into plain-English advice.
- `findLocalIPv4Addresses()` lists the IPv4 addresses using `NetworkInterface`, with real Wi-Fi/LAN addresses first and VirtualBox, VMware, Docker and other virtual adapters last.
- The `Listener` interface (with `default` methods) delivers every event on the EDT.

### Application logic

**`ClipboardManager.java`** reads and writes text with `Toolkit.getDefaultToolkit().getSystemClipboard()`, `DataFlavor.stringFlavor` and `StringSelection`. It retries if another program is holding the clipboard, and returns `null` when the clipboard has no text.

**`ActivityManager.java`** is an in-memory `LinkedList` of entries (newest first, at most 100). For messages it stores only a **90-character preview** and the length, never the full text. It also counts messages sent and received.

**`AppContext.java`** is shared by all pages. It holds the page ids, navigation, toast helpers and the latest received text, and provides `sendText()`, the one place that validates (empty? connected? too big?), shows the spinner, sends, logs and notifies. It also has `copyLatestToClipboard()`.

### User interface

**`Main.java`** loads FlatLaf **through reflection** (`Class.forName("com.formdev.flatlaf.FlatDarkLaf")`), so the program compiles and runs with or without the JAR. It then opens `MainFrame` on the EDT.

**`MainFrame.java`** is the window: `Sidebar` (west), a top bar with the page title and live server and connection badges, and a `CardLayout` holding the five pages. Its `CentralListener` turns every network event into an activity entry and a toast, in one place. It handles `Ctrl+1…5` and asks for confirmation before closing while connected.

**`Sidebar.java`** draws the logo, the menu (custom `NavItem` with hover and selected styles plus an unread badge on Receive) and a status card that updates from network events.

**`DashboardPanel.java`** contains the gradient welcome banner (Start/Stop Server, Connect), four `StatCard`s, the quick **Send My Clipboard** and **Copy Latest** cards, the last 5 activity rows and the *Quick connection* card with a copyable IP.

**`SendPanel.java`** has a hint text area, a live counter (characters, lines, bytes), Read Clipboard, Clear and Send Text, the *"Sending to …"* target label, and the Ctrl+Enter key binding.

**`ReceivePanel.java`** shows a read-only text area with sender, time and size, or an empty-state illustration. **Copy to Clipboard** is the only code path that changes the clipboard.

**`ConnectionPanel.java`** has the server card (port, Start/Stop, IP list with copy and refresh), the client card (IP, port, Connect, Disconnect/Cancel, status) and a 4-step guide with a firewall tip. `refresh()` rebuilds the button states from the **real** network state every time something changes. `parsePort()` accepts ports 1024–65535.

**`ActivityPanel.java`** shows the full history list, a summary line and Clear History (with confirmation). `createRow()` is reused by the Dashboard.

**Design system:**
- `Theme.java` holds the colour palette (navy background, purple → electric-blue accent, green/yellow/red status) and picks the best installed font (Segoe UI on Windows).
- `Icons.java` contains about 25 icons drawn as Java2D shapes on a 24×24 grid, so there are no image files to lose. It also draws the app logo and window icons.
- `UiKit.java` provides labels, cards, card headers, a vertical `StackLayout`, rounded input boxes that glow on focus, hint text fields, slim scroll bars, empty states and the spinner.
- `RoundedPanel`, `ModernButton` (6 styles, hover and pressed states, loading spinner, focus ring), `StatusBadge` (pulsing dot), `Toast` (fade in/out, pauses on hover, click to dismiss or open) and `Dialogs` (dark modal confirm, Enter/Esc) complete the set.

---

## 10. Verified test results

The project was compiled with `javac --release 11` and tested on OpenJDK 21. Two separate ClipSync processes ran as **LAB-PC-A** (server) and **LAB-PC-B** (client) on localhost, and the real GUI buttons were clicked programmatically.

**GUI flow (all passed):** server starts · client connects · Read Clipboard loads the clipboard text · send · server receives the exact text · Copy to Clipboard puts it on the clipboard · server replies over the same connection · client receives it · Disconnect with confirmation · both sides see the disconnect · reconnect works.

**Networking (headless):**

| Check | Result |
|---|---|
| Friendly error when no server is running | ✅ |
| *Port already in use* error | ✅ |
| 5 messages in a row (including Unicode/emoji, multi-line and a ~400 KB text) arrive intact and in order | ✅ |
| Server → client direction | ✅ |
| Third client gets `BUSY`; existing connection unaffected | ✅ |
| User disconnect vs. peer closed are reported correctly | ✅ |
| Reconnect and send again | ✅ |
| Stop Server keeps the existing connection | ✅ |
| Server-side disconnect reaches the client | ✅ |
| Cancel while connecting | ✅ |
| Unknown host error | ✅ |

The testing machine had only one network adapter, so a real two-laptop Wi-Fi test was not possible there. Run section 6.2 on your own lab computers before the demo.

---

## 11. Known limitations

- **Text only.** Images and files on the clipboard are not transferred.
- **One peer at a time.** Each ClipSync connects to one other computer. More clients are refused with `BUSY`.
- **No encryption or authentication.** Data travels as plain TCP, so use it only on trusted networks.
- **IPv4 LAN only.** The other computer must be reachable directly; there is no relay through the internet.
- **Manual IP entry.** There is no automatic discovery of other ClipSync computers.
- **"Sent" means sent, not read.** Success means TCP accepted the data for delivery on an open connection. There is no separate application-level acknowledgement.
- **No heartbeat.** If the network silently disappears (cable pulled, Wi-Fi off), ClipSync only notices when TCP gives up, not instantly. A closed or crashed app *is* detected immediately.
- **History is not saved.** It is cleared when the app closes (by design).
