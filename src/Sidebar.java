import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** Left navigation bar: logo, menu items and a live network status card. */
public class Sidebar extends JPanel {

    private final Map<String, NavItem> items = new LinkedHashMap<>();
    private final StatusBadge connectionBadge = new StatusBadge("Disconnected", Theme.RED, true);
    private final JLabel serverLine = UiKit.small("Server stopped");
    private final JLabel peerLine = UiKit.small(" ");
    private final NetworkManager network;

    public Sidebar(AppContext ctx) {
        super(new BorderLayout(0, 24));
        this.network = ctx.getNetwork();
        setBackground(Theme.SIDEBAR);
        setOpaque(true);
        setPreferredSize(new Dimension(236, 0));
        setBorder(new EmptyBorder(24, 16, 18, 17));

        // ---- logo ----
        JComponent logo = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Icons.paintLogo((Graphics2D) g, 0, (getHeight() - 40) / 2, 40);
            }
        };
        logo.setPreferredSize(new Dimension(40, 40));
        JPanel brandText = UiKit.transparent(new GridLayout(2, 1, 0, 0));
        brandText.add(UiKit.label("ClipSync", Theme.font(Font.BOLD, 18), Theme.TEXT));
        brandText.add(UiKit.small("Network Clipboard"));
        JPanel brand = UiKit.transparent(new BorderLayout(12, 0));
        brand.setBorder(new EmptyBorder(0, 6, 0, 0));
        brand.add(logo, BorderLayout.WEST);
        brand.add(brandText, BorderLayout.CENTER);
        add(brand, BorderLayout.NORTH);

        // ---- menu ----
        JLabel menuCaption = UiKit.caption("Menu");
        menuCaption.setBorder(new EmptyBorder(0, 12, 6, 0));
        JPanel menu = UiKit.vstack(4, menuCaption,
                item(ctx, AppContext.DASHBOARD, Icons.Name.DASHBOARD, "Dashboard", 1),
                item(ctx, AppContext.SEND, Icons.Name.SEND, "Send", 2),
                item(ctx, AppContext.RECEIVE, Icons.Name.RECEIVE, "Receive", 3),
                item(ctx, AppContext.CONNECTION, Icons.Name.WIFI, "Connection", 4),
                item(ctx, AppContext.ACTIVITY, Icons.Name.ACTIVITY, "Activity", 5));
        add(menu, BorderLayout.CENTER);

        // ---- status card ----
        RoundedPanel status = new RoundedPanel(new BorderLayout(0, 10), Theme.CARD, 16);
        status.setBorder(new EmptyBorder(14, 14, 14, 14));
        JPanel badgeRow = UiKit.transparent(new BorderLayout());
        badgeRow.add(connectionBadge, BorderLayout.WEST);
        status.add(UiKit.caption("Network status"), BorderLayout.NORTH);
        status.add(badgeRow, BorderLayout.CENTER);
        status.add(UiKit.vstack(3, peerLine, serverLine), BorderLayout.SOUTH);
        JLabel version = UiKit.small("v1.0  ·  TCP socket edition");
        version.setBorder(new EmptyBorder(10, 6, 0, 0));
        add(UiKit.vstack(0, status, version), BorderLayout.SOUTH);

        network.addListener(new NetworkManager.Listener() {
            @Override
            public void onServerStateChanged(boolean running, int port) {
                refresh();
            }

            @Override
            public void onConnectionStateChanged(NetworkManager.ConnectionState state, String peer) {
                refresh();
            }
        });
        refresh();
    }

    private NavItem item(AppContext ctx, String id, Icons.Name icon, String text, int shortcut) {
        NavItem item = new NavItem(icon, text, () -> ctx.navigate(id));
        item.setToolTipText(text + "  (Ctrl+" + shortcut + ")");
        items.put(id, item);
        return item;
    }

    public void setSelected(String id) {
        for (Map.Entry<String, NavItem> e : items.entrySet()) {
            e.getValue().setSelected(e.getKey().equals(id));
        }
    }

    public void setBadge(String id, int count) {
        NavItem item = items.get(id);
        if (item != null) {
            item.setBadge(count);
        }
    }

    private void refresh() {
        switch (network.getState()) {
            case CONNECTED:
                connectionBadge.setStatus("Connected", Theme.GREEN, false);
                peerLine.setText("Peer: " + network.getPeerName());
                break;
            case CONNECTING:
                connectionBadge.setStatus("Connecting…", Theme.YELLOW, true);
                peerLine.setText("Trying " + network.getPeerName());
                break;
            default:
                connectionBadge.setStatus("Disconnected", Theme.RED, false);
                peerLine.setText("No device connected");
                break;
        }
        serverLine.setText(network.isServerRunning()
                ? "Server listening on port " + network.getServerPort()
                : "Server stopped");
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.setColor(Theme.BORDER);
        g.fillRect(getWidth() - 1, 0, 1, getHeight());
    }

    /** One clickable menu entry. */
    private static class NavItem extends JComponent {
        private final Icons.Name icon;
        private final String text;
        private boolean selected;
        private boolean hover;
        private int badge;

        NavItem(Icons.Name icon, String text, Runnable onClick) {
            this.icon = icon;
            this.text = text;
            setPreferredSize(new Dimension(200, 44));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    onClick.run();
                }
            });
        }

        void setSelected(boolean s) {
            selected = s;
            repaint();
        }

        void setBadge(int count) {
            badge = count;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D shape = new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 12, 12);
            if (selected) {
                g2.setPaint(new GradientPaint(0, 0, Theme.alpha(Theme.PURPLE, 75), w, 0, Theme.alpha(Theme.BLUE, 22)));
                g2.fill(shape);
                g2.setColor(Theme.alpha(Theme.PURPLE, 110));
                g2.draw(shape);
                g2.setPaint(new GradientPaint(0, 10, Theme.PURPLE, 0, h - 10, Theme.BLUE));
                g2.fill(new RoundRectangle2D.Float(0, 11, 3, h - 22, 3, 3));
            } else if (hover) {
                g2.setColor(new Color(255, 255, 255, 12));
                g2.fill(shape);
            }
            Color fg = selected || hover ? Theme.TEXT : Theme.TEXT_2;
            Icons.paint(g2, icon, 14, (h - 18) / 2.0, 18, selected ? new Color(0xC3B5FF) : fg);
            g2.setFont(Theme.font(selected ? Font.BOLD : Font.PLAIN, 13.5f));
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(fg);
            g2.drawString(text, 44, (h + fm.getAscent() - fm.getDescent()) / 2);

            if (badge > 0) {
                String b = badge > 99 ? "99+" : String.valueOf(badge);
                g2.setFont(Theme.font(Font.BOLD, 11));
                FontMetrics bfm = g2.getFontMetrics();
                int bw = Math.max(20, bfm.stringWidth(b) + 12);
                int bx = w - bw - 10;
                int by = (h - 20) / 2;
                g2.setPaint(new GradientPaint(bx, 0, Theme.PURPLE, bx + bw, 0, Theme.BLUE));
                g2.fill(new RoundRectangle2D.Float(bx, by, bw, 20, 20, 20));
                g2.setColor(Color.WHITE);
                g2.drawString(b, bx + (bw - bfm.stringWidth(b)) / 2, by + (20 + bfm.getAscent() - bfm.getDescent()) / 2);
            }
            g2.dispose();
        }
    }
}
