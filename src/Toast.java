import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/**
 * Small notification that appears at the top-right of the window and
 * fades away after a few seconds. Hovering keeps it open; clicking dismisses it.
 */
public final class Toast extends JPanel {

    public enum Type { SUCCESS, ERROR, WARNING, INFO }

    private static final List<Toast> ACTIVE = new ArrayList<>(); // newest first
    private static final int WIDTH = 350;
    private static final int MARGIN = 22;
    private static final int TOP = 104; // just below the page title bar
    private static final int GAP = 10;
    private static final int SHOW_MS = 4000;
    private static final int MAX_VISIBLE = 4;

    private final JLayeredPane layer;
    private final Color accent;
    private float opacity = 0f;
    private boolean closing;
    private final Timer lifeTimer;

    /** Shows a toast. Safe to call from any thread. */
    public static void show(JFrame frame, Type type, String title, String message) {
        show(frame, type, title, message, null);
    }

    /** Shows a toast; onClick (optional) runs when the user clicks it. */
    public static void show(JFrame frame, Type type, String title, String message, Runnable onClick) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> show(frame, type, title, message, onClick));
            return;
        }
        JLayeredPane layer = frame.getLayeredPane();
        installResizeHook(layer);
        Toast toast = new Toast(layer, type, title, message, onClick);
        ACTIVE.add(0, toast);
        while (ACTIVE.size() > MAX_VISIBLE) {
            Toast oldest = ACTIVE.remove(ACTIVE.size() - 1);
            layer.remove(oldest);
        }
        layer.add(toast, JLayeredPane.POPUP_LAYER);
        relayout(layer);
        toast.fadeIn();
    }

    private Toast(JLayeredPane layer, Type type, String title, String message, Runnable onClick) {
        super(new BorderLayout(12, 0));
        this.layer = layer;
        setOpaque(false);
        setBorder(new EmptyBorder(14, 18, 14, 14));

        Icons.Name iconName;
        switch (type) {
            case SUCCESS:
                accent = Theme.GREEN;
                iconName = Icons.Name.CHECK;
                break;
            case ERROR:
                accent = Theme.RED;
                iconName = Icons.Name.ERROR;
                break;
            case WARNING:
                accent = Theme.YELLOW;
                iconName = Icons.Name.WARNING;
                break;
            default:
                accent = Theme.BLUE;
                iconName = Icons.Name.INFO;
                break;
        }

        JPanel iconHolder = UiKit.transparent(new BorderLayout());
        iconHolder.add(new JLabel(Icons.of(iconName, 20, accent)), BorderLayout.NORTH);
        add(iconHolder, BorderLayout.WEST);

        JPanel text = UiKit.transparent(new BorderLayout(0, 3));
        text.add(UiKit.label(title, Theme.font(Font.BOLD, 13), Theme.TEXT), BorderLayout.NORTH);
        JTextArea body = new JTextArea(message == null ? "" : message);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setEditable(false);
        body.setFocusable(false);
        body.setOpaque(false);
        body.setBorder(null);
        body.setHighlighter(null);
        body.setFont(Theme.font(Font.PLAIN, 12.5f));
        body.setForeground(Theme.TEXT_2);
        body.setSize(WIDTH - 18 - 14 - 20 - 12 - 12 - 14, 1000); // so the wrapped height is known
        text.add(body, BorderLayout.CENTER);
        add(text, BorderLayout.CENTER);

        JPanel closeHolder = UiKit.transparent(new BorderLayout());
        closeHolder.add(new JLabel(Icons.of(Icons.Name.CLOSE, 14, Theme.MUTED)), BorderLayout.NORTH);
        add(closeHolder, BorderLayout.EAST);

        setSize(WIDTH, getPreferredSize().height);

        lifeTimer = new Timer(SHOW_MS, e -> dismiss());
        lifeTimer.setRepeats(false);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (onClick != null) {
                    onClick.run();
                }
                dismiss();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                lifeTimer.stop();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!closing) {
                    lifeTimer.restart();
                }
            }
        };
        addMouseRecursively(this, mouse);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText(onClick != null ? "Click to open" : "Click to dismiss");
    }

    private void fadeIn() {
        Timer t = new Timer(15, null);
        t.addActionListener(e -> {
            opacity = Math.min(1f, opacity + 0.12f);
            repaint();
            if (opacity >= 1f) {
                t.stop();
                lifeTimer.start();
            }
        });
        t.start();
    }

    private void dismiss() {
        if (closing) {
            return;
        }
        closing = true;
        lifeTimer.stop();
        Timer t = new Timer(15, null);
        t.addActionListener(e -> {
            opacity = Math.max(0f, opacity - 0.1f);
            repaint();
            if (opacity <= 0f) {
                t.stop();
                ACTIVE.remove(this);
                layer.remove(this);
                relayout(layer);
            }
        });
        t.start();
    }

    @Override
    public void paint(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(AlphaComposite.SrcOver.derive(opacity));
        super.paint(g2);
        g2.dispose();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        Shape shape = new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
        g2.setColor(new Color(0x1B2445));
        g2.fill(shape);
        g2.clip(shape);
        g2.setColor(accent);
        g2.fillRect(0, 0, 4, getHeight());
        g2.setClip(null);
        g2.setColor(Theme.BORDER_HI);
        g2.draw(shape);
        g2.dispose();
    }

    private static void relayout(JLayeredPane layer) {
        int y = TOP;
        for (Toast t : ACTIVE) {
            t.setLocation(layer.getWidth() - WIDTH - MARGIN, y);
            y += t.getHeight() + GAP;
        }
        layer.repaint();
    }

    private static void installResizeHook(JLayeredPane layer) {
        if (layer.getClientProperty("toastHook") != null) {
            return;
        }
        layer.putClientProperty("toastHook", Boolean.TRUE);
        layer.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                relayout(layer);
            }
        });
    }

    private static void addMouseRecursively(Component c, MouseAdapter m) {
        c.addMouseListener(m);
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) {
                addMouseRecursively(child, m);
            }
        }
    }
}
